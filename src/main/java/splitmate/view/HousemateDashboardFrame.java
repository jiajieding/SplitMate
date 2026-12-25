package splitmate.view;

import splitmate.controller.LoginController;
import splitmate.model.User;
import splitmate.util.Session;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * TEMPORARY Housemate Dashboard so login can be tested.
 * Member 4 replaces the centre with the real dashboard (totals, pie chart, recent expenses).
 */
public class HousemateDashboardFrame extends JFrame {

    public HousemateDashboardFrame() {
        super("SplitMate - Dashboard");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        User me = Session.getCurrentUser();

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        root.add(UiUtil.title("Welcome, " + me.getFullName() + "   |   "
                + AdminDashboardFrame.houseName(me)), BorderLayout.NORTH);
        root.add(new JLabel("Dashboard content (Member 4) goes here.", JLabel.CENTER),
                BorderLayout.CENTER);

        JButton logout = new JButton("Log Out");
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton expenses = new JButton("Expenses");
        expenses.addActionListener(e -> new ExpenseListFrame(this).setVisible(true));
        south.add(expenses);
        
        JButton settleUp = new JButton("Settle Up");
        settleUp.addActionListener(e -> new SettleUpFrame(this).setVisible(true));
        south.add(settleUp);
        
        south.add(logout);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);

        logout.addActionListener(e -> {
            new LoginController().logout();
            new LoginFrame().setVisible(true);
            dispose();
        });

        setSize(640, 420);
        setLocationRelativeTo(null);
    }
}
