package splitmate.view;

import splitmate.controller.RecurringBillController;
import splitmate.model.Category;
import splitmate.model.RecurringBill;
import splitmate.model.RecurringBillSummary;
import splitmate.model.User;
import splitmate.util.ValidationException;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Admin storyboard frame 4: Recurring Bills.
 * Bills such as rent and Wi-Fi are added to Expenses automatically every month,
 * split equally between all current housemates. Overdue housemates are flagged.
 */
public class RecurringBillsFrame extends JDialog {

    private static final String[] COLUMNS =
            {"Bill", "Category", "Amount (RM)", "Due", "Paid by", "Per person (RM)", "This month"};

    private final RecurringBillController controller = new RecurringBillController();

    // --- form
    private final JTextField nameField = new JTextField(16);
    private final JTextField amountField = new JTextField(8);
    private final JSpinner dueDaySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 28, 1));
    private final JComboBox<Category> categoryBox = new JComboBox<>();
    private final JComboBox<User> payerBox = new JComboBox<>();
    private final JComboBox<String> startBox = new JComboBox<>();
    private final JButton saveButton = new JButton("Add Bill");
    private final TitledBorder formBorder = BorderFactory.createTitledBorder("Add Recurring Bill");

    // --- table
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JButton editButton = new JButton("Edit");
    private final JButton removeButton = new JButton("Remove");

    private final List<RecurringBillSummary> rows = new ArrayList<>();
    /** The bill being edited, or null when adding a new one. */
    private RecurringBill editing;

    public RecurringBillsFrame(JFrame owner) {
        super(owner, "SplitMate - Recurring Bills", true);
        buildUi();
        loadChoices();
        loadTable();
        setSize(900, 520);
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // --- Add / edit form (top)
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(formBorder);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;
        addField(form, c, 0, 0, "Bill name:", nameField);
        addField(form, c, 2, 0, "Amount (RM):", amountField);
        addField(form, c, 4, 0, "Due day:", dueDaySpinner);
        addField(form, c, 0, 1, "Category:", categoryBox);
        addField(form, c, 2, 1, "Paid by:", payerBox);
        addField(form, c, 4, 1, "Start:", startBox);

        JButton clearButton = new JButton("Clear");
        JPanel formButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        formButtons.add(saveButton);
        formButtons.add(clearButton);
        c.gridx = 1;
        c.gridy = 2;
        c.gridwidth = 5;
        form.add(formButtons, c);
        root.add(form, BorderLayout.NORTH);

        // --- Table (centre)
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(2).setCellRenderer(right);
        table.getColumnModel().getColumn(5).setCellRenderer(right);
        table.getColumnModel().getColumn(6).setCellRenderer(new StatusRenderer());
        int[] widths = {170, 100, 90, 45, 80, 105, 230};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        JPanel centre = new JPanel(new BorderLayout(0, 6));
        centre.add(new JScrollPane(table), BorderLayout.CENTER);
        centre.add(new JLabel("Each bill is added to Expenses automatically every month and split equally "
                + "between all current housemates. Edits apply from the next month."), BorderLayout.SOUTH);
        root.add(centre, BorderLayout.CENTER);

        // --- Buttons (bottom)
        JButton closeButton = new JButton("Back to Dashboard");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(editButton);
        buttons.add(removeButton);
        buttons.add(closeButton);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);

        saveButton.addActionListener(e -> doSave());
        clearButton.addActionListener(e -> clearForm());
        editButton.addActionListener(e -> startEdit());
        removeButton.addActionListener(e -> doRemove());
        closeButton.addActionListener(e -> dispose());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
    }

    private void addField(JPanel form, GridBagConstraints c, int x, int y, String label, JComponent field) {
        c.gridwidth = 1;
        c.gridx = x;
        c.gridy = y;
        form.add(new JLabel(label), c);
        c.gridx = x + 1;
        form.add(field, c);
    }

    /** Fills the Category, Paid by and Start boxes. */
    private void loadChoices() {
        try {
            categoryBox.removeAllItems();
            for (Category cat : controller.getCategories()) {
                categoryBox.addItem(cat);
            }
            payerBox.removeAllItems();
            for (User u : controller.getHousemates()) {
                payerBox.addItem(u);
            }
            startBox.removeAllItems();
            startBox.addItem("This month (" + controller.monthLabel(true) + ")");
            startBox.addItem("Next month (" + controller.monthLabel(false) + ")");
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void loadTable() {
        try {
            List<RecurringBillSummary> data = controller.getBills();
            rows.clear();
            rows.addAll(data);
            tableModel.setRowCount(0);
            for (RecurringBillSummary s : data) {
                RecurringBill b = s.bill();
                tableModel.addRow(new Object[]{
                        b.name(),
                        b.categoryName(),
                        b.amount().toPlainString(),
                        b.dueDayLabel(),
                        b.payerName(),
                        (s.exactSplit() ? "" : "≈ ") + s.perPerson().toPlainString(),
                        s.thisMonth()});
            }
            updateButtons();
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void updateButtons() {
        boolean selected = table.getSelectedRow() >= 0;
        editButton.setEnabled(selected);
        removeButton.setEnabled(selected);
    }

    private RecurringBillSummary selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtil.showWarning(this, "Please select a bill first.");
            return null;
        }
        return rows.get(row);
    }

    // ------------------------------------------------------------------ actions

    private void doSave() {
        Category category = (Category) categoryBox.getSelectedItem();
        User payer = (User) payerBox.getSelectedItem();
        int categoryId = category == null ? 0 : category.id();
        int payerId = payer == null ? 0 : payer.getUserId();
        int dueDay = (Integer) dueDaySpinner.getValue();
        try {
            if (editing == null) {
                boolean thisMonth = startBox.getSelectedIndex() == 0;
                controller.addBill(nameField.getText(), amountField.getText(), dueDay, categoryId, payerId,
                        thisMonth);
                UiUtil.showInfo(this, thisMonth
                        ? "Bill added. This month's expense has been added to the Expense List."
                        : "Bill added. It will be added to Expenses from " + controller.monthLabel(false) + ".");
            } else {
                controller.editBill(editing.id(), nameField.getText(), amountField.getText(), dueDay, categoryId,
                        payerId);
                UiUtil.showInfo(this, "Bill updated. Changes apply from the next month.\n"
                        + "To change this month's amount, edit it in the Expense List.");
            }
            clearForm();
            loadTable();
        } catch (ValidationException ex) {
            UiUtil.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    /** Copies the selected bill into the form so it can be changed. */
    private void startEdit() {
        RecurringBillSummary row = selected();
        if (row == null) {
            return;
        }
        editing = row.bill();
        nameField.setText(editing.name());
        amountField.setText(editing.amount().toPlainString());
        dueDaySpinner.setValue(editing.dueDay());
        selectById(categoryBox, editing.categoryId());
        selectById(payerBox, editing.payerId());
        startBox.setEnabled(false);
        formBorder.setTitle("Edit: " + editing.name());
        saveButton.setText("Save Changes");
        repaint();
        nameField.requestFocus();
    }

    private void clearForm() {
        editing = null;
        nameField.setText("");
        amountField.setText("");
        dueDaySpinner.setValue(1);
        if (categoryBox.getItemCount() > 0) {
            categoryBox.setSelectedIndex(0);
        }
        if (payerBox.getItemCount() > 0) {
            payerBox.setSelectedIndex(0);
        }
        startBox.setEnabled(true);
        startBox.setSelectedIndex(0);
        formBorder.setTitle("Add Recurring Bill");
        saveButton.setText("Add Bill");
        table.clearSelection();
        repaint();
    }

    private void doRemove() {
        RecurringBillSummary row = selected();
        if (row == null) {
            return;
        }
        String name = row.bill().name();
        if (!UiUtil.confirm(this, "Stop the recurring bill \"" + name + "\"?\n"
                + "Expenses already created from it stay in the Expense List.")) {
            return;
        }
        try {
            controller.removeBill(row.bill().id());
            if (editing != null && editing.id() == row.bill().id()) {
                clearForm();
            }
            loadTable();
        } catch (ValidationException ex) {
            UiUtil.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private static void selectById(JComboBox<?> box, int id) {
        for (int i = 0; i < box.getItemCount(); i++) {
            Object item = box.getItemAt(i);
            int itemId = item instanceof Category cat ? cat.id() : ((User) item).getUserId();
            if (itemId == id) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    /** Shows "Overdue: ..." in red so it stands out. */
    private static class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                String text = String.valueOf(value);
                setForeground(text.startsWith("Overdue") ? new Color(190, 30, 30)
                        : text.equals("All settled") ? new Color(0, 120, 60) : Color.DARK_GRAY);
            }
            return this;
        }
    }
}
