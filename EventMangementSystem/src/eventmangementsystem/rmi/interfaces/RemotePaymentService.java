package eventmangementsystem.rmi.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * RemotePaymentService (class diagram, package 8) - the TARGET interface of the Remote Adapter pattern.
 * Booking-oriented and session-based: the attendee client never sends a user id or an amount.
 *
 * Every method returns one client status string:
 *   PAYMENT_PENDING, PAYMENT_SUCCESSFUL, PAYMENT_FAILED, NO_PAYMENT,
 *   REFUND_PENDING, REFUND_COMPLETED, REFUND_FAILED,
 *   REQUEST_REJECTED, SERVICE_UNAVAILABLE, NOT_FOUND_OR_NOT_PERMITTED.
 *
 * requestId: chosen by the client, 8-100 characters (letters, digits, '-', '_', ':'). Repeat the SAME
 * requestId after an uncertain call (timeout, RemoteException); use a NEW one for each retry.
 * Refunds are deliberately not exposed remotely (cancellation policy, Use Case 6).
 *
 * Bound in the RMI registry under the name "PaymentService" (see PaymentRemoteAdapter.BINDING_NAME).
 */
public interface RemotePaymentService extends Remote {

    /** First payment of a booking (or the existing PENDING/SUCCESSFUL one, never charged twice). */
    String submitPayment(String sessionId, String bookingId, String requestId) throws RemoteException;

    /** New attempt after a FAILED payment, with a new requestId. */
    String retryPayment(String sessionId, String bookingId, String requestId) throws RemoteException;

    /** Status of the booking's latest payment; a PENDING payment is resolved from the gateway first. */
    String queryPaymentStatus(String sessionId, String bookingId) throws RemoteException;

    /** Status of a refund of one of the caller's bookings. */
    String queryRefundStatus(String sessionId, String refundId) throws RemoteException;
}
