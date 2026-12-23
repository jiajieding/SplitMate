package splitmate.controller;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.Map;
import java.util.List;
import splitmate.model.ReportExpense;
import splitmate.dao.ReportDAO;
import splitmate.dao.BalanceDAO;
import splitmate.dao.UserDAO;
import splitmate.model.User;
import splitmate.util.Session;
import splitmate.util.ValidationException;

public class ReportController {

	private final ReportDAO reportDAO = new ReportDAO();
	private final BalanceDAO balanceDAO = new BalanceDAO();
	private final UserDAO userDAO = new UserDAO();

	private int getHouseId() throws ValidationException {

		if (Session.getCurrentUser() == null) {
			throw new ValidationException("Please log in first.");
		}

		return Session.getCurrentUser().getHouseId();
	}

	public BigDecimal getMonthlySpending(YearMonth month) throws ValidationException {

		try {
			return reportDAO.getMonthlySpending(getHouseId(), month);

		} catch (SQLException e) {
			throw new ValidationException("Unable to load monthly spending.");
		}
	}

	public Map<String, BigDecimal> getCategorySpending(YearMonth month) throws ValidationException {

		try {
			return reportDAO.getCategorySpending(getHouseId(), month);

		} catch (SQLException e) {
			throw new ValidationException("Unable to load category spending.");
		}
	}

	public Map<String, BigDecimal> getHousemateContributions(YearMonth month) throws ValidationException {

		try {
			return reportDAO.getHousemateContributions(getHouseId(), month);

		} catch (SQLException e) {
			throw new ValidationException("Unable to load contributions.");
		}
	}

	public int getActiveMemberCount() throws ValidationException {

		try {
			return userDAO.findActiveByHouse(getHouseId()).size();

		} catch (SQLException e) {
			throw new ValidationException("Unable to load members.");
		}
	}

	public BigDecimal getTotalOutstanding() throws ValidationException {

		BigDecimal total = BigDecimal.ZERO;

		try {
			List<User> users = userDAO.findActiveByHouse(getHouseId());

			for (User user : users) {

				BigDecimal balance = balanceDAO.getNetBalance(user.getUserId());

				if (balance.signum() < 0) {
					total = total.add(balance.abs());
				}
			}

			return total;

		} catch (SQLException e) {
			throw new ValidationException("Unable to load outstanding balances.");
		}
	}

	public BigDecimal getPersonalBalance() throws ValidationException {

		getHouseId();

		try {
			return balanceDAO.getNetBalance(Session.getCurrentUser().getUserId());

		} catch (SQLException e) {
			throw new ValidationException("Unable to load personal balance.");
		}
	}

	public List<ReportExpense> getRecentExpenses(YearMonth month) throws ValidationException {

		try {
			return reportDAO.getRecentExpenses(getHouseId(), month);

		} catch (SQLException e) {
			throw new ValidationException("Unable to load recent expenses.");
		}
	}
}