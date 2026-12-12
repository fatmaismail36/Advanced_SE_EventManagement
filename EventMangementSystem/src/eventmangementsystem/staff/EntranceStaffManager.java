package eventmangementsystem.staff;

import eventmangementsystem.auth.AuthorizationService;
import com.mongodb.MongoException;
import eventmangementsystem.auth.UserAccountManager;
import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.event.EventManager;
import eventmangementsystem.model.EntranceStaff;
import eventmangementsystem.model.Event;
import eventmangementsystem.model.User;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * EntranceStaffManager  (UML package 5: Staff and Event Operations)
 *
 * Decides WHICH entrance staff work WHICH event, and whether a staff
 * member is currently available to work at all (their work status).
 * Shifts (WHEN and at WHICH gate) are StaffShiftScheduler's job.
 *
 * MongoDB (through the team's SyncedRepository):
 *   "event_staff"    : one document per event  {eventId, staffIds[]}
 *                      = UML attribute eventStaffIds
 *   "staff_statuses" : one document per staff  {staffId, status}
 *                      = UML attribute staffStatuses
 * Both are read from the database on every call, so changes made by
 * teammates (synced by SyncService) are always seen.
 *
 * Work status (not the same as the login account status, which is Nany's):
 *   ACTIVE   - can be registered for events (default if never set)
 *   ON_LEAVE - temporarily unavailable
 *   INACTIVE - no longer works entrances
 *
 * Nany's UserAccountManager (connected):
 *   - a staffId that belongs to an account must be an ACTIVE EntranceStaff
 *     account (an attendee or admin account is refused);
 *   - listEntranceStaff() loads the EntranceStaff profiles.
 *   STILL WAITING FOR NANY: her UserRepository cannot save EntranceStaff
 *   accounts yet, so an ID with no account is still accepted (a warning is
 *   printed once). When she adds them, refuse unknown IDs too.
 *
 * Security (Nany's AuthorizationService): adding/removing staff of an
 * event and changing a work status need MANAGE_STAFF (for an event: as its
 * organizer or a SUPER_ADMIN). Reading stays open (shifts and reports use it).
 */
public class EntranceStaffManager {

    public static final String ACTIVE = "ACTIVE";
    public static final String ON_LEAVE = "ON_LEAVE";
    public static final String INACTIVE = "INACTIVE";
    private static final List<String> STATUSES = Arrays.asList(ACTIVE, ON_LEAVE, INACTIVE);

    // ----- Attributes from the UML -----
    /** Profiles loaded from Nany's UserAccountManager by listEntranceStaff(). */
    private final ArrayList<EntranceStaff> staffMembers = new ArrayList<>();
    /** Nany's permission name for staff work. */
    public static final String MANAGE_STAFF = "MANAGE_STAFF";
    private final SyncedRepository<EventStaffRecord> eventStaffIds;     // "event_staff"
    private final SyncedRepository<StaffStatusRecord> staffStatuses;    // "staff_statuses"
    private final UserAccountManager userAccountManager;                // Nany (null = not connected)
    private final EventManager eventManager;                            // UML dependency

    private boolean accountWarningShown = false;

    /** Private storage format of "event_staff". */
    private static class EventStaffRecord {
        String eventId;
        List<String> staffIds = new ArrayList<>();
    }

    /** Private storage format of "staff_statuses". */
    private static class StaffStatusRecord {
        String staffId;
        String status;
    }

    public EntranceStaffManager(EventManager eventManager, UserAccountManager userAccountManager) {
        if (eventManager == null) {
            throw new IllegalArgumentException("eventManager is required.");
        }
        this.eventManager = eventManager;
        this.userAccountManager = userAccountManager;
        this.eventStaffIds = new SyncedRepository<>("event_staff", EventStaffRecord.class, r -> r.eventId);
        this.staffStatuses = new SyncedRepository<>("staff_statuses", StaffStatusRecord.class, r -> r.staffId);
    }

    // ===================== UML methods =====================

    /** Adds a staff member to an event's entrance team, if eligible. */
    public Boolean registerEntranceStaff(String eventId, String staffId) {
        requirePermission(MANAGE_STAFF, eventId);
        if (!validateStaffEligibility(eventId, staffId)) {
            return false;
        }
        EventStaffRecord r = loadEvent(eventId.trim());
        if (r == null) {
            r = new EventStaffRecord();
            r.eventId = eventId.trim();
        }
        r.staffIds.add(staffId.trim());
        return save(eventStaffIds, r);
    }

    /** Takes a staff member off an event. False if they were not on it. */
    public Boolean removeEntranceStaff(String eventId, String staffId) {
        requirePermission(MANAGE_STAFF, eventId);
        if (isBlank(eventId) || isBlank(staffId)) {
            return false;
        }
        EventStaffRecord r = loadEvent(eventId.trim());
        if (r == null || !r.staffIds.remove(staffId.trim())) {
            return false;
        }
        // Their shifts for this event stop counting: StaffShiftScheduler
        // checks isStaffRegistered() before trusting a shift.
        return save(eventStaffIds, r);
    }

    /**
     * True if the staff member may be added to the event:
     *   - the event exists and is DRAFT or PUBLISHED;
     *   - the staff member's work status is ACTIVE;
     *   - they are not already on the event;
     *   - if the ID has an account (Nany): it is an ACTIVE EntranceStaff account.
     */
    public Boolean validateStaffEligibility(String eventId, String staffId) {
        if (isBlank(eventId) || isBlank(staffId)) {
            return false;
        }
        Event event = eventManager.getEventDetails(eventId);
        if (event == null || !(Event.DRAFT.equals(event.getStatus())
                || Event.PUBLISHED.equals(event.getStatus()))) {
            return false;
        }
        if (!ACTIVE.equals(getStaffStatus(staffId))) {
            return false;
        }
        if (isStaffRegistered(eventId, staffId)) {
            return false;
        }
        User account = userAccountManager == null ? null : userAccountManager.getUserProfile(staffId.trim());
        if (account != null) {
            return account instanceof EntranceStaff && "ACTIVE".equals(account.getAccountStatus());
        }
        // STILL WAITING FOR NANY: EntranceStaff accounts cannot be saved yet
        if (!accountWarningShown) {
            System.out.println("WAITING FOR NANY: staff IDs without an account are still accepted "
                    + "(UserRepository cannot save EntranceStaff accounts yet).");
            accountWarningShown = true;
        }
        return true;
    }

    /** Sets ACTIVE, ON_LEAVE or INACTIVE. */
    public Boolean updateStaffStatus(String staffId, String status) {
        requirePermission(MANAGE_STAFF, null);
        if (isBlank(staffId) || status == null || !STATUSES.contains(status)) {
            return false;
        }
        StaffStatusRecord r = new StaffStatusRecord();
        r.staffId = staffId.trim();
        r.status = status;
        return save(staffStatuses, r);
    }

    public int getEntranceStaffCount(String eventId) {
        return listEntranceStaffIds(eventId).size();
    }

    /**
     * The staff profiles of an event, from Nany's UserAccountManager.
     * IDs without an EntranceStaff account are left out (see
     * listEntranceStaffIds() for every ID).
     */
    public List<EntranceStaff> listEntranceStaff(String eventId) {
        List<EntranceStaff> result = new ArrayList<>();
        if (userAccountManager == null) {
            return result;
        }
        for (String staffId : listEntranceStaffIds(eventId)) {
            User u = userAccountManager.getUserProfile(staffId);
            if (u instanceof EntranceStaff) {
                result.add((EntranceStaff) u);
            }
        }
        synchronized (staffMembers) {                      // UML attribute: the last profiles loaded
            staffMembers.clear();
            staffMembers.addAll(result);
        }
        return result;
    }

    // ===================== Extra (not in the UML) =====================

    /** Ids of the staff on an event (works now, straight from MongoDB). */
    public List<String> listEntranceStaffIds(String eventId) {
        if (isBlank(eventId)) {
            return new ArrayList<>();
        }
        EventStaffRecord r = loadEvent(eventId.trim());
        return r == null ? new ArrayList<>() : new ArrayList<>(r.staffIds);
    }

    /** Used by StaffShiftScheduler: is this person on this event's team? */
    public boolean isStaffRegistered(String eventId, String staffId) {
        return !isBlank(staffId) && listEntranceStaffIds(eventId).contains(staffId.trim());
    }

    /** ACTIVE if never set. */
    public String getStaffStatus(String staffId) {
        if (isBlank(staffId)) {
            return null;
        }
        StaffStatusRecord r = staffStatuses.findById(staffId.trim());
        return r == null || r.status == null ? ACTIVE : r.status;
    }

    /** Events this staff member is registered for. */
    public List<String> getStaffEvents(String staffId) {
        List<String> result = new ArrayList<>();
        if (isBlank(staffId)) {
            return result;
        }
        for (EventStaffRecord r : eventStaffIds.findAll()) {
            if (r.staffIds != null && r.staffIds.contains(staffId.trim())) {
                result.add(r.eventId);
            }
        }
        return result;
    }

    // ===================== Private helpers =====================

    private EventStaffRecord loadEvent(String eventId) {
        EventStaffRecord r = eventStaffIds.findById(eventId);
        if (r != null && r.staffIds == null) {
            r.staffIds = new ArrayList<>();       // old/incomplete document
        }
        return r;
    }

    private static <T> boolean save(SyncedRepository<T> repo, T record) {
        try {
            repo.save(record);
            return true;
        } catch (MongoException e) {
            System.err.println("Could not save staff data: " + e.getMessage());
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
