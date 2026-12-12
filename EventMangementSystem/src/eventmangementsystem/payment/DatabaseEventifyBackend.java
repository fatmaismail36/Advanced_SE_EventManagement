package eventmangementsystem.payment;

import eventmangementsystem.util.FriendlyErrors;

import eventmangementsystem.db.DatabaseManager;
import eventmangementsystem.rmi.dto.EventifyViews.BookingPreview;
import eventmangementsystem.rmi.dto.EventifyViews.DashboardStats;
import eventmangementsystem.rmi.dto.EventifyViews.PaymentView;
import eventmangementsystem.rmi.dto.EventifyViews.PromotionView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundableInfo;
import eventmangementsystem.payment.Payment;
import eventmangementsystem.payment.PaymentRecordsRepository;
import eventmangementsystem.payment.PromotionRule;
import eventmangementsystem.payment.Refund;
import eventmangementsystem.util.KeyValuePair;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * READ-ONLY backend: shows the real records of the shared database through the existing DatabaseManager.
 *
 * It never writes, so it can create no collection and change no record. An empty collection gives an empty
 * list, a connection problem is thrown to the screen, and there is no substitute data. Every operation that
 * changes something belongs to a business service and is refused here with the reason;
 * LiveEventifyBackend overrides those operations.
 */
public class DatabaseEventifyBackend implements EventifyBackend {

    private static final String NOT_RECORDED = "-";
    private static boolean opened;

    private final PaymentRecordsRepository records = new PaymentRecordsRepository();

    @Override
    public String unavailableReason(Feature feature) {
        return IntegrationStatus.pendingReason(feature);
    }

    @Override
    public String databaseProblem() {
        try {
            return database().isSharedAvailable() ? null : "The shared database is not reachable.";
        } catch (RuntimeException e) {
            return FriendlyErrors.describe(e);
        }
    }

    /** PaymentProcessor has only its simulated gateway. Return false when a real gateway replaces it. */
    @Override
    public boolean isGatewaySimulated() {
        return true;
    }

    /** The server's single DatabaseManager (this backend runs only inside the server). */
    private static synchronized DatabaseManager database() {
        DatabaseManager db = DatabaseManager.get();
        if (!opened) {
            opened = true;
            db.isSharedAvailable();   // the first contact with Atlas can take longer than one short timeout
        }
        return db;
    }

    // ================================================================= reading

    @Override
    public DashboardStats dashboardStats() {
        database();
        long total = records.countPayments(null);
        long refunds = records.countRefunds();
        return new DashboardStats(String.valueOf(total), total == 0 ? "No payments recorded" : "Recorded payment attempts",
                String.valueOf(records.countPayments(Payment.SUCCESSFUL)), "Simulated gateway",
                String.valueOf(records.countPayments(Payment.PENDING)), "Waiting for the gateway",
                String.valueOf(refunds), refunds == 0 ? "No refunds recorded" : "Recorded refund requests");
    }

    @Override
    public List<PaymentView> recentPayments(int max) {
        return first(listPayments(null), max);
    }

    @Override
    public List<RefundView> recentRefunds(int max) {
        return first(listRefunds(), max);
    }

    @Override
    public List<PromotionView> activePromotions() {
        List<PromotionView> result = listPromotions(null);
        result.removeIf(p -> !"ACTIVE".equals(p.status()));
        return result;
    }

    @Override
    public List<PromotionView> listPromotions(String eventId) {
        database();
        ArrayList<KeyValuePair<String, Integer>> usage = records.promotionUsage();
        String now = LocalDateTime.now().withNano(0).toString();
        List<PromotionView> result = new ArrayList<>();
        for (PromotionRule r : records.findPromotions(eventId)) {
            Integer recordedUses = KeyValuePair.valueOf(usage, r.getRuleId());
            int used = recordedUses == null ? 0 : recordedUses;
            String status = !r.getActive() ? "INACTIVE" : !r.hasQuotaRemaining(used) ? "LIMIT REACHED"
                    : r.isActive(now) ? "ACTIVE" : "NOT CURRENT";
            result.add(new PromotionView(r.getRuleId(), r.getEventId(), r.getPromotionCode(), r.getPromotionType(),
                    plain(r.getDiscountValue()), r.getDiscountUnit(), text(r.getValidFrom()), text(r.getValidUntil()),
                    text(r.getEarlyBirdDeadline()), r.getMinGroupSize() == null ? "" : r.getMinGroupSize().toString(),
                    String.valueOf(r.getUsageLimit()), String.valueOf(used), status, r.getActive()));
        }
        return result;
    }

    @Override
    public List<PaymentView> listPayments(String bookingId) {
        database();
        ArrayList<KeyValuePair<String, String>> attendees = records.attendeesOfBookings();
        List<PaymentView> result = new ArrayList<>();
        for (Payment p : records.findPayments(bookingId)) {
            result.add(new PaymentView(p.getPaymentId(), p.getBookingId(), recorded(KeyValuePair.valueOf(attendees, p.getBookingId())),
                    money(p.getAmount()), NOT_RECORDED, p.getPaymentStatus(), recorded(p.getPaymentDate()).replace('T', ' '),
                    recorded(p.getGatewayReference()), p.isConsumed() ? "Yes" : "No", "Shared MongoDB"));
        }
        return result;
    }

    @Override
    public List<RefundView> listRefunds() {
        database();
        List<RefundView> result = new ArrayList<>();
        for (Refund r : records.findRefunds(null)) {
            result.add(new RefundView(r.getRefundId(), r.getPaymentId(), money(r.getAmount()), recorded(r.getReason()),
                    r.getRefundStatus(), recorded(r.getRequestedAt()).replace('T', ' '),
                    recorded(r.getCompletedAt()).replace('T', ' '), "Shared MongoDB"));
        }
        return result;
    }

    @Override
    public RefundableInfo refundableInfo(String paymentId) {
        database();
        Payment p = records.findPayment(paymentId);
        if (p == null) {
            throw new IllegalArgumentException("Payment " + paymentId + " was not found.");
        }
        List<Refund> refunds = records.findRefunds(paymentId);
        String remaining = remainingRefundable(paymentId);
        return new RefundableInfo(paymentId, p.getPaymentStatus(), money(p.getAmount()), money(records.refundedAmount(paymentId)),
                remaining, refunds.isEmpty() ? NOT_RECORDED : refunds.get(0).getRefundStatus(),
                NOT_RECORDED.equals(remaining) ? "The refund limit is unknown until PaymentProcessor is connected." : "");
    }

    /** The limit is a rule of PaymentProcessor, so it is unknown here. */
    protected String remainingRefundable(String paymentId) {
        return NOT_RECORDED;
    }

    @Override
    public String refundStatus(String refundId) {
        database();
        return records.findRefundStatus(refundId);
    }

    // ================================================================= operations of the business services

    private UnsupportedOperationException notConnected(Feature feature) {
        return new UnsupportedOperationException(unavailableReason(feature));
    }

    @Override
    public String createPromotion(String eventId, ArrayList<KeyValuePair<String, String>> rule) {
        throw notConnected(Feature.PROMOTIONS);
    }

    @Override
    public boolean updatePromotion(String ruleId, ArrayList<KeyValuePair<String, String>> changes) {
        throw notConnected(Feature.PROMOTIONS);
    }

    @Override
    public boolean deactivatePromotion(String ruleId) {
        throw notConnected(Feature.PROMOTIONS);
    }

    @Override
    public BookingPreview loadBooking(String bookingId) {
        throw notConnected(Feature.BOOKING_PREVIEW);
    }

    @Override
    public boolean validatePromotion(String code, String attendeeId, String bookingId) {
        throw notConnected(Feature.PROMOTIONS);
    }

    @Override
    public String checkoutStatus(String bookingId) {
        throw notConnected(Feature.CHECKOUT);
    }

    @Override
    public String startCheckout(String bookingId, String promoCode) {
        throw notConnected(Feature.CHECKOUT);
    }

    @Override
    public List<KeyValuePair<String, String>> orderSummary(String checkoutId) {
        throw notConnected(Feature.CHECKOUT);
    }

    @Override
    public boolean cancelCheckout(String checkoutId) {
        throw notConnected(Feature.CHECKOUT);
    }

    @Override
    public String submitPayment(String bookingId, String requestId) throws Exception {
        throw notConnected(Feature.REMOTE_PAYMENT);
    }

    @Override
    public String retryPayment(String bookingId, String requestId) throws Exception {
        throw notConnected(Feature.REMOTE_PAYMENT);
    }

    @Override
    public String queryPaymentStatus(String bookingId) throws Exception {
        throw notConnected(Feature.REMOTE_PAYMENT);
    }

    @Override
    public String recheckPayment(String paymentId) {
        throw notConnected(Feature.PAYMENT_PROCESSOR);
    }

    @Override
    public String requestRefund(String paymentId, float amount, String reason) {
        throw notConnected(Feature.PAYMENT_PROCESSOR);
    }

    // ================================================================= formatting only

    static String money(double amount) {
        return String.format(Locale.US, "%,.2f", amount);
    }

    private static <T> List<T> first(List<T> list, int max) {
        return list.subList(0, Math.min(max, list.size()));
    }

    private static String plain(float value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }

    private static String recorded(String value) {
        return value == null || value.isBlank() ? NOT_RECORDED : value;
    }
}
