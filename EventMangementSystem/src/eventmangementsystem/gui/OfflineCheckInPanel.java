package eventmangementsystem.gui;

import eventmangementsystem.checkin.OfflineSyncManager;
import eventmangementsystem.rmi.dto.CachedStaffAssignmentDTO;
import eventmangementsystem.util.KeyValuePair;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 * OfflineCheckInPanel (GUI 14 - Zeinab): validate tickets when the server
 * cannot be reached, using the validation cache downloaded earlier.
 *
 * Each scan runs OfflineCheckInProcess.executeCheckIn(), the offline
 * version of the Template Method: the same steps as online, but the ticket,
 * shift and zone checks use this device's cache (ticket hashes only). An
 * accepted scan is PROVISIONAL and is stored on this device until the
 * Synchronization page sends it to the server.
 *
 * No server call is needed to scan.
 *
 * @author Zeinab
 */
public class OfflineCheckInPanel extends javax.swing.JPanel implements NavigationManager.Page {

    private MainFrame mainFrame;
    private List<String> eventIds = new ArrayList<>();
    private boolean filling;
    private JLabel[] steps;

    /** Creates the panel. No server call happens here. */
    public OfflineCheckInPanel() {
        initComponents();
        steps = new JLabel[]{lblStep1, lblStep2, lblStep3, lblStep4, lblStep5, lblStep6, lblStep7};
        UITheme.flatButtons(btnValidateOffline, btnClear, btnGoToSync);
        UITheme.styleTable(tblOfflineScans);
        tblOfflineScans.getColumnModel().getColumn(4).setCellRenderer(UITheme.statusRenderer());
        resetResult();
        btnValidateOffline.setEnabled(false);   // until this device's cache has been read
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
        lblCacheStatus = new javax.swing.JLabel();
        btnGoToSync = new javax.swing.JButton();
        lblCacheDetails = new javax.swing.JLabel();
        scanCard = new javax.swing.JPanel();
        lblScanTitle = new javax.swing.JLabel();
        lblEventCaption = new javax.swing.JLabel();
        cmbEvent = new javax.swing.JComboBox<>();
        lblGateCaption = new javax.swing.JLabel();
        cmbGate = new javax.swing.JComboBox<>();
        lblZoneCaption = new javax.swing.JLabel();
        txtZoneId = new javax.swing.JTextField();
        lblZoneHint = new javax.swing.JLabel();
        lblQrCaption = new javax.swing.JLabel();
        txtQrPayload = new javax.swing.JTextField();
        scanActionsPanel = new javax.swing.JPanel();
        btnValidateOffline = new javax.swing.JButton();
        btnClear = new javax.swing.JButton();
        lblPatternNote = new javax.swing.JLabel();
        scanFiller = new javax.swing.JPanel();
        resultCard = new javax.swing.JPanel();
        lblResultTitle = new javax.swing.JLabel();
        lblResultStatus = new javax.swing.JLabel();
        lblResultTicket = new javax.swing.JLabel();
        lblResultReason = new javax.swing.JLabel();
        lblResultTime = new javax.swing.JLabel();
        sepSteps = new javax.swing.JSeparator();
        lblStepsTitle = new javax.swing.JLabel();
        lblStep1 = new javax.swing.JLabel();
        lblStep2 = new javax.swing.JLabel();
        lblStep3 = new javax.swing.JLabel();
        lblStep4 = new javax.swing.JLabel();
        lblStep5 = new javax.swing.JLabel();
        lblStep6 = new javax.swing.JLabel();
        lblStep7 = new javax.swing.JLabel();
        resultFiller = new javax.swing.JPanel();
        offlineScansCard = new javax.swing.JPanel();
        offlineScansCardHeader = new javax.swing.JPanel();
        lblOfflineScansTitle = new javax.swing.JLabel();
        lblPendingCount = new javax.swing.JLabel();
        scrOfflineScans = new javax.swing.JScrollPane();
        tblOfflineScans = new javax.swing.JTable();

        setBackground(new java.awt.Color(240, 240, 240));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 24, 28));
        setLayout(new java.awt.GridBagLayout());

        headerPanel.setBackground(new java.awt.Color(240, 240, 240));
        headerPanel.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("SansSerif", 1, 26)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(33, 76, 161));
        lblTitle.setText("Offline Check-In");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        headerPanel.add(lblTitle, gridBagConstraints);

        lblSubtitle.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(100, 116, 139));
        lblSubtitle.setText("Validate tickets on this device with the downloaded ticket data");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 0, 0);
        headerPanel.add(lblSubtitle, gridBagConstraints);

        lblCacheStatus.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        lblCacheStatus.setForeground(new java.awt.Color(100, 116, 139));
        lblCacheStatus.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 12);
        headerPanel.add(lblCacheStatus, gridBagConstraints);

        btnGoToSync.setBackground(new java.awt.Color(255, 255, 255));
        btnGoToSync.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnGoToSync.setForeground(new java.awt.Color(33, 76, 161));
        btnGoToSync.setText("Synchronization");
        btnGoToSync.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 15, 8, 15)));
        btnGoToSync.setBorderPainted(true);
        btnGoToSync.setFocusPainted(false);
        btnGoToSync.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnGoToSyncActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        headerPanel.add(btnGoToSync, gridBagConstraints);

        lblCacheDetails.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblCacheDetails.setForeground(new java.awt.Color(100, 116, 139));
        lblCacheDetails.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.insets = new java.awt.Insets(2, 0, 0, 12);
        headerPanel.add(lblCacheDetails, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        add(headerPanel, gridBagConstraints);

        scanCard.setBackground(new java.awt.Color(255, 255, 255));
        scanCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        scanCard.setLayout(new java.awt.GridBagLayout());

        lblScanTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblScanTitle.setForeground(new java.awt.Color(162, 61, 181));
        lblScanTitle.setText("Scan a ticket");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        scanCard.add(lblScanTitle, gridBagConstraints);

        lblEventCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblEventCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblEventCaption.setText("Event");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        scanCard.add(lblEventCaption, gridBagConstraints);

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
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        scanCard.add(cmbEvent, gridBagConstraints);

        lblGateCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblGateCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblGateCaption.setText("Gate (from your accepted shifts)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        scanCard.add(lblGateCaption, gridBagConstraints);

        cmbGate.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        scanCard.add(cmbGate, gridBagConstraints);

        lblZoneCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblZoneCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblZoneCaption.setText("Zone ID (leave empty for general admission)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        scanCard.add(lblZoneCaption, gridBagConstraints);

        txtZoneId.setColumns(18);
        txtZoneId.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtZoneId.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        scanCard.add(txtZoneId, gridBagConstraints);

        lblZoneHint.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblZoneHint.setForeground(new java.awt.Color(100, 116, 139));
        lblZoneHint.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        scanCard.add(lblZoneHint, gridBagConstraints);

        lblQrCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblQrCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblQrCaption.setText("Ticket QR code (scan or paste the ticket code)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        scanCard.add(lblQrCaption, gridBagConstraints);

        txtQrPayload.setColumns(26);
        txtQrPayload.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtQrPayload.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtQrPayload.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtQrPayloadActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        scanCard.add(txtQrPayload, gridBagConstraints);

        scanActionsPanel.setBackground(new java.awt.Color(255, 255, 255));
        scanActionsPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));

        btnValidateOffline.setBackground(new java.awt.Color(240, 161, 43));
        btnValidateOffline.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnValidateOffline.setForeground(new java.awt.Color(255, 255, 255));
        btnValidateOffline.setText("Validate offline");
        btnValidateOffline.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnValidateOffline.setBorderPainted(false);
        btnValidateOffline.setFocusPainted(false);
        btnValidateOffline.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnValidateOfflineActionPerformed(evt);
            }
        });
        scanActionsPanel.add(btnValidateOffline);

        btnClear.setBackground(new java.awt.Color(158, 158, 158));
        btnClear.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnClear.setForeground(new java.awt.Color(255, 255, 255));
        btnClear.setText("Clear");
        btnClear.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnClear.setBorderPainted(false);
        btnClear.setFocusPainted(false);
        btnClear.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnClearActionPerformed(evt);
            }
        });
        scanActionsPanel.add(btnClear);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        scanCard.add(scanActionsPanel, gridBagConstraints);

        lblPatternNote.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblPatternNote.setForeground(new java.awt.Color(100, 116, 139));
        lblPatternNote.setText("<html>Runs OfflineCheckInProcess (Template Method) on this device. Accepted scans stay PROVISIONAL until the server confirms them.</html>");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(12, 0, 0, 0);
        scanCard.add(lblPatternNote, gridBagConstraints);

        scanFiller.setBackground(new java.awt.Color(255, 255, 255));
        scanFiller.setOpaque(false);
        scanFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        scanCard.add(scanFiller, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.55;
        gridBagConstraints.weighty = 0.2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 14);
        add(scanCard, gridBagConstraints);

        resultCard.setBackground(new java.awt.Color(255, 255, 255));
        resultCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        resultCard.setLayout(new java.awt.GridBagLayout());

        lblResultTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblResultTitle.setForeground(new java.awt.Color(240, 161, 43));
        lblResultTitle.setText("Result");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        resultCard.add(lblResultTitle, gridBagConstraints);

        lblResultStatus.setBackground(new java.awt.Color(247, 247, 247));
        lblResultStatus.setFont(new java.awt.Font("SansSerif", 1, 22)); // NOI18N
        lblResultStatus.setForeground(new java.awt.Color(100, 116, 139));
        lblResultStatus.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblResultStatus.setText("Waiting for a scan");
        lblResultStatus.setOpaque(true);
        lblResultStatus.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(14, 10, 14, 10)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        resultCard.add(lblResultStatus, gridBagConstraints);

        lblResultTicket.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblResultTicket.setForeground(new java.awt.Color(51, 51, 51));
        lblResultTicket.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        resultCard.add(lblResultTicket, gridBagConstraints);

        lblResultReason.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblResultReason.setForeground(new java.awt.Color(51, 51, 51));
        lblResultReason.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        resultCard.add(lblResultReason, gridBagConstraints);

        lblResultTime.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblResultTime.setForeground(new java.awt.Color(100, 116, 139));
        lblResultTime.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        resultCard.add(lblResultTime, gridBagConstraints);

        sepSteps.setForeground(new java.awt.Color(210, 210, 210));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(12, 0, 10, 0);
        resultCard.add(sepSteps, gridBagConstraints);

        lblStepsTitle.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblStepsTitle.setForeground(new java.awt.Color(33, 76, 161));
        lblStepsTitle.setText("Template Method: TicketCheckInProcess.executeCheckIn()");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        resultCard.add(lblStepsTitle, gridBagConstraints);

        lblStep1.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblStep1.setForeground(new java.awt.Color(158, 158, 158));
        lblStep1.setText("1. validateScanInput()");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 8, 2, 0);
        resultCard.add(lblStep1, gridBagConstraints);

        lblStep2.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblStep2.setForeground(new java.awt.Color(158, 158, 158));
        lblStep2.setText("2. verifyStaffAccess()");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 8, 2, 0);
        resultCard.add(lblStep2, gridBagConstraints);

        lblStep3.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblStep3.setForeground(new java.awt.Color(158, 158, 158));
        lblStep3.setText("3. validateTicket()");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 8, 2, 0);
        resultCard.add(lblStep3, gridBagConstraints);

        lblStep4.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblStep4.setForeground(new java.awt.Color(158, 158, 158));
        lblStep4.setText("4. validateZoneAccess()");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 8, 2, 0);
        resultCard.add(lblStep4, gridBagConstraints);

        lblStep5.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblStep5.setForeground(new java.awt.Color(158, 158, 158));
        lblStep5.setText("5. recordCheckIn()");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 8, 2, 0);
        resultCard.add(lblStep5, gridBagConstraints);

        lblStep6.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblStep6.setForeground(new java.awt.Color(158, 158, 158));
        lblStep6.setText("6. logScanAttempt()");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 8, 2, 0);
        resultCard.add(lblStep6, gridBagConstraints);

        lblStep7.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblStep7.setForeground(new java.awt.Color(158, 158, 158));
        lblStep7.setText("7. evaluateSuspiciousActivity()");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 8, 2, 0);
        resultCard.add(lblStep7, gridBagConstraints);

        resultFiller.setBackground(new java.awt.Color(255, 255, 255));
        resultFiller.setOpaque(false);
        resultFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 14;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        resultCard.add(resultFiller, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.45;
        gridBagConstraints.weighty = 0.2;
        add(resultCard, gridBagConstraints);

        offlineScansCard.setBackground(new java.awt.Color(255, 255, 255));
        offlineScansCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        offlineScansCard.setLayout(new java.awt.BorderLayout(0, 8));

        offlineScansCardHeader.setBackground(new java.awt.Color(255, 255, 255));
        offlineScansCardHeader.setLayout(new java.awt.BorderLayout());

        lblOfflineScansTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblOfflineScansTitle.setForeground(new java.awt.Color(240, 161, 43));
        lblOfflineScansTitle.setText("Offline scans on this device");
        offlineScansCardHeader.add(lblOfflineScansTitle, java.awt.BorderLayout.WEST);

        lblPendingCount.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblPendingCount.setForeground(new java.awt.Color(100, 116, 139));
        lblPendingCount.setText(" ");
        offlineScansCardHeader.add(lblPendingCount, java.awt.BorderLayout.EAST);

        offlineScansCard.add(offlineScansCardHeader, java.awt.BorderLayout.NORTH);

        scrOfflineScans.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrOfflineScans.setPreferredSize(new java.awt.Dimension(800, 130));
        tblOfflineScans.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblOfflineScans.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Scan time", "Ticket", "Gate", "Zone", "Local outcome", "Reason", "Record ID"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblOfflineScans.setFillsViewportHeight(true);
        tblOfflineScans.setRowHeight(32);
        scrOfflineScans.setViewportView(tblOfflineScans);
        offlineScansCard.add(scrOfflineScans, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 0.8;
        gridBagConstraints.insets = new java.awt.Insets(16, 0, 0, 0);
        add(offlineScansCard, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbEventActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbEventActionPerformed
        if (filling || cmbEvent.getSelectedIndex() < 0) {
            return;
        }
        CheckInContext.get().setSelectedEventId(eventIds.get(cmbEvent.getSelectedIndex()));
        loadCacheState();
    }//GEN-LAST:event_cmbEventActionPerformed

    private void txtQrPayloadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtQrPayloadActionPerformed
        validateOffline();
    }//GEN-LAST:event_txtQrPayloadActionPerformed

    private void btnValidateOfflineActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnValidateOfflineActionPerformed
        validateOffline();
    }//GEN-LAST:event_btnValidateOfflineActionPerformed

    private void btnClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearActionPerformed
        txtQrPayload.setText("");
        txtZoneId.setText("");
        resetResult();
        txtQrPayload.requestFocusInWindow();
    }//GEN-LAST:event_btnClearActionPerformed

    private void btnGoToSyncActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGoToSyncActionPerformed
        mainFrame.openPage(NavigationManager.OFFLINE_SYNC);
    }//GEN-LAST:event_btnGoToSyncActionPerformed

    // =====================================================
    // NavigationManager.Page
    // =====================================================

    @Override
    public void pageShown() {
        btnValidateOffline.setEnabled(false);
        CheckInContext ctx = CheckInContext.get();
        if (!ctx.eventIds().isEmpty()) {
            fillEvents();
            return;
        }
        // Try once to read the assignments; offline this simply fails
        String sid = SessionContext.get().getSessionId();
        EventifyWorker.run(this, () -> SessionContext.get().checkIn().getStaffAssignments(sid), rows -> {
            ctx.setAssignments(rows);
            fillEvents();
        }, error -> {
            fillEvents();
            lblCacheDetails.setText("Server not reachable: " + SessionContext.describe(error));
        });
    }

    @Override
    public void clearSessionData() {
        eventIds = new ArrayList<>();
        filling = true;
        cmbEvent.removeAllItems();
        cmbGate.removeAllItems();
        filling = false;
        txtQrPayload.setText("");
        txtZoneId.setText("");
        ((DefaultTableModel) tblOfflineScans.getModel()).setRowCount(0);
        lblPendingCount.setText(" ");
        lblCacheStatus.setText(" ");
        lblCacheDetails.setText(" ");
        resetResult();
    }

    // =====================================================
    // Cache state (this device's local store)
    // =====================================================

    private void fillEvents() {
        CheckInContext ctx = CheckInContext.get();
        eventIds = ctx.eventIds();
        filling = true;
        ctx.fillEventCombo(cmbEvent, eventIds);
        filling = false;
        showOfflineScans();
        loadCacheState();
    }

    /** Reads this device's cache for the selected event (no server call). */
    private void loadCacheState() {
        String eventId = CheckInContext.get().getSelectedEventId();
        String staffId = SessionContext.get().getUserId();
        if (eventId == null) {
            lblCacheStatus.setText("No event");
            lblCacheStatus.setForeground(UITheme.TEXT_MUTED);
            lblCacheDetails.setText("You are not assigned to any event yet.");
            cmbGate.setModel(new javax.swing.DefaultComboBoxModel<>());
            btnValidateOffline.setEnabled(false);
            return;
        }
        EventifyWorker.run(this, () -> {
            OfflineSyncManager m = CheckInContext.get().offlineManager();
            Object[] state = new Object[4];
            state[0] = m.isCacheFresh(eventId);
            state[1] = m.getCacheExpiresAt(eventId);
            Set<String> gates = new LinkedHashSet<>();
            for (CachedStaffAssignmentDTO a : m.getCachedStaffAssignments(eventId, staffId)) {
                gates.add(a.getGateId());
            }
            state[2] = new ArrayList<>(gates);
            state[3] = m.getPendingOfflineScans().size();
            return state;
        }, state -> {
            boolean fresh = (Boolean) state[0];
            @SuppressWarnings("unchecked")
            List<String> gates = (List<String>) state[2];
            javax.swing.DefaultComboBoxModel<String> model = new javax.swing.DefaultComboBoxModel<>();
            for (String g : gates) {
                model.addElement(g);
            }
            cmbGate.setModel(model);
            lblCacheStatus.setText(fresh ? "Ticket data ready" : "No fresh ticket data");
            lblCacheStatus.setForeground(fresh ? UITheme.SUCCESS : UITheme.DANGER);
            lblCacheDetails.setText(fresh ? "Valid until " + CheckInContext.when((Instant) state[1])
                    : "Download it on the Synchronization page while online.");
            lblZoneHint.setText(fresh && gates.isEmpty() ? "The cache has no shift with a gate for you."
                    : "Zones: " + CheckInContext.get().zonesFor(eventId));
            lblPendingCount.setText(state[3] + " waiting to synchronize");
            btnValidateOffline.setEnabled(fresh && !gates.isEmpty());
        }, error -> {
            lblCacheStatus.setText("Device store unavailable");
            lblCacheStatus.setForeground(UITheme.DANGER);
            lblCacheDetails.setText(SessionContext.describe(error));
            btnValidateOffline.setEnabled(false);
        });
    }

    // =====================================================
    // Offline validation (Template Method on this device)
    // =====================================================

    private void validateOffline() {
        String qr = txtQrPayload.getText().trim();
        String eventId = CheckInContext.get().getSelectedEventId();
        Object gate = cmbGate.getSelectedItem();
        if (eventId == null || gate == null) {
            JOptionPane.showMessageDialog(this, "Choose an event and a gate first.");
            return;
        }
        if (qr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Scan or type the ticket QR code first.");
            txtQrPayload.requestFocusInWindow();
            return;
        }
        SessionContext s = SessionContext.get();
        String zone = txtZoneId.getText().trim();
        ArrayList<KeyValuePair<String, String>> scan = new ArrayList<>();
        scan.add(new KeyValuePair<>("requestId", UUID.randomUUID().toString()));
        scan.add(new KeyValuePair<>("sessionId", s.getSessionId()));
        scan.add(new KeyValuePair<>("staffId", s.getUserId()));
        scan.add(new KeyValuePair<>("eventId", eventId));
        scan.add(new KeyValuePair<>("gateId", gate.toString()));
        if (!zone.isEmpty()) {
            scan.add(new KeyValuePair<>("zoneId", zone));
        }
        scan.add(new KeyValuePair<>("qrPayload", qr));
        scan.add(new KeyValuePair<>("scanTime", Instant.now().toString()));
        scan.add(new KeyValuePair<>("deviceSequence",
                Integer.toString(CheckInContext.get().nextDeviceSequence())));
        scan.add(new KeyValuePair<>("checkInMode", "OFFLINE"));

        EventifyWorker.run(this, () -> CheckInContext.get().offlineProcess().executeCheckIn(scan), out -> {
            showResult(gate.toString(), zone, out);
            txtQrPayload.setText("");
            txtQrPayload.requestFocusInWindow();
            loadCacheState();
        }, error -> JOptionPane.showMessageDialog(this, SessionContext.describe(error),
                "Offline check-in", JOptionPane.WARNING_MESSAGE), btnValidateOffline, txtQrPayload);
    }

    private void showResult(String gate, String zone, ArrayList<KeyValuePair<String, String>> out) {
        boolean valid = "true".equals(SessionContext.value(out, "valid"));
        String reason = SessionContext.value(out, "rejectionReason");
        String ticketId = SessionContext.value(out, "ticketId");
        if (valid) {
            CheckInContext.showOutcome(lblResultStatus, "PROVISIONALLY ADMITTED", UITheme.WARNING);
        } else {
            CheckInContext.showOutcome(lblResultStatus, "REJECTED", UITheme.DANGER);
        }
        lblResultTicket.setText("Ticket: " + (ticketId == null ? "(not identified)" : ticketId));
        lblResultReason.setText(valid ? "Stored on this device. The server confirms it at the next synchronization."
                : CheckInContext.reasonHtml(reason));
        lblResultTime.setText("Scanned " + CheckInContext.when(SessionContext.value(out, "scanTime"))
                + "   Gate " + gate);
        CheckInContext.showSteps(steps, valid, reason);

        CheckInContext.get().addOfflineResult(new Object[]{
            CheckInContext.when(SessionContext.value(out, "scanTime")),
            ticketId == null ? "-" : ticketId,
            gate,
            zone.isEmpty() ? "General" : zone,
            valid ? "PROVISIONAL" : "REJECTED",
            valid ? "" : CheckInContext.explain(reason),
            valid ? SessionContext.value(out, "recordId") : ""});
        showOfflineScans();
    }

    private void showOfflineScans() {
        DefaultTableModel model = (DefaultTableModel) tblOfflineScans.getModel();
        model.setRowCount(0);
        for (Object[] row : CheckInContext.get().getOfflineResults()) {
            model.addRow(row);
        }
    }

    private void resetResult() {
        CheckInContext.resetOutcome(lblResultStatus);
        lblResultTicket.setText(" ");
        lblResultReason.setText(" ");
        lblResultTime.setText(" ");
        CheckInContext.showSteps(steps, null, null);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnGoToSync;
    private javax.swing.JButton btnValidateOffline;
    private javax.swing.JComboBox<String> cmbEvent;
    private javax.swing.JComboBox<String> cmbGate;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JLabel lblCacheDetails;
    private javax.swing.JLabel lblCacheStatus;
    private javax.swing.JLabel lblEventCaption;
    private javax.swing.JLabel lblGateCaption;
    private javax.swing.JLabel lblOfflineScansTitle;
    private javax.swing.JLabel lblPatternNote;
    private javax.swing.JLabel lblPendingCount;
    private javax.swing.JLabel lblQrCaption;
    private javax.swing.JLabel lblResultReason;
    private javax.swing.JLabel lblResultStatus;
    private javax.swing.JLabel lblResultTicket;
    private javax.swing.JLabel lblResultTime;
    private javax.swing.JLabel lblResultTitle;
    private javax.swing.JLabel lblScanTitle;
    private javax.swing.JLabel lblStep1;
    private javax.swing.JLabel lblStep2;
    private javax.swing.JLabel lblStep3;
    private javax.swing.JLabel lblStep4;
    private javax.swing.JLabel lblStep5;
    private javax.swing.JLabel lblStep6;
    private javax.swing.JLabel lblStep7;
    private javax.swing.JLabel lblStepsTitle;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblZoneCaption;
    private javax.swing.JLabel lblZoneHint;
    private javax.swing.JPanel offlineScansCard;
    private javax.swing.JPanel offlineScansCardHeader;
    private javax.swing.JPanel resultCard;
    private javax.swing.JPanel resultFiller;
    private javax.swing.JPanel scanActionsPanel;
    private javax.swing.JPanel scanCard;
    private javax.swing.JPanel scanFiller;
    private javax.swing.JScrollPane scrOfflineScans;
    private javax.swing.JSeparator sepSteps;
    private javax.swing.JTable tblOfflineScans;
    private javax.swing.JTextField txtQrPayload;
    private javax.swing.JTextField txtZoneId;
    // End of variables declaration//GEN-END:variables
}
