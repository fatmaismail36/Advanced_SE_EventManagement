package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteBookingService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's ticketIssuer (same method names, so the
 * existing GUI calls ctx.ticketIssuer().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class TicketIssuerClient {

    private final Supplier<RemoteBookingService> remote;
    private final Supplier<String> session;

    public TicketIssuerClient(Supplier<RemoteBookingService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public String generateQRTicket(String ticketId) {
        try {
            return remote.get().generateQRTicket(session.get(), ticketId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.model.Ticket> getReceivedQRTickets(String attendeeId) {
        try {
            return remote.get().getReceivedQRTickets(session.get(), attendeeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.model.Ticket> issueTicketsForBooking(String bookingId) {
        try {
            return remote.get().issueTicketsForBooking(session.get(), bookingId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
