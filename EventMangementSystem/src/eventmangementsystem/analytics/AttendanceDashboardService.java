package eventmangementsystem.analytics;

import eventmangementsystem.auth.AuthorizationService;
import eventmangementsystem.checkin.CheckInManager;
import eventmangementsystem.event.EventManager;
import eventmangementsystem.event.EventObserver;
import eventmangementsystem.model.CheckInRecord;
import eventmangementsystem.model.Event;
import eventmangementsystem.util.KeyValuePair;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/**
 * AttendanceDashboardService  (UML package 7: Analytics and Auditing)
 *
 * The live dashboard of an event: how many people are inside, how much
 * room is left, the attendance rate and which gates are busiest.
 *
 * Snapshots: building the dashboard reads the database, so the result is
 * kept for refreshIntervalSeconds (UML lastSnapshots) and shown again
 * until it is due for a refresh. A snapshot is calculated data, not
 * original data, so it stays in memory on purpose (no collection): a
 * restart simply calculates it again.
 *
 * Check-in data comes from Zeinab's CheckInManager (connected once by the
 * server composition root with connectCheckInManager). Only CONFIRMED
 * admissions are counted, so rejected or duplicate scans never add attendees.
 * When it is NOT connected (stand-alone tests) the values stay unknown:
 *     calculateCheckedInCount / calculateRemainingCapacity -> -1
 *     calculateAttendanceRate                              -> -1.0
 *     getEntranceGateActivity                              -> empty
 *     dashboard value "checkInData"                        -> "WAITING"
 *   getRecentCheckIns                                    -> empty
 *   The calculations themselves are the public static helpers at the
 *   end, and they are tested now.
 */
public class AttendanceDashboardService {

    /** Dashboard keys (KeyValuePair keys). */
    public static final String KEY_EVENT_ID = "eventId";
    public static final String KEY_EVENT_NAME = "eventName";
    public static final String KEY_STATUS = "status";
    public static final String KEY_CAPACITY = "capacity";
    public static final String KEY_CHECKED_IN = "checkedIn";
    public static final String KEY_REMAINING = "remainingCapacity";
    public static final String KEY_RATE = "attendanceRate";
    public static final String KEY_ACTIVE_GATES = "activeGates";
    public static final String KEY_BUSIEST_GATE = "busiestGate";
    public static final String KEY_PHASE = "eventPhase";            // NOT_STARTED / RUNNING / ENDED
    public static final String KEY_CHECKIN_DATA = "checkInData";     // AVAILABLE / WAITING
    public static final String KEY_REFRESHED_AT = "refreshedAt";
    public static final String UNKNOWN = "UNKNOWN";
    public static final int DEFAULT_REFRESH_SECONDS = 10;
    /**
     * Nany's permission name (there is no separate attendance permission,
     * so the report one is used). Security: every public method that shows
     * event numbers needs it for the event (its organizer or a SUPER_ADMIN);
     * the private "...Data" helpers do the work without asking again.
     */
    public static final String VIEW_EVENT_REPORTS = "VIEW_EVENT_REPORTS";

    // ----- Attributes from the UML -----
    private final ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>> lastSnapshots =
            new ArrayList<>();
    private final int refreshIntervalSeconds;
    private LocalDateTime lastRefreshTime;                            // newest refresh of any event
    private volatile CheckInManager checkInManager;   // Zeinab: confirmed admissions (null = not connected)
    private final EventManager eventManager;

    public AttendanceDashboardService(EventManager eventManager) {
        this(eventManager, DEFAULT_REFRESH_SECONDS);
    }

    public AttendanceDashboardService(EventManager eventManager, int refreshIntervalSeconds) {
        if (eventManager == null) {
            throw new IllegalArgumentException("eventManager is required.");
        }
        if (refreshIntervalSeconds < 1) {
            throw new IllegalArgumentException("Refresh interval must be at least 1 second.");
        }
        this.eventManager = eventManager;
        this.refreshIntervalSeconds = refreshIntervalSeconds;
    }

    /** Connects Zeinab's CheckInManager (server composition root). */
    public void connectCheckInManager(CheckInManager checkInManager) {
        this.checkInManager = checkInManager;
        synchronized (this) {
            lastSnapshots.clear();   // old snapshots were built without check-in data
        }
    }

    // ===================== Dashboard =====================

    /**
     * The dashboard to show: the saved snapshot if it is still fresh,
     * otherwise a new one. Empty for an unknown event.
     */
    public synchronized ArrayList<KeyValuePair<String, String>> viewRealTimeAttendanceDashboard(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        if (isRefreshDue(eventId)) {
            return refreshData(eventId);
        }
        return copy(snapshotOf(eventId));
    }

    /** Builds a new snapshot now, saves it and returns it. */
    public synchronized ArrayList<KeyValuePair<String, String>> refreshDashboard(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        return refreshData(eventId);
    }

    private synchronized ArrayList<KeyValuePair<String, String>> refreshData(String eventId) {
        ArrayList<KeyValuePair<String, String>> stats = statisticsData(eventId);
        if (stats.isEmpty()) {
            return stats;                                     // unknown event: nothing to save
        }
        LocalDateTime now = now();
        stats.add(new KeyValuePair<>(KEY_REFRESHED_AT, now.toString()));
        lastSnapshots.removeIf(s -> s.getKey().equals(eventId.trim()));
        lastSnapshots.add(new KeyValuePair<>(eventId.trim(), copy(stats)));
        lastRefreshTime = now;
        return stats;
    }

    /** True if there is no snapshot yet, or it is older than the interval. */
    public synchronized Boolean isRefreshDue(String eventId) {
        ArrayList<KeyValuePair<String, String>> snap = snapshotOf(eventId);
        if (snap == null) {
            return true;
        }
        try {
            LocalDateTime at = LocalDateTime.parse(EventObserver.valueOf(snap, KEY_REFRESHED_AT));
            return Duration.between(at, now()).getSeconds() >= refreshIntervalSeconds;
        } catch (RuntimeException e) {
            return true;                                      // broken snapshot: rebuild it
        }
    }

    // ===================== Numbers =====================

    /** People checked in (confirmed admissions). -1 = check-in data not connected. */
    public int calculateCheckedInCount(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        return checkedInData(eventId);
    }

    private int checkedInData(String eventId) {
        requireEvent(eventId);
        CheckInManager manager = checkInManager;
        return manager == null ? -1 : manager.countCheckedIn(eventId);
    }

    /** Places left = capacity - checked in. -1 = not known yet. */
    public int calculateRemainingCapacity(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        Event event = requireEvent(eventId);
        return remainingCapacity(event.getCapacity(), checkedInData(eventId));
    }

    /** Checked in as a % of capacity (0-100). -1 = not known yet. */
    public float calculateAttendanceRate(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        Event event = requireEvent(eventId);
        return attendanceRate(event.getCapacity(), checkedInData(eventId));
    }

    /**
     * (gateId -> number of check-ins), busiest gate first.
     * Empty when check-in data is not connected or nobody has entered yet.
     */
    public ArrayList<KeyValuePair<String, String>> getEntranceGateActivity(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        return gateActivityData(eventId);
    }

    private ArrayList<KeyValuePair<String, String>> gateActivityData(String eventId) {
        requireEvent(eventId);
        CheckInManager manager = checkInManager;
        if (manager == null) {
            return new ArrayList<>();
        }
        List<String> gates = new ArrayList<>();
        for (CheckInRecord r : manager.getEventAttendanceRecords(eventId)) {
            gates.add(r.getGateId());
        }
        return gateActivity(gates);
    }

    public static final int RECENT_LIMIT = 20;
    public static final String KEY_OFFLINE_ADMISSIONS = "reconciledOfflineAdmissions";

    /**
     * The newest confirmed check-ins first (at most RECENT_LIMIT), as rows:
     * ticketId, gateId, zoneId, checkInTime, checkInMode. Empty when check-in
     * data is not connected.
     */
    public List<ArrayList<KeyValuePair<String, String>>> getRecentCheckIns(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        requireEvent(eventId);
        List<ArrayList<KeyValuePair<String, String>>> rows = new ArrayList<>();
        CheckInManager manager = checkInManager;
        if (manager == null) {
            return rows;
        }
        List<CheckInRecord> records = new ArrayList<>(manager.getEventAttendanceRecords(eventId));
        records.sort(Comparator.comparing(CheckInRecord::getCheckInTime,
                Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder())).reversed());
        for (CheckInRecord r : records.subList(0, Math.min(RECENT_LIMIT, records.size()))) {
            ArrayList<KeyValuePair<String, String>> row = new ArrayList<>();
            row.add(new KeyValuePair<>("ticketId", r.getTicketId()));
            row.add(new KeyValuePair<>("gateId", r.getGateId()));
            row.add(new KeyValuePair<>("zoneId", r.getZoneId() == null ? "-" : r.getZoneId()));
            row.add(new KeyValuePair<>("checkInTime", String.valueOf(r.getCheckInTime())));
            row.add(new KeyValuePair<>("checkInMode", r.getCheckInMode()));
            rows.add(row);
        }
        return rows;
    }

    private int offlineAdmissions(String eventId) {
        CheckInManager manager = checkInManager;
        if (manager == null) {
            return -1;
        }
        int count = 0;
        for (CheckInRecord r : manager.getEventAttendanceRecords(eventId)) {
            if ("OFFLINE".equals(r.getCheckInMode())) {
                count++;
            }
        }
        return count;
    }

    /**
     * All dashboard values of one event (see the KEY_ constants).
     * Empty for an unknown event.
     */
    public ArrayList<KeyValuePair<String, String>> getAttendanceStatistics(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        return statisticsData(eventId);
    }

    private ArrayList<KeyValuePair<String, String>> statisticsData(String eventId) {
        ArrayList<KeyValuePair<String, String>> stats = new ArrayList<>();
        Event event = eventManager.getEventDetails(eventId);
        if (event == null) {
            return stats;
        }
        int checkedIn = checkedInData(eventId);
        boolean known = checkedIn >= 0;
        ArrayList<KeyValuePair<String, String>> gates = gateActivityData(eventId);

        stats.add(new KeyValuePair<>(KEY_EVENT_ID, event.getEventId()));
        stats.add(new KeyValuePair<>(KEY_EVENT_NAME, event.getEventName()));
        stats.add(new KeyValuePair<>(KEY_STATUS, event.getStatus()));
        stats.add(new KeyValuePair<>(KEY_CAPACITY, String.valueOf(event.getCapacity())));
        stats.add(new KeyValuePair<>(KEY_PHASE, phase(event, now())));
        stats.add(new KeyValuePair<>(KEY_CHECKED_IN, known ? String.valueOf(checkedIn) : UNKNOWN));
        stats.add(new KeyValuePair<>(KEY_REMAINING, known
                ? String.valueOf(remainingCapacity(event.getCapacity(), checkedIn)) : UNKNOWN));
        stats.add(new KeyValuePair<>(KEY_RATE, known
                ? String.format(java.util.Locale.ROOT, "%.1f", attendanceRate(event.getCapacity(), checkedIn))
                : UNKNOWN));
        stats.add(new KeyValuePair<>(KEY_ACTIVE_GATES, known ? String.valueOf(gates.size()) : UNKNOWN));
        stats.add(new KeyValuePair<>(KEY_BUSIEST_GATE, gates.isEmpty() ? "-" : gates.get(0).getKey()));
        int offline = known ? offlineAdmissions(eventId) : -1;
        stats.add(new KeyValuePair<>(KEY_OFFLINE_ADMISSIONS, offline >= 0 ? String.valueOf(offline) : UNKNOWN));
        stats.add(new KeyValuePair<>(KEY_CHECKIN_DATA, known ? "AVAILABLE" : "WAITING"));
        return stats;
    }

    // ===================== Getters (extra) =====================

    public int getRefreshIntervalSeconds() { return refreshIntervalSeconds; }

    public synchronized LocalDateTime getLastRefreshTime() { return lastRefreshTime; }

    // ===================== Calculation helpers (public static, tested now) =====================

    /** capacity - checkedIn, never below 0. -1 if checkedIn is unknown (-1). */
    public static int remainingCapacity(int capacity, int checkedIn) {
        if (checkedIn < 0) {
            return -1;
        }
        return Math.max(0, capacity - checkedIn);
    }

    /** checkedIn / capacity * 100, rounded to 0.1. -1 if unknown, 0 if capacity is 0. */
    public static float attendanceRate(int capacity, int checkedIn) {
        if (checkedIn < 0) {
            return -1f;
        }
        if (capacity <= 0) {
            return 0f;
        }
        return Math.round(checkedIn * 1000f / capacity) / 10f;
    }

    /** Counts check-ins per gate; busiest first, then by gate id. Blank gates are skipped. */
    public static ArrayList<KeyValuePair<String, String>> gateActivity(List<String> gateIdOfEachCheckIn) {
        ArrayList<KeyValuePair<String, Integer>> counts = new ArrayList<>();
        if (gateIdOfEachCheckIn != null) {
            for (String gate : gateIdOfEachCheckIn) {
                if (gate == null || gate.isBlank()) continue;
                KeyValuePair<String, Integer> found = null;
                for (KeyValuePair<String, Integer> c : counts) {
                    if (c.getKey().equals(gate.trim())) { found = c; break; }
                }
                if (found == null) counts.add(new KeyValuePair<>(gate.trim(), 1));
                else found.setValue(found.getValue() + 1);
            }
        }
        counts.sort(Comparator.comparing((KeyValuePair<String, Integer> c) -> c.getValue()).reversed()
                .thenComparing(KeyValuePair::getKey));
        ArrayList<KeyValuePair<String, String>> result = new ArrayList<>();
        for (KeyValuePair<String, Integer> c : counts) {
            result.add(new KeyValuePair<>(c.getKey(), String.valueOf(c.getValue())));
        }
        return result;
    }

    /** NOT_STARTED, RUNNING or ENDED at the given time. */
    public static String phase(Event event, LocalDateTime at) {
        try {
            if (at.isBefore(event.getStartDateTime())) return "NOT_STARTED";
            if (at.isBefore(event.getEndDateTime())) return "RUNNING";
            return "ENDED";
        } catch (RuntimeException e) {
            return UNKNOWN;
        }
    }

    // ===================== Private helpers =====================

    private Event requireEvent(String eventId) {
        Event event = eventManager.getEventDetails(eventId);
        if (event == null) {
            throw new IllegalArgumentException("Unknown event: " + eventId);
        }
        return event;
    }

    private ArrayList<KeyValuePair<String, String>> snapshotOf(String eventId) {
        if (eventId == null) {
            return null;
        }
        for (KeyValuePair<String, ArrayList<KeyValuePair<String, String>>> s : lastSnapshots) {
            if (s.getKey().equals(eventId.trim())) {
                return s.getValue();
            }
        }
        return null;
    }

    private static ArrayList<KeyValuePair<String, String>> copy(List<KeyValuePair<String, String>> list) {
        ArrayList<KeyValuePair<String, String>> out = new ArrayList<>();
        if (list != null) {
            for (KeyValuePair<String, String> kv : list) out.add(new KeyValuePair<>(kv.getKey(), kv.getValue()));
        }
        return out;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of(eventManager.getDefaultTimezone()));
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
