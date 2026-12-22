package splitmate.model;

import java.math.BigDecimal;

/** What one person owes for an expense. percentage is null unless split by percentage. */
public record Share(int userId, BigDecimal amount, BigDecimal percentage) {
}
