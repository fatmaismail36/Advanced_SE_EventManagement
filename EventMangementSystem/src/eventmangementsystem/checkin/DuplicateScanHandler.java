/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.checkin;

/**
 *
 * @author DELL
 */

import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.List;

import java.time.Instant;
import java.time.Duration;


public class DuplicateScanHandler
        extends SuspiciousScanHandler {

    // Original UML attribute
    private final int duplicateScanWindowMinutes;

    // Constructor with default detection window
    public DuplicateScanHandler(
            AuditLogService auditLogService) {

        this(auditLogService, 5);
    }

    // Constructor with configurable detection window
    public DuplicateScanHandler(
            AuditLogService auditLogService,
            int duplicateScanWindowMinutes) {

        super(auditLogService, "DUPLICATE_SCAN");

        if (duplicateScanWindowMinutes <= 0) {

            throw new IllegalArgumentException(
                    "Duplicate scan window must be positive.");
        }

        this.duplicateScanWindowMinutes =
                duplicateScanWindowMinutes;
    }

    // 1. Process the current scan
    @Override
    public List<ArrayList<KeyValuePair<String, String>>>
            handle(
            ArrayList<KeyValuePair<String, String>> scanDetails,
            List<ArrayList<KeyValuePair<String, String>>> findings) {

        if (scanDetails == null || findings == null) {

            throw new IllegalArgumentException(
                    "Scan details and findings are required.");
        }

        String ticketId =
                getValue(scanDetails, "ticketId");

        String status =
                getValue(scanDetails, "status");

        // Investigate valid scanning outcomes
        if (ticketId != null &&
                !ticketId.isBlank() &&
                ("ACCEPTED".equalsIgnoreCase(status) ||
                 "REJECTED".equalsIgnoreCase(status))) {

            if (detectDuplicateScanPattern(scanDetails)) {

                addFinding(
                        findings,
                        "Repeated use of previously accepted ticket "
                        + ticketId
                        + " detected within "
                        + duplicateScanWindowMinutes
                        + " minute(s).");
            }
        }

        // Always continue to the next handler
        return forwardToNext(
                scanDetails, findings);
    }

    // 2. Detect duplicate ticket scanning
    private Boolean detectDuplicateScanPattern(
            ArrayList<KeyValuePair<String, String>> scanDetails) {

        String ticketId =
                getValue(scanDetails, "ticketId");

        String currentScanId =
                getValue(scanDetails, "scanId");

        String currentEventId =
                getValue(scanDetails, "eventId");

        Instant currentScanTime =
                getScanTime(scanDetails);

        // Required information must be available
        if (ticketId == null ||
                currentScanId == null ||
                currentScanId.isBlank() ||
                currentEventId == null ||
                currentEventId.isBlank() ||
                currentScanTime == null) {

            return false;
        }

        // Retrieve scan history for this ticket
        List<ArrayList<KeyValuePair<String, String>>>
                scanHistory =
                auditLogService.getTicketScanHistory(
                        ticketId);

        // Convert the configured window to a Duration
        Duration detectionWindow =
                Duration.ofMinutes(
                        duplicateScanWindowMinutes);

        for (ArrayList<KeyValuePair<String, String>> previousScan
                : scanHistory) {

            String previousScanId =
                    getValue(previousScan, "scanId");

            String previousEventId =
                    getValue(previousScan, "eventId");

            String previousStatus =
                    getValue(previousScan, "status");

            // Exclude missing IDs and the current scan
            if (previousScanId == null ||
                    previousScanId.isBlank() ||
                    currentScanId.equals(previousScanId)) {

                continue;
            }

            // Only compare scans from the same event
            if (!currentEventId.equals(previousEventId)) {

                continue;
            }

            // The previous scan must have been accepted
            if (!"ACCEPTED".equalsIgnoreCase(
                    previousStatus)) {

                continue;
            }

            Instant previousScanTime =
                    getScanTime(previousScan);

            if (previousScanTime == null) {

                continue;
            }

            // Ignore scans occurring after the current scan
            if (previousScanTime.isAfter(
                    currentScanTime)) {

                continue;
            }

            // Calculate elapsed time between the scans
            Duration elapsedTime =
                    Duration.between(
                            previousScanTime,
                            currentScanTime);

            // Check whether the scan is within the window
            if (elapsedTime.compareTo(
                    detectionWindow) <= 0) {

                return true;
            }
        }

        return false;
    }

    // Supporting method: retrieve the scan timestamp
   
}
