package splitmate.view;

import splitmate.controller.ExpenseController;
import splitmate.dao.*;
import splitmate.model.*;
import splitmate.util.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Add Expense screen, also used to edit (pass the old expense). */
public class ExpenseDialog extends JDialog {
    private final ExpenseController controller = new ExpenseController();
    private final Expense old;
    private final JTextField description = new JTextField();
    private final JTextField amount = new JTextField();
    private final JTextField date = new JTextField(LocalDate.now().toString());
    private final JComboBox<User> paidBy = new JComboBox<>();
    private final JComboBox<Category> category = new JComboBox<>();
    private final JComboBox<String> type = new JComboBox<>(new String[]{"EQUAL", "CUSTOM", "PERCENTAGE"});
    private final List<User> people = new ArrayList<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Include", "Housemate", "Amount (RM) or %"}, 0) {
        @Override
        public Class<?> getColumnClass(int c) {
            return c == 0 ? Boolean.class : String.class;
        }
        @Override
        public boolean isCellEditable(int r, int c) {
            return c == 0 || (c == 2 && !"EQUAL".equals(type.getSelectedItem()));
        }
    };
    private final JTable table = new JTable(model);

    public ExpenseDialog(Window owner, Expense old) throws SQLException {
        super(owner, old == null ? "Add Expense" : "Edit Expense", ModalityType.APPLICATION_MODAL);
        this.old = old;
        User me = Session.getCurrentUser();
        Map<Integer, Share> saved = new HashMap<>();
        if (old != null) {
            for (Share s : controller.shares(old.id())) saved.put(s.userId(), s);
        }
        UserDAO users = new UserDAO();
        people.addAll(users.findActiveByHouse(me.getHouseId()));
        for (User u : users.findDeletedByHouse(me.getHouseId())) {   // keep former housemates already involved
            if (old != null && (saved.containsKey(u.getUserId()) || old.paidBy() == u.getUserId())) people.add(u);
        }
        for (User u : people) {
            paidBy.addItem(u);
            if (u.getUserId() == (old == null ? me.getUserId() : old.paidBy())) paidBy.setSelectedItem(u);
            Share s = saved.get(u.getUserId());
            String value = s == null ? "" : String.valueOf(s.percentage() != null ? s.percentage() : s.amount());
            model.addRow(new Object[]{old == null || s != null, u.getFullName(), value});
        }
        for (Category c : new CategoryDAO().findByHouse(me.getHouseId())) {
            category.addItem(c);
            if (old != null && c.id() == old.categoryId()) category.setSelectedItem(c);
        }
        if (old != null) {
            description.setText(old.description());
            amount.setText(old.amount().toString());
            date.setText(old.date().toString());
            type.setSelectedItem(old.splitType());
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        Object[] fields = {"Description", description, "Amount (RM)", amount, "Date (YYYY-MM-DD)", date,
                "Paid by", paidBy, "Category", category, "Split type", type};
        for (Object f : fields) form.add(f instanceof String s ? new JLabel(s) : (Component) f);
        JButton save = new JButton("Save");
        save.addActionListener(e -> save());
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.add(form, BorderLayout.NORTH);
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(save, BorderLayout.SOUTH);
        setContentPane(root);
        setSize(480, 500);
        setLocationRelativeTo(owner);
    }

    private void save() {
        if (table.isEditing()) table.getCellEditor().stopCellEditing();
        try {
            Map<Integer, String> input = new LinkedHashMap<>();
            for (int i = 0; i < people.size(); i++) {
                if ((Boolean) model.getValueAt(i, 0))
                    input.put(people.get(i).getUserId(), (String) model.getValueAt(i, 2));
            }
            Category c = (Category) category.getSelectedItem();
            if (c == null) throw new ValidationException("No category found for this house.");
            var total = controller.parse(amount.getText(), "Amount");
            String split = (String) type.getSelectedItem();
            var shares = controller.split(total, split, input);
            controller.save(new Expense(old == null ? 0 : old.id(), Session.getCurrentUser().getHouseId(),
                    ((User) paidBy.getSelectedItem()).getUserId(), null, c.id(), null,
                    description.getText().trim(), total, LocalDate.parse(date.getText().trim()), split), shares);
            dispose();
        } catch (ValidationException ex) {
            UiUtil.showWarning(this, ex.getMessage());
        } catch (DateTimeParseException ex) {
            UiUtil.showWarning(this, "Date must look like 2026-12-22.");
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }
}
