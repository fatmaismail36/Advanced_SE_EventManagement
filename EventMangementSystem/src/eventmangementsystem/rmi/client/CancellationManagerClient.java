package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteBookingService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's cancellationManager (same method names, so the
 * existing GUI calls ctx.cancellationManager().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class CancellationManagerClient {

    private final Supplier<RemoteBookingService> remote;
    private final Supplier<String> session;

    public CancellationManagerClient(Supplier<RemoteBookingService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public boolean cancelBooking(String attendeeId, String bookingId) {
        try {
            return remote.get().cancelBooking(session.get(), attendeeId, bookingId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String getCancellationReason(String bookingId) {
        try {
            return remote.get().getCancellationReason(session.get(), bookingId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String getCancellationStatus(String bookingId) {
        try {
            return remote.get().getCancellationStatus(session.get(), bookingId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String getRefundStatus(String bookingId) {
        try {
            return remote.get().getRefundStatus(session.get(), bookingId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String retryRefund(String bookingId) {
        try {
            return remote.get().retryRefund(session.get(), bookingId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
