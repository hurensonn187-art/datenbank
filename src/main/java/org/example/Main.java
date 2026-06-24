import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class Main {

    private static final String DB_URL = "jdbc:sqlite:Music Store.db";

    // Speicher für die ID des aktuell eingeloggten Nutzers ODER Künstlers
    private static int eingeloggteId = -1;
    private static String eingeloggterName = "";

    public static void main(String[] args) {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(null, "SQLite-Treiber fehlt im Projekt!", "Fehler", JOptionPane.ERROR_MESSAGE);
            return;
        }

        SwingUtilities.invokeLater(() -> zeigeAnmeldeFenster());
    }

    // --- FENSTER 1: DAS ZENTRALE ANMELDE-FENSTER ---
    private static void zeigeAnmeldeFenster() {
        JFrame frame = new JFrame("Streamify - Zentrales Login");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(450, 300);
        frame.setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(5, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JTextField nameField = new JTextField();
        JTextField passwortField = new JTextField();

        String[] rollen = {"Standard-Nutzer", "Künstler", "Administrator"};
        JComboBox<String> rollenBox = new JComboBox<>(rollen);

        JButton loginBtn = new JButton("Anmelden");

        panel.add(new JLabel("Name / Benutzername:"));
        panel.add(nameField);
        panel.add(new JLabel("Passwort / ID:"));
        panel.add(passwortField);
        panel.add(new JLabel("Ihre Rolle:"));
        panel.add(rollenBox);
        panel.add(new JLabel(""));
        panel.add(loginBtn);

        loginBtn.addActionListener(e -> {
            String eingabeName = nameField.getText().trim();
            String eingabePasswort = passwortField.getText().trim();
            String gewaehlteRolle = (String) rollenBox.getSelectedItem();

            if (eingabeName.isEmpty() || eingabePasswort.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "Bitte Name und Passwort eingeben!", "Eingabe fehlt", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 1. ADMIN LOGIN
            if (gewaehlteRolle.equals("Administrator")) {
                if (eingabeName.equalsIgnoreCase("Admin") && eingabePasswort.equals("1234")) {
                    frame.dispose();
                    oeffneAdminInterface();
                } else {
                    JOptionPane.showMessageDialog(frame, "Falsche Admin-Zugangsdaten!", "Fehler", JOptionPane.ERROR_MESSAGE);
                }
                return;
            }

            // 2. NUTZER LOGIN
            if (gewaehlteRolle.equals("Standard-Nutzer")) {
                String sql = "SELECT ID FROM Nutzer WHERE Name = ? AND Passwort = ?";
                try (Connection conn = DriverManager.getConnection(DB_URL);
                     PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, eingabeName);
                    pstmt.setInt(2, Integer.parseInt(eingabePasswort));
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            eingeloggteId = rs.getInt("ID");
                            eingeloggterName = eingabeName;
                            frame.dispose();
                            oeffneNutzerInterface();
                        } else {
                            JOptionPane.showMessageDialog(frame, "Nutzer-Login fehlgeschlagen!", "Fehler", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(frame, "Fehler: Das Passwort muss eine Zahl sein!", "Fehler", JOptionPane.ERROR_MESSAGE);
                }
            }

            // 3. KÜNSTLER LOGIN
            if (gewaehlteRolle.equals("Künstler")) {
                String sql = "SELECT ID FROM Künstler WHERE Name = ? AND ID = ?";
                try (Connection conn = DriverManager.getConnection(DB_URL);
                     PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, eingabeName);
                    pstmt.setInt(2, Integer.parseInt(eingabePasswort));
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            eingeloggteId = rs.getInt("ID");
                            eingeloggterName = eingabeName;
                            frame.dispose();
                            oeffneKuenstlerInterface();
                        } else {
                            JOptionPane.showMessageDialog(frame, "Künstler nicht gefunden oder ID falsch!", "Fehler", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(frame, "Fehler: Das Passwort muss die Künstler-ID (Zahl) sein!", "Fehler", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        frame.add(panel);
        frame.setVisible(true);
    }

    // --- FENSTER 2: DAS NUTZER INTERFACE ---
    private static void oeffneNutzerInterface() {
        JFrame frame = new JFrame("Streamify - Nutzerbereich (" + eingeloggterName + ")");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(450, 350);
        frame.setLocationRelativeTo(null);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Menüzeile oben für den Logout-Button
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton logoutBtn = new JButton("Ausloggen");
        topPanel.add(logoutBtn);

        JTextArea infoArea = new JTextArea("Willkommen! Klicken Sie auf 'Profil laden'...");
        infoArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(infoArea);

        JPanel untenPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        JButton ladenButton = new JButton("Mein Profil laden");
        JButton aendernButton = new JButton("Namen ändern");
        JTextField nameField = new JTextField();

        untenPanel.add(ladenButton);
        untenPanel.add(new JLabel(" Neuer Name:", SwingConstants.RIGHT));
        untenPanel.add(nameField);
        untenPanel.add(aendernButton);

        // LOGOUT LOGIK
        logoutBtn.addActionListener(e -> {
            eingeloggteId = -1;
            eingeloggterName = "";
            frame.dispose(); // Aktuelles Fenster schließen
            zeigeAnmeldeFenster(); // Zurück zum Login
        });

        ladenButton.addActionListener(e -> {
            String sql = "SELECT ID, Name, Email FROM Nutzer WHERE ID = ?";
            try (Connection conn = DriverManager.getConnection(DB_URL);
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, eingeloggteId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        infoArea.setText("=== MEIN PROFIL ===\n" + "ID: " + rs.getInt("ID") + "\n" + "Name: " + rs.getString("Name") + "\n" + "E-Mail (Code): " + rs.getInt("Email"));
                    }
                }
            } catch (SQLException ex) { infoArea.setText("Fehler: " + ex.getMessage()); }
        });

        aendernButton.addActionListener(e -> {
            String neuerName = nameField.getText().trim();
            if (neuerName.isEmpty()) return;
            String sql = "UPDATE Nutzer SET Name = ? WHERE ID = ?";
            try (Connection conn = DriverManager.getConnection(DB_URL);
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, neuerName);
                pstmt.setInt(2, eingeloggteId);
                pstmt.executeUpdate();
                infoArea.setText("Name erfolgreich geändert!");
                eingeloggterName = neuerName;
                frame.setTitle("Streamify - Nutzerbereich (" + eingeloggterName + ")");
            } catch (SQLException ex) { infoArea.setText("Fehler: " + ex.getMessage()); }
        });

        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(untenPanel, BorderLayout.SOUTH);
        frame.add(panel);
        frame.setVisible(true);
    }

    // --- FENSTER 3: DAS KÜNSTLER INTERFACE ---
    private static void oeffneKuenstlerInterface() {
        JFrame frame = new JFrame("Streamify - Künstler-Studio (" + eingeloggterName + ")");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(500, 450);
        frame.setLocationRelativeTo(null);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Menüzeile oben für den Logout-Button
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton logoutBtn = new JButton("Ausloggen");
        topPanel.add(logoutBtn);

        JTextArea infoArea = new JTextArea("Künstler-Modus geladen. Hier können Sie Ihre Songs verwalten.");
        infoArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(infoArea);

        JPanel uploadPanel = new JPanel(new GridLayout(4, 2, 5, 5));
        JTextField songNameField = new JTextField();
        JTextField albumIdField = new JTextField();
        JTextField laengeField = new JTextField();
        JButton uploadBtn = new JButton("Song veröffentlichen");
        JButton statsBtn = new JButton("Meine Statistiken laden");

        uploadPanel.add(new JLabel("Song-Titel:"));
        uploadPanel.add(songNameField);
        uploadPanel.add(new JLabel("Album-ID (Zahl):"));
        uploadPanel.add(albumIdField);
        uploadPanel.add(new JLabel("Länge (in min):"));
        uploadPanel.add(laengeField);
        uploadPanel.add(statsBtn);
        uploadPanel.add(uploadBtn);

        // LOGOUT LOGIK
        logoutBtn.addActionListener(e -> {
            eingeloggteId = -1;
            eingeloggterName = "";
            frame.dispose();
            zeigeAnmeldeFenster();
        });

        statsBtn.addActionListener(e -> {
            String sql = "SELECT * FROM Künstler WHERE ID = ?";
            try (Connection conn = DriverManager.getConnection(DB_URL);
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, eingeloggteId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        infoArea.setText("=== KÜNSTLER STATISTIKEN ===\n" +
                                "Künstler-Name: " + rs.getString("Name") + "\n" +
                                "Likes: " + rs.getInt("Likes") + "\n" +
                                "Eingetragene Songs: " + rs.getInt("Anzahl Songs"));
                    }
                }
            } catch (SQLException ex) { infoArea.setText("Fehler: " + ex.getMessage()); }
        });

        uploadBtn.addActionListener(e -> {
            String songName = songNameField.getText().trim();
            String albumId = albumIdField.getText().trim();
            String laengeStr = laengeField.getText().trim();

            if (songName.isEmpty() || albumId.isEmpty() || laengeStr.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "Bitte alle Felder ausfüllen!");
                return;
            }

            String sqlInsert = "INSERT INTO Songs (\"Song Name\", Album, \"Länge (min)\", \"Künstler\") VALUES (?, ?, ?, ?)";
            String sqlUpdateKuenstler = "UPDATE Künstler SET \"Anzahl Songs\" = \"Anzahl Songs\" + 1 WHERE ID = ?";

            try (Connection conn = DriverManager.getConnection(DB_URL)) {
                conn.setAutoCommit(false);
                try (PreparedStatement pstmt1 = conn.prepareStatement(sqlInsert);
                     PreparedStatement pstmt2 = conn.prepareStatement(sqlUpdateKuenstler)) {

                    pstmt1.setString(1, songName);
                    pstmt1.setString(2, albumId);
                    pstmt1.setInt(3, Integer.parseInt(laengeStr));
                    pstmt1.setString(4, String.valueOf(eingeloggteId));
                    pstmt1.executeUpdate();

                    pstmt2.setInt(1, eingeloggteId);
                    pstmt2.executeUpdate();

                    conn.commit();
                    infoArea.setText("Erfolg: Der Song '" + songName + "' wurde registriert!");
                    songNameField.setText(""); albumIdField.setText(""); laengeField.setText("");
                } catch (Exception ex) {
                    conn.rollback();
                    infoArea.setText("Fehler: " + ex.getMessage());
                }
            } catch (SQLException ex) { infoArea.setText("Datenbankfehler: " + ex.getMessage()); }
        });

        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(uploadPanel, BorderLayout.SOUTH);
        frame.add(panel);
        frame.setVisible(true);
    }

    // --- FENSTER 4: DAS ADMIN INTERFACE ---
    private static void oeffneAdminInterface() {
        JFrame frame = new JFrame("Streamify - Super-Admin-Zentrale");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(750, 500);
        frame.setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JTextArea ausgabeArea = new JTextArea("Admin-Modus aktiv.");
        ausgabeArea.setEditable(false);
        ausgabeArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(ausgabeArea);

        // Oben: Datenknöpfe + Logout-Knopf nebeneinander
        JPanel topPanel = new JPanel(new BorderLayout(5, 5));
        JPanel leftTopPanel = new JPanel(new GridLayout(1, 2, 10, 10));
        JButton songsBtn = new JButton("Alle Songs anzeigen");
        JButton nutzerBtn = new JButton("Alle Nutzer anzeigen");
        leftTopPanel.add(songsBtn); leftTopPanel.add(nutzerBtn);

        JButton logoutBtn = new JButton("Ausloggen");
        topPanel.add(leftTopPanel, BorderLayout.CENTER);
        topPanel.add(logoutBtn, BorderLayout.EAST);

        JPanel adminCrudPanel = new JPanel(new GridLayout(5, 2, 5, 5));
        adminCrudPanel.setBorder(BorderFactory.createTitledBorder("Admin-Werkzeuge"));

        JTextField kNameField = new JTextField();
        JTextField kLikesField = new JTextField();
        JButton addKuenstlerBtn = new JButton("Künstler hinzufügen");

        JTextField delNutzerIdField = new JTextField();
        JButton delNutzerBtn = new JButton("Nutzer löschen (nach ID)");

        adminCrudPanel.add(new JLabel("Neuer Künstler Name:"));
        adminCrudPanel.add(kNameField);
        adminCrudPanel.add(new JLabel("Start-Likes (Zahl):"));
        adminCrudPanel.add(kLikesField);
        adminCrudPanel.add(new JLabel(""));
        adminCrudPanel.add(addKuenstlerBtn);
        adminCrudPanel.add(new JLabel("Nutzer-ID zum Löschen:"));
        adminCrudPanel.add(delNutzerIdField);
        adminCrudPanel.add(new JLabel(""));
        adminCrudPanel.add(delNutzerBtn);

        // LOGOUT LOGIK FOR ADMIN
        logoutBtn.addActionListener(e -> {
            frame.dispose();
            zeigeAnmeldeFenster();
        });

        songsBtn.addActionListener(e -> {
            String sql = "SELECT * FROM Songs";
            StringBuilder sb = new StringBuilder("=== ALLE SONGS IN DER DATENBANK ===\n");
            try (Connection conn = DriverManager.getConnection(DB_URL); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    sb.append("ID: ").append(rs.getInt("ID")).append(" | Titel: ").append(rs.getString("Song Name"))
                            .append(" | Album: ").append(rs.getString("Album")).append(" | Künstler-ID: ").append(rs.getString("Künstler"))
                            .append(" | Länge: ").append(rs.getInt("Länge (min)")).append(" min\n");
                }
                ausgabeArea.setText(sb.toString());
            } catch (SQLException ex) { ausgabeArea.setText("Fehler: " + ex.getMessage()); }
        });

        nutzerBtn.addActionListener(e -> {
            String sql = "SELECT * FROM Nutzer";
            StringBuilder sb = new StringBuilder("=== ALLE NUTZER ===\n");
            try (Connection conn = DriverManager.getConnection(DB_URL); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    sb.append("ID: ").append(rs.getInt("ID")).append(" | Name: ").append(rs.getString("Name"))
                            .append(" | E-Mail (Zahl): ").append(rs.getInt("Email")).append(" | Passwort (Zahl): ").append(rs.getInt("Passwort")).append("\n");
                }
                ausgabeArea.setText(sb.toString());
            } catch (SQLException ex) { ausgabeArea.setText("Fehler: " + ex.getMessage()); }
        });

        addKuenstlerBtn.addActionListener(e -> {
            String kName = kNameField.getText().trim();
            String kLikes = kLikesField.getText().trim();
            if (kName.isEmpty() || kLikes.isEmpty()) return;

            String sql = "INSERT INTO Künstler (Name, \"Anzahl Songs\", Likes) VALUES (?, 0, ?)";
            try (Connection conn = DriverManager.getConnection(DB_URL); PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, kName);
                pstmt.setInt(2, Integer.parseInt(kLikes));
                pstmt.executeUpdate();
                ausgabeArea.setText("Erfolg: Künstler '" + kName + "' wurde angelegt!");
                kNameField.setText(""); kLikesField.setText("");
            } catch (Exception ex) { ausgabeArea.setText("Fehler: " + ex.getMessage()); }
        });

        delNutzerBtn.addActionListener(e -> {
            String idStr = delNutzerIdField.getText().trim();
            if (idStr.isEmpty()) return;

            String sql = "DELETE FROM Nutzer WHERE ID = ?";
            try (Connection conn = DriverManager.getConnection(DB_URL); PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, Integer.parseInt(idStr));
                int rows = pstmt.executeUpdate();
                if (rows > 0) ausgabeArea.setText("Erfolg: Nutzer mit ID " + idStr + " gelöscht.");
                else ausgabeArea.setText("Fehler: Keine ID " + idStr + " gefunden.");
                delNutzerIdField.setText("");
            } catch (Exception ex) { ausgabeArea.setText("Fehler: " + ex.getMessage()); }
        });

        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(adminCrudPanel, BorderLayout.SOUTH);
        frame.add(mainPanel);
        frame.setVisible(true);
    }
}