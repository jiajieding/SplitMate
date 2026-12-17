package splitmate;

import splitmate.view.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Starts SplitMate on the Log In screen. */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to the default Java look.
        }
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
