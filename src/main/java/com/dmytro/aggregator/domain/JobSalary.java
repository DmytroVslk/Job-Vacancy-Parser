package com.dmytro.aggregator.domain;

import java.math.BigDecimal;

public record JobSalary(
        BigDecimal minimum,
        BigDecimal maximum,
        Currency currency,
        PayPeriod payPeriod,
        String listedText
) {
    public enum Currency {
        USD,
        UNKNOWN;

        public static Currency  fromCode(String code) {
            return "$".equals(code) || "USD".equalsIgnoreCase(code) ? USD : UNKNOWN;
        }
    }

    public enum PayPeriod {
        HOUR,
        DAY,
        WEEK,
        MONTH,
        YEAR,
        UNKNOWN
    }

    public BigDecimal maximumAmount() {
        // Return the maximum amount considering null values for minimum and maximum
        if (minimum == null) {
            return maximum;
        }
        if(maximum == null){
            return minimum;
        }
        return minimum.max(maximum);
    }
}
