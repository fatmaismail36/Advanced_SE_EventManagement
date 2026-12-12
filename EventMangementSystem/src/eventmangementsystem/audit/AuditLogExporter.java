package eventmangementsystem.audit;

import com.google.gson.Gson;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.List;

/**
 * Formats audit entries for export (JSON or CSV).
 *
 * Extracted from AuditLogService (Extract Class, Single Responsibility):
 * AuditLogService records, queries and retains the authoritative audit
 * trail; this class only turns a list of entries into an export document.
 * The CSV output keeps its spreadsheet-formula protection (a value starting
 * with = + - @ or a control character is prefixed with an apostrophe).
 */
final class AuditLogExporter {

    private AuditLogExporter() {
    }

    static String export(List<ArrayList<KeyValuePair<String, String>>> entries, String format) {
        if ("JSON".equalsIgnoreCase(format)) {
            return new Gson().toJson(entries);
        }
        if ("CSV".equalsIgnoreCase(format)) {
            StringBuilder csv = new StringBuilder("entryId,key,value\n");
            for (ArrayList<KeyValuePair<String, String>> entry : entries) {
                String entryId = KeyValuePair.valueOf(entry, "entryId");
                for (KeyValuePair<String, String> pair : entry) {
                    csv.append(escapeCsv(entryId)).append(',').append(escapeCsv(pair.getKey()))
                            .append(',').append(escapeCsv(pair.getValue())).append('\n');
                }
            }
            return csv.toString();
        }
        throw new IllegalArgumentException("Unsupported export format.");
    }

    static String escapeCsv(String value) {
        if (value == null) return "\"\"";
        if (!value.isEmpty() && "=+-@\t\r\n".indexOf(value.charAt(0)) >= 0) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
