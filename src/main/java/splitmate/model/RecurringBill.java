package splitmate.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * A bill that repeats every month, e.g. rent or Wi-Fi.
 * Each month it becomes a normal expense, split equally between all current housemates.
 * id = 0 means not saved yet. startMonth is the first month it is billed.
 */
public record RecurringBill(int id, int houseId, String name, BigDecimal amount, int dueDay,
                            int categoryId, String categoryName, int payerId, String payerName,
                            YearMonth startMonth) {

    /** The date this bill is due in a given month. Due days are 1 to 28, so every month has one. */
    public LocalDate dueDateIn(YearMonth month) {
        return month.atDay(dueDay);
    }

    /** "1st", "2nd", "3rd", "5th", "21st" ... */
    public String dueDayLabel() {
        if (dueDay >= 11 && dueDay <= 13) {
            return dueDay + "th";
        }
        return switch (dueDay % 10) {
            case 1 -> dueDay + "st";
            case 2 -> dueDay + "nd";
            case 3 -> dueDay + "rd";
            default -> dueDay + "th";
        };
    }
}
