package eventmangementsystem.gui;

import eventmangementsystem.util.KeyValuePair;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 * SystemHealthPanel (GUI 8 - Nany): live service health, alerts and errors.
 *
 * "Run health check" calls SystemHealthMonitor.monitorSystemOperation() on
 * the server, which really checks every registered service (MongoDB,
 * RMI services) and raises alerts for failures and slow responses. Alerts
 * and errors are read from the "system_alerts" / "system_errors"
 * collections. Nothing here is simulated.
 *
 * @author Nany
 */
public class SystemHealthPanel extends javax.swing.JPanel implements NavigationManager.Page {

    private static final DateTimeFormatter CLOCK =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private MainFrame mainFrame;
    private final ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>> alerts = new ArrayList<>();
    private final ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>> errors = new ArrayList<>();
    private List<ArrayList<KeyValuePair<String, String>>> allErrors = new ArrayList<>();

    /** Creates the panel. No server call happens here. */
    public SystemHealthPanel() {
        initComponents();
        UITheme.flatButtons(btnHealthCheck, btnUpdateThreshold, btnResolveAlert, btnRefreshAlerts,
                btnSearchErrors, btnRefreshErrors);
        UITheme.styleTable(tblServiceHealth);
        UITheme.styleTable(tblActiveAlerts);
        UITheme.styleTable(tblErrorHistory);
        tblServiceHealth.getColumnModel().getColumn(1).setCellRenderer(UITheme.statusRenderer());
        tblActiveAlerts.getColumnModel().getColumn(3).setCellRenderer(UITheme.statusRenderer());
        progressHeapMemory.setStringPainted(true);
        tblActiveAlerts.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                txtAlertDetails.setText(format(selected(tblActiveAlerts, alerts)));
            }
        });
        tblErrorHistory.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                txtErrorDetails.setText(format(selected(tblErrorHistory, errors)));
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
        lblOverallStatus = new javax.swing.JLabel();
        btnHealthCheck = new javax.swing.JButton();
        lblLastChecked = new javax.swing.JLabel();
        tabSystemHealth = new javax.swing.JTabbedPane();
        overviewPanel = new javax.swing.JPanel();
        healthStatsPanel = new javax.swing.JPanel();
        totalServicesCard = new javax.swing.JPanel();
        lblTotalServices = new javax.swing.JLabel();
        lblTotalServicesCaption = new javax.swing.JLabel();
        healthyServicesCard = new javax.swing.JPanel();
        lblHealthyServices = new javax.swing.JLabel();
        lblHealthyServicesCaption = new javax.swing.JLabel();
        activeAlertsCard = new javax.swing.JPanel();
        lblActiveAlerts = new javax.swing.JLabel();
        lblActiveAlertsCaption = new javax.swing.JLabel();
        unavailableCard = new javax.swing.JPanel();
        lblUnavailableServices = new javax.swing.JLabel();
        lblUnavailableCaption = new javax.swing.JLabel();
        overviewLowerPanel = new javax.swing.JPanel();
        serviceHealthCard = new javax.swing.JPanel();
        lblServiceHealthTitle = new javax.swing.JLabel();
        scrServiceHealth = new javax.swing.JScrollPane();
        tblServiceHealth = new javax.swing.JTable();
        resourcesCard = new javax.swing.JPanel();
        lblResourcesTitle = new javax.swing.JLabel();
        lblHeapMemory = new javax.swing.JLabel();
        progressHeapMemory = new javax.swing.JProgressBar();
        lblUptime = new javax.swing.JLabel();
        lblProcessors = new javax.swing.JLabel();
        lblPendingAudit = new javax.swing.JLabel();
        sepThreshold = new javax.swing.JSeparator();
        lblThresholdCaption = new javax.swing.JLabel();
        spnAlertThreshold = new javax.swing.JSpinner();
        btnUpdateThreshold = new javax.swing.JButton();
        resourcesFiller = new javax.swing.JPanel();
        activeAlertsPanel = new javax.swing.JPanel();
        alertsTableCard = new javax.swing.JPanel();
        alertsHeaderPanel = new javax.swing.JPanel();
        lblAlertsTitle = new javax.swing.JLabel();
        lblAlertCount = new javax.swing.JLabel();
        scrActiveAlerts = new javax.swing.JScrollPane();
        tblActiveAlerts = new javax.swing.JTable();
        alertDetailsCard = new javax.swing.JPanel();
        lblAlertDetailsTitle = new javax.swing.JLabel();
        scrAlertDetails = new javax.swing.JScrollPane();
        txtAlertDetails = new javax.swing.JTextArea();
        alertActionsPanel = new javax.swing.JPanel();
        btnResolveAlert = new javax.swing.JButton();
        btnRefreshAlerts = new javax.swing.JButton();
        errorHistoryPanel = new javax.swing.JPanel();
        errorFilterCard = new javax.swing.JPanel();
        lblErrorFilterCaption = new javax.swing.JLabel();
        txtErrorServiceFilter = new javax.swing.JTextField();
        btnSearchErrors = new javax.swing.JButton();
        btnRefreshErrors = new javax.swing.JButton();
        errorTableCard = new javax.swing.JPanel();
        errorHeaderPanel = new javax.swing.JPanel();
        lblErrorTitle = new javax.swing.JLabel();
        lblErrorCount = new javax.swing.JLabel();
        scrErrorHistory = new javax.swing.JScrollPane();
        tblErrorHistory = new javax.swing.JTable();
        errorDetailsCard = new javax.swing.JPanel();
        lblErrorDetailsTitle = new javax.swing.JLabel();
        scrErrorDetails = new javax.swing.JScrollPane();
        txtErrorDetails = new javax.swing.JTextArea();

        setBackground(new java.awt.Color(240, 240, 240));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 24, 28));
        setLayout(new java.awt.BorderLayout());

        headerPanel.setBackground(new java.awt.Color(240, 240, 240));
        headerPanel.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("SansSerif", 1, 26)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(33, 76, 161));
        lblTitle.setText("System Health");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        headerPanel.add(lblTitle, gridBagConstraints);

        lblOverallStatus.setFont(new java.awt.Font("SansSerif", 1, 16)); // NOI18N
        lblOverallStatus.setForeground(new java.awt.Color(100, 116, 139));
        lblOverallStatus.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 16);
        headerPanel.add(lblOverallStatus, gridBagConstraints);

        btnHealthCheck.setBackground(new java.awt.Color(52, 152, 219));
        btnHealthCheck.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnHealthCheck.setForeground(new java.awt.Color(255, 255, 255));
        btnHealthCheck.setText("Run health check");
        btnHealthCheck.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnHealthCheck.setBorderPainted(false);
        btnHealthCheck.setFocusPainted(false);
        btnHealthCheck.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHealthCheckActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        headerPanel.add(btnHealthCheck, gridBagConstraints);

        lblLastChecked.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblLastChecked.setForeground(new java.awt.Color(100, 116, 139));
        lblLastChecked.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 12, 0);
        headerPanel.add(lblLastChecked, gridBagConstraints);

        add(headerPanel, java.awt.BorderLayout.NORTH);

        tabSystemHealth.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N

        overviewPanel.setBackground(new java.awt.Color(240, 240, 240));
        overviewPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));
        overviewPanel.setLayout(new java.awt.GridBagLayout());

        healthStatsPanel.setBackground(new java.awt.Color(240, 240, 240));
        healthStatsPanel.setLayout(new java.awt.GridLayout(1, 4, 14, 0));

        totalServicesCard.setBackground(new java.awt.Color(255, 255, 255));
        totalServicesCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(52, 152, 219)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        totalServicesCard.setLayout(new java.awt.GridBagLayout());

        lblTotalServices.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblTotalServices.setForeground(new java.awt.Color(52, 152, 219));
        lblTotalServices.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        totalServicesCard.add(lblTotalServices, gridBagConstraints);

        lblTotalServicesCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblTotalServicesCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblTotalServicesCaption.setText("Monitored services");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        totalServicesCard.add(lblTotalServicesCaption, gridBagConstraints);

        healthStatsPanel.add(totalServicesCard);

        healthyServicesCard.setBackground(new java.awt.Color(255, 255, 255));
        healthyServicesCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(76, 175, 80)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        healthyServicesCard.setLayout(new java.awt.GridBagLayout());

        lblHealthyServices.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblHealthyServices.setForeground(new java.awt.Color(76, 175, 80));
        lblHealthyServices.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        healthyServicesCard.add(lblHealthyServices, gridBagConstraints);

        lblHealthyServicesCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblHealthyServicesCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblHealthyServicesCaption.setText("Healthy services");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        healthyServicesCard.add(lblHealthyServicesCaption, gridBagConstraints);

        healthStatsPanel.add(healthyServicesCard);

        activeAlertsCard.setBackground(new java.awt.Color(255, 255, 255));
        activeAlertsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(240, 161, 43)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        activeAlertsCard.setLayout(new java.awt.GridBagLayout());

        lblActiveAlerts.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblActiveAlerts.setForeground(new java.awt.Color(240, 161, 43));
        lblActiveAlerts.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        activeAlertsCard.add(lblActiveAlerts, gridBagConstraints);

        lblActiveAlertsCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblActiveAlertsCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblActiveAlertsCaption.setText("Active alerts");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        activeAlertsCard.add(lblActiveAlertsCaption, gridBagConstraints);

        healthStatsPanel.add(activeAlertsCard);

        unavailableCard.setBackground(new java.awt.Color(255, 255, 255));
        unavailableCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(220, 38, 38)), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16))));
        unavailableCard.setLayout(new java.awt.GridBagLayout());

        lblUnavailableServices.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblUnavailableServices.setForeground(new java.awt.Color(220, 38, 38));
        lblUnavailableServices.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        unavailableCard.add(lblUnavailableServices, gridBagConstraints);

        lblUnavailableCaption.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblUnavailableCaption.setForeground(new java.awt.Color(100, 116, 139));
        lblUnavailableCaption.setText("Unavailable services");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        unavailableCard.add(lblUnavailableCaption, gridBagConstraints);

        healthStatsPanel.add(unavailableCard);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        overviewPanel.add(healthStatsPanel, gridBagConstraints);

        overviewLowerPanel.setBackground(new java.awt.Color(240, 240, 240));
        overviewLowerPanel.setLayout(new java.awt.GridBagLayout());

        serviceHealthCard.setBackground(new java.awt.Color(255, 255, 255));
        serviceHealthCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        serviceHealthCard.setLayout(new java.awt.BorderLayout(0, 8));

        lblServiceHealthTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblServiceHealthTitle.setForeground(new java.awt.Color(162, 61, 181));
        lblServiceHealthTitle.setText("Service health");
        serviceHealthCard.add(lblServiceHealthTitle, java.awt.BorderLayout.NORTH);

        scrServiceHealth.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrServiceHealth.setPreferredSize(new java.awt.Dimension(520, 240));
        tblServiceHealth.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblServiceHealth.setModel(new javax.swing.table.DefaultTableModel(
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
        tblServiceHealth.setFillsViewportHeight(true);
        tblServiceHealth.setRowHeight(32);
        scrServiceHealth.setViewportView(tblServiceHealth);
        serviceHealthCard.add(scrServiceHealth, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.6;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 14);
        overviewLowerPanel.add(serviceHealthCard, gridBagConstraints);

        resourcesCard.setBackground(new java.awt.Color(255, 255, 255));
        resourcesCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        resourcesCard.setLayout(new java.awt.GridBagLayout());

        lblResourcesTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblResourcesTitle.setForeground(new java.awt.Color(217, 119, 119));
        lblResourcesTitle.setText("Server resources");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        resourcesCard.add(lblResourcesTitle, gridBagConstraints);

        lblHeapMemory.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblHeapMemory.setForeground(new java.awt.Color(51, 51, 51));
        lblHeapMemory.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        resourcesCard.add(lblHeapMemory, gridBagConstraints);

        progressHeapMemory.setFont(new java.awt.Font("SansSerif", 1, 12)); // NOI18N
        progressHeapMemory.setForeground(new java.awt.Color(52, 152, 219));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.ipady = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        resourcesCard.add(progressHeapMemory, gridBagConstraints);

        lblUptime.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblUptime.setForeground(new java.awt.Color(51, 51, 51));
        lblUptime.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        resourcesCard.add(lblUptime, gridBagConstraints);

        lblProcessors.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblProcessors.setForeground(new java.awt.Color(51, 51, 51));
        lblProcessors.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        resourcesCard.add(lblProcessors, gridBagConstraints);

        lblPendingAudit.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblPendingAudit.setForeground(new java.awt.Color(51, 51, 51));
        lblPendingAudit.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        resourcesCard.add(lblPendingAudit, gridBagConstraints);

        sepThreshold.setForeground(new java.awt.Color(210, 210, 210));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(8, 0, 10, 0);
        resourcesCard.add(sepThreshold, gridBagConstraints);

        lblThresholdCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblThresholdCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblThresholdCaption.setText("Slow-response alert threshold (ms)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        resourcesCard.add(lblThresholdCaption, gridBagConstraints);

        spnAlertThreshold.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        spnAlertThreshold.setModel(new javax.swing.SpinnerNumberModel(1000, 1, 600000, 100));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        resourcesCard.add(spnAlertThreshold, gridBagConstraints);

        btnUpdateThreshold.setBackground(new java.awt.Color(52, 152, 219));
        btnUpdateThreshold.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnUpdateThreshold.setForeground(new java.awt.Color(255, 255, 255));
        btnUpdateThreshold.setText("Update");
        btnUpdateThreshold.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnUpdateThreshold.setBorderPainted(false);
        btnUpdateThreshold.setFocusPainted(false);
        btnUpdateThreshold.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUpdateThresholdActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 8;
        resourcesCard.add(btnUpdateThreshold, gridBagConstraints);

        resourcesFiller.setBackground(new java.awt.Color(255, 255, 255));
        resourcesFiller.setOpaque(false);
        resourcesFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        resourcesCard.add(resourcesFiller, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.4;
        gridBagConstraints.weighty = 1.0;
        overviewLowerPanel.add(resourcesCard, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(14, 0, 0, 0);
        overviewPanel.add(overviewLowerPanel, gridBagConstraints);

        tabSystemHealth.addTab("Overview", overviewPanel);

        activeAlertsPanel.setBackground(new java.awt.Color(240, 240, 240));
        activeAlertsPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));
        activeAlertsPanel.setLayout(new java.awt.GridBagLayout());

        alertsTableCard.setBackground(new java.awt.Color(255, 255, 255));
        alertsTableCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        alertsTableCard.setLayout(new java.awt.BorderLayout(0, 8));

        alertsHeaderPanel.setBackground(new java.awt.Color(255, 255, 255));
        alertsHeaderPanel.setLayout(new java.awt.BorderLayout());

        lblAlertsTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblAlertsTitle.setForeground(new java.awt.Color(240, 161, 43));
        lblAlertsTitle.setText("Active alerts");
        alertsHeaderPanel.add(lblAlertsTitle, java.awt.BorderLayout.WEST);

        lblAlertCount.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblAlertCount.setForeground(new java.awt.Color(100, 116, 139));
        lblAlertCount.setText(" ");
        alertsHeaderPanel.add(lblAlertCount, java.awt.BorderLayout.EAST);

        alertsTableCard.add(alertsHeaderPanel, java.awt.BorderLayout.NORTH);

        scrActiveAlerts.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrActiveAlerts.setPreferredSize(new java.awt.Dimension(560, 300));
        tblActiveAlerts.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblActiveAlerts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Alert ID", "Service", "Reason", "Status", "Occurred"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblActiveAlerts.setFillsViewportHeight(true);
        tblActiveAlerts.setRowHeight(32);
        scrActiveAlerts.setViewportView(tblActiveAlerts);
        alertsTableCard.add(scrActiveAlerts, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.62;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 14);
        activeAlertsPanel.add(alertsTableCard, gridBagConstraints);

        alertDetailsCard.setBackground(new java.awt.Color(255, 255, 255));
        alertDetailsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        alertDetailsCard.setLayout(new java.awt.BorderLayout(0, 8));

        lblAlertDetailsTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblAlertDetailsTitle.setForeground(new java.awt.Color(217, 119, 119));
        lblAlertDetailsTitle.setText("Alert details");
        alertDetailsCard.add(lblAlertDetailsTitle, java.awt.BorderLayout.NORTH);

        scrAlertDetails.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        txtAlertDetails.setColumns(20);
        txtAlertDetails.setEditable(false);
        txtAlertDetails.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        txtAlertDetails.setLineWrap(true);
        txtAlertDetails.setRows(10);
        txtAlertDetails.setWrapStyleWord(true);
        scrAlertDetails.setViewportView(txtAlertDetails);
        alertDetailsCard.add(scrAlertDetails, java.awt.BorderLayout.CENTER);

        alertActionsPanel.setBackground(new java.awt.Color(255, 255, 255));
        alertActionsPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));

        btnResolveAlert.setBackground(new java.awt.Color(76, 175, 80));
        btnResolveAlert.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnResolveAlert.setForeground(new java.awt.Color(255, 255, 255));
        btnResolveAlert.setText("Resolve alert");
        btnResolveAlert.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnResolveAlert.setBorderPainted(false);
        btnResolveAlert.setFocusPainted(false);
        btnResolveAlert.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnResolveAlertActionPerformed(evt);
            }
        });
        alertActionsPanel.add(btnResolveAlert);

        btnRefreshAlerts.setBackground(new java.awt.Color(255, 255, 255));
        btnRefreshAlerts.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRefreshAlerts.setForeground(new java.awt.Color(33, 76, 161));
        btnRefreshAlerts.setText("Refresh");
        btnRefreshAlerts.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 15, 8, 15)));
        btnRefreshAlerts.setBorderPainted(true);
        btnRefreshAlerts.setFocusPainted(false);
        btnRefreshAlerts.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRefreshAlertsActionPerformed(evt);
            }
        });
        alertActionsPanel.add(btnRefreshAlerts);

        alertDetailsCard.add(alertActionsPanel, java.awt.BorderLayout.SOUTH);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.38;
        gridBagConstraints.weighty = 1.0;
        activeAlertsPanel.add(alertDetailsCard, gridBagConstraints);

        tabSystemHealth.addTab("Active Alerts", activeAlertsPanel);

        errorHistoryPanel.setBackground(new java.awt.Color(240, 240, 240));
        errorHistoryPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));
        errorHistoryPanel.setLayout(new java.awt.GridBagLayout());

        errorFilterCard.setBackground(new java.awt.Color(255, 255, 255));
        errorFilterCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        errorFilterCard.setLayout(new java.awt.GridBagLayout());

        lblErrorFilterCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblErrorFilterCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblErrorFilterCaption.setText("Service");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        errorFilterCard.add(lblErrorFilterCaption, gridBagConstraints);

        txtErrorServiceFilter.setColumns(20);
        txtErrorServiceFilter.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtErrorServiceFilter.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        errorFilterCard.add(txtErrorServiceFilter, gridBagConstraints);

        btnSearchErrors.setBackground(new java.awt.Color(52, 152, 219));
        btnSearchErrors.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnSearchErrors.setForeground(new java.awt.Color(255, 255, 255));
        btnSearchErrors.setText("Search");
        btnSearchErrors.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnSearchErrors.setBorderPainted(false);
        btnSearchErrors.setFocusPainted(false);
        btnSearchErrors.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchErrorsActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        errorFilterCard.add(btnSearchErrors, gridBagConstraints);

        btnRefreshErrors.setBackground(new java.awt.Color(255, 255, 255));
        btnRefreshErrors.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRefreshErrors.setForeground(new java.awt.Color(33, 76, 161));
        btnRefreshErrors.setText("Refresh");
        btnRefreshErrors.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 15, 8, 15)));
        btnRefreshErrors.setBorderPainted(true);
        btnRefreshErrors.setFocusPainted(false);
        btnRefreshErrors.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRefreshErrorsActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        errorFilterCard.add(btnRefreshErrors, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 14, 0);
        errorHistoryPanel.add(errorFilterCard, gridBagConstraints);

        errorTableCard.setBackground(new java.awt.Color(255, 255, 255));
        errorTableCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        errorTableCard.setLayout(new java.awt.BorderLayout(0, 8));

        errorHeaderPanel.setBackground(new java.awt.Color(255, 255, 255));
        errorHeaderPanel.setLayout(new java.awt.BorderLayout());

        lblErrorTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblErrorTitle.setForeground(new java.awt.Color(220, 38, 38));
        lblErrorTitle.setText("Error history");
        errorHeaderPanel.add(lblErrorTitle, java.awt.BorderLayout.WEST);

        lblErrorCount.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblErrorCount.setForeground(new java.awt.Color(100, 116, 139));
        lblErrorCount.setText(" ");
        errorHeaderPanel.add(lblErrorCount, java.awt.BorderLayout.EAST);

        errorTableCard.add(errorHeaderPanel, java.awt.BorderLayout.NORTH);

        scrErrorHistory.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrErrorHistory.setPreferredSize(new java.awt.Dimension(560, 280));
        tblErrorHistory.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblErrorHistory.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Error ID", "Service", "Type", "Reason", "Occurred"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblErrorHistory.setFillsViewportHeight(true);
        tblErrorHistory.setRowHeight(32);
        scrErrorHistory.setViewportView(tblErrorHistory);
        errorTableCard.add(scrErrorHistory, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.62;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 14);
        errorHistoryPanel.add(errorTableCard, gridBagConstraints);

        errorDetailsCard.setBackground(new java.awt.Color(255, 255, 255));
        errorDetailsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        errorDetailsCard.setLayout(new java.awt.BorderLayout(0, 8));

        lblErrorDetailsTitle.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblErrorDetailsTitle.setForeground(new java.awt.Color(217, 119, 119));
        lblErrorDetailsTitle.setText("Error details");
        errorDetailsCard.add(lblErrorDetailsTitle, java.awt.BorderLayout.NORTH);

        scrErrorDetails.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        txtErrorDetails.setColumns(20);
        txtErrorDetails.setEditable(false);
        txtErrorDetails.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        txtErrorDetails.setLineWrap(true);
        txtErrorDetails.setRows(10);
        txtErrorDetails.setWrapStyleWord(true);
        scrErrorDetails.setViewportView(txtErrorDetails);
        errorDetailsCard.add(scrErrorDetails, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.38;
        gridBagConstraints.weighty = 1.0;
        errorHistoryPanel.add(errorDetailsCard, gridBagConstraints);

        tabSystemHealth.addTab("Error History", errorHistoryPanel);

        add(tabSystemHealth, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void btnHealthCheckActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHealthCheckActionPerformed
        runHealthCheck();
    }//GEN-LAST:event_btnHealthCheckActionPerformed

    private void btnUpdateThresholdActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateThresholdActionPerformed
        try {
            spnAlertThreshold.commitEdit();
        } catch (java.text.ParseException e) {
            JOptionPane.showMessageDialog(this, "Please enter a whole number of milliseconds.");
            return;
        }
        int ms = (Integer) spnAlertThreshold.getValue();
        EventifyWorker.run(this, () -> {
            SessionContext.get().health().configureAlertThreshold(sid(), ms);
            return ms;
        }, v -> {
            JOptionPane.showMessageDialog(this, "Slow-response alert threshold set to " + v + " ms.");
            runHealthCheck();
        }, error -> mainFrame.showError(null, error), btnUpdateThreshold);
    }//GEN-LAST:event_btnUpdateThresholdActionPerformed

    private void btnResolveAlertActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResolveAlertActionPerformed
        ArrayList<KeyValuePair<String, String>> alert = selected(tblActiveAlerts, alerts);
        if (alert == null) {
            JOptionPane.showMessageDialog(this, "Select an alert first.");
            return;
        }
        String alertId = SessionContext.value(alert, "alertId");
        int answer = JOptionPane.showConfirmDialog(this, "Mark this alert as resolved?",
                "Resolve alert", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        EventifyWorker.run(this, () -> SessionContext.get().health().resolveAlert(sid(), alertId), ok -> {
            if (!Boolean.TRUE.equals(ok)) {
                JOptionPane.showMessageDialog(this, "The alert was already resolved or no longer exists.");
            }
            loadAlerts();
            loadOverview();
        }, error -> mainFrame.showError(null, error), btnResolveAlert);
    }//GEN-LAST:event_btnResolveAlertActionPerformed

    private void btnRefreshAlertsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshAlertsActionPerformed
        loadAlerts();
    }//GEN-LAST:event_btnRefreshAlertsActionPerformed

    private void btnSearchErrorsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchErrorsActionPerformed
        showErrors();
    }//GEN-LAST:event_btnSearchErrorsActionPerformed

    private void btnRefreshErrorsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshErrorsActionPerformed
        loadErrors();
    }//GEN-LAST:event_btnRefreshErrorsActionPerformed

    // =====================================================
    // NavigationManager.Page
    // =====================================================

    @Override
    public void pageShown() {
        runHealthCheck();
        loadAlerts();
        loadErrors();
    }

    @Override
    public void clearSessionData() {
        alerts.clear();
        errors.clear();
        allErrors = new ArrayList<>();
        ((DefaultTableModel) tblServiceHealth.getModel()).setRowCount(0);
        ((DefaultTableModel) tblActiveAlerts.getModel()).setRowCount(0);
        ((DefaultTableModel) tblErrorHistory.getModel()).setRowCount(0);
        txtAlertDetails.setText("");
        txtErrorDetails.setText("");
        txtErrorServiceFilter.setText("");
        lblOverallStatus.setText(" ");
        lblLastChecked.setText(" ");
        for (javax.swing.JLabel l : new javax.swing.JLabel[] { lblTotalServices, lblHealthyServices,
                lblActiveAlerts, lblUnavailableServices }) {
            l.setText("-");
        }
        lblHeapMemory.setText(" ");
        lblUptime.setText(" ");
        lblProcessors.setText(" ");
        lblPendingAudit.setText(" ");
        progressHeapMemory.setValue(0);
        progressHeapMemory.setString("");
    }

    // =====================================================
    // Overview
    // =====================================================

    private void runHealthCheck() {
        lblOverallStatus.setText("Checking...");
        lblOverallStatus.setForeground(UITheme.TEXT_MUTED);
        EventifyWorker.run(this, () -> SessionContext.get().health().getSystemHealth(sid()), health -> {
            DefaultTableModel m = (DefaultTableModel) tblServiceHealth.getModel();
            m.setRowCount(0);
            int total = 0;
            int healthy = 0;
            int down = 0;
            for (KeyValuePair<String, String> p : health) {
                if ("overallStatus".equals(p.getKey())) {
                    UITheme.showStatus(lblOverallStatus, p.getValue());
                    continue;
                }
                total++;
                if ("HEALTHY".equalsIgnoreCase(p.getValue())) {
                    healthy++;
                } else if ("UNAVAILABLE".equalsIgnoreCase(p.getValue()) || "DOWN".equalsIgnoreCase(p.getValue())) {
                    down++;
                }
                m.addRow(new Object[] { p.getKey(), p.getValue(), "-" });
            }
            lblTotalServices.setText(String.valueOf(total));
            lblHealthyServices.setText(String.valueOf(healthy));
            lblUnavailableServices.setText(String.valueOf(down));
            lblLastChecked.setText("Last checked: " + CLOCK.format(Instant.now()));
            loadOverview();
        }, error -> {
            lblOverallStatus.setText("Unavailable");
            lblOverallStatus.setForeground(UITheme.DANGER);
            mainFrame.showError(null, error);
        }, btnHealthCheck);
    }

    private void loadOverview() {
        EventifyWorker.run(this, () -> SessionContext.get().health().getSystemMetrics(sid()), metrics -> {
            String used = SessionContext.value(metrics, "usedHeapMemoryMB");
            String max = SessionContext.value(metrics, "maxHeapMemoryMB");
            try {
                long u = Long.parseLong(used);
                long x = Long.parseLong(max);
                int pct = x <= 0 ? 0 : (int) Math.min(100, u * 100 / x);
                progressHeapMemory.setValue(pct);
                progressHeapMemory.setString(pct + "%");
                lblHeapMemory.setText("Server heap: " + u + " MB of " + x + " MB");
            } catch (NumberFormatException e) {
                lblHeapMemory.setText("Server heap: unavailable");
            }
            lblUptime.setText("Monitor uptime: " + uptime(SessionContext.value(metrics, "monitorUptimeSeconds")));
            lblProcessors.setText("Processors: " + nz(SessionContext.value(metrics, "availableProcessors")));
            lblPendingAudit.setText("Pending audit entries: " + nz(SessionContext.value(metrics, "pendingAuditEntries")));
            lblActiveAlerts.setText(nz(SessionContext.value(metrics, "activeAlerts")));
            String threshold = SessionContext.value(metrics, "alertThresholdMs");
            if (threshold != null) {
                try {
                    spnAlertThreshold.setValue(Integer.parseInt(threshold));
                } catch (IllegalArgumentException ignored) {
                    // leave the spinner as it is
                }
            }
            DefaultTableModel m = (DefaultTableModel) tblServiceHealth.getModel();
            for (int r = 0; r < m.getRowCount(); r++) {
                String ms = SessionContext.value(metrics, m.getValueAt(r, 0) + "_responseTimeMs");
                m.setValueAt(ms == null ? "-" : ms + " ms", r, 2);
            }
        }, error -> mainFrame.showError(null, error));
    }

    // =====================================================
    // Alerts and errors
    // =====================================================

    private void loadAlerts() {
        EventifyWorker.run(this, () -> SessionContext.get().health().getActiveAlerts(sid()), rows -> {
            alerts.clear();
            DefaultTableModel m = (DefaultTableModel) tblActiveAlerts.getModel();
            m.setRowCount(0);
            for (ArrayList<KeyValuePair<String, String>> a : rows) {
                String id = SessionContext.value(a, "alertId");
                KeyValuePair.put(alerts, id, a);
                m.addRow(new Object[] { id, v(a, "serviceName"), v(a, "reason"), v(a, "status"),
                    AdminDashboardPanel.time(SessionContext.value(a, "occurredAt")) });
            }
            lblAlertCount.setText(rows.size() + " active alert(s)");
            txtAlertDetails.setText("");
        }, error -> mainFrame.showError(null, error), btnRefreshAlerts, btnResolveAlert);
    }

    private void loadErrors() {
        EventifyWorker.run(this, () -> SessionContext.get().health().getErrorLog(sid()), rows -> {
            allErrors = rows;
            showErrors();
        }, error -> mainFrame.showError(null, error), btnRefreshErrors);
    }

    private void showErrors() {
        String filter = txtErrorServiceFilter.getText().trim().toLowerCase();
        errors.clear();
        DefaultTableModel m = (DefaultTableModel) tblErrorHistory.getModel();
        m.setRowCount(0);
        for (ArrayList<KeyValuePair<String, String>> e : allErrors) {
            String service = v(e, "serviceName");
            if (!filter.isEmpty() && !service.toLowerCase().contains(filter)) {
                continue;
            }
            String id = SessionContext.value(e, "errorId");
            KeyValuePair.put(errors, id, e);
            m.addRow(new Object[] { id, service, v(e, "errorType"), v(e, "reason"),
                AdminDashboardPanel.time(SessionContext.value(e, "occurredAt")) });
        }
        lblErrorCount.setText(m.getRowCount() + " error record(s)");
        txtErrorDetails.setText("");
    }

    // =====================================================
    // Helpers
    // =====================================================

    private static ArrayList<KeyValuePair<String, String>> selected(
            javax.swing.JTable table, ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>> rows) {
        int view = table.getSelectedRow();
        if (view < 0) {
            return null;
        }
        Object id = table.getModel().getValueAt(table.convertRowIndexToModel(view), 0);
        return KeyValuePair.valueOf(rows, String.valueOf(id));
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

    private static String uptime(String seconds) {
        try {
            long s = Long.parseLong(seconds);
            return (s / 3600) + "h " + (s % 3600 / 60) + "m " + (s % 60) + "s";
        } catch (NumberFormatException e) {
            return "unavailable";
        }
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

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel activeAlertsCard;
    private javax.swing.JPanel activeAlertsPanel;
    private javax.swing.JPanel alertActionsPanel;
    private javax.swing.JPanel alertDetailsCard;
    private javax.swing.JPanel alertsHeaderPanel;
    private javax.swing.JPanel alertsTableCard;
    private javax.swing.JButton btnHealthCheck;
    private javax.swing.JButton btnRefreshAlerts;
    private javax.swing.JButton btnRefreshErrors;
    private javax.swing.JButton btnResolveAlert;
    private javax.swing.JButton btnSearchErrors;
    private javax.swing.JButton btnUpdateThreshold;
    private javax.swing.JPanel errorDetailsCard;
    private javax.swing.JPanel errorFilterCard;
    private javax.swing.JPanel errorHeaderPanel;
    private javax.swing.JPanel errorHistoryPanel;
    private javax.swing.JPanel errorTableCard;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JPanel healthStatsPanel;
    private javax.swing.JPanel healthyServicesCard;
    private javax.swing.JLabel lblActiveAlerts;
    private javax.swing.JLabel lblActiveAlertsCaption;
    private javax.swing.JLabel lblAlertCount;
    private javax.swing.JLabel lblAlertDetailsTitle;
    private javax.swing.JLabel lblAlertsTitle;
    private javax.swing.JLabel lblErrorCount;
    private javax.swing.JLabel lblErrorDetailsTitle;
    private javax.swing.JLabel lblErrorFilterCaption;
    private javax.swing.JLabel lblErrorTitle;
    private javax.swing.JLabel lblHealthyServices;
    private javax.swing.JLabel lblHealthyServicesCaption;
    private javax.swing.JLabel lblHeapMemory;
    private javax.swing.JLabel lblLastChecked;
    private javax.swing.JLabel lblOverallStatus;
    private javax.swing.JLabel lblPendingAudit;
    private javax.swing.JLabel lblProcessors;
    private javax.swing.JLabel lblResourcesTitle;
    private javax.swing.JLabel lblServiceHealthTitle;
    private javax.swing.JLabel lblThresholdCaption;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTotalServices;
    private javax.swing.JLabel lblTotalServicesCaption;
    private javax.swing.JLabel lblUnavailableCaption;
    private javax.swing.JLabel lblUnavailableServices;
    private javax.swing.JLabel lblUptime;
    private javax.swing.JPanel overviewLowerPanel;
    private javax.swing.JPanel overviewPanel;
    private javax.swing.JProgressBar progressHeapMemory;
    private javax.swing.JPanel resourcesCard;
    private javax.swing.JPanel resourcesFiller;
    private javax.swing.JScrollPane scrActiveAlerts;
    private javax.swing.JScrollPane scrAlertDetails;
    private javax.swing.JScrollPane scrErrorDetails;
    private javax.swing.JScrollPane scrErrorHistory;
    private javax.swing.JScrollPane scrServiceHealth;
    private javax.swing.JSeparator sepThreshold;
    private javax.swing.JPanel serviceHealthCard;
    private javax.swing.JSpinner spnAlertThreshold;
    private javax.swing.JTabbedPane tabSystemHealth;
    private javax.swing.JTable tblActiveAlerts;
    private javax.swing.JTable tblErrorHistory;
    private javax.swing.JTable tblServiceHealth;
    private javax.swing.JPanel totalServicesCard;
    private javax.swing.JTextArea txtAlertDetails;
    private javax.swing.JTextArea txtErrorDetails;
    private javax.swing.JTextField txtErrorServiceFilter;
    private javax.swing.JPanel unavailableCard;
    // End of variables declaration//GEN-END:variables
}
