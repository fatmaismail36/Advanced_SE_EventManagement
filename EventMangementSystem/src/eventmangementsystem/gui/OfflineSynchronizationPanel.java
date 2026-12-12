package eventmangementsystem.gui;

import eventmangementsystem.checkin.OfflineSyncManager;
import eventmangementsystem.rmi.dto.OfflineCheckInRecordDTO;
import eventmangementsystem.rmi.dto.ScanResultDTO;
import eventmangementsystem.rmi.dto.SynchronizationResultDTO;
import eventmangementsystem.rmi.dto.ValidationCacheDTO;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 * OfflineSynchronizationPanel (GUI 15 - Zeinab): prepares this device for
 * offline work and sends offline scans back to the server.
 *
 *  1. "Download cache" calls CheckInRemoteFacade.downloadValidationCache()
 *     and stores the ValidationCacheDTO on this device (ticket hashes, zone
 *     grants and the staff member's shifts; never the QR codes).
 *  2. Pending PROVISIONAL records are listed from the device store.
 *  3. "Synchronize now" sends them as an OfflineCheckInBatchDTO to
 *     synchronizeOfflineRecords(); the server reconciles every record with
 *     the Template Method OfflineReconciliationProcess and returns a
 *     SynchronizationResultDTO (CONFIRMED, REJECTED_ON_SYNC or CONFLICT).
 *
 * @author Zeinab
 */
public class OfflineSynchronizationPanel extends javax.swing.JPanel implements NavigationManager.Page {

    private MainFrame mainFrame;
    private List<String> eventIds = new ArrayList<>();
    private boolean filling;

    /** Creates the panel. No server call happens here. */
    public OfflineSynchronizationPanel() {
        initComponents();
        UITheme.flatButtons(btnDownloadCache, btnSynchronize, btnRefresh);
        UITheme.styleTable(tblPendingRecords);
        UITheme.styleTable(tblSyncResults);
        tblSyncResults.getColumnModel().getColumn(2).setCellRenderer(UITheme.statusRenderer());
        btnDownloadCache.setEnabled(false);   // until the assigned events are known
        btnSynchronize.setEnabled(false);     // until pending records are read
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
        lblDeviceId = new javax.swing.JLabel();
        lblSyncStatus = new javax.swing.JLabel();
        lblLastSync = new javax.swing.JLabel();
        cacheCard = new javax.swing.JPanel();
        lblCacheTitle = new javax.swing.JLabel();
        lblEventCaption = new javax.swing.JLabel();
        cmbEvent = new javax.swing.JComboBox<>();
        btnDownloadCache = new javax.swing.JButton();
        lblCacheGenerated = new javax.swing.JLabel();
        lblCacheExpires = new javax.swing.JLabel();
        lblCacheContents = new javax.swing.JLabel();
        lblCacheNote = new javax.swing.JLabel();
        cacheFiller = new javax.swing.JPanel();
        pendingCard = new javax.swing.JPanel();
        pendingHeader = new javax.swing.JPanel();
        lblPendingTitle = new javax.swing.JLabel();
        lblPendingCount = new javax.swing.JLabel();
        scrPendingRecords = new javax.swing.JScrollPane();
        tblPendingRecords = new javax.swing.JTable();
        syncActionsPanel = new javax.swing.JPanel();
        btnSynchronize = new javax.swing.JButton();
        btnRefresh = new javax.swing.JButton();
        syncResultsCard = new javax.swing.JPanel();
        syncResultsCardHeader = new javax.swing.JPanel();
        lblSyncResultsTitle = new javax.swing.JLabel();
        lblSyncResultCount = new javax.swing.JLabel();
        scrSyncResults = new javax.swing.JScrollPane();
        tblSyncResults = new javax.swing.JTable();

        setBackground(new java.awt.Color(240, 240, 240));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 24, 28));
        setLayout(new java.awt.GridBagLayout());

        headerPanel.setBackground(new java.awt.Color(240, 240, 240));
        headerPanel.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("SansSerif", 1, 26)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(33, 76, 161));
        lblTitle.setText("Offline Synchronization");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        headerPanel.add(lblTitle, gridBagConstraints);

        lblSubtitle.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(100, 116, 139));
        lblSubtitle.setText("Download ticket data, then send offline scans to the server");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 0, 0);
        headerPanel.add(lblSubtitle, gridBagConstraints);

        lblDeviceId.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblDeviceId.setForeground(new java.awt.Color(51, 51, 51));
        lblDeviceId.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 14);
        headerPanel.add(lblDeviceId, gridBagConstraints);

        lblSyncStatus.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblSyncStatus.setForeground(new java.awt.Color(100, 116, 139));
        lblSyncStatus.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        headerPanel.add(lblSyncStatus, gridBagConstraints);

        lblLastSync.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblLastSync.setForeground(new java.awt.Color(100, 116, 139));
        lblLastSync.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.insets = new java.awt.Insets(2, 0, 0, 0);
        headerPanel.add(lblLastSync, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        add(headerPanel, gridBagConstraints);

        cacheCard.setBackground(new java.awt.Color(255, 255, 255));
        cacheCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        cacheCard.setLayout(new java.awt.GridBagLayout());

        lblCacheTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblCacheTitle.setForeground(new java.awt.Color(162, 61, 181));
        lblCacheTitle.setText("1. Validation cache");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        cacheCard.add(lblCacheTitle, gridBagConstraints);

        lblEventCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblEventCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblEventCaption.setText("Event");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        cacheCard.add(lblEventCaption, gridBagConstraints);

        cmbEvent.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmbEvent.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbEventActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        cacheCard.add(cmbEvent, gridBagConstraints);

        btnDownloadCache.setBackground(new java.awt.Color(52, 152, 219));
        btnDownloadCache.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnDownloadCache.setForeground(new java.awt.Color(255, 255, 255));
        btnDownloadCache.setText("Download cache");
        btnDownloadCache.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnDownloadCache.setBorderPainted(false);
        btnDownloadCache.setFocusPainted(false);
        btnDownloadCache.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDownloadCacheActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        cacheCard.add(btnDownloadCache, gridBagConstraints);

        lblCacheGenerated.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblCacheGenerated.setForeground(new java.awt.Color(51, 51, 51));
        lblCacheGenerated.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(12, 0, 4, 0);
        cacheCard.add(lblCacheGenerated, gridBagConstraints);

        lblCacheExpires.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblCacheExpires.setForeground(new java.awt.Color(51, 51, 51));
        lblCacheExpires.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        cacheCard.add(lblCacheExpires, gridBagConstraints);

        lblCacheContents.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblCacheContents.setForeground(new java.awt.Color(51, 51, 51));
        lblCacheContents.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        cacheCard.add(lblCacheContents, gridBagConstraints);

        lblCacheNote.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblCacheNote.setForeground(new java.awt.Color(100, 116, 139));
        lblCacheNote.setText("<html>downloadValidationCache() returns a ValidationCacheDTO: ticket hashes (never QR codes), zone grants and your shifts. It is kept in this device's local store.</html>");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        cacheCard.add(lblCacheNote, gridBagConstraints);

        cacheFiller.setBackground(new java.awt.Color(255, 255, 255));
        cacheFiller.setOpaque(false);
        cacheFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        cacheCard.add(cacheFiller, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.4;
        gridBagConstraints.weighty = 0.5;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 14);
        add(cacheCard, gridBagConstraints);

        pendingCard.setBackground(new java.awt.Color(255, 255, 255));
        pendingCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        pendingCard.setLayout(new java.awt.BorderLayout(0, 8));

        pendingHeader.setBackground(new java.awt.Color(255, 255, 255));
        pendingHeader.setLayout(new java.awt.BorderLayout());

        lblPendingTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblPendingTitle.setForeground(new java.awt.Color(240, 161, 43));
        lblPendingTitle.setText("2. Pending offline records");
        pendingHeader.add(lblPendingTitle, java.awt.BorderLayout.WEST);

        lblPendingCount.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblPendingCount.setForeground(new java.awt.Color(100, 116, 139));
        lblPendingCount.setText(" ");
        pendingHeader.add(lblPendingCount, java.awt.BorderLayout.EAST);

        pendingCard.add(pendingHeader, java.awt.BorderLayout.NORTH);

        scrPendingRecords.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrPendingRecords.setPreferredSize(new java.awt.Dimension(520, 200));
        tblPendingRecords.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblPendingRecords.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Record ID", "Ticket", "Gate", "Zone", "Scan time", "Sequence"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblPendingRecords.setFillsViewportHeight(true);
        tblPendingRecords.setRowHeight(32);
        scrPendingRecords.setViewportView(tblPendingRecords);
        pendingCard.add(scrPendingRecords, java.awt.BorderLayout.CENTER);

        syncActionsPanel.setBackground(new java.awt.Color(255, 255, 255));
        syncActionsPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));

        btnSynchronize.setBackground(new java.awt.Color(76, 175, 80));
        btnSynchronize.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnSynchronize.setForeground(new java.awt.Color(255, 255, 255));
        btnSynchronize.setText("Synchronize now");
        btnSynchronize.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnSynchronize.setBorderPainted(false);
        btnSynchronize.setFocusPainted(false);
        btnSynchronize.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSynchronizeActionPerformed(evt);
            }
        });
        syncActionsPanel.add(btnSynchronize);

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
        syncActionsPanel.add(btnRefresh);

        pendingCard.add(syncActionsPanel, java.awt.BorderLayout.SOUTH);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.6;
        gridBagConstraints.weighty = 0.5;
        add(pendingCard, gridBagConstraints);

        syncResultsCard.setBackground(new java.awt.Color(255, 255, 255));
        syncResultsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        syncResultsCard.setLayout(new java.awt.BorderLayout(0, 8));

        syncResultsCardHeader.setBackground(new java.awt.Color(255, 255, 255));
        syncResultsCardHeader.setLayout(new java.awt.BorderLayout());

        lblSyncResultsTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblSyncResultsTitle.setForeground(new java.awt.Color(76, 175, 80));
        lblSyncResultsTitle.setText("3. Reconciliation results (from the server)");
        syncResultsCardHeader.add(lblSyncResultsTitle, java.awt.BorderLayout.WEST);

        lblSyncResultCount.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblSyncResultCount.setForeground(new java.awt.Color(100, 116, 139));
        lblSyncResultCount.setText(" ");
        syncResultsCardHeader.add(lblSyncResultCount, java.awt.BorderLayout.EAST);

        syncResultsCard.add(syncResultsCardHeader, java.awt.BorderLayout.NORTH);

        scrSyncResults.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrSyncResults.setPreferredSize(new java.awt.Dimension(800, 180));
        tblSyncResults.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblSyncResults.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Record ID", "Ticket", "Server outcome", "Reason", "Scanned at", "Reconciled at"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblSyncResults.setFillsViewportHeight(true);
        tblSyncResults.setRowHeight(32);
        scrSyncResults.setViewportView(tblSyncResults);
        syncResultsCard.add(scrSyncResults, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 0.5;
        gridBagConstraints.insets = new java.awt.Insets(16, 0, 0, 0);
        add(syncResultsCard, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbEventActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbEventActionPerformed
        if (filling || cmbEvent.getSelectedIndex() < 0) {
            return;
        }
        CheckInContext.get().setSelectedEventId(eventIds.get(cmbEvent.getSelectedIndex()));
        loadDeviceState();
    }//GEN-LAST:event_cmbEventActionPerformed

    private void btnDownloadCacheActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDownloadCacheActionPerformed
        downloadCache();
    }//GEN-LAST:event_btnDownloadCacheActionPerformed

    private void btnSynchronizeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSynchronizeActionPerformed
        synchronize();
    }//GEN-LAST:event_btnSynchronizeActionPerformed

    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        loadDeviceState();
    }//GEN-LAST:event_btnRefreshActionPerformed

    // =====================================================
    // NavigationManager.Page
    // =====================================================

    @Override
    public void pageShown() {
        lblDeviceId.setText("Device " + CheckInContext.get().getDeviceId());
        showSyncResults();
        String sid = SessionContext.get().getSessionId();
        EventifyWorker.run(this, () -> SessionContext.get().checkIn().getStaffAssignments(sid), rows -> {
            CheckInContext.get().setAssignments(rows);
            fillEvents();
        }, error -> {
            fillEvents();
            lblSyncStatus.setText("Server not reachable");
            lblSyncStatus.setForeground(UITheme.DANGER);
        });
    }

    @Override
    public void clearSessionData() {
        eventIds = new ArrayList<>();
        filling = true;
        cmbEvent.removeAllItems();
        filling = false;
        ((DefaultTableModel) tblPendingRecords.getModel()).setRowCount(0);
        ((DefaultTableModel) tblSyncResults.getModel()).setRowCount(0);
        lblPendingCount.setText(" ");
        lblSyncResultCount.setText(" ");
        lblCacheGenerated.setText(" ");
        lblCacheExpires.setText(" ");
        lblCacheContents.setText(" ");
        lblSyncStatus.setText(" ");
        lblLastSync.setText(" ");
    }

    private void fillEvents() {
        CheckInContext ctx = CheckInContext.get();
        eventIds = ctx.eventIds();
        filling = true;
        ctx.fillEventCombo(cmbEvent, eventIds);
        filling = false;
        btnDownloadCache.setEnabled(!eventIds.isEmpty());
        loadDeviceState();
    }

    // =====================================================
    // Device state (local store, no server call)
    // =====================================================

    private void loadDeviceState() {
        String eventId = CheckInContext.get().getSelectedEventId();
        EventifyWorker.run(this, () -> {
            OfflineSyncManager m = CheckInContext.get().offlineManager();
            Object[] state = new Object[5];
            state[0] = eventId == null ? null : m.getValidationCache(eventId);
            state[1] = m.getPendingScanDetails();
            state[2] = m.getSyncStatus();
            state[3] = m.getLastSyncAt();
            return state;
        }, state -> {
            showCache((ValidationCacheDTO) state[0]);
            @SuppressWarnings("unchecked")
            List<OfflineCheckInRecordDTO> pending = (List<OfflineCheckInRecordDTO>) state[1];
            DefaultTableModel model = (DefaultTableModel) tblPendingRecords.getModel();
            model.setRowCount(0);
            for (OfflineCheckInRecordDTO r : pending) {
                model.addRow(new Object[]{r.getRecordId(), r.getTicketId(), r.getGateId(),
                    r.getZoneId() == null ? "General" : r.getZoneId(),
                    CheckInContext.when(r.getScanTime()), r.getDeviceSequence()});
            }
            lblPendingCount.setText(pending.size() + " pending");
            btnSynchronize.setEnabled(!pending.isEmpty());
            UITheme.showStatus(lblSyncStatus, (String) state[2]);
            lblLastSync.setText("Last synchronization: "
                    + (state[3] == null ? "never" : CheckInContext.when((Instant) state[3])));
        }, error -> {
            lblSyncStatus.setText("Device store unavailable");
            lblSyncStatus.setForeground(UITheme.DANGER);
            lblLastSync.setText(SessionContext.describe(error));
            btnSynchronize.setEnabled(false);
        });
    }

    private void showCache(ValidationCacheDTO cache) {
        if (cache == null) {
            lblCacheGenerated.setText("No fresh cache on this device for this event.");
            lblCacheExpires.setText(" ");
            lblCacheContents.setText(" ");
            return;
        }
        lblCacheGenerated.setText("Downloaded: " + CheckInContext.when(cache.getGeneratedAt()));
        lblCacheExpires.setText("Valid until: " + CheckInContext.when(cache.getExpiresAt()));
        lblCacheContents.setText(cache.getTicketRecords().size() + " tickets, "
                + cache.getZonePermissions().size() + " zone grants, "
                + cache.getStaffAssignments().size() + " shifts");
    }

    // =====================================================
    // Server calls (Remote Facade + DTOs)
    // =====================================================

    private void downloadCache() {
        String eventId = CheckInContext.get().getSelectedEventId();
        if (eventId == null) {
            JOptionPane.showMessageDialog(this, "Choose an event first.");
            return;
        }
        String sid = SessionContext.get().getSessionId();
        EventifyWorker.run(this, () -> CheckInContext.get().offlineManager()
                .refreshValidationCache(sid, eventId, SessionContext.get().checkIn()), ok -> {
            if (!Boolean.TRUE.equals(ok)) {
                JOptionPane.showMessageDialog(this, "The server's ticket data could not be stored on this device.",
                        "Download cache", JOptionPane.WARNING_MESSAGE);
            }
            loadDeviceState();
        }, error -> mainFrame.showError(null, error), btnDownloadCache);
    }

    private void synchronize() {
        EventifyWorker.run(this, () -> CheckInContext.get().offlineManager()
                .synchronizeOfflineRecords(SessionContext.get().checkIn()), result -> {
            if (result == null) {
                JOptionPane.showMessageDialog(this, "Nothing was synchronized. Check the connection and try again.",
                        "Synchronization", JOptionPane.WARNING_MESSAGE);
            } else {
                CheckInContext.get().addSyncResults(result.getRecordResults());
                showSyncResults();
                JOptionPane.showMessageDialog(this, summary(result), "Synchronization",
                        JOptionPane.INFORMATION_MESSAGE);
            }
            loadDeviceState();
        }, error -> {
            mainFrame.showError(null, error);
            loadDeviceState();
        }, btnSynchronize);
    }

    private static String summary(SynchronizationResultDTO r) {
        return r.getSuccessfulCount() + " confirmed, " + r.getRejectedCount() + " rejected, "
                + r.getConflictCount() + " in conflict.";
    }

    private void showSyncResults() {
        DefaultTableModel model = (DefaultTableModel) tblSyncResults.getModel();
        model.setRowCount(0);
        List<ScanResultDTO> results = CheckInContext.get().getSyncResults();
        for (ScanResultDTO r : results) {
            String status = r.getCheckInStatus();
            model.addRow(new Object[]{r.getRecordId(), r.getTicketId(), status,
                CheckInContext.explain(r.getRejectionReason()),
                CheckInContext.when(r.getCheckInTime()), CheckInContext.when(r.getReconciledAt())});
        }
        lblSyncResultCount.setText(results.size() + (results.size() == 1 ? " result" : " results") + " this session");
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnDownloadCache;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnSynchronize;
    private javax.swing.JPanel cacheCard;
    private javax.swing.JPanel cacheFiller;
    private javax.swing.JComboBox<String> cmbEvent;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JLabel lblCacheContents;
    private javax.swing.JLabel lblCacheExpires;
    private javax.swing.JLabel lblCacheGenerated;
    private javax.swing.JLabel lblCacheNote;
    private javax.swing.JLabel lblCacheTitle;
    private javax.swing.JLabel lblDeviceId;
    private javax.swing.JLabel lblEventCaption;
    private javax.swing.JLabel lblLastSync;
    private javax.swing.JLabel lblPendingCount;
    private javax.swing.JLabel lblPendingTitle;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblSyncResultCount;
    private javax.swing.JLabel lblSyncResultsTitle;
    private javax.swing.JLabel lblSyncStatus;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pendingCard;
    private javax.swing.JPanel pendingHeader;
    private javax.swing.JScrollPane scrPendingRecords;
    private javax.swing.JScrollPane scrSyncResults;
    private javax.swing.JPanel syncActionsPanel;
    private javax.swing.JPanel syncResultsCard;
    private javax.swing.JPanel syncResultsCardHeader;
    private javax.swing.JTable tblPendingRecords;
    private javax.swing.JTable tblSyncResults;
    // End of variables declaration//GEN-END:variables
}
