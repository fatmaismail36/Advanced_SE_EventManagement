package eventmangementsystem.gui;

import java.awt.Color;
import java.awt.Window;
import javax.swing.JButton;
import javax.swing.JOptionPane;

/**
 * MainFrame (GUI 1 - Nany): the one main window of the client.
 *
 * Left: the shared sidebar (hidden until sign-in). Right: contentPanel, a
 * CardLayout that shows one page at a time through NavigationManager.
 * The window never talks to MongoDB; everything goes through RMI.
 *
 * Run: Run File (Shift + F6) after starting EventManagementServer.
 *
 * @author Nany
 */
public class MainFrame extends javax.swing.JFrame {

    private static final Color NAV_IDLE = new Color(156, 181, 205);
    private static final Color NAV_SELECTED = new Color(52, 152, 219);

    private NavigationManager navigation;
    private AuthenticationPanel authenticationPanel;
    private AdminDashboardPanel adminDashboardPanel;
    private UserManagementPanel userManagementPanel;
    private AuditInvestigationPanel auditInvestigationPanel;
    private SystemHealthPanel systemHealthPanel;
    private String homePage = NavigationManager.LOGIN;
    // Teammates' screens shown inside this window (TeamScreenPage + ScreenHost)
    private TeamScreenPage organizerPage;
    private TeamScreenPage attendeePage;
    private TeamScreenPage commercePage;
    private final JButton btnEventOperations = new JButton("Event Operations");
    private final JButton btnBookings = new JButton("Bookings & Tickets");
    private final JButton btnCommerce = new JButton("Payments & Promotions");

    /** Creates the window. No server call happens here. */
    public MainFrame() {
        initComponents();
        setUpPages();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        java.awt.GridBagConstraints gridBagConstraints;

        sidebarPanel = new javax.swing.JPanel();
        lblBrand = new javax.swing.JLabel();
        lblAppName = new javax.swing.JLabel();
        sepSidebarTop = new javax.swing.JSeparator();
        lblRole = new javax.swing.JLabel();
        btnDashboard = new javax.swing.JButton();
        btnUsers = new javax.swing.JButton();
        btnAudit = new javax.swing.JButton();
        btnHealth = new javax.swing.JButton();
        btnOnlineCheckIn = new javax.swing.JButton();
        btnValidationResults = new javax.swing.JButton();
        btnOfflineCheckIn = new javax.swing.JButton();
        btnSynchronization = new javax.swing.JButton();
        sidebarFiller = new javax.swing.JPanel();
        lblUsername = new javax.swing.JLabel();
        lblUserRole = new javax.swing.JLabel();
        btnLogout = new javax.swing.JButton();
        contentPanel = new javax.swing.JPanel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle("Event Management System");
        setBackground(new java.awt.Color(240, 240, 240));
        setMinimumSize(new java.awt.Dimension(1000, 650));
        setPreferredSize(new java.awt.Dimension(1280, 800));
        getContentPane().setLayout(new java.awt.BorderLayout());

        sidebarPanel.setBackground(new java.awt.Color(156, 181, 205));
        sidebarPanel.setPreferredSize(new java.awt.Dimension(220, 800));
        sidebarPanel.setLayout(new java.awt.GridBagLayout());

        lblBrand.setFont(new java.awt.Font("SansSerif", 1, 22)); // NOI18N
        lblBrand.setForeground(new java.awt.Color(33, 76, 161));
        lblBrand.setText("EventSys");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(24, 20, 2, 20);
        sidebarPanel.add(lblBrand, gridBagConstraints);

        lblAppName.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblAppName.setForeground(new java.awt.Color(100, 116, 139));
        lblAppName.setText("Event Management System");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 20, 12, 20);
        sidebarPanel.add(lblAppName, gridBagConstraints);

        sepSidebarTop.setForeground(new java.awt.Color(138, 163, 188));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 16, 12, 16);
        sidebarPanel.add(sepSidebarTop, gridBagConstraints);

        lblRole.setFont(new java.awt.Font("SansSerif", 1, 12)); // NOI18N
        lblRole.setForeground(new java.awt.Color(96, 125, 139));
        lblRole.setText("ADMINISTRATION");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 20, 6, 20);
        sidebarPanel.add(lblRole, gridBagConstraints);

        btnDashboard.setBackground(new java.awt.Color(156, 181, 205));
        btnDashboard.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnDashboard.setForeground(new java.awt.Color(33, 76, 161));
        btnDashboard.setText("Dashboard");
        btnDashboard.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnDashboard.setBorderPainted(false);
        btnDashboard.setFocusPainted(false);
        btnDashboard.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnDashboard.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDashboardActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 14, 3, 14);
        sidebarPanel.add(btnDashboard, gridBagConstraints);

        btnUsers.setBackground(new java.awt.Color(156, 181, 205));
        btnUsers.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnUsers.setForeground(new java.awt.Color(33, 76, 161));
        btnUsers.setText("Users & Roles");
        btnUsers.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnUsers.setBorderPainted(false);
        btnUsers.setFocusPainted(false);
        btnUsers.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnUsers.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUsersActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 14, 3, 14);
        sidebarPanel.add(btnUsers, gridBagConstraints);

        btnAudit.setBackground(new java.awt.Color(156, 181, 205));
        btnAudit.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnAudit.setForeground(new java.awt.Color(33, 76, 161));
        btnAudit.setText("Audit & Security");
        btnAudit.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnAudit.setBorderPainted(false);
        btnAudit.setFocusPainted(false);
        btnAudit.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnAudit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAuditActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 14, 3, 14);
        sidebarPanel.add(btnAudit, gridBagConstraints);

        btnHealth.setBackground(new java.awt.Color(156, 181, 205));
        btnHealth.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnHealth.setForeground(new java.awt.Color(33, 76, 161));
        btnHealth.setText("System Health");
        btnHealth.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnHealth.setBorderPainted(false);
        btnHealth.setFocusPainted(false);
        btnHealth.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnHealth.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHealthActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 14, 3, 14);
        sidebarPanel.add(btnHealth, gridBagConstraints);

        btnOnlineCheckIn.setBackground(new java.awt.Color(156, 181, 205));
        btnOnlineCheckIn.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnOnlineCheckIn.setForeground(new java.awt.Color(33, 76, 161));
        btnOnlineCheckIn.setText("Online Check-In");
        btnOnlineCheckIn.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnOnlineCheckIn.setBorderPainted(false);
        btnOnlineCheckIn.setFocusPainted(false);
        btnOnlineCheckIn.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnOnlineCheckIn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOnlineCheckInActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 14, 3, 14);
        sidebarPanel.add(btnOnlineCheckIn, gridBagConstraints);

        btnValidationResults.setBackground(new java.awt.Color(156, 181, 205));
        btnValidationResults.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnValidationResults.setForeground(new java.awt.Color(33, 76, 161));
        btnValidationResults.setText("Validation Results");
        btnValidationResults.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnValidationResults.setBorderPainted(false);
        btnValidationResults.setFocusPainted(false);
        btnValidationResults.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnValidationResults.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnValidationResultsActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 14, 3, 14);
        sidebarPanel.add(btnValidationResults, gridBagConstraints);

        btnOfflineCheckIn.setBackground(new java.awt.Color(156, 181, 205));
        btnOfflineCheckIn.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnOfflineCheckIn.setForeground(new java.awt.Color(33, 76, 161));
        btnOfflineCheckIn.setText("Offline Check-In");
        btnOfflineCheckIn.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnOfflineCheckIn.setBorderPainted(false);
        btnOfflineCheckIn.setFocusPainted(false);
        btnOfflineCheckIn.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnOfflineCheckIn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOfflineCheckInActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 14, 3, 14);
        sidebarPanel.add(btnOfflineCheckIn, gridBagConstraints);

        btnSynchronization.setBackground(new java.awt.Color(156, 181, 205));
        btnSynchronization.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnSynchronization.setForeground(new java.awt.Color(33, 76, 161));
        btnSynchronization.setText("Synchronization");
        btnSynchronization.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnSynchronization.setBorderPainted(false);
        btnSynchronization.setFocusPainted(false);
        btnSynchronization.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnSynchronization.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSynchronizationActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(3, 14, 3, 14);
        sidebarPanel.add(btnSynchronization, gridBagConstraints);

        sidebarFiller.setBackground(new java.awt.Color(156, 181, 205));
        sidebarFiller.setOpaque(false);
        sidebarFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        sidebarPanel.add(sidebarFiller, gridBagConstraints);

        lblUsername.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblUsername.setForeground(new java.awt.Color(33, 76, 161));
        lblUsername.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 20, 0, 20);
        sidebarPanel.add(lblUsername, gridBagConstraints);

        lblUserRole.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblUserRole.setForeground(new java.awt.Color(96, 125, 139));
        lblUserRole.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 14;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 20, 10, 20);
        sidebarPanel.add(lblUserRole, gridBagConstraints);

        btnLogout.setBackground(new java.awt.Color(96, 125, 139));
        btnLogout.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnLogout.setForeground(new java.awt.Color(255, 255, 255));
        btnLogout.setText("Sign out");
        btnLogout.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnLogout.setBorderPainted(false);
        btnLogout.setFocusPainted(false);
        btnLogout.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLogoutActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 15;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 14, 20, 14);
        sidebarPanel.add(btnLogout, gridBagConstraints);

        getContentPane().add(sidebarPanel, java.awt.BorderLayout.WEST);

        contentPanel.setBackground(new java.awt.Color(240, 240, 240));
        contentPanel.setLayout(new java.awt.CardLayout());
        getContentPane().add(contentPanel, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnDashboardActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDashboardActionPerformed
        openPage(homePage);
    }//GEN-LAST:event_btnDashboardActionPerformed

    private void btnUsersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUsersActionPerformed
        openPage(NavigationManager.USERS);
    }//GEN-LAST:event_btnUsersActionPerformed

    private void btnAuditActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAuditActionPerformed
        openPage(NavigationManager.AUDIT);
    }//GEN-LAST:event_btnAuditActionPerformed

    private void btnHealthActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHealthActionPerformed
        openPage(NavigationManager.HEALTH);
    }//GEN-LAST:event_btnHealthActionPerformed

    private void btnLogoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLogoutActionPerformed
        signOut(false);
    }//GEN-LAST:event_btnLogoutActionPerformed

    private void btnOnlineCheckInActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOnlineCheckInActionPerformed
        openPage(NavigationManager.ONLINE_CHECK_IN);
    }//GEN-LAST:event_btnOnlineCheckInActionPerformed

    private void btnValidationResultsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnValidationResultsActionPerformed
        openPage(NavigationManager.VALIDATION_RESULTS);
    }//GEN-LAST:event_btnValidationResultsActionPerformed

    private void btnOfflineCheckInActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOfflineCheckInActionPerformed
        openPage(NavigationManager.OFFLINE_CHECK_IN);
    }//GEN-LAST:event_btnOfflineCheckInActionPerformed

    private void btnSynchronizationActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSynchronizationActionPerformed
        openPage(NavigationManager.OFFLINE_SYNC);
    }//GEN-LAST:event_btnSynchronizationActionPerformed

    // =====================================================
    // Set-up (runs after initComponents, still no server call)
    // =====================================================

    private void setUpPages() {
        UITheme.flatButtons(btnDashboard, btnUsers, btnAudit, btnHealth, btnLogout,
                btnOnlineCheckIn, btnValidationResults, btnOfflineCheckIn, btnSynchronization);
        lblBrand.setIcon(UITheme.calendarIcon(22, UITheme.TITLE_BLUE));

        navigation = new NavigationManager(contentPanel);
        SessionContext s = SessionContext.get();

        authenticationPanel = new AuthenticationPanel();
        authenticationPanel.setOnAuthenticated(this::onAuthenticated);
        navigation.register(NavigationManager.LOGIN, authenticationPanel, () -> true);

        adminDashboardPanel = new AdminDashboardPanel();
        userManagementPanel = new UserManagementPanel();
        auditInvestigationPanel = new AuditInvestigationPanel();
        systemHealthPanel = new SystemHealthPanel();
        adminDashboardPanel.attach(this);
        userManagementPanel.attach(this);
        auditInvestigationPanel.attach(this);
        systemHealthPanel.attach(this);

        navigation.register(NavigationManager.ADMIN_DASHBOARD, adminDashboardPanel,
                () -> s.isAuthenticated() && isAdministrator());
        navigation.register(NavigationManager.USERS, userManagementPanel,
                () -> s.isAuthenticated() && (s.hasPermission("MANAGE_USERS") || s.hasPermission("MANAGE_ROLES")));
        navigation.register(NavigationManager.AUDIT, auditInvestigationPanel,
                () -> s.isAuthenticated() && (s.hasPermission("VIEW_AUDIT_LOGS") || s.hasPermission("INVESTIGATE_SCANS")));
        navigation.register(NavigationManager.HEALTH, systemHealthPanel,
                () -> s.isAuthenticated() && s.hasPermission("VIEW_SYSTEM_HEALTH"));

        // Teammates' own screens, shown inside this window after sign-in.
        // Rawan: event operations menu and its nine screens (GUI1-GUI9)
        organizerPage = new TeamScreenPage(EventOperationsMenu::new);
        navigation.register(NavigationManager.ORGANIZER_DASHBOARD, organizerPage,
                () -> s.isAuthenticated() && (s.hasPermission("MANAGE_EVENTS")
                        || s.hasPermission("VIEW_EVENT_REPORTS")));
        // Andro: events, booking, my bookings, tickets, waiting list, inventory (GUI21-GUI25)
        attendeePage = new TeamScreenPage(BookingApp::new);
        navigation.register(NavigationManager.ATTENDEE_DASHBOARD, attendeePage,
                () -> s.isAuthenticated() && (s.hasPermission("BROWSE_EVENTS")
                        || s.hasPermission("MANAGE_EVENTS")));
        // Fatma: EVENTIFY payments, refunds, promotions and checkout
        commercePage = new TeamScreenPage(MainDashboard::new);
        navigation.register(NavigationManager.COMMERCE, commercePage,
                () -> s.isAuthenticated() && (s.hasPermission("MANAGE_PROMOTIONS")
                        || s.hasPermission("MANAGE_ROLES")));
        addTeamButtons();
        // Zeinab's entrance staff pages (GUI11-GUI15)
        java.util.function.BooleanSupplier staff =
                () -> s.isAuthenticated() && s.hasPermission("SCAN_TICKETS");
        EntranceStaffDashboardPanel staffDashboard = new EntranceStaffDashboardPanel();
        OnlineCheckInPanel onlineCheckIn = new OnlineCheckInPanel();
        ValidationResultsPanel validationResults = new ValidationResultsPanel();
        OfflineCheckInPanel offlineCheckIn = new OfflineCheckInPanel();
        OfflineSynchronizationPanel offlineSync = new OfflineSynchronizationPanel();
        staffDashboard.attach(this);
        onlineCheckIn.attach(this);
        validationResults.attach(this);
        offlineCheckIn.attach(this);
        offlineSync.attach(this);
        navigation.register(NavigationManager.STAFF_DASHBOARD, staffDashboard, staff);
        navigation.register(NavigationManager.ONLINE_CHECK_IN, onlineCheckIn, staff);
        navigation.register(NavigationManager.VALIDATION_RESULTS, validationResults, staff);
        navigation.register(NavigationManager.OFFLINE_CHECK_IN, offlineCheckIn, staff);
        navigation.register(NavigationManager.OFFLINE_SYNC, offlineSync, staff);

        navigation.addPageListener(this::highlight);

        sidebarPanel.setVisible(false);
        navigation.show(NavigationManager.LOGIN);

        // Closing the window also ends the server session
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                closeApplication();
            }
        });
    }

    /** Sidebar buttons for the teammates' pages (below the form's own buttons). */
    private void addTeamButtons() {
        javax.swing.JPanel team = new javax.swing.JPanel(new java.awt.GridLayout(0, 1, 0, 6));
        team.setOpaque(false);
        team.setBorder(javax.swing.BorderFactory.createEmptyBorder(3, 14, 3, 14));
        for (JButton b : new JButton[]{btnEventOperations, btnBookings, btnCommerce}) {
            b.setFont(btnDashboard.getFont());
            b.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
            b.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
            UITheme.flatButtons(b);
            markSelected(b, false);
            b.setVisible(false);
            team.add(b);
        }
        btnEventOperations.addActionListener(e -> openTeamPage(NavigationManager.ORGANIZER_DASHBOARD, organizerPage));
        btnBookings.addActionListener(e -> openTeamPage(NavigationManager.ATTENDEE_DASHBOARD, attendeePage));
        btnCommerce.addActionListener(e -> openTeamPage(NavigationManager.COMMERCE, commercePage));
        sidebarFiller.setLayout(new java.awt.BorderLayout());
        sidebarFiller.add(team, java.awt.BorderLayout.NORTH);
    }

    /** Opens a teammate's page at its first screen. */
    private void openTeamPage(String page, TeamScreenPage host) {
        if (navigation.canShow(page)) {
            host.restart();
        }
        openPage(page);
    }

    /**
     * Opens one teammate screen on its page (used by the EVENTIFY sidebar:
     * Events, Bookings and Reports go to the real screens instead of placeholders).
     * Returns false, after telling the user, when the role may not open that page.
     */
    public boolean openTeamScreen(String page, java.util.function.Supplier<javax.swing.JFrame> screen) {
        if (!navigation.canShow(page)) {
            JOptionPane.showMessageDialog(this,
                    "You do not have access to this page.",
                    "Event Management System", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        TeamScreenPage host = NavigationManager.ATTENDEE_DASHBOARD.equals(page) ? attendeePage
                : NavigationManager.COMMERCE.equals(page) ? commercePage : organizerPage;
        host.showScreen(screen.get());
        navigation.show(page);
        return true;
    }

    /**
     * Where a screen opened by another screen (ScreenHost.open) is shown:
     * the teammate's page that is open now (Rawan's menu opening a screen).
     */
    private void embedScreen(javax.swing.JFrame screen) {
        String page = navigation.getCurrentPage();
        TeamScreenPage host = NavigationManager.ATTENDEE_DASHBOARD.equals(page) ? attendeePage
                : NavigationManager.COMMERCE.equals(page) ? commercePage : organizerPage;
        host.showScreen(screen);
        if (host == organizerPage && !NavigationManager.ORGANIZER_DASHBOARD.equals(page)) {
            navigation.show(NavigationManager.ORGANIZER_DASHBOARD);
        }
    }

    private boolean isAdministrator() {
        SessionContext s = SessionContext.get();
        return s.hasRole("SUPER_ADMIN") || s.hasRole("ADMIN");
    }

    // =====================================================
    // Navigation
    // =====================================================

    /** Used by the sidebar and by dashboard shortcuts. */
    public void openPage(String page) {
        if (!navigation.show(page)) {
            JOptionPane.showMessageDialog(this,
                    "You do not have access to this page.",
                    "Event Management System", JOptionPane.WARNING_MESSAGE);
        }
    }

    public boolean canOpen(String page) {
        return navigation.canShow(page);
    }

    private void highlight(String page) {
        markSelected(btnDashboard, NavigationManager.ADMIN_DASHBOARD.equals(page));
        markSelected(btnUsers, NavigationManager.USERS.equals(page));
        markSelected(btnAudit, NavigationManager.AUDIT.equals(page));
        markSelected(btnHealth, NavigationManager.HEALTH.equals(page));
        markSelected(btnDashboard, homePage.equals(page));
        markSelected(btnOnlineCheckIn, NavigationManager.ONLINE_CHECK_IN.equals(page));
        markSelected(btnValidationResults, NavigationManager.VALIDATION_RESULTS.equals(page));
        markSelected(btnOfflineCheckIn, NavigationManager.OFFLINE_CHECK_IN.equals(page));
        markSelected(btnSynchronization, NavigationManager.OFFLINE_SYNC.equals(page));
        markSelected(btnEventOperations, NavigationManager.ORGANIZER_DASHBOARD.equals(page)
                && !homePage.equals(page));
        markSelected(btnBookings, NavigationManager.ATTENDEE_DASHBOARD.equals(page) && !homePage.equals(page));
        markSelected(btnCommerce, NavigationManager.COMMERCE.equals(page));
    }

    private void markSelected(JButton b, boolean selected) {
        b.setBackground(selected ? NAV_SELECTED : NAV_IDLE);
        b.setForeground(selected ? Color.WHITE : UITheme.TITLE_BLUE);
    }

    // =====================================================
    // Sign-in and sign-out
    // =====================================================

    // Called by AuthenticationPanel after a confirmed server login
    private void onAuthenticated() {
        SessionContext s = SessionContext.get();
        String role = s.getPrimaryRole();

        // the teammates' screens call the server with this session (no client database)
        EventOperationsContext.connectRemote(s::getSessionId);
        ScreenHost.install(this::embedScreen);

        lblUsername.setText(s.getFullName());
        lblUserRole.setText(SessionContext.displayRole(role));

        boolean admin = isAdministrator();
        boolean staff = !admin && "ENTRANCE_STAFF".equals(role);
        lblRole.setText(admin ? "ADMINISTRATION" : SessionContext.displayRole(role).toUpperCase());
        btnDashboard.setVisible(true);
        btnOnlineCheckIn.setVisible(staff);
        btnValidationResults.setVisible(staff);
        btnOfflineCheckIn.setVisible(staff);
        btnSynchronization.setVisible(staff);
        btnUsers.setVisible(navigation.canShow(NavigationManager.USERS));
        btnAudit.setVisible(navigation.canShow(NavigationManager.AUDIT));
        btnHealth.setVisible(navigation.canShow(NavigationManager.HEALTH));
        boolean organizer = "EVENT_ORGANIZER".equals(role);
        boolean attendee = "ATTENDEE".equals(role);
        btnEventOperations.setVisible(!organizer && navigation.canShow(NavigationManager.ORGANIZER_DASHBOARD));
        btnBookings.setVisible(!attendee && navigation.canShow(NavigationManager.ATTENDEE_DASHBOARD));
        btnCommerce.setVisible(navigation.canShow(NavigationManager.COMMERCE));
        sidebarPanel.setVisible(true);

        String start;
        if (admin) {
            start = NavigationManager.ADMIN_DASHBOARD;
        } else if ("EVENT_ORGANIZER".equals(role)) {
            start = NavigationManager.ORGANIZER_DASHBOARD;
        } else if ("ENTRANCE_STAFF".equals(role)) {
            start = NavigationManager.STAFF_DASHBOARD;
        } else if ("ATTENDEE".equals(role)) {
            start = NavigationManager.ATTENDEE_DASHBOARD;
        } else {
            JOptionPane.showMessageDialog(this,
                    "Your account has no access role yet. Please contact an administrator.",
                    "Restricted account", JOptionPane.WARNING_MESSAGE);
            signOut(true);
            return;
        }
        homePage = start;
        navigation.show(start);
    }

    /** Ends the server session, then removes all local session data. */
    public void signOut(boolean quiet) {
        SessionContext s = SessionContext.get();
        String sessionId = s.getSessionId();
        btnLogout.setEnabled(false);
        EventifyWorker.run(this,
                () -> sessionId == null ? Boolean.TRUE : s.auth().logout(sessionId),
                ok -> finishSignOut(null),
                error -> finishSignOut(
                        "You have been signed out on this computer, but the server "
                        + "sign-out could not be confirmed (" + SessionContext.describe(error) + ")."));
    }

    private void finishSignOut(String warning) {
        homePage = NavigationManager.LOGIN;
        ScreenHost.uninstall();
        EventOperationsContext.disconnect();   // stops the Observer polling of this session
        CheckInContext.get().clear();          // closes the offline device store
        SessionContext.get().clear();
        navigation.clearSessionData();
        authenticationPanel.clearSessionData();
        lblUsername.setText("");
        lblUserRole.setText("");
        sidebarPanel.setVisible(false);
        btnLogout.setEnabled(true);
        navigation.show(NavigationManager.LOGIN);
        if (warning != null) {
            JOptionPane.showMessageDialog(this, warning, "Sign out", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void closeApplication() {
        SessionContext s = SessionContext.get();
        String sessionId = s.getSessionId();
        if (sessionId == null) {
            dispose();
            System.exit(0);
            return;
        }
        setEnabled(false);
        EventifyWorker.run(this,
                () -> s.auth().logout(sessionId),
                ok -> exitNow(),
                error -> exitNow());
    }

    private void exitNow() {
        ScreenHost.uninstall();
        EventOperationsContext.disconnect();
        CheckInContext.get().clear();
        SessionContext.get().clear();
        dispose();
        System.exit(0);
    }

    /**
     * Shared error handling for all of Nany's pages. When the server says
     * "Access denied." it checks whether the session is still valid; an
     * ended session signs the user out.
     */
    public void showError(Window owner, Throwable error) {
        java.awt.Component parent = owner == null ? this : owner;
        if (!SessionContext.isAccessDenied(error)) {
            JOptionPane.showMessageDialog(parent, SessionContext.describe(error),
                    "Event Management System", JOptionPane.WARNING_MESSAGE);
            return;
        }
        SessionContext s = SessionContext.get();
        String sessionId = s.getSessionId();
        EventifyWorker.run(this,
                () -> sessionId != null && Boolean.TRUE.equals(s.auth().validateSession(sessionId)),
                valid -> {
                    if (valid) {
                        JOptionPane.showMessageDialog(parent,
                                "Access denied: your account does not have permission for this action.",
                                "Event Management System", JOptionPane.WARNING_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(parent,
                                "Your session has ended. Please sign in again.",
                                "Session ended", JOptionPane.WARNING_MESSAGE);
                        finishSignOut(null);
                    }
                },
                e -> JOptionPane.showMessageDialog(parent, SessionContext.describe(e),
                        "Event Management System", JOptionPane.WARNING_MESSAGE));
    }

    /**
     * Client entry point. The server (EventManagementServer) runs in its
     * own JVM; this window only needs the RMI registry address
     * (-Deventsys.rmi.host / -Deventsys.rmi.port, default localhost:1099).
     */
    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(MainFrame.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }

        java.awt.EventQueue.invokeLater(() -> new MainFrame().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAudit;
    private javax.swing.JButton btnDashboard;
    private javax.swing.JButton btnHealth;
    private javax.swing.JButton btnLogout;
    private javax.swing.JButton btnOfflineCheckIn;
    private javax.swing.JButton btnOnlineCheckIn;
    private javax.swing.JButton btnSynchronization;
    private javax.swing.JButton btnUsers;
    private javax.swing.JButton btnValidationResults;
    private javax.swing.JPanel contentPanel;
    private javax.swing.JLabel lblAppName;
    private javax.swing.JLabel lblBrand;
    private javax.swing.JLabel lblRole;
    private javax.swing.JLabel lblUserRole;
    private javax.swing.JLabel lblUsername;
    private javax.swing.JSeparator sepSidebarTop;
    private javax.swing.JPanel sidebarFiller;
    private javax.swing.JPanel sidebarPanel;
    // End of variables declaration//GEN-END:variables
}
