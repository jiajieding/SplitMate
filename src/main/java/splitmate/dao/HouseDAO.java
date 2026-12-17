package splitmate.dao;

import splitmate.model.House;
import splitmate.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** All SQL for the house table. */
public class HouseDAO {

    public House findById(int houseId) throws SQLException {
        String sql = "SELECT house_id, house_name, address FROM house WHERE house_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, houseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new House(rs.getInt("house_id"), rs.getString("house_name"),
                        rs.getString("address"));
            }
        }
    }
}
