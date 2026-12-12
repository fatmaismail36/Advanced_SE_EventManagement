package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteBookingService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's bookingManager (same method names, so the
 * existing GUI calls ctx.bookingManager().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class BookingManagerClient {

    private final Supplier<RemoteBookingService> remote;
    private final Supplier<String> session;

    public BookingManagerClient(Supplier<RemoteBookingService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public boolean acceptInvitation(String invitationId, String attendeeId, String email) {
        try {
            return remote.get().acceptInvitation(session.get(), invitationId, attendeeId, email);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    /** Server-only operation: never callable from the client. */
    public boolean confirmBooking(String bookingId, String paymentStatus) {
        throw new UnsupportedOperationException("confirmBooking is performed by the server only"
                + " (for example after a verified payment); it cannot be called from the client.");
    }

    public String createGroupBooking(String attendeeId, String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> details) {
        try {
            return remote.get().createGroupBooking(session.get(), attendeeId, eventId, details);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<String> createGroupInvitations(String bookingId, List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> inviteeDetails) {
        try {
            return remote.get().createGroupInvitations(session.get(), bookingId, inviteeDetails);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String createPendingBooking(String attendeeId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> selection) {
        try {
            return remote.get().createPendingBooking(session.get(), attendeeId, selection);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public boolean declineInvitation(String invitationId) {
        try {
            return remote.get().declineInvitation(session.get(), invitationId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public eventmangementsystem.model.Booking getBookingDetails(String bookingId) {
        try {
            return remote.get().getBookingDetails(session.get(), bookingId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.model.Booking> getEventBookings(String eventId) {
        try {
            return remote.get().getEventBookings(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.model.GroupInvitation> getInvitationsForEmail(String email) {
        try {
            return remote.get().getInvitationsForEmail(session.get(), email);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public int getPendingHoldMinutes() {
        try {
            return remote.get().getPendingHoldMinutes(session.get());
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.model.Booking> getAttendeeBookings(String attendeeId) {
        try {
            return remote.get().getAttendeeBookings(session.get(), attendeeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
