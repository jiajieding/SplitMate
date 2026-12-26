package splitmate.controller;

import splitmate.dao.BalanceDAO;
import splitmate.dao.RecurringBillDAO;
import splitmate.dao.UserDAO;
import splitmate.model.HousemateSummary;
import splitmate.model.Role;
import splitmate.model.User;
import splitmate.util.PasswordHasher;
import splitmate.util.Session;
import splitmate.util.ValidationException;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Business rules for the Manage Housemates screen (admin only):
 * view, add, edit and soft-delete housemates.
 */
public class HousemateController {

    private static final Pattern USERNAME = Pattern.compile("[a-z0-9_]{3,30}");
    private static final int MIN_PASSWORD = 6;

    private final UserDAO userDAO = new UserDAO();
    private final BalanceDAO balanceDAO = new BalanceDAO();
    private final RecurringBillDAO recurringBillDAO = new RecurringBillDAO();

    /** Everyone currently in the admin's house, with their balance. */
    public List<HousemateSummary> getHousemates() throws SQLException {
        return summarise(userDAO.findActiveByHouse(currentHouseId()));
    }

    /** Housemates who were removed (soft-deleted). Their history is kept. */
    public List<HousemateSummary> getFormerHousemates() throws SQLException {
        return summarise(userDAO.findDeletedByHouse(currentHouseId()));
    }

    private List<HousemateSummary> summarise(List<User> users) throws SQLException {
        List<HousemateSummary> rows = new ArrayList<>();
        for (User u : users) {
            rows.add(new HousemateSummary(u, balanceDAO.getNetBalance(u.getUserId())));
        }
        return rows;
    }

    /** Adds a new housemate to the admin's house. Returns the new user's id. */
    public int addHousemate(String fullName, String username, char[] tempPassword)
            throws ValidationException, SQLException {
        requireAdmin();
        String name = cleanName(fullName);
        String user = cleanUsername(username);
        String pass = tempPassword == null ? "" : new String(tempPassword);

        if (pass.length() < MIN_PASSWORD) {
            throw new ValidationException("Temporary password must be at least "
                    + MIN_PASSWORD + " characters.");
        }
        if (userDAO.usernameExists(user, 0)) {
            throw new ValidationException("Username \"" + user + "\" is already taken.");
        }
        return userDAO.insert(currentHouseId(), name, user, PasswordHasher.hash(pass), Role.HOUSEMATE);
    }

    /**
     * Edits a housemate's name and username. If newPassword is not empty,
     * it also resets their password.
     */
    public void editHousemate(int userId, String fullName, String username, char[] newPassword)
            throws ValidationException, SQLException {
        requireAdmin();
        User target = requireInMyHouse(userId);
        String name = cleanName(fullName);
        String user = cleanUsername(username);

        if (userDAO.usernameExists(user, target.getUserId())) {
            throw new ValidationException("Username \"" + user + "\" is already taken.");
        }
        userDAO.update(target.getUserId(), name, user);

        String pass = newPassword == null ? "" : new String(newPassword);
        if (!pass.isEmpty()) {
            if (pass.length() < MIN_PASSWORD) {
                throw new ValidationException("New password must be at least "
                        + MIN_PASSWORD + " characters. Name and username were saved.");
            }
            userDAO.updatePassword(target.getUserId(), PasswordHasher.hash(pass));
        }

        // Keep the session up to date if the admin edited themselves.
        if (target.getUserId() == Session.getCurrentUser().getUserId()) {
            Session.getCurrentUser().setFullName(name);
            Session.getCurrentUser().setUsername(user);
        }
    }

    /**
     * Soft-deletes a housemate. Blocked if they still have an unsettled balance,
     * or if the admin tries to remove themselves.
     */
    public void removeHousemate(int userId) throws ValidationException, SQLException {
        requireAdmin();
        User target = requireInMyHouse(userId);

        if (target.getRole() == Role.ADMIN) {
            throw new ValidationException("The house admin cannot be removed.");
        }
        if (target.isDeleted()) {
            throw new ValidationException(target.getFullName() + " has already been removed.");
        }
        BigDecimal balance = balanceDAO.getNetBalance(target.getUserId());
        if (balance.signum() != 0) {
            throw new ValidationException(target.getFullName()
                    + " still has an unsettled balance (RM " + balance.toPlainString() + ").\n"
                    + "Ask them to settle before removing the account.");
        }
        List<String> bills = recurringBillDAO.findActiveNamesByPayer(target.getUserId());
        if (!bills.isEmpty()) {
            throw new ValidationException(target.getFullName() + " pays the recurring bill"
                    + (bills.size() == 1 ? " " : "s ") + String.join(", ", bills) + ".\n"
                    + "Choose a new payer in Recurring Bills before removing them.");
        }
        userDAO.softDelete(target.getUserId());
    }

    /** Brings a removed housemate back into the house. */
    public void restoreHousemate(int userId) throws ValidationException, SQLException {
        requireAdmin();
        User target = requireInMyHouse(userId);
        userDAO.restore(target.getUserId());
    }

    // ---------------------------------------------------------------- helpers

    private int currentHouseId() {
        return Session.getCurrentUser().getHouseId();
    }

    private void requireAdmin() throws ValidationException {
        User me = Session.getCurrentUser();
        if (me == null || !me.canManageHousemates()) {
            throw new ValidationException("Only the house admin can manage housemates.");
        }
    }

    private User requireInMyHouse(int userId) throws ValidationException, SQLException {
        User target = userDAO.findById(userId);
        if (target == null || target.getHouseId() != currentHouseId()) {
            throw new ValidationException("Housemate not found in your house.");
        }
        return target;
    }

    private String cleanName(String fullName) throws ValidationException {
        String name = fullName == null ? "" : fullName.trim();
        if (name.isEmpty()) {
            throw new ValidationException("Please enter the housemate's name.");
        }
        if (name.length() > 100) {
            throw new ValidationException("Name must be 100 characters or fewer.");
        }
        return name;
    }

    private String cleanUsername(String username) throws ValidationException {
        String user = username == null ? "" : username.trim().toLowerCase();
        if (!USERNAME.matcher(user).matches()) {
            throw new ValidationException("Username must be 3 to 30 characters: "
                    + "lowercase letters, numbers or _ only.");
        }
        return user;
    }
}
