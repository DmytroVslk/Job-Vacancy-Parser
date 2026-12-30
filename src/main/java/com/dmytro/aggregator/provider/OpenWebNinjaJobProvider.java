package com.dmytro.aggregator.provider;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.dmytro.aggregator.domain.JobPosting;
import com.dmytro.aggregator.domain.JobPosting.Seniority;
import com.dmytro.aggregator.domain.JobPosting.WorkType;
import com.dmytro.aggregator.domain.JobSalary;
import com.dmytro.aggregator.domain.JobSalary.Currency;
import com.dmytro.aggregator.domain.JobSalary.PayPeriod;

public class OpenWebNinjaJobProvider implements JobProvider {

    public enum Source {
        LINKEDIN("LinkedIn", "linkedin.com", "/linkedin/search"),
        GLASSDOOR("Glassdoor", "glassdoor.com", "/glassdoor/job-search"),
        INDEED("Indeed", "indeed.com", "/indeed/search");

        private final String label;
        private final String website;
        private final String path;

        Source(String label, String website, String path) {
            this.label = label;
            this.website = website;
            this.path = path;
        }
    }

    private static final Logger log = LoggerFactory.getLogger(OpenWebNinjaJobProvider.class);

    private static final String API_BASE = "https://api.openwebninja.com/realtime-jobs-data";
    private static final String BROAD_TECH_QUERY = "information technology";
    private static final int TIMEOUT_MS = 15000;

    private final String apiKey;
    private final Source source;

    public OpenWebNinjaJobProvider(String apiKey, Source source) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("OpenWeb Ninja API key is required.");
        }
        this.apiKey = apiKey.trim();
        this.source = source;
    }

    @Override
    public String getSourceName() {
        return source.label;
    }

    @Override
    public List<JobPosting> getJobPostings(String location, String position) {
        String query = position == null || position.isBlank() ? BROAD_TECH_QUERY : position.trim();
        URI uri = URI.create(API_BASE + source.path
                + "?query=" + URLEncoder.encode(query, StandardCharsets.UTF_8)
                + "&location=" + URLEncoder.encode(location.trim(), StandardCharsets.UTF_8));

        try {
            JSONObject response = fetch(uri);
            String status = response.optString("status", "OK");
            if (!"OK".equalsIgnoreCase(status) && !"success".equalsIgnoreCase(status)) {
                throw new ProviderException("OpenWeb Ninja reported a search error.");
            }
            JSONArray results = source == Source.GLASSDOOR
                    ? response.getJSONObject("data").getJSONArray("jobs")
                    : response.getJSONArray("data");

            List<JobPosting> jobs = new ArrayList<>();
            for (int index = 0; index < results.length(); index++) {
                JSONObject result = results.optJSONObject(index);
                if (result != null && !result.optString("job_title").isBlank()) {
                    JobPosting job = extractJobPosting(result);
                    if (isWebLink(job.url())) {
                        jobs.add(job);
                    }
                }
            }
            log.info("OpenWeb Ninja {} returned {} jobs.", source.label, jobs.size());
            return jobs;
        } catch (SocketTimeoutException exception) {
            throw new ProviderException("OpenWeb Ninja request timed out.", exception);
        } catch (IOException exception) {
            throw new ProviderException("Unable to connect to OpenWeb Ninja.", exception);
        } catch (JSONException exception) {
            throw new ProviderException("Unable to parse OpenWeb Ninja response.", exception);
        }
    }

    private JSONObject fetch(URI uri) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
        try {
            connection.setRequestMethod("GET");
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("x-api-key", apiKey);
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);

            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new ProviderException("OpenWeb Ninja returned HTTP " + status);
            }
            try (InputStream input = connection.getInputStream()) {
                return new JSONObject(new String(input.readAllBytes(), StandardCharsets.UTF_8));
            }
        } finally {
            connection.disconnect();
        }
    }

    private JobPosting extractJobPosting(JSONObject job) {
        boolean glassdoor = source == Source.GLASSDOOR;
        String employment = job.optString("job_employment_type").toLowerCase(Locale.ROOT)
                .replace("-", "").replace(" ", "");
        String schedule = employment.contains("fulltime") ? "full-time"
                : employment.contains("parttime") ? "part-time" : "";
        String contract = employment.contains("contract") ? "contract"
                : employment.contains("permanent") ? "permanent" : "";
        WorkType workType = job.optBoolean("job_indeed_is_hybrid") ? WorkType.HYBRID
                : job.optBoolean("job_is_remote") ? WorkType.REMOTE : WorkType.UNKNOWN;

        return new JobPosting(
                job.getString("job_title").trim(),
                job.optString(glassdoor ? "location_name" : "job_location").trim(),
                job.optString(glassdoor ? "company_name" : "employer_name").trim(),
                source.website,
                getSourceName(),
                job.optString(glassdoor ? "job_link" : "job_apply_link").trim(),
                extractSalary(job),
                resolvePostedDate(job),
                job.optString("job_description").trim(),
                job.optString("job_function").trim(),
                Seniority.UNKNOWN,
                workType,
                contract,
                schedule,
                false,
                List.of()
        );
    }

    private Instant resolvePostedDate(JSONObject job) {
        if (source == Source.GLASSDOOR) {
            int age = job.optInt("age_in_days", -1);
            return age < 0 ? null : LocalDate.now(ZoneOffset.UTC).minusDays(age).atStartOfDay(ZoneOffset.UTC).toInstant();
        }
        return JobFieldParser.parsePostedDate(job.optString("job_posted_at_datetime_utc"))
                .or(() -> JobFieldParser.parsePostedDate(job.optString("job_posted_at_date")))
                .orElse(null);
    }

    private JobSalary extractSalary(JSONObject job) {
        String listedSalary = job.optString("job_salary_string").trim();
        String salaryText = listedSalary;
        boolean glassdoor = source == Source.GLASSDOOR;
        BigDecimal minimum = readSalaryAmount(job, glassdoor ? "salary_min" : "job_min_salary");
        BigDecimal maximum = readSalaryAmount(job, glassdoor ? "salary_max" : "job_max_salary");
        if (minimum == null && maximum == null) {
            String fallbackField = glassdoor ? "salary_median" : "job_salary";
            minimum = readSalaryAmount(job, fallbackField);
            if (salaryText.isEmpty() && job.optBigDecimal(fallbackField, null) == null) {
                salaryText = job.optString(fallbackField).trim();
                listedSalary = salaryText;
            }
        }
        if (minimum == null && maximum == null) {
            if (salaryText.isEmpty()) {
                return null;
            }
            List<BigDecimal> amounts = JobFieldParser.parseSalaryAmounts(salaryText);
            if (amounts.isEmpty()) {
                listedSalary = salaryText;
            } else {
                minimum = Collections.min(amounts);
                maximum = amounts.size() > 1 ? Collections.max(amounts) : null;
            }
        }
        String currencyText = job.optString(glassdoor ? "salary_currency" : "job_salary_currency").trim();
        String periodText = job.optString(glassdoor ? "salary_period" : "job_salary_period").trim();
        Currency currency = Currency.fromCode(currencyText);
        PayPeriod payPeriod = parsePayPeriod(periodText);
        if (currency == Currency.UNKNOWN && !currencyText.isEmpty() && listedSalary.isEmpty()) {
            BigDecimal first = minimum == null ? maximum : minimum;
            String amount = maximum == null || first.compareTo(maximum) == 0
                    ? first.toString() : first + " - " + maximum;
            listedSalary = (currencyText + " " + amount + " " + periodText).trim();
        }
        return new JobSalary(minimum, maximum, currency, payPeriod, listedSalary);
    }

    private PayPeriod parsePayPeriod(String periodText) {
        return switch (periodText.toUpperCase(Locale.ROOT)) {
            case "HOUR", "HOURLY" -> PayPeriod.HOUR;
            case "DAY", "DAILY" -> PayPeriod.DAY;
            case "WEEK", "WEEKLY" -> PayPeriod.WEEK;
            case "MONTH", "MONTHLY" -> PayPeriod.MONTH;
            case "YEAR", "YEARLY", "ANNUAL", "ANNUALLY" -> PayPeriod.YEAR;
            default -> PayPeriod.UNKNOWN;
        };
    }

    private BigDecimal readSalaryAmount(JSONObject job, String field) {
        BigDecimal amount = job.optBigDecimal(field, null);
        if (amount != null) {
            return amount;
        }
        List<BigDecimal> amounts = JobFieldParser.parseSalaryAmounts(job.optString(field));
        return amounts.size() == 1 ? amounts.getFirst() : null;
    }

    private boolean isWebLink(String url) {
        try {
            URI link = URI.create(url);
            return link.getHost() != null
                    && ("https".equalsIgnoreCase(link.getScheme()) || "http".equalsIgnoreCase(link.getScheme()));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
