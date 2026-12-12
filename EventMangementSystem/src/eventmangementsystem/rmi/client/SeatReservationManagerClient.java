package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteBookingService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's seatReservationManager (same method names, so the
 * existing GUI calls ctx.seatReservationManager().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class SeatReservationManagerClient {

    private final Supplier<RemoteBookingService> remote;
    private final Supplier<String> session;

    public SeatReservationManagerClient(Supplier<RemoteBookingService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getSeatMap(String eventId) {
        try {
            return remote.get().getSeatMap(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public boolean registerSeat(String eventId, String zoneId, String seatId) {
        try {
            return remote.get().registerSeat(session.get(), eventId, zoneId, seatId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
