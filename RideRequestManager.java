import java.sql.*;

public class RideRequestManager {

    /**
     * Helper class to hold pending ride information
     */
    public static class PendingRideInfo {
        public int rideId;
        public String status;
        public String driverUsername;

        public PendingRideInfo(int rideId, String status, String driverUsername) {
            this.rideId = rideId;
            this.status = status;
            this.driverUsername = driverUsername;
        }
    }

    public static boolean saveRideRequest(String user, String pick, String drop, String vType, String fare) {
        String query = "INSERT INTO ride_requests (passenger_username, pickup_location, dropoff_location, vehicle_type, fare, status) VALUES (?, ?, ?, ?, ?, 'PENDING')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, user);
            stmt.setString(2, pick);
            stmt.setString(3, drop);
            stmt.setString(4, vType);
            stmt.setDouble(5, Double.parseDouble(fare.replaceAll("[^0-9.]", "")));
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Save ride request and return the generated ID
     */
    public static int saveRideRequestWithId(String user, String pick, String drop, String vType, String fare) {
        String query = "INSERT INTO ride_requests (passenger_username, pickup_location, dropoff_location, vehicle_type, fare, status) VALUES (?, ?, ?, ?, ?, 'PENDING')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, user);
            stmt.setString(2, pick);
            stmt.setString(3, drop);
            stmt.setString(4, vType);
            stmt.setDouble(5, Double.parseDouble(fare.replaceAll("[^0-9.]", "")));

            int affectedRows = stmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        return generatedKeys.getInt(1);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    /**
     * Get the status of a ride request
     */
    public static String getRideStatus(int requestId) {
        String query = "SELECT status FROM ride_requests WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, requestId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getString("status");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Get the driver username who accepted the ride
     */
    public static String getDriverUsername(int requestId) {
        String query = "SELECT driver_username FROM ride_requests WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, requestId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getString("driver_username");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Check if passenger has a pending ride that needs payment
     * Returns the most recent ride that is either ACCEPTED or COMPLETED
     */
    public static PendingRideInfo getPassengerPendingRide(String passengerUsername) {
        String query = "SELECT id, status, driver_username FROM ride_requests " +
                "WHERE passenger_username = ? AND (status = 'ACCEPTED' OR status = 'COMPLETED') " +
                "ORDER BY request_time DESC LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, passengerUsername);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return new PendingRideInfo(
                        rs.getInt("id"),
                        rs.getString("status"),
                        rs.getString("driver_username")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static String getAllRideRequests() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-5s | %-15s | %-20s | %-20s | %-10s | %-10s\n", "ID", "Passenger", "Pickup", "Dropoff", "Vehicle", "Fare"));
        String query = "SELECT * FROM ride_requests ORDER BY request_time DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                sb.append(String.format("%-5d | %-15s | %-20s | %-20s | %-10s | %-10.2f\n",
                        rs.getInt("id"), rs.getString("passenger_username"), rs.getString("pickup_location"),
                        rs.getString("dropoff_location"), rs.getString("vehicle_type"), rs.getDouble("fare")));
            }
        } catch (SQLException e) { return "Error: " + e.getMessage(); }
        return sb.toString();
    }

    public static String getUserRideHistory(String username) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-20s | %-20s | %-10s | %-10s\n",
                "Pickup", "Dropoff", "Fare", "Status"));
        sb.append("-".repeat(70)).append("\n");

        // Query history where the user is either the passenger or the driver
        String query = "SELECT pickup_location, dropoff_location, fare, status FROM ride_requests " +
                "WHERE passenger_username = ? OR driver_username = ? ORDER BY request_time DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, username);
            stmt.setString(2, username);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                sb.append(String.format("%-20s | %-20s | %-10.2f | %-10s\n",
                        rs.getString("pickup_location"),
                        rs.getString("dropoff_location"),
                        rs.getDouble("fare"),
                        rs.getString("status")));
            }
        } catch (SQLException e) {
            return "Error loading history: " + e.getMessage();
        }
        return sb.length() > 80 ? sb.toString() : "No ride history found.";
    }
}