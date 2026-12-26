package splitmate.controller;

import splitmate.dao.BalanceDAO;
import splitmate.dao.CategoryDAO;
import splitmate.dao.RecurringBillDAO;
import splitmate.dao.RecurringBillDAO.MonthExpense;
import splitmate.dao.UserDAO;
import splitmate.model.Category;
import splitmate.model.RecurringBill;
import splitmate.model.RecurringBillSummary;
import splitmate.model.Share;
import splitmate.model.User;
import splitmate.util.Session;
import splitmate.util.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Business rules for Recurring Bills (admin storyboard frame 4):
 * add, edit and remove bills, turn them into each month's expense automatically,
 * and flag housemates who have not settled after the due date.
 */
public class RecurringBillController {

    private static final int MAX_NAME = 100;
    /** How many past months are filled in if nobody opened the app for a while. */
    private static final int MAX_CATCH_UP_MONTHS = 12;
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private final RecurringBillDAO billDAO = new RecurringBillDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final UserDAO userDAO = new UserDAO();
    private final BalanceDAO balanceDAO = new BalanceDAO();
    private final ExpenseController expenseController = new ExpenseController();
    private final Clock clock;

    public RecurringBillController() {
        this(Clock.systemDefaultZone());
    }

    /** For testing with a fixed date. */
    public RecurringBillController(Clock clock) {
        this.clock = clock;
    }

    // ------------------------------------------------------------- read

    /** All active bills of the logged-in user's house, with this month's status. */
    public List<RecurringBillSummary> getBills() throws SQLException {
        int houseId = Session.getCurrentUser().getHouseId();
        List<User> housemates = userDAO.findActiveByHouse(houseId);
        Map<Integer, BigDecimal> balances = new LinkedHashMap<>();
        for (User u : housemates) {
            balances.put(u.getUserId(), balanceDAO.getNetBalance(u.getUserId()));
        }
        List<RecurringBillSummary> rows = new ArrayList<>();
        for (RecurringBill b : billDAO.findActiveByHouse(houseId)) {
            rows.add(summarise(b, housemates, balances));
        }
        return rows;
    }

    private RecurringBillSummary summarise(RecurringBill b, List<User> housemates,
                                           Map<Integer, BigDecimal> balances) throws SQLException {
        int people = Math.max(housemates.size(), 1);
        BigDecimal perPerson = b.amount().divide(BigDecimal.valueOf(people), 2, RoundingMode.HALF_UP);
        boolean exact = perPerson.multiply(BigDecimal.valueOf(people)).compareTo(b.amount()) == 0;

        YearMonth month = currentMonth();
        if (b.startMonth() != null && b.startMonth().isAfter(month)) {
            return new RecurringBillSummary(b, perPerson, exact, "Starts " + b.startMonth().format(MONTH), false);
        }
        MonthExpense created = billDAO.findMonthExpense(b.id(), month);
        if (created == null) {
            return new RecurringBillSummary(b, perPerson, exact, "Not created yet", false);
        }
        if (created.deleted()) {
            return new RecurringBillSummary(b, perPerson, exact, "Skipped this month", false);
        }
        LocalDate due = b.dueDateIn(month);
        if (!today().isAfter(due)) {
            return new RecurringBillSummary(b, perPerson, exact, "Due " + due.format(DAY), false);
        }
        // Past the due date: anyone (except the payer) who still owes money is overdue.
        List<String> overdue = new ArrayList<>();
        for (User u : housemates) {
            if (u.getUserId() != b.payerId() && balances.get(u.getUserId()).signum() < 0) {
                overdue.add(u.getFullName());
            }
        }
        if (overdue.isEmpty()) {
            return new RecurringBillSummary(b, perPerson, exact, "All settled", false);
        }
        return new RecurringBillSummary(b, perPerson, exact, "Overdue: " + String.join(", ", overdue), true);
    }

    /** Choices for the screen's Category box. */
    public List<Category> getCategories() throws SQLException {
        return categoryDAO.findByHouse(Session.getCurrentUser().getHouseId());
    }

    /** Choices for the screen's Paid by box: current housemates. */
    public List<User> getHousemates() throws SQLException {
        return userDAO.findActiveByHouse(Session.getCurrentUser().getHouseId());
    }

    /**
     * Housemates who still owe money after the due date of any recurring bill this month.
     * Dashboards can use this to show an "Overdue" warning.
     */
    public List<String> getOverdueHousemates() throws SQLException {
        List<String> names = new ArrayList<>();
        for (RecurringBillSummary s : getBills()) {
            if (s.overdue()) {
                for (String name : s.thisMonth().substring("Overdue: ".length()).split(", ")) {
                    if (!names.contains(name)) {
                        names.add(name);
                    }
                }
            }
        }
        return names;
    }

    // ------------------------------------------------------------- add / edit / remove

    /**
     * Adds a bill. If it starts this month, this month's expense is created straight away.
     * Returns the new bill's id.
     */
    public int addBill(String name, String amountText, int dueDay, int categoryId, int payerId,
                       boolean startThisMonth) throws ValidationException, SQLException {
        requireAdmin();
        YearMonth start = startThisMonth ? currentMonth() : currentMonth().plusMonths(1);
        RecurringBill bill = validate(0, name, amountText, dueDay, categoryId, payerId, start);
        int id = billDAO.insert(bill);
        generateDueBills(bill.houseId());
        return id;
    }

    /** Edits a bill. Changes apply from the next month that has not been created yet. */
    public void editBill(int billId, String name, String amountText, int dueDay, int categoryId, int payerId)
            throws ValidationException, SQLException {
        requireAdmin();
        RecurringBill old = requireInMyHouse(billId);
        billDAO.update(validate(billId, name, amountText, dueDay, categoryId, payerId, old.startMonth()));
    }

    /** Soft-deletes a bill. Expenses already created from it stay in the Expense List. */
    public void removeBill(int billId) throws ValidationException, SQLException {
        requireAdmin();
        requireInMyHouse(billId);
        billDAO.softDelete(billId);
    }

    // ------------------------------------------------------------- monthly generation

    /**
     * Creates the expense for every active bill and every month (from its start month up to this month)
     * that does not have one yet. Runs when anyone logs in. Returns a line per expense created.
     * Deleting a created expense in the Expense List skips that month; it is not created again.
     */
    public List<String> generateDueBills(int houseId) throws SQLException {
        List<String> created = new ArrayList<>();
        List<User> housemates = userDAO.findActiveByHouse(houseId);
        if (housemates.isEmpty()) {
            return created;
        }
        YearMonth now = currentMonth();
        for (RecurringBill b : billDAO.findActiveByHouse(houseId)) {
            if (!isActive(b.payerId(), housemates)) {
                continue;   // payer was removed; the admin must choose a new payer first
            }
            YearMonth month = b.startMonth() == null ? now : b.startMonth();
            if (month.isBefore(now.minusMonths(MAX_CATCH_UP_MONTHS - 1))) {
                month = now.minusMonths(MAX_CATCH_UP_MONTHS - 1);
            }
            for (; !month.isAfter(now); month = month.plusMonths(1)) {
                if (billDAO.findMonthExpense(b.id(), month) != null) {
                    continue;
                }
                List<Share> shares = equalShares(b.amount(), housemates);
                String description = b.name() + " (" + month.format(MONTH) + ")";
                billDAO.createMonthExpense(b, b.dueDateIn(month), description, shares);
                created.add(description + " - RM " + b.amount().toPlainString());
            }
        }
        return created;
    }

    /** Splits equally between all current housemates, reusing the Add Expense rounding rules. */
    private List<Share> equalShares(BigDecimal amount, List<User> housemates) throws SQLException {
        Map<Integer, String> everyone = new LinkedHashMap<>();
        for (User u : housemates) {
            everyone.put(u.getUserId(), "");
        }
        try {
            return expenseController.split(amount, "EQUAL", everyone);
        } catch (ValidationException e) {
            throw new IllegalStateException(e);   // cannot happen: the list is never empty here
        }
    }

    // ------------------------------------------------------------- helpers

    private RecurringBill validate(int billId, String name, String amountText, int dueDay, int categoryId,
                                   int payerId, YearMonth start) throws ValidationException, SQLException {
        int houseId = Session.getCurrentUser().getHouseId();
        String cleanName = name == null ? "" : name.trim().replaceAll("\\s+", " ");
        if (cleanName.isEmpty()) {
            throw new ValidationException("Please enter the bill name, e.g. House Rent.");
        }
        if (cleanName.length() > MAX_NAME) {
            throw new ValidationException("Bill name must be " + MAX_NAME + " characters or fewer.");
        }
        BigDecimal amount = expenseController.parse(amountText == null ? "" : amountText.replace(",", ""),
                "Amount");
        if (dueDay < 1 || dueDay > 28) {
            throw new ValidationException("Due day must be between 1 and 28, so every month has it.");
        }
        if (categoryDAO.findHouseId(categoryId) != houseId) {
            throw new ValidationException("Please choose a category.");
        }
        User payer = userDAO.findById(payerId);
        if (payer == null || payer.getHouseId() != houseId || payer.isDeleted()) {
            throw new ValidationException("Please choose who pays this bill.");
        }
        return new RecurringBill(billId, houseId, cleanName, amount, dueDay, categoryId, null,
                payerId, null, start);
    }

    private boolean isActive(int userId, List<User> housemates) {
        for (User u : housemates) {
            if (u.getUserId() == userId) {
                return true;
            }
        }
        return false;
    }

    private void requireAdmin() throws ValidationException {
        User me = Session.getCurrentUser();
        if (me == null || !me.canManageHouseSettings()) {
            throw new ValidationException("Only the house admin can manage recurring bills.");
        }
    }

    private RecurringBill requireInMyHouse(int billId) throws ValidationException, SQLException {
        RecurringBill bill = billDAO.findById(billId);
        if (bill == null || bill.houseId() != Session.getCurrentUser().getHouseId()) {
            throw new ValidationException("Recurring bill not found in your house.");
        }
        return bill;
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private YearMonth currentMonth() {
        return YearMonth.now(clock);
    }

    /** "Dec 2026" for the month a new bill would start in, for the screen's Start choice. */
    public String monthLabel(boolean thisMonth) {
        return (thisMonth ? currentMonth() : currentMonth().plusMonths(1)).format(MONTH);
    }
}
