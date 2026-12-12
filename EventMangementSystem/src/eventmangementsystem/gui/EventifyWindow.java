package eventmangementsystem.gui;

import java.awt.BorderLayout;
import java.awt.EventQueue;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.WindowConstants;

/**
 * Window that shows one EVENTIFY screen on its own, used only by the main methods of the panels
 * (Shift+F6 in NetBeans). The application itself shows the same panels inside {@link MainDashboard}.
 *
 * The screen gets the same backend as in the application. A button that leads to another screen opens the
 * main window on that screen.
 */
final class EventifyWindow extends javax.swing.JFrame implements EventifyNavigator {

    private final JLabel lblStatus = new JLabel("Ready.");
    private MainDashboard dashboard;

    private EventifyWindow(String title, JComponent panel) {
        super("EVENTIFY - " + title);
        JScrollPane scroll = new JScrollPane(new MainDashboard.ScreenHolder(panel));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(EventifyTheme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getHorizontalScrollBar().setUnitIncrement(16);
        lblStatus.setForeground(EventifyTheme.MUTED);
        lblStatus.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        javax.swing.JPanel content = new javax.swing.JPanel(new BorderLayout());
        content.setBackground(EventifyTheme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        content.add(scroll, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);
        add(lblStatus, BorderLayout.SOUTH);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1180, 800);
        setLocationRelativeTo(null);
    }

    /** Called by the main method of a panel. The panel is created on the Swing event thread. */
    static void open(String title, Supplier<? extends JComponent> panel) {
        EventifyTheme.install();
        EventQueue.invokeLater(() -> {
            JComponent content = panel.get();
            EventifyWindow window = new EventifyWindow(title, content);
            if (content instanceof EventifyScreen screen) {
                screen.bind(EventifyBackends.get(), window);
            }
            window.setVisible(true);
        });
    }

    private MainDashboard dashboard() {
        if (dashboard == null || !dashboard.isDisplayable()) {
            dashboard = new MainDashboard();
            dashboard.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);   // this window stays open
        }
        dashboard.setVisible(true);
        dashboard.toFront();
        return dashboard;
    }

    @Override
    public void showScreen(String key) {
        dashboard().showScreen(key);
    }

    @Override
    public void openNewPromotion() {
        dashboard().openNewPromotion();
    }

    @Override
    public void openNewCheckout() {
        dashboard().openNewCheckout();
    }

    @Override
    public void openPaymentsForBooking(String bookingId) {
        dashboard().openPaymentsForBooking(bookingId);
    }

    @Override
    public void openRefundsForPayment(String paymentId) {
        dashboard().openRefundsForPayment(paymentId);
    }

    @Override
    public void setStatus(String message) {
        lblStatus.setText(message == null || message.isBlank() ? "Ready." : message);
    }
}
