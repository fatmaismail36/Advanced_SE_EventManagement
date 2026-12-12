package eventmangementsystem.tests;

import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.checkin.*;
import eventmangementsystem.util.KeyValuePair;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;
import static eventmangementsystem.tests.TestData.*;

/** Controlled template hooks; real template, audit service and detection chain. */
public class CheckInChainJUnitTest {
    private AuditLogService audit;
    private SuspiciousActivityDetector detector;
    private ControlledProcess process;
    private final Instant start = Instant.parse("2026-12-12T10:00:00Z");

    @Before public void setUp() {
        audit = new AuditLogService("JUnit", 90);
        detector = new SuspiciousActivityDetector(audit);
        process = new ControlledProcess();
        process.connectAuditServices(audit, detector);
    }
    @After public void tearDown() { process = null; detector = null; audit = null; }

    private ArrayList<KeyValuePair<String,String>> scan(int second) {
        return process.executeCheckIn(pairs("requestId", "REQ-"+second,
            "qrPayload", "controlled-test-payload", "eventId", "EV-TEST",
            "gateId", "G1", "staffId", "STAFF-TEST", "scanTime", start.plusSeconds(second).toString()));
    }
    private List<ArrayList<KeyValuePair<String,String>>> findings(String scanId) {
        return audit.viewAuditLog(pairs("category", "SUSPICIOUS_ACTIVITY", "scanId", scanId));
    }
    @Test public void normalScanIsAcceptedWithoutFinding() {
        assertEquals("CONFIRMED", value(scan(0), "checkInStatus"));
        assertTrue(detector.getFlaggedActivities("T-TEST").isEmpty());
        assertEquals(1, audit.getTicketScanHistory("T-TEST").size());
    }
    @Test public void repeatedRejectionTriggersAtThirdRejection() {
        process.admitted = true; // controlled rejection-only fixture
        scan(0); scan(1);
        assertTrue(detector.getFlaggedActivities("T-TEST").isEmpty());
        scan(2);
        List<ArrayList<KeyValuePair<String,String>>> rows = detector.getFlaggedActivities("T-TEST");
        assertEquals(1, rows.size());
        assertEquals("REPEATED_REJECTION", value(rows.get(0), "ruleId"));
    }
    @Test public void duplicateScanDoesNotChangeAdmissionOutcome() {
        scan(0);
        assertEquals("REJECTED", value(scan(1), "checkInStatus"));
        assertEquals("DUPLICATE_SCAN", value(detector.getFlaggedActivities("T-TEST").get(0), "ruleId"));
    }
    @Test public void allThreeRulesTriggerOnSameTwentiethScan() {
        scan(0);
        for (int i=1; i<19; i++) scan(i);
        assertEquals("REJECTED", value(scan(19), "checkInStatus"));
        List<ArrayList<KeyValuePair<String,String>>> history = audit.getTicketScanHistory("T-TEST");
        assertEquals(20, history.size());
        String id = null;
        for (ArrayList<KeyValuePair<String,String>> row : history) {
            if (start.plusSeconds(19).toString().equals(value(row,"scanTime"))) id=value(row,"scanId");
        }
        assertNotNull(id);
        List<ArrayList<KeyValuePair<String,String>>> rows=findings(id);
        assertEquals(3, rows.size());
        ArrayList<String> rules=new ArrayList<>();
        for (ArrayList<KeyValuePair<String,String>> row:rows) rules.add(value(row,"ruleId"));
        assertTrue(rules.containsAll(List.of("REPEATED_REJECTION","DUPLICATE_SCAN","HIGH_FREQUENCY_SCAN")));
        assertTrue(detector.evaluateSuspiciousScanActivity(pairs("scanId",id)));
        assertEquals("Re-evaluation must not duplicate findings",3,findings(id).size());
    }
    @Test public void investigationIsLinkedToActualFinding() {
        scan(0); scan(1);
        String entryId=value(detector.getFlaggedActivities("T-TEST").get(0),"entryId");
        assertNotNull(entryId);
        assertTrue(audit.recordInvestigationFinding(entryId,"Controlled JUnit investigation"));
        assertEquals(1,audit.filterByCategory("INVESTIGATION").size());
    }
    @Test(expected=IllegalArgumentException.class) public void invalidChainRejected() {
        detector.configureChain(List.of());
    }

    private static final class ControlledProcess extends TicketCheckInProcess {
        boolean admitted;
        ControlledProcess() { super(new TicketValidator("test-only"),new ZonePermissionValidator()); }
        @Override protected boolean verifyStaffAccess(ArrayList<KeyValuePair<String,String>> d) { return true; }
        @Override protected ArrayList<KeyValuePair<String,String>> validateTicket(ArrayList<KeyValuePair<String,String>> d) {
            return pairs("valid","true","ticketId","T-TEST","ticketTypeId","TT-TEST");
        }
        @Override protected boolean validateZoneAccess(ArrayList<KeyValuePair<String,String>> d) { return true; }
        @Override protected ArrayList<KeyValuePair<String,String>> recordCheckIn(ArrayList<KeyValuePair<String,String>> d) {
            if (admitted) return pairs("valid","false","checkInStatus","REJECTED","rejectionReason","DUPLICATE_CHECK_IN");
            admitted=true;
            return pairs("valid","true","checkInStatus","CONFIRMED","recordId","REC-TEST");
        }
    }
}
