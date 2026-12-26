package splitmate.view;

import splitmate.controller.LoginController;
import splitmate.controller.RecurringBillController;
import splitmate.model.User;
import splitmate.util.ValidationException;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/** Storyboard frame 1 (both users): the shared Log In screen. */
public class LoginFrame extends JFrame {

    private final LoginController controller = new LoginController();
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);

    public LoginFrame() {
        super("SplitMate - Log In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        buildUi();
        pack();
        setSize(460, 360);
        setLocationRelativeTo(null);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(BorderFactory.createEmptyBorder(24, 40, 20, 40));

        JLabel appName = new JLabel("SplitMate", SwingConstants.CENTER);
        appName.setFont(appName.getFont().deriveFont(Font.BOLD, 26f));
        root.add(appName, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Login"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("Username:"), c);
        c.gridx = 1;
        form.add(usernameField, c);

        c.gridx = 0;
        c.gridy = 1;
        form.add(new JLabel("Password:"), c);
        c.gridx = 1;
        form.add(passwordField, c);

        JButton loginButton = new JButton("Log In");
        JButton cancelButton = new JButton("Cancel");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        buttons.add(loginButton);
        buttons.add(cancelButton);
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.CENTER;
        form.add(buttons, c);

        root.add(form, BorderLayout.CENTER);
        root.add(statusLabel, BorderLayout.SOUTH);
        setContentPane(root);

        loginButton.addActionListener(e -> doLogin());
        cancelButton.addActionListener(e -> {
            usernameField.setText("");
            passwordField.setText("");
            statusLabel.setText(" ");
            usernameField.requestFocus();
        });
        getRootPane().setDefaultButton(loginButton); // Enter key logs in
    }

    private void doLogin() {
        try {
            User user = controller.login(usernameField.getText(), passwordField.getPassword());
            statusLabel.setForeground(new Color(0, 128, 0));
            statusLabel.setText("Role verified: " + user.getRole() + ". Opening dashboard...");
            openDashboard(user);
        } catch (ValidationException ex) {
            statusLabel.setForeground(Color.RED);
            statusLabel.setText(ex.getMessage());
            passwordField.setText("");
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void openDashboard(User user) {
        addThisMonthsBills(user);
        JFrame next = user.canManageHousemates()
                ? new AdminDashboardFrame()
                : new HousemateDashboardFrame();
        next.setVisible(true);
        dispose();
    }

    /**
     * Adds any recurring bills due this month to Expenses (rent, Wi-Fi ...).
     * Runs at every login, so it happens no matter who opens the app first.
     * A problem here must never stop someone from logging in.
     */
    private void addThisMonthsBills(User user) {
        try {
            List<String> created = new RecurringBillController().generateDueBills(user.getHouseId());
            if (!created.isEmpty()) {
                UiUtil.showInfo(this, "Recurring bills added to Expenses:\n- " + String.join("\n- ", created));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }
}
