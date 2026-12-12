package eventmangementsystem.gui;

import eventmangementsystem.rmi.interfaces.RemoteAuthenticationService;
import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.regex.Pattern;
import javax.swing.SwingUtilities;

/**
 * AuthenticationPanel (GUI 2 - Nany): the shared sign-in page for every
 * user type. Left: EventSys branding. Right: the sign-in form.
 *
 * Credentials are checked only on the server (AuthorizationService ->
 * UserAccountManager -> UserRepository). The role is never chosen here;
 * it comes from the server's role records.
 *
 * @author Nany
 */
public class AuthenticationPanel extends javax.swing.JPanel {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private Runnable onAuthenticated = () -> { };
    private char defaultEchoChar;

    /** Creates the panel. No server call happens here. */
    public AuthenticationPanel() {
        initComponents();
        defaultEchoChar = txtPassword.getEchoChar();
        lblBrand.setIcon(UITheme.calendarIcon(30, UITheme.TITLE_BLUE));
        for (javax.swing.JLabel f : new javax.swing.JLabel[] {
                lblFeature1, lblFeature2, lblFeature3, lblFeature4 }) {
            f.setIcon(UITheme.checkIcon(16, UITheme.TITLE_BLUE));
            f.setIconTextGap(10);
        }
        UITheme.flatButtons(btnLogin, btnRegister, btnForgotPassword);
    }

    /** MainFrame is told here when a sign-in has been confirmed. */
    public void setOnAuthenticated(Runnable callback) {
        onAuthenticated = callback == null ? () -> { } : callback;
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        java.awt.GridBagConstraints gridBagConstraints;

        brandPanel = new javax.swing.JPanel();
        brandTopFiller = new javax.swing.JPanel();
        lblBrand = new javax.swing.JLabel();
        lblSlogan = new javax.swing.JLabel();
        lblDescription = new javax.swing.JLabel();
        sepBrand = new javax.swing.JSeparator();
        lblFeature1 = new javax.swing.JLabel();
        lblFeature2 = new javax.swing.JLabel();
        lblFeature3 = new javax.swing.JLabel();
        lblFeature4 = new javax.swing.JLabel();
        brandBottomFiller = new javax.swing.JPanel();
        lblCopyright = new javax.swing.JLabel();
        loginPanel = new javax.swing.JPanel();
        loginTopFiller = new javax.swing.JPanel();
        lblWelcome = new javax.swing.JLabel();
        lblSubtitle = new javax.swing.JLabel();
        lblEmail = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        lblPassword = new javax.swing.JLabel();
        txtPassword = new javax.swing.JPasswordField();
        passwordOptionsPanel = new javax.swing.JPanel();
        chkShowPassword = new javax.swing.JCheckBox();
        btnForgotPassword = new javax.swing.JButton();
        btnLogin = new javax.swing.JButton();
        lblStatus = new javax.swing.JLabel();
        sepLogin = new javax.swing.JSeparator();
        lblNoAccount = new javax.swing.JLabel();
        btnRegister = new javax.swing.JButton();
        loginBottomFiller = new javax.swing.JPanel();

        setBackground(new java.awt.Color(255, 255, 255));
        setPreferredSize(new java.awt.Dimension(1060, 760));
        setLayout(new java.awt.GridLayout(1, 2, 0, 0));

        brandPanel.setBackground(new java.awt.Color(156, 181, 205));
        brandPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(48, 48, 32, 48));
        brandPanel.setLayout(new java.awt.GridBagLayout());

        brandTopFiller.setBackground(new java.awt.Color(156, 181, 205));
        brandTopFiller.setOpaque(false);
        brandTopFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 0.4;
        brandPanel.add(brandTopFiller, gridBagConstraints);

        lblBrand.setFont(new java.awt.Font("SansSerif", 1, 36)); // NOI18N
        lblBrand.setForeground(new java.awt.Color(33, 76, 161));
        lblBrand.setText("EventSys");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        brandPanel.add(lblBrand, gridBagConstraints);

        lblSlogan.setFont(new java.awt.Font("SansSerif", 1, 20)); // NOI18N
        lblSlogan.setForeground(new java.awt.Color(33, 76, 161));
        lblSlogan.setText("Your events. Seamlessly managed.");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        brandPanel.add(lblSlogan, gridBagConstraints);

        lblDescription.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblDescription.setForeground(new java.awt.Color(51, 51, 51));
        lblDescription.setText("<html>One platform for event organization, ticket booking<br>and secure entrance management.</html>");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        brandPanel.add(lblDescription, gridBagConstraints);

        sepBrand.setForeground(new java.awt.Color(127, 155, 184));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(24, 0, 24, 0);
        brandPanel.add(sepBrand, gridBagConstraints);

        lblFeature1.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblFeature1.setForeground(new java.awt.Color(33, 76, 161));
        lblFeature1.setText("Event management");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 14, 0);
        brandPanel.add(lblFeature1, gridBagConstraints);

        lblFeature2.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblFeature2.setForeground(new java.awt.Color(33, 76, 161));
        lblFeature2.setText("Smart ticket booking");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 14, 0);
        brandPanel.add(lblFeature2, gridBagConstraints);

        lblFeature3.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblFeature3.setForeground(new java.awt.Color(33, 76, 161));
        lblFeature3.setText("Secure check-in");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 14, 0);
        brandPanel.add(lblFeature3, gridBagConstraints);

        lblFeature4.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblFeature4.setForeground(new java.awt.Color(33, 76, 161));
        lblFeature4.setText("Real-time monitoring");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 14, 0);
        brandPanel.add(lblFeature4, gridBagConstraints);

        brandBottomFiller.setBackground(new java.awt.Color(156, 181, 205));
        brandBottomFiller.setOpaque(false);
        brandBottomFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 0.6;
        brandPanel.add(brandBottomFiller, gridBagConstraints);

        lblCopyright.setFont(new java.awt.Font("SansSerif", 0, 12)); // NOI18N
        lblCopyright.setForeground(new java.awt.Color(96, 125, 139));
        lblCopyright.setText("Event Management System © 2026");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        brandPanel.add(lblCopyright, gridBagConstraints);

        add(brandPanel);

        loginPanel.setBackground(new java.awt.Color(255, 255, 255));
        loginPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(40, 64, 32, 64));
        loginPanel.setLayout(new java.awt.GridBagLayout());

        loginTopFiller.setBackground(new java.awt.Color(255, 255, 255));
        loginTopFiller.setOpaque(false);
        loginTopFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 0.5;
        loginPanel.add(loginTopFiller, gridBagConstraints);

        lblWelcome.setFont(new java.awt.Font("SansSerif", 1, 28)); // NOI18N
        lblWelcome.setForeground(new java.awt.Color(33, 76, 161));
        lblWelcome.setText("Welcome back");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        loginPanel.add(lblWelcome, gridBagConstraints);

        lblSubtitle.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblSubtitle.setForeground(new java.awt.Color(100, 116, 139));
        lblSubtitle.setText("Sign in to your account");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 24, 0);
        loginPanel.add(lblSubtitle, gridBagConstraints);

        lblEmail.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        lblEmail.setForeground(new java.awt.Color(51, 51, 51));
        lblEmail.setText("Email address");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        loginPanel.add(lblEmail, gridBagConstraints);

        txtEmail.setColumns(24);
        txtEmail.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtEmail.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 14, 0);
        loginPanel.add(txtEmail, gridBagConstraints);

        lblPassword.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        lblPassword.setForeground(new java.awt.Color(51, 51, 51));
        lblPassword.setText("Password");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        loginPanel.add(lblPassword, gridBagConstraints);

        txtPassword.setColumns(24);
        txtPassword.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtPassword.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(210, 210, 210)), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtPassword.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtPasswordActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        loginPanel.add(txtPassword, gridBagConstraints);

        passwordOptionsPanel.setBackground(new java.awt.Color(255, 255, 255));
        passwordOptionsPanel.setLayout(new java.awt.BorderLayout());

        chkShowPassword.setBackground(new java.awt.Color(255, 255, 255));
        chkShowPassword.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        chkShowPassword.setForeground(new java.awt.Color(51, 51, 51));
        chkShowPassword.setText("Show password");
        chkShowPassword.setFocusPainted(false);
        chkShowPassword.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                chkShowPasswordActionPerformed(evt);
            }
        });
        passwordOptionsPanel.add(chkShowPassword, java.awt.BorderLayout.WEST);

        btnForgotPassword.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        btnForgotPassword.setForeground(new java.awt.Color(33, 76, 161));
        btnForgotPassword.setText("Forgot password?");
        btnForgotPassword.setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 2, 2, 2));
        btnForgotPassword.setBorderPainted(false);
        btnForgotPassword.setContentAreaFilled(false);
        btnForgotPassword.setFocusPainted(false);
        btnForgotPassword.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnForgotPasswordActionPerformed(evt);
            }
        });
        passwordOptionsPanel.add(btnForgotPassword, java.awt.BorderLayout.EAST);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(8, 0, 0, 0);
        loginPanel.add(passwordOptionsPanel, gridBagConstraints);

        btnLogin.setBackground(new java.awt.Color(52, 152, 219));
        btnLogin.setFont(new java.awt.Font("SansSerif", 1, 15)); // NOI18N
        btnLogin.setForeground(new java.awt.Color(255, 255, 255));
        btnLogin.setText("Sign in");
        btnLogin.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 16, 12, 16));
        btnLogin.setBorderPainted(false);
        btnLogin.setFocusPainted(false);
        btnLogin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoginActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(18, 0, 8, 0);
        loginPanel.add(btnLogin, gridBagConstraints);

        lblStatus.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(220, 38, 38));
        lblStatus.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        loginPanel.add(lblStatus, gridBagConstraints);

        sepLogin.setForeground(new java.awt.Color(210, 210, 210));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 0, 14, 0);
        loginPanel.add(sepLogin, gridBagConstraints);

        lblNoAccount.setFont(new java.awt.Font("SansSerif", 0, 13)); // NOI18N
        lblNoAccount.setForeground(new java.awt.Color(100, 116, 139));
        lblNoAccount.setText("Don't have an account?");
        lblNoAccount.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        loginPanel.add(lblNoAccount, gridBagConstraints);

        btnRegister.setBackground(new java.awt.Color(255, 255, 255));
        btnRegister.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        btnRegister.setForeground(new java.awt.Color(162, 61, 181));
        btnRegister.setText("Create account");
        btnRegister.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(162, 61, 181), 1, true), javax.swing.BorderFactory.createEmptyBorder(9, 15, 9, 15)));
        btnRegister.setBorderPainted(true);
        btnRegister.setFocusPainted(false);
        btnRegister.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRegisterActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        loginPanel.add(btnRegister, gridBagConstraints);

        loginBottomFiller.setBackground(new java.awt.Color(255, 255, 255));
        loginBottomFiller.setOpaque(false);
        loginBottomFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 0.5;
        loginPanel.add(loginBottomFiller, gridBagConstraints);

        add(loginPanel);
    }// </editor-fold>//GEN-END:initComponents

    private void btnLoginActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoginActionPerformed
        signIn();
    }//GEN-LAST:event_btnLoginActionPerformed

    private void txtPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtPasswordActionPerformed
        signIn(); // Enter in the password field
    }//GEN-LAST:event_txtPasswordActionPerformed

    private void chkShowPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_chkShowPasswordActionPerformed
        txtPassword.setEchoChar(chkShowPassword.isSelected() ? (char) 0 : defaultEchoChar);
    }//GEN-LAST:event_chkShowPasswordActionPerformed

    private void btnForgotPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnForgotPasswordActionPerformed
        PasswordResetDialog dialog = new PasswordResetDialog(ownerFrame(), true);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }//GEN-LAST:event_btnForgotPasswordActionPerformed

    private void btnRegisterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRegisterActionPerformed
        RegistrationDialog dialog = new RegistrationDialog(ownerFrame(), true);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        if (dialog.isAccountCreated()) {
            txtEmail.setText(dialog.getRegisteredEmail());
            showStatus("Account created. You can sign in now.", false);
            txtPassword.requestFocusInWindow();
        }
    }//GEN-LAST:event_btnRegisterActionPerformed

    // =====================================================
    // Sign-in
    // =====================================================

    private void signIn() {
        String email = txtEmail.getText().trim();
        char[] password = txtPassword.getPassword();

        if (email.isEmpty()) {
            showStatus("Please enter your email address.", true);
            txtEmail.requestFocusInWindow();
            return;
        }
        if (!EMAIL.matcher(email).matches()) {
            showStatus("Please enter a valid email address.", true);
            txtEmail.requestFocusInWindow();
            return;
        }
        if (password.length == 0) {
            showStatus("Please enter your password.", true);
            txtPassword.requestFocusInWindow();
            return;
        }

        String secret = new String(password);
        Arrays.fill(password, '\0');
        txtPassword.setText("");                // never keep the password on screen
        showStatus("Signing in...", false);

        EventifyWorker.run(this, () -> {
            RemoteAuthenticationService auth = SessionContext.get().auth();
            String sessionId = auth.login(email, secret);
            if (sessionId == null) {
                return null;
            }
            ArrayList<KeyValuePair<String, String>> access = auth.getUserAccess(sessionId);
            if (access == null || access.isEmpty()) {
                auth.logout(sessionId);
                return null;
            }
            return new Object[] { sessionId, access };
        }, result -> {
            if (result == null) {
                // Same message for unknown, wrong, suspended, inactive or
                // locked accounts, so nothing is revealed about the account.
                showStatus("Sign-in failed. Check your email and password, or "
                        + "contact an administrator if your account is locked.", true);
                txtPassword.requestFocusInWindow();
                return;
            }
            @SuppressWarnings("unchecked")
            ArrayList<KeyValuePair<String, String>> access =
                    (ArrayList<KeyValuePair<String, String>>) result[1];
            SessionContext.get().start((String) result[0], access);
            showStatus(" ", false);
            onAuthenticated.run();
        }, error -> showStatus(SessionContext.describe(error), true),
                btnLogin, txtEmail, txtPassword, btnRegister, btnForgotPassword);
    }

    private void showStatus(String text, boolean error) {
        lblStatus.setForeground(error ? UITheme.DANGER : UITheme.TEXT_MUTED);
        lblStatus.setText("<html>" + text.replace("&", "&amp;").replace("<", "&lt;") + "</html>");
    }

    /** Sign-out: remove anything typed on this page. */
    public void clearSessionData() {
        txtPassword.setText("");
        chkShowPassword.setSelected(false);
        txtPassword.setEchoChar(defaultEchoChar);
        showStatus(" ", false);
    }

    private java.awt.Frame ownerFrame() {
        java.awt.Window w = SwingUtilities.getWindowAncestor(this);
        return w instanceof java.awt.Frame f ? f : null;
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel brandBottomFiller;
    private javax.swing.JPanel brandPanel;
    private javax.swing.JPanel brandTopFiller;
    private javax.swing.JButton btnForgotPassword;
    private javax.swing.JButton btnLogin;
    private javax.swing.JButton btnRegister;
    private javax.swing.JCheckBox chkShowPassword;
    private javax.swing.JLabel lblBrand;
    private javax.swing.JLabel lblCopyright;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblFeature1;
    private javax.swing.JLabel lblFeature2;
    private javax.swing.JLabel lblFeature3;
    private javax.swing.JLabel lblFeature4;
    private javax.swing.JLabel lblNoAccount;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JLabel lblSlogan;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblWelcome;
    private javax.swing.JPanel loginBottomFiller;
    private javax.swing.JPanel loginPanel;
    private javax.swing.JPanel loginTopFiller;
    private javax.swing.JPanel passwordOptionsPanel;
    private javax.swing.JSeparator sepBrand;
    private javax.swing.JSeparator sepLogin;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JPasswordField txtPassword;
    // End of variables declaration//GEN-END:variables
}
