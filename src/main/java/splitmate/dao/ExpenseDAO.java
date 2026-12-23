package splitmate.dao;

import splitmate.model.*;
import splitmate.util.DBConnection;
import java.sql.*;
import java.util.*;

/** All SQL for the expense and expense_share tables. */
public class ExpenseDAO {

    public List<Expense> search(int houseId, String keyword) throws SQLException {
        String sql = "SELECT e.*, u.full_name, c.name FROM expense e "
                + "JOIN user u ON u.user_id = e.paid_by JOIN category c ON c.category_id = e.category_id "
                + "WHERE e.house_id = ? AND e.is_deleted = 0 "
                + "AND (e.description LIKE ? OR u.full_name LIKE ? OR c.name LIKE ?) "
                + "ORDER BY e.expense_date DESC, e.expense_id DESC";
        List<Expense> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, houseId);
            for (int i = 2; i <= 4; i++) ps.setString(i, "%" + keyword + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Expense(rs.getInt("expense_id"), houseId, rs.getInt("paid_by"),
                            rs.getString("full_name"), rs.getInt("category_id"), rs.getString("name"),
                            rs.getString("description"), rs.getBigDecimal("amount"),
                            rs.getDate("expense_date").toLocalDate(), rs.getString("split_type")));
                }
            }
        }
        return list;
    }

    public List<Share> findShares(int expenseId) throws SQLException {
        List<Share> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT user_id, share_amount, percentage FROM expense_share WHERE expense_id = ?")) {
            ps.setInt(1, expenseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new Share(rs.getInt(1), rs.getBigDecimal(2), rs.getBigDecimal(3)));
            }
        }
        return list;
    }

    public void softDelete(int expenseId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE expense SET is_deleted = 1 WHERE expense_id = ?")) {
            ps.setInt(1, expenseId);
            ps.executeUpdate();
        }
    }

    /** Inserts or updates the expense and its shares in one transaction. */
    public void save(Expense e, List<Share> shares) throws SQLException {
        boolean isNew = e.id() == 0;
        String sql = isNew
                ? "INSERT INTO expense (paid_by, category_id, description, amount, expense_date, split_type, house_id) VALUES (?,?,?,?,?,?,?)"
                : "UPDATE expense SET paid_by=?, category_id=?, description=?, amount=?, expense_date=?, split_type=? WHERE expense_id=?";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);   // closing without commit rolls back
            int id = e.id();
            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, e.paidBy());
                ps.setInt(2, e.categoryId());
                ps.setString(3, e.description());
                ps.setBigDecimal(4, e.amount());
                ps.setDate(5, java.sql.Date.valueOf(e.date()));
                ps.setString(6, e.splitType());
                ps.setInt(7, isNew ? e.houseId() : id);
                ps.executeUpdate();
                if (isNew) {
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        id = keys.getInt(1);
                    }
                }
            }
            // Shares are recalculated on edit, so replace the old rows.
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM expense_share WHERE expense_id = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO expense_share (expense_id, user_id, share_amount, percentage) VALUES (?,?,?,?)")) {
                for (Share s : shares) {
                    ps.setInt(1, id);
                    ps.setInt(2, s.userId());
                    ps.setBigDecimal(3, s.amount());
                    ps.setBigDecimal(4, s.percentage());
                    ps.executeUpdate();
                }
            }
            con.commit();
        }
    }
}
