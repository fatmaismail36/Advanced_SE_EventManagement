package eventmangementsystem.gui;

import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.UUID;

/**
 * Client-side payment rules from the GUI handoff (section 6): the status words returned by
 * RemotePaymentService, the message shown for each, and the requestId rule that prevents double
 * charging (one requestId per Pay/Retry click, reused for every repeat of that same click).
 *
 * The status words mirror the constants of eventmangementsystem.rmi.PaymentRemoteAdapter. They are
 * repeated here because that class needs teammate code to compile; keep both in step.
 */
public final class PaymentFlow {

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

    /** Poll every 2 seconds for up to 30 seconds while a payment is pending. */
    public static final int POLL_INTERVAL_MILLIS = 2000;
    public static final int MAX_POLLS = 15;

    // bookingId -> requestId of the current payment attempt (one per booking). Every read and update is
    // synchronized on the list, so "reuse or create" stays one atomic step (was ConcurrentHashMap.computeIfAbsent).
    private static final ArrayList<KeyValuePair<String, String>> PENDING_REQUESTS = new ArrayList<>();

    private PaymentFlow() {
    }

    /** The requestId of the current Pay click for this booking; created on first use and then reused. */
    public static String requestIdFor(String bookingId) {
        synchronized (PENDING_REQUESTS) {
            String id = KeyValuePair.valueOf(PENDING_REQUESTS, bookingId);
            if (id == null) {
                id = UUID.randomUUID().toString();
                KeyValuePair.put(PENDING_REQUESTS, bookingId, id);
            }
            return id;
        }
    }

    /** A new requestId, used only for a new Retry after PAYMENT_FAILED. */
    public static String newRequestId(String bookingId) {
        String id = UUID.randomUUID().toString();
        synchronized (PENDING_REQUESTS) {
            KeyValuePair.put(PENDING_REQUESTS, bookingId, id);
        }
        return id;
    }

    /** Applies the requestId rule for a status that came back from the server. */
    public static void onStatus(String bookingId, String status) {
        if (PAYMENT_SUCCESSFUL.equals(status) || PAYMENT_FAILED.equals(status) || REQUEST_REJECTED.equals(status)) {
            synchronized (PENDING_REQUESTS) {
                KeyValuePair.remove(PENDING_REQUESTS, bookingId);
            }
        }
        // PENDING, SERVICE_UNAVAILABLE and network errors keep the requestId, so a repeat cannot charge twice.
    }

    /** Shown wherever a payment or refund result appears while PaymentProcessor has no real gateway. */
    public static final String SIMULATED_NOTICE = "SIMULATED GATEWAY: not a real transaction, no money is moved.";

    /** The message the user sees for a status (handoff section 6), marked when the gateway is simulated. */
    public static String describe(String status, boolean simulatedGateway) {
        String suffix = simulatedGateway ? "\n\n" + SIMULATED_NOTICE : "";
        if (status == null) {
            return "No status returned." + suffix;
        }
        return switch (status) {
            case PAYMENT_SUCCESSFUL -> "Payment successful. Your tickets will arrive by notification." + suffix;
            case PAYMENT_PENDING -> "Payment is being processed. The status is checked every 2 seconds." + suffix;
            case PAYMENT_FAILED -> "Payment failed. You can retry the payment." + suffix;
            case NO_PAYMENT -> "This booking has not been paid yet." + suffix;
            case REQUEST_REJECTED -> "This payment cannot be made now. Reopen the checkout and try again." + suffix;
            case NOT_FOUND_OR_NOT_PERMITTED -> "Booking not found or not allowed." + suffix;
            case SERVICE_UNAVAILABLE -> "Payment service unavailable, try again. The same request will be repeated." + suffix;
            case REFUND_PENDING -> "Refund is being processed." + suffix;
            case REFUND_COMPLETED -> "Refund completed." + suffix;
            case REFUND_FAILED -> "Refund failed." + suffix;
            default -> status + suffix;
        };
    }
}
