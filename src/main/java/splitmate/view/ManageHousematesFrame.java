package splitmate.view;

import splitmate.controller.HousemateController;
import splitmate.model.HousemateSummary;
import splitmate.model.User;
import splitmate.util.ValidationException;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Admin storyboard frame 3: Manage Housemates.
 * Add, search, edit and soft-delete (remove) housemates; view and restore former ones.
 */
public class ManageHousematesFrame extends JDialog {

    private static final String[] COLUMNS = {"Name", "Username", "Role", "Balance (RM)", "Status"};

    private final HousemateController controller = new HousemateController();

    private final JTextField nameField = new JTextField(12);
    private final JTextField usernameField = new JTextField(10);
    private final JPasswordField tempPasswordField = new JPasswordField(10);
    private final JTextField searchField = new JTextField(16);
    private final JCheckBox showFormer = new JCheckBox("Show former housemates");

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);

    private final JButton editButton = new JButton("Edit");
    private final JButton removeButton = new JButton("Remove");
    private final JButton restoreButton = new JButton("Restore");

    /** The users behind the table rows, in model order. */
    private final List<HousemateSummary> rows = new ArrayList<>();

    public ManageHousematesFrame(JFrame owner) {
        super(owner, "SplitMate - Manage Housemates", true);
        buildUi();
        loadTable();
        setSize(720, 480);
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // --- Add Housemate panel (top)
        JPanel addPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        addPanel.setBorder(BorderFactory.createTitledBorder("Add Housemate"));
        JButton addButton = new JButton("Add");
        addPanel.add(new JLabel("Name:"));
        addPanel.add(nameField);
        addPanel.add(new JLabel("Username:"));
        addPanel.add(usernameField);
        addPanel.add(new JLabel("Temp password:"));
        addPanel.add(tempPasswordField);
        addPanel.add(addButton);
        root.add(addPanel, BorderLayout.NORTH);

        // --- Search + table (centre)
        JPanel centre = new JPanel(new BorderLayout(0, 6));
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        searchBar.add(new JLabel("Search:"));
        searchBar.add(searchField);
        searchBar.add(showFormer);
        centre.add(searchBar, BorderLayout.NORTH);

        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(3).setCellRenderer(new BalanceRenderer());
        centre.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(centre, BorderLayout.CENTER);

        // --- Buttons (bottom)
        JButton closeButton = new JButton("Back to Dashboard");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(editButton);
        buttons.add(removeButton);
        buttons.add(restoreButton);
        buttons.add(closeButton);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);

        // --- Events
        addButton.addActionListener(e -> doAdd());
        editButton.addActionListener(e -> doEdit());
        removeButton.addActionListener(e -> doRemove());
        restoreButton.addActionListener(e -> doRestore());
        closeButton.addActionListener(e -> dispose());
        showFormer.addActionListener(e -> loadTable());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applySearch();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applySearch();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applySearch();
            }
        });
    }

    /** Reloads the table from the database. */
    private void loadTable() {
        try {
            List<HousemateSummary> data = showFormer.isSelected()
                    ? controller.getFormerHousemates()
                    : controller.getHousemates();
            rows.clear();
            rows.addAll(data);
            tableModel.setRowCount(0);
            for (HousemateSummary s : data) {
                User u = s.user();
                tableModel.addRow(new Object[]{
                        u.getFullName(),
                        u.getUsername(),
                        u.getRole().name(),
                        s.balance(),
                        s.getStatus()});
            }
            updateButtons();
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void applySearch() {
        String text = searchField.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            // Search the Name and Username columns, ignoring case.
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text), 0, 1));
        }
    }

    private void updateButtons() {
        boolean selected = table.getSelectedRow() >= 0;
        boolean former = showFormer.isSelected();
        editButton.setEnabled(selected && !former);
        removeButton.setEnabled(selected && !former);
        restoreButton.setEnabled(selected && former);
    }

    private HousemateSummary selected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiUtil.showWarning(this, "Please select a housemate first.");
            return null;
        }
        return rows.get(table.convertRowIndexToModel(viewRow));
    }

    // ------------------------------------------------------------------ actions

    private void doAdd() {
        try {
            controller.addHousemate(nameField.getText(), usernameField.getText(),
                    tempPasswordField.getPassword());
            UiUtil.showInfo(this, nameField.getText().trim() + " has been added to the house.");
            nameField.setText("");
            usernameField.setText("");
            tempPasswordField.setText("");
            loadTable();
        } catch (ValidationException ex) {
            UiUtil.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void doEdit() {
        HousemateSummary row = selected();
        if (row == null) {
            return;
        }
        HousemateFormDialog dialog = new HousemateFormDialog(this, row.user());
        dialog.setVisible(true);
        if (!dialog.isSaved()) {
            return;
        }
        try {
            controller.editHousemate(row.user().getUserId(), dialog.getFullName(),
                    dialog.getUsername(), dialog.getNewPassword());
            UiUtil.showInfo(this, "Housemate details updated.");
        } catch (ValidationException ex) {
            UiUtil.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
        loadTable();
    }

    private void doRemove() {
        HousemateSummary row = selected();
        if (row == null) {
            return;
        }
        String name = row.user().getFullName();
        if (!UiUtil.confirm(this, "Remove " + name + " from the house?\n"
                + "Their past expenses will stay in the records.")) {
            return;
        }
        try {
            controller.removeHousemate(row.user().getUserId());
            UiUtil.showInfo(this, name + " has been removed.");
            loadTable();
        } catch (ValidationException ex) {
            UiUtil.showWarning(this, ex.getMessage()); // e.g. unsettled balance
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void doRestore() {
        HousemateSummary row = selected();
        if (row == null) {
            return;
        }
        try {
            controller.restoreHousemate(row.user().getUserId());
            UiUtil.showInfo(this, row.user().getFullName() + " is back in the house.");
            loadTable();
        } catch (ValidationException ex) {
            UiUtil.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    /** Shows balances right-aligned: red when they owe, green when owed. */
    private static class BalanceRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(SwingConstants.RIGHT);
            if (value instanceof java.math.BigDecimal b) {
                setText((b.signum() > 0 ? "+" : "") + b.toPlainString());
                if (!isSelected) {
                    setForeground(b.signum() < 0 ? new Color(190, 30, 30)
                            : b.signum() > 0 ? new Color(0, 120, 60) : Color.DARK_GRAY);
                }
            }
            return this;
        }
    }
}
