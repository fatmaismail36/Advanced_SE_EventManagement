package eventmangementsystem.payment;

import eventmangementsystem.rmi.dto.EventifyViews.BookingPreview;
import eventmangementsystem.rmi.dto.EventifyViews.DashboardStats;
import eventmangementsystem.rmi.dto.EventifyViews.PaymentView;
import eventmangementsystem.rmi.dto.EventifyViews.PromotionView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundableInfo;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.List;

/**
 * The only door between the EVENTIFY screens and the business layer.
 *
 * Two implementations exist, and neither contains sample data:
 * <ul>
 *   <li>DatabaseEventifyBackend: reads the real records of the shared database and refuses every operation
 *       that belongs to a business service.</li>
 *   <li>LiveEventifyBackend: adds the operations of the real PromotionManager, CheckoutService,
 *       PaymentProcessor (server JVM) and RemotePaymentService (RMI), as agreed in decision H-1.</li>
 * </ul>
 * Every method may be slow (database or RMI), so screens call it through {@link EventifyWorker},
 * never on the Swing event thread. Business errors arrive as IllegalArgumentException or
 * IllegalStateException with a message for the user; a feature whose service is not connected yet throws
 * UnsupportedOperationException. Nothing reports success for a service that did not run.
 */
public interface EventifyBackend {

    /** Groups of operations that depend on a service. */
    enum Feature { PROMOTIONS, BOOKING_PREVIEW, CHECKOUT, REMOTE_PAYMENT, PAYMENT_PROCESSOR }

    /** Null when the feature works. Otherwise the reason: a short first line, then optional details. */
    String unavailableReason(Feature feature);

    /** Null when the shared database answers now; otherwise the problem in words for the user. */
    String databaseProblem();

    /** True while PaymentProcessor uses its built-in simulated gateway, so no result is a real transaction. */
    boolean isGatewaySimulated();

    // ----------------------------------------------------------------- dashboard
    DashboardStats dashboardStats();

    List<PaymentView> recentPayments(int max);

    List<RefundView> recentRefunds(int max);

    List<PromotionView> activePromotions();

    // ----------------------------------------------------------------- promotions (PromotionManager, server JVM)
    /** Promotion rules of one event; a blank eventId means every event when the backend supports it. */
    List<PromotionView> listPromotions(String eventId);

    /**
     * Creates a rule. {@code rule} uses the PromotionManager.createPromotionRule keys (promotionCode,
     * promotionType, discountValue, discountUnit, validFrom, validUntil, earlyBirdDeadline, minGroupSize,
     * usageLimit, active).
     * @return the new rule id
     */
    String createPromotion(String eventId, ArrayList<KeyValuePair<String, String>> rule);

    /** Applies changes through PromotionManager.updatePromotionRule; false when nothing was saved. */
    boolean updatePromotion(String ruleId, ArrayList<KeyValuePair<String, String>> changes);

    boolean deactivatePromotion(String ruleId);

    // ----------------------------------------------------------------- checkout (CheckoutService, server JVM)
    BookingPreview loadBooking(String bookingId);

    boolean validatePromotion(String code, String attendeeId, String bookingId);

    /** NONE, STARTED, PAYMENT_PENDING, PAYMENT_FAILED, COMPLETED, CANCELLED or EXPIRED. */
    String checkoutStatus(String bookingId);

    /** @return the checkoutId */
    String startCheckout(String bookingId, String promoCode);

    /** Keys: checkoutId, bookingId, eventId, subtotal, promoCode, discount, total, status, expiresAt. */
    List<KeyValuePair<String, String>> orderSummary(String checkoutId);

    boolean cancelCheckout(String checkoutId);

    // ----------------------------------------------------------------- payment (RemotePaymentService over RMI)
    /** @return a client status such as PAYMENT_SUCCESSFUL (see {@link PaymentFlow}) */
    String submitPayment(String bookingId, String requestId) throws Exception;

    String retryPayment(String bookingId, String requestId) throws Exception;

    String queryPaymentStatus(String bookingId) throws Exception;

    // ----------------------------------------------------------------- payment records (PaymentProcessor)
    /** Payment attempts of a booking; a null/blank bookingId means recent payments when supported. */
    List<PaymentView> listPayments(String bookingId);

    /** Re-checks a pending payment with the gateway (never charges again). Returns the status. */
    String recheckPayment(String paymentId);

    // ----------------------------------------------------------------- refunds (PaymentProcessor)
    List<RefundView> listRefunds();

    RefundableInfo refundableInfo(String paymentId);

    /** PaymentProcessor validates the amount against the refundable amount. @return the refundId */
    String requestRefund(String paymentId, float amount, String reason);

    /** PENDING, COMPLETED, FAILED or null when unknown. */
    String refundStatus(String refundId);
}
