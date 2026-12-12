package eventmangementsystem.gui;

import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * PasswordResetDialog (GUI 4 - Nany): password recovery screen.
 *
 * Uses UserAccountManager.requestPasswordReset / completePasswordReset on
 * the server. The token is created, hashed and checked only on the server.
 *
 * IMPORTANT: the server has no real e-mail channel yet (its delivery
 * callback always fails), so it reports recovery as unavailable and this
 * dialog disables both steps instead of pretending an e-mail was sent.
 *
 * @author Nany
 */
public class PasswordResetDialog extends javax.swing.JDialog {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    /** For NetBeans and tests: an unowned modal dialog. */
    public PasswordResetDialog() {
        this(null, true);
    }

    public PasswordResetDialog(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
        UITheme.flatButtons(btnRequestReset, btnResetPassword, btnBack);
        setRecoveryEnabled(false);              // until the server confirms
    }

    /** Asks the server whether recovery can work, when shown. */
    @Override
    public void addNotify() {
        super.addNotify();
        showStatus("Checking password recovery...", false);
        EventifyWorker.run(this, () -> SessionContext.get().auth().isPasswordResetAvailable(), available -> {
            if (Boolean.TRUE.equals(available)) {
                setRecoveryEnabled(true);
                showStatus(" ", false);
            } else {
                showStatus("Password recovery is not available yet: no e-mail delivery is "
                        + "connected to the server. Please contact an administrator.", true);
            }
        }, error -> showStatus(SessionContext.describe(error), true));
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        java.awt.GridBagConstraints gridBagConstraints;

        headerPanel = new javax.swing.JPanel();
        lblHeading = new javax.swing.JLabel();
        formPanel = new javax.swing.JPanel();
        lblStep1 = new javax.swing.JLabel();
        lblResetEmail = new javax.swing.JLabel();
        txtResetEmail = new javax.swing.JTextField();
        btnRequestReset = new javax.swing.JButton();
        sepSteps = new javax.swing.JSeparator();
        lblStep2 = new javax.swing.JLabel();
        lblResetToken = new javax.swing.JLabel();
        txtResetToken = new javax.swing.JTextField();
        lblNewPassword = new javax.swing.JLabel();
        txtNewPassword = new javax.swing.JPasswordField();
        lblConfirmPassword = new javax.swing.JLabel();
        txtConfirmPassword = new javax.swing.JPasswordField();
        lblStatus = new javax.swing.JLabel();
        btnResetPassword = new javax.swing.JButton();
        btnBack = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Reset password");
        setBackground(new java.awt.Color(255, 255, 255));
        setPreferredSize(new java.awt.Dimension(440, 680));
        getContentPane().setLayout(new java.awt.BorderLayout());

        headerPanel.setBackground(new java.awt.Color(156, 181, 205));
        headerPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 20, 18, 20));
        headerPanel.setLayout(new java.awt.BorderLayout());

        lblHeading.setFont(new java.awt.Font("SansSerif", 1, 20)); // NOI18N
        lblHeading.setForeground(new java.awt.Color(33, 76, 161));
        lblHeading.setText("Reset password");
        lblHeading.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        headerPanel.add(lblHeading, java.awt.BorderLayout.CENTER);

        getContentPane().add(headerPanel, java.awt.BorderLayout.NORTH);

        formPanel.setBackground(new java.awt.Color(255, 255, 255));
        formPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 24, 18, 24));
        formPanel.setLayout(new java.awt.GridBagLayout());

        lblStep1.setFont(new java.awt.Font("SansSerif", 1, 16)); // NOI18N
        lblStep1.setForeground(new java.awt.Color(162, 61, 181));
        lblStep1.setText("Step 1 — Request reset");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        formPanel.add(lblStep1, gridBagConstraints);

        lblResetEmail.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblResetEmail.setForeground(new java.awt.Color(51, 51, 51));
        lblResetEmail.setText("Enter your account email address");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblResetEmail, gridBagConstraints);

        txtResetEmail.setColumns(26);
        txtResetEmail.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtResetEmail.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtResetEmail, gridBagConstraints);

        btnRequestReset.setBackground(new java.awt.Color(52, 152, 219));
        btnRequestReset.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRequestReset.setForeground(new java.awt.Color(255, 255, 255));
        btnRequestReset.setText("Request reset token");
        btnRequestReset.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnRequestReset.setBorderPainted(false);
        btnRequestReset.setFocusPainted(false);
        btnRequestReset.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRequestResetActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        formPanel.add(btnRequestReset, gridBagConstraints);

        sepSteps.setForeground(new java.awt.Color(210, 210, 210));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(16, 0, 12, 0);
        formPanel.add(sepSteps, gridBagConstraints);

        lblStep2.setFont(new java.awt.Font("SansSerif", 1, 16)); // NOI18N
        lblStep2.setForeground(new java.awt.Color(162, 61, 181));
        lblStep2.setText("Step 2 — Reset password");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        formPanel.add(lblStep2, gridBagConstraints);

        lblResetToken.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblResetToken.setForeground(new java.awt.Color(51, 51, 51));
        lblResetToken.setText("Reset token");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblResetToken, gridBagConstraints);

        txtResetToken.setColumns(26);
        txtResetToken.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtResetToken.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtResetToken, gridBagConstraints);

        lblNewPassword.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblNewPassword.setForeground(new java.awt.Color(51, 51, 51));
        lblNewPassword.setText("New password");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblNewPassword, gridBagConstraints);

        txtNewPassword.setColumns(26);
        txtNewPassword.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtNewPassword.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtNewPassword, gridBagConstraints);

        lblConfirmPassword.setFont(new java.awt.Font("SansSerif", 1, 13)); // NOI18N
        lblConfirmPassword.setForeground(new java.awt.Color(51, 51, 51));
        lblConfirmPassword.setText("Confirm new password");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        formPanel.add(lblConfirmPassword, gridBagConstraints);

        txtConfirmPassword.setColumns(26);
        txtConfirmPassword.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtConfirmPassword.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        formPanel.add(txtConfirmPassword, gridBagConstraints);

        lblStatus.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(220, 38, 38));
        lblStatus.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        formPanel.add(lblStatus, gridBagConstraints);

        btnResetPassword.setBackground(new java.awt.Color(76, 175, 80));
        btnResetPassword.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnResetPassword.setForeground(new java.awt.Color(255, 255, 255));
        btnResetPassword.setText("Reset password");
        btnResetPassword.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 16, 9, 16));
        btnResetPassword.setBorderPainted(false);
        btnResetPassword.setFocusPainted(false);
        btnResetPassword.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnResetPasswordActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        formPanel.add(btnResetPassword, gridBagConstraints);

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
        gridBagConstraints.gridy = 14;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        formPanel.add(btnBack, gridBagConstraints);

        getContentPane().add(formPanel, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnRequestResetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRequestResetActionPerformed
        String email = txtResetEmail.getText().trim();
        if (!EMAIL.matcher(email).matches()) {
            showStatus("Please enter a valid email address.", true);
            return;
        }
        EventifyWorker.run(this, () -> SessionContext.get().auth().requestPasswordReset(email),
                ok -> showStatus("If an active account uses this address, a reset token "
                        + "has been sent to it.", false),     // generic answer
                error -> showStatus(SessionContext.describe(error), true),
                btnRequestReset);
    }//GEN-LAST:event_btnRequestResetActionPerformed

    private void btnResetPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetPasswordActionPerformed
        String token = txtResetToken.getText().trim();
        char[] password = txtNewPassword.getPassword();
        char[] confirm = txtConfirmPassword.getPassword();
        try {
            if (token.isEmpty()) {
                showStatus("Please enter the reset token.", true);
                return;
            }
            if (password.length == 0 || !Arrays.equals(password, confirm)) {
                showStatus("Enter the new password twice; both entries must match.", true);
                return;
            }
            String secret = new String(password);
            EventifyWorker.run(this, () -> SessionContext.get().auth().completePasswordReset(token, secret), ok -> {
                if (Boolean.TRUE.equals(ok)) {
                    javax.swing.JOptionPane.showMessageDialog(this,
                            "Your password has been changed. You can sign in now.");
                    dispose();
                } else {
                    showStatus("The token is invalid or has expired, or the new password "
                            + "does not meet the account rules.", true);
                }
            }, error -> showStatus(SessionContext.describe(error), true), btnResetPassword);
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirm, '\0');
            txtNewPassword.setText("");
            txtConfirmPassword.setText("");
            txtResetToken.setText("");
        }
    }//GEN-LAST:event_btnResetPasswordActionPerformed

    private void btnBackActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBackActionPerformed
        dispose();
    }//GEN-LAST:event_btnBackActionPerformed

    private void setRecoveryEnabled(boolean enabled) {
        for (javax.swing.JComponent c : new javax.swing.JComponent[] {
                txtResetEmail, btnRequestReset, txtResetToken, txtNewPassword,
                txtConfirmPassword, btnResetPassword }) {
            c.setEnabled(enabled);
        }
    }

    private void showStatus(String text, boolean error) {
        lblStatus.setForeground(error ? UITheme.DANGER : UITheme.TEXT_MUTED);
        lblStatus.setText("<html>" + text.replace("&", "&amp;").replace("<", "&lt;") + "</html>");
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> {
            PasswordResetDialog dialog = new PasswordResetDialog(new javax.swing.JFrame(), true);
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
    private javax.swing.JButton btnRequestReset;
    private javax.swing.JButton btnResetPassword;
    private javax.swing.JPanel formPanel;
    private javax.swing.JPanel headerPanel;
    private javax.swing.JLabel lblConfirmPassword;
    private javax.swing.JLabel lblHeading;
    private javax.swing.JLabel lblNewPassword;
    private javax.swing.JLabel lblResetEmail;
    private javax.swing.JLabel lblResetToken;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblStep1;
    private javax.swing.JLabel lblStep2;
    private javax.swing.JSeparator sepSteps;
    private javax.swing.JPasswordField txtConfirmPassword;
    private javax.swing.JPasswordField txtNewPassword;
    private javax.swing.JTextField txtResetEmail;
    private javax.swing.JTextField txtResetToken;
    // End of variables declaration//GEN-END:variables
}
