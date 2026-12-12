package eventmangementsystem.staff;

import eventmangementsystem.auth.AuthorizationService;
import com.mongodb.MongoException;
import eventmangementsystem.booking.TicketInventoryManager;
import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.event.EventManager;
import eventmangementsystem.event.EventObserver;
import eventmangementsystem.model.Event;
import eventmangementsystem.model.EventZone;
import eventmangementsystem.model.TicketType;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * ZoneAccessManager  (UML package 5: Staff and Event Operations)
 *
 * Manages the zones of each event ("Main Hall", "VIP Lounge"...) and
 * which TICKET TYPES may enter which zones (e.g. ticket type "VIP" may
 * enter Main Hall and VIP Lounge; "STANDARD" only Main Hall).
 * Zeinab's ZonePermissionValidator asks this class at the gate.
 *
 * MongoDB:
 *   "event_zones"        : one EventZone per document     = UML zones
 *   "zone_access_grants" : {ticketTypeId, eventId, zoneIds[]}
 *                                                         = UML ticketTypeZoneGrants
 *
 * Rules:
 *   - zones are added only to DRAFT or PUBLISHED events;
 *   - a zone cannot hold more people than the whole event;
 *   - zone names are unique inside one event (any upper/lower case);
 *   - one ticket type belongs to ONE event, so all its zones must be
 *     zones of that same event;
 *   - removing a zone also removes it from every ticket type's grants.
 *
 * TicketInventoryManager (Andro, dashed UML dependency) is connected with
 *   connectTicketInventory(...). Then a ticketTypeId must really exist and
 *   belong to the zones' event before access is granted. Not connected
 *   (stand-alone tests): any non-empty id is accepted, as before.
 */
public class ZoneAccessManager {

    // Security (Nany's AuthorizationService): creating/changing zones and
    // zone access needs MANAGE_RESOURCES for the zone's event (its organizer
    // or a SUPER_ADMIN). Nany has no separate zone permission, so the
    // resource one is used. Reading stays open (check-in uses the grants).

    // ----- Attributes from the UML -----
    private final SyncedRepository<EventZone> zones;                    // "event_zones"
    private final SyncedRepository<GrantRecord> ticketTypeZoneGrants;   // "zone_access_grants"
    private final EventManager eventManager;
    private TicketInventoryManager ticketInventoryManager;   // null = not connected

    /** Private storage format of "zone_access_grants". */
    private static class GrantRecord {
        String ticketTypeId;
        String eventId;
        List<String> zoneIds = new ArrayList<>();
    }

    public ZoneAccessManager(EventManager eventManager) {
        if (eventManager == null) {
            throw new IllegalArgumentException("eventManager is required.");
        }
        this.eventManager = eventManager;
        this.zones = new SyncedRepository<>("event_zones", EventZone.class, EventZone::getZoneId);
        this.ticketTypeZoneGrants = new SyncedRepository<>("zone_access_grants", GrantRecord.class,
                r -> r.ticketTypeId);
    }

    /** Connects Andro's inventory, so ticket type ids are checked. */
    public void connectTicketInventory(TicketInventoryManager ticketInventoryManager) {
        this.ticketInventoryManager = ticketInventoryManager;
    }

    // ===================== Zones =====================

    /**
     * Adds a zone. zoneData keys: zoneName, capacity.
     * Returns the new zoneId, or null if a rule is broken.
     */
    public String createEventZone(String eventId, ArrayList<KeyValuePair<String, String>> zoneData) {
        requirePermission(ResourceAllocator.MANAGE_RESOURCES, eventId);
        Event event = openEvent(eventId);
        String name = trimmed(EventObserver.valueOf(zoneData, "zoneName"));
        String capText = trimmed(EventObserver.valueOf(zoneData, "capacity"));
        if (event == null || name == null || capText == null || zoneData.size() != 2) {
            return null;
        }
        try {
            int capacity = Integer.parseInt(capText);
            if (capacity > event.getCapacity() || nameTaken(event.getEventId(), name, null)) {
                return null;
            }
            EventZone zone = new EventZone(newZoneId(), event.getEventId(), name, capacity);
            return save(zones, zone) ? zone.getZoneId() : null;
        } catch (IllegalArgumentException e) {        // bad number, capacity <= 0
            return null;
        }
    }

    /** Changes zoneName and/or capacity, with the same rules as create. */
    public Boolean updateEventZone(String zoneId, ArrayList<KeyValuePair<String, String>> changes) {
        EventZone zone = getZoneDetails(zoneId);
        requirePermission(ResourceAllocator.MANAGE_RESOURCES, zone == null ? null : zone.getEventId());
        if (zone == null || openEvent(zone.getEventId()) == null) {
            return false;
        }
        Event event = eventManager.getEventDetails(zone.getEventId());
        String newName = trimmed(EventObserver.valueOf(changes, "zoneName"));
        if (newName != null && nameTaken(zone.getEventId(), newName, zone.getZoneId())) {
            return false;
        }
        if (!zone.updateDetails(changes) || zone.getCapacity() > event.getCapacity()) {
            return false;                              // nothing saved: DB keeps the old values
        }
        return save(zones, zone);
    }

    /** Deletes a zone of this event and removes it from every grant. */
    public Boolean removeEventZone(String eventId, String zoneId) {
        EventZone zone = getZoneDetails(zoneId);
        requirePermission(ResourceAllocator.MANAGE_RESOURCES, zone == null ? eventId : zone.getEventId());
        if (zone == null || !zone.belongsToEvent(eventId)) {
            return false;
        }
        for (GrantRecord g : ticketTypeZoneGrants.findAll()) {
            if (g.zoneIds != null && g.zoneIds.remove(zone.getZoneId())) {
                save(ticketTypeZoneGrants, g);
            }
        }
        try {
            zones.delete(zone.getZoneId());
            return true;
        } catch (MongoException e) {
            System.err.println("Could not delete zone " + zoneId + ": " + e.getMessage());
            return false;
        }
    }

    /** The zones of one event, by name. */
    public List<EventZone> getEventZones(String eventId) {
        List<EventZone> result = new ArrayList<>();
        if (isBlank(eventId)) {
            return result;
        }
        for (EventZone z : zones.findAll()) {
            if (z.belongsToEvent(eventId)) result.add(z);
        }
        result.sort(Comparator.comparing(EventZone::getZoneName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    /** One zone, or null. */
    public EventZone getZoneDetails(String zoneId) {
        return isBlank(zoneId) ? null : zones.findById(zoneId.trim());
    }

    // ===================== Ticket type access =====================

    /**
     * Lets a ticket type enter these zones (added to what it already has).
     * All zones must exist and belong to one event - the same event as
     * the ticket type's existing zones.
     */
    public Boolean assignTicketZoneAccess(String ticketTypeId, List<String> zoneIds) {
        if (isBlank(ticketTypeId) || zoneIds == null || zoneIds.isEmpty()) {
            return false;
        }
        String eventId = null;
        for (String id : zoneIds) {
            EventZone z = getZoneDetails(id);
            if (z == null || (eventId != null && !z.belongsToEvent(eventId))) {
                return false;
            }
            eventId = z.getEventId();
        }
        requirePermission(ResourceAllocator.MANAGE_RESOURCES, eventId);
        // The ticket type must exist and belong to the same event
        if (ticketInventoryManager != null) {
            TicketType t = ticketInventoryManager.getTicketType(ticketTypeId.trim());
            if (t == null || !eventId.equals(t.getEventId())) {
                return false;
            }
        }

        GrantRecord g = ticketTypeZoneGrants.findById(ticketTypeId.trim());
        if (g == null) {
            g = new GrantRecord();
            g.ticketTypeId = ticketTypeId.trim();
            g.eventId = eventId;
        } else if (g.eventId != null && !g.eventId.equals(eventId)) {
            return false;                              // a ticket type belongs to ONE event
        }
        if (g.zoneIds == null) {
            g.zoneIds = new ArrayList<>();
        }
        for (String id : zoneIds) {
            if (!g.zoneIds.contains(id.trim())) g.zoneIds.add(id.trim());
        }
        return save(ticketTypeZoneGrants, g);
    }

    /** Stops a ticket type entering one zone. False if it could not anyway. */
    public Boolean removeZoneAccess(String ticketTypeId, String zoneId) {
        if (isBlank(ticketTypeId) || isBlank(zoneId)) {
            return false;
        }
        GrantRecord g = ticketTypeZoneGrants.findById(ticketTypeId.trim());
        requirePermission(ResourceAllocator.MANAGE_RESOURCES, g == null ? null : g.eventId);
        if (g == null || g.zoneIds == null || !g.zoneIds.remove(zoneId.trim())) {
            return false;
        }
        return save(ticketTypeZoneGrants, g);
    }

    /** The zones this ticket type may enter (empty if none). */
    public List<String> getAllowedZonesForTicketType(String ticketTypeId) {
        GrantRecord g = isBlank(ticketTypeId) ? null : ticketTypeZoneGrants.findById(ticketTypeId.trim());
        return g == null || g.zoneIds == null ? new ArrayList<>() : new ArrayList<>(g.zoneIds);
    }

    // ===================== Extra (not in the UML) =====================

    /**
     * All grants of one event as (ticketTypeId -> zoneId) pairs, one pair
     * per allowed zone. This is the format the UML gives for the offline
     * zone-permission cache, so Zeinab's ZonePermissionValidator.getZoneGrants
     * can return it directly.
     */
    public ArrayList<KeyValuePair<String, String>> getEventZoneGrants(String eventId) {
        ArrayList<KeyValuePair<String, String>> result = new ArrayList<>();
        if (isBlank(eventId)) {
            return result;
        }
        for (GrantRecord g : ticketTypeZoneGrants.findAll()) {
            if (eventId.trim().equals(g.eventId) && g.zoneIds != null) {
                for (String zoneId : g.zoneIds) {
                    result.add(new KeyValuePair<>(g.ticketTypeId, zoneId));
                }
            }
        }
        return result;
    }

    /** True if the ticket type may enter the zone. */
    public boolean isZoneAllowed(String ticketTypeId, String zoneId) {
        return !isBlank(zoneId) && getAllowedZonesForTicketType(ticketTypeId).contains(zoneId.trim());
    }

    // ===================== Private helpers =====================

    private Event openEvent(String eventId) {
        Event e = eventManager.getEventDetails(eventId);
        return e != null && (Event.DRAFT.equals(e.getStatus()) || Event.PUBLISHED.equals(e.getStatus()))
                ? e : null;
    }

    private boolean nameTaken(String eventId, String name, String ignoreZoneId) {
        for (EventZone z : getEventZones(eventId)) {
            if (!z.getZoneId().equals(ignoreZoneId) && z.getZoneName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private static <T> boolean save(SyncedRepository<T> repo, T record) {
        try {
            repo.save(record);
            return true;
        } catch (MongoException e) {
            System.err.println("Could not save zone data: " + e.getMessage());
            return false;
        }
    }

    private static String newZoneId() {
        return "ZN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private static String trimmed(String s) {
        return s == null || s.isBlank() ? null : s.trim();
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
