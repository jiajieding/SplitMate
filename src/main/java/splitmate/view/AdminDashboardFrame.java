package splitmate.view;

import splitmate.controller.LoginController;
import splitmate.dao.HouseDAO;
import splitmate.model.House;
import splitmate.model.User;
import splitmate.util.Session;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * TEMPORARY Admin Dashboard so Member 1 can test login and Manage Housemates.
 * Member 4 will replace the centre of this screen with the real dashboard
 * (spending total, balances, overdue shares). Keep the button wiring.
 */
public class AdminDashboardFrame extends JFrame {

    public AdminDashboardFrame() {
        super("SplitMate - Admin Dashboard");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        User me = Session.getCurrentUser();

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        root.add(UiUtil.title(houseName(me) + "   |   Admin: " + me.getFullName()),
                BorderLayout.NORTH);
        root.add(new JLabel("Dashboard content (Member 4) goes here.", JLabel.CENTER),
                BorderLayout.CENTER);

        JPanel buttons = new JPanel(new GridLayout(0, 2, 10, 10));
        JButton manageHousemates = new JButton("Manage Housemates");
        JButton recurringBills = new JButton("Recurring Bills");
        JButton categories = new JButton("Categories");
        JButton reports = new JButton("Reports");
        JButton logout = new JButton("Log Out");
        JButton expenses = new JButton("Expenses");
        JButton settleUp = new JButton("Settle Up");
        
        expenses.addActionListener(e -> new ExpenseListFrame(this).setVisible(true));
        settleUp.addActionListener(e -> new SettleUpFrame(this).setVisible(true));
        
        buttons.add(expenses);
        buttons.add(settleUp);
        buttons.add(manageHousemates);
        buttons.add(recurringBills);
        buttons.add(categories);
        buttons.add(reports);
        buttons.add(logout);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);

        manageHousemates.addActionListener(e -> new ManageHousematesFrame(this).setVisible(true));
        recurringBills.addActionListener(e -> UiUtil.showInfo(this, "Recurring Bills: coming soon."));
        categories.addActionListener(e -> UiUtil.showInfo(this, "Categories: coming soon."));
        reports.addActionListener(e -> UiUtil.showInfo(this, "Reports: Member 4."));
        logout.addActionListener(e -> {
            new LoginController().logout();
            new LoginFrame().setVisible(true);
            dispose();
        });

        setSize(640, 420);
        setLocationRelativeTo(null);
    }

    static String houseName(User me) {
        try {
            House house = new HouseDAO().findById(me.getHouseId());
            return house == null ? "SplitMate" : house.getHouseName();
        } catch (SQLException e) {
            return "SplitMate";
        }
    }
}
