package splitmate.view;

import splitmate.model.User;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Small pop-up for editing a housemate's name, username and (optionally) password. */
public class HousemateFormDialog extends JDialog {

    private final JTextField nameField = new JTextField(18);
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private boolean saved;

    public HousemateFormDialog(Window owner, User user) {
        super(owner, "Edit Housemate", ModalityType.APPLICATION_MODAL);
        nameField.setText(user.getFullName());
        usernameField.setText(user.getUsername());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;
        addRow(form, c, 0, "Name:", nameField);
        addRow(form, c, 1, "Username:", usernameField);
        addRow(form, c, 2, "New password:", passwordField);
        c.gridx = 1;
        c.gridy = 3;
        form.add(new JLabel("<html><small>Leave blank to keep the current password.</small></html>"), c);

        JButton save = new JButton("Save");
        JButton cancel = new JButton("Cancel");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(save);
        buttons.add(cancel);

        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);

        save.addActionListener(e -> {
            saved = true;
            dispose();
        });
        cancel.addActionListener(e -> dispose());

        pack();
        setLocationRelativeTo(owner);
    }

    private void addRow(JPanel form, GridBagConstraints c, int row, String label,
                        javax.swing.JComponent field) {
        c.gridx = 0;
        c.gridy = row;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        form.add(field, c);
    }

    public boolean isSaved() {
        return saved;
    }

    public String getFullName() {
        return nameField.getText();
    }

    public String getUsername() {
        return usernameField.getText();
    }

    public char[] getNewPassword() {
        return passwordField.getPassword();
    }
}
