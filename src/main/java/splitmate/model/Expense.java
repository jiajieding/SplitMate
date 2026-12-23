package splitmate.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One row of the expense table. id = 0 means not saved yet. */
public record Expense(int id, int houseId, int paidBy, String paidByName, int categoryId,
                      String categoryName, String description, BigDecimal amount,
                      LocalDate date, String splitType) {
}
