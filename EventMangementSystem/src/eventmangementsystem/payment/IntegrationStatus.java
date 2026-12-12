package eventmangementsystem.payment;

import eventmangementsystem.payment.EventifyBackend.Feature;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Explains why a feature is not available yet. It looks for the teammates' classes by name, so it
 * compiles without them and its answer changes by itself when their code is merged.
 *
 * It only looks: it creates nothing, replaces nothing and calls nothing in those classes.
 */
final class IntegrationStatus {

    private static final String ROOT = "eventmangementsystem.";

    private static final String[] BOOKING = {"booking.Booking", "booking.BookingManager#getBookingDetails"};
    private static final String[] BOOKING_CHECKOUT = {"booking.Booking", "booking.BookingItem", "booking.Ticket",
        "booking.BookingManager#getBookingDetails", "booking.BookingManager#updateBookingStatus",
        "booking.BookingManager#confirmBooking", "booking.BookingManager#recordBookingFailure",
        "booking.TicketInventoryManager", "booking.SeatReservationManager", "booking.TicketIssuer",
        "booking.WaitingListManager"};
    private static final String[] BOOKING_ACCESS = {"booking.BookingManager#verifyBookingAccess"};
    private static final String[] AUTH = {"auth.AuthorizationService"};
    private static final String[] AUDIT = {"audit.AuditLogService#recordAuditEntry"};
    private static final String[] NOTIFICATION = {"event.NotificationService"};

    private IntegrationStatus() {
    }

    /** First line: short message for the screen. Second line: the missing classes, for the tooltip. */
    static String pendingReason(Feature feature) {
        return switch (feature) {
            case PROMOTIONS -> reason("Creating and changing promotions is", "the booking module (Andro)", BOOKING);
            case BOOKING_PREVIEW -> reason("Booking details are", "the booking module (Andro)", BOOKING);
            case CHECKOUT -> reason("Checkout is", "booking (Andro), security and audit (Nany), notifications (Rawan)",
                    BOOKING_CHECKOUT, AUTH, AUDIT, NOTIFICATION);
            case REMOTE_PAYMENT -> reason("Paying and retrying is", "the RMI server and sign-in (Nany), booking access (Andro)",
                    AUTH, BOOKING_ACCESS);
            case PAYMENT_PROCESSOR -> reason("Requesting refunds is", "the audit log (Nany)", AUDIT);
        };
    }

    private static String reason(String what, String owners, String[]... requirements) {
        List<String> missing = new ArrayList<>();
        for (String[] group : requirements) {
            for (String requirement : group) {
                if (!exists(requirement)) {
                    missing.add(requirement.substring(requirement.indexOf('.') + 1).replace('#', '.'));
                }
            }
        }
        if (missing.isEmpty()) {
            return what + " unavailable: the server has not connected this service yet.";
        }
        return what + " unavailable: pending integration with " + owners + ".\nMissing: " + String.join(", ", missing);
    }

    /** "package.Class" or "package.Class#method". */
    private static boolean exists(String requirement) {
        String[] parts = requirement.split("#");
        try {
            Class<?> type = Class.forName(ROOT + parts[0], false, IntegrationStatus.class.getClassLoader());
            if (parts.length == 1) {
                return true;
            }
            for (Method m : type.getMethods()) {
                if (m.getName().equals(parts[1])) {
                    return true;
                }
            }
            return false;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
