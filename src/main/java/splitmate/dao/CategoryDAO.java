package splitmate.dao;

import splitmate.model.Category;
import splitmate.util.DBConnection;
import java.sql.*;
import java.util.*;

/** All SQL for the category table. */
public class CategoryDAO {

    /** Active categories of a house, A to Z. Used by Add Expense, Expense List and Recurring Bills. */
    public List<Category> findByHouse(int houseId) throws SQLException {
        String sql = "SELECT category_id, name FROM category WHERE house_id = ? AND is_deleted = 0 ORDER BY name";
        List<Category> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, houseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new Category(rs.getInt(1), rs.getString(2)));
            }
        }
        return list;
    }

    /** Active categories with how many (not deleted) expenses use each one. */
    public Map<Category, Integer> findByHouseWithUsage(int houseId) throws SQLException {
        String sql = "SELECT c.category_id, c.name, COUNT(e.expense_id) "
                + "FROM category c LEFT JOIN expense e "
                + "  ON e.category_id = c.category_id AND e.is_deleted = 0 "
                + "WHERE c.house_id = ? AND c.is_deleted = 0 "
                + "GROUP BY c.category_id, c.name ORDER BY c.name";
        Map<Category, Integer> result = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, houseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.put(new Category(rs.getInt(1), rs.getString(2)), rs.getInt(3));
            }
        }
        return result;
    }

    /** The house a category belongs to, or 0 if it does not exist. */
    public int findHouseId(int categoryId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT house_id FROM category WHERE category_id = ? AND is_deleted = 0")) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** True if another active category in the house already has this name (any letter case). */
    public boolean nameExists(int houseId, String name, int excludeCategoryId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM category WHERE house_id = ? AND is_deleted = 0 "
                + "AND LOWER(name) = LOWER(?) AND category_id <> ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, houseId);
            ps.setString(2, name);
            ps.setInt(3, excludeCategoryId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    public int insert(int houseId, String name) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO category (house_id, name) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, houseId);
            ps.setString(2, name);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public void rename(int categoryId, String name) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE category SET name = ? WHERE category_id = ?")) {
            ps.setString(1, name);
            ps.setInt(2, categoryId);
            ps.executeUpdate();
        }
    }

    /** Soft delete: old expenses keep showing this category name. */
    public void softDelete(int categoryId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE category SET is_deleted = 1 WHERE category_id = ?")) {
            ps.setInt(1, categoryId);
            ps.executeUpdate();
        }
    }
}
