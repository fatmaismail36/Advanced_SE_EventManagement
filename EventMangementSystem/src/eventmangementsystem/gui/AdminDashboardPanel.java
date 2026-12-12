package eventmangementsystem.gui;

import eventmangementsystem.util.KeyValuePair;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.table.DefaultTableModel;

/**
 * AdminDashboardPanel (GUI 5 - Nany): summary of real system information.
 *
 * Every number comes from the server: users from the "users" collection,
 * suspicious findings and recent activity from "audit_logs", alerts and
 * service statuses from SystemHealthMonitor. A card shows "Unavailable"
 * when its request fails and "No access" when the account lacks the
 * permission - never an invented zero.
 *
 * @author Nany
 */
public class AdminDashboardPanel extends javax.swing.JPanel implements NavigationManager.Page {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd MMM HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final String NO_ACCESS = "No access";
    private static final String UNAVAILABLE = "Unavailable";

    private MainFrame mainFrame;

    /** Creates the panel. No server call happens here. */
    public AdminDashboardPanel() {
        initComponents();
        UITheme.flatButtons(btnRefresh, btnManageUsers, btnViewAudit, btnViewHealth);
        UITheme.styleTable(tblRecentActivity);
        UITheme.styleTable(tblServiceStatus);
        tblServiceStatus.getColumnModel().getColumn(1).setCellRenderer(UITheme.statusRenderer());
    }

    public void attach(MainFrame frame) {
        this.mainFrame = frame;
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        java.awt.GridBagConstraints gridBagConstraints;

        headerPanel = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblWelcome = new javax.swing.JLabel();
        btnRefresh = new javax.swing.JButton();
        summaryPanel = new javax.swing.JPanel();
        totalUsersCard = new javax.swing.JPanel();
        lblTotalUsers = new javax.swing.JLabel();
        lblTotalUsersCaption = new javax.swing.JLabel();
        activeUsersCard = new javax.swing.JPanel();
        lblActiveUsers = new javax.swing.JLabel();
        lblActiveUsersCaption = new javax.swing.JLabel();
        suspiciousCard = new javax.swing.JPanel();
        lblSuspiciousCount = new javax.swing.JLabel();
        lblSuspiciousCaption = new javax.swing.JLabel();
        lblSuspiciousDetail = new javax.swing.JLabel();
        alertsCard = new javax.swing.JPanel();
        lblActiveAlerts = new javax.swing.JLabel();
        lblActiveAlertsCaption = new javax.swing.JLabel();
        lowerPanel = new javax.swing.JPanel();
        activityCard = new javax.swing.JPanel();
        lblActivityTitle = new javax.swing.JLabel();
        scrRecentActivity = new javax.swing.JScrollPane();
        tblRecentActivity = new javax.swing.JTable();
        statusCard = new javax.swing.JPanel();
        statusHeaderPanel = new javax.swing.JPanel();
        lblStatusTitle = new javax.swing.JLabel();
        lblOverallStatus = new javax.swing.JLabel();
        scrServiceStatus = new javax.swing.JScrollPane();
        tblServiceStatus = new javax.swing.JTable();
        shortcutsPanel = new javax.swing.JPanel();
        btnManageUsers = new javax.swing.JButton();
        btnViewAudit = new javax.swing.JButton();
        btnViewHealth = new javax.swing.JButton();

        setBackground(new java.awt.Color(240, 240, 240));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 24, 28));
        setLayout(new java.awt.GridBagLayout());

        headerPanel.setBackground(new java.awt.Color(240, 240, 240));
        headerPanel.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("SansSerif", 1, 26)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(33, 76, 161));
        lblTitle.setText("Dashboard");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        headerPanel.add(lblTitle, gridBagConstraints);

        lblWelcome.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblWelcome.setForeground(new java.awt.Color(100, 116, 139));
        lblWelcome.setText("Welcome back");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 0, 0);
        headerPanel.add(lblWelcome, gridBagConstraints);

        btnRefresh.setBackground(new java.awt.Color(255, 255, 255));
        btnRefresh.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRefresh.setForeground(new java.awt.Color(33, 76, 161));
        btnRefresh.setText("Refresh");
        btnRefresh.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 15, 8, 15)));
        btnRefresh.setBorderPainted(true);
        btnRefresh.setFocusPainted(false);
        btnRefresh.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRefreshActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        headerPanel.add(btnRefresh, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        add(headerPanel, gridBagConstraints);

        summaryPanel.setBackground(new java.awt.Color(240, 240, 240));
        summaryPanel.setLayout(new java.awt.GridLayout(2, 2, 14, 14));

        totalUsersCard.setBackground(new java.awt.Color(255, 255, 255));
        totalUsersCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(52, 152, 219)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16))));
        totalUsersCard.setLayout(new java.awt.GridBagLayout());

        lblTotalUsers.setFont(new java.awt.Font("SansSerif", 1, 30)); // NOI18N
        lblTotalUsers.setForeground(new java.awt.Color(51, 51, 51));
        lblTotalUsers.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        totalUsersCard.add(lblTotalUsers, gridBagConstraints);

        lblTotalUsersCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblTotalUsersCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblTotalUsersCaption.setText("Total registered users");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 0, 0, 0);
        totalUsersCard.add(lblTotalUsersCaption, gridBagConstraints);

        summaryPanel.add(totalUsersCard);

        activeUsersCard.setBackground(new java.awt.Color(255, 255, 255));
        activeUsersCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(76, 175, 80)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16))));
        activeUsersCard.setLayout(new java.awt.GridBagLayout());

        lblActiveUsers.setFont(new java.awt.Font("SansSerif", 1, 30)); // NOI18N
        lblActiveUsers.setForeground(new java.awt.Color(51, 51, 51));
        lblActiveUsers.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        activeUsersCard.add(lblActiveUsers, gridBagConstraints);

        lblActiveUsersCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblActiveUsersCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblActiveUsersCaption.setText("Active user accounts");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 0, 0, 0);
        activeUsersCard.add(lblActiveUsersCaption, gridBagConstraints);

        summaryPanel.add(activeUsersCard);

        suspiciousCard.setBackground(new java.awt.Color(255, 255, 255));
        suspiciousCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(162, 61, 181)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16))));
        suspiciousCard.setLayout(new java.awt.GridBagLayout());

        lblSuspiciousCount.setFont(new java.awt.Font("SansSerif", 1, 30)); // NOI18N
        lblSuspiciousCount.setForeground(new java.awt.Color(51, 51, 51));
        lblSuspiciousCount.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        suspiciousCard.add(lblSuspiciousCount, gridBagConstraints);

        lblSuspiciousCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblSuspiciousCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblSuspiciousCaption.setText("Suspicious activity findings");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 0, 0, 0);
        suspiciousCard.add(lblSuspiciousCaption, gridBagConstraints);

        lblSuspiciousDetail.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblSuspiciousDetail.setForeground(new java.awt.Color(100, 116, 139));
        lblSuspiciousDetail.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        suspiciousCard.add(lblSuspiciousDetail, gridBagConstraints);

        summaryPanel.add(suspiciousCard);

        alertsCard.setBackground(new java.awt.Color(255, 255, 255));
        alertsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(240, 161, 43)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16))));
        alertsCard.setLayout(new java.awt.GridBagLayout());

        lblActiveAlerts.setFont(new java.awt.Font("SansSerif", 1, 30)); // NOI18N
        lblActiveAlerts.setForeground(new java.awt.Color(51, 51, 51));
        lblActiveAlerts.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        alertsCard.add(lblActiveAlerts, gridBagConstraints);

        lblActiveAlertsCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblActiveAlertsCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblActiveAlertsCaption.setText("Active health alerts");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 0, 0, 0);
        alertsCard.add(lblActiveAlertsCaption, gridBagConstraints);

        summaryPanel.add(alertsCard);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(16, 0, 0, 0);
        add(summaryPanel, gridBagConstraints);

        lowerPanel.setBackground(new java.awt.Color(240, 240, 240));
        lowerPanel.setLayout(new java.awt.GridBagLayout());

        activityCard.setBackground(new java.awt.Color(255, 255, 255));
        activityCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        activityCard.setLayout(new java.awt.BorderLayout(0, 10));

        lblActivityTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblActivityTitle.setForeground(new java.awt.Color(162, 61, 181));
        lblActivityTitle.setText("Recent security activity");
        activityCard.add(lblActivityTitle, java.awt.BorderLayout.NORTH);

        scrRecentActivity.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrRecentActivity.setPreferredSize(new java.awt.Dimension(520, 240));
        tblRecentActivity.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblRecentActivity.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Time", "Event type", "Identifier", "Status / reason"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblRecentActivity.setFillsViewportHeight(true);
        tblRecentActivity.setRowHeight(32);
        scrRecentActivity.setViewportView(tblRecentActivity);
        activityCard.add(scrRecentActivity, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.6;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 14);
        lowerPanel.add(activityCard, gridBagConstraints);

        statusCard.setBackground(new java.awt.Color(255, 255, 255));
        statusCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        statusCard.setLayout(new java.awt.BorderLayout(0, 10));

        statusHeaderPanel.setBackground(new java.awt.Color(255, 255, 255));
        statusHeaderPanel.setLayout(new java.awt.BorderLayout());

        lblStatusTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblStatusTitle.setForeground(new java.awt.Color(217, 119, 119));
        lblStatusTitle.setText("System status");
        statusHeaderPanel.add(lblStatusTitle, java.awt.BorderLayout.WEST);

        lblOverallStatus.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        lblOverallStatus.setForeground(new java.awt.Color(100, 116, 139));
        lblOverallStatus.setText(" ");
        statusHeaderPanel.add(lblOverallStatus, java.awt.BorderLayout.EAST);

        statusCard.add(statusHeaderPanel, java.awt.BorderLayout.NORTH);

        scrServiceStatus.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrServiceStatus.setPreferredSize(new java.awt.Dimension(340, 240));
        tblServiceStatus.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblServiceStatus.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Service", "Status", "Response time"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblServiceStatus.setFillsViewportHeight(true);
        tblServiceStatus.setRowHeight(32);
        scrServiceStatus.setViewportView(tblServiceStatus);
        statusCard.add(scrServiceStatus, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.4;
        gridBagConstraints.weighty = 1.0;
        lowerPanel.add(statusCard, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(16, 0, 0, 0);
        add(lowerPanel, gridBagConstraints);

        shortcutsPanel.setBackground(new java.awt.Color(240, 240, 240));
        shortcutsPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 0));

        btnManageUsers.setBackground(new java.awt.Color(52, 152, 219));
        btnManageUsers.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnManageUsers.setForeground(new java.awt.Color(255, 255, 255));
        btnManageUsers.setText("Manage users & roles");
        btnManageUsers.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnManageUsers.setBorderPainted(false);
        btnManageUsers.setFocusPainted(false);
        btnManageUsers.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnManageUsersActionPerformed(evt);
            }
        });
        shortcutsPanel.add(btnManageUsers);

        btnViewAudit.setBackground(new java.awt.Color(162, 61, 181));
        btnViewAudit.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnViewAudit.setForeground(new java.awt.Color(255, 255, 255));
        btnViewAudit.setText("Audit & security");
        btnViewAudit.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnViewAudit.setBorderPainted(false);
        btnViewAudit.setFocusPainted(false);
        btnViewAudit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnViewAuditActionPerformed(evt);
            }
        });
        shortcutsPanel.add(btnViewAudit);

        btnViewHealth.setBackground(new java.awt.Color(240, 161, 43));
        btnViewHealth.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnViewHealth.setForeground(new java.awt.Color(255, 255, 255));
        btnViewHealth.setText("System health");
        btnViewHealth.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnViewHealth.setBorderPainted(false);
        btnViewHealth.setFocusPainted(false);
        btnViewHealth.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnViewHealthActionPerformed(evt);
            }
        });
        shortcutsPanel.add(btnViewHealth);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(16, 0, 0, 0);
        add(shortcutsPanel, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        refresh();
    }//GEN-LAST:event_btnRefreshActionPerformed

    private void btnManageUsersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnManageUsersActionPerformed
        mainFrame.openPage(NavigationManager.USERS);
    }//GEN-LAST:event_btnManageUsersActionPerformed

    private void btnViewAuditActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnViewAuditActionPerformed
        mainFrame.openPage(NavigationManager.AUDIT);
    }//GEN-LAST:event_btnViewAuditActionPerformed

    private void btnViewHealthActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnViewHealthActionPerformed
        mainFrame.openPage(NavigationManager.HEALTH);
    }//GEN-LAST:event_btnViewHealthActionPerformed

    // =====================================================
    // NavigationManager.Page
    // =====================================================

    @Override
    public void pageShown() {
        SessionContext s = SessionContext.get();
        lblWelcome.setText("Welcome back, " + s.getFullName());
        btnManageUsers.setVisible(mainFrame != null && mainFrame.canOpen(NavigationManager.USERS));
        btnViewAudit.setVisible(mainFrame != null && mainFrame.canOpen(NavigationManager.AUDIT));
        btnViewHealth.setVisible(mainFrame != null && mainFrame.canOpen(NavigationManager.HEALTH));
        refresh();
    }

    @Override
    public void clearSessionData() {
        lblWelcome.setText(" ");
        for (javax.swing.JLabel l : new javax.swing.JLabel[] {
                lblTotalUsers, lblActiveUsers, lblSuspiciousCount, lblActiveAlerts }) {
            l.setText("-");
        }
        lblSuspiciousDetail.setText(" ");
        lblOverallStatus.setText(" ");
        model(tblRecentActivity).setRowCount(0);
        model(tblServiceStatus).setRowCount(0);
    }

    // =====================================================
    // Loading real data
    // =====================================================

    /** One result per card: a value, NO_ACCESS or UNAVAILABLE. */
    private static final class Snapshot {
        String total = UNAVAILABLE;
        String active = UNAVAILABLE;
        String findings = UNAVAILABLE;
        String findingsDetail = " ";
        String alerts = UNAVAILABLE;
        String overall = UNAVAILABLE;
        List<Object[]> activity = new ArrayList<>();
        String activityNote;
        List<Object[]> services = new ArrayList<>();
    }

    private void refresh() {
        SessionContext s = SessionContext.get();
        if (!s.isAuthenticated()) {
            return;
        }
        for (javax.swing.JLabel l : new javax.swing.JLabel[] {
                lblTotalUsers, lblActiveUsers, lblSuspiciousCount, lblActiveAlerts }) {
            l.setText("...");
        }
        lblOverallStatus.setText("Loading...");
        lblOverallStatus.setForeground(UITheme.TEXT_MUTED);

        EventifyWorker.run(this, () -> load(s), this::show, error -> {
            clearSessionData();
            lblOverallStatus.setText(UNAVAILABLE);
            mainFrame.showError(null, error);
        }, btnRefresh);
    }

    // Runs off the Swing thread. Each part fails on its own.
    private Snapshot load(SessionContext s) throws Exception {
        Snapshot r = new Snapshot();
        String sid = s.getSessionId();

        if (!s.hasPermission("MANAGE_USERS")) {
            r.total = r.active = NO_ACCESS;
        } else {
            try {
                ArrayList<ArrayList<KeyValuePair<String, String>>> users = s.admin().listUsers(sid);
                int active = 0;
                for (ArrayList<KeyValuePair<String, String>> u : users) {
                    if ("ACTIVE".equals(SessionContext.value(u, "accountStatus"))) {
                        active++;
                    }
                }
                r.total = String.valueOf(users.size());
                r.active = String.valueOf(active);
            } catch (Exception e) {
                // stays UNAVAILABLE
            }
        }

        if (!s.hasPermission("INVESTIGATE_SCANS")) {
            r.findings = NO_ACCESS;
        } else {
            try {
                ArrayList<ArrayList<KeyValuePair<String, String>>> found =
                        s.admin().getSuspiciousActivities(sid);
                Set<String> scans = new HashSet<>();
                for (ArrayList<KeyValuePair<String, String>> f : found) {
                    String scanId = SessionContext.value(f, "scanId");
                    if (scanId != null) {
                        scans.add(scanId);
                    }
                }
                r.findings = String.valueOf(found.size());
                // One scan can break several rules, so both numbers are shown
                r.findingsDetail = found.size() + " finding(s) from " + scans.size() + " distinct scan(s)";
            } catch (Exception e) {
                // stays UNAVAILABLE
            }
        }

        if (!s.hasPermission("VIEW_SYSTEM_HEALTH")) {
            r.alerts = r.overall = NO_ACCESS;
        } else {
            try {
                r.alerts = String.valueOf(s.health().getActiveAlerts(sid).size());
            } catch (Exception e) {
                // stays UNAVAILABLE
            }
            try {
                ArrayList<KeyValuePair<String, String>> health = s.health().getSystemHealth(sid);
                ArrayList<KeyValuePair<String, String>> metrics = s.health().getSystemMetrics(sid);
                for (KeyValuePair<String, String> p : health) {
                    if ("overallStatus".equals(p.getKey())) {
                        r.overall = p.getValue();
                    } else {
                        String ms = SessionContext.value(metrics, p.getKey() + "_responseTimeMs");
                        r.services.add(new Object[] { p.getKey(), p.getValue(), ms == null ? "-" : ms + " ms" });
                    }
                }
            } catch (Exception e) {
                // stays UNAVAILABLE
            }
        }

        if (!s.hasPermission("VIEW_AUDIT_LOGS")) {
            r.activityNote = NO_ACCESS;
        } else {
            try {
                ArrayList<ArrayList<KeyValuePair<String, String>>> recent =
                        s.admin().queryAuditLog(sid, null, null, null, null, null);
                for (int i = 0; i < Math.min(15, recent.size()); i++) {
                    ArrayList<KeyValuePair<String, String>> e = recent.get(i);
                    r.activity.add(new Object[] {
                        time(SessionContext.value(e, "timestamp")),
                        SessionContext.value(e, "eventType"),
                        firstOf(e, "ticketId", "userId", "scanId", "serviceName", "staffId"),
                        firstOf(e, "status", "reason", "ruleId")
                    });
                }
            } catch (Exception e) {
                r.activityNote = UNAVAILABLE;
            }
        }
        return r;
    }

    private void show(Snapshot r) {
        lblTotalUsers.setText(r.total);
        lblActiveUsers.setText(r.active);
        lblSuspiciousCount.setText(r.findings);
        lblSuspiciousDetail.setText(r.findingsDetail);
        lblActiveAlerts.setText(r.alerts);
        UITheme.showStatus(lblOverallStatus, r.overall);

        DefaultTableModel a = model(tblRecentActivity);
        a.setRowCount(0);
        if (r.activityNote != null) {
            a.addRow(new Object[] { "", r.activityNote, "", "" });
        }
        for (Object[] row : r.activity) {
            a.addRow(row);
        }

        DefaultTableModel sv = model(tblServiceStatus);
        sv.setRowCount(0);
        for (Object[] row : r.services) {
            sv.addRow(row);
        }
    }

    private static String firstOf(List<KeyValuePair<String, String>> e, String... keys) {
        for (String k : keys) {
            String v = SessionContext.value(e, k);
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return "";
    }

    static String time(String iso) {
        try {
            return iso == null ? "" : TIME.format(Instant.parse(iso));
        } catch (RuntimeException e) {
            return iso;
        }
    }

    private static DefaultTableModel model(javax.swing.JTable t) {
        return (DefaultTableModel) t.getModel();
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel activeUsersCard;
    private javax.swing.JPanel activityCard;
    private javax.swing.JPanel alertsCard;
    private javax.swing.JButton btnManageUsers;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnViewAudit;
    private javax.swing.JButton btnViewHealth;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JLabel lblActiveAlerts;
    private javax.swing.JLabel lblActiveAlertsCaption;
    private javax.swing.JLabel lblActiveUsers;
    private javax.swing.JLabel lblActiveUsersCaption;
    private javax.swing.JLabel lblActivityTitle;
    private javax.swing.JLabel lblOverallStatus;
    private javax.swing.JLabel lblStatusTitle;
    private javax.swing.JLabel lblSuspiciousCaption;
    private javax.swing.JLabel lblSuspiciousCount;
    private javax.swing.JLabel lblSuspiciousDetail;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTotalUsers;
    private javax.swing.JLabel lblTotalUsersCaption;
    private javax.swing.JLabel lblWelcome;
    private javax.swing.JPanel lowerPanel;
    private javax.swing.JScrollPane scrRecentActivity;
    private javax.swing.JScrollPane scrServiceStatus;
    private javax.swing.JPanel shortcutsPanel;
    private javax.swing.JPanel statusCard;
    private javax.swing.JPanel statusHeaderPanel;
    private javax.swing.JPanel summaryPanel;
    private javax.swing.JPanel suspiciousCard;
    private javax.swing.JTable tblRecentActivity;
    private javax.swing.JTable tblServiceStatus;
    private javax.swing.JPanel totalUsersCard;
    // End of variables declaration//GEN-END:variables
}
