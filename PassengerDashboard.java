import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Stack;
import com.teamdev.jxbrowser.browser.Browser;
import com.teamdev.jxbrowser.engine.Engine;
import com.teamdev.jxbrowser.engine.EngineOptions;
import com.teamdev.jxbrowser.view.swing.BrowserView;
import static com.teamdev.jxbrowser.engine.RenderingMode.HARDWARE_ACCELERATED;

public class PassengerDashboard extends JFrame {
    private String username;
    private String selectedVehicleType = "Select Vehicle Type";
    private Stack<String> rideHistory;
    private JLabel selectedVehicleLabel;
    private JLabel estimatedFareLabel;
    private RoundedTextField pickupField;
    private RoundedTextField dropoffField;
    private Browser browser;
    private Engine engine;
    private BrowserView browserView;
    private double pickupLat = 0, pickupLng = 0;
    private double dropoffLat = 0, dropoffLng = 0;
    private double currentRouteDistanceKm = 0.0;
    private int currentRequestId = -1;

    public PassengerDashboard(String username) {
        this.username = username;
        this.rideHistory = new Stack<>();

        // Check if passenger has a pending payment
        if (checkForPendingPayment()) {
            // Payment redirect happened, don't build dashboard
            return;
        }

        setTitle("RideFlow - Passenger Dashboard");
        setSize(1400, 800);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(new Color(25, 45, 85));

        mainPanel.add(createHeader(), BorderLayout.NORTH);

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(new Color(25, 45, 85));
        sidebar.setBorder(new EmptyBorder(10, 15, 10, 15));

        sidebar.add(createRequestRidePanel());
        sidebar.add(Box.createVerticalStrut(15));
        sidebar.add(createVehicleTypeSelectionPanel());
        sidebar.add(Box.createVerticalStrut(15));
        sidebar.add(createEstimatedFarePanel());
        sidebar.add(Box.createVerticalGlue());
        sidebar.add(createActionPanel());

        JScrollPane sideScroll = new JScrollPane(sidebar);
        sideScroll.setPreferredSize(new Dimension(380, 800));
        sideScroll.setBorder(null);
        mainPanel.add(sideScroll, BorderLayout.WEST);

        initJxBrowserMap();
        mainPanel.add(browserView, BorderLayout.CENTER);

        add(mainPanel);
        setVisible(true);
    }

    private boolean checkForPendingPayment() {
        RideRequestManager.PendingRideInfo pendingRide = RideRequestManager.getPassengerPendingRide(username);

        if (pendingRide != null) {
            if ("ACCEPTED".equals(pendingRide.status)) {
                // Ride is accepted but not paid, redirect to payment
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(null,
                            "You have a pending payment for your ride with driver: " + pendingRide.driverUsername,
                            "Pending Payment", JOptionPane.INFORMATION_MESSAGE);

                    // Redirect to payment
                    new RidePaymentPage(pendingRide.rideId, username, pendingRide.driverUsername);
                });
                return true; // Indicate redirect happened
            }
            // If status is COMPLETED or FINISHED, just continue to dashboard normally
        }
        return false; // No redirect, continue normally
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
            File tempFile = File.createTempFile("rideflow_map", ".html");
            tempFile.deleteOnExit();
            Files.write(tempFile.toPath(), htmlContent.getBytes());

            browser.navigation().loadUrl("file://" + tempFile.getAbsolutePath());
            browserView = BrowserView.newInstance(browser);

            setupBrowserListener();
        } catch (IOException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error initializing map: " + e.getMessage());
        }
    }

    private void setupBrowserListener() {
        Timer timer = new Timer(500, e -> {
            try {
                // Poll Pickup Coords
                browser.mainFrame().ifPresent(frame -> {
                    try {
                        String script = "window.pickupCoords ? window.pickupCoords.lat + ',' + window.pickupCoords.lng : ''";
                        var result = frame.executeJavaScript(script);
                        if (result != null) {
                            String val = result.toString();
                            if (!val.isEmpty() && val.contains(",")) {
                                String[] parts = val.split(",");
                                pickupLat = Double.parseDouble(parts[0]);
                                pickupLng = Double.parseDouble(parts[1]);
                                SwingUtilities.invokeLater(() -> {
                                    pickupField.setText(String.format("%.4f, %.4f", pickupLat, pickupLng));
                                    updateEstimatedFare();
                                });
                            }
                        }
                    } catch (Exception ex) { /* Ignore */ }
                });

                // Poll Dropoff Coords
                browser.mainFrame().ifPresent(frame -> {
                    try {
                        String script = "window.dropoffCoords ? window.dropoffCoords.lat + ',' + window.dropoffCoords.lng : ''";
                        var result = frame.executeJavaScript(script);
                        if (result != null) {
                            String val = result.toString();
                            if (!val.isEmpty() && val.contains(",")) {
                                String[] parts = val.split(",");
                                dropoffLat = Double.parseDouble(parts[0]);
                                dropoffLng = Double.parseDouble(parts[1]);
                                SwingUtilities.invokeLater(() -> {
                                    dropoffField.setText(String.format("%.4f, %.4f", dropoffLat, dropoffLng));
                                    updateEstimatedFare();
                                });
                            }
                        }
                    } catch (Exception ex) { /* Ignore */ }
                });

                // Poll Distance for Fare Calculation
                browser.mainFrame().ifPresent(frame -> {
                    try {
                        String script = "window.currentRouteDistance || '0'";
                        var result = frame.executeJavaScript(script);
                        if (result != null) {
                            double newDistance = Double.parseDouble(result.toString());
                            if (newDistance != currentRouteDistanceKm) {
                                currentRouteDistanceKm = newDistance;
                                SwingUtilities.invokeLater(() -> updateEstimatedFare());
                            }
                        }
                    } catch (Exception ex) { /* Ignore */ }
                });

            } catch (Exception ex) {
                // Ignore errors during polling
            }
        });
        timer.start();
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
                "        .info-panel { position: absolute; top: 10px; right: 10px; background: white; padding: 20px; border-radius: 12px; z-index: 1000; box-shadow: 0 4px 15px rgba(0,0,0,0.3); min-width: 320px; }\n" +
                "        .trip-info-item { background: #f8f9fa; padding: 12px; border-radius: 8px; margin: 8px 0; }\n" +
                "        .trip-info-item strong { color: #333; display: block; margin-bottom: 3px; }\n" +
                "        .trip-info-item span { color: #007bff; font-weight: bold; font-size: 14px; }\n" +
                "        .mode-indicator { position: absolute; top: 10px; left: 50px; background: white; padding: 12px 18px; border-radius: 8px; z-index: 1000; box-shadow: 0 2px 10px rgba(0,0,0,0.2); font-weight: bold; color: #333; font-size: 13px; }\n" +
                "        .button-group { position: absolute; bottom: 20px; left: 50px; display: flex; gap: 10px; z-index: 1000; flex-wrap: wrap; }\n" +
                "        button { padding: 11px 18px; background: #000; color: white; border: none; border-radius: 6px; cursor: pointer; font-weight: bold; font-size: 12px; transition: all 0.3s; }\n" +
                "        button:hover { background: #333; transform: translateY(-2px); box-shadow: 0 4px 8px rgba(0,0,0,0.3); }\n" +
                "        .instruction { position: absolute; bottom: 20px; right: 50px; background: #fff3cd; padding: 15px; border-radius: 8px; z-index: 1000; border: 2px solid #ffc107; color: #856404; font-size: 12px; display: none; font-weight: 500; }\n" +
                "        .leaflet-routing-container { display: none !important; }\n" +
                "    </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "    <div id='map'></div>\n" +
                "    <div class='mode-indicator' id='modeIndicator'>Ready to set Pickup</div>\n" +
                "    <div class='info-panel'>\n" +
                "        <h3>📍 Trip Information</h3>\n" +
                "        <div class='trip-info-item'><strong>Pickup:</strong><span id='pickupInfo'>Not set</span></div>\n" +
                "        <div class='trip-info-item'><strong>Dropoff:</strong><span id='dropoffInfo'>Not set</span></div>\n" +
                "        <hr style='border-top:1px solid #ddd; margin:10px 0;'>\n" +
                "        <div class='trip-info-item'><strong>Distance:</strong><span id='distance'>-</span></div>\n" +
                "        <div class='trip-info-item'><strong>Duration:</strong><span id='duration'>-</span></div>\n" +
                "    </div>\n" +
                "    <div class='button-group'>\n" +
                "        <button onclick='setPickupMode()'>Set Pickup</button>\n" +
                "        <button onclick='setDropoffMode()'>Set Dropoff</button>\n" +
                "        <button onclick='clearRoute()'>Clear</button>\n" +
                "    </div>\n" +
                "    <div class='instruction' id='instruction'></div>\n" +
                "\n" +
                "    <script>\n" +
                "        let map = L.map('map').setView([31.5204, 74.3587], 13);\n" +
                "        let pickupMarker = null, dropoffMarker = null, routeControl = null;\n" +
                "        let pickupCoords = null, dropoffCoords = null;\n" +
                "        let isPickupMode = false, isDropoffMode = false;\n" +
                "        let instructionDiv = document.getElementById('instruction');\n" +
                "        \n" +
                "        window.pickupCoords = null;\n" +
                "        window.dropoffCoords = null;\n" +
                "        window.currentRouteDistance = 0;\n" +
                "\n" +
                "        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19 }).addTo(map);\n" +
                "\n" +
                "        function setPickupMode() {\n" +
                "            isPickupMode = true; isDropoffMode = false;\n" +
                "            document.getElementById('modeIndicator').textContent = '📌 Click on map to set Pickup';\n" +
                "            instructionDiv.textContent = '👆 Click map to set pickup';\n" +
                "            instructionDiv.style.display = 'block';\n" +
                "        }\n" +
                "\n" +
                "        function setDropoffMode() {\n" +
                "            if (!pickupCoords) { alert('Set pickup first!'); return; }\n" +
                "            isDropoffMode = true; isPickupMode = false;\n" +
                "            document.getElementById('modeIndicator').textContent = '🎯 Click on map to set Dropoff';\n" +
                "            instructionDiv.textContent = '👆 Click map to set dropoff';\n" +
                "            instructionDiv.style.display = 'block';\n" +
                "        }\n" +
                "\n" +
                "        function clearRoute() {\n" +
                "            if (pickupMarker) map.removeLayer(pickupMarker);\n" +
                "            if (dropoffMarker) map.removeLayer(dropoffMarker);\n" +
                "            if (routeControl) map.removeControl(routeControl);\n" +
                "            pickupMarker = null; dropoffMarker = null;\n" +
                "            pickupCoords = null; dropoffCoords = null;\n" +
                "            window.pickupCoords = null; window.dropoffCoords = null;\n" +
                "            window.currentRouteDistance = 0;\n" +
                "            routeControl = null;\n" +
                "            document.getElementById('pickupInfo').textContent = 'Not set';\n" +
                "            document.getElementById('dropoffInfo').textContent = 'Not set';\n" +
                "            document.getElementById('distance').textContent = '-';\n" +
                "            document.getElementById('duration').textContent = '-';\n" +
                "            document.getElementById('modeIndicator').textContent = 'Ready to set Pickup';\n" +
                "            instructionDiv.style.display = 'none';\n" +
                "        }\n" +
                "\n" +
                "        map.on('click', function(e) {\n" +
                "            if (isPickupMode) {\n" +
                "                if (pickupMarker) map.removeLayer(pickupMarker);\n" +
                "                pickupCoords = e.latlng;\n" +
                "                window.pickupCoords = e.latlng;\n" +
                "                pickupMarker = L.marker(e.latlng, { icon: createIcon('green') }).addTo(map);\n" +
                "                document.getElementById('pickupInfo').textContent = e.latlng.lat.toFixed(4) + ', ' + e.latlng.lng.toFixed(4);\n" +
                "                isPickupMode = false;\n" +
                "                document.getElementById('modeIndicator').textContent = '✅ Pickup set. Click Set Dropoff';\n" +
                "                instructionDiv.style.display = 'none';\n" +
                "            } else if (isDropoffMode) {\n" +
                "                if (dropoffMarker) map.removeLayer(dropoffMarker);\n" +
                "                dropoffCoords = e.latlng;\n" +
                "                window.dropoffCoords = e.latlng;\n" +
                "                dropoffMarker = L.marker(e.latlng, { icon: createIcon('red') }).addTo(map);\n" +
                "                document.getElementById('dropoffInfo').textContent = e.latlng.lat.toFixed(4) + ', ' + e.latlng.lng.toFixed(4);\n" +
                "                isDropoffMode = false;\n" +
                "                document.getElementById('modeIndicator').textContent = '✅ Route ready';\n" +
                "                instructionDiv.style.display = 'none';\n" +
                "                drawRoute();\n" +
                "            }\n" +
                "        });\n" +
                "\n" +
                "        function createIcon(color) {\n" +
                "            return L.icon({\n" +
                "                iconUrl: `https://raw.githubusercontent.com/pointhi/leaflet-color-markers/master/img/marker-icon-2x-${color}.png`,\n" +
                "                shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/0.7.7/images/marker-shadow.png',\n" +
                "                iconSize: [25, 41], iconAnchor: [12, 41], popupAnchor: [1, -34], shadowSize: [41, 41]\n" +
                "            });\n" +
                "        }\n" +
                "\n" +
                "        function drawRoute() {\n" +
                "            if (pickupCoords && dropoffCoords) {\n" +
                "                if (routeControl) map.removeControl(routeControl);\n" +
                "                routeControl = L.Routing.control({\n" +
                "                    waypoints: [pickupCoords, dropoffCoords],\n" +
                "                    routeWhileDragging: false, show: false, addWaypoints: false,\n" +
                "                    lineOptions: { styles: [{ color: '#007bff', opacity: 0.8, weight: 5 }] },\n" +
                "                    createMarker: function() { return null; }\n" +
                "                }).on('routesfound', function(e) {\n" +
                "                    let summary = e.routes[0].summary;\n" +
                "                    window.currentRouteDistance = summary.totalDistance / 1000;\n" +
                "                    document.getElementById('distance').textContent = window.currentRouteDistance.toFixed(2) + ' km';\n" +
                "                    document.getElementById('duration').textContent = Math.round(summary.totalTime / 60) + ' min';\n" +
                "                }).addTo(map);\n" +
                "            }\n" +
                "        }\n" +
                "    </script>\n" +
                "</body>\n" +
                "</html>";
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(15, 25, 50));
        header.setBorder(new EmptyBorder(15, 30, 15, 30));

        JLabel titleLabel = new JLabel("RideFlow Passenger");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(Color.WHITE);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 0));
        rightPanel.setOpaque(false);

        JLabel userLabel = new JLabel("Welcome, " + username);
        userLabel.setForeground(new Color(180, 180, 200));

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setBackground(new Color(200, 50, 50));
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorder(new EmptyBorder(5, 15, 5, 15));
        logoutBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        logoutBtn.addActionListener(e -> handleLogout());

        rightPanel.add(userLabel);
        rightPanel.add(logoutBtn);
        header.add(titleLabel, BorderLayout.WEST);
        header.add(rightPanel, BorderLayout.EAST);
        return header;
    }

    private void handleLogout() {
        if (JOptionPane.showConfirmDialog(this, "Are you sure you want to logout?", "Logout",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            this.dispose();
            new LoginPage().setVisible(true);
        }
    }

    private JPanel createRequestRidePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(40, 70, 120));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel("Where to?");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLabel.setForeground(Color.WHITE);
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(10));

        pickupField = createLocationField("Pickup Location", "Click 'Set Pickup' on map");
        dropoffField = createLocationField("Destination", "Click 'Set Dropoff' on map");

        JLabel pickupLbl = new JLabel("Pickup:");
        pickupLbl.setForeground(Color.WHITE);
        panel.add(pickupLbl);
        panel.add(pickupField);
        panel.add(Box.createVerticalStrut(10));

        JLabel dropoffLbl = new JLabel("Destination:");
        dropoffLbl.setForeground(Color.WHITE);
        panel.add(dropoffLbl);
        panel.add(dropoffField);
        return panel;
    }

    private RoundedTextField createLocationField(String label, String placeholder) {
        RoundedTextField field = new RoundedTextField(placeholder, 20);
        field.setForeground(Color.WHITE);
        field.setCaretColor(Color.WHITE);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        field.setEditable(false);
        return field;
    }

    private JPanel createVehicleTypeSelectionPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(25, 45, 85));

        JLabel lbl = new JLabel("Select Service");
        lbl.setForeground(Color.WHITE);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        panel.add(lbl);
        panel.add(Box.createVerticalStrut(10));

        JPanel grid = new JPanel(new GridLayout(2, 2, 10, 10));
        grid.setBackground(new Color(25, 45, 85));

        String[] vehicles = {"Bike", "Car", "AC Car", "Premium"};
        Color[] colors = {new Color(76, 175, 80), new Color(33, 150, 243), new Color(255, 193, 7), new Color(156, 39, 176)};

        for (int i = 0; i < vehicles.length; i++) {
            final String type = vehicles[i];
            JButton btn = new JButton(type);
            btn.setBackground(colors[i]);
            btn.setForeground(Color.WHITE);
            btn.setOpaque(true);
            btn.setBorderPainted(false);
            btn.addActionListener(e -> {
                selectedVehicleType = type;
                selectedVehicleLabel.setText("Selected: " + type);
                updateEstimatedFare();
            });
            grid.add(btn);
        }
        panel.add(grid);

        selectedVehicleLabel = new JLabel("Selected: None");
        selectedVehicleLabel.setForeground(new Color(100, 200, 255));
        panel.add(Box.createVerticalStrut(10));
        panel.add(selectedVehicleLabel);
        return panel;
    }

    private JPanel createEstimatedFarePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(40, 70, 120));
        panel.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel titleLabel = new JLabel("💰 Estimated Fare");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLabel.setForeground(new Color(255, 235, 59));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(10));

        estimatedFareLabel = new JLabel("Rs. --");
        estimatedFareLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        estimatedFareLabel.setForeground(Color.WHITE);
        estimatedFareLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(estimatedFareLabel);

        JLabel infoLabel = new JLabel("Select route and vehicle to see fare");
        infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        infoLabel.setForeground(new Color(180, 180, 180));
        infoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(Box.createVerticalStrut(5));
        panel.add(infoLabel);

        return panel;
    }

    private void updateEstimatedFare() {
        if (currentRouteDistanceKm > 0 && !selectedVehicleType.equals("Select Vehicle Type")) {
            double rate = 0;
            switch (selectedVehicleType) {
                case "Bike": rate = 30; break;
                case "Car": rate = 50; break;
                case "AC Car": rate = 70; break;
                case "Premium": rate = 100; break;
                default: rate = 50;
            }
            double estimatedFare = currentRouteDistanceKm * rate;
            if (estimatedFare < 100) estimatedFare = 100; // Minimum fare

            estimatedFareLabel.setText(String.format("Rs. %.2f", estimatedFare));
        } else {
            estimatedFareLabel.setText("Rs. --");
        }
    }

    private JPanel createActionPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 10, 0));
        panel.setBackground(new Color(25, 45, 85));

        JButton btnRequest = createActionButton("Request Ride", new Color(0, 180, 100));
        btnRequest.addActionListener(e -> handleRequestRide());

        JButton btnHistory = createActionButton("History", new Color(50, 100, 200));
        btnHistory.addActionListener(e -> handleViewHistory());

        panel.add(btnRequest);
        panel.add(btnHistory);
        return panel;
    }

    private JButton createActionButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void handleRequestRide() {
        if (pickupLat == 0 || dropoffLat == 0 || selectedVehicleType.equals("Select Vehicle Type")) {
            JOptionPane.showMessageDialog(this, "Please select pickup, dropoff and vehicle type.");
            return;
        }

        if (currentRouteDistanceKm <= 0) {
            JOptionPane.showMessageDialog(this, "Calculating route... Please wait.");
            return;
        }

        // Calculate Fare
        double rate = 0;
        switch (selectedVehicleType) {
            case "Bike": rate = 30; break;
            case "Car": rate = 50; break;
            case "AC Car": rate = 70; break;
            case "Premium": rate = 100; break;
            default: rate = 50;
        }
        double estimatedFare = currentRouteDistanceKm * rate;
        if (estimatedFare < 100) estimatedFare = 100; // Minimum fare

        String pickupLoc = String.format("%.6f,%.6f", pickupLat, pickupLng);
        String dropoffLoc = String.format("%.6f,%.6f", dropoffLat, dropoffLng);

        currentRequestId = RideRequestManager.saveRideRequestWithId(username, pickupLoc, dropoffLoc, selectedVehicleType, String.format("%.2f", estimatedFare));

        if (currentRequestId > 0) {
            JOptionPane.showMessageDialog(this,
                    "Ride Requested!\nDistance: " + String.format("%.2f", currentRouteDistanceKm) +
                            " km\nEst. Fare: Rs. " + String.format("%.2f", estimatedFare) +
                            "\n\nWaiting for driver to accept..." +
                            "\nYou will be notified when a driver accepts.");
            rideHistory.push("To: " + dropoffLoc + " (Pending)");
        } else {
            JOptionPane.showMessageDialog(this, "Error requesting ride. Please try again.");
        }
    }

    private void handleViewHistory() {
        String history = RideRequestManager.getUserRideHistory(this.username);
        JTextArea textArea = new JTextArea(history);
        textArea.setBackground(new Color(20, 30, 60));
        textArea.setForeground(Color.WHITE);
        textArea.setFont(new Font("Courier New", Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, new JScrollPane(textArea), "My Rides", JOptionPane.PLAIN_MESSAGE);
    }

    static class RoundedTextField extends JTextField {
        private int radius;
        public RoundedTextField(String placeholder, int radius) {
            super(placeholder); this.radius = radius;
            setOpaque(false); setBorder(new EmptyBorder(5, 10, 5, 10));
        }
        protected void paintComponent(Graphics g) {
            g.setColor(new Color(60, 100, 160));
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            super.paintComponent(g);
        }
    }
}