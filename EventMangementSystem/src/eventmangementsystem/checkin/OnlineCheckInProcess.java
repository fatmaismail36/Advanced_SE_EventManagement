/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.checkin;

/**
 *
 * @author zeina
 */

import eventmangementsystem.auth.AuthorizationService;
import eventmangementsystem.event.EventManager;
import eventmangementsystem.model.CheckInRecord;
import eventmangementsystem.model.EventZone;
import eventmangementsystem.model.Ticket;
import eventmangementsystem.staff.StaffShiftScheduler;
import eventmangementsystem.staff.ZoneAccessManager;
import eventmangementsystem.util.KeyValuePair;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Objects;

public class OnlineCheckInProcess
        extends TicketCheckInProcess {

    private final CheckInManager checkInManager;

    // Server-side services, connected once by the server (null = not
    // connected: the steps below then refuse to admit anyone)
    private volatile AuthorizationService authorizationService;
    private volatile StaffShiftScheduler staffShiftScheduler;
    private volatile EventManager eventManager;
    private volatile ZoneAccessManager zoneAccessManager;
    private volatile IssuedTicketDirectory issuedTickets;

    // Permission an entrance staff member needs to scan (Nany)
    private static final String SCAN_PERMISSION = "SCAN_TICKETS";

    public OnlineCheckInProcess(
            TicketValidator ticketValidator,
            ZonePermissionValidator zonePermissionValidator,
            CheckInManager checkInManager) {

        super(
                ticketValidator,
                zonePermissionValidator);

        this.checkInManager = Objects.requireNonNull(
                checkInManager,
                "CheckInManager is required");
    }

    // Connects the real staff, event, zone and ticket services.
    // Not a remote operation: only the server calls it.
    public final void connectOnlineServices(
            AuthorizationService authorizationService,
            StaffShiftScheduler staffShiftScheduler,
            EventManager eventManager,
            ZoneAccessManager zoneAccessManager,
            IssuedTicketDirectory issuedTickets) {

        this.authorizationService = Objects.requireNonNull(authorizationService);
        this.staffShiftScheduler = Objects.requireNonNull(staffShiftScheduler);
        this.eventManager = Objects.requireNonNull(eventManager);
        this.zoneAccessManager = Objects.requireNonNull(zoneAccessManager);
        this.issuedTickets = Objects.requireNonNull(issuedTickets);
    }

    // Step 2: Verify online staff access
    @Override
    protected boolean verifyStaffAccess(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        String sessionId =
                getValue(scanDetails, "sessionId");

        String staffId =
                getValue(scanDetails, "staffId");

        String eventId =
                getValue(scanDetails, "eventId");

        String gateId =
                getValue(scanDetails, "gateId");

        if (!isValidValue(sessionId)
                || !isValidValue(staffId)
                || !isValidValue(eventId)
                || !isValidValue(gateId)) {

            return false;
        }

        AuthorizationService auth = authorizationService;
        StaffShiftScheduler scheduler = staffShiftScheduler;
        EventManager events = eventManager;

        // Fail safely if the server did not connect the services
        if (auth == null || scheduler == null || events == null) {

            throw new IllegalStateException(
                    "Online staff authorization is not integrated");
        }

        // 1. The session must be valid
        if (!Boolean.TRUE.equals(auth.validateSession(sessionId))) {

            return false;
        }

        // 2. The session must belong to the staff member scanning
        if (!staffId.equals(auth.getSessionUser(sessionId))) {

            return false;
        }

        // 3. The account must hold the scanning permission
        if (!Boolean.TRUE.equals(
                auth.checkPermission(staffId, SCAN_PERMISSION))) {

            return false;
        }

        // 4 + 5. On the event's team, with an ACCEPTED shift
        // covering this gate now (in the events' time zone)
        LocalDateTime now = LocalDateTime.now(
                ZoneId.of(events.getDefaultTimezone()));

        return Boolean.TRUE.equals(
                scheduler.verifyStaffAssignment(
                        staffId, eventId, gateId, now));
    }

    // Step 3: Validate the ticket using central information
    @Override
    protected ArrayList<KeyValuePair<String, String>>
            validateTicket(
                    ArrayList<KeyValuePair<String, String>>
                            scanDetails) {

        ArrayList<KeyValuePair<String, String>> result =
                new ArrayList<>();

        String qrPayload =
                getValue(scanDetails, "qrPayload");

        String eventId =
                getValue(scanDetails, "eventId");

        // Preliminary QR payload validation
        if (!ticketValidator.verifyQRPayloadFormat(
                qrPayload)) {

            rejectScan(
                    result,
                    "INVALID_QR_PAYLOAD");

            return result;
        }

        // Extract ticket ID from the signed QR payload
        String ticketId =
                ticketValidator.extractTicketId(
                        qrPayload);

        if (!isValidValue(ticketId)) {

            rejectScan(
                    result,
                    "INVALID_QR_STRUCTURE");

            return result;
        }

        IssuedTicketDirectory directory = issuedTickets;
        EventManager events = eventManager;

        if (directory == null || events == null) {

            throw new IllegalStateException(
                    "Online ticket validation is not integrated");
        }

        // 1-6. Issued, authentic, for this event, event open,
        // booking confirmed, ticket not revoked (shared rules)
        IssuedTicketDirectory.IssuedTicket issued =
                directory.findTicket(ticketId);

        String reason = IssuedTicketDirectory.rejectionReason(
                issued, qrPayload, eventId,
                events.getEventDetails(eventId), false);

        if (reason != null) {

            // Only an authenticated ticket ID is reported
            if (!"TICKET_NOT_FOUND".equals(reason)
                    && !"INVALID_QR_SIGNATURE".equals(reason)) {

                putValue(result, "ticketId", ticketId);
            }

            rejectScan(result, reason);

            return result;
        }

        Ticket ticket = issued.getTicket();

        putValue(result, "ticketId", ticketId);

        // 7. No second entry with the same ticket
        if (checkInManager.hasTicketCheckedIn(
                ticketId, eventId)) {

            rejectScan(
                    result,
                    "TICKET_ALREADY_CHECKED_IN");

            return result;
        }

        putValue(result, "ticketTypeId", ticket.getTicketTypeId());
        putValue(result, "valid", "true");

        return result;
    }

    // Step 4: Validate online zone access
    @Override
    protected boolean validateZoneAccess(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        String ticketTypeId =
                getValue(scanDetails, "ticketTypeId");

        String eventId =
                getValue(scanDetails, "eventId");

        String zoneId =
                getValue(scanDetails, "zoneId");

        if (!isValidValue(ticketTypeId)
                || !isValidValue(eventId)) {

            return false;
        }

        if (zoneId != null && zoneId.isBlank()) {

            return false;
        }

        ZoneAccessManager zones = zoneAccessManager;

        if (zones == null) {

            throw new IllegalStateException(
                    "Online zone validation is not integrated");
        }

        // No zone given: only allowed when the event grants no
        // zones at all (general admission). Offline uses the same
        // rule with the cached grants.
        if (zoneId == null) {

            return zones.getEventZoneGrants(eventId).isEmpty();
        }

        // The zone must belong to this event
        EventZone zone = zones.getZoneDetails(zoneId);

        if (zone == null || !eventId.equals(zone.getEventId())) {

            return false;
        }

        // The ticket type must be granted entry to the zone
        return zones.isZoneAllowed(ticketTypeId, zoneId);
    }

    // Step 5: Record a confirmed online check-in
    @Override
    protected ArrayList<KeyValuePair<String, String>>
            recordCheckIn(
                    ArrayList<KeyValuePair<String, String>>
                            scanDetails) {

        ArrayList<KeyValuePair<String, String>> result =
                new ArrayList<>();

        String ticketId =
                getValue(scanDetails, "ticketId");

        String eventId =
                getValue(scanDetails, "eventId");

        String gateId =
                getValue(scanDetails, "gateId");

        String zoneId =
                getValue(scanDetails, "zoneId");

        String staffId =
                getValue(scanDetails, "staffId");

        // Preserve request information
        copyField(
                scanDetails,
                result,
                "requestId");

        copyField(
                scanDetails,
                result,
                "ticketId");

        // Validate required record information
        if (!isValidValue(ticketId)
                || !isValidValue(eventId)
                || !isValidValue(gateId)
                || !isValidValue(staffId)) {

            rejectScan(
                    result,
                    "INCOMPLETE_CHECK_IN_INFORMATION");

            return result;
        }

        /*
         * Online admission uses the current server time,
         * rather than blindly trusting a client timestamp.
         */
        Instant serverCheckInTime = Instant.now();

        LocalDateTime checkInTime =
                LocalDateTime.ofInstant(
                        serverCheckInTime,
                        ZoneOffset.UTC);

        /*
         * Keep duplicate checking and insertion atomic
         * within the same CheckInManager instance.
         */
        synchronized (checkInManager) {

            // Check for duplicate admission
            if (checkInManager.hasTicketCheckedIn(
                    ticketId, eventId)) {

                rejectScan(
                        result,
                        "TICKET_ALREADY_CHECKED_IN");

                return result;
            }

            // Create the confirmed attendance record
            CheckInRecord record =
                    checkInManager.recordAttendeeCheckIn(
                            ticketId,
                            eventId,
                            gateId,
                            zoneId,
                            staffId,
                            checkInTime);

            // Build the successful check-in result
            putValue(
                    result,
                    "valid",
                    "true");

            putValue(
                    result,
                    "checkInStatus",
                    record.getRecordStatus());

            putValue(
                    result,
                    "recordId",
                    record.getRecordId());

            putValue(
                    result,
                    "ticketId",
                    record.getTicketId());

            putValue(
                    result,
                    "checkInTime",
                    record.getCheckInTime()
                            .toInstant(ZoneOffset.UTC)
                            .toString());

            return result;
        }
    }

    /*
     * logScanAttempt() and
     * evaluateSuspiciousActivity()
     *
     * are inherited from TicketCheckInProcess.
     *
     * Their central service integrations will be
     * completed after merging with teammates.
     */
}

