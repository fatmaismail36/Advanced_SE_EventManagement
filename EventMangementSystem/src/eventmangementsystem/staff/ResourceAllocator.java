package eventmangementsystem.staff;

import eventmangementsystem.event.EventResourceReleaser;
import eventmangementsystem.auth.AuthorizationService;
import com.mongodb.MongoException;
import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.model.EntranceStaff;
import eventmangementsystem.model.Equipment;
import eventmangementsystem.model.Event;
import eventmangementsystem.model.Venue;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.function.Supplier;

/**
 * ResourceAllocator  (UML package 5: Staff and Event Operations)
 *
 * Reserves venues and equipment for events, and hands scan devices to
 * entrance staff. Everything is saved in MongoDB, so nothing is lost
 * when the program restarts:
 *   "resource_allocations" : one document per event
 *                            {eventId, venueId, equipmentIds[]}
 *                            = UML venueReservations + equipmentReservations
 *   "device_assignments"   : one document per device {deviceId, staffId}
 *                            = UML deviceAssignments
 * resourceSchedules (UML) is not stored: WHEN a resource is busy is
 * worked out from the reservations + the events' current dates in the
 * "events" collection, so it can never be out of date after a reschedule.
 *
 * A venue or piece of equipment can be used by several events, as long
 * as their times do not overlap. Cancelled and archived events do not
 * hold resources.
 *
 * Venue and equipment lists (UML change approved by Rawan):
 *   "venues"    : Venue      {venueId, name, capacity}
 *   "equipment" : Equipment  {equipmentId, type}
 * A venue or piece of equipment must be registered (registerVenue /
 * registerEquipment) before it can be reserved, and a venue must be big
 * enough for the event's capacity.
 */
public class ResourceAllocator implements EventResourceReleaser {

    /**
     * Nany's permission name for venues, equipment, devices and zones.
     * Security: every change needs it (for an event: as its organizer or a
     * SUPER_ADMIN); reading stays open.
     */
    public static final String MANAGE_RESOURCES = "MANAGE_RESOURCES";

    // ----- Attributes from the UML (as MongoDB collections) -----
    private final SyncedRepository<AllocationRecord> allocations;     // venue + equipment reservations
    private final SyncedRepository<DeviceRecord> deviceAssignments;
    private final SyncedRepository<Event> events;                     // read only: event dates
    private final SyncedRepository<Venue> venues;                     // venue list (new)
    private final SyncedRepository<Equipment> equipment;              // equipment list (new)

    /** Private storage format of "resource_allocations". */
    private static class AllocationRecord {
        String eventId;
        String venueId;
        List<String> equipmentIds = new ArrayList<>();
    }

    /** Private storage format of "device_assignments". */
    private static class DeviceRecord {
        String deviceId;
        String staffId;
    }

    public ResourceAllocator() {
        allocations = new SyncedRepository<>("resource_allocations", AllocationRecord.class, r -> r.eventId);
        deviceAssignments = new SyncedRepository<>("device_assignments", DeviceRecord.class, r -> r.deviceId);
        events = new SyncedRepository<>("events", Event.class, Event::getEventId);
        venues = new SyncedRepository<>("venues", Venue.class, Venue::getVenueId);
        equipment = new SyncedRepository<>("equipment", Equipment.class, Equipment::getEquipmentId);
    }

    // ===================== Venues and equipment =====================

    /**
     * Reserves a venue for an event. False if: the event is unknown or
     * closed, already has a venue, the venue is not registered or too
     * small for the event's capacity, or it is busy at that time.
     */
    public Boolean allocateVenue(String eventId, String venueId) {
        requirePermission(MANAGE_RESOURCES, eventId);
        Event event = openEvent(eventId);
        if (event == null || isBlank(venueId) || !validateVenueCapacity(venueId, event.getCapacity())) {
            return false;
        }
        AllocationRecord r = record(event.getEventId());
        if (r.venueId != null || !isFree(venueId.trim(), event, event.getEventId())) {
            return false;
        }
        r.venueId = venueId.trim();
        return save(allocations, r);
    }

    /**
     * Reserves equipment for an event (once; use reallocateResource to
     * change it). False if any id is empty or repeated, or busy then.
     */
    public Boolean allocateEquipment(String eventId, List<String> equipmentIds) {
        requirePermission(MANAGE_RESOURCES, eventId);
        Event event = openEvent(eventId);
        if (event == null || equipmentIds == null || equipmentIds.isEmpty()) {
            return false;
        }
        AllocationRecord r = record(event.getEventId());
        if (!r.equipmentIds.isEmpty()) {
            return false;
        }
        HashSet<String> seen = new HashSet<>();
        for (String id : equipmentIds) {
            if (isBlank(id) || !seen.add(id.trim()) || getEquipment(id) == null
                    || !isFree(id.trim(), event, event.getEventId())) {
                return false;
            }
        }
        r.equipmentIds = new ArrayList<>(seen.size());
        for (String id : equipmentIds) {
            r.equipmentIds.add(id.trim());
        }
        return save(allocations, r);
    }

    /** True if no active event uses the resource during [start, end). */
    public Boolean checkResourceAvailability(String resourceId, LocalDateTime start, LocalDateTime end) {
        if (isBlank(resourceId) || start == null || end == null || !start.isBefore(end)) {
            return false;
        }
        for (AllocationRecord r : allocations.findAll()) {
            if (uses(r, resourceId.trim())) {
                Event other = events.findById(r.eventId);
                if (holdsResources(other) && overlaps(other, start, end)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** True if the venue is registered and can hold that many people. */
    public Boolean validateVenueCapacity(String venueId, int expectedAttendees) {
        Venue v = getVenue(venueId);
        return v != null && v.canHold(expectedAttendees);
    }

    /**
     * Registered venues with at least minCapacity places that are free
     * during [start, end), smallest suitable venue first.
     */
    public List<String> findAvailableVenues(LocalDateTime start, LocalDateTime end, int minCapacity) {
        List<String> result = new ArrayList<>();
        if (start == null || end == null || !start.isBefore(end) || minCapacity < 0) {
            return result;
        }
        List<Venue> suitable = new ArrayList<>();
        for (Venue v : venues.findAll()) {
            if (v.canHold(minCapacity) && checkResourceAvailability(v.getVenueId(), start, end)) {
                suitable.add(v);
            }
        }
        suitable.sort(Comparator.comparingInt(Venue::getCapacity).thenComparing(Venue::getVenueId));
        for (Venue v : suitable) {
            result.add(v.getVenueId());
        }
        return result;
    }

    /**
     * "quantity" free pieces of this type during [start, end).
     * Returns exactly that many ids, or an EMPTY list if there are not
     * enough (a half-filled request cannot be reserved).
     */
    public List<String> findAvailableEquipment(String equipmentType, LocalDateTime start,
                                               LocalDateTime end, int quantity) {
        List<String> result = new ArrayList<>();
        if (isBlank(equipmentType) || start == null || end == null || !start.isBefore(end) || quantity <= 0) {
            return result;
        }
        List<String> free = new ArrayList<>();
        for (Equipment e : equipment.findAll()) {
            if (e.isOfType(equipmentType) && checkResourceAvailability(e.getEquipmentId(), start, end)) {
                free.add(e.getEquipmentId());
            }
        }
        if (free.size() < quantity) {
            return result;
        }
        free.sort(Comparator.naturalOrder());
        return new ArrayList<>(free.subList(0, quantity));
    }

    // ===================== Venue / equipment lists (new) =====================

    /** Adds a venue to the list. False if the id is already used. */
    public Boolean registerVenue(Venue venue) {
        requirePermission(MANAGE_RESOURCES, null);
        if (venue == null || isBlank(venue.getVenueId()) || venues.findById(venue.getVenueId()) != null) {
            return false;
        }
        return save(venues, venue);
    }

    /** Adds a piece of equipment to the list. False if the id is already used. */
    public Boolean registerEquipment(Equipment item) {
        requirePermission(MANAGE_RESOURCES, null);
        if (item == null || isBlank(item.getEquipmentId())
                || equipment.findById(item.getEquipmentId()) != null) {
            return false;
        }
        return save(equipment, item);
    }

    public Venue getVenue(String venueId) {
        return isBlank(venueId) ? null : venues.findById(venueId.trim());
    }

    public Equipment getEquipment(String equipmentId) {
        return isBlank(equipmentId) ? null : equipment.findById(equipmentId.trim());
    }

    /**
     * True if the event has a venue AND equipment, and none of them is
     * double-booked at the event's CURRENT time (it may have been
     * rescheduled since the reservation).
     */
    public Boolean validateResourceAllocation(String eventId) {
        Event event = isBlank(eventId) ? null : events.findById(eventId.trim());
        if (event == null) {
            return false;
        }
        AllocationRecord r = allocations.findById(event.getEventId());
        if (r == null || r.venueId == null || r.equipmentIds == null || r.equipmentIds.isEmpty()) {
            return false;
        }
        if (!isFree(r.venueId, event, event.getEventId())) {
            return false;
        }
        for (String id : r.equipmentIds) {
            if (!isFree(id, event, event.getEventId())) {
                return false;
            }
        }
        return true;
    }

    /** Swaps one of the event's venue / equipment ids for another free one. */
    public Boolean reallocateResource(String eventId, String oldResourceId, String newResourceId) {
        requirePermission(MANAGE_RESOURCES, eventId);
        Event event = openEvent(eventId);
        if (event == null || isBlank(oldResourceId) || isBlank(newResourceId)
                || oldResourceId.trim().equals(newResourceId.trim())) {
            return false;
        }
        AllocationRecord r = allocations.findById(event.getEventId());
        String oldId = oldResourceId.trim();
        String newId = newResourceId.trim();
        if (r == null || !isFree(newId, event, event.getEventId())) {
            return false;
        }
        if (oldId.equals(r.venueId)) {
            if (!validateVenueCapacity(newId, event.getCapacity())) {
                return false;                       // not a registered venue, or too small
            }
            r.venueId = newId;
            return save(allocations, r);
        }
        int i = r.equipmentIds == null ? -1 : r.equipmentIds.indexOf(oldId);
        if (i < 0 || r.equipmentIds.contains(newId) || getEquipment(newId) == null) {
            return false;
        }
        r.equipmentIds.set(i, newId);
        return save(allocations, r);
    }

    /** Frees everything the event reserved. False if it had nothing. */
    @Override
    public Boolean releaseEventResources(String eventId) {
        requirePermission(MANAGE_RESOURCES, eventId);
        if (isBlank(eventId) || allocations.findById(eventId.trim()) == null) {
            return false;
        }
        try {
            allocations.delete(eventId.trim());
            return true;
        } catch (MongoException e) {
            System.err.println("Could not release resources of " + eventId + ": " + e.getMessage());
            return false;
        }
    }

    // ===================== Scan devices =====================

    /**
     * Gives a device to a staff member. False if the device is already
     * with someone, or the staff member already holds a device.
     */
    public Boolean assignScanDevice(String deviceId, EntranceStaff staff) {
        requirePermission(MANAGE_RESOURCES, null);
        if (isBlank(deviceId) || staff == null || deviceAssignments.findById(deviceId.trim()) != null) {
            return false;
        }
        if (!staff.assignScanDevice(deviceId)) {
            return false;
        }
        DeviceRecord d = new DeviceRecord();
        d.deviceId = deviceId.trim();
        d.staffId = staff.getUserId();
        if (!save(deviceAssignments, d)) {
            staff.releaseScanDevice();             // keep object and database in step
            return false;
        }
        return true;
    }

    /** Takes a device back. False if this staff member does not hold it. */
    public Boolean releaseScanDevice(String deviceId, EntranceStaff staff) {
        requirePermission(MANAGE_RESOURCES, null);
        if (isBlank(deviceId) || staff == null) {
            return false;
        }
        DeviceRecord d = deviceAssignments.findById(deviceId.trim());
        if (d == null || !staff.getUserId().equals(d.staffId)
                || !deviceId.trim().equals(staff.getScanDeviceId())) {
            return false;
        }
        try {
            deviceAssignments.delete(d.deviceId);
        } catch (MongoException e) {
            System.err.println("Could not release device " + deviceId + ": " + e.getMessage());
            return false;
        }
        return staff.releaseScanDevice();
    }

    // ===================== Extra (not in the UML) =====================

    /** Who holds the device right now (null = nobody). */
    public String getDeviceHolder(String deviceId) {
        DeviceRecord d = isBlank(deviceId) ? null : deviceAssignments.findById(deviceId.trim());
        return d == null ? null : d.staffId;
    }

    /** The venue of an event, or null. */
    public String getEventVenue(String eventId) {
        AllocationRecord r = isBlank(eventId) ? null : allocations.findById(eventId.trim());
        return r == null ? null : r.venueId;
    }

    /** The equipment of an event (empty if none). */
    public List<String> getEventEquipment(String eventId) {
        AllocationRecord r = isBlank(eventId) ? null : allocations.findById(eventId.trim());
        return r == null || r.equipmentIds == null ? new ArrayList<>() : new ArrayList<>(r.equipmentIds);
    }

    // ===================== Private helpers =====================

    /** The event if it exists and can still get resources (DRAFT/PUBLISHED). */
    private Event openEvent(String eventId) {
        if (isBlank(eventId)) {
            return null;
        }
        Event e = events.findById(eventId.trim());
        return e != null && (Event.DRAFT.equals(e.getStatus()) || Event.PUBLISHED.equals(e.getStatus()))
                ? e : null;
    }

    /** The event's reservation document (a new empty one if none yet). */
    private AllocationRecord record(String eventId) {
        AllocationRecord r = allocations.findById(eventId);
        if (r == null) {
            r = new AllocationRecord();
            r.eventId = eventId;
        }
        if (r.equipmentIds == null) {
            r.equipmentIds = new ArrayList<>();
        }
        return r;
    }

    /** Free during this event's time, ignoring the event itself. */
    private boolean isFree(String resourceId, Event event, String ignoreEventId) {
        LocalDateTime start;
        LocalDateTime end;
        try {
            start = event.getStartDateTime();
            end = event.getEndDateTime();
        } catch (RuntimeException e) {
            return false;                              // event with broken dates
        }
        for (AllocationRecord r : allocations.findAll()) {
            if (!r.eventId.equals(ignoreEventId) && uses(r, resourceId)) {
                Event other = events.findById(r.eventId);
                if (holdsResources(other) && overlaps(other, start, end)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean uses(AllocationRecord r, String resourceId) {
        return resourceId.equals(r.venueId)
                || (r.equipmentIds != null && r.equipmentIds.contains(resourceId));
    }

    /** Cancelled, archived or deleted events do not keep resources busy. */
    private static boolean holdsResources(Event e) {
        return e != null && !Event.CANCELLED.equals(e.getStatus()) && !Event.ARCHIVED.equals(e.getStatus());
    }

    private static boolean overlaps(Event e, LocalDateTime start, LocalDateTime end) {
        try {
            return e.getStartDateTime().isBefore(end) && start.isBefore(e.getEndDateTime());
        } catch (RuntimeException ex) {
            return true;                               // unknown dates: assume busy (safe side)
        }
    }

    private static <T> boolean save(SyncedRepository<T> repo, T record) {
        try {
            repo.save(record);
            return true;
        } catch (MongoException e) {
            System.err.println("Could not save resource data: " + e.getMessage());
            return false;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // ===================== Security (Nany's AuthorizationService) =====================

    /** Nany's AuthorizationService. null = not connected (stand-alone tests): no checks. */
    private AuthorizationService authorizationService;
    /** Gives the signed-in session ID (null = nobody signed in). */
    private Supplier<String> currentSession = () -> null;

    /** Connects Nany's AuthorizationService and the signed-in session (done once by the app). */
    public void connectSecurity(AuthorizationService authorizationService, Supplier<String> currentSession) {
        this.authorizationService = authorizationService;
        this.currentSession = currentSession == null ? () -> null : currentSession;
    }

    /** The signed-in user's ID, or null. */
    private String signedInUser() {
        return authorizationService == null ? null
                : authorizationService.getSessionUser(currentSession.get());
    }

    /**
     * Stops the operation (SecurityException) unless the signed-in user has
     * the permission - and, when eventId is given, may work on that event
     * (Nany's authorizeEventAccess: its organizer or a SUPER_ADMIN).
     * Does nothing while security is not connected.
     */
    private void requirePermission(String permission, String eventId) {
        if (authorizationService == null) {
            return;
        }
        String userId = signedInUser();
        if (userId == null) {
            throw new SecurityException("Please sign in first.");
        }
        boolean forEvent = eventId != null && !eventId.isBlank();
        boolean allowed = forEvent
                ? authorizationService.authorizeEventAccess(userId, eventId.trim(), permission)
                : authorizationService.authorize(userId, permission);
        if (!allowed) {
            throw new SecurityException("Permission denied: this needs " + permission
                    + (forEvent ? " for event " + eventId.trim() + " (only its organizer or a super admin)" : "")
                    + ".");
        }
    }
}
