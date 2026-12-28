package com.dmytro.aggregator.api.response;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

import com.dmytro.aggregator.domain.JobPosting;
import com.dmytro.aggregator.domain.JobSalary;
import com.dmytro.aggregator.domain.JobSalary.Currency;
import com.dmytro.aggregator.domain.JobSalary.PayPeriod;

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
        String amount;
        if (salary.currency() == Currency.USD) {
            NumberFormat usdFormat = NumberFormat.getCurrencyInstance(Locale.US);
            usdFormat.setMaximumFractionDigits(0);
            usdFormat.setRoundingMode(RoundingMode.HALF_UP);
            String firstAmount = usdFormat.format(first);
            String lastAmount = usdFormat.format(last);
            amount = firstAmount.equals(lastAmount) ? firstAmount : firstAmount + " - " + lastAmount;
        } else {
            amount = first.compareTo(last) == 0 ? first.toString() : first + " - " + last;
        }

        PayPeriod payPeriod = salary.payPeriod();
        return payPeriod == PayPeriod.UNKNOWN ? amount : amount + " " + payPeriod;
    }
}
