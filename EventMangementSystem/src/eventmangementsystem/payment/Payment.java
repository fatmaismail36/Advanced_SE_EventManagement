package eventmangementsystem.payment;

import java.time.LocalDateTime;

/**
 * «entity» Payment - one payment attempt for a booking (class diagram, package 4).
 * Status vocabulary (decision P05): PENDING -> SUCCESSFUL | FAILED; both final states are terminal.
 * DateTime attributes are ISO-8601 strings (decision P03).
 */
public class Payment {

    public static final String PENDING = "PENDING";
    public static final String SUCCESSFUL = "SUCCESSFUL";
    public static final String FAILED = "FAILED";

    /** Amounts are compared after rounding to 2 decimals with this tolerance (decision P09). */
    static final float AMOUNT_TOLERANCE = 0.005f;

    private String paymentId;
    private String bookingId;
    private float amount;
    private String paymentStatus;
    private String gatewayReference;   // [0..1]
    private String paymentDate;
    private String consumedAt;         // [0..1]

    /** [P] New attempt: status PENDING, amount frozen. */
    public Payment(String paymentId, String bookingId, float amount, String paymentDate) {
        this(paymentId, bookingId, amount, PENDING, null, paymentDate, null);
    }

    /** [P] Restores a stored payment. */
    public Payment(String paymentId, String bookingId, float amount, String paymentStatus,
                   String gatewayReference, String paymentDate, String consumedAt) {
        if (paymentId == null || paymentId.isBlank() || bookingId == null || bookingId.isBlank()) {
            throw new IllegalArgumentException("paymentId and bookingId are required");
        }
        if (amount < 0f || Float.isNaN(amount)) {
            throw new IllegalArgumentException("amount cannot be negative");
        }
        if (!PENDING.equals(paymentStatus) && !SUCCESSFUL.equals(paymentStatus) && !FAILED.equals(paymentStatus)) {
            throw new IllegalArgumentException("unknown payment status " + paymentStatus);
        }
        this.paymentId = paymentId;
        this.bookingId = bookingId;
        this.amount = round2(amount);
        this.paymentStatus = paymentStatus;
        this.gatewayReference = gatewayReference;
        this.paymentDate = paymentDate;
        this.consumedAt = consumedAt;
    }

    /** Only PENDING -> SUCCESSFUL and PENDING -> FAILED are legal. Same status again returns true. */
    public boolean updateStatus(String status) {
        if (paymentStatus.equals(status)) {
            return true;
        }
        if (PENDING.equals(paymentStatus) && (SUCCESSFUL.equals(status) || FAILED.equals(status))) {
            paymentStatus = status;
            return true;
        }
        return false;
    }

    public String getPaymentStatus() { return paymentStatus; }

    public float getAmount() { return amount; }

    public boolean isSuccessful() { return SUCCESSFUL.equals(paymentStatus); }

    /** True when this payment belongs to the booking and its amount equals the given amount. */
    public boolean matches(String bookingId, float amount) {
        return this.bookingId.equals(bookingId) && Math.abs(this.amount - round2(amount)) < AMOUNT_TOLERANCE;
    }

    public boolean isConsumed() { return consumedAt != null; }

    /** Marks a successful payment as used by its checkout. Returns false if not successful or already consumed. */
    public boolean markConsumed() {
        if (!isSuccessful() || isConsumed()) {
            return false;
        }
        consumedAt = LocalDateTime.now().withNano(0).toString();
        return true;
    }

    // ----- [P] read-only getters -----
    public String getPaymentId() { return paymentId; }
    public String getBookingId() { return bookingId; }
    public String getGatewayReference() { return gatewayReference; }
    public String getPaymentDate() { return paymentDate; }
    public String getConsumedAt() { return consumedAt; }

    /** [P] package-private: set once by PaymentProcessor when the gateway returns a reference. */
    void setGatewayReference(String reference) {
        if (gatewayReference == null) {
            gatewayReference = reference;
        }
    }

    static float round2(float value) {
        return Math.round(value * 100f) / 100f;
    }

    @Override
    public String toString() {
        return paymentId + " | " + bookingId + " | " + amount + " | " + paymentStatus
                + (gatewayReference == null ? "" : " | " + gatewayReference) + " | " + paymentDate;
    }
}
