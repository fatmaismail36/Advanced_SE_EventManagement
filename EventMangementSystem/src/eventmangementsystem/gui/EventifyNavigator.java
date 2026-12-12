package eventmangementsystem.gui;

/**
 * Navigation services the main window offers to the screens, so a screen can open another screen
 * without knowing the main window.
 */
public interface EventifyNavigator {

    String DASHBOARD = "dashboard";
    String EVENTS = "events";
    String BOOKINGS = "bookings";
    String PROMOTIONS = "promotions";
    String CHECKOUT = "checkout";
    String PAYMENTS = "payments";
    String REFUNDS = "refunds";
    String REPORTS = "reports";
    String SETTINGS = "settings";

    void showScreen(String key);

    void openNewPromotion();

    void openNewCheckout();

    void openPaymentsForBooking(String bookingId);

    void openRefundsForPayment(String paymentId);

    /** Short message in the status bar. */
    void setStatus(String message);
}
