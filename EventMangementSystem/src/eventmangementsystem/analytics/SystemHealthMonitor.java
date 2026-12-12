/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.analytics;

/**
 *
 * @author DELL
 */


import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.db.DatabaseManager;
import eventmangementsystem.util.KeyValuePair;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.concurrent.TimeUnit;

public class SystemHealthMonitor {

    // Original UML attributes
    private final ArrayList<KeyValuePair<String, String>>
            serviceHealth = new ArrayList<>();

    private int alertThresholdMs;

    private final List<ArrayList<KeyValuePair<String, String>>>
            activeAlerts = new ArrayList<>();

    private final List<ArrayList<KeyValuePair<String, String>>>
            errorLog = new ArrayList<>();

    private final ArrayList<KeyValuePair<String, String>>
            performanceMetrics = new ArrayList<>();

    private final AuditLogService auditLogService;

    // Additional implementation attributes

    // Stores the availability check for each service
    private final ArrayList<KeyValuePair<String, BooleanSupplier>>
            serviceChecks = new ArrayList<>();

    // Stores audit records that could not be persisted
    private final List<KeyValuePair<String,
            ArrayList<KeyValuePair<String, String>>>>
            pendingAuditEntries = new ArrayList<>();

    private final Instant monitorStartedAt = Instant.now();

    // Constructor with default response-time threshold
    public SystemHealthMonitor(
            AuditLogService auditLogService) {

        this(auditLogService, 2000);
    }

    // Constructor with configurable threshold
    public SystemHealthMonitor(
            AuditLogService auditLogService,
            int alertThresholdMs) {

        if (auditLogService == null) {

            throw new IllegalArgumentException(
                    "AuditLogService is required.");
        }

        this.auditLogService = auditLogService;

        configureAlertThreshold(alertThresholdMs);

        // JVM availability
        registerService(
                "JVM",
                () -> Runtime.getRuntime().maxMemory() > 0);

        // Audit service availability
        registerService(
                "AUDIT_LOG_SERVICE",
                () -> auditLogService.viewAuditLog(null) != null);
    }

    // Constructor for actual application operation
    public SystemHealthMonitor(
            AuditLogService auditLogService,
            DatabaseManager databaseManager,
            int alertThresholdMs) {

        this(auditLogService, alertThresholdMs);

        if (databaseManager == null) {

            throw new IllegalArgumentException(
                    "DatabaseManager is required.");
        }

        registerService(
                "MONGODB_ATLAS",
                databaseManager::isSharedAvailable);

        registerService(
                "LOCAL_MONGODB",
                databaseManager::isLocalAvailable);
    }

    // Supporting operation: register a service health check
    public synchronized void registerService(
            String serviceName,
            BooleanSupplier healthCheck) {

        if (serviceName == null ||
                serviceName.isBlank() ||
                healthCheck == null) {

            throw new IllegalArgumentException(
                    "Valid service name and health check are required.");
        }

        String name = normalizeServiceName(serviceName);

        for (KeyValuePair<String, BooleanSupplier> pair
                : serviceChecks) {

            if (name.equals(pair.getKey())) {

                throw new IllegalArgumentException(
                        "Service is already registered.");
            }
        }

        serviceChecks.add(new KeyValuePair<>(
                name, healthCheck));

        putValue(serviceHealth, name, "UNKNOWN");
    }

    // 1. Monitor all registered services
    public synchronized
            ArrayList<KeyValuePair<String, String>>
            monitorSystemOperation() {

        for (KeyValuePair<String, BooleanSupplier> service
                : serviceChecks) {

            checkServiceHealth(service.getKey());
        }

        String overallStatus = "HEALTHY";

        for (KeyValuePair<String, String> service
                : serviceHealth) {

            if ("UNAVAILABLE".equals(service.getValue())) {

                overallStatus = "UNAVAILABLE";
                break;
            }

            if ("DEGRADED".equals(service.getValue()) ||
                    "UNKNOWN".equals(service.getValue())) {

                overallStatus = "DEGRADED";
            }
        }

        putValue(performanceMetrics,
                "overallStatus", overallStatus);

        putValue(performanceMetrics,
                "lastCheckedAt", Instant.now().toString());

        flushPendingAuditEntries();

        ArrayList<KeyValuePair<String, String>>
                result = copyData(serviceHealth);

        result.add(new KeyValuePair<>(
                "overallStatus", overallStatus));

        return result;
    }

    // 2. Check one registered service
    public synchronized String checkServiceHealth(
            String serviceName) {

        if (serviceName == null ||
                serviceName.isBlank()) {

            return "UNKNOWN";
        }

        String name = normalizeServiceName(serviceName);

        BooleanSupplier check = null;

        for (KeyValuePair<String, BooleanSupplier> pair
                : serviceChecks) {

            if (name.equals(pair.getKey())) {

                check = pair.getValue();
                break;
            }
        }

        if (check == null) {

            return "UNKNOWN";
        }

        long startTime = System.nanoTime();

        boolean available = false;

        String errorType = null;

        try {

            available = check.getAsBoolean();

        } catch (RuntimeException e) {

            errorType = e.getClass().getSimpleName();
        }

        long responseTimeMs =
                TimeUnit.NANOSECONDS.toMillis(
                        System.nanoTime() - startTime);

        String previousStatus =
                getValue(serviceHealth, name);

        String status;

        if (!available) {

            status = "UNAVAILABLE";

        } else if (responseTimeMs > alertThresholdMs) {

            status = "DEGRADED";

        } else {

            status = "HEALTHY";
        }

        putValue(serviceHealth, name, status);

        putValue(
                performanceMetrics,
                name + "_responseTimeMs",
                String.valueOf(responseTimeMs));

        if ("UNAVAILABLE".equals(status)) {

            // Record an error only when availability is lost
            if (!"UNAVAILABLE".equals(previousStatus)) {

                ArrayList<KeyValuePair<String, String>>
                        error = new ArrayList<>();

                error.add(new KeyValuePair<>(
                        "serviceName", name));

                error.add(new KeyValuePair<>(
                        "reason",
                        "Service availability check failed."));

                if (errorType != null) {

                    error.add(new KeyValuePair<>(
                            "errorType", errorType));
                }

                recordSystemError(error);
            }

            raiseHealthAlert(
                    name, "Service unavailable.");

        } else if ("DEGRADED".equals(status)) {

            raiseHealthAlert(
                    name,
                    "Response-time threshold exceeded.");
        }

        return status;
    }

    // 3. Retrieve current performance metrics
    public synchronized
            ArrayList<KeyValuePair<String, String>>
            getSystemMetrics() {

        Runtime runtime = Runtime.getRuntime();

        long usedMemory =
                runtime.totalMemory()
                - runtime.freeMemory();

        double usedMemoryMb =
                usedMemory / (1024.0 * 1024.0);

        double maxMemoryMb =
                runtime.maxMemory() / (1024.0 * 1024.0);

        long uptimeSeconds =
                Math.max(0,
                        java.time.Duration.between(
                                monitorStartedAt,
                                Instant.now())
                                .getSeconds());

        putValue(performanceMetrics,
                "monitorUptimeSeconds",
                String.valueOf(uptimeSeconds));

        putValue(performanceMetrics,
                "usedHeapMemoryMB",
                String.format(
                        Locale.ROOT, "%.2f", usedMemoryMb));

        putValue(performanceMetrics,
                "maxHeapMemoryMB",
                String.format(
                        Locale.ROOT, "%.2f", maxMemoryMb));

        putValue(performanceMetrics,
                "availableProcessors",
                String.valueOf(
                        runtime.availableProcessors()));

        putValue(performanceMetrics,
                "activeAlerts",
                String.valueOf(activeAlerts.size()));

        putValue(performanceMetrics,
                "pendingAuditEntries",
                String.valueOf(pendingAuditEntries.size()));

        putValue(performanceMetrics,
                "alertThresholdMs",
                String.valueOf(alertThresholdMs));

        return copyData(performanceMetrics);
    }

    // 4. Detect services that failed their latest check
    public synchronized List<String> detectSystemFailure() {

        List<String> failures = new ArrayList<>();

        for (KeyValuePair<String, String> service
                : serviceHealth) {

            if ("UNAVAILABLE".equals(service.getValue())) {

                failures.add(service.getKey());
            }
        }

        return failures;
    }

    // 5. Detect unusual operational conditions
    public synchronized List<String> detectUnusualConditions() {

        List<String> conditions = new ArrayList<>();

        for (KeyValuePair<String, String> service
                : serviceHealth) {

            if ("DEGRADED".equals(service.getValue())) {

                conditions.add(
                        service.getKey()
                        + ": Response-time threshold exceeded.");
            }
        }

        Runtime runtime = Runtime.getRuntime();

        long usedMemory =
                runtime.totalMemory()
                - runtime.freeMemory();

        double memoryUsagePercentage =
                usedMemory * 100.0 / runtime.maxMemory();

        if (memoryUsagePercentage >= 90.0) {

            conditions.add(
                    "JVM heap memory usage is at least 90%.");

            raiseHealthAlert(
                    "JVM", "High heap memory usage.");
        }

        if (!pendingAuditEntries.isEmpty()) {

            conditions.add(
                    "Audit records are awaiting persistence.");
        }

        return conditions;
    }

    // 6. Record a system error
    public synchronized void recordSystemError(
            ArrayList<KeyValuePair<String, String>>
                    errorDetails) {

        if (errorDetails == null ||
                errorDetails.isEmpty()) {

            throw new IllegalArgumentException(
                    "Error details are required.");
        }

        String serviceName =
                getValue(errorDetails, "serviceName");

        String reason =
                getValue(errorDetails, "reason");

        if (serviceName == null ||
                serviceName.isBlank() ||
                reason == null ||
                reason.isBlank()) {

            throw new IllegalArgumentException(
                    "Service name and error reason are required.");
        }

        // Copy only approved operational fields
        ArrayList<KeyValuePair<String, String>>
                error = new ArrayList<>();

        error.add(new KeyValuePair<>(
                "errorId", UUID.randomUUID().toString()));

        error.add(new KeyValuePair<>(
                "serviceName",
                normalizeServiceName(serviceName)));

        error.add(new KeyValuePair<>(
                "reason", reason.trim()));

        error.add(new KeyValuePair<>(
                "category", "SYSTEM"));

        error.add(new KeyValuePair<>(
                "occurredAt", Instant.now().toString()));

        String errorType =
                getValue(errorDetails, "errorType");

        if (errorType != null) {

            error.add(new KeyValuePair<>(
                    "errorType", errorType));
        }

        errorLog.add(copyData(error));

        persistAudit("SYSTEM_ERROR", error);
    }

    // 7. Retrieve persistent and pending system errors
    public synchronized
            List<ArrayList<KeyValuePair<String, String>>>
            getErrorLog() {

        ArrayList<KeyValuePair<String, String>>
                filters = new ArrayList<>();

        filters.add(new KeyValuePair<>(
                "eventType", "SYSTEM_ERROR"));

        filters.add(new KeyValuePair<>(
                "category", "SYSTEM"));

        try {

            var storedErrors =
                    auditLogService.viewAuditLog(filters);

            // Merge stored records without duplicating error IDs
            for (var storedError : storedErrors) {

                String errorId =
                        getValue(storedError, "errorId");

                boolean exists = false;

                for (var localError : errorLog) {

                    if (errorId != null &&
                            errorId.equals(
                                    getValue(localError, "errorId"))) {

                        exists = true;
                        break;
                    }
                }

                if (!exists) {

                    errorLog.add(copyData(storedError));
                }
            }

        } catch (RuntimeException e) {

            // Retain locally available errors during database failure
        }

        return copyRecords(errorLog);
    }

    // 8. Raise a system health alert
    public synchronized Boolean raiseHealthAlert(
            String serviceName,
            String reason) {

        if (serviceName == null ||
                serviceName.isBlank() ||
                reason == null ||
                reason.isBlank()) {

            return false;
        }

        String name = normalizeServiceName(serviceName);

        String alertReason = reason.trim();

        // Prevent duplicate active alerts
        for (var existing : activeAlerts) {

            if (name.equals(
                    getValue(existing, "serviceName")) &&
                    alertReason.equals(
                            getValue(existing, "reason"))) {

                return false;
            }
        }

        ArrayList<KeyValuePair<String, String>>
                alert = new ArrayList<>();

        alert.add(new KeyValuePair<>(
                "alertId", UUID.randomUUID().toString()));

        alert.add(new KeyValuePair<>(
                "serviceName", name));

        alert.add(new KeyValuePair<>(
                "reason", alertReason));

        alert.add(new KeyValuePair<>(
                "status", "ACTIVE"));

        alert.add(new KeyValuePair<>(
                "category", "SYSTEM"));

        alert.add(new KeyValuePair<>(
                "occurredAt", Instant.now().toString()));

        activeAlerts.add(copyData(alert));

        persistAudit("HEALTH_ALERT_RAISED", alert);

        return true;
    }

    // 9. Retrieve currently active health alerts
    public synchronized
            List<ArrayList<KeyValuePair<String, String>>>
            getActiveAlerts() {

        return copyRecords(activeAlerts);
    }

    // 10. Resolve an active alert
    public synchronized Boolean resolveAlert(
            String alertId) {

        if (alertId == null || alertId.isBlank()) {

            return false;
        }

        for (int i = 0; i < activeAlerts.size(); i++) {

            var alert = activeAlerts.get(i);

            if (alertId.equals(
                    getValue(alert, "alertId"))) {

                var resolved = copyData(alert);

                putValue(
                        resolved, "status", "RESOLVED");

                putValue(
                        resolved,
                        "resolvedAt",
                        Instant.now().toString());

                activeAlerts.remove(i);

                persistAudit(
                        "HEALTH_ALERT_RESOLVED",
                        resolved);

                return true;
            }
        }

        return false;
    }

    // 11. Configure the response-time threshold
    public synchronized void configureAlertThreshold(
            int thresholdMs) {

        if (thresholdMs <= 0) {

            throw new IllegalArgumentException(
                    "Alert threshold must be positive.");
        }

        this.alertThresholdMs = thresholdMs;
    }

    // Supporting method: restore unresolved alerts after restart
    public synchronized void restoreActiveAlerts() {

        var filters =
                new ArrayList<KeyValuePair<String, String>>();

        filters.add(new KeyValuePair<>(
                "category", "SYSTEM"));

        var records =
                auditLogService.viewAuditLog(filters);

        var restored =
                new ArrayList<
                        ArrayList<KeyValuePair<String, String>>>();

        var resolvedIds = new ArrayList<String>();

        // Identify resolved alerts
        for (var record : records) {

            if ("HEALTH_ALERT_RESOLVED".equals(
                    getValue(record, "eventType"))) {

                String id = getValue(record, "alertId");

                if (id != null) {

                    resolvedIds.add(id);
                }
            }
        }

        // Restore alerts that have not been resolved
        for (var record : records) {

            if ("HEALTH_ALERT_RAISED".equals(
                    getValue(record, "eventType"))) {

                String id = getValue(record, "alertId");

                if (id != null &&
                        !resolvedIds.contains(id)) {

                    boolean exists = restored.stream()
                            .anyMatch(alert -> id.equals(
                                    getValue(alert, "alertId")));

                    if (!exists) {

                        restored.add(copyData(record));
                    }
                }
            }
        }

        // Preserve alerts raised locally during database outages
        for (var localAlert : activeAlerts) {

            String id = getValue(localAlert, "alertId");

            boolean exists = restored.stream()
                    .anyMatch(alert -> id.equals(
                            getValue(alert, "alertId")));

            if (!exists && !resolvedIds.contains(id)) {

                restored.add(copyData(localAlert));
            }
        }

        // Prevent locally resolved but not yet persisted
        // alerts from being restored
        for (var pending : pendingAuditEntries) {

            if ("HEALTH_ALERT_RESOLVED".equals(
                    pending.getKey())) {

                String id =
                        getValue(pending.getValue(), "alertId");

                restored.removeIf(alert -> id.equals(
                        getValue(alert, "alertId")));
            }
        }

        activeAlerts.clear();

        activeAlerts.addAll(restored);
    }

    // Supporting method: persist an operational audit record
    private void persistAudit(
            String eventType,
            ArrayList<KeyValuePair<String, String>> data) {

        try {

            auditLogService.recordAuditEntry(
                    eventType, data);

        } catch (RuntimeException e) {

            pendingAuditEntries.add(
                    new KeyValuePair<>(
                            eventType, copyData(data)));
        }
    }

    // Supporting method: retry failed audit writes
    public synchronized int flushPendingAuditEntries() {

        int persistedCount = 0;

        while (!pendingAuditEntries.isEmpty()) {

            var pending = pendingAuditEntries.get(0);

            try {

                auditLogService.recordAuditEntry(
                        pending.getKey(),
                        pending.getValue());

                pendingAuditEntries.remove(0);

                persistedCount++;

            } catch (RuntimeException e) {

                // Preserve pending entries for another attempt
                break;
            }
        }

        return persistedCount;
    }

    // Supporting method: normalize service identifiers
    private String normalizeServiceName(String serviceName) {

        return serviceName.trim()
                .toUpperCase(Locale.ROOT);
    }

    // Supporting method: retrieve a key-value field
    private String getValue(
            ArrayList<KeyValuePair<String, String>> data,
            String key) {

        if (data == null || key == null) {

            return null;
        }

        for (var pair : data) {

            if (pair != null &&
                    key.equals(pair.getKey())) {

                return pair.getValue();
            }
        }

        return null;
    }

    // Supporting method: insert or update a key-value field
    private void putValue(
            ArrayList<KeyValuePair<String, String>> data,
            String key,
            String value) {

        for (var pair : data) {

            if (key.equals(pair.getKey())) {

                pair.setValue(value);
                return;
            }
        }

        data.add(new KeyValuePair<>(key, value));
    }

    // Supporting method: defensive copy
    private ArrayList<KeyValuePair<String, String>>
            copyData(
            ArrayList<KeyValuePair<String, String>> data) {

        var copy =
                new ArrayList<KeyValuePair<String, String>>();

        for (var pair : data) {

            copy.add(new KeyValuePair<>(
                    pair.getKey(), pair.getValue()));
        }

        return copy;
    }

    // Supporting method: copy a collection of records
    private List<ArrayList<KeyValuePair<String, String>>>
            copyRecords(
            List<ArrayList<KeyValuePair<String, String>>>
                    records) {

        var copy =
                new ArrayList<
                        ArrayList<KeyValuePair<String, String>>>();

        for (var record : records) {

            copy.add(copyData(record));
        }

        return copy;
    }
}
