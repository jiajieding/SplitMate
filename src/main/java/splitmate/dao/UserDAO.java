package splitmate.dao;

import splitmate.model.Role;
import splitmate.model.User;
import splitmate.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * All SQL for the user table. Screens and controllers never write SQL themselves.
 */
public class UserDAO {

    private static final String COLUMNS =
            "user_id, house_id, full_name, username, password_hash, role, is_deleted";

    /** Finds a user by username, including removed ones. Returns null if none. */
    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM user WHERE username = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Returns the stored "salt:hash" for a username, or null if none. */
    public String findPasswordHash(String username) throws SQLException {
        String sql = "SELECT password_hash FROM user WHERE username = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("password_hash") : null;
            }
        }
    }

    public User findById(int userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM user WHERE user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Active (not soft-deleted) users in a house, admin first, then by name. */
    public List<User> findActiveByHouse(int houseId) throws SQLException {
        return findByHouse(houseId, false);
    }

    /** Soft-deleted (former) users in a house. */
    public List<User> findDeletedByHouse(int houseId) throws SQLException {
        return findByHouse(houseId, true);
    }

    private List<User> findByHouse(int houseId, boolean deleted) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM user WHERE house_id = ? AND is_deleted = ? "
                + "ORDER BY role = 'ADMIN' DESC, full_name";
        List<User> users = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, houseId);
            ps.setBoolean(2, deleted);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(map(rs));
                }
            }
        }
        return users;
    }

    /** True if another user (any house, removed or not) already has this username. */
    public boolean usernameExists(String username, int excludeUserId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM user WHERE username = ? AND user_id <> ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setInt(2, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    /** Inserts a new user and returns the generated user_id. */
    public int insert(int houseId, String fullName, String username, String passwordHash, Role role)
            throws SQLException {
        String sql = "INSERT INTO user (house_id, full_name, username, password_hash, role) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, houseId);
            ps.setString(2, fullName);
            ps.setString(3, username);
            ps.setString(4, passwordHash);
            ps.setString(5, role.name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /** Updates name and username. */
    public void update(int userId, String fullName, String username) throws SQLException {
        String sql = "UPDATE user SET full_name = ?, username = ? WHERE user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, username);
            ps.setInt(3, userId);
            ps.executeUpdate();
        }
    }

    public void updatePassword(int userId, String passwordHash) throws SQLException {
        String sql = "UPDATE user SET password_hash = ? WHERE user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    /** Soft delete: the row stays so past expenses still show who paid. */
    public void softDelete(int userId) throws SQLException {
        String sql = "UPDATE user SET is_deleted = 1, deleted_at = NOW() WHERE user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    /** Undo a soft delete (e.g. someone moves back in). */
    public void restore(int userId) throws SQLException {
        String sql = "UPDATE user SET is_deleted = 0, deleted_at = NULL WHERE user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    private User map(ResultSet rs) throws SQLException {
        return User.create(
                Role.valueOf(rs.getString("role")),
                rs.getInt("user_id"),
                rs.getInt("house_id"),
                rs.getString("full_name"),
                rs.getString("username"),
                rs.getBoolean("is_deleted"));
    }
}
