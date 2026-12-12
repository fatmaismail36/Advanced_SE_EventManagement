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

public class HighFrequencyScanHandler
        extends SuspiciousScanHandler {

    // Original UML attributes
    private final int scanFrequencyThreshold;
    private final int scanWindowMinutes;

    // Constructor with default configuration
    public HighFrequencyScanHandler(
            AuditLogService auditLogService) {

        this(auditLogService, 20, 1);
    }

    // Constructor with configurable threshold and window
    public HighFrequencyScanHandler(
            AuditLogService auditLogService,
            int scanFrequencyThreshold,
            int scanWindowMinutes) {

        super(auditLogService, "HIGH_FREQUENCY_SCAN");

        if (scanFrequencyThreshold <= 0) {

            throw new IllegalArgumentException(
                    "Scan frequency threshold must be positive.");
        }

        if (scanWindowMinutes <= 0) {

            throw new IllegalArgumentException(
                    "Scan window must be positive.");
        }

        this.scanFrequencyThreshold =
                scanFrequencyThreshold;

        this.scanWindowMinutes =
                scanWindowMinutes;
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

        String staffId =
                getValue(scanDetails, "staffId");

        String status =
                getValue(scanDetails, "status");

        // Investigate accepted and rejected scanning attempts
        if (staffId != null &&
                !staffId.isBlank() &&
                ("ACCEPTED".equalsIgnoreCase(status) ||
                 "REJECTED".equalsIgnoreCase(status))) {

            if (detectAbnormalScanFrequency(scanDetails)) {

                addFinding(
                        findings,
                        "Abnormal scanning frequency detected for staff "
                        + staffId
                        + ". Threshold reached: "
                        + scanFrequencyThreshold
                        + " scans within "
                        + scanWindowMinutes
                        + " minute(s).");
            }
        }

        // Continue the chain or return accumulated findings
        return forwardToNext(
                scanDetails, findings);
    }

    // 2. Detect abnormal scanning frequency
    private Boolean detectAbnormalScanFrequency(
            ArrayList<KeyValuePair<String, String>> scanDetails) {

        String staffId =
                getValue(scanDetails, "staffId");

        String eventId =
                getValue(scanDetails, "eventId");

        String currentScanId =
                getValue(scanDetails, "scanId");

        Instant currentScanTime =
                getScanTime(scanDetails);

        // Validate required scan information
        if (staffId == null || staffId.isBlank() ||
                eventId == null || eventId.isBlank() ||
                currentScanId == null ||
                currentScanId.isBlank() ||
                currentScanTime == null) {

            return false;
        }

        // Calculate the beginning of the time window
        Instant windowStart =
                currentScanTime.minusSeconds(
                        scanWindowMinutes * 60L);

        // Retrieve scan outcomes for this staff member
        ArrayList<KeyValuePair<String, String>>
                filters = new ArrayList<>();

        filters.add(new KeyValuePair<>(
                "eventType", "SCAN_OUTCOME"));

        filters.add(new KeyValuePair<>(
                "staffId", staffId));

        filters.add(new KeyValuePair<>(
                "eventId", eventId));

        List<ArrayList<KeyValuePair<String, String>>>
                scanHistory =
                auditLogService.viewAuditLog(filters);

        int scanCount = 0;

        boolean currentScanFound = false;

        ArrayList<String> countedScanIds =
                new ArrayList<>();

        // Examine historical scanning activity
        for (ArrayList<KeyValuePair<String, String>> scan
                : scanHistory) {

            String scanId =
                    getValue(scan, "scanId");

            String status =
                    getValue(scan, "status");

            // Ignore missing or previously counted scan IDs
            if (scanId == null ||
                    scanId.isBlank() ||
                    countedScanIds.contains(scanId)) {

                continue;
            }

            // Only count accepted and rejected scan outcomes
            if (!"ACCEPTED".equalsIgnoreCase(status) &&
                    !"REJECTED".equalsIgnoreCase(status)) {

                continue;
            }

            Instant scanTime =
                    getScanTime(scan);

            if (scanTime == null) {

                continue;
            }

            // Ignore scans outside the detection window
            if (scanTime.isBefore(windowStart) ||
                    scanTime.isAfter(currentScanTime)) {

                continue;
            }

            // Check that the current scan is already recorded
            if (currentScanId.equals(scanId)) {

                currentScanFound = true;
            }

            countedScanIds.add(scanId);

            scanCount++;

            // Stop once the threshold is reached
            // and the current scan has been confirmed
            if (currentScanFound &&
                    scanCount >= scanFrequencyThreshold) {

                return true;
            }
        }

        return false;
    }
}

