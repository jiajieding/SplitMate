package splitmate.dao;

import splitmate.model.Payment;
import splitmate.util.DBConnection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class PaymentDAO {
	private static final String INSERT_PAID_SQL =
            "INSERT INTO payment (house_id, from_user_id, to_user_id, amount, status, paid_at) "
            + "VALUES (?, ?, ?, ?, 'PAID', NOW())";
	
	private static final String FIND_PAID_SQL =
            "SELECT p.payment_id, p.house_id, p.from_user_id, uf.full_name AS from_name, "
            + "       p.to_user_id, ut.full_name AS to_name, p.amount, p.status, p.paid_at "
            + "FROM payment p "
            + "JOIN user uf ON uf.user_id = p.from_user_id "
            + "JOIN user ut ON ut.user_id = p.to_user_id "
            + "WHERE p.house_id = ? AND p.status = 'PAID' "
            + "ORDER BY p.paid_at DESC, p.payment_id DESC";
	
	private static final String SEARCH_PAID_SQL =
            "SELECT p.payment_id, p.house_id, p.from_user_id, uf.full_name AS from_name, "
            + "       p.to_user_id, ut.full_name AS to_name, p.amount, p.status, p.paid_at "
            + "FROM payment p "
            + "JOIN user uf ON uf.user_id = p.from_user_id "
            + "JOIN user ut ON ut.user_id = p.to_user_id "
            + "WHERE p.house_id = ? AND p.status = 'PAID' "
            + "  AND (LOWER(uf.full_name) LIKE ? OR LOWER(ut.full_name) LIKE ?) "
            + "ORDER BY p.paid_at DESC, p.payment_id DESC";
	
	private static final String COUNT_DIRECT_PAIRS_SQL =
            "SELECT COUNT(DISTINCT CONCAT(LEAST(e.paid_by, s.user_id), '-', GREATEST(e.paid_by, s.user_id))) AS pair_count "
            + "FROM expense e "
            + "JOIN expense_share s ON s.expense_id = e.expense_id "
            + "WHERE e.house_id = ? AND e.is_deleted = 0 AND s.user_id <> e.paid_by";
	
	public void insertPaid(int houseId, int fromUserId, int toUserId, BigDecimal amount) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(INSERT_PAID_SQL)) {
            ps.setInt(1, houseId);
            ps.setInt(2, fromUserId);
            ps.setInt(3, toUserId);
            ps.setBigDecimal(4, amount.setScale(2, RoundingMode.HALF_UP));
            ps.executeUpdate();
        }
    }
	
	public List<Payment> findPaidByHouse(int houseId) throws SQLException {
        List<Payment> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(FIND_PAID_SQL)) {
            ps.setInt(1, houseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }
	
	public List<Payment> searchPaidByHouse(int houseId, String keyword) throws SQLException {
        if (keyword == null || keyword.trim().isEmpty()) {
            return findPaidByHouse(houseId);
        }
        String pattern = "%" + keyword.trim().toLowerCase() + "%";
        List<Payment> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SEARCH_PAID_SQL)) {
            ps.setInt(1, houseId);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }
	
	public int countDirectDebtPairs(int houseId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(COUNT_DIRECT_PAIRS_SQL)) {
            ps.setInt(1, houseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("pair_count") : 0;
            }
        }
    }
	
	private Payment mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("paid_at");
        BigDecimal amt = rs.getBigDecimal("amount");
        return new Payment(
                rs.getInt("payment_id"),
                rs.getInt("house_id"),
                rs.getInt("from_user_id"),
                rs.getString("from_name"),
                rs.getInt("to_user_id"),
                rs.getString("to_name"),
                amt == null ? BigDecimal.ZERO.setScale(2) : amt.setScale(2, RoundingMode.HALF_UP),
                rs.getString("status"),
                ts == null ? null : ts.toLocalDateTime()
        );
    }
}
