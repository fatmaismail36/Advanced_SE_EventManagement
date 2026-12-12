package eventmangementsystem.gui;

import eventmangementsystem.payment.EventifyBackend;

import eventmangementsystem.util.KeyValuePair;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.EventQueue;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * EVENTIFY main window and GUI entry point.
 *
 * Layout (NetBeans GUI Builder, MainDashboard.form): dark navy sidebar on the left, a top bar with page
 * title, breadcrumb, search, notifications and user, and a CardLayout content area. Each screen is its own
 * JPanel form, created once and switched with the CardLayout, so no extra windows are opened.
 *
 * Run this class (Shift+F6 in NetBeans) to see the real records of the shared database; services that
 * are not integrated yet are shown as unavailable. The server's composition root calls
 * {@link #launch(EventifyBackend)} with a LiveEventifyBackend that holds the running services.
 */
public class MainDashboard extends javax.swing.JFrame implements EventifyNavigator {

    private final EventifyBackend backend;
    // screen key -> sidebar button / page title / screen, in sidebar order (unique keys)
    private final ArrayList<KeyValuePair<String, JButton>> navButtons = new ArrayList<>();
    private final ArrayList<KeyValuePair<String, String>> titles = new ArrayList<>();
    private final ArrayList<KeyValuePair<String, EventifyScreen>> screens = new ArrayList<>();
    private final Timer connectionTimer = new Timer(30_000, e -> checkConnection());
    private String currentScreen;
    private String databaseProblem;

    private DashboardPanel dashboardPanel;
    private PromotionsPanel promotionsPanel;
    private CheckoutPanel checkoutPanel;
    private PaymentsPanel paymentsPanel;
    private RefundsPanel refundsPanel;

    /** Creates the window with the installed backend, see {@link EventifyBackends}. */
    public MainDashboard() {
        this(EventifyBackends.get());
    }

    public MainDashboard(EventifyBackend backend) {
        this.backend = backend;
        initComponents();
        buildScreens();
        wireNavigation();
        showIntegrationState();
        btnNavLogout.setVisible(!ScreenHost.isEmbedded());   // inside MainFrame: use Sign out there
        showScreen(DASHBOARD);
        checkConnection();
        connectionTimer.start();
    }

    /** Starts the GUI with the given backend (used by the server's composition root). */
    public static void launch(EventifyBackend backend) {
        EventifyBackends.install(backend);
        EventifyTheme.install();
        EventQueue.invokeLater(() -> new MainDashboard(backend).setVisible(true));
    }

    // ------------------------------------------------------------------ screens

    private void buildScreens() {
        dashboardPanel = new DashboardPanel();
        promotionsPanel = new PromotionsPanel();
        checkoutPanel = new CheckoutPanel();
        paymentsPanel = new PaymentsPanel();
        refundsPanel = new RefundsPanel();

        addScreen(DASHBOARD, "Dashboard", dashboardPanel);
        addScreen(EVENTS, "Events", placeholder("Events", "EV", EventifyTheme.BLUE,
                "Owner: event management module (team)",
                "Create, edit and publish events, venues and schedules. This screen belongs to the events module "
                + "and is not part of the payment subsystem.",
                "- Event list and event details (Event model, SyncedRepository)\n"
                + "- Organiser actions: create, edit, publish, cancel\n"
                + "- Event ID is the link used by Promotions (PromotionManager.getEventPromotions)"));
        addScreen(BOOKINGS, "Bookings", placeholder("Bookings", "BK", EventifyTheme.PURPLE,
                "Owner: Andro (booking module)",
                "Bookings, seats, ticket inventory and the waiting list are managed by the booking module. "
                + "Checkout reads booking details from BookingManager once it is available.",
                "- BookingManager.getBookingDetails / verifyBookingAccess\n"
                + "- Booking status updates during checkout and cancellation\n"
                + "- Cancellation workflow that requests refunds through PaymentProcessor"));
        addScreen(PROMOTIONS, "Promotions", promotionsPanel);
        addScreen(CHECKOUT, "Checkout", checkoutPanel);
        addScreen(PAYMENTS, "Payments", paymentsPanel);
        addScreen(REFUNDS, "Refunds", refundsPanel);
        addScreen(REPORTS, "Reports", placeholder("Reports", "RP", EventifyTheme.GREEN,
                "Owner: analytics / audit module (owner to confirm)",
                "Sales, attendance and audit reports. Payment totals will be shown here once a reporting API exists.",
                "- AuditLogService entries written by PaymentProcessor\n"
                + "- Sales and refund totals per event\n"
                + "- Export of reports"));
        addScreen(SETTINGS, "Settings", placeholder("Settings", "ST", EventifyTheme.ORANGE,
                "Owner: to be agreed by the team (accounts and security: Nany)",
                "User accounts, roles, permissions and application settings. Logout and session handling belong to "
                + "Nany's AuthorizationService.",
                "- AuthorizationService: login session, roles, permission PROMOTION_MANAGE\n"
                + "- RMI registry host and port (RemoteServiceLocator)\n"
                + "- Database settings stay in db.properties (not edited by the GUI)"));

        for (KeyValuePair<String, EventifyScreen> entry : screens) {
            entry.getValue().bind(backend, this);
        }
    }

    private IntegrationPendingPanel placeholder(String title, String initials, Color color, String owner,
                                                String description, String points) {
        IntegrationPendingPanel panel = new IntegrationPendingPanel();
        panel.configure(title, initials, color, owner, description, points);
        return panel;
    }

    private void addScreen(String key, String title, JComponent panel) {
        JScrollPane scroll = new JScrollPane(new ScreenHolder(panel));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(EventifyTheme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getHorizontalScrollBar().setUnitIncrement(16);
        pnlContent.add(scroll, key);
        KeyValuePair.put(titles, key, title);
        if (panel instanceof EventifyScreen screen) {
            KeyValuePair.put(screens, key, screen);
        }
    }

    /**
     * Wraps a screen in the content scroll pane: the screen follows the window width (no sideways
     * scrolling on normal window sizes) and fills the height; it scrolls only when the window is smaller.
     */
    static final class ScreenHolder extends javax.swing.JPanel implements javax.swing.Scrollable {
        private static final int MIN_WIDTH = 760;

        ScreenHolder(JComponent screen) {
            super(new java.awt.BorderLayout());
            setBackground(EventifyTheme.BACKGROUND);
            add(screen, java.awt.BorderLayout.CENTER);
        }

        @Override
        public java.awt.Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visible, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visible, int orientation, int direction) {
            return Math.max(16, (orientation == javax.swing.SwingConstants.VERTICAL ? visible.height : visible.width) - 32);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return getParent() instanceof javax.swing.JViewport v && v.getWidth() >= MIN_WIDTH;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof javax.swing.JViewport v && v.getHeight() >= getPreferredSize().height;
        }
    }

    // ------------------------------------------------------------------ navigation

    /**
     * Inside the signed-in MainFrame, Events, Bookings, Reports and Settings open the
     * owning module's real screen (all of them talk to the RMI server, which stores in
     * MongoDB). Run on its own, the placeholder panels are shown as before.
     * Returns true when MainFrame took over the click.
     */
    private boolean openRealScreen(String key) {
        if (!(javax.swing.SwingUtilities.getWindowAncestor(pnlContent) instanceof MainFrame main)) {
            return false;
        }
        switch (key) {
            case EVENTS:
                main.openTeamScreen(NavigationManager.ORGANIZER_DASHBOARD, EventManagementGUI::new);
                return true;
            case BOOKINGS:
                main.openTeamScreen(NavigationManager.ATTENDEE_DASHBOARD, BookingApp::new);
                return true;
            case REPORTS:
                main.openTeamScreen(NavigationManager.ORGANIZER_DASHBOARD, EventReportGUI::new);
                return true;
            case SETTINGS:
                main.openPage(NavigationManager.USERS);
                return true;
            default:
                return false;
        }
    }

    /** Top bar: the signed-in user instead of the design-time "Not signed in". */
    private void showSignedInUser() {
        SessionContext s = SessionContext.get();
        if (!s.isAuthenticated()) {
            return;
        }
        String name = s.getFullName() == null || s.getFullName().isBlank() ? s.getUserId() : s.getFullName().trim();
        lblUserName.setText(name);
        lblUserRole.setText(SessionContext.displayRole(s.getPrimaryRole()));
        String[] parts = name.split("\\s+");
        String initials = parts.length > 1
                ? "" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)
                : name.substring(0, Math.min(2, name.length()));
        lblAvatar.setText(initials.toUpperCase());
    }

    private void wireNavigation() {
        showSignedInUser();
        KeyValuePair.put(navButtons, DASHBOARD, btnNavDashboard);
        KeyValuePair.put(navButtons, EVENTS, btnNavEvents);
        KeyValuePair.put(navButtons, BOOKINGS, btnNavBookings);
        KeyValuePair.put(navButtons, PROMOTIONS, btnNavPromotions);
        KeyValuePair.put(navButtons, CHECKOUT, btnNavCheckout);
        KeyValuePair.put(navButtons, PAYMENTS, btnNavPayments);
        KeyValuePair.put(navButtons, REFUNDS, btnNavRefunds);
        KeyValuePair.put(navButtons, REPORTS, btnNavReports);
        KeyValuePair.put(navButtons, SETTINGS, btnNavSettings);
        for (KeyValuePair<String, JButton> entry : navButtons) {
            JButton button = entry.getValue();
            button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            button.addActionListener(e -> {
                if (openRealScreen(entry.getKey())) {
                    return;     // shown by MainFrame on the owning module's page
                }
                showScreen(entry.getKey());
                EventifyScreen screen = KeyValuePair.valueOf(screens, entry.getKey());
                if (screen != null) {
                    screen.refreshData();   // always the current records
                }
            });
            button.addMouseListener(hover(button, entry.getKey()));
        }
        btnNavLogout.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        btnNavLogout.addActionListener(e -> logout());
        btnNavLogout.addMouseListener(hover(btnNavLogout, null));

        lblNotifications.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        lblNotifications.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (javax.swing.SwingUtilities.getWindowAncestor(pnlContent) instanceof MainFrame main) {
                    // Rawan's NotificationService screen (real notifications from the server)
                    main.openTeamScreen(SessionContext.get().hasPermission("MANAGE_EVENTS")
                            ? NavigationManager.ORGANIZER_DASHBOARD : NavigationManager.ATTENDEE_DASHBOARD,
                            NotificationGUI::new);
                    return;
                }
                JOptionPane.showMessageDialog(MainDashboard.this,
                        "Notifications are unavailable: pending integration with NotificationService (Rawan).",
                        "Notifications", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                search();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                search();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                search();
            }
        });
    }

    private MouseAdapter hover(JButton button, String key) {
        return new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (key == null || !key.equals(currentScreen)) {
                    button.setBackground(EventifyTheme.NAVY_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (key == null || !key.equals(currentScreen)) {
                    button.setBackground(EventifyTheme.NAVY);
                }
            }
        };
    }

    private void search() {
        EventifyScreen screen = KeyValuePair.valueOf(screens, currentScreen);
        if (screen != null) {
            screen.applySearch(txtSearch.getText().trim());
        }
    }

    /** Status bar: how many services are still waiting for a teammate's module. */
    private void showIntegrationState() {
        StringBuilder reasons = new StringBuilder();
        int pending = 0;
        for (EventifyBackend.Feature feature : EventifyBackend.Feature.values()) {
            String reason = backend.unavailableReason(feature);
            if (reason != null) {
                pending++;
                reasons.append(reason.split("\n")[0]).append("<br>");
            }
        }
        lblBackendMode.setText(pending == 0 ? "Server connected, all services available"
                : "Server connected, " + pending + " services unavailable");
        lblBackendMode.setToolTipText(pending == 0 ? null : "<html>" + reasons + "</html>");
        lblBackendMode.setForeground(pending == 0 ? EventifyTheme.GREEN : EventifyTheme.ORANGE);
    }

    /** Asks the shared database in the background; reloads the screens when it comes back. */
    private void checkConnection() {
        EventifyWorker.run(lblConnection, () -> new String[]{backend.databaseProblem()}, result -> {
            boolean cameBack = databaseProblem != null && result[0] == null;
            databaseProblem = result[0];
            lblConnection.setText(databaseProblem == null ? "Database connected" : "Database offline");
            lblConnection.setToolTipText(databaseProblem == null ? "The shared MongoDB database answers" : databaseProblem);
            lblConnection.setBackground(databaseProblem == null ? EventifyTheme.GREEN : EventifyTheme.RED);
            lblConnection.setForeground(Color.WHITE);
            if (cameBack) {
                screens.forEach(entry -> entry.getValue().refreshData());
            }
        });
    }

    @Override
    public void dispose() {
        connectionTimer.stop();
        super.dispose();
    }

    @Override
    public void showScreen(String key) {
        if (!KeyValuePair.containsKey(titles, key)) {
            return;
        }
        EventifyScreen previous = KeyValuePair.valueOf(screens, currentScreen);
        if (previous != null && !txtSearch.getText().isEmpty()) {
            previous.applySearch("");
        }
        currentScreen = key;
        ((CardLayout) pnlContent.getLayout()).show(pnlContent, key);
        for (KeyValuePair<String, JButton> entry : navButtons) {
            boolean active = entry.getKey().equals(key);
            JButton b = entry.getValue();
            b.setBackground(active ? EventifyTheme.NAVY_ACTIVE : EventifyTheme.NAVY);
            b.setForeground(active ? Color.WHITE : EventifyTheme.SIDEBAR_TEXT);
            b.setFont(b.getFont().deriveFont(active ? java.awt.Font.BOLD : java.awt.Font.PLAIN));
            b.setBorder(active
                    ? BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 4, 0, 0, EventifyTheme.PURPLE),
                            BorderFactory.createEmptyBorder(10, 10, 10, 14))
                    : BorderFactory.createEmptyBorder(10, 14, 10, 14));
        }
        String title = KeyValuePair.valueOf(titles, key);
        lblPageTitle.setText(title);
        lblBreadcrumb.setText("EVENTIFY  /  " + (key.equals(DASHBOARD) ? "Dashboard" : "Dashboard  /  " + title));
        txtSearch.setText("");
        txtSearch.setEnabled(KeyValuePair.containsKey(screens, key) && !(KeyValuePair.valueOf(screens, key) instanceof IntegrationPendingPanel));
        setStatus(title + " opened.");
    }

    @Override
    public void openNewPromotion() {
        showScreen(PROMOTIONS);
        promotionsPanel.startNewPromotion();
    }

    @Override
    public void openNewCheckout() {
        showScreen(CHECKOUT);
        checkoutPanel.startNewCheckout();
    }

    @Override
    public void openPaymentsForBooking(String bookingId) {
        showScreen(PAYMENTS);
        paymentsPanel.showBooking(bookingId);
    }

    @Override
    public void openRefundsForPayment(String paymentId) {
        showScreen(REFUNDS);
        refundsPanel.showPayment(paymentId);
    }

    @Override
    public void setStatus(String message) {
        lblStatusMessage.setText(message == null || message.isBlank() ? "Ready." : message);
    }

    private void logout() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Signing out is done in the main Event Management System window.\n"
                + "Close EVENTIFY now?", "Logout", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            dispose();
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        pnlSidebar = new javax.swing.JPanel();
        lblLogo = new javax.swing.JLabel();
        lblLogoSubtitle = new javax.swing.JLabel();
        sepSidebar = new javax.swing.JSeparator();
        lblMenuHeader = new javax.swing.JLabel();
        btnNavDashboard = new javax.swing.JButton();
        btnNavEvents = new javax.swing.JButton();
        btnNavBookings = new javax.swing.JButton();
        lblFinanceHeader = new javax.swing.JLabel();
        btnNavPromotions = new javax.swing.JButton();
        btnNavCheckout = new javax.swing.JButton();
        btnNavPayments = new javax.swing.JButton();
        btnNavRefunds = new javax.swing.JButton();
        lblAdminHeader = new javax.swing.JLabel();
        btnNavReports = new javax.swing.JButton();
        btnNavSettings = new javax.swing.JButton();
        pnlSidebarSpacer = new javax.swing.JPanel();
        lblConnection = new javax.swing.JLabel();
        btnNavLogout = new javax.swing.JButton();
        pnlWorkspace = new javax.swing.JPanel();
        pnlTopBar = new javax.swing.JPanel();
        lblPageTitle = new javax.swing.JLabel();
        lblBreadcrumb = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField();
        lblNotifications = new javax.swing.JLabel();
        lblAvatar = new javax.swing.JLabel();
        lblUserName = new javax.swing.JLabel();
        lblUserRole = new javax.swing.JLabel();
        pnlContent = new javax.swing.JPanel();
        pnlStatusBar = new javax.swing.JPanel();
        lblStatusMessage = new javax.swing.JLabel();
        lblBackendMode = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("EVENTIFY - Event Management System");
        getContentPane().setBackground(new java.awt.Color(245, 246, 250));
        setMinimumSize(new java.awt.Dimension(1100, 680));
        getContentPane().setLayout(new java.awt.BorderLayout());
        pnlSidebar.setBackground(new java.awt.Color(32, 52, 81));
        pnlSidebar.setPreferredSize(new java.awt.Dimension(232, 760));
        pnlSidebar.setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 16, 18, 16));
        pnlSidebar.setLayout(new java.awt.GridBagLayout());
        lblLogo.setFont(new java.awt.Font("Segoe UI", 1, 26));
        lblLogo.setForeground(new java.awt.Color(255, 255, 255));
        lblLogo.setText("EVENTIFY");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 8, 0, 0);
        pnlSidebar.add(lblLogo, gridBagConstraints);

        lblLogoSubtitle.setFont(new java.awt.Font("Segoe UI", 0, 12));
        lblLogoSubtitle.setForeground(new java.awt.Color(138, 154, 181));
        lblLogoSubtitle.setText("Event Management System");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 8, 18, 0);
        pnlSidebar.add(lblLogoSubtitle, gridBagConstraints);

        sepSidebar.setBackground(new java.awt.Color(32, 52, 81));
        sepSidebar.setForeground(new java.awt.Color(52, 73, 106));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 14, 0);
        pnlSidebar.add(sepSidebar, gridBagConstraints);

        lblMenuHeader.setFont(new java.awt.Font("Segoe UI", 1, 10));
        lblMenuHeader.setForeground(new java.awt.Color(138, 154, 181));
        lblMenuHeader.setText("MAIN MENU");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 8, 6, 0);
        pnlSidebar.add(lblMenuHeader, gridBagConstraints);

        btnNavDashboard.setBackground(new java.awt.Color(32, 52, 81));
        btnNavDashboard.setFont(new java.awt.Font("Segoe UI", 0, 14));
        btnNavDashboard.setForeground(new java.awt.Color(201, 211, 227));
        btnNavDashboard.setText("Dashboard");
        btnNavDashboard.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNavDashboard.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnNavDashboard.setBorderPainted(false);
        btnNavDashboard.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 3, 0);
        pnlSidebar.add(btnNavDashboard, gridBagConstraints);

        btnNavEvents.setBackground(new java.awt.Color(32, 52, 81));
        btnNavEvents.setFont(new java.awt.Font("Segoe UI", 0, 14));
        btnNavEvents.setForeground(new java.awt.Color(201, 211, 227));
        btnNavEvents.setText("Events");
        btnNavEvents.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNavEvents.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnNavEvents.setBorderPainted(false);
        btnNavEvents.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 3, 0);
        pnlSidebar.add(btnNavEvents, gridBagConstraints);

        btnNavBookings.setBackground(new java.awt.Color(32, 52, 81));
        btnNavBookings.setFont(new java.awt.Font("Segoe UI", 0, 14));
        btnNavBookings.setForeground(new java.awt.Color(201, 211, 227));
        btnNavBookings.setText("Bookings");
        btnNavBookings.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNavBookings.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnNavBookings.setBorderPainted(false);
        btnNavBookings.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 3, 0);
        pnlSidebar.add(btnNavBookings, gridBagConstraints);

        lblFinanceHeader.setFont(new java.awt.Font("Segoe UI", 1, 10));
        lblFinanceHeader.setForeground(new java.awt.Color(138, 154, 181));
        lblFinanceHeader.setText("FINANCE");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(12, 8, 6, 0);
        pnlSidebar.add(lblFinanceHeader, gridBagConstraints);

        btnNavPromotions.setBackground(new java.awt.Color(32, 52, 81));
        btnNavPromotions.setFont(new java.awt.Font("Segoe UI", 0, 14));
        btnNavPromotions.setForeground(new java.awt.Color(201, 211, 227));
        btnNavPromotions.setText("Promotions");
        btnNavPromotions.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNavPromotions.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnNavPromotions.setBorderPainted(false);
        btnNavPromotions.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 3, 0);
        pnlSidebar.add(btnNavPromotions, gridBagConstraints);

        btnNavCheckout.setBackground(new java.awt.Color(32, 52, 81));
        btnNavCheckout.setFont(new java.awt.Font("Segoe UI", 0, 14));
        btnNavCheckout.setForeground(new java.awt.Color(201, 211, 227));
        btnNavCheckout.setText("Checkout");
        btnNavCheckout.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNavCheckout.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnNavCheckout.setBorderPainted(false);
        btnNavCheckout.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 3, 0);
        pnlSidebar.add(btnNavCheckout, gridBagConstraints);

        btnNavPayments.setBackground(new java.awt.Color(32, 52, 81));
        btnNavPayments.setFont(new java.awt.Font("Segoe UI", 0, 14));
        btnNavPayments.setForeground(new java.awt.Color(201, 211, 227));
        btnNavPayments.setText("Payments");
        btnNavPayments.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNavPayments.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnNavPayments.setBorderPainted(false);
        btnNavPayments.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 3, 0);
        pnlSidebar.add(btnNavPayments, gridBagConstraints);

        btnNavRefunds.setBackground(new java.awt.Color(32, 52, 81));
        btnNavRefunds.setFont(new java.awt.Font("Segoe UI", 0, 14));
        btnNavRefunds.setForeground(new java.awt.Color(201, 211, 227));
        btnNavRefunds.setText("Refunds");
        btnNavRefunds.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNavRefunds.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnNavRefunds.setBorderPainted(false);
        btnNavRefunds.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 3, 0);
        pnlSidebar.add(btnNavRefunds, gridBagConstraints);

        lblAdminHeader.setFont(new java.awt.Font("Segoe UI", 1, 10));
        lblAdminHeader.setForeground(new java.awt.Color(138, 154, 181));
        lblAdminHeader.setText("ADMINISTRATION");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(12, 8, 6, 0);
        pnlSidebar.add(lblAdminHeader, gridBagConstraints);

        btnNavReports.setBackground(new java.awt.Color(32, 52, 81));
        btnNavReports.setFont(new java.awt.Font("Segoe UI", 0, 14));
        btnNavReports.setForeground(new java.awt.Color(201, 211, 227));
        btnNavReports.setText("Reports");
        btnNavReports.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNavReports.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnNavReports.setBorderPainted(false);
        btnNavReports.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 3, 0);
        pnlSidebar.add(btnNavReports, gridBagConstraints);

        btnNavSettings.setBackground(new java.awt.Color(32, 52, 81));
        btnNavSettings.setFont(new java.awt.Font("Segoe UI", 0, 14));
        btnNavSettings.setForeground(new java.awt.Color(201, 211, 227));
        btnNavSettings.setText("Settings");
        btnNavSettings.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNavSettings.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnNavSettings.setBorderPainted(false);
        btnNavSettings.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 14;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 3, 0);
        pnlSidebar.add(btnNavSettings, gridBagConstraints);

        pnlSidebarSpacer.setBackground(new java.awt.Color(32, 52, 81));
        pnlSidebarSpacer.setOpaque(false);
        pnlSidebarSpacer.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 15;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        pnlSidebar.add(pnlSidebarSpacer, gridBagConstraints);

        lblConnection.setFont(new java.awt.Font("Segoe UI", 1, 11));
        lblConnection.setForeground(new java.awt.Color(32, 52, 81));
        lblConnection.setText("Checking database...");
        lblConnection.setBackground(new java.awt.Color(233, 162, 59));
        lblConnection.setOpaque(true);
        lblConnection.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblConnection.setBorder(javax.swing.BorderFactory.createEmptyBorder(5, 8, 5, 8));
        lblConnection.setToolTipText("Connection to the shared MongoDB database");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 16;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        pnlSidebar.add(lblConnection, gridBagConstraints);

        btnNavLogout.setBackground(new java.awt.Color(32, 52, 81));
        btnNavLogout.setFont(new java.awt.Font("Segoe UI", 0, 14));
        btnNavLogout.setForeground(new java.awt.Color(201, 211, 227));
        btnNavLogout.setText("Logout");
        btnNavLogout.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNavLogout.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btnNavLogout.setBorderPainted(false);
        btnNavLogout.setFocusPainted(false);
        btnNavLogout.setForeground(new java.awt.Color(242, 184, 181));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 17;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        pnlSidebar.add(btnNavLogout, gridBagConstraints);

        getContentPane().add(pnlSidebar, java.awt.BorderLayout.WEST);

        pnlWorkspace.setBackground(new java.awt.Color(245, 246, 250));
        pnlWorkspace.setPreferredSize(new java.awt.Dimension(1060, 760));
        pnlWorkspace.setLayout(new java.awt.BorderLayout());
        pnlTopBar.setBackground(new java.awt.Color(255, 255, 255));
        pnlTopBar.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, new java.awt.Color(227, 230, 238)), javax.swing.BorderFactory.createEmptyBorder(12, 24, 12, 24)));
        pnlTopBar.setLayout(new java.awt.GridBagLayout());
        lblPageTitle.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblPageTitle.setForeground(new java.awt.Color(32, 52, 81));
        lblPageTitle.setText("Dashboard");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        pnlTopBar.add(lblPageTitle, gridBagConstraints);

        lblBreadcrumb.setFont(new java.awt.Font("Segoe UI", 0, 12));
        lblBreadcrumb.setForeground(new java.awt.Color(120, 131, 151));
        lblBreadcrumb.setText("EVENTIFY  /  Dashboard");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        pnlTopBar.add(lblBreadcrumb, gridBagConstraints);

        txtSearch.setFont(new java.awt.Font("Segoe UI", 0, 13));
        txtSearch.setForeground(new java.awt.Color(38, 52, 74));
        txtSearch.setColumns(18);
        txtSearch.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtSearch.setToolTipText("Search the current table (filters visible rows only)");
        txtSearch.setPreferredSize(new java.awt.Dimension(240, 34));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 16);
        pnlTopBar.add(txtSearch, gridBagConstraints);

        lblNotifications.setFont(new java.awt.Font("Segoe UI", 1, 12));
        lblNotifications.setForeground(new java.awt.Color(233, 162, 59));
        lblNotifications.setText("Notifications");
        lblNotifications.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(233, 162, 59), 1, true), javax.swing.BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        lblNotifications.setToolTipText("Open notifications (NotificationService)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 16);
        pnlTopBar.add(lblNotifications, gridBagConstraints);

        lblAvatar.setFont(new java.awt.Font("Segoe UI", 1, 13));
        lblAvatar.setForeground(new java.awt.Color(255, 255, 255));
        lblAvatar.setText("--");
        lblAvatar.setBackground(new java.awt.Color(117, 87, 217));
        lblAvatar.setOpaque(true);
        lblAvatar.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblAvatar.setPreferredSize(new java.awt.Dimension(38, 38));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 10);
        pnlTopBar.add(lblAvatar, gridBagConstraints);

        lblUserName.setFont(new java.awt.Font("Segoe UI", 1, 13));
        lblUserName.setForeground(new java.awt.Color(38, 52, 74));
        lblUserName.setText("Not signed in");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        pnlTopBar.add(lblUserName, gridBagConstraints);

        lblUserRole.setFont(new java.awt.Font("Segoe UI", 0, 11));
        lblUserRole.setForeground(new java.awt.Color(120, 131, 151));
        lblUserRole.setText("Sign-in pending (Nany)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        pnlTopBar.add(lblUserRole, gridBagConstraints);

        pnlWorkspace.add(pnlTopBar, java.awt.BorderLayout.NORTH);

        pnlContent.setBackground(new java.awt.Color(245, 246, 250));
        pnlContent.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 24, 12, 24));
        pnlContent.setLayout(new java.awt.CardLayout());
        pnlWorkspace.add(pnlContent, java.awt.BorderLayout.CENTER);

        pnlStatusBar.setBackground(new java.awt.Color(255, 255, 255));
        pnlStatusBar.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(1, 0, 0, 0, new java.awt.Color(227, 230, 238)), javax.swing.BorderFactory.createEmptyBorder(6, 24, 6, 24)));
        pnlStatusBar.setLayout(new java.awt.BorderLayout());
        lblStatusMessage.setFont(new java.awt.Font("Segoe UI", 0, 11));
        lblStatusMessage.setForeground(new java.awt.Color(120, 131, 151));
        lblStatusMessage.setText("Ready.");
        pnlStatusBar.add(lblStatusMessage, java.awt.BorderLayout.WEST);

        lblBackendMode.setFont(new java.awt.Font("Segoe UI", 1, 11));
        lblBackendMode.setForeground(new java.awt.Color(233, 162, 59));
        lblBackendMode.setText("Shared MongoDB");
        pnlStatusBar.add(lblBackendMode, java.awt.BorderLayout.EAST);

        pnlWorkspace.add(pnlStatusBar, java.awt.BorderLayout.SOUTH);

        getContentPane().add(pnlWorkspace, java.awt.BorderLayout.CENTER);


        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    /**
     * Opens EVENTIFY on its own, without the server.
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        EventifyTheme.install();
        EventQueue.invokeLater(() -> new MainDashboard().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnNavBookings;
    private javax.swing.JButton btnNavCheckout;
    private javax.swing.JButton btnNavDashboard;
    private javax.swing.JButton btnNavEvents;
    private javax.swing.JButton btnNavLogout;
    private javax.swing.JButton btnNavPayments;
    private javax.swing.JButton btnNavPromotions;
    private javax.swing.JButton btnNavRefunds;
    private javax.swing.JButton btnNavReports;
    private javax.swing.JButton btnNavSettings;
    private javax.swing.JLabel lblAdminHeader;
    private javax.swing.JLabel lblAvatar;
    private javax.swing.JLabel lblBackendMode;
    private javax.swing.JLabel lblBreadcrumb;
    private javax.swing.JLabel lblConnection;
    private javax.swing.JLabel lblFinanceHeader;
    private javax.swing.JLabel lblLogo;
    private javax.swing.JLabel lblLogoSubtitle;
    private javax.swing.JLabel lblMenuHeader;
    private javax.swing.JLabel lblNotifications;
    private javax.swing.JLabel lblPageTitle;
    private javax.swing.JLabel lblStatusMessage;
    private javax.swing.JLabel lblUserName;
    private javax.swing.JLabel lblUserRole;
    private javax.swing.JPanel pnlContent;
    private javax.swing.JPanel pnlSidebar;
    private javax.swing.JPanel pnlSidebarSpacer;
    private javax.swing.JPanel pnlStatusBar;
    private javax.swing.JPanel pnlTopBar;
    private javax.swing.JPanel pnlWorkspace;
    private javax.swing.JSeparator sepSidebar;
    private javax.swing.JTextField txtSearch;
    // End of variables declaration//GEN-END:variables
}
