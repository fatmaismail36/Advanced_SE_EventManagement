package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's resourceAllocator (same method names, so the
 * existing GUI calls ctx.resourceAllocator().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class ResourceAllocatorClient {

    private final Supplier<RemoteEventOperationsService> remote;
    private final Supplier<String> session;

    public ResourceAllocatorClient(Supplier<RemoteEventOperationsService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public Boolean allocateEquipment(String eventId, List<String> equipmentIds) {
        try {
            return remote.get().allocateEquipment(session.get(), eventId, equipmentIds);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean allocateVenue(String eventId, String venueId) {
        try {
            return remote.get().allocateVenue(session.get(), eventId, venueId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean checkResourceAvailability(String resourceId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        try {
            return remote.get().checkResourceAvailability(session.get(), resourceId, start, end);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<String> findAvailableEquipment(String equipmentType, java.time.LocalDateTime start, java.time.LocalDateTime end, int quantity) {
        try {
            return remote.get().findAvailableEquipment(session.get(), equipmentType, start, end, quantity);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<String> findAvailableVenues(java.time.LocalDateTime start, java.time.LocalDateTime end, int minCapacity) {
        try {
            return remote.get().findAvailableVenues(session.get(), start, end, minCapacity);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String getDeviceHolder(String deviceId) {
        try {
            return remote.get().getDeviceHolder(session.get(), deviceId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<String> getEventEquipment(String eventId) {
        try {
            return remote.get().getEventEquipment(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String getEventVenue(String eventId) {
        try {
            return remote.get().getEventVenue(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean reallocateResource(String eventId, String oldResourceId, String newResourceId) {
        try {
            return remote.get().reallocateResource(session.get(), eventId, oldResourceId, newResourceId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean registerEquipment(eventmangementsystem.model.Equipment item) {
        try {
            return remote.get().registerEquipment(session.get(), item);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean registerVenue(eventmangementsystem.model.Venue venue) {
        try {
            return remote.get().registerVenue(session.get(), venue);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean releaseEventResources(String eventId) {
        try {
            return remote.get().releaseEventResources(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean validateResourceAllocation(String eventId) {
        try {
            return remote.get().validateResourceAllocation(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
