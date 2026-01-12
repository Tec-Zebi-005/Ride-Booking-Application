import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        // 1. Initialize JavaFX Runtime
        // This is required because your Dashboards now use JFXPanel for Maps
        new JFXPanel();

        // 2. Launch the Swing Login Page on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            try {
                // Set System Look and Feel for a modern look

            } catch (Exception e) {
                e.printStackTrace();
            }

            System.out.println("🚀 RideFlow is starting...");
            new LoginPage();
        });
    }
}