package eventmangementsystem.checkin;

import eventmangementsystem.model.CheckInRecord;
import java.time.LocalDateTime;
import org.bson.Document;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * CheckInDocumentMapper was extracted from CheckInManager. The stored
 * document format must not change, otherwise existing attendance records
 * could no longer be read.
 */
public class CheckInDocumentMapperJUnitTest {

    @Test public void confirmedRecordSurvivesARoundTripWithFullPrecision() {
        LocalDateTime time = LocalDateTime.of(2026, 12, 12, 18, 30, 15, 123456789);
        CheckInRecord record = new CheckInRecord("REC-1", "TCK-1", "EVT-1", "G-1", "Z-1", "STF-1", time, "ONLINE");
        Document doc = CheckInDocumentMapper.toDocument(record);
        assertEquals("REC-1", doc.getString("_id"));
        assertEquals("CONFIRMED", doc.getString("recordStatus"));
        assertEquals("2026-12-12T18:30:15.123456789Z", doc.getString("checkInTime"));
        assertNull(doc.getString("reconciledAt"));
        CheckInRecord back = CheckInDocumentMapper.fromDocument(doc);
        assertEquals(time, back.getCheckInTime());
        assertEquals("TCK-1", back.getTicketId());
        assertEquals("G-1", back.getGateId());
        assertEquals("ONLINE", back.getCheckInMode());
    }

    @Test(expected = IllegalStateException.class)
    public void nonConfirmedDocumentsAreRejected() {
        CheckInDocumentMapper.fromDocument(new Document("_id", "X").append("recordStatus", "PROVISIONAL"));
    }

    @Test public void reconciliationDecisionIsReadBack() {
        Document doc = new Document("_id", "REC-2").append("ticketId", "TCK-2").append("eventId", "EVT-2")
                .append("gateId", "G").append("zoneId", "Z").append("staffId", "S")
                .append("checkInTime", "2026-12-01T10:00:00Z").append("recordStatus", "REJECTED")
                .append("rejectionReason", "DUPLICATE").append("reconciledAt", "2026-12-01T11:00:00Z")
                .append("scanFingerprint", "FP");
        CheckInManager.ReconciliationDecision d = CheckInDocumentMapper.decisionFromDocument(doc);
        assertEquals("REC-2", d.recordId());
        assertEquals("DUPLICATE", d.reason());
        assertEquals(LocalDateTime.of(2026, 12, 1, 11, 0), d.reconciledAt());
        assertNull(CheckInDocumentMapper.fromDocument(null));
    }
}
