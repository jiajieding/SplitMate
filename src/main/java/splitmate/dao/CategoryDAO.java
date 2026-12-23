package splitmate.dao;

import splitmate.model.Category;
import splitmate.util.DBConnection;
import java.sql.*;
import java.util.*;

public class CategoryDAO {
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
}
