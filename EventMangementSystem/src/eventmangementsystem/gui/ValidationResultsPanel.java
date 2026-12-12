package eventmangementsystem.gui;

import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.DefaultTableModel;

/**
 * ValidationResultsPanel (GUI 13 - Zeinab): accepted and rejected scans of an
 * event, with the reason for every rejection.
 *
 * The rows come from CheckInRemoteFacade.getRecentScanResults(): the scan
 * outcomes that the Template Method's logScanAttempt() step wrote to the
 * audit log, newest first. Only safe fields are returned (never the QR
 * code itself).
 *
 * @author Zeinab
 */
public class ValidationResultsPanel extends javax.swing.JPanel implements NavigationManager.Page {

    private MainFrame mainFrame;
    private List<String> eventIds = new ArrayList<>();
    private boolean filling;
    private List<ArrayList<KeyValuePair<String, String>>> allScans = new ArrayList<>();
    private final List<ArrayList<KeyValuePair<String, String>>> shown = new ArrayList<>();

    /** Creates the panel. No server call happens here. */
    public ValidationResultsPanel() {
        initComponents();
        UITheme.flatButtons(btnApplyFilter, btnRefresh);
        UITheme.styleTable(tblResults);
        tblResults.getColumnModel().getColumn(6).setCellRenderer(UITheme.statusRenderer());
        tblResults.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showDetails();
            }
        });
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
        filterCard = new javax.swing.JPanel();
        lblEventCaption = new javax.swing.JLabel();
        lblOutcomeCaption = new javax.swing.JLabel();
        lblTicketFilterCaption = new javax.swing.JLabel();
        cmbEvent = new javax.swing.JComboBox<>();
        cmbOutcome = new javax.swing.JComboBox<>();
        txtTicketFilter = new javax.swing.JTextField();
        btnApplyFilter = new javax.swing.JButton();
        btnRefresh = new javax.swing.JButton();
        statsPanel = new javax.swing.JPanel();
        acceptedCard = new javax.swing.JPanel();
        lblAcceptedCount = new javax.swing.JLabel();
        lblAcceptedCaption = new javax.swing.JLabel();
        rejectedCard = new javax.swing.JPanel();
        lblRejectedCount = new javax.swing.JLabel();
        lblRejectedCaption = new javax.swing.JLabel();
        totalCard = new javax.swing.JPanel();
        lblTotalCount = new javax.swing.JLabel();
        lblTotalCaption = new javax.swing.JLabel();
        resultsCard = new javax.swing.JPanel();
        resultsCardHeader = new javax.swing.JPanel();
        lblResultsTitle = new javax.swing.JLabel();
        scrResults = new javax.swing.JScrollPane();
        tblResults = new javax.swing.JTable();
        detailsCard = new javax.swing.JPanel();
        lblDetailsTitle = new javax.swing.JLabel();
        scrResultDetails = new javax.swing.JScrollPane();
        txtResultDetails = new javax.swing.JTextArea();

        setBackground(new java.awt.Color(240, 240, 240));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 24, 28));
        setLayout(new java.awt.GridBagLayout());

        headerPanel.setBackground(new java.awt.Color(240, 240, 240));
        headerPanel.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("SansSerif", 1, 26)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(33, 76, 161));
        lblTitle.setText("Validation Results");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        headerPanel.add(lblTitle, gridBagConstraints);

        lblSubtitle.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(100, 116, 139));
        lblSubtitle.setText("Accepted and rejected scans recorded by the server, newest first");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 0, 0);
        headerPanel.add(lblSubtitle, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        add(headerPanel, gridBagConstraints);

        filterCard.setBackground(new java.awt.Color(255, 255, 255));
        filterCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        filterCard.setLayout(new java.awt.GridBagLayout());

        lblEventCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblEventCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblEventCaption.setText("Event");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        filterCard.add(lblEventCaption, gridBagConstraints);

        lblOutcomeCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblOutcomeCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblOutcomeCaption.setText("Outcome");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        filterCard.add(lblOutcomeCaption, gridBagConstraints);

        lblTicketFilterCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblTicketFilterCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblTicketFilterCaption.setText("Ticket ID contains");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        filterCard.add(lblTicketFilterCaption, gridBagConstraints);

        cmbEvent.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmbEvent.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbEventActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 0.4;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        filterCard.add(cmbEvent, gridBagConstraints);

        cmbOutcome.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmbOutcome.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All outcomes", "Accepted", "Rejected", "Failed" }));
        cmbOutcome.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbOutcomeActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 0.2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        filterCard.add(cmbOutcome, gridBagConstraints);

        txtTicketFilter.setColumns(14);
        txtTicketFilter.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtTicketFilter.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 0.4;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        filterCard.add(txtTicketFilter, gridBagConstraints);

        btnApplyFilter.setBackground(new java.awt.Color(52, 152, 219));
        btnApplyFilter.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnApplyFilter.setForeground(new java.awt.Color(255, 255, 255));
        btnApplyFilter.setText("Apply");
        btnApplyFilter.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnApplyFilter.setBorderPainted(false);
        btnApplyFilter.setFocusPainted(false);
        btnApplyFilter.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnApplyFilterActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        filterCard.add(btnApplyFilter, gridBagConstraints);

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
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 1;
        filterCard.add(btnRefresh, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        add(filterCard, gridBagConstraints);

        statsPanel.setBackground(new java.awt.Color(240, 240, 240));
        statsPanel.setLayout(new java.awt.GridLayout(1, 3, 14, 0));

        acceptedCard.setBackground(new java.awt.Color(255, 255, 255));
        acceptedCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(76, 175, 80)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        acceptedCard.setLayout(new java.awt.GridBagLayout());

        lblAcceptedCount.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblAcceptedCount.setForeground(new java.awt.Color(76, 175, 80));
        lblAcceptedCount.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        acceptedCard.add(lblAcceptedCount, gridBagConstraints);

        lblAcceptedCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblAcceptedCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblAcceptedCaption.setText("Accepted");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        acceptedCard.add(lblAcceptedCaption, gridBagConstraints);

        statsPanel.add(acceptedCard);

        rejectedCard.setBackground(new java.awt.Color(255, 255, 255));
        rejectedCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(220, 38, 38)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        rejectedCard.setLayout(new java.awt.GridBagLayout());

        lblRejectedCount.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblRejectedCount.setForeground(new java.awt.Color(220, 38, 38));
        lblRejectedCount.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        rejectedCard.add(lblRejectedCount, gridBagConstraints);

        lblRejectedCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblRejectedCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblRejectedCaption.setText("Rejected");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        rejectedCard.add(lblRejectedCaption, gridBagConstraints);

        statsPanel.add(rejectedCard);

        totalCard.setBackground(new java.awt.Color(255, 255, 255));
        totalCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(52, 152, 219)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        totalCard.setLayout(new java.awt.GridBagLayout());

        lblTotalCount.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblTotalCount.setForeground(new java.awt.Color(52, 152, 219));
        lblTotalCount.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        totalCard.add(lblTotalCount, gridBagConstraints);

        lblTotalCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblTotalCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblTotalCaption.setText("Scans shown");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        totalCard.add(lblTotalCaption, gridBagConstraints);

        statsPanel.add(totalCard);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(14, 0, 0, 0);
        add(statsPanel, gridBagConstraints);

        resultsCard.setBackground(new java.awt.Color(255, 255, 255));
        resultsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        resultsCard.setLayout(new java.awt.BorderLayout(0, 8));

        resultsCardHeader.setBackground(new java.awt.Color(255, 255, 255));
        resultsCardHeader.setLayout(new java.awt.BorderLayout());

        lblResultsTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblResultsTitle.setForeground(new java.awt.Color(162, 61, 181));
        lblResultsTitle.setText("Recent scans");
        resultsCardHeader.add(lblResultsTitle, java.awt.BorderLayout.WEST);

        resultsCard.add(resultsCardHeader, java.awt.BorderLayout.NORTH);

        scrResults.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrResults.setPreferredSize(new java.awt.Dimension(640, 280));
        tblResults.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblResults.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Time", "Ticket", "Gate", "Zone", "Staff", "Mode", "Outcome", "Reason"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblResults.setFillsViewportHeight(true);
        tblResults.setRowHeight(32);
        scrResults.setViewportView(tblResults);
        resultsCard.add(scrResults, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.66;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(14, 0, 0, 14);
        add(resultsCard, gridBagConstraints);

        detailsCard.setBackground(new java.awt.Color(255, 255, 255));
        detailsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        detailsCard.setLayout(new java.awt.BorderLayout(0, 8));

        lblDetailsTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblDetailsTitle.setForeground(new java.awt.Color(217, 119, 119));
        lblDetailsTitle.setText("Selected scan");
        detailsCard.add(lblDetailsTitle, java.awt.BorderLayout.NORTH);

        scrResultDetails.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        txtResultDetails.setColumns(20);
        txtResultDetails.setEditable(false);
        txtResultDetails.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        txtResultDetails.setLineWrap(true);
        txtResultDetails.setRows(12);
        txtResultDetails.setWrapStyleWord(true);
        scrResultDetails.setViewportView(txtResultDetails);
        detailsCard.add(scrResultDetails, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.34;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(14, 0, 0, 0);
        add(detailsCard, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbEventActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbEventActionPerformed
        if (filling || cmbEvent.getSelectedIndex() < 0) {
            return;
        }
        CheckInContext.get().setSelectedEventId(eventIds.get(cmbEvent.getSelectedIndex()));
        loadResults();
    }//GEN-LAST:event_cmbEventActionPerformed

    private void cmbOutcomeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbOutcomeActionPerformed
        applyFilter();
    }//GEN-LAST:event_cmbOutcomeActionPerformed

    private void btnApplyFilterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnApplyFilterActionPerformed
        applyFilter();
    }//GEN-LAST:event_btnApplyFilterActionPerformed

    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        loadResults();
    }//GEN-LAST:event_btnRefreshActionPerformed

    // =====================================================
    // NavigationManager.Page
    // =====================================================

    @Override
    public void pageShown() {
        String sid = SessionContext.get().getSessionId();
        EventifyWorker.run(this, () -> SessionContext.get().checkIn().getStaffAssignments(sid), rows -> {
            CheckInContext ctx = CheckInContext.get();
            ctx.setAssignments(rows);
            eventIds = ctx.eventIds();
            filling = true;
            ctx.fillEventCombo(cmbEvent, eventIds);
            filling = false;
            loadResults();
        }, error -> mainFrame.showError(null, error));
    }

    @Override
    public void clearSessionData() {
        eventIds = new ArrayList<>();
        allScans = new ArrayList<>();
        shown.clear();
        filling = true;
        cmbEvent.removeAllItems();
        filling = false;
        txtTicketFilter.setText("");
        cmbOutcome.setSelectedIndex(0);
        ((DefaultTableModel) tblResults.getModel()).setRowCount(0);
        txtResultDetails.setText("");
        lblAcceptedCount.setText("-");
        lblRejectedCount.setText("-");
        lblTotalCount.setText("-");
    }

    // =====================================================
    // Data
    // =====================================================

    private void loadResults() {
        String eventId = CheckInContext.get().getSelectedEventId();
        if (eventId == null) {
            allScans = new ArrayList<>();
            applyFilter();
            return;
        }
        String sid = SessionContext.get().getSessionId();
        EventifyWorker.run(this, () -> SessionContext.get().checkIn().getRecentScanResults(sid, eventId), rows -> {
            allScans = rows;
            applyFilter();
        }, error -> mainFrame.showError(null, error), btnRefresh, btnApplyFilter);
    }

    private void applyFilter() {
        String outcome = String.valueOf(cmbOutcome.getSelectedItem()).toUpperCase();
        String ticket = txtTicketFilter.getText().trim().toLowerCase();
        DefaultTableModel model = (DefaultTableModel) tblResults.getModel();
        model.setRowCount(0);
        shown.clear();
        int accepted = 0;
        int rejected = 0;
        for (ArrayList<KeyValuePair<String, String>> scan : allScans) {
            String status = SessionContext.value(scan, "status");
            String ticketId = SessionContext.value(scan, "ticketId");
            if (!outcome.startsWith("ALL") && !outcome.equals(status)) {
                continue;
            }
            if (!ticket.isEmpty() && (ticketId == null || !ticketId.toLowerCase().contains(ticket))) {
                continue;
            }
            if ("ACCEPTED".equals(status)) {
                accepted++;
            } else if ("REJECTED".equals(status)) {
                rejected++;
            }
            shown.add(scan);
            String zone = SessionContext.value(scan, "zoneId");
            model.addRow(new Object[]{
                CheckInContext.when(SessionContext.value(scan, "timestamp")),
                ticketId == null ? "-" : ticketId,
                SessionContext.value(scan, "gateId"),
                zone == null || zone.isBlank() ? "General" : zone,
                SessionContext.value(scan, "staffId"),
                SessionContext.value(scan, "checkInMode"),
                status,
                CheckInContext.explain(SessionContext.value(scan, "rejectionReason"))});
        }
        lblAcceptedCount.setText(String.valueOf(accepted));
        lblRejectedCount.setText(String.valueOf(rejected));
        lblTotalCount.setText(String.valueOf(shown.size()));
        txtResultDetails.setText(shown.isEmpty()
                ? (CheckInContext.get().getSelectedEventId() == null ? "You are not assigned to any event yet."
                : "No scans match.") : "Select a scan to see its details.");
    }

    private void showDetails() {
        int row = tblResults.getSelectedRow();
        if (row < 0 || row >= shown.size()) {
            return;
        }
        ArrayList<KeyValuePair<String, String>> scan = shown.get(row);
        String reason = SessionContext.value(scan, "rejectionReason");
        StringBuilder b = new StringBuilder();
        b.append("Outcome: ").append(SessionContext.value(scan, "status")).append('\n');
        if (reason != null && !reason.isBlank()) {
            b.append("Reason: ").append(CheckInContext.explain(reason)).append('\n');
            b.append("Code: ").append(reason).append('\n');
            int step = CheckInContext.stepOf(reason);
            if (step > 0) {
                b.append("Rejected at Template Method step ").append(step).append('\n');
            }
        }
        b.append('\n');
        for (KeyValuePair<String, String> kv : scan) {
            b.append(kv.getKey()).append(": ").append(kv.getValue()).append('\n');
        }
        txtResultDetails.setText(b.toString());
        txtResultDetails.setCaretPosition(0);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel acceptedCard;
    private javax.swing.JButton btnApplyFilter;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JComboBox<String> cmbEvent;
    private javax.swing.JComboBox<String> cmbOutcome;
    private javax.swing.JPanel detailsCard;
    private javax.swing.JPanel filterCard;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JLabel lblAcceptedCaption;
    private javax.swing.JLabel lblAcceptedCount;
    private javax.swing.JLabel lblDetailsTitle;
    private javax.swing.JLabel lblEventCaption;
    private javax.swing.JLabel lblOutcomeCaption;
    private javax.swing.JLabel lblRejectedCaption;
    private javax.swing.JLabel lblRejectedCount;
    private javax.swing.JLabel lblResultsTitle;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTicketFilterCaption;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTotalCaption;
    private javax.swing.JLabel lblTotalCount;
    private javax.swing.JPanel rejectedCard;
    private javax.swing.JPanel resultsCard;
    private javax.swing.JPanel resultsCardHeader;
    private javax.swing.JScrollPane scrResultDetails;
    private javax.swing.JScrollPane scrResults;
    private javax.swing.JPanel statsPanel;
    private javax.swing.JTable tblResults;
    private javax.swing.JPanel totalCard;
    private javax.swing.JTextArea txtResultDetails;
    private javax.swing.JTextField txtTicketFilter;
    // End of variables declaration//GEN-END:variables
}
