/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.checkin;

/**
 *
 * @author zeina
 */

import eventmangementsystem.model.CheckInRecord;
import eventmangementsystem.util.KeyValuePair;

import eventmangementsystem.rmi.dto.CachedTicketDTO;
import eventmangementsystem.rmi.dto.CachedStaffAssignmentDTO;
import eventmangementsystem.rmi.dto.ValidationCacheDTO;
import eventmangementsystem.rmi.dto.OfflineCheckInRecordDTO;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;

public class OfflineCheckInProcess
        extends TicketCheckInProcess {

    private final OfflineSyncManager offlineSyncManager;

    public OfflineCheckInProcess(
            TicketValidator ticketValidator,
            ZonePermissionValidator zonePermissionValidator,
            OfflineSyncManager offlineSyncManager) {

        super(
                ticketValidator,
                zonePermissionValidator);

        this.offlineSyncManager =
                Objects.requireNonNull(
                        offlineSyncManager,
                        "OfflineSyncManager is required");
    }

    // Retrieve a fresh validation cache for the scan
    private ValidationCacheDTO getCacheForScan(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        String eventId =
                getValue(scanDetails, "eventId");

        String staffId =
                getValue(scanDetails, "staffId");

        String sessionId =
                getValue(scanDetails, "sessionId");

        if (!offlineSyncManager.matchesSynchronizationContext(
                sessionId, staffId)) {

            return null;
        }

        Instant scanTime = Instant.parse(
                getValue(scanDetails, "scanTime"));

        // Reject future scan timestamps
        if (scanTime.isAfter(Instant.now())) {

            return null;
        }

        synchronized (offlineSyncManager) {

            // Check freshness at the original scan time
            if (!offlineSyncManager.isCacheFresh(
                    eventId, scanTime)) {

                return null;
            }

            // Also require the cache to remain fresh now
            ValidationCacheDTO cache =
                    offlineSyncManager.getValidationCache(
                            eventId);

            if (cache == null
                    || !staffId.equals(cache.getStaffId())) {

                return null;
            }

            return cache;
        }
    }

    // Ensure every validation step uses the same
    // cache generation
    private ValidationCacheDTO getMatchingCache(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        ValidationCacheDTO cache =
                getCacheForScan(scanDetails);

        if (cache == null) {

            return null;
        }

        String originalGeneration =
                getValue(
                        scanDetails,
                        "cacheGeneratedAt");

        if (!cache.getGeneratedAt().toString()
                .equals(originalGeneration)) {

            return null;
        }

        return cache;
    }

    // Step 2: Verify staff access using cached assignments
    @Override
    protected boolean verifyStaffAccess(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        String staffId =
                getValue(scanDetails, "staffId");

        String gateId =
                getValue(scanDetails, "gateId");

        String sessionId =
                getValue(scanDetails, "sessionId");

        if (!isValidValue(staffId)
                || !isValidValue(gateId)
                || !isValidValue(sessionId)) {

            return false;
        }

        ValidationCacheDTO cache =
                getCacheForScan(scanDetails);

        if (cache == null) {

            return false;
        }

        Instant scanTime = Instant.parse(
                getValue(scanDetails, "scanTime"));

        ArrayList<CachedStaffAssignmentDTO> assignments =
                cache.getStaffAssignments();

        if (assignments == null
                || assignments.isEmpty()) {

            return false;
        }

        for (CachedStaffAssignmentDTO assignment
                : assignments) {

            if (assignment == null) {

                continue;
            }

            Instant shiftStart =
                    assignment.getShiftStart();

            Instant shiftEnd =
                    assignment.getShiftEnd();

            if (shiftStart == null
                    || shiftEnd == null
                    || !shiftEnd.isAfter(shiftStart)) {

                continue;
            }

            // Require an explicit matching gate
            if (!gateId.equals(assignment.getGateId())) {

                continue;
            }

            // Shift start is inclusive
            // Shift end is exclusive
            boolean withinShift =
                    !scanTime.isBefore(shiftStart)
                    && scanTime.isBefore(shiftEnd);

            if (withinShift) {

                // Preserve the trusted cache version
                putValue(
                        scanDetails,
                        "cacheGeneratedAt",
                        cache.getGeneratedAt().toString());

                return true;
            }
        }

        return false;
    }

    // Step 3: Validate ticket using cached information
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

        Instant scanTime = Instant.parse(
                getValue(scanDetails, "scanTime"));

        // Verify basic QR payload format
        if (!ticketValidator.verifyQRPayloadFormat(
                qrPayload)) {

            rejectScan(
                    result,
                    "INVALID_QR_PAYLOAD");

            return result;
        }

        // Retrieve the same trusted cache
        ValidationCacheDTO cache =
                getMatchingCache(scanDetails);

        if (cache == null) {

            rejectScan(
                    result,
                    "CACHE_UNAVAILABLE_OR_CHANGED");

            return result;
        }

        // Extract ticket ID from signed QR payload
        String ticketId =
                ticketValidator.extractTicketId(qrPayload);

        if (!isValidValue(ticketId)) {

            rejectScan(
                    result,
                    "INVALID_QR_STRUCTURE");

            return result;
        }

        // Authenticity: tickets are signed by TicketIssuer with a
        // server-only secret (HMAC), which a device must not hold.
        // The payload is instead matched against the SHA-256 hash of
        // the issued payload in the cache downloaded over the
        // authenticated RMI session (QR_PAYLOAD_HASH_MISMATCH below).

        putValue(
                result,
                "ticketId",
                ticketId);

        // Search for the ticket in the event-specific cache
        CachedTicketDTO cachedTicket = null;

        for (CachedTicketDTO ticket
                : cache.getTicketRecords()) {

            if (ticket != null
                    && ticketId.equals(ticket.getTicketId())) {

                // Reject ambiguous cached ticket information
                if (cachedTicket != null) {

                    rejectScan(
                            result,
                            "DUPLICATE_CACHED_TICKET");

                    return result;
                }

                cachedTicket = ticket;
            }
        }

        if (cachedTicket == null) {

            rejectScan(
                    result,
                    "TICKET_NOT_FOUND_IN_CACHE");

            return result;
        }

        // Compare scanned QR against trusted cached hash
        if (!ticketValidator.verifyCachedQRPayload(
                qrPayload,
                cachedTicket.getQrPayloadHash())) {

            rejectScan(
                    result,
                    "QR_PAYLOAD_HASH_MISMATCH");

            return result;
        }

        // Verify ticket status
        // ACTIVE is a temporary status convention
        if (!"ACTIVE".equalsIgnoreCase(
                cachedTicket.getTicketStatus())) {

            rejectScan(
                    result,
                    "TICKET_NOT_ACTIVE");

            return result;
        }

        // Verify booking confirmation and payment
        if (!Boolean.TRUE.equals(
                cachedTicket.isBookingConfirmedAndPaid())) {

            rejectScan(
                    result,
                    "BOOKING_NOT_CONFIRMED_AND_PAID");

            return result;
        }

        // Verify ticket validity period
        Instant validFrom =
                cachedTicket.getValidFrom();

        Instant validUntil =
                cachedTicket.getValidUntil();

        if (validFrom == null
                || validUntil == null
                || !validUntil.isAfter(validFrom)) {

            rejectScan(
                    result,
                    "INVALID_TICKET_VALIDITY_PERIOD");

            return result;
        }

        if (scanTime.isBefore(validFrom)
                || !scanTime.isBefore(validUntil)) {

            rejectScan(
                    result,
                    "TICKET_OUTSIDE_VALIDITY_PERIOD");

            return result;
        }

        // Reject tickets already confirmed as checked in
        // Also reject missing checked-in information
        if (!Boolean.FALSE.equals(
                cachedTicket.isCheckedIn())) {

            rejectScan(
                    result,
                    "TICKET_ALREADY_CHECKED_IN_OR_UNKNOWN");

            return result;
        }

        // Detect pending or confirmed local admissions
        if (offlineSyncManager.hasLocalCheckIn(
                eventId, ticketId)) {

            rejectScan(
                    result,
                    "DUPLICATE_OFFLINE_CHECK_IN");

            return result;
        }

        String ticketTypeId =
                cachedTicket.getTicketTypeId();

        if (!isValidValue(ticketTypeId)) {

            rejectScan(
                    result,
                    "MISSING_TICKET_TYPE");

            return result;
        }

        // All independent cached ticket checks passed
        putValue(
                result,
                "valid",
                "true");

        putValue(
                result,
                "ticketId",
                ticketId);

        putValue(
                result,
                "ticketTypeId",
                ticketTypeId);

        return result;
    }

    // Step 4: Validate cached zone permissions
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
                || !isValidValue(eventId)
                || (zoneId != null && zoneId.isBlank())) {

            return false;
        }

        Instant scanTime = Instant.parse(
                getValue(scanDetails, "scanTime"));

        ValidationCacheDTO cache =
                getMatchingCache(scanDetails);

        if (cache == null) {

            return false;
        }

        // No zone given: general admission, allowed only when the
        // cached event grants no zones (same rule as the server)
        if (zoneId == null) {

            return eventId.equals(cache.getEventId())
                    && cache.getZonePermissions() != null
                    && cache.getZonePermissions().isEmpty();
        }

        return zonePermissionValidator
                .validateOfflineZoneEntry(
                        ticketTypeId,
                        eventId,
                        zoneId,
                        cache.getEventId(),
                        cache.getGeneratedAt(),
                        cache.getExpiresAt(),
                        scanTime,
                        cache.getZonePermissions());
    }

    // Step 5: Create and queue a provisional check-in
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

        String qrPayload =
                getValue(scanDetails, "qrPayload");

        Instant scanTime = Instant.parse(
                getValue(scanDetails, "scanTime"));

        copyField(
                scanDetails,
                result,
                "requestId");

        copyField(
                scanDetails,
                result,
                "ticketId");

        // Retrieve the original device sequence
        String sequenceValue =
                getValue(scanDetails, "deviceSequence");

        int deviceSequence;

        try {

            deviceSequence =
                    Integer.parseInt(sequenceValue);

            if (deviceSequence <= 0) {

                rejectScan(
                        result,
                        "INVALID_DEVICE_SEQUENCE");

                return result;
            }

        } catch (NumberFormatException e) {

            rejectScan(
                    result,
                    "INVALID_DEVICE_SEQUENCE");

            return result;
        }

        /*
         * Keep duplicate checking, cache-version checking
         * and queue insertion atomic within the same
         * OfflineSyncManager instance.
         */
        synchronized (offlineSyncManager) {

            ValidationCacheDTO cache =
                    getMatchingCache(scanDetails);

            if (cache == null) {

                rejectScan(
                        result,
                        "CACHE_UNAVAILABLE_OR_CHANGED");

                return result;
            }

            if (offlineSyncManager.hasLocalCheckIn(
                    eventId, ticketId)) {

                rejectScan(
                        result,
                        "DUPLICATE_OFFLINE_CHECK_IN");

                return result;
            }

            String recordId =
                    UUID.randomUUID().toString();

            LocalDateTime originalCheckInTime =
                    LocalDateTime.ofInstant(
                            scanTime,
                            ZoneOffset.UTC);

            // Create the provisional domain record
            CheckInRecord record =
                    new CheckInRecord(
                            recordId,
                            ticketId,
                            eventId,
                            gateId,
                            zoneId,
                            staffId,
                            originalCheckInTime,
                            "OFFLINE");

            // Preserve original scan metadata
            OfflineCheckInRecordDTO scanRecord =
                    new OfflineCheckInRecordDTO();

            scanRecord.setRecordId(recordId);

            scanRecord.setQrPayload(qrPayload);

            scanRecord.setTicketId(ticketId);

            scanRecord.setGateId(gateId);

            scanRecord.setZoneId(zoneId);

            scanRecord.setStaffId(staffId);

            scanRecord.setScanTime(scanTime);

            scanRecord.setDeviceSequence(
                    deviceSequence);

            scanRecord.setOfflineOutcome(
                    "PROVISIONAL");

            scanRecord.setRejectionReason(null);

            // Queue both representations together
            String queuedRecordId =
                    offlineSyncManager.queueOfflineCheckIn(
                            record, scanRecord);

            // Build the provisional check-in result
            putValue(
                    result,
                    "valid",
                    "true");

            putValue(
                    result,
                    "checkInStatus",
                    "PROVISIONAL");

            putValue(
                    result,
                    "recordId",
                    queuedRecordId);

            putValue(
                    result,
                    "ticketId",
                    ticketId);

            putValue(
                    result,
                    "checkInTime",
                    scanTime.toString());

            return result;
        }
    }

    // Step 6: Queue a local audit entry
    @Override
    protected void logScanAttempt(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        ArrayList<KeyValuePair<String, String>> auditEntry =
                new ArrayList<>();

        // Copy only the fields required for auditing
        copyField(scanDetails, auditEntry, "requestId");

        copyField(scanDetails, auditEntry, "recordId");

        copyField(scanDetails, auditEntry, "ticketId");

        copyField(scanDetails, auditEntry, "eventId");

        copyField(scanDetails, auditEntry, "gateId");

        copyField(scanDetails, auditEntry, "zoneId");

        copyField(scanDetails, auditEntry, "staffId");

        copyField(scanDetails, auditEntry, "scanTime");

        copyField(scanDetails, auditEntry, "checkInStatus");

        copyField(scanDetails, auditEntry, "rejectionReason");

        putValue(
                auditEntry,
                "checkInMode",
                "OFFLINE");

        putValue(
                auditEntry,
                "loggedAt",
                Instant.now().toString());

        // Do not copy session credentials or raw QR payload
        offlineSyncManager.queueAuditEntry(auditEntry);
    }

    // Step 7: Preliminary local suspicious activity checks
    @Override
    protected boolean evaluateSuspiciousActivity(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        String rejectionReason =
                getValue(scanDetails, "rejectionReason");

        // Detect suspicious rejection outcomes
        if ("INVALID_TICKET_SIGNATURE".equals(
                    rejectionReason)

                || "QR_PAYLOAD_HASH_MISMATCH".equals(
                    rejectionReason)

                || "DUPLICATE_OFFLINE_CHECK_IN".equals(
                    rejectionReason)

                || "TICKET_ALREADY_CHECKED_IN_OR_UNKNOWN".equals(
                    rejectionReason)) {

            return true;
        }

        String ticketId =
                getValue(scanDetails, "ticketId");

        String eventId =
                getValue(scanDetails, "eventId");

        String currentRecordId =
                getValue(scanDetails, "recordId");

        if (!isValidValue(ticketId)
                || !isValidValue(eventId)) {

            return false;
        }

        // Inspect local pending scan history
        for (CheckInRecord record
                : offlineSyncManager.getPendingOfflineScans()) {

            // Do not flag the newly queued scan itself
            if (Objects.equals(
                    currentRecordId,
                    record.getRecordId())) {

                continue;
            }

            if (eventId.equals(record.getEventId())
                    && ticketId.equals(record.getTicketId())) {

                return true;
            }
        }

        // No suspicious activity detected by local rules
        return false;
    }
}

