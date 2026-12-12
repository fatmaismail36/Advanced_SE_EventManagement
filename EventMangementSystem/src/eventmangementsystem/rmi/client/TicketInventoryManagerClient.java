package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteBookingService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's ticketInventoryManager (same method names, so the
 * existing GUI calls ctx.ticketInventoryManager().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class TicketInventoryManagerClient {

    private final Supplier<RemoteBookingService> remote;
    private final Supplier<String> session;

    public TicketInventoryManagerClient(Supplier<RemoteBookingService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public boolean configureTicketTypes(String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> configs) {
        try {
            return remote.get().configureTicketTypes(session.get(), eventId, configs);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public int getAvailableQuantity(String ticketTypeId) {
        try {
            return remote.get().getAvailableQuantity(session.get(), ticketTypeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public eventmangementsystem.model.TicketType getTicketType(String ticketTypeId) {
        try {
            return remote.get().getTicketType(session.get(), ticketTypeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.model.TicketType> getTicketTypes(String eventId) {
        try {
            return remote.get().getTicketTypes(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public boolean setTicketCapacity(String ticketTypeId, int quantity) {
        try {
            return remote.get().setTicketCapacity(session.get(), ticketTypeId, quantity);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public boolean setTicketPrice(String ticketTypeId, float price) {
        try {
            return remote.get().setTicketPrice(session.get(), ticketTypeId, price);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
