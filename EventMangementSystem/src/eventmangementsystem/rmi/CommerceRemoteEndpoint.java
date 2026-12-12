package eventmangementsystem.rmi;

import eventmangementsystem.rmi.dto.EventifyViews.BookingPreview;
import eventmangementsystem.rmi.dto.EventifyViews.DashboardStats;
import eventmangementsystem.rmi.dto.EventifyViews.PaymentView;
import eventmangementsystem.rmi.dto.EventifyViews.PromotionView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundableInfo;
import eventmangementsystem.rmi.dto.EventifyViews.TicketLine;
import eventmangementsystem.payment.LiveEventifyBackend;
import eventmangementsystem.model.Booking;
import eventmangementsystem.model.BookingItem;
import eventmangementsystem.model.TicketType;
import eventmangementsystem.payment.Payment;
import eventmangementsystem.payment.PromotionRule;
import eventmangementsystem.rmi.interfaces.RemoteCommerceService;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Server endpoint for Fatma's EVENTIFY screens.
 *
 * It wraps Fatma's own LiveEventifyBackend, built here on the server with the
 * SAME PromotionManager, CheckoutService, PaymentProcessor and
 * PaymentRemoteAdapter as everything else, and adds the access rules:
 * <ul>
 *   <li>checkout and own payments: the booking's owner (MAKE_PAYMENT)</li>
 *   <li>promotions: MANAGE_PROMOTIONS for the rule's event (organizer or super admin)</li>
 *   <li>payment/refund administration: MANAGE_ROLES (SUPER_ADMIN only - there
 *       is no separate finance role in the permission catalogue)</li>
 * </ul>
 */
final class CommerceRemoteEndpoint implements RemoteCommerceService {

    static final String FINANCE_PERMISSION = "MANAGE_ROLES";

    private final ApplicationServices s;
    private final RemoteRequestGate gate;
    private final LiveEventifyBackend backend;

    CommerceRemoteEndpoint(ApplicationServices services, RemoteRequestGate gate) {
        this.s = services;
        this.gate = gate;
        this.backend = new LiveEventifyBackend(services.promotionManager(), services.checkoutService(),
                services.paymentProcessor(), services::paymentRemoteAdapter, RequestSession.SUPPLIER,
                this::preview);
    }

    /** Booking details for the checkout screen, from Andro's BookingManager and inventory. */
    private BookingPreview preview(String bookingId) {
        Booking b = s.bookingManager().getBookingDetails(bookingId);
        if (b == null) {
            throw new IllegalArgumentException("Booking " + bookingId + " was not found.");
        }
        List<TicketLine> lines = new ArrayList<>();
        for (BookingItem item : b.getItems()) {
            TicketType type = s.ticketInventoryManager().getTicketType(item.getTicketTypeId());
            lines.add(new TicketLine(type == null ? item.getTicketTypeId() : type.getTypeName(),
                    String.valueOf(item.getQuantity()), money(item.getUnitPrice()), money(item.getSubtotal())));
        }
        return new BookingPreview(b.getBookingId(), b.getAttendeeId(), b.getEventId(), b.getBookingType(),
                String.valueOf(b.getBookingDate()).replace('T', ' '), money(b.calculateTotal()), lines,
                "BookingManager (server)");
    }

    private static String money(double v) {
        return String.format(Locale.US, "%,.2f", v);
    }

    private PromotionRule rule(String ruleId) {
        for (PromotionRule r : s.paymentRecordsRepository().findPromotions(null)) {
            if (r.getRuleId().equals(ruleId)) {
                return r;
            }
        }
        throw new IllegalArgumentException("Promotion rule " + ruleId + " was not found.");
    }

    private String bookingOfCheckout(List<KeyValuePair<String, String>> summary) {
        for (KeyValuePair<String, String> p : summary) {
            if ("bookingId".equals(p.getKey())) {
                return p.getValue();
            }
        }
        return null;
    }

    private String bookingOfPayment(String paymentId) {
        Payment p = s.paymentRecordsRepository().findPayment(paymentId);
        if (p == null) {
            throw new IllegalArgumentException("Payment " + paymentId + " was not found.");
        }
        return p.getBookingId();
    }

    private boolean isFinance(String uid) {
        return Boolean.TRUE.equals(s.authorizationService().authorize(uid, FINANCE_PERMISSION));
    }

    private List<PromotionView> visible(String uid, List<PromotionView> all) {
        List<PromotionView> out = new ArrayList<>();
        for (PromotionView p : all) {
            if (gate.canAccessEvent(uid, p.eventId(), "MANAGE_PROMOTIONS")) {
                out.add(p);
            }
        }
        return out;
    }

    // ================================================================= status

    @Override
    public boolean isGatewaySimulated(String sid) {
        return gate.call(sid, "commerce.isGatewaySimulated", uid -> backend.isGatewaySimulated());
    }

    @Override
    public String databaseProblem(String sid) {
        return gate.call(sid, "commerce.databaseProblem", uid -> backend.databaseProblem());
    }

    // ================================================================= dashboard (finance)

    @Override
    public DashboardStats dashboardStats(String sid) {
        return gate.call(sid, "commerce.dashboardStats", uid -> {
            gate.requirePermission(uid, FINANCE_PERMISSION);
            return backend.dashboardStats();
        });
    }

    @Override
    public List<PaymentView> recentPayments(String sid, int max) {
        return gate.call(sid, "commerce.recentPayments", uid -> {
            gate.requirePermission(uid, FINANCE_PERMISSION);
            return new ArrayList<>(backend.recentPayments(max));
        });
    }

    @Override
    public List<RefundView> recentRefunds(String sid, int max) {
        return gate.call(sid, "commerce.recentRefunds", uid -> {
            gate.requirePermission(uid, FINANCE_PERMISSION);
            return new ArrayList<>(backend.recentRefunds(max));
        });
    }

    // ================================================================= promotions (Strategy pattern inside)

    @Override
    public List<PromotionView> activePromotions(String sid) {
        return gate.call(sid, "commerce.activePromotions", uid -> {
            gate.requirePermission(uid, "MANAGE_PROMOTIONS");
            return visible(uid, backend.activePromotions());
        });
    }

    @Override
    public List<PromotionView> listPromotions(String sid, String eventId) {
        return gate.call(sid, "commerce.listPromotions", uid -> {
            gate.requirePermission(uid, "MANAGE_PROMOTIONS");
            if (eventId != null && !eventId.isBlank()) {
                gate.requireEvent(uid, eventId, "MANAGE_PROMOTIONS");
            }
            return visible(uid, backend.listPromotions(eventId));
        });
    }

    @Override
    public String createPromotion(String sid, String eventId, ArrayList<KeyValuePair<String, String>> rule) {
        return gate.call(sid, "commerce.createPromotion", uid -> {
            gate.requireEvent(uid, eventId, "MANAGE_PROMOTIONS");
            return backend.createPromotion(eventId, rule);
        });
    }

    @Override
    public boolean updatePromotion(String sid, String ruleId, ArrayList<KeyValuePair<String, String>> changes) {
        return gate.call(sid, "commerce.updatePromotion", uid -> {
            gate.requireEvent(uid, rule(ruleId).getEventId(), "MANAGE_PROMOTIONS");
            return backend.updatePromotion(ruleId, changes);
        });
    }

    @Override
    public boolean deactivatePromotion(String sid, String ruleId) {
        return gate.call(sid, "commerce.deactivatePromotion", uid -> {
            gate.requireEvent(uid, rule(ruleId).getEventId(), "MANAGE_PROMOTIONS");
            return backend.deactivatePromotion(ruleId);
        });
    }

    // ================================================================= checkout (booking owner)

    @Override
    public BookingPreview loadBooking(String sid, String bookingId) {
        return gate.call(sid, "commerce.loadBooking", uid -> {
            gate.requireBookingOwner(uid, bookingId);
            return backend.loadBooking(bookingId);
        });
    }

    @Override
    public boolean validatePromotion(String sid, String code, String attendeeId, String bookingId) {
        return gate.call(sid, "commerce.validatePromotion", uid -> {
            gate.requireSelf(uid, attendeeId);
            gate.requireBookingOwner(uid, bookingId);
            return backend.validatePromotion(code, attendeeId, bookingId);
        });
    }

    @Override
    public String checkoutStatus(String sid, String bookingId) {
        return gate.call(sid, "commerce.checkoutStatus", uid -> {
            gate.requireBookingOwner(uid, bookingId);
            return backend.checkoutStatus(bookingId);
        });
    }

    @Override
    public String startCheckout(String sid, String bookingId, String promoCode) {
        return gate.call(sid, "commerce.startCheckout", uid -> {
            gate.requirePermission(uid, "MAKE_PAYMENT");
            gate.requireBookingOwner(uid, bookingId);
            return backend.startCheckout(bookingId, promoCode);
        });
    }

    @Override
    public List<KeyValuePair<String, String>> orderSummary(String sid, String checkoutId) {
        return gate.call(sid, "commerce.orderSummary", uid -> {
            List<KeyValuePair<String, String>> summary = backend.orderSummary(checkoutId);
            gate.requireBookingOwner(uid, bookingOfCheckout(summary));
            return new ArrayList<>(summary);
        });
    }

    @Override
    public boolean cancelCheckout(String sid, String checkoutId) {
        return gate.call(sid, "commerce.cancelCheckout", uid -> {
            gate.requireBookingOwner(uid, bookingOfCheckout(backend.orderSummary(checkoutId)));
            return backend.cancelCheckout(checkoutId);
        });
    }

    // ================================================================= payments and refunds

    @Override
    public List<PaymentView> listPayments(String sid, String bookingId) {
        return gate.call(sid, "commerce.listPayments", uid -> {
            if (bookingId == null || bookingId.isBlank()) {
                gate.requirePermission(uid, FINANCE_PERMISSION);   // every payment
            } else if (!isFinance(uid)) {
                gate.requireBookingOwner(uid, bookingId);          // own booking only
            }
            return new ArrayList<>(backend.listPayments(bookingId));
        });
    }

    @Override
    public String recheckPayment(String sid, String paymentId) {
        return gate.call(sid, "commerce.recheckPayment", uid -> {
            if (!isFinance(uid)) {
                gate.requireBookingOwner(uid, bookingOfPayment(paymentId));
            }
            return backend.recheckPayment(paymentId);
        });
    }

    @Override
    public List<RefundView> listRefunds(String sid) {
        return gate.call(sid, "commerce.listRefunds", uid -> {
            gate.requirePermission(uid, FINANCE_PERMISSION);
            return new ArrayList<>(backend.listRefunds());
        });
    }

    @Override
    public RefundableInfo refundableInfo(String sid, String paymentId) {
        return gate.call(sid, "commerce.refundableInfo", uid -> {
            if (!isFinance(uid)) {
                gate.requireBookingOwner(uid, bookingOfPayment(paymentId));
            }
            return backend.refundableInfo(paymentId);
        });
    }

    @Override
    public String requestRefund(String sid, String paymentId, float amount, String reason) {
        return gate.call(sid, "commerce.requestRefund", uid -> {
            gate.requirePermission(uid, FINANCE_PERMISSION);
            return backend.requestRefund(paymentId, amount, reason);
        });
    }

    @Override
    public String refundStatus(String sid, String refundId) {
        return gate.call(sid, "commerce.refundStatus", uid -> {
            String bookingId = s.paymentProcessor().getRefundBookingId(refundId);
            if (!isFinance(uid)) {
                gate.requireBookingOwner(uid, bookingId);
            }
            return backend.refundStatus(refundId);
        });
    }
}
