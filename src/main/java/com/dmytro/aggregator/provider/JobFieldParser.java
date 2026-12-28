package com.dmytro.aggregator.provider;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class JobFieldParser {

    private static final Logger LOGGER = Logger.getLogger(JobFieldParser.class.getName());

    // Extracts salary amounts in order of appearance (supports plain numbers [60000], commas [60,000], decimals [40.50], 'k'/'K' suffixes [75.5k], and ranges [60k-80k])
    private static final Pattern SALARY_NUMBER = Pattern.compile("(\\d[\\d,]*(?:\\.\\d+)?)\\s*([kK]\\b)?");

    private JobFieldParser() {}

    /**
     * Extracts numeric amounts from a provider's salary text.
     *
     * @param salaryText non-null text from a salary field, which may include a currency symbol or a pay period
     * @return amounts in input order, or an empty list if the text is blank or has no matching amounts
     */
    static List<BigDecimal> parseSalaryAmounts(String salaryText) {
        if (salaryText.isBlank()) {
            return List.of();
        }
        List<BigDecimal> amounts = new ArrayList<>();
        Matcher matcher = SALARY_NUMBER.matcher(salaryText);
        while (matcher.find()) {
            BigDecimal amount = new BigDecimal(matcher.group(1).replace(",", ""));
            amounts.add(matcher.group(2) == null ? amount : amount.movePointRight(3));
        }
        return amounts;
    }

    /**
     * Parses a provider's publication timestamp or a calendar date at midnight UTC.
     *
     * @param postedDateText non-null text from a publication date field
     * @return the parsed date, or an empty optional for blank or unrecognized input
     */
    static Optional<Instant> parsePostedDate(String postedDateText) {
        String date = postedDateText.trim();
        if (date.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Instant.parse(date));
        } catch (DateTimeParseException ignored) {
            // Try an ISO timestamp with an explicit offset next.
        }
        try {
            return Optional.of(OffsetDateTime.parse(date).toInstant());
        } catch (DateTimeParseException ignored) {
            // A calendar date is interpreted as midnight UTC.
        }
        try {
            return Optional.of(LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant());
        } catch (DateTimeParseException ignored) {
            LOGGER.log(Level.FINE, "Could not parse job posting date {0}", date);
            return Optional.empty();
        }
    }
}
