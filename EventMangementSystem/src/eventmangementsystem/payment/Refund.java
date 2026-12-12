package eventmangementsystem.payment;

import java.time.LocalDateTime;

/**
 * «entity» Refund - a full or partial refund of one payment (class diagram, package 4).
 * Status vocabulary (decision P05): PENDING -> COMPLETED | FAILED. Records are never deleted.
 */
public class Refund {

    public static final String PENDING = "PENDING";
    public static final String COMPLETED = "COMPLETED";
    public static final String FAILED = "FAILED";

    private String refundId;
    private String paymentId;
    private float amount;
    private String reason;
    private String refundStatus;
    private String requestedAt;
    private String completedAt;   // [0..1]

    /** [P] New refund request, status PENDING. */
    public Refund(String refundId, String paymentId, float amount, String reason, String requestedAt) {
        this(refundId, paymentId, amount, reason, PENDING, requestedAt, null);
    }

    /** [P] Restores a stored refund. */
    public Refund(String refundId, String paymentId, float amount, String reason, String refundStatus,
                  String requestedAt, String completedAt) {
        if (refundId == null || refundId.isBlank() || paymentId == null || paymentId.isBlank()) {
            throw new IllegalArgumentException("refundId and paymentId are required");
        }
        if (amount <= 0f || Float.isNaN(amount)) {
            throw new IllegalArgumentException("refund amount must be greater than 0");
        }
        if (!PENDING.equals(refundStatus) && !COMPLETED.equals(refundStatus) && !FAILED.equals(refundStatus)) {
            throw new IllegalArgumentException("unknown refund status " + refundStatus);
        }
        this.refundId = refundId;
        this.paymentId = paymentId;
        this.amount = Payment.round2(amount);
        this.reason = reason;
        this.refundStatus = refundStatus;
        this.requestedAt = requestedAt;
        this.completedAt = completedAt;
    }

    /** Only PENDING -> COMPLETED (sets completedAt) and PENDING -> FAILED are legal. */
    public boolean updateStatus(String status) {
        if (refundStatus.equals(status)) {
            return true;
        }
        if (!PENDING.equals(refundStatus) || !(COMPLETED.equals(status) || FAILED.equals(status))) {
            return false;
        }
        refundStatus = status;
        if (COMPLETED.equals(status)) {
            completedAt = LocalDateTime.now().withNano(0).toString();
        }
        return true;
    }

    public String getRefundStatus() { return refundStatus; }

    public boolean isCompleted() { return COMPLETED.equals(refundStatus); }

    // ----- [P] read-only getters -----
    public String getRefundId() { return refundId; }
    public String getPaymentId() { return paymentId; }
    public float getAmount() { return amount; }
    public String getReason() { return reason; }
    public String getRequestedAt() { return requestedAt; }
    public String getCompletedAt() { return completedAt; }

    @Override
    public String toString() {
        return refundId + " | " + paymentId + " | " + amount + " | " + refundStatus + " | " + reason;
    }
}
