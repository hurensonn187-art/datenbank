import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.*;

class MusicStoreApplication {

    private static final String DATABASE_URL = "jdbc:sqlite:Music Store.db";

    // Session-Daten
    private static String activeRole = "";
    private static String activeUsername = "";
    private static int activeUserId = -1;
    private static boolean visualCensorship = false;

    // GUI Fenster-Komponenten
    private JFrame mainStage;
    private JPanel screenContainer;
    private CardLayout screenLayout;

    public static void main(String[] args) {
        // Stellt sicher, dass die SQLite-Bibliothek vorhanden ist
        initializeSqliteEnvironment();

        // Modernes Look-and-Feel aktivieren
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}

        // Applikation starten
        SwingUtilities.invokeLater(() -> new MusicStoreApplication().bootApplication());
    }

    private void bootApplication() {
        mainStage = new JFrame("MusicStore Hub");
        mainStage.setSize(950, 650);
        mainStage.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainStage.setLocationRelativeTo(null);

        screenLayout = new CardLayout();
        screenContainer = new JPanel(screenLayout);

        // Login-Ansicht registrieren und anzeigen
        screenContainer.add(renderLoginScreen(), "SCREEN_LOGIN");
        mainStage.add(screenContainer);

        screenLayout.show(screenContainer, "SCREEN_LOGIN");
        mainStage.setVisible(true);
    }

    private static Connection createConnection() throws SQLException {
        return DriverManager.getConnection(DATABASE_URL);
    }

    /**
     * Komponente: Login-Fenster
     */
    private JPanel renderLoginScreen() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(33, 37, 43)); // Dark Theme background
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12, 12, 12, 12);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel appTitle = new JLabel("MUSIC STORE", SwingConstants.CENTER);
        appTitle.setFont(new Font("Segoe UI", Font.BOLD, 28));
        appTitle.setForeground(new Color(30, 215, 96)); // Spotify Grün

        JTextField inputUser = new JTextField(15);
        JPasswordField inputPass = new JPasswordField(15);
        JComboBox<String> selectRole = new JComboBox<>(new String[]{"Nutzer", "Künstler", "Admin"});

        JButton submitButton = new JButton("Einloggen");
        submitButton.setBackground(new Color(30, 215, 96));
        submitButton.setForeground(Color.BLACK);
        submitButton.setFont(new Font("Segoe UI", Font.BOLD, 14));

        // Layout-Anordnung
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2; panel.add(appTitle, gbc);
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1; panel.add(buildLightLabel("Benutzername:"), gbc);
        gbc.gridx = 1; panel.add(inputUser, gbc);
        gbc.gridx = 0; gbc.gridy = 2; panel.add(buildLightLabel("Passwort:"), gbc);
        gbc.gridx = 1; panel.add(inputPass, gbc);
        gbc.gridx = 0; gbc.gridy = 3; panel.add(buildLightLabel("Berechtigung:"), gbc);
        gbc.gridx = 1; panel.add(selectRole, gbc);
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2; panel.add(submitButton, gbc);

        submitButton.addActionListener(e -> {
            String username = inputUser.getText().trim();
            String password = new String(inputPass.getPassword()).trim();
            String role = (String) selectRole.getSelectedItem();

            if (verifyCredentials(username, password, role)) {
                activeRole = role;
                activeUsername = username;

                // Dashboard dynamisch aufbauen und wechseln
                screenContainer.add(renderDashboardLayout(), "SCREEN_DASHBOARD");
                screenLayout.show(screenContainer, "SCREEN_DASHBOARD");
            } else {
                JOptionPane.showMessageDialog(mainStage, "Zugriff verweigert. Falsche Kombination für " + role, "Login-Fehler", JOptionPane.ERROR_MESSAGE);
            }
        });

        return panel;
    }

    private boolean verifyCredentials(String user, String pass, String role) {
        String sql = "";
        if (role.equals("Admin")) {
            sql = "SELECT ID FROM Admin WHERE CAST(Benutzername AS TEXT) = ? AND CAST(Passwort AS TEXT) = ?";
        } else if (role.equals("Nutzer")) {
            sql = "SELECT ID FROM Nutzer WHERE CAST(Benutzername AS TEXT) = ? AND CAST(Passwort AS TEXT) = ?";
        } else if (role.equals("Künstler")) {
            // Berücksichtigt exakt deine Spalten 'Benzutername' und 'Passwort' der Tabelle KÃ¼nstler
            sql = "SELECT ID FROM KÃ¼nstler WHERE CAST(Benzutername AS TEXT) = ? AND CAST(Passwort AS TEXT) = ?";
        }

        try (Connection conn = createConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, user);
            pstmt.setString(2, pass);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                activeUserId = rs.getInt("ID");
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Komponente: Dashboard (Sidebar + Hauptarbeitsfläche)
     */
    private JPanel renderDashboardLayout() {
        JPanel root = new JPanel(new BorderLayout());

        // Linke Navigationsleiste
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(new Color(18, 18, 18));
        sidebar.setPreferredSize(new Dimension(220, 600));

        JLabel sideHeader = new JLabel("🎵 BROWSE", SwingConstants.CENTER);
        sideHeader.setForeground(Color.GRAY);
        sideHeader.setBorder(BorderFactory.createEmptyBorder(25, 10, 25, 10));
        sidebar.add(sideHeader);

        JPanel contentWorkspace = new JPanel(new CardLayout());
        CardLayout workspaceLayout = (CardLayout) contentWorkspace.getLayout();

        // Buttons erzeugen
        JButton linkSongs = buildMenuButton("🔍 Song-Katalog");
        JButton linkProfile = buildMenuButton("👤 Stammdaten");
        JButton linkArtist = buildMenuButton("🎸 Artist Studio");
        JButton linkAdmin = buildMenuButton("🛠 Admin Board");
        JButton linkLogout = buildMenuButton("🚪 Ausloggen");

        sidebar.add(linkSongs);
        sidebar.add(linkProfile);

        // Dynamische, rollenabhängige Seitenmenüs einhängen
        if (activeRole.equals("Künstler") || activeRole.equals("Admin")) {
            sidebar.add(linkArtist);
            contentWorkspace.add(renderArtistWorkspace(), "VIEW_ARTIST");
        }
        if (activeRole.equals("Admin")) {
            sidebar.add(linkAdmin);
            contentWorkspace.add(renderAdminWorkspace(contentWorkspace, workspaceLayout), "VIEW_ADMIN");
        }

        sidebar.add(Box.createVerticalGlue());
        sidebar.add(linkLogout);

        // Standard-Views registrieren
        contentWorkspace.add(renderSongsCatalog(), "VIEW_SONGS");
        contentWorkspace.add(renderProfileView(), "VIEW_PROFILE");

        root.add(sidebar, BorderLayout.WEST);
        root.add(contentWorkspace, BorderLayout.CENTER);

        // Klick-Aktionen für das Hauptmenü
        linkSongs.addActionListener(e -> {
            contentWorkspace.add(renderSongsCatalog(), "VIEW_SONGS"); // Ansicht neu aufbauen für Zensur-Refreshes
            workspaceLayout.show(contentWorkspace, "VIEW_SONGS");
        });
        linkProfile.addActionListener(e -> workspaceLayout.show(contentWorkspace, "VIEW_PROFILE"));
        linkArtist.addActionListener(e -> workspaceLayout.show(contentWorkspace, "VIEW_ARTIST"));
        linkAdmin.addActionListener(e -> workspaceLayout.show(contentWorkspace, "VIEW_ADMIN"));

        linkLogout.addActionListener(e -> {
            activeRole = "";
            activeUsername = "";
            activeUserId = -1;
            screenLayout.show(screenContainer, "SCREEN_LOGIN");
        });

        workspaceLayout.show(contentWorkspace, "VIEW_SONGS"); // Standard-Startview
        return root;
    }

    /**
     * Workspace-Modul: Song- & Künstlerdaten listen
     */
    private JPanel renderSongsCatalog() {
        JPanel mainPanel = new JPanel(new GridLayout(2, 1, 12, 12));
        mainPanel.setBackground(new Color(24, 24, 24));

        // Tabelle 1: Songbibliothek auslesen
        JPanel songsContainer = new JPanel(new BorderLayout());
        songsContainer.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.DARK_GRAY), "Globale Songbibliothek"));
        String[] songColumns = {"ID", "Songtitel", "Album ID", "Spieldauer (Min)", "Künstler-Referenz"};
        DefaultTableModel songTableModel = new DefaultTableModel(songColumns, 0);

        try (Connection conn = createConnection(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM Songs")) {
            while (rs.next()) {
                String songName = visualCensorship ? "██████████ (ZENSIERT)" : rs.getString("Song Name");
                songTableModel.addRow(new Object[]{
                        rs.getInt("ID"), songName, rs.getString("Album"),
                        rs.getInt("LÃ¤nge (min)"), rs.getString("KÃ¼nstler")
                });
            }
        } catch (SQLException ignored) {}
        songsContainer.add(new JScrollPane(new JTable(songTableModel)), BorderLayout.CENTER);

        // Tabelle 2: Künstlerliste auslesen (Eingeschränkter Datenbereich)
        JPanel artistContainer = new JPanel(new BorderLayout());
        artistContainer.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.DARK_GRAY), "Künstler-Verzeichnis"));
        String[] artistColumns = {"Name des Künstlers", "Veröffentlichte Songs", "Likes"};
        DefaultTableModel artistTableModel = new DefaultTableModel(artistColumns, 0);

        try (Connection conn = createConnection(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT Name, [Anzahl Songs], Likes FROM KÃ¼nstler")) {
            while (rs.next()) {
                artistTableModel.addRow(new Object[]{
                        rs.getString("Name"), rs.getInt("Anzahl Songs"), rs.getInt("Likes")
                });
            }
        } catch (SQLException ignored) {}
        artistContainer.add(new JScrollPane(new JTable(artistTableModel)), BorderLayout.CENTER);

        mainPanel.add(songsContainer);
        mainPanel.add(artistContainer);
        return mainPanel;
    }

    /**
     * Workspace-Modul: Eigene Daten editieren
     */
    private JPanel renderProfileView() {
        JPanel view = new JPanel(new GridBagLayout());
        view.setBorder(BorderFactory.createTitledBorder("Eigene Profildaten modifizieren"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6); gbc.fill = GridBagConstraints.HORIZONTAL;

        if (activeRole.equals("Admin")) {
            view.add(new JLabel("Administratoren verwalten keine Profildatensätze."));
            return view;
        }

        JTextField fieldName = new JTextField(15);
        JTextField fieldUser = new JTextField(15);
        JTextField fieldEmail = new JTextField(15);
        JTextField fieldPass = new JTextField(15);
        JButton saveButton = new JButton("Änderungen übernehmen");

        // Datenbestand aus der DB laden
        String selectQuery = activeRole.equals("Künstler") ?
                "SELECT Name, Benzutername AS Benutzername, '' AS Email, Passwort FROM KÃ¼nstler WHERE CAST(Benzutername AS TEXT) = ?" :
                "SELECT Name, Benutzername, Email, Passwort FROM Nutzer WHERE CAST(Benutzername AS TEXT) = ?";

        try (Connection conn = createConnection(); PreparedStatement pstmt = conn.prepareStatement(selectQuery)) {
            pstmt.setString(1, activeUsername);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                fieldName.setText(rs.getString("Name"));
                fieldUser.setText(rs.getString("Benutzername"));
                fieldEmail.setText(rs.getString("Email"));
                fieldPass.setText(rs.getString("Passwort"));
            }
        } catch (SQLException e) { e.printStackTrace(); }

        gbc.gridx = 0; gbc.gridy = 0; view.add(new JLabel("Anzeigename:"), gbc); gbc.gridx = 1; view.add(fieldName, gbc);
        gbc.gridx = 0; gbc.gridy = 1; view.add(new JLabel("Benutzername:"), gbc); gbc.gridx = 1; view.add(fieldUser, gbc);

        if (activeRole.equals("Nutzer")) {
            gbc.gridx = 0; gbc.gridy = 2; view.add(new JLabel("E-Mail Adresse:"), gbc); gbc.gridx = 1; view.add(fieldEmail, gbc);
        }

        gbc.gridx = 0; gbc.gridy = 3; view.add(new JLabel("Sicherheitspasswort:"), gbc); gbc.gridx = 1; view.add(fieldPass, gbc);
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2; view.add(saveButton, gbc);

        saveButton.addActionListener(e -> {
            String updateQuery = activeRole.equals("Künstler") ?
                    "UPDATE KÃ¼nstler SET Name=?, Benzutername=?, Passwort=? WHERE Benzutername=?" :
                    "UPDATE Nutzer SET Name=?, Benutzername=?, Email=?, Passwort=? WHERE Benutzername=?";

            try (Connection conn = createConnection(); PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
                if (activeRole.equals("Künstler")) {
                    pstmt.setString(1, fieldName.getText());
                    pstmt.setString(2, fieldUser.getText());
                    pstmt.setString(3, fieldPass.getText());
                    pstmt.setString(4, activeUsername);
                } else {
                    pstmt.setString(1, fieldName.getText());
                    pstmt.setString(2, fieldUser.getText());
                    pstmt.setString(3, fieldEmail.getText());
                    pstmt.setString(4, fieldPass.getText());
                    pstmt.setString(5, activeUsername);
                }
                pstmt.executeUpdate();
                activeUsername = fieldUser.getText();
                JOptionPane.showMessageDialog(view, "Stammdaten erfolgreich in der Datenbank aktualisiert!");
            } catch (SQLException ex) { ex.printStackTrace(); }
        });

        return view;
    }

    /**
     * Workspace-Modul: Künstler-Zentrale (Statistik & Song-Release)
     */
    private JPanel renderArtistWorkspace() {
        JPanel mainPanel = new JPanel(new BorderLayout());

        // Panel 1: Statistiken einsehen
        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 25, 15));
        infoPanel.setBorder(BorderFactory.createTitledBorder("Eigene Künstler-Performance"));
        JLabel dataLabel = new JLabel("Lade Performance-Daten...");
        infoPanel.add(dataLabel);

        try (Connection conn = createConnection(); PreparedStatement pstmt = conn.prepareStatement("SELECT ID, Name, Likes, [Anzahl Songs] FROM KÃ¼nstler WHERE ID = ?")) {
            pstmt.setInt(1, activeUserId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                dataLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                dataLabel.setText(String.format("Künstler-ID: %d | Pseudonym: %s | Likes: %d | System-Titelanzahl: %d",
                        rs.getInt("ID"), rs.getString("Name"), rs.getInt("Likes"), rs.getInt("Anzahl Songs")));
            }
        } catch (SQLException ignored) {}
        mainPanel.add(infoPanel, BorderLayout.NORTH);

        // Panel 2: Lied eintragen
        JPanel addSongPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        addSongPanel.setBorder(BorderFactory.createTitledBorder("Neues Release einspeisen"));

        JTextField titleField = new JTextField();
        JTextField durationField = new JTextField();
        JButton uploadButton = new JButton("Song im Store freischalten");

        addSongPanel.add(new JLabel("Name des Titels:")); addSongPanel.add(titleField);
        addSongPanel.add(new JLabel("Länge (in vollen Minuten):")); addSongPanel.add(durationField);
        addSongPanel.add(new JLabel("Datenverarbeitung:")); addSongPanel.add(uploadButton);

        uploadButton.addActionListener(e -> {
            String insertQuery = "INSERT INTO Songs (\"Song Name\", \"LÃ¤nge (min)\", \"KÃ¼nstler\") VALUES (?, ?, ?)";
            try (Connection conn = createConnection(); PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                pstmt.setString(1, titleField.getText().trim());
                pstmt.setInt(2, Integer.parseInt(durationField.getText().trim()));
                pstmt.setInt(3, activeUserId); // Verknüpft den Song automatisch mit der ID der Session
                pstmt.executeUpdate();

                JOptionPane.showMessageDialog(mainPanel, "Das Release wurde erfolgreich an deine ID gekoppelt!");
                titleField.setText(""); durationField.setText("");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(mainPanel, "Fehler beim Datenbankeintrag: " + ex.getMessage(), "Eintragungs-Fehler", JOptionPane.ERROR_MESSAGE);
            }
        });

        mainPanel.add(addSongPanel, BorderLayout.CENTER);
        return mainPanel;
    }

    /**
     * Workspace-Modul: Administration
     */
    private JPanel renderAdminWorkspace(JPanel workspace, CardLayout layout) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Zensur-Kontrollzentrum"));

        JButton censorToggle = new JButton(visualCensorship ? "🔓 ZENSUR RESTRUKTURIEREN (AUS)" : "🚨 OPTISCHE ZENSUR SYSTEMWEIT AKTIVIEREN");
        censorToggle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        censorToggle.setBackground(visualCensorship ? Color.GREEN : Color.RED);
        censorToggle.setForeground(Color.WHITE);

        censorToggle.addActionListener(e -> {
            visualCensorship = !visualCensorship;
            censorToggle.setText(visualCensorship ? "🔓 ZENSUR RESTRUKTURIEREN (AUS)" : "🚨 OPTISCHE ZENSUR SYSTEMWEIT AKTIVIEREN");
            censorToggle.setBackground(visualCensorship ? Color.GREEN : Color.RED);

            JOptionPane.showMessageDialog(panel, "Der Filtermodus wurde umgeschaltet. Die Kataloge wurden angepasst.");
            workspace.add(renderSongsCatalog(), "VIEW_SONGS"); // Ansicht im Hintergrund updaten
        });

        panel.add(censorToggle);
        return panel;
    }

    private JLabel buildLightLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Color.WHITE);
        return l;
    }

    private JButton buildMenuButton(String text) {
        JButton b = new JButton(text);
        b.setMaximumSize(new Dimension(220, 40));
        b.setForeground(Color.LIGHT_GRAY);
        b.setBackground(new Color(18, 18, 18));
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        return b;
    }

    /**
     * Hilfsfunktion: Lädt den Treiber automatisch zur Laufzeit herunter, falls er in IntelliJ fehlt
     */
    private static void initializeSqliteEnvironment() {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            try {
                String jarFile = "sqlite-jdbc-3.45.1.0.jar";
                java.nio.file.Path targetPath = Paths.get(jarFile);
                if (!Files.exists(targetPath)) {
                    System.out.println("SQLite-Treiber wird geladen, einen Moment...");
                    URL url = new URL("https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.45.1.0/sqlite-jdbc-3.45.1.0.jar");
                    Files.copy(url.openStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
                }
                URLClassLoader loader = new URLClassLoader(new URL[]{targetPath.toUri().toURL()}, MusicStoreApplication.class.getClassLoader());
                Class.forName("org.sqlite.JDBC", true, loader);
            } catch (Exception ex) {
                System.err.println("Kritischer Fehler beim dynamischen Einbinden des SQL-Treibers: " + ex.getMessage());
            }
        }
    }
}