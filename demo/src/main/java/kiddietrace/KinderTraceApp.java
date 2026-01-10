package kiddietrace;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import com.mongodb.client.*;
import com.mongodb.MongoException;
import org.bson.Document;
import java.util.*;
import java.util.List;
import java.time.LocalDateTime;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import java.time.format.DateTimeFormatter;

// Main Application Class
public class KinderTraceApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new LoginFrame().setVisible(true);
        });
    }
}

// Database Manager
class DatabaseManager {
    private MongoClient client;
    private MongoDatabase db;
    private MongoCollection<Document> usersCollection;
    private MongoCollection<Document> missingChildrenCollection;
    private MongoCollection<Document> foundChildrenCollection;
    private boolean connected = false;

    public DatabaseManager() {
        try {
            client = MongoClients.create("mongodb://localhost:27017");
            db = client.getDatabase("kindertrace");
            usersCollection = db.getCollection("users");
            missingChildrenCollection = db.getCollection("missing_children");
            foundChildrenCollection = db.getCollection("found_children");
            
            // Test connection
            client.listDatabaseNames().first();
            connected = true;
            System.out.println("MongoDB connected successfully!");
            initializeDefaultData();
        } catch (MongoException e) {
            System.out.println("MongoDB not connected. Using mock data mode.");
            System.out.println("Error: " + e.getMessage());
            connected = false;
        } catch (Exception e) {
            System.out.println("Unexpected error: " + e.getMessage());
            connected = false;
        }
    }

    private void initializeDefaultData() {
        try {
            if (connected && usersCollection.countDocuments() == 0) {
                Document parent = new Document("username", "parent1")
                    .append("password", "pass123")
                    .append("userType", "parent")
                    .append("name", "John Doe")
                    .append("phone", "+1234567890");
                usersCollection.insertOne(parent);

                Document user = new Document("username", "user1")
                    .append("password", "pass123")
                    .append("userType", "user")
                    .append("name", "Jane Smith")
                    .append("phone", "+0987654321");
                usersCollection.insertOne(user);
                
                System.out.println("Default users created successfully!");
            }
        } catch (Exception e) {
            System.out.println("Error initializing default data: " + e.getMessage());
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public boolean authenticateUser(String username, String password, String userType) {
        if (!connected) {
            // Mock authentication
            return (username.equals("parent1") && password.equals("pass123") && userType.equals("parent")) ||
                   (username.equals("user1") && password.equals("pass123") && userType.equals("user"));
        }
        
        try {
            Document query = new Document("username", username)
                .append("password", password)
                .append("userType", userType);
            return usersCollection.find(query).first() != null;
        } catch (Exception e) {
            System.out.println("Authentication error: " + e.getMessage());
            return false;
        }
    }

    public boolean registerUser(String username, String password, String userType, String name, String phone) {
        if (!connected) {
            System.out.println("Registration successful in mock mode");
            return true;
        }
        
        try {
            // Check if username already exists
            Document existingUser = usersCollection.find(new Document("username", username)).first();
            if (existingUser != null) {
                return false;
            }
            
            Document user = new Document("username", username)
                .append("password", password)
                .append("userType", userType)
                .append("name", name)
                .append("phone", phone)
                .append("createdAt", LocalDateTime.now().toString());
            usersCollection.insertOne(user);
            return true;
        } catch (Exception e) {
            System.out.println("Registration error: " + e.getMessage());
            return false;
        }
    }

    public void reportMissingChild(Map<String, String> childData) {
        if (connected) {
            try {
                Document doc = new Document(childData)
                    .append("timestamp", LocalDateTime.now().toString())
                    .append("status", "missing");
                missingChildrenCollection.insertOne(doc);
                System.out.println("Missing child report saved to database");
            } catch (Exception e) {
                System.out.println("Error reporting missing child: " + e.getMessage());
            }
        } else {
            System.out.println("Missing child report (mock mode): " + childData.get("name"));
        }
    }

    public void reportFoundChild(Map<String, String> childData) {
        if (connected) {
            try {
                Document doc = new Document(childData)
                    .append("timestamp", LocalDateTime.now().toString())
                    .append("status", "found");
                foundChildrenCollection.insertOne(doc);
                System.out.println("Found child report saved to database");
            } catch (Exception e) {
                System.out.println("Error reporting found child: " + e.getMessage());
            }
        } else {
            System.out.println("Found child report (mock mode): " + childData.get("name"));
        }
    }

    public List<Map<String, String>> getMissingChildren() {
        List<Map<String, String>> children = new ArrayList<>();
        
        if (!connected) {
            // Return mock data
            Map<String, String> mockChild1 = new HashMap<>();
            mockChild1.put("name", "Emma Johnson");
            mockChild1.put("age", "7");
            mockChild1.put("gender", "Female");
            mockChild1.put("lastSeen", "Central Park, NY");
            mockChild1.put("description", "Wearing blue dress with white flowers, brown hair, brown eyes");
            mockChild1.put("parentContact", "+1234567890");
            mockChild1.put("timestamp", LocalDateTime.now().minusHours(2).toString());
            children.add(mockChild1);
            
            Map<String, String> mockChild2 = new HashMap<>();
            mockChild2.put("name", "Michael Smith");
            mockChild2.put("age", "5");
            mockChild2.put("gender", "Male");
            mockChild2.put("lastSeen", "Shopping Mall Downtown");
            mockChild2.put("description", "Wearing red t-shirt and blue jeans, blonde hair");
            mockChild2.put("parentContact", "+1234567891");
            mockChild2.put("timestamp", LocalDateTime.now().minusHours(5).toString());
            children.add(mockChild2);
            
            return children;
        }
        
        try {
            for (Document doc : missingChildrenCollection.find().sort(new Document("timestamp", -1))) {
                Map<String, String> child = new HashMap<>();
                doc.forEach((k, v) -> child.put(k, v != null ? v.toString() : "N/A"));
                children.add(child);
            }
        } catch (Exception e) {
            System.out.println("Error fetching missing children: " + e.getMessage());
        }
        
        return children;
    }

    public List<Map<String, String>> getFoundChildren() {
        List<Map<String, String>> children = new ArrayList<>();
        
        if (!connected) {
            // Return mock data
            Map<String, String> mockChild = new HashMap<>();
            mockChild.put("name", "Unknown Child");
            mockChild.put("age", "5");
            mockChild.put("gender", "Male");
            mockChild.put("foundLocation", "City Mall");
            mockChild.put("description", "Wearing red shirt with cartoon character");
            mockChild.put("finderContact", "+0987654321");
            mockChild.put("timestamp", LocalDateTime.now().minusHours(1).toString());
            children.add(mockChild);
            return children;
        }
        
        try {
            for (Document doc : foundChildrenCollection.find().sort(new Document("timestamp", -1))) {
                Map<String, String> child = new HashMap<>();
                doc.forEach((k, v) -> child.put(k, v != null ? v.toString() : "N/A"));
                children.add(child);
            }
        } catch (Exception e) {
            System.out.println("Error fetching found children: " + e.getMessage());
        }
        
        return children;
    }

    public void close() {
        if (client != null) {
            try {
                client.close();
                System.out.println("MongoDB connection closed");
            } catch (Exception e) {
                System.out.println("Error closing connection: " + e.getMessage());
            }
        }
    }
    public boolean markChildAsFound(Map<String, String> childData, String foundLocation, 
                                 String finderContact, String foundDetails) {
    if (!connected) {
        System.out.println("Child marked as found (mock mode): " + childData.get("name"));
        return true;
    }
    
    try {
        String childName = childData.get("name");
        String childAge = childData.get("age");
        
        // Find and update the document in missing_children collection
        Document query = new Document("name", childName)
                        .append("age", childAge);
        
        Document update = new Document("$set", new Document()
            .append("status", "found")
            .append("foundLocation", foundLocation)
            .append("finderContact", finderContact)
            .append("foundDetails", foundDetails)
            .append("foundTimestamp", LocalDateTime.now().toString()));
        
        // Update the document
        missingChildrenCollection.updateOne(query, update);
        
        System.out.println("Child marked as found: " + childName);
        return true;
        
    } catch (Exception e) {
        System.out.println("Error marking child as found: " + e.getMessage());
        e.printStackTrace();
        return false;
    }
}
}

// Login Frame

class LoginFrame extends JFrame {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JComboBox<String> userTypeCombo;
    private DatabaseManager dbManager;

    // Original constructor for initial app launch
    public LoginFrame() {
        this(new DatabaseManager());
    }

    // Constructor that accepts DatabaseManager (for logout)
    public LoginFrame(DatabaseManager dbManager) {
        this.dbManager = dbManager;
        setTitle("KinderTrace - Login");
        setSize(450, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(new Color(240, 248, 255));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        // Header
        JLabel titleLabel = new JLabel("KinderTrace");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 32));
        titleLabel.setForeground(new Color(51, 122, 183));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel subtitleLabel = new JLabel("Child Safety System");
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        subtitleLabel.setForeground(new Color(108, 117, 125));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Connection status
        JLabel statusLabel = new JLabel(dbManager.isConnected() ? 
            "✓ Database Connected" : "⚠ Running in Mock Mode");
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        statusLabel.setForeground(dbManager.isConnected() ? 
            new Color(92, 184, 92) : new Color(255, 140, 0));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        mainPanel.add(titleLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        mainPanel.add(subtitleLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        mainPanel.add(statusLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 30)));

        // Form Fields
        JLabel userTypeLabel = new JLabel("User Type:");
        userTypeLabel.setFont(new Font("Arial", Font.BOLD, 14));
        userTypeCombo = new JComboBox<>(new String[]{"Parent/Guardian", "Citizen User"});
        userTypeCombo.setMaximumSize(new Dimension(350, 35));
        
        JLabel usernameLabel = new JLabel("Username:");
        usernameLabel.setFont(new Font("Arial", Font.BOLD, 14));
        usernameField = new JTextField();
        usernameField.setMaximumSize(new Dimension(350, 35));
        usernameField.setFont(new Font("Arial", Font.PLAIN, 14));
        
        JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setFont(new Font("Arial", Font.BOLD, 14));
        passwordField = new JPasswordField();
        passwordField.setMaximumSize(new Dimension(350, 35));
        passwordField.setFont(new Font("Arial", Font.PLAIN, 14));

        // Add Enter key support
        passwordField.addActionListener(e -> handleLogin());

        mainPanel.add(userTypeLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        mainPanel.add(userTypeCombo);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        mainPanel.add(usernameLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        mainPanel.add(usernameField);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        mainPanel.add(passwordLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        mainPanel.add(passwordField);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 30)));

        // Demo credentials info
        if (!dbManager.isConnected()) {
            JLabel demoLabel = new JLabel("<html><center>Demo Credentials:<br>" +
                "Parent: parent1 / pass123<br>" +
                "User: user1 / pass123</center></html>");
            demoLabel.setFont(new Font("Arial", Font.PLAIN, 11));
            demoLabel.setForeground(new Color(108, 117, 125));
            demoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            mainPanel.add(demoLabel);
            mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        }

        // Buttons
        JButton loginBtn = createStyledButton("Login", new Color(51, 122, 183));
        loginBtn.addActionListener(e -> handleLogin());
        
        JButton signupBtn = createStyledButton("Sign Up", new Color(92, 184, 92));
        signupBtn.addActionListener(e -> {
            new SignupFrame(dbManager).setVisible(true);
            dispose();
        });

        mainPanel.add(loginBtn);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        mainPanel.add(signupBtn);

        add(mainPanel);
        
        // Set focus to username field
        SwingUtilities.invokeLater(() -> usernameField.requestFocusInWindow());
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String userTypeDisplay = (String) userTypeCombo.getSelectedItem();
        
        // Convert display text to database user type
        String userType = userTypeDisplay.equals("Parent/Guardian") ? "parent" : "user";

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Please fill in all fields!",
                "Error",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (dbManager.authenticateUser(username, password, userType)) {
            JOptionPane.showMessageDialog(this,
                "Login successful!",
                "Success",
                JOptionPane.INFORMATION_MESSAGE);
            
            if (userType.equals("parent")) {
                new ParentDashboard(dbManager, username).setVisible(true);
            } else {
                new UserDashboard(dbManager, username).setVisible(true);
            }
            dispose();
        } else {
            JOptionPane.showMessageDialog(this,
                "Invalid credentials!",
                "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private JButton createStyledButton(String text, Color bgColor) {
        JButton btn = new JButton(text);
        btn.setMaximumSize(new Dimension(350, 40));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setFont(new Font("Arial", Font.BOLD, 14));
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setBackground(bgColor.darker());
            }
            public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(bgColor);
            }
        });
        
        return btn;
    }
}

// Signup Frame
class SignupFrame extends JFrame {
    private DatabaseManager dbManager;
    private JTextField usernameField, nameField, phoneField;
    private JPasswordField passwordField, confirmPasswordField;
    private JComboBox<String> userTypeCombo;

    public SignupFrame(DatabaseManager dbManager) {
        this.dbManager = dbManager;
        setTitle("KinderTrace - Sign Up");
        setSize(450, 700);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(new Color(240, 248, 255));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JLabel titleLabel = new JLabel("Create Account");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 28));
        titleLabel.setForeground(new Color(51, 122, 183));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        mainPanel.add(titleLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 30)));

        // Form fields
        addField(mainPanel, "User Type:", userTypeCombo = new JComboBox<>(new String[]{"Parent/Guardian", "Citizen User"}));
        addField(mainPanel, "Full Name:", nameField = new JTextField());
        addField(mainPanel, "Username:", usernameField = new JTextField());
        addField(mainPanel, "Phone Number:", phoneField = new JTextField());
        addField(mainPanel, "Password:", passwordField = new JPasswordField());
        addField(mainPanel, "Confirm Password:", confirmPasswordField = new JPasswordField());

        // Add Enter key support
        confirmPasswordField.addActionListener(e -> handleSignup());

        JButton signupBtn = createStyledButton("Sign Up", new Color(92, 184, 92));
        signupBtn.addActionListener(e -> handleSignup());
        
        JButton backBtn = createStyledButton("Back to Login", new Color(108, 117, 125));
        backBtn.addActionListener(e -> {
            new LoginFrame(dbManager).setVisible(true);
            dispose();
        });

        mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        mainPanel.add(signupBtn);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        mainPanel.add(backBtn);

        JScrollPane scrollPane = new JScrollPane(mainPanel);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane);
    }

    private void addField(JPanel panel, String labelText, JComponent field) {
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Arial", Font.BOLD, 14));
        field.setMaximumSize(new Dimension(350, 35));
        if (field instanceof JTextField) {
            ((JTextField) field).setFont(new Font("Arial", Font.PLAIN, 14));
        } else if (field instanceof JComboBox) {
            ((JComboBox<?>) field).setFont(new Font("Arial", Font.PLAIN, 14));
        }
        panel.add(label);
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(field);
        panel.add(Box.createRigidArea(new Dimension(0, 15)));
    }

    private void handleSignup() {
        String name = nameField.getText().trim();
        String username = usernameField.getText().trim();
        String phone = phoneField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());
        String userTypeDisplay = (String) userTypeCombo.getSelectedItem();
        
        // Convert display text to database user type
        String userType = userTypeDisplay.equals("Parent/Guardian") ? "parent" : "user";

        // Validation
        if (name.isEmpty() || username.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Please fill all fields!", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (username.length() < 3) {
            JOptionPane.showMessageDialog(this, 
                "Username must be at least 3 characters long!", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (password.length() < 6) {
            JOptionPane.showMessageDialog(this, 
                "Password must be at least 6 characters long!", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!password.equals(confirmPassword)) {
            JOptionPane.showMessageDialog(this, 
                "Passwords do not match!", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            passwordField.setText("");
            confirmPasswordField.setText("");
            return;
        }

        if (!phone.matches("^\\+?[0-9]{10,15}$")) {
            JOptionPane.showMessageDialog(this, 
                "Please enter a valid phone number (10-15 digits, optional + prefix)", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (dbManager.registerUser(username, password, userType, name, phone)) {
            JOptionPane.showMessageDialog(this, 
                "Registration successful! Please login with your credentials.", 
                "Success", 
                JOptionPane.INFORMATION_MESSAGE);
            new LoginFrame(dbManager).setVisible(true);
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, 
                "Registration failed! Username may already exist.", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private JButton createStyledButton(String text, Color bgColor) {
        JButton btn = new JButton(text);
        btn.setMaximumSize(new Dimension(350, 40));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setFont(new Font("Arial", Font.BOLD, 14));
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setBackground(bgColor.darker());
            }
            public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(bgColor);
            }
        });
        
        return btn;
    }
}
// Parent Dashboard
class ParentDashboard extends JFrame {
    private DatabaseManager dbManager;
    private String username;

    public ParentDashboard(DatabaseManager dbManager, String username) {
        this.dbManager = dbManager;
        this.username = username;
        setTitle("KinderTrace - Parent Dashboard");
        setSize(900, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(new Color(240, 248, 255));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(51, 122, 183));
        headerPanel.setPreferredSize(new Dimension(0, 80));
        
        JLabel headerLabel = new JLabel("Parent/Guardian Dashboard");
        headerLabel.setFont(new Font("Arial", Font.BOLD, 26));
        headerLabel.setForeground(Color.WHITE);
        headerLabel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
        
        JLabel welcomeLabel = new JLabel("Welcome! Report and track missing children");
        welcomeLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        welcomeLabel.setForeground(new Color(230, 240, 255));
        welcomeLabel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
        
        JPanel headerTextPanel = new JPanel();
        headerTextPanel.setLayout(new BoxLayout(headerTextPanel, BoxLayout.Y_AXIS));
        headerTextPanel.setBackground(new Color(51, 122, 183));
        headerTextPanel.add(headerLabel);
        headerTextPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        headerTextPanel.add(welcomeLabel);
        
        headerPanel.add(headerTextPanel, BorderLayout.CENTER);

        // Button Panel - Changed to 3 rows to accommodate new button
        JPanel buttonPanel = new JPanel(new GridLayout(3, 1, 10, 10));
        buttonPanel.setBackground(new Color(240, 248, 255));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(40, 150, 40, 150));

        JButton reportBtn = createDashboardButton(
            "⚠ Report Missing Child", 
            new Color(220, 53, 69),
            "Submit a missing child report");
        reportBtn.addActionListener(e -> new ReportMissingChildFrame(dbManager, username).setVisible(true));

        JButton viewListBtn = createDashboardButton(
            "📋 View Missing Children List", 
            new Color(51, 122, 183),
            "Browse all reported missing children");
        viewListBtn.addActionListener(e -> new ViewMissingChildrenFrame(dbManager).setVisible(true));

        JButton viewStatusBtn = createDashboardButton(
            "🔍 View Your Report Status", 
            new Color(40, 167, 69),
            "Check the status of your reported cases");
        viewStatusBtn.addActionListener(e -> new ViewReportStatusFrame(dbManager, username).setVisible(true));

        buttonPanel.add(reportBtn);
        buttonPanel.add(viewListBtn);
        buttonPanel.add(viewStatusBtn);

        // Updated logout button with darker color for better visibility
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setFont(new Font("Arial", Font.BOLD, 14));
        logoutBtn.setBackground(new Color(52, 58, 64)); // Darker gray for better visibility
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        logoutBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        logoutBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                logoutBtn.setBackground(new Color(33, 37, 41)); // Even darker on hover
            }
            public void mouseExited(MouseEvent e) {
                logoutBtn.setBackground(new Color(52, 58, 64));
            }
        });
        
        logoutBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to logout?",
                "Confirm Logout",
                JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                new LoginFrame().setVisible(true);
                dispose();
            }
        });

        JPanel footerPanel = new JPanel();
        footerPanel.setBackground(new Color(240, 248, 255));
        footerPanel.add(logoutBtn);

        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(buttonPanel, BorderLayout.CENTER);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private JButton createDashboardButton(String text, Color bgColor, String tooltip) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Arial", Font.BOLD, 18));
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setToolTipText(tooltip);
        
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(bgColor.darker());
            }
            public void mouseExited(MouseEvent e) {
                btn.setBackground(bgColor);
            }
        });
        
        return btn;
    }
}// Report Missing Child Frame

class ReportMissingChildFrame extends JFrame {
    private DatabaseManager dbManager;
    private String username;
    private JTextField nameField, ageField, lastSeenField, contactField, imagePathField;
    private JComboBox<String> genderCombo;
    private JTextArea descriptionArea;

    public ReportMissingChildFrame(DatabaseManager dbManager, String username) {
        this.dbManager = dbManager;
        this.username = username;
        setTitle("Report Missing Child");
        setSize(650, 750);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        JLabel titleLabel = new JLabel("Report Missing Child");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 26));
        titleLabel.setForeground(new Color(220, 53, 69));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel subtitleLabel = new JLabel("Please provide detailed information");
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        subtitleLabel.setForeground(new Color(108, 117, 125));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        mainPanel.add(titleLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        mainPanel.add(subtitleLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 25)));

        nameField = addTextField(mainPanel, "Child's Full Name: *");
        ageField = addTextField(mainPanel, "Age: *");
        
        JLabel genderLabel = new JLabel("Gender: *");
        genderLabel.setFont(new Font("Arial", Font.BOLD, 14));
        genderCombo = new JComboBox<>(new String[]{"Male", "Female", "Other"});
        genderCombo.setMaximumSize(new Dimension(550, 35));
        genderCombo.setFont(new Font("Arial", Font.PLAIN, 14));
        mainPanel.add(genderLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        mainPanel.add(genderCombo);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        lastSeenField = addTextField(mainPanel, "Last Seen Location: *");
        
        JLabel descLabel = new JLabel("Physical Description: *");
        descLabel.setFont(new Font("Arial", Font.BOLD, 14));
        descriptionArea = new JTextArea(4, 20);
        descriptionArea.setFont(new Font("Arial", Font.PLAIN, 14));
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.GRAY),
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        JScrollPane scrollPane = new JScrollPane(descriptionArea);
        scrollPane.setMaximumSize(new Dimension(550, 100));
        mainPanel.add(descLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        mainPanel.add(scrollPane);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        imagePathField = addTextField(mainPanel, "Image Path (optional):");
        contactField = addTextField(mainPanel, "Your Contact Number: *");

        JLabel noteLabel = new JLabel("* Required fields");
        noteLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        noteLabel.setForeground(new Color(220, 53, 69));
        noteLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(noteLabel);

        JButton submitBtn = createStyledButton("Submit Report", new Color(92, 184, 92));
        submitBtn.addActionListener(e -> handleSubmit());

        JButton closeBtn = createStyledButton("Cancel", new Color(108, 117, 125));
        closeBtn.addActionListener(e -> dispose());

        mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        mainPanel.add(submitBtn);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        mainPanel.add(closeBtn);

        JScrollPane mainScroll = new JScrollPane(mainPanel);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(mainScroll);
    }

    private JTextField addTextField(JPanel panel, String labelText) {
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Arial", Font.BOLD, 14));
        JTextField field = new JTextField();
        field.setMaximumSize(new Dimension(550, 35));
        field.setFont(new Font("Arial", Font.PLAIN, 14));
        panel.add(label);
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(field);
        panel.add(Box.createRigidArea(new Dimension(0, 15)));
        return field;
    }

    private void handleSubmit() {
        String name = nameField.getText().trim();
        String age = ageField.getText().trim();
        String lastSeen = lastSeenField.getText().trim();
        String contact = contactField.getText().trim();
        String description = descriptionArea.getText().trim();
        String gender = (String) genderCombo.getSelectedItem();
        String imagePath = imagePathField.getText().trim();

        // Validation
        if (name.isEmpty() || age.isEmpty() || lastSeen.isEmpty() || 
            contact.isEmpty() || description.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Please fill all required fields (marked with *)!", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Validate age is a number
        try {
            int ageValue = Integer.parseInt(age);
            if (ageValue < 0 || ageValue > 18) {
                JOptionPane.showMessageDialog(this, 
                    "Please enter a valid age (0-18)!", 
                    "Error", 
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, 
                "Age must be a number!", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Validate phone number
        if (!contact.matches("^\\+?[0-9]{10,15}$")) {
            JOptionPane.showMessageDialog(this, 
                "Please enter a valid phone number!", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        Map<String, String> childData = new HashMap<>();
        childData.put("name", name);
        childData.put("age", age);
        childData.put("gender", gender);
        childData.put("lastSeen", lastSeen);
        childData.put("description", description);
        childData.put("parentContact", contact);
        childData.put("imagePath", imagePath);
        childData.put("reportedBy", username); // Add the username who reported

        dbManager.reportMissingChild(childData);
        JOptionPane.showMessageDialog(this, 
            "Missing child report submitted successfully!\nAuthorities have been notified.", 
            "Success", 
            JOptionPane.INFORMATION_MESSAGE);
        dispose();
    }

    private JButton createStyledButton(String text, Color bgColor) {
        JButton btn = new JButton(text);
        btn.setMaximumSize(new Dimension(550, 40));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setFont(new Font("Arial", Font.BOLD, 14));
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setBackground(bgColor.darker());
            }
            public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(bgColor);
            }
        });
        
        return btn;
    }
}// View Missing Children Frame

class ViewMissingChildrenFrame extends JFrame {
    private DatabaseManager dbManager;

    public ViewMissingChildrenFrame(DatabaseManager dbManager) {
        this.dbManager = dbManager;
        setTitle("Missing Children List");
        setSize(950, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(new Color(220, 53, 69));
        headerPanel.setPreferredSize(new Dimension(0, 70));
        
        JLabel titleLabel = new JLabel("Missing Children - Recent Reports");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(Color.WHITE);
        
        headerPanel.add(titleLabel);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(Color.WHITE);

        List<Map<String, String>> allChildren = dbManager.getMissingChildren();
        
        // Filter to show only children who are still missing
        int missingCount = 0;
        for (Map<String, String> child : allChildren) {
            String status = child.getOrDefault("status", "missing").toLowerCase();
            
            // Only show children with "missing" status
            if (status.equals("missing")) {
                listPanel.add(createChildCard(child));
                listPanel.add(Box.createRigidArea(new Dimension(0, 15)));
                missingCount++;
            }
        }
        
        if (missingCount == 0) {
            JPanel emptyPanel = new JPanel();
            emptyPanel.setLayout(new BoxLayout(emptyPanel, BoxLayout.Y_AXIS));
            emptyPanel.setBackground(Color.WHITE);
            emptyPanel.setBorder(BorderFactory.createEmptyBorder(50, 0, 0, 0));
            
            JLabel emptyLabel = new JLabel("No missing children reports found.");
            emptyLabel.setFont(new Font("Arial", Font.PLAIN, 18));
            emptyLabel.setForeground(new Color(108, 117, 125));
            emptyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            
            JLabel subLabel = new JLabel("Check back later for updates.");
            subLabel.setFont(new Font("Arial", Font.PLAIN, 14));
            subLabel.setForeground(new Color(108, 117, 125));
            subLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            
            emptyPanel.add(emptyLabel);
            emptyPanel.add(Box.createRigidArea(new Dimension(0, 10)));
            emptyPanel.add(subLabel);
            
            listPanel.add(emptyPanel);
        }

        JScrollPane scrollPane = new JScrollPane(listPanel);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());

        // Button Panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttonPanel.setBackground(Color.WHITE);

        JButton refreshBtn = new JButton("🔄 Refresh");
        refreshBtn.setFont(new Font("Arial", Font.BOLD, 14));
        refreshBtn.setBackground(new Color(51, 122, 183));
        refreshBtn.setForeground(Color.WHITE);
        refreshBtn.setFocusPainted(false);
        refreshBtn.setPreferredSize(new Dimension(120, 40));
        refreshBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        refreshBtn.addActionListener(e -> {
            dispose();
            new ViewMissingChildrenFrame(dbManager).setVisible(true);
        });
        
        JButton closeBtn = new JButton("Close");
        closeBtn.setFont(new Font("Arial", Font.BOLD, 14));
        closeBtn.setBackground(new Color(108, 117, 125));
        closeBtn.setForeground(Color.WHITE);
        closeBtn.setFocusPainted(false);
        closeBtn.setPreferredSize(new Dimension(120, 40));
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dispose());
        
        // Add hover effects
        addHoverEffect(refreshBtn, new Color(51, 122, 183));
        addHoverEffect(closeBtn, new Color(108, 117, 125));
        
        buttonPanel.add(refreshBtn);
        buttonPanel.add(closeBtn);

        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private JPanel createChildCard(Map<String, String> child) {
        JPanel card = new JPanel();
        card.setLayout(new BorderLayout(15, 15));
        card.setBackground(new Color(255, 245, 245));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 53, 69), 2),
            BorderFactory.createEmptyBorder(15, 20, 15, 20)
        ));
        card.setMaximumSize(new Dimension(900, 220));

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBackground(new Color(255, 245, 245));

        addInfo(infoPanel, "👤 Name: " + child.getOrDefault("name", "N/A"), true, 18);
        addInfo(infoPanel, "Age: " + child.getOrDefault("age", "N/A") + 
                " | Gender: " + child.getOrDefault("gender", "N/A"), false, 14);
        addInfo(infoPanel, "📍 Last Seen: " + child.getOrDefault("lastSeen", "N/A"), false, 14);
        addInfo(infoPanel, "📝 Description: " + child.getOrDefault("description", "N/A"), false, 14);
        addInfo(infoPanel, "📞 Contact: " + child.getOrDefault("parentContact", "N/A"), false, 14);
        
        String timestamp = child.getOrDefault("timestamp", "N/A");
        try {
            if (timestamp.length() > 19) {
                timestamp = timestamp.substring(0, 19).replace('T', ' ');
            }
        } catch (Exception e) {
            timestamp = "N/A";
        }
        addInfo(infoPanel, "🕐 Reported: " + timestamp, false, 13);

        // Status badge (should always be "MISSING" in this view)
        JPanel statusPanel = new JPanel();
        statusPanel.setBackground(new Color(255, 245, 245));
        statusPanel.setLayout(new BoxLayout(statusPanel, BoxLayout.Y_AXIS));
        
        JLabel statusBadge = new JLabel("⚠ MISSING");
        statusBadge.setFont(new Font("Arial", Font.BOLD, 16));
        statusBadge.setForeground(Color.WHITE);
        statusBadge.setBackground(new Color(220, 53, 69));
        statusBadge.setOpaque(true);
        statusBadge.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        statusBadge.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        statusPanel.add(Box.createVerticalGlue());
        statusPanel.add(statusBadge);
        statusPanel.add(Box.createVerticalGlue());

        card.add(infoPanel, BorderLayout.CENTER);
        card.add(statusPanel, BorderLayout.EAST);

        return card;
    }

    private void addInfo(JPanel panel, String text, boolean isBold, int fontSize) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", isBold ? Font.BOLD : Font.PLAIN, fontSize));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(label);
        panel.add(Box.createRigidArea(new Dimension(0, 6)));
    }
    
    private void addHoverEffect(JButton button, Color originalColor) {
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(originalColor.darker());
            }
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(originalColor);
            }
        });
    }
}

class ViewReportStatusFrame extends JFrame {
    private DatabaseManager dbManager;
    private JTable reportTable;
    private DefaultTableModel tableModel;
    private String currentUsername; // Store logged-in username

    public ViewReportStatusFrame(DatabaseManager dbManager, String username) {
        this.dbManager = dbManager;
        this.currentUsername = username;
        setTitle("KinderTrace - Your Report Status");
        setSize(1000, 600);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(new Color(240, 248, 255));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(40, 167, 69));
        headerPanel.setPreferredSize(new Dimension(0, 80));
        
        JLabel headerLabel = new JLabel("Your Report Status");
        headerLabel.setFont(new Font("Arial", Font.BOLD, 26));
        headerLabel.setForeground(Color.WHITE);
        headerLabel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
        
        JLabel subtitleLabel = new JLabel("Track the status of your reported cases");
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        subtitleLabel.setForeground(new Color(230, 255, 230));
        subtitleLabel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
        
        JPanel headerTextPanel = new JPanel();
        headerTextPanel.setLayout(new BoxLayout(headerTextPanel, BoxLayout.Y_AXIS));
        headerTextPanel.setBackground(new Color(40, 167, 69));
        headerTextPanel.add(headerLabel);
        headerTextPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        headerTextPanel.add(subtitleLabel);
        
        headerPanel.add(headerTextPanel, BorderLayout.CENTER);

        // Table
        String[] columnNames = {"Child Name", "Age", "Gender", "Report Date", "Status", "Last Seen Location"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        reportTable = new JTable(tableModel);
        reportTable.setFont(new Font("Arial", Font.PLAIN, 14));
        reportTable.setRowHeight(30);
        reportTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        reportTable.getTableHeader().setBackground(new Color(51, 122, 183));
        reportTable.getTableHeader().setForeground(Color.WHITE);
        reportTable.setSelectionBackground(new Color(173, 216, 230));
        
        // Custom renderer for status column
        reportTable.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                
                if (value != null) {
                    String status = value.toString().toLowerCase();
                    if (status.contains("found")) {
                        c.setBackground(new Color(200, 255, 200));
                        c.setForeground(new Color(0, 100, 0));
                        setFont(getFont().deriveFont(Font.BOLD));
                    } else if (status.contains("missing")) {
                        c.setBackground(new Color(255, 200, 200));
                        c.setForeground(new Color(139, 0, 0));
                        setFont(getFont().deriveFont(Font.BOLD));
                    } else {
                        c.setBackground(Color.WHITE);
                        c.setForeground(Color.BLACK);
                    }
                }
                
                if (isSelected) {
                    c.setBackground(new Color(173, 216, 230));
                }
                
                setHorizontalAlignment(SwingConstants.CENTER);
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(reportTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200)));

        // Info Panel
        JPanel infoPanel = new JPanel();
        infoPanel.setBackground(new Color(255, 252, 230));
        infoPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(255, 193, 7)),
            BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        
        JLabel infoLabel = new JLabel("ℹ Double-click on a row to view detailed information");
        infoLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        infoLabel.setForeground(new Color(133, 100, 4));
        infoPanel.add(infoLabel);

        // Button Panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setBackground(new Color(240, 248, 255));

        JButton refreshBtn = new JButton("🔄 Refresh");
        refreshBtn.setFont(new Font("Arial", Font.BOLD, 14));
        refreshBtn.setBackground(new Color(51, 122, 183));
        refreshBtn.setForeground(Color.WHITE);
        refreshBtn.setFocusPainted(false);
        refreshBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        refreshBtn.addActionListener(e -> loadReports());

        JButton closeBtn = new JButton("Close");
        closeBtn.setFont(new Font("Arial", Font.BOLD, 14));
        closeBtn.setBackground(new Color(108, 117, 125));
        closeBtn.setForeground(Color.WHITE);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dispose());

        buttonPanel.add(refreshBtn);
        buttonPanel.add(closeBtn);

        // Center Panel
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBackground(new Color(240, 248, 255));
        centerPanel.add(infoPanel, BorderLayout.NORTH);
        centerPanel.add(scrollPane, BorderLayout.CENTER);

        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);

        // Double-click listener for detailed view
        reportTable.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = reportTable.getSelectedRow();
                    if (row != -1) {
                        showDetailedView(row);
                    }
                }
            }
        });

        loadReports();
    }

    private void loadReports() {
        tableModel.setRowCount(0);
        
        try {
            // Get all missing children reports
            List<Map<String, String>> missingChildren = dbManager.getMissingChildren();
            
            int count = 0;
            for (Map<String, String> child : missingChildren) {
                // Filter by current user's username (assuming reportedBy field exists)
                String reportedBy = child.getOrDefault("reportedBy", "");
                
                if (reportedBy.equals(currentUsername)) {
                    Object[] row = {
                        child.getOrDefault("name", "N/A"),
                        child.getOrDefault("age", "N/A"),
                        child.getOrDefault("gender", "N/A"),
                        child.getOrDefault("timestamp", "N/A"),
                        child.getOrDefault("status", "Missing"),
                        child.getOrDefault("lastSeen", "N/A")
                    };
                    tableModel.addRow(row);
                    count++;
                }
            }
            
            if (count == 0) {
                JOptionPane.showMessageDialog(this,
                    "You have no reported cases.\nReports you make will appear here.",
                    "No Reports",
                    JOptionPane.INFORMATION_MESSAGE);
            }
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Error loading reports: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    private void showDetailedView(int row) {
        String childName = tableModel.getValueAt(row, 0).toString();
        String age = tableModel.getValueAt(row, 1).toString();
        String gender = tableModel.getValueAt(row, 2).toString();
        String reportDate = tableModel.getValueAt(row, 3).toString();
        String status = tableModel.getValueAt(row, 4).toString();
        String location = tableModel.getValueAt(row, 5).toString();
        
        // Get full details from database
        List<Map<String, String>> missingChildren = dbManager.getMissingChildren();
        Map<String, String> fullDetails = null;
        
        for (Map<String, String> child : missingChildren) {
            if (child.get("name").equals(childName) && 
                child.getOrDefault("reportedBy", "").equals(currentUsername)) {
                fullDetails = child;
                break;
            }
        }
        
        // Create custom panel for detailed view
        JPanel detailPanel = new JPanel(new BorderLayout(15, 15));
        detailPanel.setBackground(Color.WHITE);
        detailPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Left side - Details
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(Color.WHITE);
        
        StringBuilder details = new StringBuilder();
        details.append("═══════════════════════════════════════\n");
        details.append("           REPORT DETAILS\n");
        details.append("═══════════════════════════════════════\n\n");
        details.append("Child Name: ").append(childName).append("\n");
        details.append("Age: ").append(age).append(" years old\n");
        details.append("Gender: ").append(gender).append("\n");
        details.append("Report Date: ").append(reportDate).append("\n");
        details.append("Last Seen Location: ").append(location).append("\n\n");
        
        if (fullDetails != null) {
            details.append("Description: ").append(fullDetails.getOrDefault("description", "N/A")).append("\n");
            details.append("Parent Contact: ").append(fullDetails.getOrDefault("parentContact", "N/A")).append("\n\n");
            
            // Add found details if child is found
            if (status.toLowerCase().contains("found")) {
                details.append("─────────────────────────────────────\n");
                details.append("         FOUND INFORMATION\n");
                details.append("─────────────────────────────────────\n\n");
                details.append("Found Location: ").append(fullDetails.getOrDefault("foundLocation", "N/A")).append("\n");
                details.append("Finder Contact: ").append(fullDetails.getOrDefault("finderContact", "N/A")).append("\n");
                details.append("Found Details: ").append(fullDetails.getOrDefault("foundDetails", "N/A")).append("\n");
                details.append("Found Date: ").append(fullDetails.getOrDefault("foundTimestamp", "N/A")).append("\n");
            }
        }
        
        details.append("\n═══════════════════════════════════════\n");
        
        JTextArea textArea = new JTextArea(details.toString());
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        textArea.setBackground(new Color(250, 250, 250));
        textArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(400, 350));
        leftPanel.add(scrollPane, BorderLayout.CENTER);
        
        // Right side - Status indicator
        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));
        rightPanel.setBackground(Color.WHITE);
        rightPanel.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));
        
        // Status label
        JLabel statusTitleLabel = new JLabel("Current Status");
        statusTitleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusTitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        statusTitleLabel.setForeground(new Color(80, 80, 80));
        
        rightPanel.add(statusTitleLabel);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        
        // Status badge
        JPanel statusBadge = new JPanel();
        statusBadge.setLayout(new BoxLayout(statusBadge, BoxLayout.Y_AXIS));
        statusBadge.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        boolean isFound = status.toLowerCase().contains("found");
        Color statusColor = isFound ? new Color(40, 167, 69) : new Color(220, 53, 69);
        String statusIcon = isFound ? "✓" : "⚠";
        String statusText = isFound ? "FOUND" : "MISSING";
        
        statusBadge.setBackground(statusColor);
        statusBadge.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(statusColor.darker(), 3),
            BorderFactory.createEmptyBorder(30, 40, 30, 40)
        ));
        
        JLabel iconLabel = new JLabel(statusIcon);
        iconLabel.setFont(new Font("Arial", Font.BOLD, 60));
        iconLabel.setForeground(Color.WHITE);
        iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel statusLabel = new JLabel(statusText);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 28));
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        statusBadge.add(iconLabel);
        statusBadge.add(Box.createRigidArea(new Dimension(0, 10)));
        statusBadge.add(statusLabel);
        
        rightPanel.add(statusBadge);
        rightPanel.add(Box.createRigidArea(new Dimension(0, 30)));
        
        // Status message
        JTextArea statusMessage = new JTextArea();
        statusMessage.setEditable(false);
        statusMessage.setLineWrap(true);
        statusMessage.setWrapStyleWord(true);
        statusMessage.setFont(new Font("Arial", Font.PLAIN, 13));
        statusMessage.setBackground(Color.WHITE);
        statusMessage.setForeground(new Color(100, 100, 100));
        statusMessage.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        if (isFound) {
            statusMessage.setText("Great news! This child has been found and is safe. The family has been notified.");
            statusMessage.setForeground(new Color(0, 100, 0));
        } else {
            statusMessage.setText("This child is still missing. Please keep sharing the information to help locate them.");
            statusMessage.setForeground(new Color(139, 0, 0));
        }
        
        rightPanel.add(statusMessage);
        
        // Add panels to main detail panel
        detailPanel.add(leftPanel, BorderLayout.CENTER);
        detailPanel.add(rightPanel, BorderLayout.EAST);
        
        // Show dialog
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), 
            "Report Details - " + childName, true);
        dialog.setContentPane(detailPanel);
        dialog.setSize(700, 450);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
}
class ReportFoundChildFrame extends JFrame {
    private DatabaseManager dbManager;
    private JComboBox<String> childCombo;
    private JTextArea childDetailsArea;
    private JTextArea foundDetailsArea;
    private JTextField foundLocationField, finderContactField;
    private Map<String, Map<String, String>> childrenMap;
    private List<String> childIds; // To store document IDs

    public ReportFoundChildFrame(DatabaseManager dbManager) {
        this.dbManager = dbManager;
        childrenMap = new HashMap<>();
        childIds = new ArrayList<>();
        
        setTitle("Report Found Child");
        setSize(700, 650);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        // Header
        JLabel titleLabel = new JLabel("Report Found Child");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 26));
        titleLabel.setForeground(new Color(92, 184, 92));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel subtitleLabel = new JLabel("Help reunite a child with their family");
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        subtitleLabel.setForeground(new Color(108, 117, 125));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        mainPanel.add(titleLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        mainPanel.add(subtitleLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 25)));

        // Select Missing Child Dropdown
        JLabel selectLabel = new JLabel("Select Missing Child: *");
        selectLabel.setFont(new Font("Arial", Font.BOLD, 14));
        selectLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        childCombo = new JComboBox<>();
        childCombo.setMaximumSize(new Dimension(640, 35));
        childCombo.setFont(new Font("Arial", Font.PLAIN, 14));
        childCombo.addActionListener(e -> updateChildDetails());
        
        mainPanel.add(selectLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        mainPanel.add(childCombo);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        // Child Details Display (Read-only)
        JLabel detailsLabel = new JLabel("Missing Child Details:");
        detailsLabel.setFont(new Font("Arial", Font.BOLD, 14));
        detailsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        childDetailsArea = new JTextArea(6, 20);
        childDetailsArea.setFont(new Font("Arial", Font.PLAIN, 13));
        childDetailsArea.setEditable(false);
        childDetailsArea.setBackground(new Color(245, 245, 245));
        childDetailsArea.setLineWrap(true);
        childDetailsArea.setWrapStyleWord(true);
        childDetailsArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200)),
            BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
        
        JScrollPane detailsScroll = new JScrollPane(childDetailsArea);
        detailsScroll.setMaximumSize(new Dimension(640, 120));
        
        mainPanel.add(detailsLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        mainPanel.add(detailsScroll);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));

        // Separator
        JSeparator separator = new JSeparator();
        separator.setMaximumSize(new Dimension(640, 2));
        mainPanel.add(separator);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));

        // Found Location
        foundLocationField = addTextField(mainPanel, "Where was the child found? *");

        // Finder Contact
        finderContactField = addTextField(mainPanel, "Your Contact Number: *");

        // Additional Details about Finding
        JLabel foundLabel = new JLabel("Additional Details (How/When found): *");
        foundLabel.setFont(new Font("Arial", Font.BOLD, 14));
        foundLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        foundDetailsArea = new JTextArea(4, 20);
        foundDetailsArea.setFont(new Font("Arial", Font.PLAIN, 14));
        foundDetailsArea.setLineWrap(true);
        foundDetailsArea.setWrapStyleWord(true);
        foundDetailsArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.GRAY),
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        
        JScrollPane foundScroll = new JScrollPane(foundDetailsArea);
        foundScroll.setMaximumSize(new Dimension(640, 100));
        
        mainPanel.add(foundLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        mainPanel.add(foundScroll);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 15)));

        // Note
        JLabel noteLabel = new JLabel("* Required fields");
        noteLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        noteLabel.setForeground(new Color(92, 184, 92));
        noteLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(noteLabel);

        // Buttons
        JButton submitBtn = createStyledButton("✓ Mark as Found", new Color(92, 184, 92));
        submitBtn.addActionListener(e -> handleSubmit());

        JButton refreshBtn = createStyledButton("🔄 Refresh List", new Color(51, 122, 183));
        refreshBtn.addActionListener(e -> loadMissingChildren());

        JButton closeBtn = createStyledButton("Cancel", new Color(108, 117, 125));
        closeBtn.addActionListener(e -> dispose());

        mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        mainPanel.add(submitBtn);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        mainPanel.add(refreshBtn);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        mainPanel.add(closeBtn);

        JScrollPane mainScroll = new JScrollPane(mainPanel);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(mainScroll);

        // Load missing children data
        loadMissingChildren();
    }

    private JTextField addTextField(JPanel panel, String labelText) {
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Arial", Font.BOLD, 14));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JTextField field = new JTextField();
        field.setMaximumSize(new Dimension(640, 35));
        field.setFont(new Font("Arial", Font.PLAIN, 14));
        
        panel.add(label);
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(field);
        panel.add(Box.createRigidArea(new Dimension(0, 15)));
        return field;
    }

    private void loadMissingChildren() {
        childCombo.removeAllItems();
        childrenMap.clear();
        childIds.clear();
        
        List<Map<String, String>> missingChildren = dbManager.getMissingChildren();
        
        if (missingChildren.isEmpty()) {
            childCombo.addItem("No missing children reported");
            childDetailsArea.setText("There are currently no missing children in the database.");
            return;
        }
        
        for (Map<String, String> child : missingChildren) {
            String status = child.getOrDefault("status", "missing");
            
            // Only show children who are still missing
            if (status.equalsIgnoreCase("missing")) {
                String name = child.getOrDefault("name", "Unknown");
                String age = child.getOrDefault("age", "N/A");
                String gender = child.getOrDefault("gender", "N/A");
                
                String displayText = name + " - " + age + " years old, " + gender;
                childCombo.addItem(displayText);
                childrenMap.put(displayText, child);
                childIds.add(child.getOrDefault("_id", ""));
            }
        }
        
        if (childCombo.getItemCount() == 0) {
            childCombo.addItem("No missing children currently");
            childDetailsArea.setText("All reported children have been found!");
        } else {
            updateChildDetails();
        }
    }

    private void updateChildDetails() {
        String selected = (String) childCombo.getSelectedItem();
        
        if (selected == null || !childrenMap.containsKey(selected)) {
            childDetailsArea.setText("");
            return;
        }
        
        Map<String, String> child = childrenMap.get(selected);
        
        StringBuilder details = new StringBuilder();
        details.append("Name: ").append(child.getOrDefault("name", "Unknown")).append("\n");
        details.append("Age: ").append(child.getOrDefault("age", "N/A")).append(" years old\n");
        details.append("Gender: ").append(child.getOrDefault("gender", "N/A")).append("\n");
        details.append("Last Seen: ").append(child.getOrDefault("lastSeen", "N/A")).append("\n");
        details.append("Description: ").append(child.getOrDefault("description", "N/A")).append("\n");
        details.append("Parent Contact: ").append(child.getOrDefault("parentContact", "N/A")).append("\n");
        details.append("Reported: ").append(child.getOrDefault("timestamp", "N/A"));
        
        childDetailsArea.setText(details.toString());
    }

    private void handleSubmit() {
        String selected = (String) childCombo.getSelectedItem();
        
        if (selected == null || selected.contains("No missing children")) {
            JOptionPane.showMessageDialog(this, 
                "Please select a missing child from the list!", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        String foundLocation = foundLocationField.getText().trim();
        String finderContact = finderContactField.getText().trim();
        String foundDetails = foundDetailsArea.getText().trim();

        // Validation
        if (foundLocation.isEmpty() || finderContact.isEmpty() || foundDetails.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Please fill all required fields (marked with *)!", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Validate phone number
        if (!finderContact.matches("^\\+?[0-9]{10,15}$")) {
            JOptionPane.showMessageDialog(this, 
                "Please enter a valid phone number!", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Confirm action
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure this child has been found?\nThis will mark the child as FOUND in the database.",
            "Confirm Found",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE);
        
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        // Update the child's status to "found"
        boolean success = dbManager.markChildAsFound(
            childrenMap.get(selected),
            foundLocation,
            finderContact,
            foundDetails
        );

        if (success) {
            JOptionPane.showMessageDialog(this, 
                "Child marked as FOUND successfully!\nThank you for helping reunite this family.", 
                "Success", 
                JOptionPane.INFORMATION_MESSAGE);
            
            // Refresh the list
            loadMissingChildren();
            
            // Clear form
            foundLocationField.setText("");
            finderContactField.setText("");
            foundDetailsArea.setText("");
        } else {
            JOptionPane.showMessageDialog(this, 
                "Failed to update child status. Please try again.", 
                "Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private JButton createStyledButton(String text, Color bgColor) {
        JButton btn = new JButton(text);
        btn.setMaximumSize(new Dimension(640, 40));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setFont(new Font("Arial", Font.BOLD, 14));
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setBackground(bgColor.darker());
            }
            public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(bgColor);
            }
        });
        
        return btn;
    }
}
// User Dashboard
class UserDashboard extends JFrame {
    private DatabaseManager dbManager;
    private String username;

    public UserDashboard(DatabaseManager dbManager, String username) {
        this.dbManager = dbManager;
        this.username = username;
        setTitle("KinderTrace - User Dashboard");
        setSize(900, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(new Color(240, 248, 255));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(92, 184, 92));
        headerPanel.setPreferredSize(new Dimension(0, 80));
        
        JLabel headerLabel = new JLabel("Citizen User Dashboard");
        headerLabel.setFont(new Font("Arial", Font.BOLD, 26));
        headerLabel.setForeground(Color.WHITE);
        headerLabel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
        
        JLabel welcomeLabel = new JLabel("Help reunite families by reporting found children");
        welcomeLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        welcomeLabel.setForeground(new Color(230, 255, 230));
        welcomeLabel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
        
        JPanel headerTextPanel = new JPanel();
        headerTextPanel.setLayout(new BoxLayout(headerTextPanel, BoxLayout.Y_AXIS));
        headerTextPanel.setBackground(new Color(92, 184, 92));
        headerTextPanel.add(headerLabel);
        headerTextPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        headerTextPanel.add(welcomeLabel);
        
        headerPanel.add(headerTextPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new GridLayout(2, 1, 10, 10));
        buttonPanel.setBackground(new Color(240, 248, 255));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(40, 150, 40, 150));

        JButton reportFoundBtn = createDashboardButton(
            "✓ Report Found Child", 
            new Color(92, 184, 92),
            "Submit a found child report");
        reportFoundBtn.addActionListener(e -> new ReportFoundChildFrame(dbManager).setVisible(true));

        JButton viewMissingBtn = createDashboardButton(
            "📋 View Missing Children List", 
            new Color(51, 122, 183),
            "Browse missing children reports");
        viewMissingBtn.addActionListener(e -> new ViewMissingChildrenFrame(dbManager).setVisible(true));

        buttonPanel.add(reportFoundBtn);
        buttonPanel.add(viewMissingBtn);

        // Updated logout button with darker color for better visibility
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setFont(new Font("Arial", Font.BOLD, 14));
        logoutBtn.setBackground(new Color(52, 58, 64));
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        logoutBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        logoutBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                logoutBtn.setBackground(new Color(33, 37, 41));
            }
            public void mouseExited(MouseEvent e) {
                logoutBtn.setBackground(new Color(52, 58, 64));
            }
        });
        
        logoutBtn.addActionListener(e -> {
            int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to logout?",
                "Confirm Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
            );
            if (choice == JOptionPane.YES_OPTION) {
                dispose();
                new LoginFrame(dbManager).setVisible(true);
            }
        });

        JPanel logoutPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        logoutPanel.setBackground(new Color(92, 184, 92));
        logoutPanel.add(logoutBtn);
        headerPanel.add(logoutPanel, BorderLayout.EAST);

        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(buttonPanel, BorderLayout.CENTER);

        JPanel footerPanel = new JPanel();
        footerPanel.setBackground(new Color(240, 248, 255));
        JLabel footerLabel = new JLabel("© 2024 KinderTrace - Making a difference in children's lives");
        footerLabel.setFont(new Font("Arial", Font.ITALIC, 11));
        footerLabel.setForeground(new Color(128, 128, 128));
        footerPanel.add(footerLabel);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private JButton createDashboardButton(String text, Color bgColor, String tooltip) {
        JButton button = new JButton(text);
        button.setFont(new Font("Arial", Font.BOLD, 16));
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setToolTipText(tooltip);
        button.setPreferredSize(new Dimension(400, 60));
        
        button.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent evt) {
                button.setBackground(bgColor.darker());
            }
            
            public void mouseExited(MouseEvent evt) {
                button.setBackground(bgColor);
            }
        });
        
        return button;
    }
}

