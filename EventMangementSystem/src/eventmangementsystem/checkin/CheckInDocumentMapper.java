package eventmangementsystem.checkin;

import eventmangementsystem.model.CheckInRecord;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.bson.Document;

/**
 * Converts attendance records and reconciliation decisions to and from their
 * MongoDB documents.
 *
 * Extracted from CheckInManager (Extract Class, Single Responsibility):
 * CheckInManager keeps the admission rules (duplicate prevention, event
 * index, offline finalisation and reconciliation decisions); the document
 * format lives here. The stored format is unchanged: ISO-8601 UTC strings
 * keep the full Java timestamp precision and every attendance document is
 * written with recordStatus CONFIRMED.
 */
final class CheckInDocumentMapper {

    private CheckInDocumentMapper() {
    }

    // ISO-8601 UTC strings preserve the complete Java timestamp precision.
    static String encodeTime(LocalDateTime time) {
        return time == null ? null : time.toInstant(ZoneOffset.UTC).toString();
    }

    static LocalDateTime decodeTime(String time) {
        return time == null ? null : LocalDateTime.ofInstant(Instant.parse(time), ZoneOffset.UTC);
    }

    static Document toDocument(CheckInRecord record) {
        return new Document("_id", record.getRecordId())
                .append("ticketId", record.getTicketId())
                .append("eventId", record.getEventId())
                .append("gateId", record.getGateId())
                .append("zoneId", record.getZoneId())
                .append("staffId", record.getStaffId())
                .append("checkInTime", encodeTime(record.getCheckInTime()))
                .append("reconciledAt", encodeTime(record.getReconciledAt()))
                .append("checkInMode", record.getCheckInMode())
                .append("recordStatus", "CONFIRMED");
    }

    static CheckInRecord fromDocument(Document doc) {
        if (doc == null) return null;
        if (!"CONFIRMED".equals(doc.getString("recordStatus"))) {
            throw new IllegalStateException("Unexpected non-confirmed attendance document");
        }
        return CheckInRecord.restoreConfirmed(doc.getString("_id"),
                doc.getString("ticketId"), doc.getString("eventId"),
                doc.getString("gateId"), doc.getString("zoneId"),
                doc.getString("staffId"), decodeTime(doc.getString("checkInTime")),
                doc.getString("checkInMode"), decodeTime(doc.getString("reconciledAt")));
    }

    static CheckInManager.ReconciliationDecision decisionFromDocument(Document doc) {
        return new CheckInManager.ReconciliationDecision(doc.getString("_id"), doc.getString("ticketId"),
                doc.getString("eventId"), doc.getString("gateId"), doc.getString("zoneId"),
                doc.getString("staffId"), decodeTime(doc.getString("checkInTime")),
                doc.getString("recordStatus"), doc.getString("rejectionReason"),
                decodeTime(doc.getString("reconciledAt")), doc.getString("scanFingerprint"));
    }
}
