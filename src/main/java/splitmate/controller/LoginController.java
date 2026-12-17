package splitmate.controller;

import splitmate.dao.UserDAO;
import splitmate.model.User;
import splitmate.util.PasswordHasher;
import splitmate.util.Session;
import splitmate.util.ValidationException;

import java.sql.SQLException;

/**
 * Handles logging in and out. The LoginFrame calls this; it never touches the database.
 */
public class LoginController {

    private static final String INVALID = "Invalid username or password. Please try again.";

    private final UserDAO userDAO = new UserDAO();

    /**
     * Checks the username and password. On success, stores the user in Session
     * and returns them (an Admin or a Housemate object).
     */
    public User login(String username, char[] password) throws ValidationException, SQLException {
        String name = username == null ? "" : username.trim().toLowerCase();
        String pass = password == null ? "" : new String(password);

        if (name.isEmpty() || pass.isEmpty()) {
            throw new ValidationException("Please enter your username and password.");
        }

        String storedHash = userDAO.findPasswordHash(name);
        if (storedHash == null || !PasswordHasher.verify(pass, storedHash)) {
            throw new ValidationException(INVALID);
        }

        User user = userDAO.findByUsername(name);
        if (user.isDeleted()) {
            throw new ValidationException("This account has been removed from the house. "
                    + "Please contact your house admin.");
        }

        Session.setCurrentUser(user);
        return user;
    }

    public void logout() {
        Session.clear();
    }
}
