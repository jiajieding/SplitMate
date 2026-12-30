package splitmate.controller;

import splitmate.dao.HouseDAO;
import splitmate.model.House;
import splitmate.model.User;

import java.sql.SQLException;

/** Gives screens the details of a user's house, so they never call HouseDAO themselves. */
public class HouseController {

    private static final String DEFAULT_NAME = "SplitMate";

    private final HouseDAO houseDAO = new HouseDAO();

    /** The name of the user's house, or "SplitMate" if it can't be loaded. */
    public String getHouseName(User user) {
        try {
            House house = houseDAO.findById(user.getHouseId());
            return house == null ? DEFAULT_NAME : house.getHouseName();
        } catch (SQLException e) {
            return DEFAULT_NAME;
        }
    }
}
