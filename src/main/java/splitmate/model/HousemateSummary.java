package splitmate.model;

import java.math.BigDecimal;

/**
 * One row of the Manage Housemates table: the user plus their net balance.
 * Positive balance = others owe them; negative = they owe others.
 */
public record HousemateSummary(User user, BigDecimal balance) {

    public boolean isSettled() {
        return balance.signum() == 0;
    }

    public String getStatus() {
        if (user.isDeleted()) {
            return "Removed";
        }
        return isSettled() ? "Active" : "Unsettled";
    }
}
