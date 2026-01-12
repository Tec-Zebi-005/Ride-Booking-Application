import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
    // Database URL: localhost means it's on your computer, 3306 is the default port
    private static final String URL = "jdbc:mysql://localhost:3306/rideflow_DB";

    // YOUR Credentials: Change these to match your MySQL setup
    private static final String USER = "root";
    private static final String PASSWORD = "2D905Bdad";

    public static Connection getConnection() {
        try {
            // This attempts to connect to the database using the credentials above
            return DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (SQLException e) {
            System.err.println("❌ Database Connection Failed!");
            e.printStackTrace();
            return null;
        }
    }

    // Test connection method
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}