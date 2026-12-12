package eventmangementsystem.rmi.dto;

import java.util.List;

/**
 * Read-only view objects that the screens display. They are filled by an {@link EventifyBackend}
 * from real records and hold text exactly as it should be shown: amounts are
 * already formatted by the backend, so no screen calculates money.
 */
public final class EventifyViews {

    private EventifyViews() {
    }

    /** Figures for the four dashboard cards. */
    public record DashboardStats(String totalPayments, String totalPaymentsNote,
                                 String successfulPayments, String successfulNote,
                                 String pendingPayments, String pendingNote,
                                 String totalRefunds, String refundsNote) implements java.io.Serializable {
    }

    /** One promotion rule (PromotionRule) as shown in the promotions table and form. */
    public record PromotionView(String ruleId, String eventId, String code, String type,
                                String discountValue, String discountUnit, String validFrom, String validUntil,
                                String earlyBirdDeadline, String minGroupSize, String usageLimit, String usedCount,
                                String status, boolean active) implements java.io.Serializable {
    }

    /** One payment attempt (Payment). Fields the backend does not store are "-". */
    public record PaymentView(String paymentId, String bookingId, String attendeeId, String amount, String method,
                              String status, String date, String reference, String finalised, String source) implements java.io.Serializable {
    }

    /** One refund (Refund). */
    public record RefundView(String refundId, String paymentId, String amount, String reason, String status,
                             String requestedAt, String completedAt, String source) implements java.io.Serializable {
    }

    /** One ticket line of a booking preview. */
    public record TicketLine(String ticketType, String quantity, String unitPrice, String subtotal) implements java.io.Serializable {
    }

    /** Booking information shown on the checkout screen before checkout starts. */
    public record BookingPreview(String bookingId, String attendeeId, String eventId, String bookingType,
                                 String bookingDate, String baseAmount, List<TicketLine> items, String source) implements java.io.Serializable {
    }

    /** What PaymentProcessor reports about how much of a payment can still be refunded. */
    public record RefundableInfo(String paymentId, String paymentStatus, String originalAmount,
                                 String alreadyRefunded, String remainingRefundable, String latestRefundStatus,
                                 String note) implements java.io.Serializable {
    }
}
