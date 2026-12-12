package eventmangementsystem.gui;

import eventmangementsystem.util.KeyValuePair;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 * AuditInvestigationPanel (GUI 7 - Nany): audit records and the results of
 * the Chain of Responsibility (SuspiciousActivityDetector with
 * RejectedScanHandler -> DuplicateScanHandler -> HighFrequencyScanHandler).
 *
 * This panel only READS the findings the detector already stored in
 * "audit_logs" during real check-ins; refreshing never runs the detection
 * chain again and never creates findings. The only thing it writes is an
 * administrator's investigation note (a new linked audit record).
 *
 * @author Nany
 */
public class AuditInvestigationPanel extends javax.swing.JPanel implements NavigationManager.Page {

    private static final String ALL_CATEGORIES = "All categories";
    private static final String ALL_RULES = "All rules";

    private MainFrame mainFrame;
    private final ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>> auditRows = new ArrayList<>();
    private final ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>> findingRows = new ArrayList<>();
    private List<ArrayList<KeyValuePair<String, String>>> allFindings = new ArrayList<>();

    /** Creates the panel. No server call happens here. */
    public AuditInvestigationPanel() {
        initComponents();
        UITheme.flatButtons(btnApplyFilters, btnRefreshAudit, btnClearFilters, btnExportCSV, btnExportJSON,
                btnSearchTicket, btnRefreshSuspicious, btnViewTicketHistory, btnRecordFinding,
                btnClearInvestigation);
        UITheme.styleTable(tblAuditLogs);
        UITheme.styleTable(tblSuspiciousActivities);
        tblAuditLogs.getColumnModel().getColumn(8).setCellRenderer(UITheme.statusRenderer());
        spnStartDate.setEditor(new javax.swing.JSpinner.DateEditor(spnStartDate, "yyyy-MM-dd"));
        spnEndDate.setEditor(new javax.swing.JSpinner.DateEditor(spnEndDate, "yyyy-MM-dd"));
        tblAuditLogs.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showAuditDetails();
            }
        });
        tblSuspiciousActivities.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showFindingDetails();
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
        tabAudit = new javax.swing.JTabbedPane();
        auditLogsPanel = new javax.swing.JPanel();
        auditFiltersCard = new javax.swing.JPanel();
        lblCategoryCaption = new javax.swing.JLabel();
        lblUserIdCaption = new javax.swing.JLabel();
        lblSearchCaption = new javax.swing.JLabel();
        lblStartDateCaption = new javax.swing.JLabel();
        lblEndDateCaption = new javax.swing.JLabel();
        cmbAuditCategory = new javax.swing.JComboBox<>();
        txtUserId = new javax.swing.JTextField();
        txtSearchAudit = new javax.swing.JTextField();
        spnStartDate = new javax.swing.JSpinner(new javax.swing.SpinnerDateModel());
        spnEndDate = new javax.swing.JSpinner(new javax.swing.SpinnerDateModel());
        auditFilterActionsPanel = new javax.swing.JPanel();
        chkDateFilter = new javax.swing.JCheckBox();
        btnApplyFilters = new javax.swing.JButton();
        btnClearFilters = new javax.swing.JButton();
        btnRefreshAudit = new javax.swing.JButton();
        auditLowerPanel = new javax.swing.JPanel();
        auditTableCard = new javax.swing.JPanel();
        auditTableHeader = new javax.swing.JPanel();
        lblAuditTitle = new javax.swing.JLabel();
        lblAuditCount = new javax.swing.JLabel();
        scrAuditLogs = new javax.swing.JScrollPane();
        tblAuditLogs = new javax.swing.JTable();
        auditDetailsCard = new javax.swing.JPanel();
        lblAuditDetailsTitle = new javax.swing.JLabel();
        scrAuditDetails = new javax.swing.JScrollPane();
        txtAuditDetails = new javax.swing.JTextArea();
        exportPanel = new javax.swing.JPanel();
        lblExportNote = new javax.swing.JLabel();
        btnExportCSV = new javax.swing.JButton();
        btnExportJSON = new javax.swing.JButton();
        suspiciousActivityPanel = new javax.swing.JPanel();
        ruleSummaryPanel = new javax.swing.JPanel();
        repeatedCard = new javax.swing.JPanel();
        lblRepeatedRejections = new javax.swing.JLabel();
        lblRepeatedCaption = new javax.swing.JLabel();
        duplicateCard = new javax.swing.JPanel();
        lblDuplicateScans = new javax.swing.JLabel();
        lblDuplicateCaption = new javax.swing.JLabel();
        frequencyCard = new javax.swing.JPanel();
        lblHighFrequencyScans = new javax.swing.JLabel();
        lblFrequencyCaption = new javax.swing.JLabel();
        lblSuspiciousSummary = new javax.swing.JLabel();
        suspiciousFiltersCard = new javax.swing.JPanel();
        lblTicketIdCaption = new javax.swing.JLabel();
        lblEventIdCaption = new javax.swing.JLabel();
        lblStaffIdCaption = new javax.swing.JLabel();
        lblRuleCaption = new javax.swing.JLabel();
        txtTicketId = new javax.swing.JTextField();
        txtEventId = new javax.swing.JTextField();
        txtStaffId = new javax.swing.JTextField();
        cmbRuleFilter = new javax.swing.JComboBox<>();
        btnSearchTicket = new javax.swing.JButton();
        btnRefreshSuspicious = new javax.swing.JButton();
        suspiciousLowerPanel = new javax.swing.JPanel();
        findingsTableCard = new javax.swing.JPanel();
        lblFindingsTitle = new javax.swing.JLabel();
        scrSuspiciousActivities = new javax.swing.JScrollPane();
        tblSuspiciousActivities = new javax.swing.JTable();
        investigationCard = new javax.swing.JPanel();
        lblInvestigationTitle = new javax.swing.JLabel();
        scrSuspiciousDetails = new javax.swing.JScrollPane();
        txtSuspiciousDetails = new javax.swing.JTextArea();
        lblFindingCaption = new javax.swing.JLabel();
        scrInvestigationFinding = new javax.swing.JScrollPane();
        txtInvestigationFinding = new javax.swing.JTextArea();
        investigationActionsPanel = new javax.swing.JPanel();
        btnRecordFinding = new javax.swing.JButton();
        btnViewTicketHistory = new javax.swing.JButton();
        btnClearInvestigation = new javax.swing.JButton();

        setBackground(new java.awt.Color(240, 240, 240));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 24, 28));
        setLayout(new java.awt.BorderLayout());

        headerPanel.setBackground(new java.awt.Color(240, 240, 240));
        headerPanel.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("SansSerif", 1, 26)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(33, 76, 161));
        lblTitle.setText("Audit & Security");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        headerPanel.add(lblTitle, gridBagConstraints);

        lblSubtitle.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(100, 116, 139));
        lblSubtitle.setText("Monitor system activity and investigate suspicious scanning behaviour");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 12, 0);
        headerPanel.add(lblSubtitle, gridBagConstraints);

        add(headerPanel, java.awt.BorderLayout.NORTH);

        tabAudit.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N

        auditLogsPanel.setBackground(new java.awt.Color(240, 240, 240));
        auditLogsPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));
        auditLogsPanel.setLayout(new java.awt.GridBagLayout());

        auditFiltersCard.setBackground(new java.awt.Color(255, 255, 255));
        auditFiltersCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        auditFiltersCard.setLayout(new java.awt.GridBagLayout());

        lblCategoryCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblCategoryCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblCategoryCaption.setText("Category");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 10);
        auditFiltersCard.add(lblCategoryCaption, gridBagConstraints);

        lblUserIdCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblUserIdCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblUserIdCaption.setText("User ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 10);
        auditFiltersCard.add(lblUserIdCaption, gridBagConstraints);

        lblSearchCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblSearchCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblSearchCaption.setText("Search");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 10);
        auditFiltersCard.add(lblSearchCaption, gridBagConstraints);

        lblStartDateCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblStartDateCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblStartDateCaption.setText("Start date");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 10);
        auditFiltersCard.add(lblStartDateCaption, gridBagConstraints);

        lblEndDateCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblEndDateCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblEndDateCaption.setText("End date");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 10);
        auditFiltersCard.add(lblEndDateCaption, gridBagConstraints);

        cmbAuditCategory.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmbAuditCategory.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All categories" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        auditFiltersCard.add(cmbAuditCategory, gridBagConstraints);

        txtUserId.setColumns(12);
        txtUserId.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtUserId.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        auditFiltersCard.add(txtUserId, gridBagConstraints);

        txtSearchAudit.setColumns(16);
        txtSearchAudit.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtSearchAudit.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        auditFiltersCard.add(txtSearchAudit, gridBagConstraints);

        spnStartDate.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.ipadx = 30;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        auditFiltersCard.add(spnStartDate, gridBagConstraints);

        spnEndDate.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.ipadx = 30;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        auditFiltersCard.add(spnEndDate, gridBagConstraints);

        auditFilterActionsPanel.setBackground(new java.awt.Color(255, 255, 255));
        auditFilterActionsPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));

        chkDateFilter.setBackground(new java.awt.Color(255, 255, 255));
        chkDateFilter.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        chkDateFilter.setText("Use date range");
        auditFilterActionsPanel.add(chkDateFilter);

        btnApplyFilters.setBackground(new java.awt.Color(52, 152, 219));
        btnApplyFilters.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnApplyFilters.setForeground(new java.awt.Color(255, 255, 255));
        btnApplyFilters.setText("Apply filters");
        btnApplyFilters.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnApplyFilters.setBorderPainted(false);
        btnApplyFilters.setFocusPainted(false);
        btnApplyFilters.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnApplyFiltersActionPerformed(evt);
            }
        });
        auditFilterActionsPanel.add(btnApplyFilters);

        btnClearFilters.setBackground(new java.awt.Color(158, 158, 158));
        btnClearFilters.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnClearFilters.setForeground(new java.awt.Color(255, 255, 255));
        btnClearFilters.setText("Clear filters");
        btnClearFilters.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnClearFilters.setBorderPainted(false);
        btnClearFilters.setFocusPainted(false);
        btnClearFilters.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnClearFiltersActionPerformed(evt);
            }
        });
        auditFilterActionsPanel.add(btnClearFilters);

        btnRefreshAudit.setBackground(new java.awt.Color(255, 255, 255));
        btnRefreshAudit.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRefreshAudit.setForeground(new java.awt.Color(33, 76, 161));
        btnRefreshAudit.setText("Refresh");
        btnRefreshAudit.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 15, 8, 15)));
        btnRefreshAudit.setBorderPainted(true);
        btnRefreshAudit.setFocusPainted(false);
        btnRefreshAudit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRefreshAuditActionPerformed(evt);
            }
        });
        auditFilterActionsPanel.add(btnRefreshAudit);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 0, 0, 0);
        auditFiltersCard.add(auditFilterActionsPanel, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        auditLogsPanel.add(auditFiltersCard, gridBagConstraints);

        auditLowerPanel.setBackground(new java.awt.Color(240, 240, 240));
        auditLowerPanel.setLayout(new java.awt.GridBagLayout());

        auditTableCard.setBackground(new java.awt.Color(255, 255, 255));
        auditTableCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        auditTableCard.setLayout(new java.awt.BorderLayout(0, 8));

        auditTableHeader.setBackground(new java.awt.Color(255, 255, 255));
        auditTableHeader.setLayout(new java.awt.BorderLayout());

        lblAuditTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblAuditTitle.setForeground(new java.awt.Color(162, 61, 181));
        lblAuditTitle.setText("Audit records");
        auditTableHeader.add(lblAuditTitle, java.awt.BorderLayout.WEST);

        lblAuditCount.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblAuditCount.setForeground(new java.awt.Color(100, 116, 139));
        lblAuditCount.setText(" ");
        auditTableHeader.add(lblAuditCount, java.awt.BorderLayout.EAST);

        auditTableCard.add(auditTableHeader, java.awt.BorderLayout.NORTH);

        scrAuditLogs.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrAuditLogs.setPreferredSize(new java.awt.Dimension(620, 300));
        tblAuditLogs.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblAuditLogs.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Entry ID", "Timestamp", "Event type", "Category", "User ID", "Ticket ID", "Staff ID", "Event ID", "Status", "Reason"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblAuditLogs.setFillsViewportHeight(true);
        tblAuditLogs.setRowHeight(32);
        scrAuditLogs.setViewportView(tblAuditLogs);
        auditTableCard.add(scrAuditLogs, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.64;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 14);
        auditLowerPanel.add(auditTableCard, gridBagConstraints);

        auditDetailsCard.setBackground(new java.awt.Color(255, 255, 255));
        auditDetailsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        auditDetailsCard.setLayout(new java.awt.BorderLayout(0, 8));

        lblAuditDetailsTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblAuditDetailsTitle.setForeground(new java.awt.Color(217, 119, 119));
        lblAuditDetailsTitle.setText("Selected record");
        auditDetailsCard.add(lblAuditDetailsTitle, java.awt.BorderLayout.NORTH);

        scrAuditDetails.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        txtAuditDetails.setColumns(20);
        txtAuditDetails.setEditable(false);
        txtAuditDetails.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        txtAuditDetails.setLineWrap(true);
        txtAuditDetails.setRows(12);
        txtAuditDetails.setWrapStyleWord(true);
        scrAuditDetails.setViewportView(txtAuditDetails);
        auditDetailsCard.add(scrAuditDetails, java.awt.BorderLayout.CENTER);

        exportPanel.setBackground(new java.awt.Color(255, 255, 255));
        exportPanel.setLayout(new java.awt.GridBagLayout());

        lblExportNote.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblExportNote.setForeground(new java.awt.Color(100, 116, 139));
        lblExportNote.setText("Exports contain ALL authorized audit records, not only the filtered list.");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        exportPanel.add(lblExportNote, gridBagConstraints);

        btnExportCSV.setBackground(new java.awt.Color(76, 175, 80));
        btnExportCSV.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnExportCSV.setForeground(new java.awt.Color(255, 255, 255));
        btnExportCSV.setText("Export CSV");
        btnExportCSV.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnExportCSV.setBorderPainted(false);
        btnExportCSV.setFocusPainted(false);
        btnExportCSV.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnExportCSVActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 6);
        exportPanel.add(btnExportCSV, gridBagConstraints);

        btnExportJSON.setBackground(new java.awt.Color(76, 175, 80));
        btnExportJSON.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnExportJSON.setForeground(new java.awt.Color(255, 255, 255));
        btnExportJSON.setText("Export JSON");
        btnExportJSON.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnExportJSON.setBorderPainted(false);
        btnExportJSON.setFocusPainted(false);
        btnExportJSON.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnExportJSONActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        exportPanel.add(btnExportJSON, gridBagConstraints);

        auditDetailsCard.add(exportPanel, java.awt.BorderLayout.SOUTH);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.36;
        gridBagConstraints.weighty = 1.0;
        auditLowerPanel.add(auditDetailsCard, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(14, 0, 0, 0);
        auditLogsPanel.add(auditLowerPanel, gridBagConstraints);

        tabAudit.addTab("Audit Logs", auditLogsPanel);

        suspiciousActivityPanel.setBackground(new java.awt.Color(240, 240, 240));
        suspiciousActivityPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));
        suspiciousActivityPanel.setLayout(new java.awt.GridBagLayout());

        ruleSummaryPanel.setBackground(new java.awt.Color(240, 240, 240));
        ruleSummaryPanel.setLayout(new java.awt.GridLayout(1, 3, 14, 0));

        repeatedCard.setBackground(new java.awt.Color(255, 255, 255));
        repeatedCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(3, 0, 0, 0, new java.awt.Color(217, 119, 119)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        repeatedCard.setLayout(new java.awt.GridBagLayout());

        lblRepeatedRejections.setFont(new java.awt.Font("SansSerif", 1, 30)); // NOI18N
        lblRepeatedRejections.setForeground(new java.awt.Color(217, 119, 119));
        lblRepeatedRejections.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        repeatedCard.add(lblRepeatedRejections, gridBagConstraints);

        lblRepeatedCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblRepeatedCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblRepeatedCaption.setText("Repeated rejected scans");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        repeatedCard.add(lblRepeatedCaption, gridBagConstraints);

        ruleSummaryPanel.add(repeatedCard);

        duplicateCard.setBackground(new java.awt.Color(255, 255, 255));
        duplicateCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(3, 0, 0, 0, new java.awt.Color(162, 61, 181)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        duplicateCard.setLayout(new java.awt.GridBagLayout());

        lblDuplicateScans.setFont(new java.awt.Font("SansSerif", 1, 30)); // NOI18N
        lblDuplicateScans.setForeground(new java.awt.Color(162, 61, 181));
        lblDuplicateScans.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        duplicateCard.add(lblDuplicateScans, gridBagConstraints);

        lblDuplicateCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblDuplicateCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblDuplicateCaption.setText("Duplicate ticket scans");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        duplicateCard.add(lblDuplicateCaption, gridBagConstraints);

        ruleSummaryPanel.add(duplicateCard);

        frequencyCard.setBackground(new java.awt.Color(255, 255, 255));
        frequencyCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(3, 0, 0, 0, new java.awt.Color(240, 161, 43)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        frequencyCard.setLayout(new java.awt.GridBagLayout());

        lblHighFrequencyScans.setFont(new java.awt.Font("SansSerif", 1, 30)); // NOI18N
        lblHighFrequencyScans.setForeground(new java.awt.Color(240, 161, 43));
        lblHighFrequencyScans.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        frequencyCard.add(lblHighFrequencyScans, gridBagConstraints);

        lblFrequencyCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblFrequencyCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblFrequencyCaption.setText("Abnormal scanning frequency");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        frequencyCard.add(lblFrequencyCaption, gridBagConstraints);

        ruleSummaryPanel.add(frequencyCard);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        suspiciousActivityPanel.add(ruleSummaryPanel, gridBagConstraints);

        lblSuspiciousSummary.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblSuspiciousSummary.setForeground(new java.awt.Color(100, 116, 139));
        lblSuspiciousSummary.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(8, 0, 0, 0);
        suspiciousActivityPanel.add(lblSuspiciousSummary, gridBagConstraints);

        suspiciousFiltersCard.setBackground(new java.awt.Color(255, 255, 255));
        suspiciousFiltersCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        suspiciousFiltersCard.setLayout(new java.awt.GridBagLayout());

        lblTicketIdCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblTicketIdCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblTicketIdCaption.setText("Ticket ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 10);
        suspiciousFiltersCard.add(lblTicketIdCaption, gridBagConstraints);

        lblEventIdCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblEventIdCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblEventIdCaption.setText("Event ID (optional)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 10);
        suspiciousFiltersCard.add(lblEventIdCaption, gridBagConstraints);

        lblStaffIdCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblStaffIdCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblStaffIdCaption.setText("Staff ID (optional)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 10);
        suspiciousFiltersCard.add(lblStaffIdCaption, gridBagConstraints);

        lblRuleCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblRuleCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblRuleCaption.setText("Triggered rule");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 10);
        suspiciousFiltersCard.add(lblRuleCaption, gridBagConstraints);

        txtTicketId.setColumns(14);
        txtTicketId.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtTicketId.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 0.34;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        suspiciousFiltersCard.add(txtTicketId, gridBagConstraints);

        txtEventId.setColumns(12);
        txtEventId.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtEventId.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 0.33;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        suspiciousFiltersCard.add(txtEventId, gridBagConstraints);

        txtStaffId.setColumns(12);
        txtStaffId.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtStaffId.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 0.33;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        suspiciousFiltersCard.add(txtStaffId, gridBagConstraints);

        cmbRuleFilter.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmbRuleFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All rules", "REPEATED_REJECTION", "DUPLICATE_SCAN", "HIGH_FREQUENCY_SCAN" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        suspiciousFiltersCard.add(cmbRuleFilter, gridBagConstraints);

        btnSearchTicket.setBackground(new java.awt.Color(52, 152, 219));
        btnSearchTicket.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnSearchTicket.setForeground(new java.awt.Color(255, 255, 255));
        btnSearchTicket.setText("Search");
        btnSearchTicket.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnSearchTicket.setBorderPainted(false);
        btnSearchTicket.setFocusPainted(false);
        btnSearchTicket.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchTicketActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        suspiciousFiltersCard.add(btnSearchTicket, gridBagConstraints);

        btnRefreshSuspicious.setBackground(new java.awt.Color(255, 255, 255));
        btnRefreshSuspicious.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRefreshSuspicious.setForeground(new java.awt.Color(33, 76, 161));
        btnRefreshSuspicious.setText("Refresh");
        btnRefreshSuspicious.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 15, 8, 15)));
        btnRefreshSuspicious.setBorderPainted(true);
        btnRefreshSuspicious.setFocusPainted(false);
        btnRefreshSuspicious.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRefreshSuspiciousActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 5;
        gridBagConstraints.gridy = 1;
        suspiciousFiltersCard.add(btnRefreshSuspicious, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(12, 0, 0, 0);
        suspiciousActivityPanel.add(suspiciousFiltersCard, gridBagConstraints);

        suspiciousLowerPanel.setBackground(new java.awt.Color(240, 240, 240));
        suspiciousLowerPanel.setLayout(new java.awt.GridBagLayout());

        findingsTableCard.setBackground(new java.awt.Color(255, 255, 255));
        findingsTableCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        findingsTableCard.setLayout(new java.awt.BorderLayout(0, 8));

        lblFindingsTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblFindingsTitle.setForeground(new java.awt.Color(162, 61, 181));
        lblFindingsTitle.setText("Suspicious activity findings");
        findingsTableCard.add(lblFindingsTitle, java.awt.BorderLayout.NORTH);

        scrSuspiciousActivities.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrSuspiciousActivities.setPreferredSize(new java.awt.Dimension(560, 260));
        tblSuspiciousActivities.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblSuspiciousActivities.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Entry ID", "Scan ID", "Ticket ID", "Staff ID", "Event ID", "Rule", "Scan time", "Recorded"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblSuspiciousActivities.setFillsViewportHeight(true);
        tblSuspiciousActivities.setRowHeight(32);
        scrSuspiciousActivities.setViewportView(tblSuspiciousActivities);
        findingsTableCard.add(scrSuspiciousActivities, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.58;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 14);
        suspiciousLowerPanel.add(findingsTableCard, gridBagConstraints);

        investigationCard.setBackground(new java.awt.Color(255, 255, 255));
        investigationCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        investigationCard.setLayout(new java.awt.GridBagLayout());

        lblInvestigationTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblInvestigationTitle.setForeground(new java.awt.Color(162, 61, 181));
        lblInvestigationTitle.setText("Investigation details");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        investigationCard.add(lblInvestigationTitle, gridBagConstraints);

        scrSuspiciousDetails.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        txtSuspiciousDetails.setColumns(20);
        txtSuspiciousDetails.setEditable(false);
        txtSuspiciousDetails.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        txtSuspiciousDetails.setLineWrap(true);
        txtSuspiciousDetails.setRows(10);
        txtSuspiciousDetails.setWrapStyleWord(true);
        scrSuspiciousDetails.setViewportView(txtSuspiciousDetails);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 0.65;
        investigationCard.add(scrSuspiciousDetails, gridBagConstraints);

        lblFindingCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblFindingCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblFindingCaption.setText("Investigation finding");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 0, 4, 0);
        investigationCard.add(lblFindingCaption, gridBagConstraints);

        scrInvestigationFinding.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        txtInvestigationFinding.setColumns(20);
        txtInvestigationFinding.setEditable(true);
        txtInvestigationFinding.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        txtInvestigationFinding.setLineWrap(true);
        txtInvestigationFinding.setRows(3);
        txtInvestigationFinding.setWrapStyleWord(true);
        scrInvestigationFinding.setViewportView(txtInvestigationFinding);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 0.35;
        investigationCard.add(scrInvestigationFinding, gridBagConstraints);

        investigationActionsPanel.setBackground(new java.awt.Color(255, 255, 255));
        investigationActionsPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));

        btnRecordFinding.setBackground(new java.awt.Color(76, 175, 80));
        btnRecordFinding.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRecordFinding.setForeground(new java.awt.Color(255, 255, 255));
        btnRecordFinding.setText("Record finding");
        btnRecordFinding.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnRecordFinding.setBorderPainted(false);
        btnRecordFinding.setFocusPainted(false);
        btnRecordFinding.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRecordFindingActionPerformed(evt);
            }
        });
        investigationActionsPanel.add(btnRecordFinding);

        btnViewTicketHistory.setBackground(new java.awt.Color(162, 61, 181));
        btnViewTicketHistory.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnViewTicketHistory.setForeground(new java.awt.Color(255, 255, 255));
        btnViewTicketHistory.setText("View ticket history");
        btnViewTicketHistory.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnViewTicketHistory.setBorderPainted(false);
        btnViewTicketHistory.setFocusPainted(false);
        btnViewTicketHistory.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnViewTicketHistoryActionPerformed(evt);
            }
        });
        investigationActionsPanel.add(btnViewTicketHistory);

        btnClearInvestigation.setBackground(new java.awt.Color(158, 158, 158));
        btnClearInvestigation.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnClearInvestigation.setForeground(new java.awt.Color(255, 255, 255));
        btnClearInvestigation.setText("Clear");
        btnClearInvestigation.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnClearInvestigation.setBorderPainted(false);
        btnClearInvestigation.setFocusPainted(false);
        btnClearInvestigation.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnClearInvestigationActionPerformed(evt);
            }
        });
        investigationActionsPanel.add(btnClearInvestigation);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 0, 0, 0);
        investigationCard.add(investigationActionsPanel, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.42;
        gridBagConstraints.weighty = 1.0;
        suspiciousLowerPanel.add(investigationCard, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(12, 0, 0, 0);
        suspiciousActivityPanel.add(suspiciousLowerPanel, gridBagConstraints);

        tabAudit.addTab("Suspicious Activity", suspiciousActivityPanel);

        add(tabAudit, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    // ---------------- Tab 1: Audit Logs ----------------

    private void btnApplyFiltersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnApplyFiltersActionPerformed
        loadAudit();
    }//GEN-LAST:event_btnApplyFiltersActionPerformed

    private void btnRefreshAuditActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshAuditActionPerformed
        loadAudit();
    }//GEN-LAST:event_btnRefreshAuditActionPerformed

    private void btnClearFiltersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearFiltersActionPerformed
        cmbAuditCategory.setSelectedIndex(0);
        txtUserId.setText("");
        txtSearchAudit.setText("");
        chkDateFilter.setSelected(false);
        loadAudit();
    }//GEN-LAST:event_btnClearFiltersActionPerformed

    private void btnExportCSVActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnExportCSVActionPerformed
        export("CSV");
    }//GEN-LAST:event_btnExportCSVActionPerformed

    private void btnExportJSONActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnExportJSONActionPerformed
        export("JSON");
    }//GEN-LAST:event_btnExportJSONActionPerformed

    // ---------------- Tab 2: Suspicious Activity ----------------

    private void btnSearchTicketActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchTicketActionPerformed
        showFindings();     // filters the findings already loaded
    }//GEN-LAST:event_btnSearchTicketActionPerformed

    private void btnRefreshSuspiciousActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshSuspiciousActionPerformed
        loadFindings();
    }//GEN-LAST:event_btnRefreshSuspiciousActionPerformed

    private void btnViewTicketHistoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnViewTicketHistoryActionPerformed
        ArrayList<KeyValuePair<String, String>> f = selectedFinding();
        String ticketId = f != null ? SessionContext.value(f, "ticketId") : txtTicketId.getText().trim();
        if (ticketId == null || ticketId.isBlank()) {
            JOptionPane.showMessageDialog(this, "Select a finding or enter a ticket ID first.");
            return;
        }
        EventifyWorker.run(this, () -> SessionContext.get().admin().getTicketScanHistory(sid(), ticketId), history -> {
            StringBuilder sb = new StringBuilder("Scan history for ticket " + ticketId
                    + " (oldest first, original scan time)\n\n");
            if (history.isEmpty()) {
                sb.append("No recorded scans.");
            }
            for (ArrayList<KeyValuePair<String, String>> scan : history) {
                String when = SessionContext.value(scan, "scanTime");
                sb.append(AdminDashboardPanel.time(when != null ? when : SessionContext.value(scan, "timestamp")))
                  .append("   ").append(nz(SessionContext.value(scan, "status")))
                  .append("   staff ").append(nz(SessionContext.value(scan, "staffId")))
                  .append("   event ").append(nz(SessionContext.value(scan, "eventId")));
                String reason = SessionContext.value(scan, "rejectionReason");
                if (reason != null) {
                    sb.append("   (").append(reason).append(')');
                }
                sb.append("\n   scan ID ").append(nz(SessionContext.value(scan, "scanId"))).append('\n');
            }
            txtSuspiciousDetails.setText(sb.toString());
            txtSuspiciousDetails.setCaretPosition(0);
        }, error -> mainFrame.showError(null, error), btnViewTicketHistory);
    }//GEN-LAST:event_btnViewTicketHistoryActionPerformed

    private void btnRecordFindingActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRecordFindingActionPerformed
        ArrayList<KeyValuePair<String, String>> f = selectedFinding();
        String note = txtInvestigationFinding.getText().trim();
        if (f == null) {
            JOptionPane.showMessageDialog(this, "Select a suspicious activity finding first.");
            return;
        }
        if (note.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please write the investigation finding.");
            return;
        }
        String entryId = SessionContext.value(f, "entryId");
        EventifyWorker.run(this, () -> SessionContext.get().admin().recordInvestigationFinding(sid(), entryId, note), ok -> {
            if (Boolean.TRUE.equals(ok)) {
                txtInvestigationFinding.setText("");
                JOptionPane.showMessageDialog(this, "Investigation finding saved to the audit log.");
                showFindingDetails();           // reloads linked records
            } else {
                JOptionPane.showMessageDialog(this, "The finding was not saved (the audit entry no longer exists).",
                        "Not saved", JOptionPane.WARNING_MESSAGE);
            }
        }, error -> mainFrame.showError(null, error), btnRecordFinding);
    }//GEN-LAST:event_btnRecordFindingActionPerformed

    private void btnClearInvestigationActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearInvestigationActionPerformed
        txtTicketId.setText("");
        txtStaffId.setText("");
        txtEventId.setText("");
        cmbRuleFilter.setSelectedIndex(0);
        txtInvestigationFinding.setText("");
        tblSuspiciousActivities.clearSelection();
        showFindings();
    }//GEN-LAST:event_btnClearInvestigationActionPerformed

    // =====================================================
    // NavigationManager.Page
    // =====================================================

    @Override
    public void pageShown() {
        SessionContext s = SessionContext.get();
        boolean audit = s.hasPermission("VIEW_AUDIT_LOGS");
        boolean investigate = s.hasPermission("INVESTIGATE_SCANS");
        tabAudit.setEnabledAt(0, audit);
        tabAudit.setEnabledAt(1, investigate);
        if (!tabAudit.isEnabledAt(tabAudit.getSelectedIndex())) {
            tabAudit.setSelectedIndex(audit ? 0 : 1);
        }
        if (audit) {
            loadCategories();
            loadAudit();
        }
        if (investigate) {
            loadFindings();
        }
    }

    @Override
    public void clearSessionData() {
        auditRows.clear();
        findingRows.clear();
        allFindings = new ArrayList<>();
        model(tblAuditLogs).setRowCount(0);
        model(tblSuspiciousActivities).setRowCount(0);
        txtAuditDetails.setText("");
        txtSuspiciousDetails.setText("");
        txtInvestigationFinding.setText("");
        txtUserId.setText("");
        txtSearchAudit.setText("");
        txtTicketId.setText("");
        txtStaffId.setText("");
        txtEventId.setText("");
        lblRepeatedRejections.setText("-");
        lblDuplicateScans.setText("-");
        lblHighFrequencyScans.setText("-");
        lblSuspiciousSummary.setText(" ");
    }

    // =====================================================
    // Audit logs
    // =====================================================

    private void loadCategories() {
        if (cmbAuditCategory.getItemCount() > 1) {
            return;
        }
        EventifyWorker.run(this, () -> SessionContext.get().admin().listAuditCategories(sid()), cats -> {
            DefaultComboBoxModel<String> m = new DefaultComboBoxModel<>();
            m.addElement(ALL_CATEGORIES);
            for (String c : cats) {
                m.addElement(c);
            }
            cmbAuditCategory.setModel(m);
        }, error -> mainFrame.showError(null, error));
    }

    private void loadAudit() {
        String category = cmbAuditCategory.getSelectedIndex() <= 0 ? null : (String) cmbAuditCategory.getSelectedItem();
        String user = txtUserId.getText().trim();
        String text = txtSearchAudit.getText().trim();
        String start = null;
        String end = null;
        if (chkDateFilter.isSelected()) {
            // Whole days in local time, converted to the server's UTC instants
            LocalDate from = toLocalDate((Date) spnStartDate.getValue());
            LocalDate to = toLocalDate((Date) spnEndDate.getValue());
            if (from.isAfter(to)) {
                JOptionPane.showMessageDialog(this, "The start date must not be after the end date.");
                return;
            }
            start = from.atStartOfDay(ZoneId.systemDefault()).toInstant().toString();
            end = to.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusMillis(1).toString();
        }
        String fStart = start;
        String fEnd = end;
        lblAuditCount.setText("Loading...");
        EventifyWorker.run(this, () -> SessionContext.get().admin().queryAuditLog(sid(), category, user, text, fStart, fEnd), rows -> {
            auditRows.clear();
            DefaultTableModel m = model(tblAuditLogs);
            m.setRowCount(0);
            for (ArrayList<KeyValuePair<String, String>> e : rows) {
                String id = SessionContext.value(e, "entryId");
                KeyValuePair.put(auditRows, id, e);
                m.addRow(new Object[] {
                    id, AdminDashboardPanel.time(SessionContext.value(e, "timestamp")),
                    v(e, "eventType"), v(e, "category"), v(e, "userId"), v(e, "ticketId"), v(e, "staffId"),
                    v(e, "eventId"), v(e, "status"), v(e, "reason")
                });
            }
            lblAuditCount.setText(rows.size() + " record(s)");
            txtAuditDetails.setText("");
        }, error -> {
            lblAuditCount.setText("Unavailable");
            mainFrame.showError(null, error);
        }, btnApplyFilters, btnRefreshAudit);
    }

    private void showAuditDetails() {
        int view = tblAuditLogs.getSelectedRow();
        if (view < 0) {
            return;
        }
        String id = (String) model(tblAuditLogs).getValueAt(tblAuditLogs.convertRowIndexToModel(view), 0);
        txtAuditDetails.setText(format(KeyValuePair.valueOf(auditRows, id)));
        txtAuditDetails.setCaretPosition(0);
    }

    private void export(String format) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export ALL authorized audit records as " + format);
        chooser.setSelectedFile(new java.io.File("audit-log." + format.toLowerCase()));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        java.io.File file = chooser.getSelectedFile();
        EventifyWorker.run(this, () -> {
            String data = SessionContext.get().admin().exportAuditLog(sid(), format);
            Files.writeString(file.toPath(), data, StandardCharsets.UTF_8);
            return file.getAbsolutePath();
        }, path -> JOptionPane.showMessageDialog(this,
                "All authorized audit records were exported (filters are not applied) to:\n" + path),
                error -> {
                    if (error instanceof IOException) {
                        JOptionPane.showMessageDialog(this, "The file could not be written.",
                                "Export", JOptionPane.WARNING_MESSAGE);
                    } else {
                        mainFrame.showError(null, error);
                    }
                }, btnExportCSV, btnExportJSON);
    }

    // =====================================================
    // Suspicious activity (Chain of Responsibility results)
    // =====================================================

    private void loadFindings() {
        lblSuspiciousSummary.setText("Loading...");
        EventifyWorker.run(this, () -> SessionContext.get().admin().getSuspiciousActivities(sid()), rows -> {
            allFindings = rows;
            int repeated = 0;
            int duplicate = 0;
            int frequency = 0;
            java.util.Set<String> scans = new java.util.HashSet<>();
            for (ArrayList<KeyValuePair<String, String>> f : rows) {
                String rule = SessionContext.value(f, "ruleId");
                if ("REPEATED_REJECTION".equals(rule)) {
                    repeated++;
                } else if ("DUPLICATE_SCAN".equals(rule)) {
                    duplicate++;
                } else if ("HIGH_FREQUENCY_SCAN".equals(rule)) {
                    frequency++;
                }
                String scanId = SessionContext.value(f, "scanId");
                if (scanId != null) {
                    scans.add(scanId);
                }
            }
            lblRepeatedRejections.setText(String.valueOf(repeated));
            lblDuplicateScans.setText(String.valueOf(duplicate));
            lblHighFrequencyScans.setText(String.valueOf(frequency));
            lblSuspiciousSummary.setText(rows.size() + " finding(s) from " + scans.size()
                    + " distinct scan(s). One scan can break more than one rule.");
            showFindings();
        }, error -> {
            lblSuspiciousSummary.setText("Unavailable");
            mainFrame.showError(null, error);
        }, btnRefreshSuspicious);
    }

    // Applies the ticket / staff / event / rule filters to the loaded findings
    private void showFindings() {
        String ticket = txtTicketId.getText().trim();
        String staff = txtStaffId.getText().trim();
        String event = txtEventId.getText().trim();
        String rule = cmbRuleFilter.getSelectedIndex() <= 0 ? null : (String) cmbRuleFilter.getSelectedItem();
        findingRows.clear();
        DefaultTableModel m = model(tblSuspiciousActivities);
        m.setRowCount(0);
        for (ArrayList<KeyValuePair<String, String>> f : allFindings) {
            if (!matches(f, "ticketId", ticket) || !matches(f, "staffId", staff)
                    || !matches(f, "eventId", event) || (rule != null && !rule.equals(SessionContext.value(f, "ruleId")))) {
                continue;
            }
            String id = SessionContext.value(f, "entryId");
            KeyValuePair.put(findingRows, id, f);
            m.addRow(new Object[] {
                id, v(f, "scanId"), v(f, "ticketId"), v(f, "staffId"), v(f, "eventId"), v(f, "ruleId"),
                AdminDashboardPanel.time(SessionContext.value(f, "scanTime")),
                AdminDashboardPanel.time(SessionContext.value(f, "timestamp"))
            });
        }
        txtSuspiciousDetails.setText("");
    }

    private ArrayList<KeyValuePair<String, String>> selectedFinding() {
        int view = tblSuspiciousActivities.getSelectedRow();
        if (view < 0) {
            return null;
        }
        String id = (String) model(tblSuspiciousActivities).getValueAt(
                tblSuspiciousActivities.convertRowIndexToModel(view), 0);
        return KeyValuePair.valueOf(findingRows, id);
    }

    private void showFindingDetails() {
        ArrayList<KeyValuePair<String, String>> f = selectedFinding();
        if (f == null) {
            return;
        }
        String scanId = SessionContext.value(f, "scanId");
        String entryId = SessionContext.value(f, "entryId");

        StringBuilder sb = new StringBuilder();
        sb.append("Triggered rule:   ").append(nz(SessionContext.value(f, "ruleId"))).append('\n');
        sb.append("Recorded reason:  ").append(nz(SessionContext.value(f, "reason"))).append("\n\n");
        sb.append("Ticket ID:        ").append(nz(SessionContext.value(f, "ticketId"))).append('\n');
        sb.append("Staff ID:         ").append(nz(SessionContext.value(f, "staffId"))).append('\n');
        sb.append("Event ID:         ").append(nz(SessionContext.value(f, "eventId"))).append('\n');
        sb.append("Original scan:    ").append(nz(SessionContext.value(f, "scanTime"))).append('\n');
        sb.append("Scan outcome:     ").append(nz(SessionContext.value(f, "status"))).append('\n');
        sb.append("Scan ID:          ").append(nz(scanId)).append('\n');
        sb.append("Related entry ID: ").append(nz(SessionContext.value(f, "relatedEntryId"))).append('\n');
        sb.append("Finding entry ID: ").append(nz(entryId)).append("\n\n");

        sb.append("All rules triggered by this same scan:\n");
        for (ArrayList<KeyValuePair<String, String>> other : allFindings) {
            if (scanId != null && scanId.equals(SessionContext.value(other, "scanId"))) {
                sb.append("  - ").append(nz(SessionContext.value(other, "ruleId"))).append(": ")
                  .append(nz(SessionContext.value(other, "reason"))).append('\n');
            }
        }
        txtSuspiciousDetails.setText(sb.toString());

        // Investigation notes already linked to this finding
        EventifyWorker.run(this, () -> SessionContext.get().admin().getRelatedEntries(sid(), entryId), linked -> {
            if (selectedFinding() != f) {
                return;     // selection changed meanwhile
            }
            StringBuilder more = new StringBuilder(sb).append("\nInvestigation findings:\n");
            int n = 0;
            for (ArrayList<KeyValuePair<String, String>> e : linked) {
                if ("INVESTIGATION_FINDING".equals(SessionContext.value(e, "eventType"))) {
                    n++;
                    more.append("  - ").append(AdminDashboardPanel.time(SessionContext.value(e, "timestamp")))
                        .append(" by ").append(nz(SessionContext.value(e, "investigatorId"))).append(": ")
                        .append(nz(SessionContext.value(e, "finding"))).append('\n');
                }
            }
            if (n == 0) {
                more.append("  (none yet)\n");
            }
            txtSuspiciousDetails.setText(more.toString());
            txtSuspiciousDetails.setCaretPosition(0);
        }, error -> mainFrame.showError(null, error));
    }

    // =====================================================
    // Helpers
    // =====================================================

    private static boolean matches(List<KeyValuePair<String, String>> e, String key, String wanted) {
        if (wanted == null || wanted.isEmpty()) {
            return true;
        }
        String value = SessionContext.value(e, key);
        return value != null && value.equalsIgnoreCase(wanted);
    }

    private static String format(List<KeyValuePair<String, String>> entry) {
        if (entry == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (KeyValuePair<String, String> p : entry) {
            sb.append(p.getKey()).append(": ").append(p.getValue()).append('\n');
        }
        return sb.toString();
    }

    private static LocalDate toLocalDate(Date d) {
        return Instant.ofEpochMilli(d.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static String v(List<KeyValuePair<String, String>> e, String key) {
        return nz(SessionContext.value(e, key));
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String sid() {
        return SessionContext.get().getSessionId();
    }

    private static DefaultTableModel model(javax.swing.JTable t) {
        return (DefaultTableModel) t.getModel();
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel auditDetailsCard;
    private javax.swing.JPanel auditFilterActionsPanel;
    private javax.swing.JPanel auditFiltersCard;
    private javax.swing.JPanel auditLogsPanel;
    private javax.swing.JPanel auditLowerPanel;
    private javax.swing.JPanel auditTableCard;
    private javax.swing.JPanel auditTableHeader;
    private javax.swing.JButton btnApplyFilters;
    private javax.swing.JButton btnClearFilters;
    private javax.swing.JButton btnClearInvestigation;
    private javax.swing.JButton btnExportCSV;
    private javax.swing.JButton btnExportJSON;
    private javax.swing.JButton btnRecordFinding;
    private javax.swing.JButton btnRefreshAudit;
    private javax.swing.JButton btnRefreshSuspicious;
    private javax.swing.JButton btnSearchTicket;
    private javax.swing.JButton btnViewTicketHistory;
    private javax.swing.JCheckBox chkDateFilter;
    private javax.swing.JComboBox<String> cmbAuditCategory;
    private javax.swing.JComboBox<String> cmbRuleFilter;
    private javax.swing.JPanel duplicateCard;
    private javax.swing.JPanel exportPanel;
    private javax.swing.JPanel findingsTableCard;
    private javax.swing.JPanel frequencyCard;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JPanel investigationActionsPanel;
    private javax.swing.JPanel investigationCard;
    private javax.swing.JLabel lblAuditCount;
    private javax.swing.JLabel lblAuditDetailsTitle;
    private javax.swing.JLabel lblAuditTitle;
    private javax.swing.JLabel lblCategoryCaption;
    private javax.swing.JLabel lblDuplicateCaption;
    private javax.swing.JLabel lblDuplicateScans;
    private javax.swing.JLabel lblEndDateCaption;
    private javax.swing.JLabel lblEventIdCaption;
    private javax.swing.JLabel lblExportNote;
    private javax.swing.JLabel lblFindingCaption;
    private javax.swing.JLabel lblFindingsTitle;
    private javax.swing.JLabel lblFrequencyCaption;
    private javax.swing.JLabel lblHighFrequencyScans;
    private javax.swing.JLabel lblInvestigationTitle;
    private javax.swing.JLabel lblRepeatedCaption;
    private javax.swing.JLabel lblRepeatedRejections;
    private javax.swing.JLabel lblRuleCaption;
    private javax.swing.JLabel lblSearchCaption;
    private javax.swing.JLabel lblStaffIdCaption;
    private javax.swing.JLabel lblStartDateCaption;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblSuspiciousSummary;
    private javax.swing.JLabel lblTicketIdCaption;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblUserIdCaption;
    private javax.swing.JPanel repeatedCard;
    private javax.swing.JPanel ruleSummaryPanel;
    private javax.swing.JScrollPane scrAuditDetails;
    private javax.swing.JScrollPane scrAuditLogs;
    private javax.swing.JScrollPane scrInvestigationFinding;
    private javax.swing.JScrollPane scrSuspiciousActivities;
    private javax.swing.JScrollPane scrSuspiciousDetails;
    private javax.swing.JSpinner spnEndDate;
    private javax.swing.JSpinner spnStartDate;
    private javax.swing.JPanel suspiciousActivityPanel;
    private javax.swing.JPanel suspiciousFiltersCard;
    private javax.swing.JPanel suspiciousLowerPanel;
    private javax.swing.JTabbedPane tabAudit;
    private javax.swing.JTable tblAuditLogs;
    private javax.swing.JTable tblSuspiciousActivities;
    private javax.swing.JTextArea txtAuditDetails;
    private javax.swing.JTextField txtEventId;
    private javax.swing.JTextArea txtInvestigationFinding;
    private javax.swing.JTextField txtSearchAudit;
    private javax.swing.JTextField txtStaffId;
    private javax.swing.JTextArea txtSuspiciousDetails;
    private javax.swing.JTextField txtTicketId;
    private javax.swing.JTextField txtUserId;
    // End of variables declaration//GEN-END:variables
}
