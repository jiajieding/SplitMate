package splitmate.controller;

import splitmate.dao.BalanceDAO;
import splitmate.dao.PaymentDAO;
import splitmate.dao.UserDAO;
import splitmate.model.Payment;
import splitmate.model.SettlementPlan;
import splitmate.model.User;
import splitmate.util.Session;
import splitmate.util.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SettlementController {
	private static final BigDecimal ONE_CENT = new BigDecimal("0.01");

    private final UserDAO userDAO = new UserDAO();
    private final BalanceDAO balanceDAO = new BalanceDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();
    
    public SettlementPlan buildPlan() throws SQLException {
        User me = Session.getCurrentUser();
        int houseId = me.getHouseId();

        // Include active housemates plus any former housemates who might still have a non-zero balance
        List<User> allUsers = new ArrayList<>();
        allUsers.addAll(userDAO.findActiveByHouse(houseId));
        allUsers.addAll(userDAO.findDeletedByHouse(houseId));

        Map<Integer, BigDecimal> balances = new HashMap<>();
        for (User u : allUsers) {
            balances.put(u.getUserId(), balanceDAO.getNetBalance(u.getUserId()));
        }

        BigDecimal myBalance = balances.getOrDefault(
                me.getUserId(), BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));

        List<Payment> pending = calculateSmartSettlement(houseId, allUsers, balances);
        List<Payment> settled = paymentDAO.findPaidByHouse(houseId);

        int directPairs = Math.max(paymentDAO.countDirectDebtPairs(houseId), pending.size());
        return new SettlementPlan(myBalance, directPairs, pending.size(), pending, settled);
    }
    
    public List<Payment> calculateSmartSettlement(
    		int houseId,
            List<User> users,
            Map<Integer, BigDecimal> balances) {
    			List<BalanceEntry> debtors = new ArrayList<>();
    			List<BalanceEntry> creditors = new ArrayList<>();

    			for (User u : users) {
    				BigDecimal bal = balances.getOrDefault(u.getUserId(), BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    				if (bal.compareTo(ONE_CENT) >= 0) {
    						creditors.add(new BalanceEntry(u, bal));
    					} else if (bal.negate().compareTo(ONE_CENT) >= 0) {
    							debtors.add(new BalanceEntry(u, bal.negate()));
    					}
    			}

    			Comparator<BalanceEntry> largestFirst = Comparator.comparing((BalanceEntry e) -> e.amount).reversed().thenComparingInt(e -> e.user.getUserId());

    			List<Payment> transfers = new ArrayList<>();

    			while (!debtors.isEmpty() && !creditors.isEmpty()) {
    					debtors.sort(largestFirst);
    					creditors.sort(largestFirst);

    					BalanceEntry debtor = debtors.get(0);
    					BalanceEntry creditor = creditors.get(0);

    					BigDecimal transferAmount = debtor.amount.min(creditor.amount).setScale(2, RoundingMode.HALF_UP);

    					if (transferAmount.compareTo(ONE_CENT) >= 0) {
    						transfers.add(new Payment(
    								0,
    								houseId,
    								debtor.user.getUserId(),
    								debtor.user.getFullName(),
    								creditor.user.getUserId(),
    								creditor.user.getFullName(),
    								transferAmount,
    								"PENDING",
    								null
    								));
    						}

    						debtor.amount = debtor.amount.subtract(transferAmount);
    						creditor.amount = creditor.amount.subtract(transferAmount);

    						if (debtor.amount.compareTo(ONE_CENT) < 0) {
    							debtors.remove(0);
    						}
    						if (creditor.amount.compareTo(ONE_CENT) < 0) {
    							creditors.remove(0);
    						}
    				}

    				return transfers;
    		}
    
    public void markAsPaid(Payment transfer) throws ValidationException, SQLException {
        if (transfer == null) {
            throw new ValidationException("Please select a pending transfer first.");
        }
        if (transfer.isPaid()) {
            throw new ValidationException("This transfer has already been marked as paid.");
        }
        if (transfer.amount() == null || transfer.amount().compareTo(ONE_CENT) < 0) {
            throw new ValidationException("Transfer amount must be greater than RM 0.00.");
        }

        User me = Session.getCurrentUser();
        boolean allowed = me.getUserId() == transfer.fromUserId()
                || me.getUserId() == transfer.toUserId()
                || me.canManageHousemates();
        if (!allowed) {
            throw new ValidationException(
                    "Only the payer, the receiver, or the House Admin can mark this transfer as paid.");
        }

        // Verify balances are still unsettled before recording the payment
        BigDecimal debtorBal = balanceDAO.getNetBalance(transfer.fromUserId());
        BigDecimal creditorBal = balanceDAO.getNetBalance(transfer.toUserId());
        if (debtorBal.compareTo(BigDecimal.ZERO) >= 0 || creditorBal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Balances have already changed. Please review the updated table.");
        }

        paymentDAO.insertPaid(
                me.getHouseId(),
                transfer.fromUserId(),
                transfer.toUserId(),
                transfer.amount()
        );
    }
    
    public List<Payment> searchHistory(String keyword) throws SQLException {
        int houseId = Session.getCurrentUser().getHouseId();
        return paymentDAO.searchPaidByHouse(houseId, keyword);
    }

    private static class BalanceEntry {
        final User user;
        BigDecimal amount;

        BalanceEntry(User user, BigDecimal amount) {
            this.user = user;
            this.amount = amount;
        }
    }
}
