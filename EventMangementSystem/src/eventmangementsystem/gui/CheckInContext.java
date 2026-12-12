package eventmangementsystem.gui;

import eventmangementsystem.checkin.OfflineCheckInProcess;
import eventmangementsystem.checkin.OfflineSyncManager;
import eventmangementsystem.checkin.TicketValidator;
import eventmangementsystem.checkin.ZonePermissionValidator;
import eventmangementsystem.db.DatabaseConfig;
import eventmangementsystem.checkin.OfflineCheckInDevice;
import eventmangementsystem.rmi.dto.ScanResultDTO;
import eventmangementsystem.util.KeyValuePair;

import java.awt.Color;
import java.awt.Font;
import java.net.InetAddress;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import javax.swing.JLabel;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * CheckInContext (Zeinab's GUIs): state shared by the five entrance staff
 * screens of one signed-in staff member.
 *
 *  - the staff member's assignments (from RemoteCheckInService) and the
 *    event currently selected on any screen;
 *  - the offline device: Zeinab's OfflineSyncManager with its own LOCAL
 *    MongoDB store (OfflineCheckInDevice). Offline mode needs a
 *    store on the device itself, so this is the only part of the client
 *    that opens a database, and only the local one (never Atlas);
 *  - the readable meaning of each rejection code, and the Template
 *    Method step it comes from.
 *
 * Nothing here is created at design time; the device opens on first use.
 */
public final class CheckInContext {

    private static final CheckInContext CURRENT = new CheckInContext();

    // Offline store settings: -Deventsys.offline.config / -Deventsys.deviceId
    private static final String OFFLINE_CONFIG =
            System.getProperty("eventsys.offline.config", "db.properties");

    private final List<ArrayList<KeyValuePair<String, String>>> assignments = new ArrayList<>();
    private String selectedEventId;

    private OfflineCheckInDevice device;
    private String deviceId;
    private int lastSequence;

    // Results shown on the offline screens during this sign-in
    private final List<Object[]> offlineResults = new ArrayList<>();
    private final List<ScanResultDTO> syncResults = new ArrayList<>();

    private CheckInContext() {
    }

    public static CheckInContext get() {
        return CURRENT;
    }

    // =====================================================
    // Assignments and selected event
    // =====================================================

    public synchronized void setAssignments(List<ArrayList<KeyValuePair<String, String>>> rows) {
        assignments.clear();
        if (rows != null) {
            assignments.addAll(rows);
        }
        if (selectedEventId != null && !eventIds().contains(selectedEventId)) {
            selectedEventId = null;
        }
        if (selectedEventId == null && !eventIds().isEmpty()) {
            selectedEventId = eventIds().get(0);
        }
    }

    public synchronized List<ArrayList<KeyValuePair<String, String>>> getAssignments() {
        return new ArrayList<>(assignments);
    }

    /** Event IDs in assignment order, without repeats. */
    public synchronized List<String> eventIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (ArrayList<KeyValuePair<String, String>> row : assignments) {
            ids.add(SessionContext.value(row, "eventId"));
        }
        ids.remove(null);
        return new ArrayList<>(ids);
    }

    /** "Name (EVT-1)" for combo boxes. */
    public synchronized String eventLabel(String eventId) {
        for (ArrayList<KeyValuePair<String, String>> row : assignments) {
            if (eventId != null && eventId.equals(SessionContext.value(row, "eventId"))) {
                return SessionContext.value(row, "eventName") + "  (" + eventId + ")";
            }
        }
        return eventId;
    }

    /** Gates of the staff member's ACCEPTED shifts at one event. */
    public synchronized List<String> gatesFor(String eventId) {
        Set<String> gates = new LinkedHashSet<>();
        for (ArrayList<KeyValuePair<String, String>> row : assignments) {
            String gate = SessionContext.value(row, "gateId");
            if (eventId != null && eventId.equals(SessionContext.value(row, "eventId"))
                    && "ACCEPTED".equals(SessionContext.value(row, "shiftStatus"))
                    && gate != null && !gate.isBlank()) {
                gates.add(gate);
            }
        }
        return new ArrayList<>(gates);
    }

    public synchronized String zonesFor(String eventId) {
        for (ArrayList<KeyValuePair<String, String>> row : assignments) {
            if (eventId != null && eventId.equals(SessionContext.value(row, "eventId"))) {
                return SessionContext.value(row, "zones");
            }
        }
        return "";
    }

    public synchronized String getSelectedEventId() {
        return selectedEventId;
    }

    public synchronized void setSelectedEventId(String eventId) {
        this.selectedEventId = eventId;
    }

    /** Fills a combo box with the assigned events and selects the shared one. */
    public void fillEventCombo(javax.swing.JComboBox<String> combo, List<String> ids) {
        javax.swing.DefaultComboBoxModel<String> model = new javax.swing.DefaultComboBoxModel<>();
        for (String id : ids) {
            model.addElement(eventLabel(id));
        }
        combo.setModel(model);
        int index = ids.indexOf(getSelectedEventId());
        if (index >= 0) {
            combo.setSelectedIndex(index);
        }
    }

    // =====================================================
    // Offline device (Zeinab's OfflineSyncManager)
    // =====================================================

    public synchronized String getDeviceId() {
        if (deviceId == null) {
            String configured = System.getProperty("eventsys.deviceId");
            if (configured != null && !configured.isBlank()) {
                deviceId = configured.trim();
            } else {
                String host;
                try {
                    host = InetAddress.getLocalHost().getHostName();
                } catch (Exception e) {
                    host = "LOCAL";
                }
                deviceId = "DEV-" + host.toUpperCase().replaceAll("[^A-Z0-9-]", "");
            }
        }
        return deviceId;
    }

    /**
     * Opens the device store (first use) and binds it to the signed-in
     * staff member's session. Throws IllegalStateException when the store
     * still holds another staff member's unsynchronized records.
     */
    public synchronized OfflineSyncManager offlineManager() {
        SessionContext s = SessionContext.get();
        if (!s.isAuthenticated()) {
            throw new IllegalStateException("Please sign in first.");
        }
        if (device == null) {
            device = new OfflineCheckInDevice(new DatabaseConfig(OFFLINE_CONFIG), getDeviceId());
        }
        OfflineSyncManager manager = device.getManager();
        manager.configureSynchronization(s.getSessionId(), getDeviceId(), s.getUserId());
        return manager;
    }

    /** True once the device store has been opened in this sign-in. */
    public synchronized boolean isDeviceOpen() {
        return device != null;
    }

    /** A new Template Method instance for one offline scan. */
    public OfflineCheckInProcess offlineProcess() {
        return new OfflineCheckInProcess(new TicketValidator("QR_SIGNING_KEY"),
                new ZonePermissionValidator(), offlineManager());
    }

    /** Increasing scan number of this device (keeps the original scan order). */
    public synchronized int nextDeviceSequence() {
        int clock = (int) (Instant.now().getEpochSecond() - 1_700_000_000L);
        lastSequence = Math.max(lastSequence + 1, clock);
        return lastSequence;
    }

    public synchronized void addOfflineResult(Object[] row) {
        offlineResults.add(0, row);
    }

    public synchronized List<Object[]> getOfflineResults() {
        return new ArrayList<>(offlineResults);
    }

    public synchronized void addSyncResults(List<ScanResultDTO> results) {
        syncResults.addAll(0, results);
    }

    public synchronized List<ScanResultDTO> getSyncResults() {
        return new ArrayList<>(syncResults);
    }

    /** Sign-out: forget everything and close the device store. */
    public synchronized void clear() {
        assignments.clear();
        selectedEventId = null;
        offlineResults.clear();
        syncResults.clear();
        if (device != null) {
            try {
                device.close();
            } catch (RuntimeException ignored) {
                // closing a lost connection is harmless
            }
            device = null;
        }
    }

    // =====================================================
    // Rejection codes (shown to staff in plain words)
    // =====================================================

    // code -> plain-English text and code -> template step. Filled once in the static block, then read only.
    private static final ArrayList<KeyValuePair<String, String>> REASONS = new ArrayList<>();
    private static final ArrayList<KeyValuePair<String, Integer>> STEPS = new ArrayList<>();

    private static void reason(String code, int step, String text) {
        KeyValuePair.put(REASONS, code, text);
        KeyValuePair.put(STEPS, code, step);
    }

    static {
        reason("INVALID_SCAN_INPUT", 1, "The scan is incomplete (event, gate or QR code missing).");
        reason("INVALID_SCAN_REQUEST", 1, "The scan is incomplete (event, gate or QR code missing).");
        reason("STAFF_ACCESS_DENIED", 2, "You are not on an accepted shift at this gate right now.");
        reason("INVALID_QR_PAYLOAD", 3, "The QR code is empty or unreadable.");
        reason("INVALID_QR_STRUCTURE", 3, "This is not an event ticket QR code.");
        reason("TICKET_NOT_FOUND", 3, "No ticket with this code was issued.");
        reason("TICKET_NOT_FOUND_IN_CACHE", 3, "This ticket is not in the downloaded ticket data.");
        reason("INVALID_QR_SIGNATURE", 3, "The QR code does not match the issued ticket (possibly forged).");
        reason("QR_PAYLOAD_HASH_MISMATCH", 3, "The QR code does not match the issued ticket (possibly forged).");
        reason("TICKET_NOT_FOR_EVENT", 3, "The ticket is for a different event.");
        reason("EVENT_NOT_OPEN_FOR_ENTRY", 3, "The event is not open for entry.");
        reason("BOOKING_NOT_CONFIRMED", 3, "The booking is not confirmed (unpaid or cancelled).");
        reason("BOOKING_NOT_CONFIRMED_AND_PAID", 3, "The booking is not confirmed (unpaid or cancelled).");
        reason("TICKET_NOT_VALID", 3, "The ticket was revoked or cancelled.");
        reason("TICKET_NOT_ACTIVE", 3, "The ticket was revoked or cancelled.");
        reason("TICKET_OUTSIDE_VALIDITY_PERIOD", 3, "The ticket is not valid at this time.");
        reason("TICKET_ALREADY_CHECKED_IN", 3, "This ticket has already been used to enter.");
        reason("TICKET_ALREADY_CHECKED_IN_OR_UNKNOWN", 3, "This ticket has already been used to enter.");
        reason("DUPLICATE_OFFLINE_CHECK_IN", 3, "This ticket was already scanned on this device.");
        reason("CACHE_UNAVAILABLE_OR_CHANGED", 2, "No fresh ticket data on this device. Download it on the Synchronization page.");
        reason("ZONE_ACCESS_DENIED", 4, "This ticket type may not enter this zone.");
        reason("INVALID_SCAN_TIME_INTEGRITY", 5, "The offline scan time is not consistent.");
        reason("CHECK_IN_OUTCOME_UNKNOWN", 5, "The server could not finish this scan. Please scan again.");
    }

    /** Plain-English meaning of a rejection code. */
    public static String explain(String code) {
        if (code == null || code.isBlank()) {
            return "";
        }
        String text = KeyValuePair.valueOf(REASONS, code);
        return text != null ? text : code.replace('_', ' ').toLowerCase();
    }

    /**
     * Step of TicketCheckInProcess.executeCheckIn (the Template Method)
     * that produced a rejection: 1 input, 2 staff, 3 ticket, 4 zone,
     * 5 record. 0 = unknown.
     */
    public static int stepOf(String code) {
        Integer step = code == null ? null : KeyValuePair.valueOf(STEPS, code);
        return step == null ? 0 : step;
    }

    // =====================================================
    // Display helpers shared by the five screens
    // =====================================================

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm:ss");

    /** Readable time from an ISO instant or local date-time ("" when empty). */
    public static String when(String value) {
        if (value == null || value.isBlank() || "null".equals(value)) {
            return "";
        }
        try {
            return CLOCK.format(Instant.parse(value).atZone(ZoneId.systemDefault()));
        } catch (RuntimeException ignored) {
            // not an instant
        }
        try {
            return CLOCK.format(LocalDateTime.parse(value));
        } catch (RuntimeException ignored) {
            return value;
        }
    }

    public static String when(Instant value) {
        return value == null ? "" : when(value.toString());
    }

    /** "Reason: plain words" with the code on a second, smaller line. */
    public static String reasonHtml(String code) {
        String text = explain(code).replace("&", "&amp;").replace("<", "&lt;");
        return "<html>Reason: " + text + (code == null || code.isBlank() ? ""
                : "<br><font color='#64748B' size='-1'>Code: " + code + "</font>") + "</html>";
    }

    /** Big coloured outcome banner. */
    public static void showOutcome(JLabel banner, String text, Color color) {
        banner.setText(text);
        banner.setForeground(Color.WHITE);
        banner.setBackground(color);
    }

    public static void resetOutcome(JLabel banner) {
        banner.setText("Waiting for a scan");
        banner.setForeground(UITheme.TEXT_MUTED);
        banner.setBackground(new Color(247, 247, 247));
    }

    /**
     * Colours the seven Template Method steps: green = passed, red = the
     * step that rejected the scan, grey = not reached. Steps 6 and 7
     * (logging and suspicious-activity checks) always run.
     */
    public static void showSteps(JLabel[] steps, Boolean valid, String reason) {
        int failed = Boolean.TRUE.equals(valid) ? 0 : stepOf(reason);
        for (int i = 0; i < steps.length; i++) {
            int step = i + 1;
            Color c;
            if (valid == null) {
                c = UITheme.NEUTRAL;
            } else if (step >= 6 || Boolean.TRUE.equals(valid) || (failed > 0 && step < failed)) {
                c = UITheme.SUCCESS;
            } else if (step == failed) {
                c = UITheme.DANGER;
            } else {
                c = UITheme.NEUTRAL;
            }
            steps[i].setForeground(c);
            steps[i].setIcon(UITheme.dotIcon(10, c));
            steps[i].setFont(steps[i].getFont().deriveFont(step == failed ? Font.BOLD : Font.PLAIN));
        }
    }
}
