package domain;

import java.math.BigDecimal;

public record JobSalary(
        BigDecimal minimum,
        BigDecimal maximum,
        String currency,
        String period,
        String listedText
) {
    public BigDecimal maximumAmount() {
        if (minimum == null) {
            return maximum;
        }
        return maximum == null ? minimum : minimum.max(maximum);
    }
}
