package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteBookingService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's bookingHistoryService (same method names, so the
 * existing GUI calls ctx.bookingHistoryService().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class BookingHistoryServiceClient {

    private final Supplier<RemoteBookingService> remote;
    private final Supplier<String> session;

    public BookingHistoryServiceClient(Supplier<RemoteBookingService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public String getBookingAttendeeId(String bookingId) {
        try {
            return remote.get().getBookingAttendeeId(session.get(), bookingId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.model.Booking> viewBookingHistory(String attendeeId) {
        try {
            return remote.get().viewBookingHistory(session.get(), attendeeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
