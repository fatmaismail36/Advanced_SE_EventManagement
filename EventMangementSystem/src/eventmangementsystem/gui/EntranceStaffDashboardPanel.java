package eventmangementsystem.gui;

import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.DefaultTableModel;

/**
 * EntranceStaffDashboardPanel (GUI 11 - Zeinab): the entrance staff member's
 * assigned events, gates, shifts and zones, plus live check-in statistics.
 *
 * Everything is read through CheckInRemoteFacade (Remote Facade) over RMI:
 * getStaffAssignments() and getCheckInStatistics(). The server takes the
 * staff ID from the session, so a staff member only ever sees their own
 * assignments.
 *
 * @author Zeinab
 */
public class EntranceStaffDashboardPanel extends javax.swing.JPanel implements NavigationManager.Page {

    private MainFrame mainFrame;
    private List<String> eventIds = new ArrayList<>();
    private boolean filling;

    /** Creates the panel. No server call happens here. */
    public EntranceStaffDashboardPanel() {
        initComponents();
        UITheme.flatButtons(btnRefresh, btnOnlineCheckIn, btnOfflineCheckIn, btnValidationResults, btnSynchronization);
        UITheme.styleTable(tblAssignments);
        tblAssignments.getColumnModel().getColumn(5).setCellRenderer(UITheme.statusRenderer());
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
        lblSubtitle = new javax.swing.JLabel();
        lblEventCaption = new javax.swing.JLabel();
        cmbEvent = new javax.swing.JComboBox<>();
        btnRefresh = new javax.swing.JButton();
        statsPanel = new javax.swing.JPanel();
        checkedInCard = new javax.swing.JPanel();
        lblCheckedIn = new javax.swing.JLabel();
        lblCheckedInCaption = new javax.swing.JLabel();
        lblCheckedInDetail = new javax.swing.JLabel();
        issuedCard = new javax.swing.JPanel();
        lblIssuedTickets = new javax.swing.JLabel();
        lblIssuedCaption = new javax.swing.JLabel();
        lblCapacity = new javax.swing.JLabel();
        acceptedCard = new javax.swing.JPanel();
        lblAcceptedScans = new javax.swing.JLabel();
        lblAcceptedCaption = new javax.swing.JLabel();
        rejectedCard = new javax.swing.JPanel();
        lblRejectedScans = new javax.swing.JLabel();
        lblRejectedCaption = new javax.swing.JLabel();
        lblMyScans = new javax.swing.JLabel();
        assignmentsCard = new javax.swing.JPanel();
        assignmentsCardHeader = new javax.swing.JPanel();
        lblAssignmentsTitle = new javax.swing.JLabel();
        lblAssignmentCount = new javax.swing.JLabel();
        scrAssignments = new javax.swing.JScrollPane();
        tblAssignments = new javax.swing.JTable();
        actionsCard = new javax.swing.JPanel();
        lblActionsTitle = new javax.swing.JLabel();
        btnOnlineCheckIn = new javax.swing.JButton();
        btnOfflineCheckIn = new javax.swing.JButton();
        btnValidationResults = new javax.swing.JButton();
        btnSynchronization = new javax.swing.JButton();
        sepActions = new javax.swing.JSeparator();
        lblDeviceInfo = new javax.swing.JLabel();
        lblPatternNote = new javax.swing.JLabel();
        actionsFiller = new javax.swing.JPanel();

        setBackground(new java.awt.Color(240, 240, 240));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 24, 28));
        setLayout(new java.awt.GridBagLayout());

        headerPanel.setBackground(new java.awt.Color(240, 240, 240));
        headerPanel.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("SansSerif", 1, 26)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(33, 76, 161));
        lblTitle.setText("Entrance Staff Dashboard");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        headerPanel.add(lblTitle, gridBagConstraints);

        lblSubtitle.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(100, 116, 139));
        lblSubtitle.setText("Your events, gates, shifts and check-in progress");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 0, 0);
        headerPanel.add(lblSubtitle, gridBagConstraints);

        lblEventCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblEventCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblEventCaption.setText("Event");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        headerPanel.add(lblEventCaption, gridBagConstraints);

        cmbEvent.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmbEvent.setPreferredSize(new java.awt.Dimension(380, 34));
        cmbEvent.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbEventActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        headerPanel.add(cmbEvent, gridBagConstraints);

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
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        headerPanel.add(btnRefresh, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        add(headerPanel, gridBagConstraints);

        statsPanel.setBackground(new java.awt.Color(240, 240, 240));
        statsPanel.setLayout(new java.awt.GridLayout(1, 4, 14, 0));

        checkedInCard.setBackground(new java.awt.Color(255, 255, 255));
        checkedInCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(76, 175, 80)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        checkedInCard.setLayout(new java.awt.GridBagLayout());

        lblCheckedIn.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblCheckedIn.setForeground(new java.awt.Color(76, 175, 80));
        lblCheckedIn.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        checkedInCard.add(lblCheckedIn, gridBagConstraints);

        lblCheckedInCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblCheckedInCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblCheckedInCaption.setText("Attendees checked in");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        checkedInCard.add(lblCheckedInCaption, gridBagConstraints);

        lblCheckedInDetail.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblCheckedInDetail.setForeground(new java.awt.Color(100, 116, 139));
        lblCheckedInDetail.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        checkedInCard.add(lblCheckedInDetail, gridBagConstraints);

        statsPanel.add(checkedInCard);

        issuedCard.setBackground(new java.awt.Color(255, 255, 255));
        issuedCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(52, 152, 219)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        issuedCard.setLayout(new java.awt.GridBagLayout());

        lblIssuedTickets.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblIssuedTickets.setForeground(new java.awt.Color(52, 152, 219));
        lblIssuedTickets.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        issuedCard.add(lblIssuedTickets, gridBagConstraints);

        lblIssuedCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblIssuedCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblIssuedCaption.setText("Tickets issued");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        issuedCard.add(lblIssuedCaption, gridBagConstraints);

        lblCapacity.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblCapacity.setForeground(new java.awt.Color(100, 116, 139));
        lblCapacity.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        issuedCard.add(lblCapacity, gridBagConstraints);

        statsPanel.add(issuedCard);

        acceptedCard.setBackground(new java.awt.Color(255, 255, 255));
        acceptedCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(162, 61, 181)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        acceptedCard.setLayout(new java.awt.GridBagLayout());

        lblAcceptedScans.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblAcceptedScans.setForeground(new java.awt.Color(162, 61, 181));
        lblAcceptedScans.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        acceptedCard.add(lblAcceptedScans, gridBagConstraints);

        lblAcceptedCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblAcceptedCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblAcceptedCaption.setText("Accepted scans");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        acceptedCard.add(lblAcceptedCaption, gridBagConstraints);

        statsPanel.add(acceptedCard);

        rejectedCard.setBackground(new java.awt.Color(255, 255, 255));
        rejectedCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(217, 119, 119)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        rejectedCard.setLayout(new java.awt.GridBagLayout());

        lblRejectedScans.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblRejectedScans.setForeground(new java.awt.Color(217, 119, 119));
        lblRejectedScans.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        rejectedCard.add(lblRejectedScans, gridBagConstraints);

        lblRejectedCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblRejectedCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblRejectedCaption.setText("Rejected scans");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        rejectedCard.add(lblRejectedCaption, gridBagConstraints);

        lblMyScans.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblMyScans.setForeground(new java.awt.Color(100, 116, 139));
        lblMyScans.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        rejectedCard.add(lblMyScans, gridBagConstraints);

        statsPanel.add(rejectedCard);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        add(statsPanel, gridBagConstraints);

        assignmentsCard.setBackground(new java.awt.Color(255, 255, 255));
        assignmentsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        assignmentsCard.setLayout(new java.awt.BorderLayout(0, 8));

        assignmentsCardHeader.setBackground(new java.awt.Color(255, 255, 255));
        assignmentsCardHeader.setLayout(new java.awt.BorderLayout());

        lblAssignmentsTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblAssignmentsTitle.setForeground(new java.awt.Color(162, 61, 181));
        lblAssignmentsTitle.setText("My assignments");
        assignmentsCardHeader.add(lblAssignmentsTitle, java.awt.BorderLayout.WEST);

        lblAssignmentCount.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblAssignmentCount.setForeground(new java.awt.Color(100, 116, 139));
        lblAssignmentCount.setText(" ");
        assignmentsCardHeader.add(lblAssignmentCount, java.awt.BorderLayout.EAST);

        assignmentsCard.add(assignmentsCardHeader, java.awt.BorderLayout.NORTH);

        scrAssignments.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrAssignments.setPreferredSize(new java.awt.Dimension(620, 260));
        tblAssignments.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblAssignments.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Event", "Location", "Gate", "Shift start", "Shift end", "Shift status", "Zones"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblAssignments.setFillsViewportHeight(true);
        tblAssignments.setRowHeight(32);
        scrAssignments.setViewportView(tblAssignments);
        assignmentsCard.add(scrAssignments, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.7;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(16, 0, 0, 14);
        add(assignmentsCard, gridBagConstraints);

        actionsCard.setBackground(new java.awt.Color(255, 255, 255));
        actionsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        actionsCard.setLayout(new java.awt.GridBagLayout());

        lblActionsTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblActionsTitle.setForeground(new java.awt.Color(217, 119, 119));
        lblActionsTitle.setText("Quick actions");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        actionsCard.add(lblActionsTitle, gridBagConstraints);

        btnOnlineCheckIn.setBackground(new java.awt.Color(52, 152, 219));
        btnOnlineCheckIn.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnOnlineCheckIn.setForeground(new java.awt.Color(255, 255, 255));
        btnOnlineCheckIn.setText("Online check-in");
        btnOnlineCheckIn.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnOnlineCheckIn.setBorderPainted(false);
        btnOnlineCheckIn.setFocusPainted(false);
        btnOnlineCheckIn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOnlineCheckInActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        actionsCard.add(btnOnlineCheckIn, gridBagConstraints);

        btnOfflineCheckIn.setBackground(new java.awt.Color(240, 161, 43));
        btnOfflineCheckIn.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnOfflineCheckIn.setForeground(new java.awt.Color(255, 255, 255));
        btnOfflineCheckIn.setText("Offline check-in");
        btnOfflineCheckIn.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnOfflineCheckIn.setBorderPainted(false);
        btnOfflineCheckIn.setFocusPainted(false);
        btnOfflineCheckIn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOfflineCheckInActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        actionsCard.add(btnOfflineCheckIn, gridBagConstraints);

        btnValidationResults.setBackground(new java.awt.Color(162, 61, 181));
        btnValidationResults.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnValidationResults.setForeground(new java.awt.Color(255, 255, 255));
        btnValidationResults.setText("Validation results");
        btnValidationResults.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnValidationResults.setBorderPainted(false);
        btnValidationResults.setFocusPainted(false);
        btnValidationResults.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnValidationResultsActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        actionsCard.add(btnValidationResults, gridBagConstraints);

        btnSynchronization.setBackground(new java.awt.Color(96, 125, 139));
        btnSynchronization.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnSynchronization.setForeground(new java.awt.Color(255, 255, 255));
        btnSynchronization.setText("Synchronization");
        btnSynchronization.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnSynchronization.setBorderPainted(false);
        btnSynchronization.setFocusPainted(false);
        btnSynchronization.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSynchronizationActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 14, 0);
        actionsCard.add(btnSynchronization, gridBagConstraints);

        sepActions.setForeground(new java.awt.Color(210, 210, 210));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        actionsCard.add(sepActions, gridBagConstraints);

        lblDeviceInfo.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblDeviceInfo.setForeground(new java.awt.Color(100, 116, 139));
        lblDeviceInfo.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        actionsCard.add(lblDeviceInfo, gridBagConstraints);

        lblPatternNote.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblPatternNote.setForeground(new java.awt.Color(100, 116, 139));
        lblPatternNote.setText("<html>All data comes from CheckInRemoteFacade (Remote Facade) over Java RMI, as DTOs and key-value lists.</html>");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        actionsCard.add(lblPatternNote, gridBagConstraints);

        actionsFiller.setBackground(new java.awt.Color(255, 255, 255));
        actionsFiller.setOpaque(false);
        actionsFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        actionsCard.add(actionsFiller, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.3;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(16, 0, 0, 0);
        add(actionsCard, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbEventActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbEventActionPerformed
        if (filling || cmbEvent.getSelectedIndex() < 0) {
            return;
        }
        CheckInContext.get().setSelectedEventId(eventIds.get(cmbEvent.getSelectedIndex()));
        loadStatistics();
    }//GEN-LAST:event_cmbEventActionPerformed

    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        loadAssignments();
    }//GEN-LAST:event_btnRefreshActionPerformed

    private void btnOnlineCheckInActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOnlineCheckInActionPerformed
        mainFrame.openPage(NavigationManager.ONLINE_CHECK_IN);
    }//GEN-LAST:event_btnOnlineCheckInActionPerformed

    private void btnOfflineCheckInActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOfflineCheckInActionPerformed
        mainFrame.openPage(NavigationManager.OFFLINE_CHECK_IN);
    }//GEN-LAST:event_btnOfflineCheckInActionPerformed

    private void btnValidationResultsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnValidationResultsActionPerformed
        mainFrame.openPage(NavigationManager.VALIDATION_RESULTS);
    }//GEN-LAST:event_btnValidationResultsActionPerformed

    private void btnSynchronizationActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSynchronizationActionPerformed
        mainFrame.openPage(NavigationManager.OFFLINE_SYNC);
    }//GEN-LAST:event_btnSynchronizationActionPerformed

    // =====================================================
    // NavigationManager.Page
    // =====================================================

    @Override
    public void pageShown() {
        lblDeviceInfo.setText("<html>This device: <b>" + CheckInContext.get().getDeviceId() + "</b></html>");
        loadAssignments();
    }

    @Override
    public void clearSessionData() {
        eventIds = new ArrayList<>();
        filling = true;
        cmbEvent.removeAllItems();
        filling = false;
        ((DefaultTableModel) tblAssignments.getModel()).setRowCount(0);
        lblAssignmentCount.setText(" ");
        showStatistics(null);
    }

    // =====================================================
    // Server calls (CheckInRemoteFacade over RMI)
    // =====================================================

    private void loadAssignments() {
        String sid = SessionContext.get().getSessionId();
        EventifyWorker.run(this, () -> SessionContext.get().checkIn().getStaffAssignments(sid), rows -> {
            CheckInContext ctx = CheckInContext.get();
            ctx.setAssignments(rows);
            DefaultTableModel model = (DefaultTableModel) tblAssignments.getModel();
            model.setRowCount(0);
            for (ArrayList<KeyValuePair<String, String>> r : rows) {
                String shift = SessionContext.value(r, "shiftStatus");
                model.addRow(new Object[]{
                    SessionContext.value(r, "eventName"),
                    SessionContext.value(r, "location"),
                    shift == null ? "-" : SessionContext.value(r, "gateId"),
                    CheckInContext.when(SessionContext.value(r, "shiftStart")),
                    CheckInContext.when(SessionContext.value(r, "shiftEnd")),
                    shift == null ? "NO SHIFT YET" : shift,
                    SessionContext.value(r, "zones")});
            }
            lblAssignmentCount.setText(rows.size() + (rows.size() == 1 ? " assignment" : " assignments"));
            eventIds = ctx.eventIds();
            filling = true;
            ctx.fillEventCombo(cmbEvent, eventIds);
            filling = false;
            if (eventIds.isEmpty()) {
                showStatistics(null);
                lblAssignmentCount.setText("You are not assigned to any event yet.");
            } else {
                loadStatistics();
            }
        }, error -> mainFrame.showError(null, error), btnRefresh);
    }

    private void loadStatistics() {
        String eventId = CheckInContext.get().getSelectedEventId();
        if (eventId == null) {
            return;
        }
        String sid = SessionContext.get().getSessionId();
        EventifyWorker.run(this, () -> SessionContext.get().checkIn().getCheckInStatistics(sid, eventId),
                this::showStatistics, error -> mainFrame.showError(null, error), btnRefresh);
    }

    private void showStatistics(ArrayList<KeyValuePair<String, String>> s) {
        if (s == null) {
            lblCheckedIn.setText("-");
            lblCheckedInDetail.setText(" ");
            lblIssuedTickets.setText("-");
            lblCapacity.setText(" ");
            lblAcceptedScans.setText("-");
            lblRejectedScans.setText("-");
            lblMyScans.setText(" ");
            return;
        }
        lblCheckedIn.setText(SessionContext.value(s, "checkedIn"));
        lblCheckedInDetail.setText(SessionContext.value(s, "onlineCheckIns") + " online, "
                + SessionContext.value(s, "offlineCheckIns") + " offline");
        lblIssuedTickets.setText(SessionContext.value(s, "issuedTickets"));
        lblCapacity.setText("Capacity " + SessionContext.value(s, "capacity"));
        lblAcceptedScans.setText(SessionContext.value(s, "acceptedScans"));
        lblRejectedScans.setText(SessionContext.value(s, "rejectedScans"));
        lblMyScans.setText("Your scans: " + SessionContext.value(s, "myScans"));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel acceptedCard;
    private javax.swing.JPanel actionsCard;
    private javax.swing.JPanel actionsFiller;
    private javax.swing.JPanel assignmentsCard;
    private javax.swing.JPanel assignmentsCardHeader;
    private javax.swing.JButton btnOfflineCheckIn;
    private javax.swing.JButton btnOnlineCheckIn;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnSynchronization;
    private javax.swing.JButton btnValidationResults;
    private javax.swing.JPanel checkedInCard;
    private javax.swing.JComboBox<String> cmbEvent;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JPanel issuedCard;
    private javax.swing.JLabel lblAcceptedCaption;
    private javax.swing.JLabel lblAcceptedScans;
    private javax.swing.JLabel lblActionsTitle;
    private javax.swing.JLabel lblAssignmentCount;
    private javax.swing.JLabel lblAssignmentsTitle;
    private javax.swing.JLabel lblCapacity;
    private javax.swing.JLabel lblCheckedIn;
    private javax.swing.JLabel lblCheckedInCaption;
    private javax.swing.JLabel lblCheckedInDetail;
    private javax.swing.JLabel lblDeviceInfo;
    private javax.swing.JLabel lblEventCaption;
    private javax.swing.JLabel lblIssuedCaption;
    private javax.swing.JLabel lblIssuedTickets;
    private javax.swing.JLabel lblMyScans;
    private javax.swing.JLabel lblPatternNote;
    private javax.swing.JLabel lblRejectedCaption;
    private javax.swing.JLabel lblRejectedScans;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel rejectedCard;
    private javax.swing.JScrollPane scrAssignments;
    private javax.swing.JSeparator sepActions;
    private javax.swing.JPanel statsPanel;
    private javax.swing.JTable tblAssignments;
    // End of variables declaration//GEN-END:variables
}
