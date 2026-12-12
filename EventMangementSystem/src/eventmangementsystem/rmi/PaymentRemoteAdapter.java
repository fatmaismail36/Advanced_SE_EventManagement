package eventmangementsystem.rmi;

import eventmangementsystem.auth.AuthorizationService;
import eventmangementsystem.booking.BookingManager;
import eventmangementsystem.payment.Payment;
import eventmangementsystem.payment.PaymentProcessor;
import eventmangementsystem.payment.Refund;
import eventmangementsystem.rmi.interfaces.RemotePaymentService;
import java.rmi.RemoteException;
import java.util.List;

/**
 * PaymentRemoteAdapter (class diagram, package 8) - the ADAPTER of the Remote Adapter pattern.
 * Target: RemotePaymentService (booking-oriented, session-based). Adaptee: the local PaymentProcessor.
 *
 * Every call: authorizeCaller() -> AuthorizationService.validateSession(), getSessionUser(),
 * authorize(userId, action); then BookingManager.verifyBookingAccess(userId, bookingId, action);
 * then ONE delegation to PaymentProcessor; then toClientStatus().
 * The adapter calculates no amounts, confirms no bookings, issues no tickets and exposes no refunds.
 * Denials always return the same generic NOT_FOUND_OR_NOT_PERMITTED, so a caller cannot probe which
 * bookings exist.
 *
 * Export: EventManagementServer (Nany) exports this object with UnicastRemoteObject.exportObject(adapter, 0)
 * and binds the stub as BINDING_NAME in the single existing registry. It does NOT extend
 * UnicastRemoteObject, so it is exported exactly once, by the server.
 */
public class PaymentRemoteAdapter implements RemotePaymentService {

    public static final String BINDING_NAME = "PaymentService";

    // ----- client statuses (remote contract G.3) -----
    public static final String PAYMENT_PENDING = "PAYMENT_PENDING";
    public static final String PAYMENT_SUCCESSFUL = "PAYMENT_SUCCESSFUL";
    public static final String PAYMENT_FAILED = "PAYMENT_FAILED";
    public static final String NO_PAYMENT = "NO_PAYMENT";
    public static final String REFUND_PENDING = "REFUND_PENDING";
    public static final String REFUND_COMPLETED = "REFUND_COMPLETED";
    public static final String REFUND_FAILED = "REFUND_FAILED";
    public static final String REQUEST_REJECTED = "REQUEST_REJECTED";
    public static final String SERVICE_UNAVAILABLE = "SERVICE_UNAVAILABLE";
    public static final String NOT_FOUND_OR_NOT_PERMITTED = "NOT_FOUND_OR_NOT_PERMITTED";

    // ----- AuthorizationService actions and BookingManager access actions (contracts with Nany and Andro) -----
    public static final String ACTION_PAYMENT_SUBMIT = "MAKE_PAYMENT";     // mapped to the existing RolePermissionManager catalogue
    public static final String ACTION_PAYMENT_RETRY = "MAKE_PAYMENT";
    public static final String ACTION_PAYMENT_VIEW = "VIEW_OWN_BOOKINGS";  // plus booking ownership (verifyBookingAccess)
    public static final String ACTION_REFUND_VIEW = "VIEW_OWN_BOOKINGS";
    public static final String BOOKING_ACCESS_PAY = "PAY";
    public static final String BOOKING_ACCESS_VIEW = "VIEW";

    private static final String REFUND_PREFIX = "REFUND_";

    // ----- diagram attributes -----
    private final PaymentProcessor paymentProcessor;
    private final AuthorizationService authorizationService;
    private final BookingManager bookingManager;

    /** [P] Constructor injection; all three are the server's existing single instances. */
    public PaymentRemoteAdapter(PaymentProcessor paymentProcessor, AuthorizationService authorizationService,
                                BookingManager bookingManager) {
        if (paymentProcessor == null || authorizationService == null || bookingManager == null) {
            throw new IllegalArgumentException("paymentProcessor, authorizationService and bookingManager are required");
        }
        this.paymentProcessor = paymentProcessor;
        this.authorizationService = authorizationService;
        this.bookingManager = bookingManager;
    }

    @Override
    public String submitPayment(String sessionId, String bookingId, String requestId) throws RemoteException {
        try {
            String userId = authorizeCaller(sessionId, ACTION_PAYMENT_SUBMIT);
            if (userId == null || !hasBookingAccess(userId, bookingId, BOOKING_ACCESS_PAY)) {
                return NOT_FOUND_OR_NOT_PERMITTED;
            }
            String paymentId = paymentProcessor.submitPayment(userId, bookingId, requestId);
            return toClientStatus(paymentProcessor.getPaymentStatus(paymentId));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return REQUEST_REJECTED;
        } catch (RuntimeException e) {
            return unavailable("submitPayment", e);
        }
    }

    @Override
    public String retryPayment(String sessionId, String bookingId, String requestId) throws RemoteException {
        try {
            String userId = authorizeCaller(sessionId, ACTION_PAYMENT_RETRY);
            if (userId == null || !hasBookingAccess(userId, bookingId, BOOKING_ACCESS_PAY)) {
                return NOT_FOUND_OR_NOT_PERMITTED;
            }
            String paymentId = paymentProcessor.retryPayment(userId, bookingId, requestId);
            return toClientStatus(paymentProcessor.getPaymentStatus(paymentId));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return REQUEST_REJECTED;
        } catch (RuntimeException e) {
            return unavailable("retryPayment", e);
        }
    }

    @Override
    public String queryPaymentStatus(String sessionId, String bookingId) throws RemoteException {
        try {
            String userId = authorizeCaller(sessionId, ACTION_PAYMENT_VIEW);
            if (userId == null || !hasBookingAccess(userId, bookingId, BOOKING_ACCESS_VIEW)) {
                return NOT_FOUND_OR_NOT_PERMITTED;
            }
            String status = paymentProcessor.getLatestPaymentStatus(bookingId);
            if (Payment.PENDING.equals(status)) {
                // resolve from the gateway's authoritative status; this never charges again
                List<Payment> attempts = paymentProcessor.getBookingPayments(bookingId);
                if (!attempts.isEmpty()) {
                    paymentProcessor.resolvePendingPayment(attempts.get(attempts.size() - 1).getPaymentId());
                }
                status = paymentProcessor.getLatestPaymentStatus(bookingId);
            }
            return toClientStatus(status);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return REQUEST_REJECTED;
        } catch (RuntimeException e) {
            return unavailable("queryPaymentStatus", e);
        }
    }

    @Override
    public String queryRefundStatus(String sessionId, String refundId) throws RemoteException {
        try {
            String userId = authorizeCaller(sessionId, ACTION_REFUND_VIEW);
            if (userId == null) {
                return NOT_FOUND_OR_NOT_PERMITTED;
            }
            String bookingId = paymentProcessor.getRefundBookingId(refundId);
            if (bookingId == null || !hasBookingAccess(userId, bookingId, BOOKING_ACCESS_VIEW)) {
                return NOT_FOUND_OR_NOT_PERMITTED;
            }
            String status = paymentProcessor.getRefundStatus(refundId);
            return status == null ? NOT_FOUND_OR_NOT_PERMITTED : toClientStatus(REFUND_PREFIX + status);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return REQUEST_REJECTED;
        } catch (RuntimeException e) {
            return unavailable("queryRefundStatus", e);
        }
    }

    /**
     * Returns the session's userId when the session is valid and the user may perform the action,
     * otherwise null. Exceptions from AuthorizationService propagate (reported as SERVICE_UNAVAILABLE).
     */
    private String authorizeCaller(String sessionId, String action) {
        if (sessionId == null || sessionId.isBlank()) {
            return null;
        }
        if (!authorizationService.validateSession(sessionId)) {
            return null;
        }
        String userId = authorizationService.getSessionUser(sessionId);
        if (userId == null || userId.isBlank()) {
            return null;
        }
        return authorizationService.authorize(userId, action) ? userId : null;
    }

    private boolean hasBookingAccess(String userId, String bookingId, String access) {
        return bookingId != null && !bookingId.isBlank()
                && bookingManager.verifyBookingAccess(userId, bookingId, access);
    }

    /** Maps internal Payment/Refund statuses to the remote client vocabulary. */
    private String toClientStatus(String internalStatus) {
        if (internalStatus == null) {
            return NO_PAYMENT;
        }
        switch (internalStatus) {
            case Payment.PENDING:
                return PAYMENT_PENDING;
            case Payment.SUCCESSFUL:
                return PAYMENT_SUCCESSFUL;
            case Payment.FAILED:
                return PAYMENT_FAILED;
            case REFUND_PREFIX + Refund.PENDING:
                return REFUND_PENDING;
            case REFUND_PREFIX + Refund.COMPLETED:
                return REFUND_COMPLETED;
            case REFUND_PREFIX + Refund.FAILED:
                return REFUND_FAILED;
            default:
                return SERVICE_UNAVAILABLE;
        }
    }

    private static String unavailable(String operation, RuntimeException e) {
        System.err.println("[PaymentRemoteAdapter] " + operation + " failed: " + e);
        return SERVICE_UNAVAILABLE;
    }
}
