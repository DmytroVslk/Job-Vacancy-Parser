package api.response;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

import domain.JobPosting;
import domain.JobSalary;

public record JobSearchResult (
        String title,
        String company,
        String location,
        String url,
        String website,
        String source,
        String salary
) {
    
    public static JobSearchResult from(JobPosting job) {
        return new JobSearchResult(
                job.title(),
                job.companyName(),
                job.city(),
                job.url(),
                job.websiteName(),
                job.source(),
                formatSalary(job.salary())
        );
    }

    private static String formatSalary(JobSalary salary) {
        if (salary == null) {
            return "";
        }
        if (!salary.listedText().isEmpty()) {
            return salary.listedText();
        }

        BigDecimal first = salary.minimum() == null ? salary.maximum() : salary.minimum();
        if (first == null) {
            return "";
        }
        BigDecimal last = salary.maximum() == null ? first : salary.maximum();
        if ("$".equals(salary.currency())) {
            NumberFormat format = NumberFormat.getCurrencyInstance(Locale.US);
            format.setMaximumFractionDigits(0);
            format.setRoundingMode(RoundingMode.HALF_UP);
            String firstAmount = format.format(first);
            String lastAmount = format.format(last);
            String amount = firstAmount.equals(lastAmount) ? firstAmount : firstAmount + " - " + lastAmount;
            String period = salary.period();
            return period == null || period.isBlank() ? amount : amount + " " + period.trim();
        }

        String amount = first.compareTo(last) == 0 ? first.toString() : first + " - " + last;
        return (salary.currency() + " " + amount + " " + salary.period()).trim();
    }
}
