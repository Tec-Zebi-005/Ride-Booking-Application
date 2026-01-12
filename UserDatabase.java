import java.sql.*;

public class UserDatabase {
    public static boolean loginPassenger(String username, String password) {
        return checkLogin(username, password, "Passenger");
    }

    public static boolean loginDriver(String username, String password) {
        return checkLogin(username, password, "Driver");
    }

    private static boolean checkLogin(String username, String password, String role) {
        String query = "SELECT * FROM users WHERE username = ? AND password = ? AND role = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.setString(3, role);
            return stmt.executeQuery().next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean registerPassenger(String user, String pass, String email, String phone, String address) {
        return registerUser(user, pass, "Passenger", email, phone, null, null);
    }

    public static boolean registerDriver(String user, String pass, String email, String phone, String license, String vType) {
        return registerUser(user, pass, "Driver", email, phone, license, vType);
    }

    private static boolean registerUser(String u, String p, String r, String e, String ph, String l, String vt) {
        String query = "INSERT INTO users (username, password, role, email, phone, license_number, vehicle_type) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, u); stmt.setString(2, p); stmt.setString(3, r);
            stmt.setString(4, e); stmt.setString(5, ph); stmt.setString(6, l);
            stmt.setString(7, vt);
            return stmt.executeUpdate() > 0;
        } catch (SQLException ex) {
            return false;
        }
    }

    public static String getDriverVehicleType(String username) {
        String query = "SELECT vehicle_type FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getString("vehicle_type");
        } catch (SQLException e) { e.printStackTrace(); }
        return "Unknown";
    }
}