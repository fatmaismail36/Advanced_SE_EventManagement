package eventmangementsystem.gui;

import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * CreateStaffAccountDialog (Nany, admin): creates an entrance staff or event
 * organizer account.
 *
 * Public sign-up only makes attendee accounts, so staff accounts are made
 * here by an administrator with MANAGE_USERS. The server
 * (RemoteAdministrationService.createStaffAccount) hashes the password,
 * stores the account as ACTIVE, assigns the matching role and writes an
 * audit entry. The password is never shown or stored by this window.
 *
 * @author Nany
 */
public class CreateStaffAccountDialog extends javax.swing.JDialog {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private int minPasswordLength = 1;     // replaced by the server's policy
    private int maxPasswordLength = 1024;
    private String createdUserId;
    private String createdEmail;
    private String createdAccountLabel;

    /** For NetBeans and tests: an unowned modal dialog. */
    public CreateStaffAccountDialog() {
        this(null, true);
    }

    public CreateStaffAccountDialog(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        UITheme.flatButtons(btnCreateAccount, btnCancel);
        getRootPane().setDefaultButton(btnCreateAccount);
        updateOrganizationField();
    }

    /** Loads the real password policy when the dialog is shown (not at design time). */
    @Override
    public void addNotify() {
        super.addNotify();
        loadPolicy();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        java.awt.GridBagConstraints gridBagConstraints;

        headerPanel = new javax.swing.JPanel();
        lblHeading = new javax.swing.JLabel();
        formPanel = new javax.swing.JPanel();
        lblAccountType = new javax.swing.JLabel();
        cmbAccountType = new javax.swing.JComboBox<>();
        lblFullName = new javax.swing.JLabel();
        txtFullName = new javax.swing.JTextField();
        lblEmail = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        lblOrganization = new javax.swing.JLabel();
        txtOrganization = new javax.swing.JTextField();
        lblPassword = new javax.swing.JLabel();
        txtPassword = new javax.swing.JPasswordField();
        lblPasswordHint = new javax.swing.JLabel();
        lblConfirmPassword = new javax.swing.JLabel();
        txtConfirmPassword = new javax.swing.JPasswordField();
        lblPolicy = new javax.swing.JLabel();
        lblStatus = new javax.swing.JLabel();
        btnCreateAccount = new javax.swing.JButton();
        btnCancel = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("New staff account");
        setBackground(new java.awt.Color(255, 255, 255));
        setPreferredSize(new java.awt.Dimension(460, 800));
        getContentPane().setLayout(new java.awt.BorderLayout());

        headerPanel.setBackground(new java.awt.Color(156, 181, 205));
        headerPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 20, 18, 20));
        headerPanel.setLayout(new java.awt.BorderLayout());

        lblHeading.setFont(new java.awt.Font("SansSerif", 1, 20)); // NOI18N
        lblHeading.setForeground(new java.awt.Color(33, 76, 161));
        lblHeading.setText("New staff account");
        lblHeading.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        headerPanel.add(lblHeading, java.awt.BorderLayout.CENTER);

        getContentPane().add(headerPanel, java.awt.BorderLayout.NORTH);

        formPanel.setBackground(new java.awt.Color(255, 255, 255));
        formPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 24, 18, 24));
        formPanel.setLayout(new java.awt.GridBagLayout());

        lblAccountType.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblAccountType.setForeground(new java.awt.Color(51, 51, 51));
        lblAccountType.setText("Account type");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblAccountType, gridBagConstraints);

        cmbAccountType.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmbAccountType.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Entrance staff", "Event organizer" }));
        cmbAccountType.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbAccountTypeActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(cmbAccountType, gridBagConstraints);

        lblFullName.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblFullName.setForeground(new java.awt.Color(51, 51, 51));
        lblFullName.setText("Full name");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblFullName, gridBagConstraints);

        txtFullName.setColumns(26);
        txtFullName.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtFullName.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtFullName, gridBagConstraints);

        lblEmail.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblEmail.setForeground(new java.awt.Color(51, 51, 51));
        lblEmail.setText("Email address");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblEmail, gridBagConstraints);

        txtEmail.setColumns(26);
        txtEmail.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtEmail.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtEmail, gridBagConstraints);

        lblOrganization.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblOrganization.setForeground(new java.awt.Color(51, 51, 51));
        lblOrganization.setText("Organization name");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblOrganization, gridBagConstraints);

        txtOrganization.setColumns(26);
        txtOrganization.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtOrganization.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtOrganization, gridBagConstraints);

        lblPassword.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblPassword.setForeground(new java.awt.Color(51, 51, 51));
        lblPassword.setText("Temporary password");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblPassword, gridBagConstraints);

        txtPassword.setColumns(26);
        txtPassword.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtPassword.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtPassword, gridBagConstraints);

        lblPasswordHint.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblPasswordHint.setForeground(new java.awt.Color(100, 116, 139));
        lblPasswordHint.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(-6, 0, 8, 0);
        formPanel.add(lblPasswordHint, gridBagConstraints);

        lblConfirmPassword.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblConfirmPassword.setForeground(new java.awt.Color(51, 51, 51));
        lblConfirmPassword.setText("Confirm password");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblConfirmPassword, gridBagConstraints);

        txtConfirmPassword.setColumns(26);
        txtConfirmPassword.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtConfirmPassword.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtConfirmPassword, gridBagConstraints);

        lblPolicy.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblPolicy.setForeground(new java.awt.Color(100, 116, 139));
        lblPolicy.setText("<html>The account is created ACTIVE with the matching role. Give the password to the person privately; it is never shown again.</html>");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(2, 0, 6, 0);
        formPanel.add(lblPolicy, gridBagConstraints);

        lblStatus.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(220, 38, 38));
        lblStatus.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 14;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        formPanel.add(lblStatus, gridBagConstraints);

        btnCreateAccount.setBackground(new java.awt.Color(76, 175, 80));
        btnCreateAccount.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnCreateAccount.setForeground(new java.awt.Color(255, 255, 255));
        btnCreateAccount.setText("Create account");
        btnCreateAccount.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnCreateAccount.setBorderPainted(false);
        btnCreateAccount.setFocusPainted(false);
        btnCreateAccount.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCreateAccountActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 15;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        formPanel.add(btnCreateAccount, gridBagConstraints);

        btnCancel.setBackground(new java.awt.Color(96, 125, 139));
        btnCancel.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnCancel.setForeground(new java.awt.Color(255, 255, 255));
        btnCancel.setText("Cancel");
        btnCancel.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnCancel.setBorderPainted(false);
        btnCancel.setFocusPainted(false);
        btnCancel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 16;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        formPanel.add(btnCancel, gridBagConstraints);

        getContentPane().add(formPanel, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void cmbAccountTypeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbAccountTypeActionPerformed
        updateOrganizationField();
    }//GEN-LAST:event_cmbAccountTypeActionPerformed

    private void btnCreateAccountActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCreateAccountActionPerformed
        createAccount();
    }//GEN-LAST:event_btnCreateAccountActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        dispose();
    }//GEN-LAST:event_btnCancelActionPerformed

    /** The new account's user ID, or null when nothing was created. */
    public String getCreatedUserId() {
        return createdUserId;
    }

    public String getCreatedEmail() {
        return createdEmail;
    }

    /** "entrance staff" or "event organizer". */
    public String getCreatedAccountLabel() {
        return createdAccountLabel;
    }

    private boolean isOrganizer() {
        return cmbAccountType.getSelectedIndex() == 1;
    }

    private void updateOrganizationField() {
        boolean organizer = isOrganizer();
        lblOrganization.setVisible(organizer);
        txtOrganization.setVisible(organizer);
        if (!organizer) {
            txtOrganization.setText("");
        }
        formPanel.revalidate();
    }

    private void loadPolicy() {
        EventifyWorker.run(this, () -> SessionContext.get().auth().getAccountPolicy(), policy -> {
            try {
                String min = SessionContext.value(policy, "minPasswordLength");
                String max = SessionContext.value(policy, "maxPasswordLength");
                if (min != null) {
                    minPasswordLength = Integer.parseInt(min);
                }
                if (max != null) {
                    maxPasswordLength = Integer.parseInt(max);
                }
                lblPasswordHint.setText("Password: " + minPasswordLength + " to "
                        + maxPasswordLength + " characters.");
            } catch (NumberFormatException ignored) {
                lblPasswordHint.setText(" ");
            }
        }, error -> showStatus(SessionContext.describe(error), true));
    }

    private void createAccount() {
        String name = txtFullName.getText().trim();
        String email = txtEmail.getText().trim();
        boolean organizer = isOrganizer();
        String organization = txtOrganization.getText().trim();
        char[] password = txtPassword.getPassword();
        char[] confirm = txtConfirmPassword.getPassword();

        try {
            if (name.isEmpty()) {
                showStatus("Please enter the full name.", true);
                return;
            }
            if (!EMAIL.matcher(email).matches()) {
                showStatus("Please enter a valid email address.", true);
                return;
            }
            if (organizer && organization.isEmpty()) {
                showStatus("Please enter the organization name.", true);
                return;
            }
            if (password.length < minPasswordLength || password.length > maxPasswordLength
                    || new String(password).isBlank()) {
                showStatus("The password must be " + minPasswordLength + " to "
                        + maxPasswordLength + " characters.", true);
                return;
            }
            if (!Arrays.equals(password, confirm)) {
                showStatus("The two passwords do not match.", true);
                return;
            }

            String sid = SessionContext.get().getSessionId();
            String type = organizer ? "EVENT_ORGANIZER" : "ENTRANCE_STAFF";
            String pw = new String(password);
            showStatus("Creating account...", false);
            EventifyWorker.run(this, () -> SessionContext.get().admin().createStaffAccount(
                    sid, name, email, pw, type, organizer ? organization : null), userId -> {
                if (userId != null) {
                    createdUserId = userId;
                    createdEmail = email;
                    createdAccountLabel = organizer ? "event organizer" : "entrance staff";
                    dispose();
                } else {
                    showStatus("The account could not be created. The email may already be "
                            + "registered, or the details do not meet the account rules.", true);
                }
            }, error -> showStatus(SessionContext.isAccessDenied(error)
                    ? "Access denied: you need the MANAGE_USERS permission."
                    : SessionContext.describe(error), true),
                    btnCreateAccount, btnCancel);
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirm, '\0');
            txtPassword.setText("");
            txtConfirmPassword.setText("");
        }
    }

    private void showStatus(String text, boolean error) {
        lblStatus.setForeground(error ? UITheme.DANGER : UITheme.TEXT_MUTED);
        // fixed width so long messages wrap onto several lines
        lblStatus.setText("<html><div style='width:320px'>"
                + text.replace("&", "&amp;").replace("<", "&lt;") + "</div></html>");
        formPanel.revalidate();
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnCreateAccount;
    private javax.swing.JComboBox<String> cmbAccountType;
    private javax.swing.JPanel formPanel;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JLabel lblAccountType;
    private javax.swing.JLabel lblConfirmPassword;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblFullName;
    private javax.swing.JLabel lblHeading;
    private javax.swing.JLabel lblOrganization;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JLabel lblPasswordHint;
    private javax.swing.JLabel lblPolicy;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JPasswordField txtConfirmPassword;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtFullName;
    private javax.swing.JTextField txtOrganization;
    private javax.swing.JPasswordField txtPassword;
    // End of variables declaration//GEN-END:variables
}
