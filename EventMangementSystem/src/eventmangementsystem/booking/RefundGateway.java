package eventmangementsystem.booking;

/**
 * The refund operations CancellationManager needs from the payment side.
 *
 * Dependency Inversion: the booking package owns this interface and the
 * payment package's PaymentProcessor implements it. Before, CancellationManager
 * used PaymentProcessor, Payment and Refund directly while the payment
 * package (CheckoutService, PromotionManager) also used the booking package,
 * which formed the booking <-> payment package cycle.
 *
 * PaymentProcessor keeps every rule it had: the refundable amount is
 * reserved atomically, so a refund can never be paid twice.
 */
public interface RefundGateway {

    /** Status reported by {@link #getRefundStatus(String)} for a failed refund (same value as payment.Refund.FAILED). */
    String REFUND_FAILED = "FAILED";

    /** Id of the booking's latest SUCCESSFUL payment, or null if it has none. */
    String findSuccessfulPaymentId(String bookingId);

    /** Amount of the payment that has not been refunded yet. */
    float getRefundableAmount(String paymentId);

    /** Requests a refund and returns its refundId. Throws if it is refused. */
    String requestRefund(String paymentId, float amount, String reason);

    /** Current status of the refund (for example COMPLETED, PENDING, FAILED), or null if unknown. */
    String getRefundStatus(String refundId);
}
