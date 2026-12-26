package splitmate.controller;

import splitmate.dao.CategoryDAO;
import splitmate.dao.RecurringBillDAO;
import splitmate.model.Category;
import splitmate.model.User;
import splitmate.util.Session;
import splitmate.util.ValidationException;

import java.sql.SQLException;
import java.util.Map;

/**
 * Business rules for the Manage Categories screen (admin only):
 * view, add, rename and soft-delete expense categories.
 */
public class CategoryController {

    private static final int MAX_NAME = 50;

    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final RecurringBillDAO recurringBillDAO = new RecurringBillDAO();

    /** Active categories of the admin's house, with how many expenses use each. */
    public Map<Category, Integer> getCategoriesWithUsage() throws SQLException {
        return categoryDAO.findByHouseWithUsage(houseId());
    }

    public int addCategory(String name) throws ValidationException, SQLException {
        requireAdmin();
        String clean = cleanName(name);
        if (categoryDAO.nameExists(houseId(), clean, 0)) {
            throw new ValidationException("A category called \"" + clean + "\" already exists.");
        }
        return categoryDAO.insert(houseId(), clean);
    }

    public void renameCategory(int categoryId, String newName) throws ValidationException, SQLException {
        requireAdmin();
        requireInMyHouse(categoryId);
        String clean = cleanName(newName);
        if (categoryDAO.nameExists(houseId(), clean, categoryId)) {
            throw new ValidationException("A category called \"" + clean + "\" already exists.");
        }
        categoryDAO.rename(categoryId, clean);
    }

    /**
     * Soft-deletes a category. Old expenses keep their category name.
     * Blocked when it is the last category (Add Expense needs one)
     * or when an active recurring bill still uses it.
     */
    public void removeCategory(int categoryId) throws ValidationException, SQLException {
        requireAdmin();
        requireInMyHouse(categoryId);
        if (categoryDAO.findByHouse(houseId()).size() <= 1) {
            throw new ValidationException("You can't remove the last category. "
                    + "Add another category first.");
        }
        int bills = recurringBillDAO.countActiveByCategory(categoryId);
        if (bills > 0) {
            throw new ValidationException("This category is used by " + bills + " recurring bill"
                    + (bills == 1 ? "" : "s") + ".\nChange or remove "
                    + (bills == 1 ? "that bill" : "those bills") + " first.");
        }
        categoryDAO.softDelete(categoryId);
    }

    // ---------------------------------------------------------------- helpers

    private int houseId() {
        return Session.getCurrentUser().getHouseId();
    }

    private void requireAdmin() throws ValidationException {
        User me = Session.getCurrentUser();
        if (me == null || !me.canManageHouseSettings()) {
            throw new ValidationException("Only the house admin can manage categories.");
        }
    }

    private void requireInMyHouse(int categoryId) throws ValidationException, SQLException {
        if (categoryDAO.findHouseId(categoryId) != houseId()) {
            throw new ValidationException("Category not found in your house.");
        }
    }

    private String cleanName(String name) throws ValidationException {
        String clean = name == null ? "" : name.trim().replaceAll("\\s+", " ");
        if (clean.isEmpty()) {
            throw new ValidationException("Please enter a category name.");
        }
        if (clean.length() > MAX_NAME) {
            throw new ValidationException("Category name must be " + MAX_NAME + " characters or fewer.");
        }
        return clean;
    }
}
