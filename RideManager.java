import java.sql.*;
import java.util.*;

public class RideManager {
    public static class RideRequest {
        public int requestId;
        public String passengerUsername, pickupLocation, destinationLocation, estimatedFare;

        public RideRequest(int id, String user, String pick, String dest, String fare) {
            this.requestId = id; this.passengerUsername = user;
            this.pickupLocation = pick; this.destinationLocation = dest;
            this.estimatedFare = "Rs. " + fare;
        }
    }

    public static List<RideRequest> getPendingRequestsByVehicleType(String vType) {
        List<RideRequest> list = new ArrayList<>();
        String query = "SELECT * FROM ride_requests WHERE vehicle_type = ? AND status = 'PENDING'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, vType);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new RideRequest(rs.getInt("id"), rs.getString("passenger_username"),
                        rs.getString("pickup_location"), rs.getString("dropoff_location"), rs.getString("fare")));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static boolean acceptRide(int id, String driver) {
        String query = "UPDATE ride_requests SET status = 'ACCEPTED', driver_username = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, driver);
            stmt.setInt(2, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { return false; }
    }

    /**
     * Check if payment is confirmed for a ride
     */
    public static boolean isPaymentConfirmed(int rideId) {
        String query = "SELECT status FROM ride_requests WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, rideId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String status = rs.getString("status");
                // Payment is confirmed when status is COMPLETED
                return "COMPLETED".equalsIgnoreCase(status);
            }
        } catch (SQLException e) {
            System.err.println("Error checking payment status: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Mark a ride as finished/completed
     * This is called by driver when finishing the ride
     */
    public static boolean finishRide(int rideId) {
        String query = "UPDATE ride_requests SET status = 'FINISHED' WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, rideId);
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.err.println("Error finishing ride: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Check if driver has an active ride
     */
    public static boolean hasActiveRide(String driverUsername) {
        String query = "SELECT COUNT(*) FROM ride_requests WHERE driver_username = ? AND status = 'ACCEPTED'";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, driverUsername);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.err.println("Error checking active rides: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Get current active ride ID for driver
     */
    public static int getActiveRideId(String driverUsername) {
        String query = "SELECT id FROM ride_requests WHERE driver_username = ? AND status = 'ACCEPTED' ORDER BY request_time DESC LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, driverUsername);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("id");
            }
        } catch (SQLException e) {
            System.err.println("Error getting active ride ID: " + e.getMessage());
            e.printStackTrace();
        }

        return -1;
    }

    /**
     * Get active ride details for displaying route
     */
    public static RideRequest getActiveRideDetails(int rideId) {
        String query = "SELECT * FROM ride_requests WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setInt(1, rideId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return new RideRequest(
                        rs.getInt("id"),
                        rs.getString("passenger_username"),
                        rs.getString("pickup_location"),
                        rs.getString("dropoff_location"),
                        rs.getString("fare")
                );
            }
        } catch (SQLException e) {
            System.err.println("Error getting ride details: " + e.getMessage());
            e.printStackTrace();
        }

        return null;
    }
}