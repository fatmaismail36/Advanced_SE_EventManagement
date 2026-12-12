package eventmangementsystem.gui;

import eventmangementsystem.payment.EventifyBackend;

import java.awt.Component;
import java.util.function.Consumer;

/**
 * Pay button of Andro's booking screens (integration).
 *
 * Replaces the former "test payment" that called confirmBooking("SUCCESS")
 * from the GUI. Paying now uses Fatma's real flow, through the server:
 * <ol>
 *   <li>CheckoutService.startCheckout(bookingId) - the amount is calculated
 *       on the server (promotions included), never by the client;</li>
 *   <li>RemotePaymentService.submitPayment(session, bookingId, requestId) -
 *       the Remote Adapter checks the session and the booking owner, and the
 *       PaymentProcessor charges once per requestId (no double charge);</li>
 *   <li>after a verified SUCCESSFUL payment the server's CheckoutService
 *       finalises exactly once: booking CONFIRMED, inventory and seats
 *       confirmed, QR tickets issued, waiting-list offer FULFILLED.</li>
 * </ol>
 * A pending result is polled every 2 s for at most 30 s (PaymentFlow).
 */
final class BookingPayment {

    private BookingPayment() {
    }

    /** Runs the whole payment (blocking). Returns the final PaymentFlow status. */
    static String pay(String bookingId) throws Exception {
        if (bookingId == null) {
            throw new IllegalArgumentException("Book and hold tickets first.");
        }
        EventifyBackend backend = EventifyBackends.get();
        String checkout = backend.checkoutStatus(bookingId);
        if (checkout == null || "NONE".equals(checkout) || "CANCELLED".equals(checkout)
                || "EXPIRED".equals(checkout)) {
            backend.startCheckout(bookingId, null);
            checkout = backend.checkoutStatus(bookingId);
        }
        if ("COMPLETED".equals(checkout)) {
            return PaymentFlow.PAYMENT_SUCCESSFUL;
        }
        boolean retry = "PAYMENT_FAILED".equals(checkout);
        String requestId = retry ? PaymentFlow.newRequestId(bookingId) : PaymentFlow.requestIdFor(bookingId);
        String status = retry ? backend.retryPayment(bookingId, requestId)
                : backend.submitPayment(bookingId, requestId);
        for (int i = 0; PaymentFlow.PAYMENT_PENDING.equals(status) && i < PaymentFlow.MAX_POLLS; i++) {
            Thread.sleep(PaymentFlow.POLL_INTERVAL_MILLIS);
            status = backend.queryPaymentStatus(bookingId);
        }
        PaymentFlow.onStatus(bookingId, status);
        return status;
    }

    /**
     * Pays in the background (never blocks the Swing thread) and then calls
     * onDone on the Swing thread. In the silent test mode it runs at once.
     */
    static void payInBackground(Component owner, String bookingId, Consumer<String> onDone) {
        if (BookingUi.silent()) {
            try {
                onDone.accept(pay(bookingId));
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e.getMessage(), e);
            }
            return;
        }
        EventifyWorker.run(owner, () -> pay(bookingId), onDone,
                error -> BookingUi.error(owner, EventifyWorker.friendly(error)));
    }

    /** The message for a final status; marked when the gateway is simulated. */
    static String describe(String status) {
        boolean simulated;
        try {
            simulated = EventifyBackends.get().isGatewaySimulated();
        } catch (RuntimeException e) {
            simulated = true;
        }
        return PaymentFlow.describe(status, simulated);
    }
}
