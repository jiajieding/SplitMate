package splitmate.view;

import splitmate.controller.SettlementController;
import splitmate.model.Payment;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class SettlementHistoryDialog extends JDialog{
	
	private static final String[] COLUMNS = {"Date Paid", "From", "To", "Amount (RM)", "Status"};
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final SettlementController controller = new SettlementController();
    private final JTextField searchField = new JTextField(18);
    private final JLabel totalLabel = new JLabel(" ");
    
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    
    private final JTable table = new JTable(model);

    public SettlementHistoryDialog(JDialog owner) {
        super(owner, "SplitMate - Settlement History", true);
        buildUi();
        loadHistory();
        setSize(660, 400);
        setLocationRelativeTo(owner);
    }
    
    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton searchButton = new JButton("Search");
        top.add(new JLabel("Search housemate:"));
        top.add(searchField);
        top.add(searchButton);
        root.add(top, BorderLayout.NORTH);

        table.setRowHeight(24);
        DefaultTableCellRenderer rightAlign = new DefaultTableCellRenderer();
        rightAlign.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(3).setCellRenderer(rightAlign);
        root.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        JButton closeButton = new JButton("Close");
        bottom.add(totalLabel, BorderLayout.WEST);
        bottom.add(closeButton, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);

        setContentPane(root);

        searchButton.addActionListener(e -> loadHistory());
        searchField.addActionListener(e -> loadHistory());
        closeButton.addActionListener(e -> dispose());
    }
    
    private void loadHistory() {
        try {
            List<Payment> history = controller.searchHistory(searchField.getText());
            model.setRowCount(0);
            BigDecimal total = BigDecimal.ZERO;
            for (Payment p : history) {
                String dateStr = p.paidAt() == null ? "-" : p.paidAt().format(FMT);
                model.addRow(new Object[]{
                        dateStr,
                        p.fromUserName(),
                        p.toUserName(),
                        p.amount().toPlainString(),
                        "Settled"
                });
                total = total.add(p.amount());
            }
            totalLabel.setText(history.size() + " settled payment(s)  |  Total: RM "
                    + total.setScale(2).toPlainString());
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

}
