package eventmangementsystem.payment;

import eventmangementsystem.rmi.dto.EventifyViews.BookingPreview;
import eventmangementsystem.payment.CheckoutService;
import eventmangementsystem.payment.PaymentProcessor;
import eventmangementsystem.payment.PromotionManager;
import eventmangementsystem.rmi.interfaces.RemotePaymentService;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * LIVE backend: the real records plus the operations of the real payment classes, following decision H-1.
 *
 * <ul>
 *   <li>Promotions, checkout and order summary: PromotionManager and CheckoutService, called directly
 *       (these screens run in the server JVM).</li>
 *   <li>Pay, retry and payment status: the RemotePaymentService RMI stub (binding name "PaymentService").</li>
 *   <li>Refunds and the re-check of a pending payment: PaymentProcessor (server JVM, admin screens).</li>
 *   <li>Lists: the stored records, see {@link DatabaseEventifyBackend}.</li>
 * </ul>
 * The instances are created by the server's composition root and passed in; this class never creates them
 * and never calculates an amount. A null service switches off only its own feature, with the reason.
 */
public class LiveEventifyBackend extends DatabaseEventifyBackend {

    private final PromotionManager promotionManager;
    private final CheckoutService checkoutService;
    private final PaymentProcessor paymentProcessor;
    private final Callable<RemotePaymentService> paymentService;
    private final Supplier<String> sessionId;
    private final Function<String, BookingPreview> bookingLookup;

    /**
     * Any argument may be null while its owner's module is not integrated.
     * @param paymentService looks up the RMI stub of PaymentRemoteAdapter (Nany's server binds it)
     * @param sessionId      session id of the signed-in user, from AuthorizationService (Nany)
     * @param bookingLookup  booking details and ticket lines, from BookingManager (Andro)
     */
    public LiveEventifyBackend(PromotionManager promotionManager, CheckoutService checkoutService,
                               PaymentProcessor paymentProcessor, Callable<RemotePaymentService> paymentService,
                               Supplier<String> sessionId, Function<String, BookingPreview> bookingLookup) {
        this.promotionManager = promotionManager;
        this.checkoutService = checkoutService;
        this.paymentProcessor = paymentProcessor;
        this.paymentService = paymentService;
        this.sessionId = sessionId;
        this.bookingLookup = bookingLookup;
    }

    /** Real records only: every service is pending. Used until the server connects its services. */
    public static LiveEventifyBackend withoutServices() {
        return new LiveEventifyBackend(null, null, null, null, null, null);
    }

    @Override
    public String unavailableReason(Feature feature) {
        boolean connected = switch (feature) {
            case PROMOTIONS -> promotionManager != null;
            case BOOKING_PREVIEW -> bookingLookup != null;
            case CHECKOUT -> checkoutService != null;
            case REMOTE_PAYMENT -> paymentService != null && sessionId != null;
            case PAYMENT_PROCESSOR -> paymentProcessor != null;
        };
        return connected ? null : super.unavailableReason(feature);
    }

    // ================================================================= promotions

    @Override
    public String createPromotion(String eventId, ArrayList<KeyValuePair<String, String>> rule) {
        return promotionManager == null ? super.createPromotion(eventId, rule) : promotionManager.createPromotionRule(eventId, rule);
    }

    @Override
    public boolean updatePromotion(String ruleId, ArrayList<KeyValuePair<String, String>> changes) {
        return promotionManager == null ? super.updatePromotion(ruleId, changes) : promotionManager.updatePromotionRule(ruleId, changes);
    }

    @Override
    public boolean deactivatePromotion(String ruleId) {
        return promotionManager == null ? super.deactivatePromotion(ruleId) : promotionManager.deactivatePromotionRule(ruleId);
    }

    @Override
    public boolean validatePromotion(String code, String attendeeId, String bookingId) {
        return promotionManager == null ? super.validatePromotion(code, attendeeId, bookingId)
                : promotionManager.validatePromotion(code, attendeeId, bookingId);
    }

    // ================================================================= checkout

    @Override
    public BookingPreview loadBooking(String bookingId) {
        return bookingLookup == null ? super.loadBooking(bookingId) : bookingLookup.apply(bookingId);
    }

    @Override
    public String checkoutStatus(String bookingId) {
        return checkoutService == null ? super.checkoutStatus(bookingId) : checkoutService.getCheckoutStatus(bookingId);
    }

    @Override
    public String startCheckout(String bookingId, String promoCode) {
        return checkoutService == null ? super.startCheckout(bookingId, promoCode) : checkoutService.startCheckout(bookingId, promoCode);
    }

    @Override
    public List<KeyValuePair<String, String>> orderSummary(String checkoutId) {
        return checkoutService == null ? super.orderSummary(checkoutId) : checkoutService.getOrderSummary(checkoutId);
    }

    @Override
    public boolean cancelCheckout(String checkoutId) {
        return checkoutService == null ? super.cancelCheckout(checkoutId) : checkoutService.cancelCheckout(checkoutId);
    }

    // ================================================================= payment over RMI

    private boolean remoteConnected() {
        return paymentService != null && sessionId != null;
    }

    @Override
    public String submitPayment(String bookingId, String requestId) throws Exception {
        return remoteConnected() ? paymentService.call().submitPayment(sessionId.get(), bookingId, requestId)
                : super.submitPayment(bookingId, requestId);
    }

    @Override
    public String retryPayment(String bookingId, String requestId) throws Exception {
        return remoteConnected() ? paymentService.call().retryPayment(sessionId.get(), bookingId, requestId)
                : super.retryPayment(bookingId, requestId);
    }

    @Override
    public String queryPaymentStatus(String bookingId) throws Exception {
        return remoteConnected() ? paymentService.call().queryPaymentStatus(sessionId.get(), bookingId)
                : super.queryPaymentStatus(bookingId);
    }

    // ================================================================= PaymentProcessor

    @Override
    public String recheckPayment(String paymentId) {
        return paymentProcessor == null ? super.recheckPayment(paymentId) : paymentProcessor.resolvePendingPayment(paymentId);
    }

    @Override
    protected String remainingRefundable(String paymentId) {
        return paymentProcessor == null ? super.remainingRefundable(paymentId) : money(paymentProcessor.getRefundableAmount(paymentId));
    }

    @Override
    public String requestRefund(String paymentId, float amount, String reason) {
        return paymentProcessor == null ? super.requestRefund(paymentId, amount, reason)
                : paymentProcessor.requestRefund(paymentId, amount, reason);
    }
}
