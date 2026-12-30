package splitmate.dao;

import splitmate.model.RecurringBill;
import splitmate.model.Share;
import splitmate.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** All SQL for the recurring_bill table, plus creating each month's expense from a bill. */
public class RecurringBillDAO {

    /** The expense a bill created for one month. deleted = someone removed it (that month is skipped). */
    public record MonthExpense(int expenseId, boolean deleted) {
    }

    private static final String SELECT =
            "SELECT b.recurring_bill_id, b.house_id, b.name, b.amount, b.due_day, b.category_id, "
            + "c.name AS category_name, b.payer_id, u.full_name AS payer_name, b.start_month "
            + "FROM recurring_bill b "
            + "JOIN category c ON c.category_id = b.category_id "
            + "JOIN user u ON u.user_id = b.payer_id ";

    /** Active bills of a house, by due day then name. */
    public List<RecurringBill> findActiveByHouse(int houseId) throws SQLException {
        String sql = SELECT + "WHERE b.house_id = ? AND b.is_deleted = 0 ORDER BY b.due_day, b.name";
        List<RecurringBill> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, houseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    /** Finds an active bill, or null. */
    public RecurringBill findById(int billId) throws SQLException {
        String sql = SELECT + "WHERE b.recurring_bill_id = ? AND b.is_deleted = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, billId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public int insert(RecurringBill b) throws SQLException {
        String sql = "INSERT INTO recurring_bill "
                + "(house_id, name, amount, due_day, category_id, payer_id, split_type, start_month) "
                + "VALUES (?, ?, ?, ?, ?, ?, 'EQUAL', ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, b.houseId());
            ps.setString(2, b.name());
            ps.setBigDecimal(3, b.amount());
            ps.setInt(4, b.dueDay());
            ps.setInt(5, b.categoryId());
            ps.setInt(6, b.payerId());
            ps.setDate(7, java.sql.Date.valueOf(b.startMonth().atDay(1)));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /** Changes apply to months not created yet. The start month is not changed. */
    public void update(RecurringBill b) throws SQLException {
        String sql = "UPDATE recurring_bill SET name = ?, amount = ?, due_day = ?, category_id = ?, payer_id = ? "
                + "WHERE recurring_bill_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, b.name());
            ps.setBigDecimal(2, b.amount());
            ps.setInt(3, b.dueDay());
            ps.setInt(4, b.categoryId());
            ps.setInt(5, b.payerId());
            ps.setInt(6, b.id());
            ps.executeUpdate();
        }
    }

    /** Soft delete: expenses already created from this bill stay. */
    public void softDelete(int billId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE recurring_bill SET is_deleted = 1 WHERE recurring_bill_id = ?")) {
            ps.setInt(1, billId);
            ps.executeUpdate();
        }
    }

    /** How many active bills use a category (a category in use can't be removed). */
    public int countActiveByCategory(int categoryId) throws SQLException {
        return count("SELECT COUNT(*) FROM recurring_bill WHERE category_id = ? AND is_deleted = 0", categoryId);
    }

    /** Names of active bills a user pays (a payer can't be removed from the house). */
    public List<String> findActiveNamesByPayer(int userId) throws SQLException {
        List<String> names = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT name FROM recurring_bill WHERE payer_id = ? AND is_deleted = 0 ORDER BY name")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    names.add(rs.getString(1));
                }
            }
        }
        return names;
    }

    /**
     * The expense created from a bill for a month (deleted ones too), or null if none yet.
     * Uses bill_month, not expense_date: a user can edit the date, but the billed month never changes.
     */
    public MonthExpense findMonthExpense(int billId, YearMonth month) throws SQLException {
        String sql = "SELECT expense_id, is_deleted FROM expense "
                + "WHERE recurring_bill_id = ? AND bill_month = ? "
                + "ORDER BY is_deleted, expense_id LIMIT 1";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, billId);
            ps.setDate(2, java.sql.Date.valueOf(month.atDay(1)));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new MonthExpense(rs.getInt(1), rs.getBoolean(2)) : null;
            }
        }
    }

    /**
     * Creates one month's expense for a bill, with its shares, in one transaction.
     * The expense stores its bill (recurring_bill_id) and month (bill_month) so it is never created twice.
     */
    public int createMonthExpense(RecurringBill b, LocalDate date, String description, List<Share> shares)
            throws SQLException {
        String insertExpense = "INSERT INTO expense (house_id, paid_by, category_id, description, amount, "
                + "expense_date, split_type, recurring_bill_id, bill_month) VALUES (?, ?, ?, ?, ?, ?, 'EQUAL', ?, ?)";
        String insertShare = "INSERT INTO expense_share (expense_id, user_id, share_amount) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);   // closing without commit rolls back
            int expenseId;
            try (PreparedStatement ps = con.prepareStatement(insertExpense, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, b.houseId());
                ps.setInt(2, b.payerId());
                ps.setInt(3, b.categoryId());
                ps.setString(4, description);
                ps.setBigDecimal(5, b.amount());
                ps.setDate(6, java.sql.Date.valueOf(date));
                ps.setInt(7, b.id());
                ps.setDate(8, java.sql.Date.valueOf(YearMonth.from(date).atDay(1)));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    expenseId = keys.getInt(1);
                }
            }
            try (PreparedStatement ps = con.prepareStatement(insertShare)) {
                for (Share s : shares) {
                    ps.setInt(1, expenseId);
                    ps.setInt(2, s.userId());
                    ps.setBigDecimal(3, s.amount());
                    ps.executeUpdate();
                }
            }
            con.commit();
            return expenseId;
        }
    }

    private int count(String sql, int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private RecurringBill map(ResultSet rs) throws SQLException {
        java.sql.Date start = rs.getDate("start_month");
        return new RecurringBill(
                rs.getInt("recurring_bill_id"),
                rs.getInt("house_id"),
                rs.getString("name"),
                rs.getBigDecimal("amount"),
                rs.getInt("due_day"),
                rs.getInt("category_id"),
                rs.getString("category_name"),
                rs.getInt("payer_id"),
                rs.getString("payer_name"),
                start == null ? null : YearMonth.from(start.toLocalDate()));
    }
}
