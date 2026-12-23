package splitmate.controller;

import splitmate.dao.ExpenseDAO;
import splitmate.model.*;
import splitmate.util.ValidationException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.*;

/** Validation and split calculation. */
public class ExpenseController {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal CENT = new BigDecimal("0.01");
    private final ExpenseDAO dao = new ExpenseDAO();

    public BigDecimal parse(String text, String name) throws ValidationException {
        try {
            BigDecimal v = new BigDecimal(text.trim()).setScale(2, RoundingMode.UNNECESSARY);
            if (v.signum() > 0 && v.compareTo(new BigDecimal("99999999.99")) <= 0) return v;
        } catch (NumberFormatException | ArithmeticException ex) {
            // fall through to the message below
        }
        throw new ValidationException(name + " must be a positive number with at most 2 decimals.");
    }

    /** input: userId to typed value (ignored for EQUAL). */
    public List<Share> split(BigDecimal total, String type, Map<Integer, String> input)
            throws ValidationException {
        if (input.isEmpty()) throw new ValidationException("Select at least one housemate.");
        List<Integer> ids = new ArrayList<>(input.keySet());
        BigDecimal[] amounts = new BigDecimal[ids.size()];
        BigDecimal[] percents = new BigDecimal[ids.size()];
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < ids.size(); i++) {
            if (type.equals("EQUAL")) {
                amounts[i] = total.divide(BigDecimal.valueOf(ids.size()), 2, RoundingMode.DOWN);
            } else if (type.equals("CUSTOM")) {
                amounts[i] = parse(input.get(ids.get(i)), "Each amount");
                sum = sum.add(amounts[i]);
            } else {
                percents[i] = parse(input.get(ids.get(i)), "Each percentage");
                sum = sum.add(percents[i]);
                amounts[i] = total.multiply(percents[i]).divide(HUNDRED, 2, RoundingMode.DOWN);
            }
        }
        if (type.equals("CUSTOM") && sum.compareTo(total) != 0)
            throw new ValidationException("Amounts add up to " + sum + " but the total is " + total + ".");
        if (type.equals("PERCENTAGE") && sum.compareTo(HUNDRED) != 0)
            throw new ValidationException("Percentages add up to " + sum + ", not 100.");

        // Give leftover cents out one at a time, so shares always equal the total.
        BigDecimal left = total.subtract(Arrays.stream(amounts).reduce(BigDecimal.ZERO, BigDecimal::add));
        for (int i = 0; left.signum() > 0; i++) {
            amounts[i] = amounts[i].add(CENT);
            left = left.subtract(CENT);
        }
        List<Share> shares = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) shares.add(new Share(ids.get(i), amounts[i], percents[i]));
        return shares;
    }

    public void save(Expense e, List<Share> shares) throws ValidationException, SQLException {
        if (e.description().isEmpty() || e.description().length() > 150)
            throw new ValidationException("Description is required (max 150 characters).");
        dao.save(e, shares);
    }

    public void delete(int expenseId) throws SQLException {
        dao.softDelete(expenseId);
    }

    public List<Expense> search(int houseId, String keyword) throws SQLException {
        return dao.search(houseId, keyword.trim());
    }

    public List<Share> shares(int expenseId) throws SQLException {
        return dao.findShares(expenseId);
    }
}
