package eventmangementsystem.gui;

import eventmangementsystem.rmi.dto.ScanRequestDTO;
import eventmangementsystem.rmi.dto.ScanResultDTO;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 * OnlineCheckInPanel (GUI 12 - Zeinab): scan or type a ticket QR code and
 * admit the attendee through the server.
 *
 * Remote Facade with DTO: the scan is packed into a ScanRequestDTO and sent
 * to CheckInRemoteFacade.processCheckIn(); the server runs the Template
 * Method OnlineCheckInProcess.executeCheckIn() (input, staff shift, ticket,
 * zone, record, audit log, suspicious activity) and returns a
 * ScanResultDTO. The panel never sees ticket or booking data directly.
 *
 * @author Zeinab
 */
public class OnlineCheckInPanel extends javax.swing.JPanel implements NavigationManager.Page {

    private MainFrame mainFrame;
    private List<String> eventIds = new ArrayList<>();
    private boolean filling;
    private JLabel[] steps;

    /** Creates the panel. No server call happens here. */
    public OnlineCheckInPanel() {
        initComponents();
        steps = new JLabel[]{lblStep1, lblStep2, lblStep3, lblStep4, lblStep5, lblStep6, lblStep7};
        UITheme.flatButtons(btnCheckIn, btnClear);
        UITheme.styleTable(tblSessionScans);
        tblSessionScans.getColumnModel().getColumn(4).setCellRenderer(UITheme.statusRenderer());
        resetResult();
        btnCheckIn.setEnabled(false);   // until the staff member's gates are known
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
        btnCheckIn = new javax.swing.JButton();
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
        sessionCard = new javax.swing.JPanel();
        sessionCardHeader = new javax.swing.JPanel();
        lblSessionTitle = new javax.swing.JLabel();
        lblSessionCount = new javax.swing.JLabel();
        scrSessionScans = new javax.swing.JScrollPane();
        tblSessionScans = new javax.swing.JTable();

        setBackground(new java.awt.Color(240, 240, 240));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 24, 28));
        setLayout(new java.awt.GridBagLayout());

        headerPanel.setBackground(new java.awt.Color(240, 240, 240));
        headerPanel.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("SansSerif", 1, 26)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(33, 76, 161));
        lblTitle.setText("Online Check-In");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        headerPanel.add(lblTitle, gridBagConstraints);

        lblSubtitle.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(100, 116, 139));
        lblSubtitle.setText("Validate a ticket on the server and admit the attendee");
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

        btnCheckIn.setBackground(new java.awt.Color(76, 175, 80));
        btnCheckIn.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnCheckIn.setForeground(new java.awt.Color(255, 255, 255));
        btnCheckIn.setText("Check in");
        btnCheckIn.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnCheckIn.setBorderPainted(false);
        btnCheckIn.setFocusPainted(false);
        btnCheckIn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCheckInActionPerformed(evt);
            }
        });
        scanActionsPanel.add(btnCheckIn);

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
        lblPatternNote.setText("<html>Sent as a ScanRequestDTO to CheckInRemoteFacade.processCheckIn(); the answer is a ScanResultDTO.</html>");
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
        lblResultTitle.setForeground(new java.awt.Color(162, 61, 181));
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

        sessionCard.setBackground(new java.awt.Color(255, 255, 255));
        sessionCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        sessionCard.setLayout(new java.awt.BorderLayout(0, 8));

        sessionCardHeader.setBackground(new java.awt.Color(255, 255, 255));
        sessionCardHeader.setLayout(new java.awt.BorderLayout());

        lblSessionTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblSessionTitle.setForeground(new java.awt.Color(162, 61, 181));
        lblSessionTitle.setText("Scans in this session");
        sessionCardHeader.add(lblSessionTitle, java.awt.BorderLayout.WEST);

        lblSessionCount.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblSessionCount.setForeground(new java.awt.Color(100, 116, 139));
        lblSessionCount.setText(" ");
        sessionCardHeader.add(lblSessionCount, java.awt.BorderLayout.EAST);

        sessionCard.add(sessionCardHeader, java.awt.BorderLayout.NORTH);

        scrSessionScans.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrSessionScans.setPreferredSize(new java.awt.Dimension(800, 130));
        tblSessionScans.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblSessionScans.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Time", "Ticket", "Gate", "Zone", "Outcome", "Reason"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblSessionScans.setFillsViewportHeight(true);
        tblSessionScans.setRowHeight(32);
        scrSessionScans.setViewportView(tblSessionScans);
        sessionCard.add(scrSessionScans, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 0.8;
        gridBagConstraints.insets = new java.awt.Insets(16, 0, 0, 0);
        add(sessionCard, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbEventActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbEventActionPerformed
        if (filling || cmbEvent.getSelectedIndex() < 0) {
            return;
        }
        CheckInContext.get().setSelectedEventId(eventIds.get(cmbEvent.getSelectedIndex()));
        fillGates();
    }//GEN-LAST:event_cmbEventActionPerformed

    private void txtQrPayloadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtQrPayloadActionPerformed
        checkIn();   // most QR scanners type the code and press Enter
    }//GEN-LAST:event_txtQrPayloadActionPerformed

    private void btnCheckInActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCheckInActionPerformed
        checkIn();
    }//GEN-LAST:event_btnCheckInActionPerformed

    private void btnClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearActionPerformed
        txtQrPayload.setText("");
        txtZoneId.setText("");
        resetResult();
        txtQrPayload.requestFocusInWindow();
    }//GEN-LAST:event_btnClearActionPerformed

    // =====================================================
    // NavigationManager.Page
    // =====================================================

    @Override
    public void pageShown() {
        String sid = SessionContext.get().getSessionId();
        EventifyWorker.run(this, () -> SessionContext.get().checkIn().getStaffAssignments(sid), rows -> {
            CheckInContext.get().setAssignments(rows);
            fillEvents();
            txtQrPayload.requestFocusInWindow();
        }, error -> mainFrame.showError(null, error));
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
        ((DefaultTableModel) tblSessionScans.getModel()).setRowCount(0);
        lblSessionCount.setText(" ");
        resetResult();
    }

    // =====================================================
    // Event and gate lists
    // =====================================================

    private void fillEvents() {
        CheckInContext ctx = CheckInContext.get();
        eventIds = ctx.eventIds();
        filling = true;
        ctx.fillEventCombo(cmbEvent, eventIds);
        filling = false;
        fillGates();
    }

    private void fillGates() {
        CheckInContext ctx = CheckInContext.get();
        String eventId = ctx.getSelectedEventId();
        javax.swing.DefaultComboBoxModel<String> model = new javax.swing.DefaultComboBoxModel<>();
        for (String gate : ctx.gatesFor(eventId)) {
            model.addElement(gate);
        }
        cmbGate.setModel(model);
        String zones = ctx.zonesFor(eventId);
        lblZoneHint.setText(eventId == null ? "You are not assigned to any event yet."
                : model.getSize() == 0 ? "You have no accepted shift with a gate at this event."
                : "Zones: " + (zones == null ? "" : zones));
        btnCheckIn.setEnabled(model.getSize() > 0);
    }

    // =====================================================
    // Check-in (Remote Facade + DTO)
    // =====================================================

    private void checkIn() {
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
        ScanRequestDTO request = new ScanRequestDTO();
        request.setRequestId(UUID.randomUUID().toString());
        request.setSessionId(s.getSessionId());
        request.setStaffId(s.getUserId());
        request.setEventId(eventId);
        request.setGateId(gate.toString());
        String zone = txtZoneId.getText().trim();
        request.setZoneId(zone.isEmpty() ? null : zone);
        request.setQrPayload(qr);
        request.setScanTime(Instant.now());

        EventifyWorker.run(this, () -> s.checkIn().processCheckIn(request), result -> {
            showResult(request, result);
            txtQrPayload.setText("");
            txtQrPayload.requestFocusInWindow();
        }, error -> mainFrame.showError(null, error), btnCheckIn, txtQrPayload);
    }

    private void showResult(ScanRequestDTO request, ScanResultDTO r) {
        String reason = r.getRejectionReason();
        boolean admitted = r.isValid() && "CONFIRMED".equals(r.getCheckInStatus());
        if (admitted) {
            CheckInContext.showOutcome(lblResultStatus, "ADMITTED", UITheme.SUCCESS);
        } else {
            CheckInContext.showOutcome(lblResultStatus, "REJECTED", UITheme.DANGER);
        }
        lblResultTicket.setText("Ticket: " + (r.getTicketId() == null ? "(not identified)" : r.getTicketId()));
        lblResultReason.setText(admitted ? "Entry recorded on the server."
                : CheckInContext.reasonHtml(reason));
        lblResultTime.setText((r.getCheckInTime() != null
                ? "Recorded " + CheckInContext.when(r.getCheckInTime())
                : "Scanned " + CheckInContext.when(request.getScanTime())) + "   Gate " + request.getGateId());
        CheckInContext.showSteps(steps, admitted, reason);

        DefaultTableModel model = (DefaultTableModel) tblSessionScans.getModel();
        model.insertRow(0, new Object[]{
            CheckInContext.when(request.getScanTime()),
            r.getTicketId() == null ? "-" : r.getTicketId(),
            request.getGateId(),
            request.getZoneId() == null ? "General" : request.getZoneId(),
            admitted ? "ACCEPTED" : "REJECTED",
            admitted ? "" : CheckInContext.explain(reason)});
        lblSessionCount.setText(model.getRowCount() + " scans");
    }

    private void resetResult() {
        CheckInContext.resetOutcome(lblResultStatus);
        lblResultTicket.setText(" ");
        lblResultReason.setText(" ");
        lblResultTime.setText(" ");
        CheckInContext.showSteps(steps, null, null);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCheckIn;
    private javax.swing.JButton btnClear;
    private javax.swing.JComboBox<String> cmbEvent;
    private javax.swing.JComboBox<String> cmbGate;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JLabel lblEventCaption;
    private javax.swing.JLabel lblGateCaption;
    private javax.swing.JLabel lblPatternNote;
    private javax.swing.JLabel lblQrCaption;
    private javax.swing.JLabel lblResultReason;
    private javax.swing.JLabel lblResultStatus;
    private javax.swing.JLabel lblResultTicket;
    private javax.swing.JLabel lblResultTime;
    private javax.swing.JLabel lblResultTitle;
    private javax.swing.JLabel lblScanTitle;
    private javax.swing.JLabel lblSessionCount;
    private javax.swing.JLabel lblSessionTitle;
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
    private javax.swing.JPanel resultCard;
    private javax.swing.JPanel resultFiller;
    private javax.swing.JPanel scanActionsPanel;
    private javax.swing.JPanel scanCard;
    private javax.swing.JPanel scanFiller;
    private javax.swing.JScrollPane scrSessionScans;
    private javax.swing.JSeparator sepSteps;
    private javax.swing.JPanel sessionCard;
    private javax.swing.JPanel sessionCardHeader;
    private javax.swing.JTable tblSessionScans;
    private javax.swing.JTextField txtQrPayload;
    private javax.swing.JTextField txtZoneId;
    // End of variables declaration//GEN-END:variables
}
