package eventmangementsystem.gui;

import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * RegistrationDialog (GUI 3 - Nany): public sign-up for attendee accounts.
 *
 * The server (RemoteAuthenticationService.registerAttendee) normalizes the
 * email, checks it is free, hashes the password, stores the Attendee in
 * "users" and assigns the ATTENDEE role in "user_roles". Public sign-up can
 * never create admin, organizer or staff accounts.
 *
 * @author Nany
 */
public class RegistrationDialog extends javax.swing.JDialog {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private boolean accountCreated;
    private String registeredEmail;
    private int minPasswordLength = 1;     // replaced by the server's policy
    private int maxPasswordLength = 1024;

    /** For NetBeans and tests: an unowned modal dialog. */
    public RegistrationDialog() {
        this(null, true);
    }

    public RegistrationDialog(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        UITheme.flatButtons(btnCreateAccount, btnBack);
        getRootPane().setDefaultButton(btnCreateAccount);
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
        lblFullName = new javax.swing.JLabel();
        txtFullName = new javax.swing.JTextField();
        lblEmail = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        lblPassword = new javax.swing.JLabel();
        txtPassword = new javax.swing.JPasswordField();
        lblPasswordHint = new javax.swing.JLabel();
        lblConfirmPassword = new javax.swing.JLabel();
        txtConfirmPassword = new javax.swing.JPasswordField();
        lblLanguage = new javax.swing.JLabel();
        cmbLanguage = new javax.swing.JComboBox<>();
        lblNotificationPreference = new javax.swing.JLabel();
        cmbNotificationPreference = new javax.swing.JComboBox<>();
        lblPolicy = new javax.swing.JLabel();
        lblStatus = new javax.swing.JLabel();
        btnCreateAccount = new javax.swing.JButton();
        btnBack = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Create account");
        setBackground(new java.awt.Color(255, 255, 255));
        setPreferredSize(new java.awt.Dimension(440, 700));
        getContentPane().setLayout(new java.awt.BorderLayout());

        headerPanel.setBackground(new java.awt.Color(156, 181, 205));
        headerPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 20, 18, 20));
        headerPanel.setLayout(new java.awt.BorderLayout());

        lblHeading.setFont(new java.awt.Font("SansSerif", 1, 20)); // NOI18N
        lblHeading.setForeground(new java.awt.Color(33, 76, 161));
        lblHeading.setText("Create account");
        lblHeading.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        headerPanel.add(lblHeading, java.awt.BorderLayout.CENTER);

        getContentPane().add(headerPanel, java.awt.BorderLayout.NORTH);

        formPanel.setBackground(new java.awt.Color(255, 255, 255));
        formPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 24, 18, 24));
        formPanel.setLayout(new java.awt.GridBagLayout());

        lblFullName.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblFullName.setForeground(new java.awt.Color(51, 51, 51));
        lblFullName.setText("Full name");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblFullName, gridBagConstraints);

        txtFullName.setColumns(26);
        txtFullName.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtFullName.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtFullName, gridBagConstraints);

        lblEmail.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblEmail.setForeground(new java.awt.Color(51, 51, 51));
        lblEmail.setText("Email address");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblEmail, gridBagConstraints);

        txtEmail.setColumns(26);
        txtEmail.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtEmail.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtEmail, gridBagConstraints);

        lblPassword.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblPassword.setForeground(new java.awt.Color(51, 51, 51));
        lblPassword.setText("Password");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblPassword, gridBagConstraints);

        txtPassword.setColumns(26);
        txtPassword.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtPassword.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtPassword, gridBagConstraints);

        lblPasswordHint.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblPasswordHint.setForeground(new java.awt.Color(100, 116, 139));
        lblPasswordHint.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(-6, 0, 8, 0);
        formPanel.add(lblPasswordHint, gridBagConstraints);

        lblConfirmPassword.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblConfirmPassword.setForeground(new java.awt.Color(51, 51, 51));
        lblConfirmPassword.setText("Confirm password");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblConfirmPassword, gridBagConstraints);

        txtConfirmPassword.setColumns(26);
        txtConfirmPassword.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtConfirmPassword.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtConfirmPassword, gridBagConstraints);

        lblLanguage.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblLanguage.setForeground(new java.awt.Color(51, 51, 51));
        lblLanguage.setText("Preferred language");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblLanguage, gridBagConstraints);

        cmbLanguage.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmbLanguage.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "EN", "AR" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(cmbLanguage, gridBagConstraints);

        lblNotificationPreference.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblNotificationPreference.setForeground(new java.awt.Color(51, 51, 51));
        lblNotificationPreference.setText("Notification preference");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblNotificationPreference, gridBagConstraints);

        cmbNotificationPreference.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cmbNotificationPreference.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "EMAIL", "IN_APP", "BOTH", "NONE" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(cmbNotificationPreference, gridBagConstraints);

        lblPolicy.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblPolicy.setForeground(new java.awt.Color(100, 116, 139));
        lblPolicy.setText("Public registration creates attendee accounts only.");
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

        btnBack.setBackground(new java.awt.Color(96, 125, 139));
        btnBack.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnBack.setForeground(new java.awt.Color(255, 255, 255));
        btnBack.setText("Back to login");
        btnBack.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnBack.setBorderPainted(false);
        btnBack.setFocusPainted(false);
        btnBack.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnBackActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 16;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        formPanel.add(btnBack, gridBagConstraints);

        getContentPane().add(formPanel, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnCreateAccountActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCreateAccountActionPerformed
        createAccount();
    }//GEN-LAST:event_btnCreateAccountActionPerformed

    private void btnBackActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBackActionPerformed
        dispose();
    }//GEN-LAST:event_btnBackActionPerformed

    public boolean isAccountCreated() {
        return accountCreated;
    }

    public String getRegisteredEmail() {
        return registeredEmail;
    }

    private void loadPolicy() {
        EventifyWorker.run(this, () -> SessionContext.get().auth().getAccountPolicy(), policy -> {
            String min = SessionContext.value(policy, "minPasswordLength");
            String max = SessionContext.value(policy, "maxPasswordLength");
            try {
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
        char[] password = txtPassword.getPassword();
        char[] confirm = txtConfirmPassword.getPassword();

        try {
            if (name.isEmpty()) {
                showStatus("Please enter your full name.", true);
                return;
            }
            if (!EMAIL.matcher(email).matches()) {
                showStatus("Please enter a valid email address.", true);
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

            ArrayList<KeyValuePair<String, String>> data = new ArrayList<>();
            data.add(new KeyValuePair<>("fullName", name));
            data.add(new KeyValuePair<>("email", email));
            data.add(new KeyValuePair<>("password", new String(password)));
            data.add(new KeyValuePair<>("preferredLanguage", (String) cmbLanguage.getSelectedItem()));
            data.add(new KeyValuePair<>("notificationPreference",
                    (String) cmbNotificationPreference.getSelectedItem()));

            showStatus("Creating account...", false);
            EventifyWorker.run(this, () -> SessionContext.get().auth().registerAttendee(data), ok -> {
                if (Boolean.TRUE.equals(ok)) {
                    accountCreated = true;
                    registeredEmail = email;
                    dispose();
                } else {
                    showStatus("The account could not be created. The email may already be "
                            + "registered, or the details do not meet the account rules.", true);
                }
            }, error -> showStatus(SessionContext.describe(error), true),
                    btnCreateAccount, btnBack);
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirm, '\0');
            txtPassword.setText("");
            txtConfirmPassword.setText("");
        }
    }

    private void showStatus(String text, boolean error) {
        lblStatus.setForeground(error ? UITheme.DANGER : UITheme.TEXT_MUTED);
        lblStatus.setText("<html>" + text.replace("&", "&amp;").replace("<", "&lt;") + "</html>");
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> {
            RegistrationDialog dialog = new RegistrationDialog(new javax.swing.JFrame(), true);
            dialog.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosed(java.awt.event.WindowEvent e) {
                    System.exit(0);
                }
            });
            dialog.setVisible(true);
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBack;
    private javax.swing.JButton btnCreateAccount;
    private javax.swing.JComboBox<String> cmbLanguage;
    private javax.swing.JComboBox<String> cmbNotificationPreference;
    private javax.swing.JPanel formPanel;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JLabel lblConfirmPassword;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblFullName;
    private javax.swing.JLabel lblHeading;
    private javax.swing.JLabel lblLanguage;
    private javax.swing.JLabel lblNotificationPreference;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JLabel lblPasswordHint;
    private javax.swing.JLabel lblPolicy;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JPasswordField txtConfirmPassword;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtFullName;
    private javax.swing.JPasswordField txtPassword;
    // End of variables declaration//GEN-END:variables
}
