import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.LinkedList;
import java.util.List;
import com.teamdev.jxbrowser.browser.Browser;
import com.teamdev.jxbrowser.engine.Engine;
import com.teamdev.jxbrowser.engine.EngineOptions;
import com.teamdev.jxbrowser.view.swing.BrowserView;
import static com.teamdev.jxbrowser.engine.RenderingMode.HARDWARE_ACCELERATED;

public class DriverDashboard extends JFrame {
    private String username;
    private String driverVehicleType;
    private LinkedList<String> rideHistory;
    private JPanel vehiclePanel;
    private JLabel vehicleLabel;
    private JPanel statusPanel;
    private JPanel availableRidesPanel;
    private Browser browser;
    private Engine engine;
    private BrowserView browserView;
    private boolean hasActiveRide = false;
    private int currentRideId = -1;
    private JButton finishRideButton;

    public DriverDashboard(String username, String vehicleType) {
        this.username = username;
        this.driverVehicleType = vehicleType;
        this.rideHistory = new LinkedList<>();
        this.hasActiveRide = RideManager.hasActiveRide(username);
        if (hasActiveRide) {
            this.currentRideId = RideManager.getActiveRideId(username);
        }

        setTitle("RideFlow - Driver Dashboard");
        setSize(1400, 800);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel mainBg = new JPanel(new BorderLayout());
        mainBg.setBackground(new Color(25, 45, 85));

        JPanel header = createHeader();
        mainBg.add(header, BorderLayout.NORTH);

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(new Color(25, 45, 85));
        sidebar.setBorder(new EmptyBorder(10, 15, 10, 15));

        statusPanel = createStatusPanel();
        sidebar.add(statusPanel);
        sidebar.add(Box.createVerticalStrut(15));

        availableRidesPanel = createAvailableRidesPanel();
        sidebar.add(availableRidesPanel);
        sidebar.add(Box.createVerticalStrut(15));

        JPanel actionPanel = createActionPanel();
        sidebar.add(actionPanel);
        sidebar.add(Box.createVerticalStrut(15));

        finishRideButton = new JButton("✓ Finish Current Ride");
        finishRideButton.setBackground(new Color(220, 53, 69));
        finishRideButton.setForeground(Color.WHITE);
        finishRideButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        finishRideButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        finishRideButton.setMaximumSize(new Dimension(350, 45));
        finishRideButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        finishRideButton.setVisible(hasActiveRide);
        finishRideButton.addActionListener(e -> handleFinishRide());
        sidebar.add(finishRideButton);

        JScrollPane sideScroll = new JScrollPane(sidebar);
        sideScroll.setPreferredSize(new Dimension(400, 800));
        sideScroll.setBorder(null);
        sideScroll.getVerticalScrollBar().setUnitIncrement(16);
        mainBg.add(sideScroll, BorderLayout.WEST);

        initJxBrowserMap();
        mainBg.add(browserView, BorderLayout.CENTER);

        add(mainBg);
        setVisible(true);

        // Load active ride route if exists
        if (hasActiveRide) {
            loadActiveRideRoute();
        }
    }

    private void loadActiveRideRoute() {
        RideManager.RideRequest activeRide = RideManager.getActiveRideDetails(currentRideId);
        if (activeRide != null) {
            showRouteOnMap(activeRide.pickupLocation, activeRide.destinationLocation, false);
        }
    }

    private void initJxBrowserMap() {
        try {
            var options = EngineOptions.newBuilder(HARDWARE_ACCELERATED)
                    .addSwitch("--do-not-de-elevate")
                    .licenseKey("OK6AEKNYF4NDFAU9OB1KLO9KPB5L90A4M64Z6ONJRT5FE6L8QC37WTUNTNOJHH02576G14AHBPUGTRCX0TFNW8I04JQE5Y4M9TP1LK0VIZO0A3AXUIKENPVAUSADOMERJMRPVTK1CBVZ2J6X7")
                    .build();
            engine = Engine.newInstance(options);
            browser = engine.newBrowser();
            String htmlContent = createMapHTML();
            File tempFile = File.createTempFile("rideflow_driver_map", ".html");
            tempFile.deleteOnExit();
            Files.write(tempFile.toPath(), htmlContent.getBytes());
            browser.navigation().loadUrl("file://" + tempFile.getAbsolutePath());
            browserView = BrowserView.newInstance(browser);
        } catch (IOException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error initializing map: " + e.getMessage());
        }
    }

    private String createMapHTML() {
        return "<!DOCTYPE html>\n" +
                "<html>\n" +
                "<head>\n" +
                "    <meta charset='utf-8' />\n" +
                "    <meta name='viewport' content='width=device-width, initial-scale=1.0'>\n" +
                "    <link rel='stylesheet' href='https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.css' />\n" +
                "    <script src='https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.js'></script>\n" +
                "    <script src='https://cdnjs.cloudflare.com/ajax/libs/leaflet-routing-machine/3.2.12/leaflet-routing-machine.min.js'></script>\n" +
                "    <link rel='stylesheet' href='https://cdnjs.cloudflare.com/ajax/libs/leaflet-routing-machine/3.2.12/leaflet-routing-machine.min.css' />\n" +
                "    <style>\n" +
                "        * { margin: 0; padding: 0; }\n" +
                "        html, body { height: 100%; width: 100%; }\n" +
                "        #map { height: 100vh; width: 100%; }\n" +
                "        .status-panel { position: absolute; top: 10px; right: 10px; background: white; padding: 20px; border-radius: 12px; z-index: 1000; box-shadow: 0 4px 15px rgba(0,0,0,0.3); min-width: 300px; }\n" +
                "        .driver-indicator { position: absolute; top: 10px; left: 50px; background: #28a745; padding: 12px 18px; border-radius: 8px; z-index: 1000; box-shadow: 0 2px 10px rgba(0,0,0,0.2); font-weight: bold; color: white; font-size: 13px; }\n" +
                "        .leaflet-routing-container { display: none !important; }\n" +
                "    </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "    <div id='map'></div>\n" +
                "    <div class='driver-indicator' id='driverIndicator'>🚗 Driver Online</div>\n" +
                "    <div class='status-panel'>\n" +
                "        <h3>🚗 Driver Status</h3>\n" +
                "        <div class='status-item'><strong>Current Status:</strong><span id='statusInfo'>Available</span></div>\n" +
                "        <div class='status-item'><strong>Active Route:</strong><span id='routeInfo'>No active route</span></div>\n" +
                "        <hr style='border:none;border-top:1px solid #ddd;margin:10px 0;'>\n" +
                "        <div class='status-item'><strong>Distance:</strong><span id='distance'>-</span></div>\n" +
                "        <div class='status-item'><strong>Duration:</strong><span id='duration'>-</span></div>\n" +
                "    </div>\n" +
                "    <script>\n" +
                "        let map = L.map('map').setView([31.5204, 74.3587], 13);\n" +
                "        let pickupMarker = null, dropoffMarker = null, routeControl = null;\n" +
                "        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19 }).addTo(map);\n" +
                "        L.marker([31.5204, 74.3587], { icon: L.icon({ iconUrl: 'https://raw.githubusercontent.com/pointhi/leaflet-color-markers/master/img/marker-icon-2x-blue.png', iconSize:[25,41], iconAnchor:[12,41] }) }).addTo(map).bindPopup('🚗 Your Location');\n" +
                "\n" +
                "        window.showRoute = function(pickupLat, pickupLng, dropoffLat, dropoffLng, isPreview) {\n" +
                "            if (pickupMarker) map.removeLayer(pickupMarker);\n" +
                "            if (dropoffMarker) map.removeLayer(dropoffMarker);\n" +
                "            if (routeControl) map.removeControl(routeControl);\n" +
                "            pickupMarker = L.marker([pickupLat, pickupLng], { icon: createIcon('green') }).addTo(map);\n" +
                "            dropoffMarker = L.marker([dropoffLat, dropoffLng], { icon: createIcon('red') }).addTo(map);\n" +
                "            routeControl = L.Routing.control({\n" +
                "                waypoints: [L.latLng(pickupLat, pickupLng), L.latLng(dropoffLat, dropoffLng)],\n" +
                "                routeWhileDragging: false, show: false, addWaypoints: false,\n" +
                "                lineOptions: { styles: [{ color: isPreview ? '#007bff' : '#28a745', opacity: 0.8, weight: 5 }] },\n" +
                "                createMarker: function() { return null; }\n" +
                "            }).on('routesfound', function(e) {\n" +
                "                let summary = e.routes[0].summary;\n" +
                "                document.getElementById('distance').textContent = (summary.totalDistance / 1000).toFixed(2) + ' km';\n" +
                "                document.getElementById('duration').textContent = Math.round(summary.totalTime / 60) + ' min';\n" +
                "                if (!isPreview) {\n" +
                "                    document.getElementById('routeInfo').textContent = 'Active - En route';\n" +
                "                    document.getElementById('statusInfo').textContent = 'On Trip';\n" +
                "                } else {\n" +
                "                    document.getElementById('routeInfo').textContent = 'Previewing Route';\n" +
                "                }\n" +
                "            }).addTo(map);\n" +
                "            map.fitBounds(L.featureGroup([pickupMarker, dropoffMarker]).getBounds().pad(0.1));\n" +
                "        };\n" +
                "        window.clearRoute = function() {\n" +
                "            if (pickupMarker) map.removeLayer(pickupMarker);\n" +
                "            if (dropoffMarker) map.removeLayer(dropoffMarker);\n" +
                "            if (routeControl) map.removeControl(routeControl);\n" +
                "            document.getElementById('distance').textContent = '-';\n" +
                "            document.getElementById('duration').textContent = '-';\n" +
                "            document.getElementById('routeInfo').textContent = 'No active route';\n" +
                "            document.getElementById('statusInfo').textContent = 'Available';\n" +
                "        };\n" +
                "        function createIcon(color) { return L.icon({ iconUrl: `https://raw.githubusercontent.com/pointhi/leaflet-color-markers/master/img/marker-icon-2x-${color}.png`, iconSize:[25,41], iconAnchor:[12,41] }); }\n" +
                "    </script>\n" +
                "</body>\n" +
                "</html>";
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(30, 30, 30));
        header.setBorder(new EmptyBorder(15, 30, 15, 30));
        JLabel titleLabel = new JLabel("RideFlow Driver Panel");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(Color.WHITE);
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 0));
        rightPanel.setOpaque(false);
        JLabel userLabel = new JLabel("Driver: " + username);
        userLabel.setForeground(new Color(200, 200, 200));
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setBackground(new Color(220, 53, 69));
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.addActionListener(e -> handleLogout());
        rightPanel.add(userLabel);
        rightPanel.add(logoutBtn);
        header.add(titleLabel, BorderLayout.WEST);
        header.add(rightPanel, BorderLayout.EAST);
        return header;
    }

    private void handleLogout() {
        if (JOptionPane.showConfirmDialog(this, "Are you sure?", "Logout", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            this.dispose();
            new LoginPage().setVisible(true);
        }
    }

    private JPanel createStatusPanel() {
        vehiclePanel = new JPanel(new GridLayout(2, 1, 15, 15));
        vehiclePanel.setOpaque(false);
        vehiclePanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        String status = hasActiveRide ? "🔴 On Trip" : "🟢 Online";
        vehiclePanel.add(createStatusItem("Vehicle Type", driverVehicleType));
        vehiclePanel.add(createStatusItem("Status", status));

        JPanel wrapper = new JPanel();
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setBackground(new Color(25, 45, 85));
        vehicleLabel = new JLabel("Vehicle Details");
        vehicleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        vehicleLabel.setForeground(new Color(100, 180, 220));
        vehicleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        wrapper.add(Box.createVerticalStrut(10));
        wrapper.add(vehicleLabel);
        wrapper.add(Box.createVerticalStrut(15));
        wrapper.add(vehiclePanel);
        return wrapper;
    }

    private JPanel createStatusItem(String title, String value) {
        JPanel item = new JPanel();
        item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));
        item.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        titleLabel.setForeground(Color.WHITE);
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        valueLabel.setForeground(new Color(150, 200, 255));
        item.add(titleLabel);
        item.add(valueLabel);
        return item;
    }

    private JPanel createAvailableRidesPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(40, 70, 120));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        panel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel titleLabel = new JLabel("📍 Available Ride Requests");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(new Color(255, 235, 59));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(15));

        // NEW: If driver has active ride, show message instead of requests
        if (hasActiveRide) {
            JLabel activeRideLabel = new JLabel("🚗 You have an active ride");
            activeRideLabel.setForeground(new Color(255, 193, 7));
            activeRideLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
            activeRideLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            panel.add(activeRideLabel);

            JLabel infoLabel = new JLabel("Finish current ride to see new requests");
            infoLabel.setForeground(Color.WHITE);
            infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            infoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            panel.add(Box.createVerticalStrut(10));
            panel.add(infoLabel);
        } else {
            // Show available rides only if no active ride
            List<RideManager.RideRequest> requests = RideManager.getPendingRequestsByVehicleType(driverVehicleType);

            if (requests.isEmpty()) {
                JLabel noRequestsLabel = new JLabel("⌛ No requests available for " + driverVehicleType);
                noRequestsLabel.setForeground(Color.WHITE);
                noRequestsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                panel.add(noRequestsLabel);
            } else {
                for (RideManager.RideRequest request : requests) {
                    addRideRequestPanel(panel, request);
                    panel.add(Box.createVerticalStrut(10));
                }
            }

            JButton refreshBtn = new JButton("🔄 Refresh");
            refreshBtn.addActionListener(e -> refreshAvailableRides());
            refreshBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            panel.add(Box.createVerticalStrut(10));
            panel.add(refreshBtn);
        }

        return panel;
    }

    private void refreshAvailableRides() {
        availableRidesPanel.removeAll();
        JLabel titleLabel = new JLabel("📍 Available Ride Requests");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(new Color(255, 235, 59));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        availableRidesPanel.add(titleLabel);
        availableRidesPanel.add(Box.createVerticalStrut(15));

        // Check if driver now has an active ride
        hasActiveRide = RideManager.hasActiveRide(username);

        if (hasActiveRide) {
            JLabel activeRideLabel = new JLabel("🚗 You have an active ride");
            activeRideLabel.setForeground(new Color(255, 193, 7));
            activeRideLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
            activeRideLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            availableRidesPanel.add(activeRideLabel);

            JLabel infoLabel = new JLabel("Finish current ride to see new requests");
            infoLabel.setForeground(Color.WHITE);
            infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            infoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            availableRidesPanel.add(Box.createVerticalStrut(10));
            availableRidesPanel.add(infoLabel);
        } else {
            List<RideManager.RideRequest> requests = RideManager.getPendingRequestsByVehicleType(driverVehicleType);
            if (requests.isEmpty()) {
                JLabel noRequestsLabel = new JLabel("⌛ No requests available");
                noRequestsLabel.setForeground(Color.WHITE);
                noRequestsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                availableRidesPanel.add(noRequestsLabel);
            } else {
                for (RideManager.RideRequest request : requests) {
                    addRideRequestPanel(availableRidesPanel, request);
                    availableRidesPanel.add(Box.createVerticalStrut(10));
                }
            }
            JButton refreshBtn = new JButton("🔄 Refresh");
            refreshBtn.addActionListener(e -> refreshAvailableRides());
            refreshBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            availableRidesPanel.add(Box.createVerticalStrut(10));
            availableRidesPanel.add(refreshBtn);
        }

        availableRidesPanel.revalidate();
        availableRidesPanel.repaint();
    }

    private void addRideRequestPanel(JPanel panel, RideManager.RideRequest request) {
        JPanel ridePanel = new JPanel(new BorderLayout(10, 10));
        ridePanel.setBackground(Color.WHITE);
        ridePanel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 210, 220), 1, true),
                new EmptyBorder(10, 10, 10, 10)
        ));
        ridePanel.setMaximumSize(new Dimension(360, 150));

        JPanel leftPanel = new JPanel();
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
        leftPanel.setOpaque(false);

        JLabel passengerLabel = new JLabel("👤 " + request.passengerUsername);
        passengerLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JLabel pickupLabel = new JLabel("📍 Pickup: " + formatCoordinates(request.pickupLocation));
        pickupLabel.setForeground(new Color(40, 167, 69));
        JLabel dropoffLabel = new JLabel("🎯 Drop: " + formatCoordinates(request.destinationLocation));
        dropoffLabel.setForeground(new Color(220, 53, 69));
        JLabel fareLabel = new JLabel("💰 " + request.estimatedFare);
        fareLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        fareLabel.setForeground(new Color(210, 120, 0));

        leftPanel.add(passengerLabel);
        leftPanel.add(pickupLabel);
        leftPanel.add(dropoffLabel);
        leftPanel.add(fareLabel);

        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));
        rightPanel.setOpaque(false);

        JButton viewOnMapButton = new JButton("🗺️ View");
        viewOnMapButton.setBackground(new Color(0, 123, 255));
        viewOnMapButton.setForeground(Color.WHITE);
        viewOnMapButton.addActionListener(e -> showRouteOnMap(request.pickupLocation, request.destinationLocation, true));

        JButton acceptButton = new JButton("✓ Accept");
        acceptButton.setBackground(new Color(40, 167, 69));
        acceptButton.setForeground(Color.WHITE);

        acceptButton.addActionListener(e -> {
            if (RideManager.acceptRide(request.requestId, username)) {
                hasActiveRide = true;
                currentRideId = request.requestId;
                finishRideButton.setVisible(true);
                JOptionPane.showMessageDialog(this, "Ride Accepted!");
                showRouteOnMap(request.pickupLocation, request.destinationLocation, false);
                refreshAvailableRides();
                updateStatusPanel();
            }
        });

        rightPanel.add(viewOnMapButton);
        rightPanel.add(Box.createVerticalStrut(5));
        rightPanel.add(acceptButton);

        ridePanel.add(leftPanel, BorderLayout.CENTER);
        ridePanel.add(rightPanel, BorderLayout.EAST);
        panel.add(ridePanel);
    }

    private void updateStatusPanel() {
        vehiclePanel.removeAll();
        String status = hasActiveRide ? "🔴 On Trip" : "🟢 Online";
        vehiclePanel.add(createStatusItem("Vehicle Type", driverVehicleType));
        vehiclePanel.add(createStatusItem("Status", status));
        vehiclePanel.revalidate();
        vehiclePanel.repaint();
    }

    private void showRouteOnMap(String pickup, String destination, boolean isPreview) {
        try {
            String[] p = pickup.split(",");
            String[] d = destination.split(",");
            String script = String.format("window.showRoute(%s, %s, %s, %s, %b);", p[0], p[1], d[0], d[1], isPreview);
            browser.mainFrame().ifPresent(frame -> frame.executeJavaScript(script));
        } catch (Exception e) { e.printStackTrace(); }
    }

    private String formatCoordinates(String coords) {
        try {
            String[] parts = coords.split(",");
            return String.format("%.3f, %.3f", Double.parseDouble(parts[0]), Double.parseDouble(parts[1]));
        } catch (Exception e) { return "Loc"; }
    }

    private void handleFinishRide() {
        if (!hasActiveRide) return;
        if (RideManager.isPaymentConfirmed(currentRideId)) {
            if (JOptionPane.showConfirmDialog(this, "Finish this ride?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                RideManager.finishRide(currentRideId);
                hasActiveRide = false;
                currentRideId = -1;
                finishRideButton.setVisible(false);
                browser.mainFrame().ifPresent(frame -> frame.executeJavaScript("window.clearRoute();"));
                refreshAvailableRides();
                updateStatusPanel();
                JOptionPane.showMessageDialog(this, "Ride Completed!");
            }
        } else {
            JOptionPane.showMessageDialog(this, "Payment pending from passenger.", "Wait", JOptionPane.WARNING_MESSAGE);
        }
    }

    private JPanel createActionPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 3, 15, 0));
        panel.setBackground(new Color(25, 45, 85));

        String statusText = hasActiveRide ? "🔴 On Trip" : "🟢 Online";
        panel.add(createActionButton(statusText, new Color(76, 175, 80)));

        JButton historyBtn = createActionButton("📜 History", new Color(100, 180, 220));
        historyBtn.addActionListener(e -> {
            JTextArea ta = new JTextArea(RideRequestManager.getUserRideHistory(this.username));
            ta.setBackground(new Color(20, 30, 60));
            ta.setForeground(Color.WHITE);
            JOptionPane.showMessageDialog(this, new JScrollPane(ta), "History", JOptionPane.PLAIN_MESSAGE);
        });
        panel.add(historyBtn);
        panel.add(createActionButton("👤 Profile", new Color(255, 152, 0)));
        return panel;
    }

    private JButton createActionButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        return btn;
    }
}