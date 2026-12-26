package splitmate.view;

import splitmate.controller.CategoryController;
import splitmate.model.Category;
import splitmate.util.ValidationException;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * Admin storyboard frame 5: Manage Categories.
 * Add, rename and soft-delete the categories used by expenses and recurring bills.
 */
public class ManageCategoriesFrame extends JDialog {

    private final CategoryController controller = new CategoryController();

    private final JTextField nameField = new JTextField(18);
    private final DefaultTableModel tableModel =
            new DefaultTableModel(new String[]{"Category", "Used in expenses"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
    private final JTable table = new JTable(tableModel);
    private final JButton renameButton = new JButton("Rename");
    private final JButton removeButton = new JButton("Remove");

    /** The categories behind the table rows, in order. */
    private final List<Category> rows = new ArrayList<>();

    public ManageCategoriesFrame(JFrame owner) {
        super(owner, "SplitMate - Manage Categories", true);
        buildUi();
        loadTable();
        setSize(460, 420);
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel addPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        addPanel.setBorder(BorderFactory.createTitledBorder("Add Category"));
        JButton addButton = new JButton("Add");
        addPanel.add(new JLabel("Name:"));
        addPanel.add(nameField);
        addPanel.add(addButton);
        root.add(addPanel, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        root.add(new JScrollPane(table), BorderLayout.CENTER);

        JButton closeButton = new JButton("Back to Dashboard");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(renameButton);
        buttons.add(removeButton);
        buttons.add(closeButton);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);

        addButton.addActionListener(e -> doAdd());
        nameField.addActionListener(e -> doAdd());   // Enter key adds
        renameButton.addActionListener(e -> doRename());
        removeButton.addActionListener(e -> doRemove());
        closeButton.addActionListener(e -> dispose());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
    }

    private void loadTable() {
        try {
            Map<Category, Integer> data = controller.getCategoriesWithUsage();
            rows.clear();
            tableModel.setRowCount(0);
            for (Map.Entry<Category, Integer> entry : data.entrySet()) {
                rows.add(entry.getKey());
                tableModel.addRow(new Object[]{entry.getKey().name(), entry.getValue()});
            }
            updateButtons();
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void updateButtons() {
        boolean selected = table.getSelectedRow() >= 0;
        renameButton.setEnabled(selected);
        removeButton.setEnabled(selected);
    }

    private Category selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtil.showWarning(this, "Please select a category first.");
            return null;
        }
        return rows.get(row);
    }

    private void doAdd() {
        try {
            controller.addCategory(nameField.getText());
            nameField.setText("");
            loadTable();
        } catch (ValidationException ex) {
            UiUtil.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void doRename() {
        Category category = selected();
        if (category == null) {
            return;
        }
        String newName = (String) JOptionPane.showInputDialog(this, "New name for \"" + category.name() + "\":",
                "Rename Category", JOptionPane.PLAIN_MESSAGE, null, null, category.name());
        if (newName == null) {
            return;   // cancelled
        }
        try {
            controller.renameCategory(category.id(), newName);
            loadTable();
        } catch (ValidationException ex) {
            UiUtil.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void doRemove() {
        Category category = selected();
        if (category == null) {
            return;
        }
        if (!UiUtil.confirm(this, "Remove the category \"" + category.name() + "\"?\n"
                + "Existing expenses keep this category name.")) {
            return;
        }
        try {
            controller.removeCategory(category.id());
            loadTable();
        } catch (ValidationException ex) {
            UiUtil.showWarning(this, ex.getMessage());
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }
}
