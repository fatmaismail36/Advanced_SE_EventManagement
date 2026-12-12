package eventmangementsystem.payment;

/**
 * «interface» CheckoutPaymentHandler (class diagram, package 4).
 * A single dependency-inversion callback from PaymentProcessor to CheckoutService
 * (one implementer, no subscription list - it is NOT an Observer).
 */
public interface CheckoutPaymentHandler {

    /** The amount the booking must pay, computed on the server (never supplied by a client). */
    float getAuthoritativeAmount(String bookingId);

    /** Called by PaymentProcessor only after an authoritative SUCCESS; finalises the checkout once. */
    boolean onPaymentConfirmed(String bookingId, String paymentReference);
}
