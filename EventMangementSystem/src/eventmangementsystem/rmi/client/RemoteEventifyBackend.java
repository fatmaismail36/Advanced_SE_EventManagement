package eventmangementsystem.rmi.client;

import eventmangementsystem.util.FriendlyErrors;

import eventmangementsystem.payment.EventifyBackend;

import eventmangementsystem.rmi.dto.EventifyViews.BookingPreview;
import eventmangementsystem.rmi.dto.EventifyViews.DashboardStats;
import eventmangementsystem.rmi.dto.EventifyViews.PaymentView;
import eventmangementsystem.rmi.dto.EventifyViews.PromotionView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundableInfo;
import eventmangementsystem.rmi.client.RemoteFailure;
import eventmangementsystem.rmi.interfaces.RemoteCommerceService;
import eventmangementsystem.rmi.interfaces.RemotePaymentService;
import eventmangementsystem.util.KeyValuePair;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * CLIENT backend for Fatma's EVENTIFY screens (integration): every operation
 * goes to the server - promotions, checkout and records through
 * RemoteCommerceService, pay/retry/status through RemotePaymentService (the
 * Remote Adapter) - with the signed-in session. The client opens no database
 * connection and creates no payment service. Installed by MainFrame after
 * sign-in with EventifyBackends.install(...).
 */
public final class RemoteEventifyBackend implements EventifyBackend {

    private final Supplier<RemoteCommerceService> commerce;
    private final Supplier<RemotePaymentService> payment;
    private final Supplier<String> session;

    public RemoteEventifyBackend(Supplier<RemoteCommerceService> commerce,
                                 Supplier<RemotePaymentService> payment, Supplier<String> session) {
        if (commerce == null || payment == null || session == null) {
            throw new IllegalArgumentException("commerce, payment and session are required");
        }
        this.commerce = commerce;
        this.payment = payment;
        this.session = session;
    }

    private interface Call<T> {
        T run(RemoteCommerceService c, String sid) throws RemoteException;
    }

    private <T> T call(Call<T> call) {
        try {
            return call.run(commerce.get(), session.get());
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    /** Every feature is provided by the server; access is decided there per call. */
    @Override
    public String unavailableReason(Feature feature) {
        return null;
    }

    @Override
    public String databaseProblem() {
        try {
            return call(RemoteCommerceService::databaseProblem);
        } catch (RuntimeException e) {
            return FriendlyErrors.describe(e);
        }
    }

    @Override
    public boolean isGatewaySimulated() {
        try {
            return call(RemoteCommerceService::isGatewaySimulated);
        } catch (RuntimeException e) {
            return true;   // never present results as real transactions when unsure
        }
    }

    @Override public DashboardStats dashboardStats() { return call(RemoteCommerceService::dashboardStats); }
    @Override public List<PaymentView> recentPayments(int max) { return call((c, s) -> c.recentPayments(s, max)); }
    @Override public List<RefundView> recentRefunds(int max) { return call((c, s) -> c.recentRefunds(s, max)); }
    @Override public List<PromotionView> activePromotions() { return call(RemoteCommerceService::activePromotions); }
    @Override public List<PromotionView> listPromotions(String eventId) { return call((c, s) -> c.listPromotions(s, eventId)); }

    @Override
    public String createPromotion(String eventId, ArrayList<KeyValuePair<String, String>> rule) {
        return call((c, s) -> c.createPromotion(s, eventId, rule));
    }

    @Override
    public boolean updatePromotion(String ruleId, ArrayList<KeyValuePair<String, String>> changes) {
        return call((c, s) -> c.updatePromotion(s, ruleId, changes));
    }

    @Override public boolean deactivatePromotion(String ruleId) { return call((c, s) -> c.deactivatePromotion(s, ruleId)); }
    @Override public BookingPreview loadBooking(String bookingId) { return call((c, s) -> c.loadBooking(s, bookingId)); }

    @Override
    public boolean validatePromotion(String code, String attendeeId, String bookingId) {
        return call((c, s) -> c.validatePromotion(s, code, attendeeId, bookingId));
    }

    @Override public String checkoutStatus(String bookingId) { return call((c, s) -> c.checkoutStatus(s, bookingId)); }
    @Override public String startCheckout(String bookingId, String promoCode) { return call((c, s) -> c.startCheckout(s, bookingId, promoCode)); }
    @Override public List<KeyValuePair<String, String>> orderSummary(String checkoutId) { return call((c, s) -> c.orderSummary(s, checkoutId)); }
    @Override public boolean cancelCheckout(String checkoutId) { return call((c, s) -> c.cancelCheckout(s, checkoutId)); }

    // ---- payment: Fatma's Remote Adapter (RemotePaymentService) ----

    @Override
    public String submitPayment(String bookingId, String requestId) throws Exception {
        return payment.get().submitPayment(session.get(), bookingId, requestId);
    }

    @Override
    public String retryPayment(String bookingId, String requestId) throws Exception {
        return payment.get().retryPayment(session.get(), bookingId, requestId);
    }

    @Override
    public String queryPaymentStatus(String bookingId) throws Exception {
        return payment.get().queryPaymentStatus(session.get(), bookingId);
    }

    @Override public List<PaymentView> listPayments(String bookingId) { return call((c, s) -> c.listPayments(s, bookingId)); }
    @Override public String recheckPayment(String paymentId) { return call((c, s) -> c.recheckPayment(s, paymentId)); }
    @Override public List<RefundView> listRefunds() { return call(RemoteCommerceService::listRefunds); }
    @Override public RefundableInfo refundableInfo(String paymentId) { return call((c, s) -> c.refundableInfo(s, paymentId)); }

    @Override
    public String requestRefund(String paymentId, float amount, String reason) {
        return call((c, s) -> c.requestRefund(s, paymentId, amount, reason));
    }

    @Override public String refundStatus(String refundId) { return call((c, s) -> c.refundStatus(s, refundId)); }
}
