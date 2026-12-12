package eventmangementsystem.rmi;

import eventmangementsystem.auth.AuthorizationService;
import eventmangementsystem.event.EventObserver;
import eventmangementsystem.model.Booking;
import eventmangementsystem.model.GroupInvitation;
import eventmangementsystem.model.Ticket;
import eventmangementsystem.model.TicketType;
import eventmangementsystem.model.User;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.function.Function;

/**
 * Server-side entry check shared by the remote endpoints (integration
 * infrastructure, used by EventOperationsRemoteEndpoint, BookingRemoteEndpoint
 * and CommerceRemoteEndpoint).
 *
 * call(): validates the caller's session with the ONE shared
 * AuthorizationService, derives the acting userId from the session (never
 * from a client argument), runs the operation with RequestSession set, and
 * turns unexpected server errors into a short message without server internals.
 *
 * The require* helpers implement the ownership rules the managers do not
 * check themselves (booking, ticket, invitation, notification ownership,
 * event ownership through AuthorizationService.authorizeEventAccess).
 */
public final class RemoteRequestGate {

    private final ApplicationServices services;

    public RemoteRequestGate(ApplicationServices services) {
        if (services == null) {
            throw new IllegalArgumentException("services are required");
        }
        this.services = services;
    }

    /** Runs body(userId) for a valid session; SecurityException when it is not valid. */
    public <T> T call(String sessionId, String operation, Function<String, T> body) {
        AuthorizationService auth = services.authorizationService();
        if (sessionId == null || !Boolean.TRUE.equals(auth.validateSession(sessionId))) {
            throw new SecurityException("Your session is not valid or has expired. Please sign in again.");
        }
        String userId = auth.getSessionUser(sessionId);
        if (userId == null) {
            throw new SecurityException("Your session is not valid or has expired. Please sign in again.");
        }
        try {
            return RequestSession.runAs(sessionId, () -> body.apply(userId));
        } catch (SecurityException e) {
            throw new SecurityException(e.getMessage());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(e.getMessage());
        } catch (IllegalStateException | UnsupportedOperationException e) {
            throw new IllegalStateException(e.getMessage());
        } catch (RuntimeException e) {
            System.err.println("[" + operation + "] failed: " + e);
            throw new IllegalStateException("The server could not complete \"" + operation
                    + "\" (" + e.getClass().getSimpleName() + "). Please try again.");
        }
    }

    // ===================== permission checks =====================

    public void requirePermission(String userId, String permission) {
        if (!Boolean.TRUE.equals(services.authorizationService().authorize(userId, permission))) {
            throw new SecurityException("Permission denied: this needs " + permission + ".");
        }
    }

    /** Permission AND event ownership (organizer of the event, or SUPER_ADMIN). */
    public void requireEvent(String userId, String eventId, String permission) {
        if (eventId == null || eventId.isBlank()
                || !Boolean.TRUE.equals(services.authorizationService()
                        .authorizeEventAccess(userId, eventId.trim(), permission))) {
            throw new SecurityException("Permission denied: this needs " + permission
                    + " for event " + eventId + " (only its organizer or a super admin).");
        }
    }

    /** true when the user may act on the event (no exception). */
    public boolean canAccessEvent(String userId, String eventId, String permission) {
        return eventId != null && Boolean.TRUE.equals(
                services.authorizationService().authorizeEventAccess(userId, eventId, permission));
    }

    public void requireEventOfTicketType(String userId, String ticketTypeId, String permission) {
        TicketType type = ticketTypeId == null ? null
                : services.ticketInventoryManager().getTicketType(ticketTypeId);
        if (type == null) {
            throw new IllegalArgumentException("Unknown ticket type: " + ticketTypeId);
        }
        requireEvent(userId, type.getEventId(), permission);
    }

    /** The argument must be the signed-in user's own id. */
    public void requireSelf(String userId, String claimedId) {
        if (claimedId == null || !userId.equals(claimedId.trim())) {
            throw new SecurityException("You can only do this for your own account.");
        }
    }

    /** Own id, or the given permission (e.g. a manager looking at a staff member). */
    public void requireSelfOrPermission(String userId, String claimedId, String permission) {
        if (claimedId != null && userId.equals(claimedId.trim())) {
            return;
        }
        requirePermission(userId, permission);
    }

    /** The attendee who owns the booking. */
    public void requireBookingOwner(String userId, String bookingId) {
        if (bookingId == null || !services.bookingManager().verifyBookingAccess(userId, bookingId, "VIEW")) {
            throw new SecurityException("Booking not found or it is not yours.");
        }
    }

    /** The booking's owner, or the organizer of its event (VIEW_EVENT_REPORTS). */
    public void requireBookingViewer(String userId, String bookingId) {
        Booking booking = bookingId == null ? null : services.bookingManager().getBookingDetails(bookingId);
        if (booking == null) {
            throw new SecurityException("Booking not found or it is not yours.");
        }
        if (booking.isOwnedBy(userId)) {
            return;
        }
        // a friend who received a ticket of this group booking, or was invited to it
        for (Ticket t : booking.getTickets()) {
            if (userId.equals(t.getAttendeeId())) {
                return;
            }
        }
        String email = emailOf(userId);
        for (GroupInvitation inv : booking.getInvitations()) {
            if (userId.equals(inv.getAcceptedByAttendeeId())
                    || (!email.isEmpty() && email.equalsIgnoreCase(inv.getInviteeEmail()))) {
                return;
            }
        }
        requireEvent(userId, booking.getEventId(), "VIEW_EVENT_REPORTS");
    }

    /** The e-mail must be the signed-in user's own e-mail address. */
    public void requireOwnEmail(String userId, String email) {
        if (email == null || !email.trim().equalsIgnoreCase(emailOf(userId))) {
            throw new SecurityException("You can only use your own e-mail address.");
        }
    }

    /** The invitation must have been sent to the signed-in user's e-mail. */
    public void requireInvitee(String userId, String invitationId) {
        String email = emailOf(userId);
        for (GroupInvitation inv : services.bookingManager().getInvitationsForEmail(email)) {
            if (inv.getInvitationId().equals(invitationId)) {
                return;
            }
        }
        throw new SecurityException("Invitation not found or it was not sent to you.");
    }

    public void requireTicketOwner(String userId, String ticketId) {
        Ticket ticket = ticketId == null ? null : services.ticketIssuer().getTicketDetails(ticketId);
        if (ticket == null || !userId.equals(ticket.getAttendeeId())) {
            throw new SecurityException("Ticket not found or it is not yours.");
        }
    }

    /** Organizer of the ticket's event may (re)send its QR ticket to the ticket's own attendee. */
    public void requireTicketEventOrganizer(String userId, String ticketId, String attendeeId) {
        Ticket ticket = ticketId == null ? null : services.ticketIssuer().getTicketDetails(ticketId);
        if (ticket == null || attendeeId == null || !attendeeId.equals(ticket.getAttendeeId())) {
            throw new IllegalArgumentException("Ticket not found for this attendee.");
        }
        Booking booking = services.bookingManager().getBookingDetails(ticket.getBookingId());
        requireEvent(userId, booking == null ? null : booking.getEventId(), "MANAGE_EVENTS");
    }

    public void requireNotificationRecipient(String userId, String notificationId) {
        for (ArrayList<KeyValuePair<String, String>> n
                : services.notificationService().getNotificationsForRecipient(userId)) {
            if (notificationId != null && notificationId.equals(EventObserver.valueOf(n, "notificationId"))) {
                return;
            }
        }
        throw new SecurityException("Notification not found or it is not yours.");
    }

    public String emailOf(String userId) {
        User user = services.userAccountManager().getUserProfile(userId);
        return user == null || user.getEmail() == null ? "" : user.getEmail();
    }

    public ApplicationServices services() {
        return services;
    }
}
