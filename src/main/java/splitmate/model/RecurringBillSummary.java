package splitmate.model;

import java.math.BigDecimal;

/**
 * One row of the Recurring Bills table.
 * perPerson: the equal share for each current housemate.
 * thisMonth: e.g. "Due 25 Dec", "Overdue: Mei, Chao", "All settled", "Starts Jan 2027".
 * overdue: true when someone has not settled after this month's due date.
 */
public record RecurringBillSummary(RecurringBill bill, BigDecimal perPerson, boolean exactSplit,
                                   String thisMonth, boolean overdue) {
}
