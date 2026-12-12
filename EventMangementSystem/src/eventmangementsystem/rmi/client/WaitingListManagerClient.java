package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteBookingService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's waitingListManager (same method names, so the
 * existing GUI calls ctx.waitingListManager().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class WaitingListManagerClient {

    private final Supplier<RemoteBookingService> remote;
    private final Supplier<String> session;

    public WaitingListManagerClient(Supplier<RemoteBookingService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public String acceptOffer(String attendeeId, String offerId) {
        try {
            return remote.get().acceptOffer(session.get(), attendeeId, offerId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    /** Server-only operation: never callable from the client. */
    public boolean confirmOfferPurchase(String offerId, String bookingId) {
        throw new UnsupportedOperationException("confirmOfferPurchase is performed by the server only"
                + " (for example after a verified payment); it cannot be called from the client.");
    }

    public boolean declineOffer(String attendeeId, String offerId) {
        try {
            return remote.get().declineOffer(session.get(), attendeeId, offerId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public boolean expireOffer(String offerId) {
        try {
            return remote.get().expireOffer(session.get(), offerId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.booking.WaitingListOffer> getActiveOffers(String attendeeId) {
        try {
            return remote.get().getActiveOffers(session.get(), attendeeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.booking.WaitingListOffer> getOffersForAttendee(String attendeeId) {
        try {
            return remote.get().getOffersForAttendee(session.get(), attendeeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<String> getQueue(String ticketTypeId) {
        try {
            return remote.get().getQueue(session.get(), ticketTypeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public int getWaitingListPosition(String attendeeId, String ticketTypeId) {
        try {
            return remote.get().getWaitingListPosition(session.get(), attendeeId, ticketTypeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<String> getWaitingListsForAttendee(String attendeeId) {
        try {
            return remote.get().getWaitingListsForAttendee(session.get(), attendeeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public boolean joinWaitingList(String attendeeId, String ticketTypeId) {
        try {
            return remote.get().joinWaitingList(session.get(), attendeeId, ticketTypeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public boolean leaveWaitingList(String attendeeId, String ticketTypeId) {
        try {
            return remote.get().leaveWaitingList(session.get(), attendeeId, ticketTypeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public int getQueueSize(String ticketTypeId) {
        try {
            return remote.get().getQueueSize(session.get(), ticketTypeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
