/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.audit;

/**
 *
 * @author DELL
 */

import com.google.gson.Gson;
import eventmangementsystem.db.AuditLogRepository;
import eventmangementsystem.util.KeyValuePair;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class AuditLogService {
    private final String auditLogSource;
    private final int logRetentionDays;
    private final List<ArrayList<KeyValuePair<String, String>>> auditEntries;
    private final List<String> auditCategories;
    private final AuditLogRepository repository;

    // Existing constructor: independent in-memory tests.
    public AuditLogService(String auditLogSource, int logRetentionDays) {
        this(auditLogSource, logRetentionDays, null);
    }

    // Inject the repository on the RMI server to enable persistent mode.
    public AuditLogService(String auditLogSource, int logRetentionDays, AuditLogRepository repository) {
        if (auditLogSource == null || auditLogSource.isBlank()) {
            throw new IllegalArgumentException("Audit log source cannot be empty.");
        }
        if (logRetentionDays <= 0) throw new IllegalArgumentException("Retention period must be positive.");
        this.auditLogSource = auditLogSource;
        this.logRetentionDays = logRetentionDays;
        this.repository = repository;
        this.auditEntries = new ArrayList<>();
        this.auditCategories = new ArrayList<>(List.of("SECURITY", "AUTHENTICATION",
                "USER_MANAGEMENT", "CHECK_IN", "SUSPICIOUS_ACTIVITY", "EVENT_MANAGEMENT",
                "BOOKING", "PAYMENT", "SYSTEM", "INVESTIGATION"));
    }

    private List<ArrayList<KeyValuePair<String, String>>> entries() {
        return repository == null ? auditEntries : repository.findAll();
    }

    /**
     * Entries containing key = value. In persistent mode MongoDB filters them
     * (indexed) instead of every look-up loading the whole audit collection.
     */
    private List<ArrayList<KeyValuePair<String, String>>> entriesWith(String key, String value) {
        if (repository != null) return repository.findByField(key, value);
        List<ArrayList<KeyValuePair<String, String>>> result = new ArrayList<>();
        for (ArrayList<KeyValuePair<String, String>> entry : auditEntries) {
            if (value != null && value.equals(getValue(entry, key))) result.add(entry);
        }
        return result;
    }

    public synchronized void recordAuditEntry(String eventType, ArrayList<KeyValuePair<String, String>> data) {
        createAuditEntry(eventType, data);
    }

    public synchronized String recordScanOutcome(ArrayList<KeyValuePair<String, String>> scanDetails,
            ArrayList<KeyValuePair<String, String>> result) {
        ArrayList<KeyValuePair<String, String>> data = new ArrayList<>();
        copyInputData(scanDetails, data);
        copyInputData(result, data);
        if (getValue(data, "staffId") == null || getValue(data, "staffId").isBlank()) {
            throw new IllegalArgumentException("Staff ID is required.");
        }
        String scanId = UUID.randomUUID().toString();
        putValue(data, "scanId", scanId);
        putValue(data, "category", "CHECK_IN");
        createAuditEntry("SCAN_OUTCOME", data);
        return scanId;
    }

    public synchronized List<ArrayList<KeyValuePair<String, String>>> viewAuditLog(
            ArrayList<KeyValuePair<String, String>> filters) {
        List<ArrayList<KeyValuePair<String, String>>> results = new ArrayList<>();
        if (filters != null) {
            for (KeyValuePair<String, String> filter : filters) {
                if (filter == null || filter.getKey() == null || filter.getValue() == null)
                    throw new IllegalArgumentException("Invalid audit filter.");
            }
        }
        for (ArrayList<KeyValuePair<String, String>> entry : entries()) {
            boolean matches = true;
            if (filters != null) for (KeyValuePair<String, String> filter : filters) {
                if (!filter.getValue().equals(getValue(entry, filter.getKey()))) {
                    matches = false;
                    break;
                }
            }
            if (matches) results.add(copyEntry(entry));
        }
        return results;
    }

    public synchronized List<ArrayList<KeyValuePair<String, String>>> searchAuditLog(String query) {
        List<ArrayList<KeyValuePair<String, String>>> results = new ArrayList<>();
        if (query == null || query.isBlank()) return results;
        String searchTerm = query.toLowerCase(Locale.ROOT);
        for (ArrayList<KeyValuePair<String, String>> entry : entries()) {
            for (KeyValuePair<String, String> pair : entry) {
                if (pair.getValue() != null && pair.getValue().toLowerCase(Locale.ROOT).contains(searchTerm)) {
                    results.add(copyEntry(entry));
                    break;
                }
            }
        }
        return results;
    }

    public synchronized ArrayList<KeyValuePair<String, String>> getAuditEntry(String entryId) {
        return findEntry("entryId", entryId);
    }

    public synchronized List<ArrayList<KeyValuePair<String, String>>> getTicketScanHistory(String ticketId) {
        return filterScans("ticketId", ticketId);
    }

    public synchronized ArrayList<KeyValuePair<String, String>> getScanResult(String scanId) {
        List<ArrayList<KeyValuePair<String, String>>> results = filterScans("scanId", scanId);
        return results.isEmpty() ? new ArrayList<>() : results.get(0);
    }

    public synchronized ArrayList<KeyValuePair<String, String>> getLatestScanResult(String staffId) {
        List<ArrayList<KeyValuePair<String, String>>> results = filterScans("staffId", staffId);
        if (results.isEmpty()) return new ArrayList<>();
        ArrayList<KeyValuePair<String, String>> latest = results.get(0);
        for (ArrayList<KeyValuePair<String, String>> entry : results) {
            if (!Instant.parse(getValue(entry, "timestamp")).isBefore(Instant.parse(getValue(latest, "timestamp")))) {
                latest = entry;
            }
        }
        return latest;
    }

    public synchronized List<ArrayList<KeyValuePair<String, String>>> filterByCategory(String category) {
        return filterByField("category", category);
    }

    public synchronized List<ArrayList<KeyValuePair<String, String>>> filterByUser(String userId) {
        return filterByField("userId", userId);
    }

    public synchronized List<ArrayList<KeyValuePair<String, String>>> filterByDateRange(Instant start, Instant end) {
        if (start == null || end == null || start.isAfter(end)) throw new IllegalArgumentException("Invalid date range.");
        List<ArrayList<KeyValuePair<String, String>>> results = new ArrayList<>();
        for (ArrayList<KeyValuePair<String, String>> entry : entries()) {
            Instant timestamp = Instant.parse(getValue(entry, "timestamp"));
            if (!timestamp.isBefore(start) && !timestamp.isAfter(end)) results.add(copyEntry(entry));
        }
        return results;
    }

    public synchronized ArrayList<KeyValuePair<String, String>> getSuspiciousTicketAuditHistory(String ticketId) {
        ArrayList<KeyValuePair<String, String>> history = new ArrayList<>();
        if (ticketId == null || ticketId.isBlank()) return history;
        Gson gson = new Gson();
        for (ArrayList<KeyValuePair<String, String>> entry : entriesWith("ticketId", ticketId)) {
            boolean suspicious = "SUSPICIOUS_ACTIVITY".equals(getValue(entry, "category")) ||
                    "true".equalsIgnoreCase(getValue(entry, "suspicious"));
            if (ticketId.equals(getValue(entry, "ticketId")) && suspicious) {
                history.add(new KeyValuePair<>(getValue(entry, "entryId"), gson.toJson(entry)));
            }
        }
        return history;
    }

    public synchronized Boolean recordInvestigationFinding(String entryId, String finding) {
        return recordInvestigationFinding(entryId, finding, null);
    }

    // Same as above, also recording which administrator wrote the finding.
    public synchronized Boolean recordInvestigationFinding(String entryId, String finding,
            String investigatorId) {
        if (entryId == null || finding == null || finding.isBlank()) return false;
        ArrayList<KeyValuePair<String, String>> original = getAuditEntry(entryId);
        if (original.isEmpty()) return false;
        ArrayList<KeyValuePair<String, String>> data = new ArrayList<>();
        data.add(new KeyValuePair<>("category", "INVESTIGATION"));
        data.add(new KeyValuePair<>("relatedEntryId", entryId));
        data.add(new KeyValuePair<>("finding", finding.trim()));
        String ticketId = getValue(original, "ticketId");
        if (ticketId != null) data.add(new KeyValuePair<>("ticketId", ticketId));
        if (investigatorId != null && !investigatorId.isBlank())
            data.add(new KeyValuePair<>("investigatorId", investigatorId));
        createAuditEntry("INVESTIGATION_FINDING", data);
        return true;
    }

    public synchronized String exportAuditLog(String format) {
        return AuditLogExporter.export(entries(), format);
    }

    public synchronized int purgeExpiredEntries() {
        Instant cutoff = Instant.now().minus(logRetentionDays, ChronoUnit.DAYS);
        if (repository != null) return repository.purgeBefore(cutoff);
        int previousSize = auditEntries.size();
        auditEntries.removeIf(entry -> Instant.parse(getValue(entry, "timestamp")).isBefore(cutoff));
        return previousSize - auditEntries.size();
    }

    private String createAuditEntry(String eventType, ArrayList<KeyValuePair<String, String>> data) {
        if (eventType == null || eventType.isBlank()) throw new IllegalArgumentException("Event type cannot be empty.");
        ArrayList<KeyValuePair<String, String>> entry = new ArrayList<>();
        copyInputData(data, entry);
        String category = getValue(entry, "category");
        if (category == null) category = "SYSTEM";
        if (!auditCategories.contains(category)) throw new IllegalArgumentException("Invalid audit category.");
        String entryId = UUID.randomUUID().toString();
        putValue(entry, "entryId", entryId);
        putValue(entry, "eventType", eventType.trim());
        putValue(entry, "category", category);
        putValue(entry, "timestamp", Instant.now().toString());
        putValue(entry, "source", auditLogSource);
        if (repository == null) auditEntries.add(entry);
        else repository.insert(entry);
        return entryId;
    }

    private String getValue(ArrayList<KeyValuePair<String, String>> entry, String key) {
        for (KeyValuePair<String, String> pair : entry) if (key.equals(pair.getKey())) return pair.getValue();
        return null;
    }

    private void putValue(ArrayList<KeyValuePair<String, String>> entry, String key, String value) {
        for (KeyValuePair<String, String> pair : entry) if (key.equals(pair.getKey())) {
            pair.setValue(value);
            return;
        }
        entry.add(new KeyValuePair<>(key, value));
    }

    private void copyInputData(ArrayList<KeyValuePair<String, String>> source,
            ArrayList<KeyValuePair<String, String>> target) {
        if (source == null) return;
        for (KeyValuePair<String, String> pair : source) {
            if (pair == null || pair.getKey() == null || pair.getValue() == null)
                throw new IllegalArgumentException("Invalid audit data.");
            if (!isSensitiveField(pair.getKey())) putValue(target, pair.getKey(), pair.getValue());
        }
    }

    private boolean isSensitiveField(String key) {
        String normalized = key.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
        return normalized.contains("password") || normalized.contains("secret") || normalized.contains("token") ||
                normalized.contains("sessionid") || normalized.contains("cardnumber") || normalized.contains("cvv") ||
                normalized.contains("qrpayload") || normalized.contains("privatekey");
    }

    private ArrayList<KeyValuePair<String, String>> copyEntry(ArrayList<KeyValuePair<String, String>> entry) {
        ArrayList<KeyValuePair<String, String>> copy = new ArrayList<>();
        for (KeyValuePair<String, String> pair : entry) copy.add(new KeyValuePair<>(pair.getKey(), pair.getValue()));
        return copy;
    }

    private ArrayList<KeyValuePair<String, String>> findEntry(String key, String value) {
        for (ArrayList<KeyValuePair<String, String>> entry : entriesWith(key, value)) {
            if (value != null && value.equals(getValue(entry, key))) return copyEntry(entry);
        }
        return new ArrayList<>();
    }

    private List<ArrayList<KeyValuePair<String, String>>> filterByField(String key, String value) {
        List<ArrayList<KeyValuePair<String, String>>> result = new ArrayList<>();
        if (value == null) return result;
        for (ArrayList<KeyValuePair<String, String>> entry : entriesWith(key, value)) {
            if (value.equals(getValue(entry, key))) result.add(copyEntry(entry));
        }
        return result;
    }

    private List<ArrayList<KeyValuePair<String, String>>> filterScans(String key, String value) {
        List<ArrayList<KeyValuePair<String, String>>> result = new ArrayList<>();
        if (value == null) return result;
        for (ArrayList<KeyValuePair<String, String>> entry : entriesWith(key, value)) {
            if ("SCAN_OUTCOME".equals(getValue(entry, "eventType")) && value.equals(getValue(entry, key)))
                result.add(copyEntry(entry));
        }
        return result;
    }
}
