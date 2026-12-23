package splitmate.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReportExpense(
        LocalDate expenseDate,
        String description,
        String category,
        BigDecimal amount) {
}