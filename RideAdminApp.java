import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.Vector;

public class RideAdminApp extends JFrame {

    // Database Configuration
    private final String DB_URL = "jdbc:mysql://localhost:3306/rideflow_DB";
    private final String DB_USER = "root";
    private final String DB_PASS = "2D905Bdad"; // <--- CHANGE THIS

    public RideAdminApp() {
        setTitle("RideFlow - Admin Panel");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 600);
        setLocationRelativeTo(null);
        setResizable(false);

        // No need to load data into lists anymore; SQL handles it real-time.
        showLoginPage();
        setVisible(true);
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    // ===================== LOGIN PAGE =====================
    private void showLoginPage() {
        setSize(500, 600); // Reset size for login
        setLocationRelativeTo(null);
        JPanel loginPanel = createLoginPanel();
        setContentPane(loginPanel);
        revalidate();
        repaint();
    }

    private JPanel createLoginPanel() {
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(new Color(8, 33, 87, 187));
        mainPanel.setBorder(new EmptyBorder(40, 40, 40, 40));

        JLabel titleLabel = new JLabel("RideFlow Admin");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(10));

        JLabel subtitleLabel = new JLabel("Login to Dashboard");
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitleLabel.setForeground(new Color(251, 251, 251));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(subtitleLabel);
        mainPanel.add(Box.createVerticalStrut(40));

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(30, 30, 30, 30));

        JLabel usernameLabel = new JLabel("Username");
        usernameLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        usernameLabel.setForeground(new Color(32, 46, 55));
        formPanel.add(usernameLabel);
        formPanel.add(Box.createVerticalStrut(8));

        JTextField usernameField = new JTextField("admin");
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        formPanel.add(usernameField);
        formPanel.add(Box.createVerticalStrut(20));

        JLabel passwordLabel = new JLabel("Password");
        passwordLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        passwordLabel.setForeground(new Color(32, 46, 55));
        formPanel.add(passwordLabel);
        formPanel.add(Box.createVerticalStrut(8));

        JPasswordField passwordField = new JPasswordField("admin123");
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        formPanel.add(passwordField);
        formPanel.add(Box.createVerticalStrut(30));

        JButton loginButton = new JButton("Login");
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        loginButton.setFont(new Font("Segoe UI", Font.BOLD, 16));
        loginButton.setBackground(new Color(98, 234, 17, 228));
        loginButton.setForeground(Color.WHITE);
        loginButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        loginButton.addActionListener(e -> {
            String username = usernameField.getText();
            String password = new String(passwordField.getPassword());
            if (username.equals("admin") && password.equals("admin123")) {
                showAdminDashboard();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid credentials!", "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        });
        formPanel.add(loginButton);

        mainPanel.add(formPanel);
        return mainPanel;
    }

    // ===================== ADMIN DASHBOARD =====================
    private void showAdminDashboard() {
        setSize(1000, 700);
        setLocationRelativeTo(null);
        JPanel dashboardPanel = createDashboardPanel();
        setContentPane(dashboardPanel);
        revalidate();
        repaint();
    }

    private JPanel createDashboardPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(new Color(2, 29, 34, 136));

        JPanel headerPanel = new JPanel(new BorderLayout(10, 0));
        headerPanel.setBackground(new Color(53, 43, 37, 205));
        headerPanel.setPreferredSize(new Dimension(1000, 60));
        headerPanel.setBorder(new EmptyBorder(0, 15, 0, 15));

        JLabel headerTitle = new JLabel("Admin Dashboard - RideFlow");
        headerTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        headerTitle.setForeground(Color.WHITE);
        headerPanel.add(headerTitle, BorderLayout.WEST);

        JButton logoutButton = new JButton("Logout");
        logoutButton.setBackground(new Color(73, 11, 8, 255));
        logoutButton.setForeground(Color.WHITE);
        logoutButton.addActionListener(e -> showLoginPage());
        headerPanel.add(logoutButton, BorderLayout.EAST);

        mainPanel.add(headerPanel, BorderLayout.NORTH);

        JPanel contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(new Color(170, 10, 85, 132));
        contentPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel cardsWrapper = new JPanel(new GridBagLayout());
        cardsWrapper.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(20, 20, 20, 20);

        gbc.gridx = 0; gbc.gridy = 0;
        JPanel passengerCard = createDashboardCard("Passenger Dashboard", "View and manage all passenger accounts", new Color(6, 48, 71, 148));
        passengerCard.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { showUserTable("Passenger"); } });
        cardsWrapper.add(passengerCard, gbc);

        gbc.gridx = 1;
        JPanel driverCard = createDashboardCard("Driver Dashboard", "View and manage all driver accounts", new Color(48, 43, 25, 161));
        driverCard.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { showUserTable("Driver"); } });
        cardsWrapper.add(driverCard, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        JPanel searchCard = createDashboardCard("Search User", "Search for passenger or driver by username", new Color(11, 17, 41, 126));
        searchCard.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { showSearchPanel(); } });
        cardsWrapper.add(searchCard, gbc);

        gbc.gridx = 1;
        JPanel feedbackCard = createDashboardCard("Feedbacks", "View all passenger feedbacks", new Color(53, 76, 9));
        feedbackCard.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { showFeedbackPanel(); } });
        cardsWrapper.add(feedbackCard, gbc);

        contentPanel.add(cardsWrapper, BorderLayout.NORTH);
        JScrollPane scrollPane = new JScrollPane(contentPanel);
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        return mainPanel;
    }

    private JPanel createDashboardCard(String title, String description, Color bgColor) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(bgColor);
        card.setBorder(new EmptyBorder(20, 20, 20, 20));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));
        card.setPreferredSize(new Dimension(300, 150));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLabel.setForeground(Color.WHITE);
        card.add(titleLabel);
        card.add(Box.createVerticalStrut(10));

        JLabel descLabel = new JLabel("<html>" + description + "</html>");
        descLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        descLabel.setForeground(new Color(70, 164, 188));
        card.add(descLabel);

        return card;
    }

    // ===================== SQL TABLE LOGIC =====================
    private void showUserTable(String role) {
        JFrame frame = new JFrame(role + " Details");
        frame.setSize(800, 400);
        frame.setLocationRelativeTo(null);

        DefaultTableModel model = new DefaultTableModel();
        JTable table = new JTable(model);

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement("SELECT username, email, phone, license_number, vehicle_type FROM users WHERE role = ?")) {

            pstmt.setString(1, role);
            ResultSet rs = pstmt.executeQuery();
            ResultSetMetaData meta = rs.getMetaData();

            for (int i = 1; i <= meta.getColumnCount(); i++) model.addColumn(meta.getColumnName(i));

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                for (int i = 1; i <= meta.getColumnCount(); i++) row.add(rs.getObject(i));
                model.addRow(row);
            }
        } catch (SQLException e) { e.printStackTrace(); }

        JButton deleteBtn = new JButton("Delete Selected");
        deleteBtn.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow != -1) {
                String username = (String) table.getValueAt(selectedRow, 0);
                try (Connection conn = getConnection();
                     PreparedStatement pstmt = conn.prepareStatement("DELETE FROM users WHERE username = ?")) {
                    pstmt.setString(1, username);
                    pstmt.executeUpdate();
                    model.removeRow(selectedRow);
                } catch (SQLException ex) { ex.printStackTrace(); }
            }
        });

        frame.add(new JScrollPane(table), BorderLayout.CENTER);
        frame.add(deleteBtn, BorderLayout.SOUTH);
        frame.setVisible(true);
    }

    private void showSearchPanel() {
        JFrame searchFrame = new JFrame("Search Users");
        searchFrame.setSize(600, 400);
        searchFrame.setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JTextField usernameField = new JTextField(20);
        JButton searchBtn = new JButton("Search");
        JPanel inputPanel = new JPanel();
        inputPanel.add(new JLabel("Enter Username:"));
        inputPanel.add(usernameField);
        inputPanel.add(searchBtn);
        mainPanel.add(inputPanel, BorderLayout.NORTH);

        String[] columns = {"Role", "Username", "Email", "Phone", "Vehicle"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        JTable resultTable = new JTable(model);
        mainPanel.add(new JScrollPane(resultTable), BorderLayout.CENTER);

        searchBtn.addActionListener(e -> {
            model.setRowCount(0);
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("SELECT role, username, email, phone, vehicle_type FROM users WHERE username LIKE ?")) {
                pstmt.setString(1, "%" + usernameField.getText() + "%");
                ResultSet rs = pstmt.executeQuery();
                while (rs.next()) {
                    model.addRow(new Object[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5)});
                }
            } catch (SQLException ex) { ex.printStackTrace(); }
        });

        searchFrame.add(mainPanel);
        searchFrame.setVisible(true);
    }

    private void showFeedbackPanel() {
        JFrame frame = new JFrame("Feedbacks");
        frame.setSize(600, 400);
        frame.setLocationRelativeTo(null);

        DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Username", "Feedback"}, 0);
        JTable table = new JTable(model);

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM feedbacks")) {
            while (rs.next()) {
                model.addRow(new Object[]{rs.getInt("id"), rs.getString("username"), rs.getString("feedback")});
            }
        } catch (SQLException e) { e.printStackTrace(); }

        JButton delBtn = new JButton("Delete Feedback");
        delBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row != -1) {
                int id = (int) table.getValueAt(row, 0);
                try (Connection conn = getConnection();
                     PreparedStatement pstmt = conn.prepareStatement("DELETE FROM feedbacks WHERE id = ?")) {
                    pstmt.setInt(1, id);
                    pstmt.executeUpdate();
                    model.removeRow(row);
                } catch (SQLException ex) { ex.printStackTrace(); }
            }
        });

        frame.add(new JScrollPane(table), BorderLayout.CENTER);
        frame.add(delBtn, BorderLayout.SOUTH);
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(RideAdminApp::new);
    }
}