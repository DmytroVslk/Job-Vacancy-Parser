package provider;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class JobFieldParser {

    private static final Pattern SALARY_NUMBER = Pattern.compile("(\\d[\\d,]*(?:\\.\\d+)?)\\s*([kK]\\b)?");

    private JobFieldParser() {}

    static List<BigDecimal> parseSalaryAmounts(String text) {
        if (text.isBlank()) {
            return List.of();
        }
        List<BigDecimal> amounts = new ArrayList<>();
        Matcher matcher = SALARY_NUMBER.matcher(text);
        while (matcher.find()) {
            BigDecimal amount = new BigDecimal(matcher.group(1).replace(",", ""));
            amounts.add(matcher.group(2) == null ? amount : amount.movePointRight(3));
        }
        return amounts;
    }

    static Instant parsePostedDate(String value) {
        String date = value.trim();
        if (date.isEmpty()) {
            return null;
        }
        try {
            return Instant.parse(date);
        } catch (DateTimeParseException ignored) {
            // Try an ISO timestamp with an explicit offset next.
        }
        try {
            return OffsetDateTime.parse(date).toInstant();
        } catch (DateTimeParseException ignored) {
            // A calendar date is interpreted as midnight UTC.
        }
        try {
            return LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant();
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }
}
