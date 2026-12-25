package splitmate.view;

import splitmate.controller.SettlementController;
import splitmate.model.Payment;
import splitmate.model.SettlementPlan;
import splitmate.util.ValidationException;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class SettleUpFrame extends JDialog{
	
	private static final String[] COLUMNS = {"From", "To", "Amount (RM)", "Status"};
	
	private final SettlementController controller = new SettlementController();
	
	private final JLabel statusValueLabel = new JLabel(" ");
    private final JLabel summaryLabel = new JLabel(" ");
    private final JButton markAsPaidButton = new JButton("Mark as Paid");
    
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    
    private final JTable table = new JTable(tableModel);

    private final List<Payment> rows = new ArrayList<>();

    public SettleUpFrame(JFrame owner) {
        super(owner, "SplitMate - Settle Up", true);
        buildUi();
        loadPlan();
        setSize(680, 460);
        setLocationRelativeTo(owner);
    }
    
    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // --- Header panel (title + user status + Smart Settlement summary)
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel title = UiUtil.title("Settle Up");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        statusRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel statusPrefix = new JLabel("Your Status: ");
        statusPrefix.setFont(statusPrefix.getFont().deriveFont(Font.PLAIN, 14f));
        statusValueLabel.setFont(statusValueLabel.getFont().deriveFont(Font.BOLD, 14f));
        statusRow.add(statusPrefix);
        statusRow.add(statusValueLabel);

        summaryLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        summaryLabel.setForeground(new Color(80, 80, 80));

        header.add(title);
        header.add(Box.createVerticalStrut(6));
        header.add(statusRow);
        header.add(Box.createVerticalStrut(2));
        header.add(summaryLabel);
        root.add(header, BorderLayout.NORTH);

        // --- Center panel (transfer table + Mark as Paid button)
        JPanel center = new JPanel(new BorderLayout(0, 8));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        table.getColumnModel().getColumn(2).setCellRenderer(new AmountRenderer());
        table.getColumnModel().getColumn(3).setCellRenderer(new StatusRenderer());
        center.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actionBar.add(markAsPaidButton);
        center.add(actionBar, BorderLayout.SOUTH);
        root.add(center, BorderLayout.CENTER);

        // --- Bottom navigation bar
        JPanel bottom = new JPanel(new BorderLayout());
        JButton historyButton = new JButton("Settlement History");
        JButton backButton = new JButton("Back to Dashboard");
        bottom.add(historyButton, BorderLayout.WEST);
        bottom.add(backButton, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);

        setContentPane(root);

        // --- Events
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        markAsPaidButton.addActionListener(e -> doMarkAsPaid());
        historyButton.addActionListener(e -> new SettlementHistoryDialog(this).setVisible(true));
        backButton.addActionListener(e -> dispose());
    }
    
    private void loadPlan() {
        try {
            SettlementPlan plan = controller.buildPlan();
            updateStatusBanner(plan.myBalance());
            updateSummaryText(plan.directPairCount(), plan.simplifiedCount());

            rows.clear();
            rows.addAll(plan.pendingTransfers());
            rows.addAll(plan.settledPayments());

            tableModel.setRowCount(0);
            for (Payment p : rows) {
                tableModel.addRow(new Object[]{
                        p.fromUserName(),
                        p.toUserName(),
                        p.amount(),
                        p.isPaid() ? "Settled" : "Pending"
                });
            }
            updateButtons();
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }
    
    
    private void updateStatusBanner(BigDecimal balance) {
        if (balance.signum() < 0) {
            statusValueLabel.setText("You owe RM " + balance.abs().toPlainString());
            statusValueLabel.setForeground(new Color(190, 30, 30));
        } else if (balance.signum() > 0) {
            statusValueLabel.setText("You are owed RM " + balance.toPlainString());
            statusValueLabel.setForeground(new Color(0, 128, 64));
        } else {
            statusValueLabel.setText("All Settled (RM 0.00)");
            statusValueLabel.setForeground(new Color(0, 128, 64));
        }
    }
    
    private void updateSummaryText(int directPairs, int simplifiedCount) {
        if (simplifiedCount == 0) {
            summaryLabel.setText("All housemate balances are settled! No pending transfers.");
        } else if (directPairs > simplifiedCount) {
            String pWord = simplifiedCount == 1 ? "payment" : "payments";
            summaryLabel.setText("Simplified from " + directPairs + " transfers to "
                    + simplifiedCount + " " + pWord + " using Smart Settlement");
        } else {
            String pWord = simplifiedCount == 1 ? "payment" : "payments";
            summaryLabel.setText(simplifiedCount + " " + pWord
                    + " needed to settle all balances using Smart Settlement");
        }
    }
    
    private void updateButtons() {
        int idx = table.getSelectedRow();
        boolean canPay = idx >= 0 && !rows.get(idx).isPaid();
        markAsPaidButton.setEnabled(canPay);
    }
    
    private void doMarkAsPaid() {
        int idx = table.getSelectedRow();
        if (idx < 0) {
            UiUtil.showWarning(this, "Please select a pending transfer first.");
            return;
        }
        Payment selected = rows.get(idx);
        String msg = "Mark this payment as paid?\n\n"
                + selected.fromUserName() + " pays " + selected.toUserName()
                + " RM " + selected.amount().toPlainString();
        if (!UiUtil.confirm(this, msg)) {
            return;
        }
        try {
            controller.markAsPaid(selected);
            UiUtil.showInfo(this, "Payment recorded and balances updated.");
            loadPlan();
        } catch (ValidationException ex) {
            UiUtil.showWarning(this, ex.getMessage());
            loadPlan();
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }
    
    private static class AmountRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(SwingConstants.RIGHT);
            if (value instanceof BigDecimal amt) {
                setText(amt.toPlainString());
            }
            return this;
        }
    }
    
    private static class StatusRenderer extends DefaultTableCellRenderer {
        private static final Color SETTLED_BG = new Color(212, 244, 221);
        private static final Color SETTLED_FG = new Color(0, 110, 50);

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String text = value == null ? "" : value.toString();
            if (!isSelected) {
                if ("Settled".equalsIgnoreCase(text)) {
                    setBackground(SETTLED_BG);
                    setForeground(SETTLED_FG);
                } else {
                    setBackground(table.getBackground());
                    setForeground(new Color(160, 90, 0));
                }
            }
            return this;
        }
    }

}
