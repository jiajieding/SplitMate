package splitmate.view;

import splitmate.controller.ExpenseController;
import splitmate.dao.CategoryDAO;
import splitmate.model.*;
import splitmate.util.Session;
import java.awt.*;
import java.sql.SQLException;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Expense List with search, add and edit. */
public class ExpenseListFrame extends JDialog {
    private final ExpenseController controller = new ExpenseController();
    private final JTextField search = new JTextField(20);
    private final JComboBox<Category> filter = new JComboBox<>();
    private List<Expense> rows = new ArrayList<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Date", "Description", "Category", "Paid by", "Amount (RM)", "Split"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public ExpenseListFrame(JFrame owner) {
        super(owner, "SplitMate - Expenses", true);
        JButton find = new JButton("Search");
        JButton add = new JButton("Add Expense");
        JButton edit = new JButton("Edit");
        JButton delete = new JButton("Delete");
        filter.addItem(new Category(0, "All"));
        try {
            new CategoryDAO().findByHouse(Session.getCurrentUser().getHouseId()).forEach(filter::addItem);
        } catch (SQLException ex) {
            UiUtil.showDbError(owner, ex);
        }
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JComponent c : new JComponent[]{search, find, new JLabel("Category:"), filter, add, edit, delete}) top.add(c);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        find.addActionListener(e -> reload());
        search.addActionListener(e -> reload());
        add.addActionListener(e -> open(null));
        edit.addActionListener(e -> {
            Expense x = selected();
            if (x != null) open(x);
        });
        delete.addActionListener(e -> {
            Expense x = selected();
            if (x == null || !UiUtil.confirm(this, "Delete \"" + x.description() + "\"?")) return;
            try {
                controller.delete(x.id());
                reload();
            } catch (SQLException ex) {
                UiUtil.showDbError(this, ex);
            }
        });
        filter.addActionListener(e -> reload());
        reload();
        setSize(880, 420);
        setLocationRelativeTo(owner);
    }

    /** The selected expense, or null if none or the user may not change it. */
    private Expense selected() {
        int i = table.getSelectedRow();
        if (i < 0) {
            UiUtil.showWarning(this, "Select an expense first.");
            return null;
        }
        User me = Session.getCurrentUser();
        if (rows.get(i).paidBy() != me.getUserId() && !me.canManageHousemates()) {
            UiUtil.showWarning(this, "Only the payer or the House Admin can change this.");
            return null;
        }
        return rows.get(i);
    }

    private void open(Expense expense) {
        try {
            new ExpenseDialog(this, expense).setVisible(true);
            reload();
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void reload() {
        try {
            rows = controller.search(Session.getCurrentUser().getHouseId(), search.getText());
            int category = ((Category) filter.getSelectedItem()).id();
            if (category != 0) rows = rows.stream().filter(x -> x.categoryId() == category).toList();
            model.setRowCount(0);
            for (Expense e : rows) {
                model.addRow(new Object[]{e.date(), e.description(), e.categoryName(),
                        e.paidByName(), e.amount(), e.splitType()});
            }
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }
}
