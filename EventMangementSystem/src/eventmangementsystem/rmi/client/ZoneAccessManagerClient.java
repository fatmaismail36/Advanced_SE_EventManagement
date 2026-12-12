package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's zoneAccessManager (same method names, so the
 * existing GUI calls ctx.zoneAccessManager().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class ZoneAccessManagerClient {

    private final Supplier<RemoteEventOperationsService> remote;
    private final Supplier<String> session;

    public ZoneAccessManagerClient(Supplier<RemoteEventOperationsService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public Boolean assignTicketZoneAccess(String ticketTypeId, List<String> zoneIds) {
        try {
            return remote.get().assignTicketZoneAccess(session.get(), ticketTypeId, zoneIds);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String createEventZone(String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> zoneData) {
        try {
            return remote.get().createEventZone(session.get(), eventId, zoneData);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<String> getAllowedZonesForTicketType(String ticketTypeId) {
        try {
            return remote.get().getAllowedZonesForTicketType(session.get(), ticketTypeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getEventZoneGrants(String eventId) {
        try {
            return remote.get().getEventZoneGrants(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.model.EventZone> getEventZones(String eventId) {
        try {
            return remote.get().getEventZones(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean removeEventZone(String eventId, String zoneId) {
        try {
            return remote.get().removeEventZone(session.get(), eventId, zoneId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean removeZoneAccess(String ticketTypeId, String zoneId) {
        try {
            return remote.get().removeZoneAccess(session.get(), ticketTypeId, zoneId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean updateEventZone(String zoneId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> changes) {
        try {
            return remote.get().updateEventZone(session.get(), zoneId, changes);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public boolean isZoneAllowed(String ticketTypeId, String zoneId) {
        try {
            return remote.get().isZoneAllowed(session.get(), ticketTypeId, zoneId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
