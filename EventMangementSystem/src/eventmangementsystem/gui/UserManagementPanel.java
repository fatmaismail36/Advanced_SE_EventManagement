package eventmangementsystem.gui;

import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 * UserManagementPanel (GUI 6 - Nany): user accounts, role assignments and
 * role permissions.
 *
 * Talks to RemoteAdministrationService, which uses UserAccountManager,
 * RolePermissionManager, UserRepository and RolePermissionRepository on the
 * server. Rows are identified by their real user ID, never by row number.
 * The server enforces every rule (status transitions, Super Admin
 * protection, allowed role/permission combinations).
 *
 * @author Nany
 */
public class UserManagementPanel extends javax.swing.JPanel implements NavigationManager.Page {

    private static final int COL_ID = 0;

    private MainFrame mainFrame;
    private final List<String> roleUserIds = new ArrayList<>();   // parallel to cmbRoleUser
    private boolean loadingCombo;

    /** Creates the panel. No server call happens here. */
    public UserManagementPanel() {
        initComponents();
        UITheme.flatButtons(btnSearch, btnRefresh, btnSaveChanges, btnActivate, btnSuspend,
                btnDeactivate, btnClear, btnAssignRole, btnRemoveRole, btnRefreshRoles,
                btnGrantPermission, btnRevokePermission, btnRefreshPermissions, btnNewStaffAccount);
        UITheme.styleTable(tblUsers);
        UITheme.styleTable(tblRolePermissions);
        tblUsers.getColumnModel().getColumn(4).setCellRenderer(UITheme.statusRenderer());
        tblRolePermissions.getColumnModel().getColumn(1).setCellRenderer(UITheme.statusRenderer());
        lstAvailableRoles.setModel(new DefaultListModel<>());
        lstAssignedRoles.setModel(new DefaultListModel<>());

        tblUsers.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedUser();
            }
        });
        cmbRoleUser.addActionListener(e -> {
            if (!loadingCombo) {
                loadUserRoles();
            }
        });
        cmbPermissionRole.addActionListener(e -> {
            if (!loadingCombo) {
                loadRolePermissions();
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
        tabUserManagement = new javax.swing.JTabbedPane();
        accountsPanel = new javax.swing.JPanel();
        detailsCard = new javax.swing.JPanel();
        lblAccountSection = new javax.swing.JLabel();
        lblFullNameCaption = new javax.swing.JLabel();
        lblEmailCaption = new javax.swing.JLabel();
        txtFullName = new javax.swing.JTextField();
        txtEmail = new javax.swing.JTextField();
        lblAccountTypeCaption = new javax.swing.JLabel();
        lblAccountStatusCaption = new javax.swing.JLabel();
        lblAccountType = new javax.swing.JLabel();
        lblAccountStatus = new javax.swing.JLabel();
        lblUserIdCaption = new javax.swing.JLabel();
        txtUserId = new javax.swing.JTextField();
        accountActionsPanel = new javax.swing.JPanel();
        btnSaveChanges = new javax.swing.JButton();
        btnActivate = new javax.swing.JButton();
        btnSuspend = new javax.swing.JButton();
        btnDeactivate = new javax.swing.JButton();
        btnClear = new javax.swing.JButton();
        usersCard = new javax.swing.JPanel();
        lblUsersSection = new javax.swing.JLabel();
        searchPanel = new javax.swing.JPanel();
        txtSearch = new javax.swing.JTextField();
        cmbStatusFilter = new javax.swing.JComboBox<>();
        btnSearch = new javax.swing.JButton();
        btnRefresh = new javax.swing.JButton();
        btnNewStaffAccount = new javax.swing.JButton();
        scrUsers = new javax.swing.JScrollPane();
        tblUsers = new javax.swing.JTable();
        roleAssignmentsPanel = new javax.swing.JPanel();
        roleAssignmentCard = new javax.swing.JPanel();
        lblRoleSection = new javax.swing.JLabel();
        lblRoleUserCaption = new javax.swing.JLabel();
        cmbRoleUser = new javax.swing.JComboBox<>();
        btnRefreshRoles = new javax.swing.JButton();
        lblRoleUserDetails = new javax.swing.JLabel();
        lblAvailableRolesCaption = new javax.swing.JLabel();
        lblAssignedRolesCaption = new javax.swing.JLabel();
        scrAvailableRoles = new javax.swing.JScrollPane();
        lstAvailableRoles = new javax.swing.JList<>();
        roleButtonsPanel = new javax.swing.JPanel();
        btnAssignRole = new javax.swing.JButton();
        btnRemoveRole = new javax.swing.JButton();
        scrAssignedRoles = new javax.swing.JScrollPane();
        lstAssignedRoles = new javax.swing.JList<>();
        lblRoleNote = new javax.swing.JLabel();
        rolePermissionsPanel = new javax.swing.JPanel();
        rolePermissionCard = new javax.swing.JPanel();
        lblPermissionSection = new javax.swing.JLabel();
        lblPermissionRoleCaption = new javax.swing.JLabel();
        cmbPermissionRole = new javax.swing.JComboBox<>();
        btnRefreshPermissions = new javax.swing.JButton();
        scrRolePermissions = new javax.swing.JScrollPane();
        tblRolePermissions = new javax.swing.JTable();
        permissionActionsPanel = new javax.swing.JPanel();
        btnGrantPermission = new javax.swing.JButton();
        btnRevokePermission = new javax.swing.JButton();
        lblPermissionNote = new javax.swing.JLabel();

        setBackground(new java.awt.Color(240, 240, 240));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 24, 28));
        setLayout(new java.awt.BorderLayout());

        headerPanel.setBackground(new java.awt.Color(240, 240, 240));
        headerPanel.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("SansSerif", 1, 26)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(33, 76, 161));
        lblTitle.setText("User Management");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        headerPanel.add(lblTitle, gridBagConstraints);

        lblSubtitle.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(100, 116, 139));
        lblSubtitle.setText("Manage user accounts and access permissions");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 12, 0);
        headerPanel.add(lblSubtitle, gridBagConstraints);

        add(headerPanel, java.awt.BorderLayout.NORTH);

        tabUserManagement.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N

        accountsPanel.setBackground(new java.awt.Color(240, 240, 240));
        accountsPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));
        accountsPanel.setLayout(new java.awt.GridBagLayout());

        detailsCard.setBackground(new java.awt.Color(255, 255, 255));
        detailsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        detailsCard.setLayout(new java.awt.GridBagLayout());

        lblAccountSection.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblAccountSection.setForeground(new java.awt.Color(162, 61, 181));
        lblAccountSection.setText("Account information");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        detailsCard.add(lblAccountSection, gridBagConstraints);

        lblFullNameCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblFullNameCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblFullNameCaption.setText("Full name");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 12);
        detailsCard.add(lblFullNameCaption, gridBagConstraints);

        lblEmailCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblEmailCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblEmailCaption.setText("Email address");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 12);
        detailsCard.add(lblEmailCaption, gridBagConstraints);

        txtFullName.setColumns(20);
        txtFullName.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtFullName.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 12);
        detailsCard.add(txtFullName, gridBagConstraints);

        txtEmail.setColumns(20);
        txtEmail.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtEmail.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 12);
        detailsCard.add(txtEmail, gridBagConstraints);

        lblAccountTypeCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblAccountTypeCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblAccountTypeCaption.setText("Account type");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 12);
        detailsCard.add(lblAccountTypeCaption, gridBagConstraints);

        lblAccountStatusCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblAccountStatusCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblAccountStatusCaption.setText("Account status");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 12);
        detailsCard.add(lblAccountStatusCaption, gridBagConstraints);

        lblAccountType.setBackground(new java.awt.Color(247, 247, 247));
        lblAccountType.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblAccountType.setForeground(new java.awt.Color(51, 51, 51));
        lblAccountType.setText(" ");
        lblAccountType.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(7, 8, 7, 8)));
        lblAccountType.setOpaque(true);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 12);
        detailsCard.add(lblAccountType, gridBagConstraints);

        lblAccountStatus.setBackground(new java.awt.Color(247, 247, 247));
        lblAccountStatus.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblAccountStatus.setForeground(new java.awt.Color(51, 51, 51));
        lblAccountStatus.setText(" ");
        lblAccountStatus.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(7, 8, 7, 8)));
        lblAccountStatus.setOpaque(true);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 12);
        detailsCard.add(lblAccountStatus, gridBagConstraints);

        lblUserIdCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblUserIdCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblUserIdCaption.setText("User ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 12);
        detailsCard.add(lblUserIdCaption, gridBagConstraints);

        txtUserId.setColumns(20);
        txtUserId.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtUserId.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtUserId.setEditable(false);
        txtUserId.setBackground(new java.awt.Color(247, 247, 247));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 12);
        detailsCard.add(txtUserId, gridBagConstraints);

        accountActionsPanel.setBackground(new java.awt.Color(255, 255, 255));
        accountActionsPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));

        btnSaveChanges.setBackground(new java.awt.Color(76, 175, 80));
        btnSaveChanges.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnSaveChanges.setForeground(new java.awt.Color(255, 255, 255));
        btnSaveChanges.setText("Save changes");
        btnSaveChanges.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnSaveChanges.setBorderPainted(false);
        btnSaveChanges.setFocusPainted(false);
        btnSaveChanges.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveChangesActionPerformed(evt);
            }
        });
        accountActionsPanel.add(btnSaveChanges);

        btnActivate.setBackground(new java.awt.Color(52, 152, 219));
        btnActivate.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnActivate.setForeground(new java.awt.Color(255, 255, 255));
        btnActivate.setText("Activate");
        btnActivate.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnActivate.setBorderPainted(false);
        btnActivate.setFocusPainted(false);
        btnActivate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnActivateActionPerformed(evt);
            }
        });
        accountActionsPanel.add(btnActivate);

        btnSuspend.setBackground(new java.awt.Color(240, 161, 43));
        btnSuspend.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnSuspend.setForeground(new java.awt.Color(255, 255, 255));
        btnSuspend.setText("Suspend");
        btnSuspend.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnSuspend.setBorderPainted(false);
        btnSuspend.setFocusPainted(false);
        btnSuspend.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSuspendActionPerformed(evt);
            }
        });
        accountActionsPanel.add(btnSuspend);

        btnDeactivate.setBackground(new java.awt.Color(220, 38, 38));
        btnDeactivate.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnDeactivate.setForeground(new java.awt.Color(255, 255, 255));
        btnDeactivate.setText("Deactivate");
        btnDeactivate.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnDeactivate.setBorderPainted(false);
        btnDeactivate.setFocusPainted(false);
        btnDeactivate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeactivateActionPerformed(evt);
            }
        });
        accountActionsPanel.add(btnDeactivate);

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
        accountActionsPanel.add(btnClear);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(14, 0, 0, 0);
        detailsCard.add(accountActionsPanel, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        accountsPanel.add(detailsCard, gridBagConstraints);

        usersCard.setBackground(new java.awt.Color(255, 255, 255));
        usersCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        usersCard.setLayout(new java.awt.GridBagLayout());

        lblUsersSection.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblUsersSection.setForeground(new java.awt.Color(33, 76, 161));
        lblUsersSection.setText("Registered users");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        usersCard.add(lblUsersSection, gridBagConstraints);

        searchPanel.setBackground(new java.awt.Color(255, 255, 255));
        searchPanel.setLayout(new java.awt.GridBagLayout());

        txtSearch.setColumns(24);
        txtSearch.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtSearch.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        searchPanel.add(txtSearch, gridBagConstraints);

        cmbStatusFilter.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmbStatusFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All statuses", "ACTIVE", "INACTIVE", "SUSPENDED" }));
        cmbStatusFilter.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbStatusFilterActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(0, 8, 0, 0);
        searchPanel.add(cmbStatusFilter, gridBagConstraints);

        btnSearch.setBackground(new java.awt.Color(52, 152, 219));
        btnSearch.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnSearch.setForeground(new java.awt.Color(255, 255, 255));
        btnSearch.setText("Search");
        btnSearch.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnSearch.setBorderPainted(false);
        btnSearch.setFocusPainted(false);
        btnSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(0, 8, 0, 0);
        searchPanel.add(btnSearch, gridBagConstraints);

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
        gridBagConstraints.insets = new java.awt.Insets(0, 8, 0, 0);
        searchPanel.add(btnRefresh, gridBagConstraints);

        btnNewStaffAccount.setBackground(new java.awt.Color(162, 61, 181));
        btnNewStaffAccount.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnNewStaffAccount.setForeground(new java.awt.Color(255, 255, 255));
        btnNewStaffAccount.setText("New staff account");
        btnNewStaffAccount.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnNewStaffAccount.setBorderPainted(false);
        btnNewStaffAccount.setFocusPainted(false);
        btnNewStaffAccount.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewStaffAccountActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.insets = new java.awt.Insets(0, 8, 0, 0);
        searchPanel.add(btnNewStaffAccount, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        usersCard.add(searchPanel, gridBagConstraints);

        scrUsers.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrUsers.setPreferredSize(new java.awt.Dimension(700, 220));
        tblUsers.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblUsers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "User ID", "Full name", "Email address", "Account type", "Status", "Created", "Roles"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblUsers.setFillsViewportHeight(true);
        tblUsers.setRowHeight(32);
        scrUsers.setViewportView(tblUsers);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        usersCard.add(scrUsers, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(14, 0, 0, 0);
        accountsPanel.add(usersCard, gridBagConstraints);

        tabUserManagement.addTab("User Accounts", accountsPanel);

        roleAssignmentsPanel.setBackground(new java.awt.Color(240, 240, 240));
        roleAssignmentsPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));
        roleAssignmentsPanel.setLayout(new java.awt.GridBagLayout());

        roleAssignmentCard.setBackground(new java.awt.Color(255, 255, 255));
        roleAssignmentCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        roleAssignmentCard.setLayout(new java.awt.GridBagLayout());

        lblRoleSection.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblRoleSection.setForeground(new java.awt.Color(162, 61, 181));
        lblRoleSection.setText("Role assignments");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        roleAssignmentCard.add(lblRoleSection, gridBagConstraints);

        lblRoleUserCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblRoleUserCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblRoleUserCaption.setText("User");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        roleAssignmentCard.add(lblRoleUserCaption, gridBagConstraints);

        cmbRoleUser.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        roleAssignmentCard.add(cmbRoleUser, gridBagConstraints);

        btnRefreshRoles.setBackground(new java.awt.Color(255, 255, 255));
        btnRefreshRoles.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRefreshRoles.setForeground(new java.awt.Color(33, 76, 161));
        btnRefreshRoles.setText("Refresh");
        btnRefreshRoles.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 15, 8, 15)));
        btnRefreshRoles.setBorderPainted(true);
        btnRefreshRoles.setFocusPainted(false);
        btnRefreshRoles.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRefreshRolesActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 8, 0, 0);
        roleAssignmentCard.add(btnRefreshRoles, gridBagConstraints);

        lblRoleUserDetails.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblRoleUserDetails.setForeground(new java.awt.Color(100, 116, 139));
        lblRoleUserDetails.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 10, 0);
        roleAssignmentCard.add(lblRoleUserDetails, gridBagConstraints);

        lblAvailableRolesCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblAvailableRolesCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblAvailableRolesCaption.setText("Available roles");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        roleAssignmentCard.add(lblAvailableRolesCaption, gridBagConstraints);

        lblAssignedRolesCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblAssignedRolesCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblAssignedRolesCaption.setText("Assigned roles");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        roleAssignmentCard.add(lblAssignedRolesCaption, gridBagConstraints);

        scrAvailableRoles.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrAvailableRoles.setPreferredSize(new java.awt.Dimension(240, 220));
        lstAvailableRoles.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lstAvailableRoles.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrAvailableRoles.setViewportView(lstAvailableRoles);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        roleAssignmentCard.add(scrAvailableRoles, gridBagConstraints);

        roleButtonsPanel.setBackground(new java.awt.Color(255, 255, 255));
        roleButtonsPanel.setLayout(new java.awt.GridBagLayout());

        btnAssignRole.setBackground(new java.awt.Color(76, 175, 80));
        btnAssignRole.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnAssignRole.setForeground(new java.awt.Color(255, 255, 255));
        btnAssignRole.setText("Assign role  >");
        btnAssignRole.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnAssignRole.setBorderPainted(false);
        btnAssignRole.setFocusPainted(false);
        btnAssignRole.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAssignRoleActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        roleButtonsPanel.add(btnAssignRole, gridBagConstraints);

        btnRemoveRole.setBackground(new java.awt.Color(220, 38, 38));
        btnRemoveRole.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRemoveRole.setForeground(new java.awt.Color(255, 255, 255));
        btnRemoveRole.setText("<  Remove role");
        btnRemoveRole.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnRemoveRole.setBorderPainted(false);
        btnRemoveRole.setFocusPainted(false);
        btnRemoveRole.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRemoveRoleActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        roleButtonsPanel.add(btnRemoveRole, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.insets = new java.awt.Insets(0, 12, 0, 12);
        roleAssignmentCard.add(roleButtonsPanel, gridBagConstraints);

        scrAssignedRoles.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrAssignedRoles.setPreferredSize(new java.awt.Dimension(240, 220));
        lstAssignedRoles.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lstAssignedRoles.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrAssignedRoles.setViewportView(lstAssignedRoles);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        roleAssignmentCard.add(scrAssignedRoles, gridBagConstraints);

        lblRoleNote.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblRoleNote.setForeground(new java.awt.Color(100, 116, 139));
        lblRoleNote.setText("Roles must match the account type. SUPER_ADMIN cannot be removed.");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 0, 0, 0);
        roleAssignmentCard.add(lblRoleNote, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        roleAssignmentsPanel.add(roleAssignmentCard, gridBagConstraints);

        tabUserManagement.addTab("Role Assignments", roleAssignmentsPanel);

        rolePermissionsPanel.setBackground(new java.awt.Color(240, 240, 240));
        rolePermissionsPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));
        rolePermissionsPanel.setLayout(new java.awt.GridBagLayout());

        rolePermissionCard.setBackground(new java.awt.Color(255, 255, 255));
        rolePermissionCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        rolePermissionCard.setLayout(new java.awt.GridBagLayout());

        lblPermissionSection.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblPermissionSection.setForeground(new java.awt.Color(162, 61, 181));
        lblPermissionSection.setText("Role permissions");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        rolePermissionCard.add(lblPermissionSection, gridBagConstraints);

        lblPermissionRoleCaption.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblPermissionRoleCaption.setForeground(new java.awt.Color(51, 51, 51));
        lblPermissionRoleCaption.setText("Role");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        rolePermissionCard.add(lblPermissionRoleCaption, gridBagConstraints);

        cmbPermissionRole.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        rolePermissionCard.add(cmbPermissionRole, gridBagConstraints);

        btnRefreshPermissions.setBackground(new java.awt.Color(255, 255, 255));
        btnRefreshPermissions.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRefreshPermissions.setForeground(new java.awt.Color(33, 76, 161));
        btnRefreshPermissions.setText("Refresh");
        btnRefreshPermissions.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(210, 210, 210), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 15, 8, 15)));
        btnRefreshPermissions.setBorderPainted(true);
        btnRefreshPermissions.setFocusPainted(false);
        btnRefreshPermissions.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRefreshPermissionsActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.insets = new java.awt.Insets(0, 8, 0, 0);
        rolePermissionCard.add(btnRefreshPermissions, gridBagConstraints);

        scrRolePermissions.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)));
        scrRolePermissions.setPreferredSize(new java.awt.Dimension(500, 260));
        tblRolePermissions.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        tblRolePermissions.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Permission", "State"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblRolePermissions.setFillsViewportHeight(true);
        tblRolePermissions.setRowHeight(32);
        scrRolePermissions.setViewportView(tblRolePermissions);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 0, 10, 0);
        rolePermissionCard.add(scrRolePermissions, gridBagConstraints);

        permissionActionsPanel.setBackground(new java.awt.Color(255, 255, 255));
        permissionActionsPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));

        btnGrantPermission.setBackground(new java.awt.Color(76, 175, 80));
        btnGrantPermission.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnGrantPermission.setForeground(new java.awt.Color(255, 255, 255));
        btnGrantPermission.setText("Grant permission");
        btnGrantPermission.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnGrantPermission.setBorderPainted(false);
        btnGrantPermission.setFocusPainted(false);
        btnGrantPermission.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnGrantPermissionActionPerformed(evt);
            }
        });
        permissionActionsPanel.add(btnGrantPermission);

        btnRevokePermission.setBackground(new java.awt.Color(220, 38, 38));
        btnRevokePermission.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRevokePermission.setForeground(new java.awt.Color(255, 255, 255));
        btnRevokePermission.setText("Revoke permission");
        btnRevokePermission.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnRevokePermission.setBorderPainted(false);
        btnRevokePermission.setFocusPainted(false);
        btnRevokePermission.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRevokePermissionActionPerformed(evt);
            }
        });
        permissionActionsPanel.add(btnRevokePermission);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        rolePermissionCard.add(permissionActionsPanel, gridBagConstraints);

        lblPermissionNote.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblPermissionNote.setForeground(new java.awt.Color(100, 116, 139));
        lblPermissionNote.setText("Only permissions allowed by the role definition are listed.");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(8, 0, 0, 0);
        rolePermissionCard.add(lblPermissionNote, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        rolePermissionsPanel.add(rolePermissionCard, gridBagConstraints);

        tabUserManagement.addTab("Role Permissions", rolePermissionsPanel);

        add(tabUserManagement, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    // ---------------- Tab 1: User Accounts ----------------

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        loadUsers(txtSearch.getText().trim());
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        txtSearch.setText("");
        loadUsers("");
    }//GEN-LAST:event_btnRefreshActionPerformed

    private void cmbStatusFilterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbStatusFilterActionPerformed
        loadUsers(txtSearch.getText().trim());
    }//GEN-LAST:event_cmbStatusFilterActionPerformed

    private void btnSaveChangesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveChangesActionPerformed
        String id = selectedUserId();
        if (id == null) {
            return;
        }
        String name = txtFullName.getText().trim();
        String email = txtEmail.getText().trim();
        if (name.isEmpty() || email.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Full name and email address are required.");
            return;
        }
        accountAction("Profile saved.",
                () -> SessionContext.get().admin().updateUserProfile(sid(), id, name, email),
                "The profile could not be saved (invalid or already used email address).");
    }//GEN-LAST:event_btnSaveChangesActionPerformed

    private void btnActivateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnActivateActionPerformed
        String id = selectedUserId();
        if (id != null) {
            accountAction("Account activated.",
                    () -> SessionContext.get().admin().activateAccount(sid(), id),
                    "The account could not be activated.");
        }
    }//GEN-LAST:event_btnActivateActionPerformed

    private void btnSuspendActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSuspendActionPerformed
        String id = selectedUserId();
        if (id == null) {
            return;
        }
        String reason = JOptionPane.showInputDialog(this,
                "Suspend " + txtFullName.getText() + "?\nReason for the suspension:",
                "Suspend account", JOptionPane.WARNING_MESSAGE);
        if (reason == null) {
            return;
        }
        if (reason.isBlank()) {
            JOptionPane.showMessageDialog(this, "A reason is required to suspend an account.");
            return;
        }
        accountAction("Account suspended. Its open sessions were ended.",
                () -> SessionContext.get().admin().suspendAccount(sid(), id, reason.trim()),
                "The account could not be suspended.");
    }//GEN-LAST:event_btnSuspendActionPerformed

    private void btnDeactivateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeactivateActionPerformed
        String id = selectedUserId();
        if (id == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Deactivate " + txtFullName.getText() + "?\nThe account is kept but can no longer sign in.",
                "Deactivate account", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            accountAction("Account deactivated. Its open sessions were ended.",
                    () -> SessionContext.get().admin().deactivateAccount(sid(), id),
                    "The account could not be deactivated.");
        }
    }//GEN-LAST:event_btnDeactivateActionPerformed

    private void btnNewStaffAccountActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewStaffAccountActionPerformed
        CreateStaffAccountDialog dialog = new CreateStaffAccountDialog(
                (java.awt.Frame) javax.swing.SwingUtilities.getWindowAncestor(this), true);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        if (dialog.getCreatedUserId() == null) {
            return;
        }
        JOptionPane.showMessageDialog(this, "The " + dialog.getCreatedAccountLabel()
                + " account for " + dialog.getCreatedEmail() + " was created and is active.");
        selectAfterLoad = dialog.getCreatedUserId();
        txtSearch.setText(dialog.getCreatedEmail());
        loadUsers(dialog.getCreatedEmail());
        if (SessionContext.get().hasPermission("MANAGE_ROLES")) {
            loadRoleUsers();
        }
    }//GEN-LAST:event_btnNewStaffAccountActionPerformed

    private void btnClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearActionPerformed
        tblUsers.clearSelection();
        clearDetails();
    }//GEN-LAST:event_btnClearActionPerformed

    // ---------------- Tab 2: Role Assignments ----------------

    private void btnAssignRoleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAssignRoleActionPerformed
        String id = selectedRoleUserId();
        String role = lstAvailableRoles.getSelectedValue();
        if (id == null || role == null) {
            JOptionPane.showMessageDialog(this, "Select a user and an available role.");
            return;
        }
        roleAction(() -> SessionContext.get().admin().assignRole(sid(), id, role),
                "Role " + role + " assigned.",
                "Role " + role + " cannot be assigned to this account (it must match the account type).");
    }//GEN-LAST:event_btnAssignRoleActionPerformed

    private void btnRemoveRoleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRemoveRoleActionPerformed
        String id = selectedRoleUserId();
        String role = lstAssignedRoles.getSelectedValue();
        if (id == null || role == null) {
            JOptionPane.showMessageDialog(this, "Select a user and an assigned role.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Remove role " + role + "?",
                "Remove role", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            roleAction(() -> SessionContext.get().admin().removeRole(sid(), id, role),
                    "Role " + role + " removed.",
                    "Role " + role + " could not be removed (protected roles cannot be removed).");
        }
    }//GEN-LAST:event_btnRemoveRoleActionPerformed

    private void btnRefreshRolesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshRolesActionPerformed
        loadRoleUsers();
    }//GEN-LAST:event_btnRefreshRolesActionPerformed

    // ---------------- Tab 3: Role Permissions ----------------

    private void btnGrantPermissionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGrantPermissionActionPerformed
        permissionAction(true);
    }//GEN-LAST:event_btnGrantPermissionActionPerformed

    private void btnRevokePermissionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRevokePermissionActionPerformed
        permissionAction(false);
    }//GEN-LAST:event_btnRevokePermissionActionPerformed

    private void btnRefreshPermissionsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshPermissionsActionPerformed
        loadRoles();
    }//GEN-LAST:event_btnRefreshPermissionsActionPerformed

    // =====================================================
    // NavigationManager.Page
    // =====================================================

    @Override
    public void pageShown() {
        SessionContext s = SessionContext.get();
        boolean users = s.hasPermission("MANAGE_USERS");
        boolean roles = s.hasPermission("MANAGE_ROLES");
        tabUserManagement.setEnabledAt(0, users);
        tabUserManagement.setEnabledAt(1, roles);
        tabUserManagement.setEnabledAt(2, roles);
        if (!tabUserManagement.isEnabledAt(tabUserManagement.getSelectedIndex())) {
            tabUserManagement.setSelectedIndex(users ? 0 : 1);
        }
        btnNewStaffAccount.setVisible(users);
        if (users) {
            loadUsers(txtSearch.getText().trim());
        }
        if (roles) {
            loadRoleUsers();
            loadRoles();
        }
    }

    @Override
    public void clearSessionData() {
        model(tblUsers).setRowCount(0);
        model(tblRolePermissions).setRowCount(0);
        clearDetails();
        txtSearch.setText("");
        loadingCombo = true;
        cmbRoleUser.setModel(new DefaultComboBoxModel<>());
        cmbPermissionRole.setModel(new DefaultComboBoxModel<>());
        loadingCombo = false;
        roleUserIds.clear();
        listModel(lstAvailableRoles).clear();
        listModel(lstAssignedRoles).clear();
        lblRoleUserDetails.setText(" ");
    }

    // =====================================================
    // Tab 1 logic
    // =====================================================

    // A user to select once the table reloads (a newly created account)
    private String selectAfterLoad;

    private void loadUsers(String keyword) {
        String status = cmbStatusFilter.getSelectedIndex() <= 0 ? null : (String) cmbStatusFilter.getSelectedItem();
        lblUsersSection.setText("Registered users (loading...)");
        EventifyWorker.run(this, () -> SessionContext.get().admin().searchUsers(sid(), keyword), rows -> {
            String keep = selectAfterLoad != null ? selectAfterLoad : selectedUserIdQuiet();
            selectAfterLoad = null;
            DefaultTableModel m = model(tblUsers);
            m.setRowCount(0);
            for (ArrayList<KeyValuePair<String, String>> u : rows) {
                String st = SessionContext.value(u, "accountStatus");
                if (status != null && !status.equals(st)) {
                    continue;
                }
                m.addRow(new Object[] {
                    SessionContext.value(u, "userId"), SessionContext.value(u, "fullName"),
                    SessionContext.value(u, "email"), SessionContext.value(u, "accountType"), st,
                    shortDate(SessionContext.value(u, "createdAt")), SessionContext.value(u, "roles")
                });
            }
            lblUsersSection.setText("Registered users (" + m.getRowCount() + ")");
            reselect(keep);
        }, error -> {
            lblUsersSection.setText("Registered users (unavailable)");
            mainFrame.showError(null, error);
        }, btnSearch, btnRefresh);
    }

    private void showSelectedUser() {
        int view = tblUsers.getSelectedRow();
        if (view < 0) {
            clearDetails();
            return;
        }
        int row = tblUsers.convertRowIndexToModel(view);
        DefaultTableModel m = model(tblUsers);
        txtUserId.setText(str(m.getValueAt(row, 0)));
        txtFullName.setText(str(m.getValueAt(row, 1)));
        txtEmail.setText(str(m.getValueAt(row, 2)));
        lblAccountType.setText(str(m.getValueAt(row, 3)));
        UITheme.showStatus(lblAccountStatus, str(m.getValueAt(row, 4)));
        setAccountButtons(true);
    }

    private void clearDetails() {
        txtUserId.setText("");
        txtFullName.setText("");
        txtEmail.setText("");
        lblAccountType.setText(" ");
        lblAccountStatus.setText(" ");
        setAccountButtons(false);
    }

    private void setAccountButtons(boolean enabled) {
        for (javax.swing.JButton b : new javax.swing.JButton[] {
                btnSaveChanges, btnActivate, btnSuspend, btnDeactivate }) {
            b.setEnabled(enabled);
        }
    }

    private String selectedUserId() {
        String id = selectedUserIdQuiet();
        if (id == null) {
            JOptionPane.showMessageDialog(this, "Select a user in the table first.");
        }
        return id;
    }

    private String selectedUserIdQuiet() {
        String id = txtUserId.getText().trim();
        return id.isEmpty() ? null : id;
    }

    private void reselect(String userId) {
        if (userId == null) {
            clearDetails();
            return;
        }
        DefaultTableModel m = model(tblUsers);
        for (int r = 0; r < m.getRowCount(); r++) {
            if (userId.equals(m.getValueAt(r, COL_ID))) {
                int v = tblUsers.convertRowIndexToView(r);
                tblUsers.setRowSelectionInterval(v, v);
                showSelectedUser();
                return;
            }
        }
        clearDetails();
    }

    private void accountAction(String success, EventifyWorker.Task<Boolean> call, String refused) {
        EventifyWorker.run(this, call, ok -> {
            if (Boolean.TRUE.equals(ok)) {
                JOptionPane.showMessageDialog(this, success);
            } else {
                JOptionPane.showMessageDialog(this, refused, "Not changed", JOptionPane.WARNING_MESSAGE);
            }
            loadUsers(txtSearch.getText().trim());
        }, error -> mainFrame.showError(null, error),
                btnSaveChanges, btnActivate, btnSuspend, btnDeactivate);
    }

    // =====================================================
    // Tab 2 logic
    // =====================================================

    private void loadRoleUsers() {
        String keep = selectedRoleUserId();
        EventifyWorker.run(this, () -> SessionContext.get().admin().listUsers(sid()), rows -> {
            loadingCombo = true;
            roleUserIds.clear();
            DefaultComboBoxModel<String> m = new DefaultComboBoxModel<>();
            int select = -1;
            for (ArrayList<KeyValuePair<String, String>> u : rows) {
                String id = SessionContext.value(u, "userId");
                roleUserIds.add(id);
                m.addElement(SessionContext.value(u, "fullName") + "  <" + SessionContext.value(u, "email")
                        + ">  " + SessionContext.value(u, "accountType"));
                if (id.equals(keep)) {
                    select = roleUserIds.size() - 1;
                }
            }
            cmbRoleUser.setModel(m);
            cmbRoleUser.setSelectedIndex(select >= 0 ? select : (m.getSize() > 0 ? 0 : -1));
            loadingCombo = false;
            loadUserRoles();
        }, error -> mainFrame.showError(null, error), btnRefreshRoles);
    }

    private String selectedRoleUserId() {
        int i = cmbRoleUser.getSelectedIndex();
        return i < 0 || i >= roleUserIds.size() ? null : roleUserIds.get(i);
    }

    private void loadUserRoles() {
        String id = selectedRoleUserId();
        listModel(lstAvailableRoles).clear();
        listModel(lstAssignedRoles).clear();
        if (id == null) {
            lblRoleUserDetails.setText(" ");
            return;
        }
        lblRoleUserDetails.setText("User ID: " + id);
        EventifyWorker.run(this, () -> {
            ArrayList<String> all = SessionContext.get().admin().listRoles(sid());
            ArrayList<String> assigned = SessionContext.get().admin().getUserRoles(sid(), id);
            return new Object[] { all, assigned };
        }, r -> {
            @SuppressWarnings("unchecked")
            List<String> all = (List<String>) r[0];
            @SuppressWarnings("unchecked")
            List<String> assigned = (List<String>) r[1];
            for (String role : all) {
                (assigned.contains(role) ? listModel(lstAssignedRoles) : listModel(lstAvailableRoles)).addElement(role);
            }
        }, error -> mainFrame.showError(null, error), btnAssignRole, btnRemoveRole);
    }

    private void roleAction(EventifyWorker.Task<Boolean> call, String success, String refused) {
        EventifyWorker.run(this, call, ok -> {
            JOptionPane.showMessageDialog(this, Boolean.TRUE.equals(ok) ? success : refused);
            loadUserRoles();
            loadUsers(txtSearch.getText().trim());
        }, error -> mainFrame.showError(null, error), btnAssignRole, btnRemoveRole);
    }

    // =====================================================
    // Tab 3 logic
    // =====================================================

    private void loadRoles() {
        Object keep = cmbPermissionRole.getSelectedItem();
        EventifyWorker.run(this, () -> SessionContext.get().admin().listRoles(sid()), roles -> {
            loadingCombo = true;
            cmbPermissionRole.setModel(new DefaultComboBoxModel<>(roles.toArray(new String[0])));
            if (keep != null && roles.contains(keep)) {
                cmbPermissionRole.setSelectedItem(keep);
            }
            loadingCombo = false;
            loadRolePermissions();
        }, error -> mainFrame.showError(null, error), btnRefreshPermissions);
    }

    private void loadRolePermissions() {
        String role = (String) cmbPermissionRole.getSelectedItem();
        model(tblRolePermissions).setRowCount(0);
        if (role == null) {
            return;
        }
        EventifyWorker.run(this, () -> SessionContext.get().admin().getRolePermissionStates(sid(), role), states -> {
            DefaultTableModel m = model(tblRolePermissions);
            m.setRowCount(0);
            for (KeyValuePair<String, String> p : states) {
                m.addRow(new Object[] { p.getKey(), p.getValue() });
            }
        }, error -> mainFrame.showError(null, error), btnGrantPermission, btnRevokePermission);
    }

    private void permissionAction(boolean grant) {
        String role = (String) cmbPermissionRole.getSelectedItem();
        int view = tblRolePermissions.getSelectedRow();
        if (role == null || view < 0) {
            JOptionPane.showMessageDialog(this, "Select a role and a permission first.");
            return;
        }
        String permission = str(model(tblRolePermissions).getValueAt(
                tblRolePermissions.convertRowIndexToModel(view), 0));
        EventifyWorker.run(this, () -> grant
                ? SessionContext.get().admin().grantPermission(sid(), role, permission)
                : SessionContext.get().admin().revokePermission(sid(), role, permission), ok -> {
            JOptionPane.showMessageDialog(this, Boolean.TRUE.equals(ok)
                    ? permission + (grant ? " granted to " : " revoked from ") + role + "."
                    : "The change was refused (permissions must stay within the role definition; "
                    + "SUPER_ADMIN permissions cannot be revoked).");
            loadRolePermissions();
        }, error -> mainFrame.showError(null, error), btnGrantPermission, btnRevokePermission);
    }

    // =====================================================
    // Helpers
    // =====================================================

    private static String sid() {
        return SessionContext.get().getSessionId();
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private static String shortDate(String iso) {
        return iso == null || iso.length() < 10 ? str(iso) : iso.substring(0, 10);
    }

    private static DefaultTableModel model(javax.swing.JTable t) {
        return (DefaultTableModel) t.getModel();
    }

    private static DefaultListModel<String> listModel(javax.swing.JList<String> l) {
        return (DefaultListModel<String>) l.getModel();
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel accountActionsPanel;
    private javax.swing.JPanel accountsPanel;
    private javax.swing.JButton btnActivate;
    private javax.swing.JButton btnAssignRole;
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnDeactivate;
    private javax.swing.JButton btnGrantPermission;
    private javax.swing.JButton btnNewStaffAccount;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnRefreshPermissions;
    private javax.swing.JButton btnRefreshRoles;
    private javax.swing.JButton btnRemoveRole;
    private javax.swing.JButton btnRevokePermission;
    private javax.swing.JButton btnSaveChanges;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnSuspend;
    private javax.swing.JComboBox<String> cmbPermissionRole;
    private javax.swing.JComboBox<String> cmbRoleUser;
    private javax.swing.JComboBox<String> cmbStatusFilter;
    private javax.swing.JPanel detailsCard;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JLabel lblAccountSection;
    private javax.swing.JLabel lblAccountStatus;
    private javax.swing.JLabel lblAccountStatusCaption;
    private javax.swing.JLabel lblAccountType;
    private javax.swing.JLabel lblAccountTypeCaption;
    private javax.swing.JLabel lblAssignedRolesCaption;
    private javax.swing.JLabel lblAvailableRolesCaption;
    private javax.swing.JLabel lblEmailCaption;
    private javax.swing.JLabel lblFullNameCaption;
    private javax.swing.JLabel lblPermissionNote;
    private javax.swing.JLabel lblPermissionRoleCaption;
    private javax.swing.JLabel lblPermissionSection;
    private javax.swing.JLabel lblRoleNote;
    private javax.swing.JLabel lblRoleSection;
    private javax.swing.JLabel lblRoleUserCaption;
    private javax.swing.JLabel lblRoleUserDetails;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblUserIdCaption;
    private javax.swing.JLabel lblUsersSection;
    private javax.swing.JList<String> lstAssignedRoles;
    private javax.swing.JList<String> lstAvailableRoles;
    private javax.swing.JPanel permissionActionsPanel;
    private javax.swing.JPanel roleAssignmentCard;
    private javax.swing.JPanel roleAssignmentsPanel;
    private javax.swing.JPanel roleButtonsPanel;
    private javax.swing.JPanel rolePermissionCard;
    private javax.swing.JPanel rolePermissionsPanel;
    private javax.swing.JScrollPane scrAssignedRoles;
    private javax.swing.JScrollPane scrAvailableRoles;
    private javax.swing.JScrollPane scrRolePermissions;
    private javax.swing.JScrollPane scrUsers;
    private javax.swing.JPanel searchPanel;
    private javax.swing.JTabbedPane tabUserManagement;
    private javax.swing.JTable tblRolePermissions;
    private javax.swing.JTable tblUsers;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtFullName;
    private javax.swing.JTextField txtSearch;
    private javax.swing.JTextField txtUserId;
    private javax.swing.JPanel usersCard;
    // End of variables declaration//GEN-END:variables
}
