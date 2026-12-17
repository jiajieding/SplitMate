package splitmate.dao;

import splitmate.util.DBConnection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Works out a user's net balance from the expense, expense_share and payment tables.
 * Positive = others owe this user. Negative = this user owes others.
 *
 * Member 1 uses it for the "unsettled balance" check before removing a housemate.
 * Member 3 (Smart Settlement) can reuse it or replace it with their own version.
 */
public class BalanceDAO {

    private static final String SQL =
            "SELECT "
            + " COALESCE((SELECT SUM(e.amount) FROM expense e "
            + "           WHERE e.paid_by = ? AND e.is_deleted = 0), 0)"           // paid for the house
            + " - COALESCE((SELECT SUM(s.share_amount) FROM expense_share s "
            + "             JOIN expense e ON e.expense_id = s.expense_id "
            + "             WHERE s.user_id = ? AND e.is_deleted = 0), 0)"         // own shares
            + " + COALESCE((SELECT SUM(p.amount) FROM payment p "
            + "             WHERE p.from_user_id = ? AND p.status = 'PAID'), 0)"   // paid back to others
            + " - COALESCE((SELECT SUM(p.amount) FROM payment p "
            + "             WHERE p.to_user_id = ? AND p.status = 'PAID'), 0)"     // received from others
            + " AS balance";

    public BigDecimal getNetBalance(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL)) {
            for (int i = 1; i <= 4; i++) {
                ps.setInt(i, userId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                BigDecimal balance = rs.getBigDecimal("balance");
                return balance == null
                        ? BigDecimal.ZERO.setScale(2)
                        : balance.setScale(2, RoundingMode.HALF_UP);
            }
        }
    }
}
