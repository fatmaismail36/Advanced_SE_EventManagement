package eventmangementsystem.staff;

import eventmangementsystem.auth.AuthorizationService;
import com.mongodb.MongoException;
import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.event.EventManager;
import eventmangementsystem.model.Event;
import eventmangementsystem.model.StaffShift;
import eventmangementsystem.util.KeyValuePair;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * StaffShiftScheduler  (UML package 5: Staff and Event Operations)
 *
 * Plans WHEN and at WHICH gate each entrance staff member works, and
 * answers the check-in question "is this person on duty at this gate at
 * this moment?" (used by Zeinab's TicketCheckInProcess).
 *
 * MongoDB: "staff_shifts" (one document per StaffShift) = UML attribute
 * shifts. Read on every call, so teammates' changes are always seen.
 *
 * Rules for a new shift:
 *   - the event exists, is DRAFT or PUBLISHED, and the shift overlaps it;
 *   - the shift starts in the future;
 *   - the staff member is on the event's team (EntranceStaffManager)
 *     and their work status is ACTIVE;
 *   - no clash with any of their other shifts (any event);
 *   - their hours on that day stay within maxHoursPerStaff (per DAY).
 * A new shift is PENDING until the staff member accepts it. Only
 * ACCEPTED shifts with a gate count for check-in and coverage.
 *
 * Offline cache format (agreed with Zeinab; build it with
 * toCachedAssignments): one KeyValuePair per ACCEPTED shift that has a
 * gate:  key = gateId, value = "start/end" in ISO-8601, e.g.
 *        ("G2", "2026-12-20T17:00/2026-12-20T21:00")
 * plus one optional ("staffId", id) entry saying whose cache it is.
 *
 * Security (Nany's AuthorizationService = the UML attribute
 * authorizationService): planning shifts needs MANAGE_STAFF for the event
 * (its organizer or a SUPER_ADMIN). A staff member signed in as themself
 * may accept their own shift. Reading and verifyStaffAssignment stay open
 * (check-in uses them).
 */
public class StaffShiftScheduler {

    // ----- Attributes from the UML -----
    private final SyncedRepository<StaffShift> shifts;          // "staff_shifts"
    private final int maxHoursPerStaff;                         // per staff member per day
    private final EntranceStaffManager entranceStaffManager;
    private final EventManager eventManager;

    private final ZoneId zone;

    /** Normal use: "staff_shifts", 12 hours a day. */
    public StaffShiftScheduler(EntranceStaffManager entranceStaffManager, EventManager eventManager) {
        this(entranceStaffManager, eventManager, 12);
    }

    public StaffShiftScheduler(EntranceStaffManager entranceStaffManager, EventManager eventManager,
                               int maxHoursPerStaff) {
        if (entranceStaffManager == null || eventManager == null) {
            throw new IllegalArgumentException("entranceStaffManager and eventManager are required.");
        }
        if (maxHoursPerStaff <= 0 || maxHoursPerStaff > 24) {
            throw new IllegalArgumentException("maxHoursPerStaff must be between 1 and 24.");
        }
        this.entranceStaffManager = entranceStaffManager;
        this.eventManager = eventManager;
        this.maxHoursPerStaff = maxHoursPerStaff;
        this.zone = ZoneId.of(eventManager.getDefaultTimezone());
        this.shifts = new SyncedRepository<>("staff_shifts", StaffShift.class, StaffShift::getShiftId);
    }

    // ===================== Planning =====================

    /** Creates a PENDING shift. Returns its id, or null if a rule is broken. */
    public String assignStaffShift(String staffId, String eventId, LocalDateTime start, LocalDateTime end) {
        requirePermission(EntranceStaffManager.MANAGE_STAFF, eventId);
        if (isBlank(staffId) || isBlank(eventId) || !validRange(start, end) || !start.isAfter(now())) {
            return null;
        }
        Event event = eventManager.getEventDetails(eventId);
        if (event == null || !isOpen(event)
                || !start.isBefore(event.getEndDateTime()) || !end.isAfter(event.getStartDateTime())) {
            return null;
        }
        if (!entranceStaffManager.isStaffRegistered(eventId, staffId)
                || !isAvailable(staffId.trim(), start, end, null)) {
            return null;
        }
        StaffShift shift = new StaffShift(newShiftId(), staffId.trim(), eventId.trim(), null,
                start, end, StaffShift.PENDING);
        return save(shift) ? shift.getShiftId() : null;
    }

    /** Puts the staff member's shift at a gate. */
    public Boolean assignEntranceGate(String staffId, String gateId, String shiftId) {
        StaffShift s = load(shiftId);
        requirePermission(EntranceStaffManager.MANAGE_STAFF, s == null ? null : s.getEventId());
        if (s == null || isBlank(staffId) || !s.getStaffId().equals(staffId.trim())) {
            return false;
        }
        return s.assignGate(gateId) && save(s);
    }

    /** Gives the shift to someone else (they must be on the team and free). */
    public Boolean reassignStaffShift(String shiftId, String newStaffId) {
        StaffShift s = load(shiftId);
        requirePermission(EntranceStaffManager.MANAGE_STAFF, s == null ? null : s.getEventId());
        if (s == null || isBlank(newStaffId)
                || !entranceStaffManager.isStaffRegistered(s.getEventId(), newStaffId)
                || !isAvailable(newStaffId.trim(), s.getStartTime(), s.getEndTime(), s.getShiftId())) {
            return false;
        }
        return s.reassignStaff(newStaffId) && save(s);
    }

    /** The staff member accepts their own PENDING shift. */
    public Boolean acceptShift(String staffId, String shiftId) {
        StaffShift s = load(shiftId);
        if (s == null || isBlank(staffId) || !s.getStaffId().equals(staffId.trim())) {
            return false;
        }
        // Accepting for yourself is fine; for someone else you need MANAGE_STAFF
        // (Nany has no ACCEPT_SHIFT permission, so none is invented here)
        if (authorizationService != null && !staffId.trim().equals(signedInUser())) {
            requirePermission(EntranceStaffManager.MANAGE_STAFF, s.getEventId());
        }
        return s.accept() && save(s);
    }

    // ===================== Availability =====================

    /** True if the period clashes with any of the staff member's shifts. */
    public Boolean checkShiftConflict(String staffId, LocalDateTime start, LocalDateTime end) {
        return hasConflict(staffId, start, end, null);
    }

    /** ACTIVE, no clash, and within the daily hour limit. */
    public Boolean checkStaffAvailability(String staffId, LocalDateTime start, LocalDateTime end) {
        return !isBlank(staffId) && validRange(start, end) && isAvailable(staffId.trim(), start, end, null);
    }

    /**
     * True if ACCEPTED shifts with a gate cover the whole event, from its
     * start to its end, with no gap. (Staff no longer on the team do not count.)
     */
    public Boolean validateShiftCoverage(String eventId) {
        Event event = eventManager.getEventDetails(eventId);
        if (event == null) {
            return false;
        }
        List<StaffShift> usable = new ArrayList<>();
        for (StaffShift s : getEventStaffAssignments(eventId)) {
            if (s.isAccepted() && s.getGateId() != null
                    && entranceStaffManager.isStaffRegistered(eventId, s.getStaffId())) {
                usable.add(s);
            }
        }
        usable.sort(Comparator.comparing(StaffShift::getStartTime));
        LocalDateTime coveredUntil = event.getStartDateTime();
        for (StaffShift s : usable) {
            if (s.getStartTime().isAfter(coveredUntil)) {
                return false;                                   // gap
            }
            if (s.getEndTime().isAfter(coveredUntil)) {
                coveredUntil = s.getEndTime();
            }
        }
        return !coveredUntil.isBefore(event.getEndDateTime());
    }

    /** Total hours in all of the staff member's shifts. */
    public Double calculateStaffWorkload(String staffId) {
        double hours = 0;
        for (StaffShift s : getStaffSchedule(staffId)) {
            hours += s.getDurationHours();
        }
        return hours;
    }

    // ===================== Lookups =====================

    /** All shifts of one staff member, earliest first. */
    public List<StaffShift> getStaffSchedule(String staffId) {
        List<StaffShift> result = new ArrayList<>();
        if (isBlank(staffId)) {
            return result;
        }
        for (StaffShift s : shifts.findAll()) {
            if (staffId.trim().equals(s.getStaffId())) result.add(s);
        }
        return sorted(result);
    }

    /** All shifts of one event, earliest first. */
    public List<StaffShift> getEventStaffAssignments(String eventId) {
        List<StaffShift> result = new ArrayList<>();
        if (isBlank(eventId)) {
            return result;
        }
        for (StaffShift s : shifts.findAll()) {
            if (eventId.trim().equals(s.getEventId())) result.add(s);
        }
        return sorted(result);
    }

    /** One staff member's shifts at one event (used for the offline cache). */
    public List<StaffShift> getStaffEventShifts(String staffId, String eventId) {
        List<StaffShift> result = new ArrayList<>();
        for (StaffShift s : getStaffSchedule(staffId)) {
            if (s.getEventId().equals(eventId == null ? null : eventId.trim())) result.add(s);
        }
        return result;
    }

    /** Ids of the staff with a shift at this gate of this event (no repeats). */
    public List<String> getStaffAssignedToGate(String eventId, String gateId) {
        List<String> result = new ArrayList<>();
        if (isBlank(gateId)) {
            return result;
        }
        for (StaffShift s : getEventStaffAssignments(eventId)) {
            if (gateId.trim().equals(s.getGateId()) && !result.contains(s.getStaffId())) {
                result.add(s.getStaffId());
            }
        }
        return result;
    }

    // ===================== Check-in verification =====================

    /**
     * Online / reconciliation check (Zeinab): was the staff member on duty
     * at this gate of this event at time "at" (the ORIGINAL scan time)?
     * Needs: still on the event's team + an ACCEPTED shift covering it.
     */
    public Boolean verifyStaffAssignment(String staffId, String eventId, String gateId, LocalDateTime at) {
        if (isBlank(staffId) || isBlank(eventId) || isBlank(gateId) || at == null
                || !entranceStaffManager.isStaffRegistered(eventId, staffId)) {
            return false;
        }
        // WAITING FOR NANY: also require SCAN_TICKETS for staffId
        //   (authorizationService.checkPermission(staffId, "SCAN_TICKETS")) once her
        //   UserRepository can save EntranceStaff accounts; today every staff
        //   member would be refused because no staff account can exist.
        for (StaffShift s : getStaffEventShifts(staffId, eventId)) {
            if (s.isAccepted() && s.covers(gateId, at)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Offline check on the staff device, using only the cached assignments
     * (format in the class comment). No database is used.
     */
    public Boolean verifyCachedStaffAssignment(String staffId, String gateId, LocalDateTime at,
                                               ArrayList<KeyValuePair<String, String>> cachedAssignments) {
        if (isBlank(staffId) || isBlank(gateId) || at == null || cachedAssignments == null) {
            return false;
        }
        for (KeyValuePair<String, String> kv : cachedAssignments) {
            if (kv != null && "staffId".equals(kv.getKey()) && !staffId.trim().equals(kv.getValue())) {
                return false;                          // somebody else's cache
            }
        }
        for (KeyValuePair<String, String> kv : cachedAssignments) {
            if (kv == null || !gateId.trim().equals(kv.getKey()) || kv.getValue() == null) {
                continue;
            }
            String[] period = kv.getValue().split("/");
            try {
                if (period.length == 2
                        && !at.isBefore(LocalDateTime.parse(period[0]))
                        && !at.isAfter(LocalDateTime.parse(period[1]))) {
                    return true;
                }
            } catch (DateTimeParseException e) {
                // broken entry: ignore it
            }
        }
        return false;
    }

    // ===================== Extra (not in the UML) =====================

    /** Builds the offline cache from shifts (e.g. getStaffEventShifts). */
    public static ArrayList<KeyValuePair<String, String>> toCachedAssignments(String staffId,
                                                                              List<StaffShift> staffShifts) {
        ArrayList<KeyValuePair<String, String>> cache = new ArrayList<>();
        if (!isBlank(staffId)) {
            cache.add(new KeyValuePair<>("staffId", staffId.trim()));
        }
        if (staffShifts != null) {
            for (StaffShift s : staffShifts) {
                if (s != null && s.isAccepted() && s.getGateId() != null) {
                    cache.add(new KeyValuePair<>(s.getGateId(), s.getStartTime() + "/" + s.getEndTime()));
                }
            }
        }
        return cache;
    }

    /** Hours already planned for this person on that calendar day. */
    public double getHoursOnDay(String staffId, LocalDate day) {
        double hours = 0;
        for (StaffShift s : getStaffSchedule(staffId)) {
            if (s.getStartTime() != null && s.getStartTime().toLocalDate().equals(day)) {
                hours += s.getDurationHours();
            }
        }
        return hours;
    }

    public StaffShift getShift(String shiftId) {
        return load(shiftId);
    }

    public int getMaxHoursPerStaff() {
        return maxHoursPerStaff;
    }

    // ===================== Private helpers =====================

    /** ACTIVE + no clash + daily limit. ignoreShiftId = the shift being moved. */
    private boolean isAvailable(String staffId, LocalDateTime start, LocalDateTime end, String ignoreShiftId) {
        if (!EntranceStaffManager.ACTIVE.equals(entranceStaffManager.getStaffStatus(staffId))
                || hasConflict(staffId, start, end, ignoreShiftId)) {
            return false;
        }
        double planned = 0;
        for (StaffShift s : getStaffSchedule(staffId)) {
            if (!s.getShiftId().equals(ignoreShiftId) && s.getStartTime() != null
                    && s.getStartTime().toLocalDate().equals(start.toLocalDate())) {
                planned += s.getDurationHours();
            }
        }
        double newHours = java.time.Duration.between(start, end).toMinutes() / 60.0;
        return planned + newHours <= maxHoursPerStaff;
    }

    private boolean hasConflict(String staffId, LocalDateTime start, LocalDateTime end, String ignoreShiftId) {
        if (isBlank(staffId) || !validRange(start, end)) {
            return false;
        }
        for (StaffShift s : getStaffSchedule(staffId)) {
            if (!s.getShiftId().equals(ignoreShiftId) && s.overlaps(start, end)) {
                return true;
            }
        }
        return false;
    }

    private StaffShift load(String shiftId) {
        return isBlank(shiftId) ? null : shifts.findById(shiftId.trim());
    }

    private boolean save(StaffShift s) {
        try {
            shifts.save(s);
            return true;
        } catch (MongoException e) {
            System.err.println("Could not save shift " + s.getShiftId() + ": " + e.getMessage());
            return false;
        }
    }

    private static List<StaffShift> sorted(List<StaffShift> list) {
        list.sort(Comparator.comparing(StaffShift::getStartTime,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return list;
    }

    private static boolean isOpen(Event e) {
        return Event.DRAFT.equals(e.getStatus()) || Event.PUBLISHED.equals(e.getStatus());
    }

    private static boolean validRange(LocalDateTime start, LocalDateTime end) {
        return start != null && end != null && start.isBefore(end);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(zone);
    }

    private static String newShiftId() {
        return "SHF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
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
