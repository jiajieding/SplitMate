package splitmate.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.time.YearMonth;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ArrayList;
import splitmate.model.ReportExpense;
import splitmate.util.DBConnection;

public class ReportDAO {

	public BigDecimal getMonthlySpending(int houseId, YearMonth month) throws SQLException {

		String sql = "SELECT COALESCE(SUM(amount), 0) AS total " + "FROM expense " + "WHERE house_id = ? "
				+ "AND is_deleted = 0 " + "AND expense_date >= ? " + "AND expense_date < ?";

		try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setInt(1, houseId);
			ps.setDate(2, Date.valueOf(month.atDay(1)));
			ps.setDate(3, Date.valueOf(month.plusMonths(1).atDay(1)));

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					return rs.getBigDecimal("total");
				}
			}
		}

		return BigDecimal.ZERO;
	}

	public Map<String, BigDecimal> getCategorySpending(int houseId, YearMonth month) throws SQLException {

		Map<String, BigDecimal> result = new LinkedHashMap<>();

		String sql = "SELECT COALESCE(c.name, 'Uncategorized') AS category, " + "SUM(e.amount) AS total "
				+ "FROM expense e " + "LEFT JOIN category c ON e.category_id = c.category_id " + "WHERE e.house_id = ? "
				+ "AND e.is_deleted = 0 " + "AND e.expense_date >= ? " + "AND e.expense_date < ? "
				+ "GROUP BY COALESCE(c.name, 'Uncategorized') " + "ORDER BY total DESC";

		try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setInt(1, houseId);
			ps.setDate(2, Date.valueOf(month.atDay(1)));
			ps.setDate(3, Date.valueOf(month.plusMonths(1).atDay(1)));

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					result.put(rs.getString("category"), rs.getBigDecimal("total"));
				}
			}
		}

		return result;

	}

	public Map<String, BigDecimal> getHousemateContributions(int houseId, YearMonth month) throws SQLException {

		Map<String, BigDecimal> result = new LinkedHashMap<>();

		String sql = "SELECT u.user_id, u.full_name, SUM(e.amount) AS total " + "FROM expense e "
				+ "JOIN `user` u ON e.paid_by = u.user_id " + "WHERE e.house_id = ? " + "AND e.is_deleted = 0 "
				+ "AND e.expense_date >= ? " + "AND e.expense_date < ? " + "GROUP BY u.user_id, u.full_name "
				+ "ORDER BY total DESC";

		try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setInt(1, houseId);
			ps.setDate(2, Date.valueOf(month.atDay(1)));
			ps.setDate(3, Date.valueOf(month.plusMonths(1).atDay(1)));

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					String name = rs.getString("full_name") + " (#" + rs.getInt("user_id") + ")";

					result.put(name, rs.getBigDecimal("total"));
				}
			}
		}

		return result;
	}

	public List<ReportExpense> getRecentExpenses(int houseId, YearMonth month) throws SQLException {

		List<ReportExpense> expenses = new ArrayList<>();

		String sql = "SELECT e.expense_date, e.description, " + "COALESCE(c.name, 'Uncategorized') AS category, "
				+ "e.amount " + "FROM expense e " + "LEFT JOIN category c ON e.category_id = c.category_id "
				+ "WHERE e.house_id = ? " + "AND e.is_deleted = 0 " + "AND e.expense_date >= ? "
				+ "AND e.expense_date < ? " + "ORDER BY e.expense_date DESC, e.expense_id DESC " + "LIMIT 10";

		try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setInt(1, houseId);
			ps.setDate(2, Date.valueOf(month.atDay(1)));
			ps.setDate(3, Date.valueOf(month.plusMonths(1).atDay(1)));

			try (ResultSet rs = ps.executeQuery()) {

				while (rs.next()) {

					expenses.add(new ReportExpense(rs.getDate("expense_date").toLocalDate(),
							rs.getString("description"), rs.getString("category"), rs.getBigDecimal("amount")));
				}
			}
		}

		return expenses;
	}
}