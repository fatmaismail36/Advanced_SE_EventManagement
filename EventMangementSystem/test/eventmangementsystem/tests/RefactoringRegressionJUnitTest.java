package eventmangementsystem.tests;

import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.booking.RefundGateway;
import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.event.EventBookingCanceller;
import eventmangementsystem.event.EventCatalog;
import eventmangementsystem.event.EventManager;
import eventmangementsystem.event.EventResourceReleaser;
import eventmangementsystem.event.EventTicketInventory;
import eventmangementsystem.model.Event;
import eventmangementsystem.model.TicketType;
import eventmangementsystem.payment.Refund;
import eventmangementsystem.rmi.client.RemoteServiceLocator;
import eventmangementsystem.rmi.interfaces.RemoteServiceNames;
import eventmangementsystem.util.FriendlyErrors;
import eventmangementsystem.util.KeyValuePair;
import java.rmi.RemoteException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import static eventmangementsystem.tests.TestData.*;

/**
 * Regression tests for the abstractions introduced by the software-quality
 * refactoring (focused interfaces, consolidated helpers, extracted classes).
 * They use in-memory fakes only: no database and no network.
 */
public class RefactoringRegressionJUnitTest {

    private EventManager manager;
    private FakeInventory inventory;
    private FakeCanceller canceller;
    private FakeReleaser releaser;
    private String eventId;

    @Before public void setUp() {
        releaser = new FakeReleaser();
        manager = new EventManager(new MemoryEvents(), releaser, "Africa/Cairo");
        inventory = new FakeInventory();
        canceller = new FakeCanceller();
        manager.connectBookingServices(inventory, canceller);
        LocalDateTime start = LocalDateTime.now(ZoneId.of("Africa/Cairo")).plusDays(10);
        eventId = manager.createEvent("ORG-TEST", pairs("eventName", "Refactoring Expo",
                "startDate", start.toString(), "endDate", start.plusHours(3).toString(),
                "location", "Cairo", "capacity", "50", "category", "Conference"));
        assertNotNull(eventId);
    }

    // ---------- Dependency Inversion: event package -> its own interfaces

    @Test public void publishingNeedsTicketTypesFromTheInjectedInventory() {
        assertFalse("no ticket types yet: publishing must be refused", manager.publishEvent(eventId));
        inventory.types.add(new TicketType("TT-1", eventId, "Regular", 100f, 50));
        assertTrue(manager.publishEvent(eventId));
    }

    @Test public void publishingRefusedWhenTicketTypesExceedCapacity() {
        inventory.types.add(new TicketType("TT-1", eventId, "Regular", 100f, 50));
        inventory.capacityOk = false;
        assertFalse(manager.publishEvent(eventId));
    }

    @Test public void cancellingAnEventCancelsBookingsAndReleasesResourcesThroughInterfaces() {
        inventory.types.add(new TicketType("TT-1", eventId, "Regular", 100f, 50));
        assertTrue(manager.publishEvent(eventId));
        assertTrue(manager.cancelEvent(eventId, "  Venue unavailable  "));
        assertEquals(eventId, canceller.eventId);
        assertEquals("Venue unavailable", canceller.reason);
        assertEquals(eventId, releaser.eventId);
        assertEquals(Event.CANCELLED, manager.getEventDetails(eventId).getStatus());
    }

    @Test public void catalogReadsAvailabilityFromTheInjectedInventory() {
        inventory.types.add(new TicketType("TT-1", eventId, "Regular", 100f, 50));
        inventory.available = 37;
        EventCatalog catalog = new EventCatalog(manager);
        catalog.connectTicketInventory(inventory);
        manager.attach(catalog);
        assertTrue(manager.publishEvent(eventId));
        assertTrue("catalog must show the inventory's figure",
                catalog.viewEventDetails(eventId).toString().contains("37"));
    }

    // ---------- booking <-> payment cycle: shared refund status value

    @Test public void refundGatewayFailedStatusMatchesPaymentRefund() {
        assertEquals(Refund.FAILED, RefundGateway.REFUND_FAILED);
    }

    // ---------- consolidated KeyValuePair look-ups

    @Test public void keyValueLookupIsNullSafeAndKeepsFirstMatch() {
        ArrayList<KeyValuePair<String, String>> row = pairs("a", "1", "b", "2");
        row.add(1, null);
        assertEquals("1", KeyValuePair.valueOf(row, "a"));
        assertEquals("2", KeyValuePair.valueOf(row, "b"));
        assertNull(KeyValuePair.valueOf(row, "missing"));
        assertNull(KeyValuePair.valueOf((List<KeyValuePair<String, String>>) null, "a"));
        assertEquals("", KeyValuePair.textOf(row, "missing"));
        KeyValuePair.put(row, "a", "3");
        assertEquals("put keeps keys unique", "3", KeyValuePair.valueOf(row, "a"));
        assertEquals(3, row.size());
    }

    // ---------- FriendlyErrors (moved out of the Swing helper) keeps the wording

    @Test public void friendlyErrorsKeepTheirWording() {
        assertEquals("Seat taken", FriendlyErrors.describe(new IllegalStateException("Seat taken")));
        assertEquals("The request was refused.", FriendlyErrors.describe(new IllegalArgumentException()));
        assertTrue(FriendlyErrors.describe(new RemoteException("x")).startsWith("Cannot reach the payment server."));
    }

    // ---------- RMI names shared by client and server

    @Test public void clientLocatorUsesTheSharedServiceNames() {
        assertEquals(RemoteServiceNames.CHECK_IN_SERVICE, RemoteServiceLocator.CHECK_IN_SERVICE);
        assertEquals(RemoteServiceNames.PAYMENT_SERVICE, RemoteServiceLocator.PAYMENT_SERVICE);
        assertEquals(RemoteServiceNames.COMMERCE_SERVICE, RemoteServiceLocator.COMMERCE_SERVICE);
        assertEquals(RemoteServiceNames.BOOKING_SERVICE, RemoteServiceLocator.BOOKING_SERVICE);
        assertEquals("CheckInService", RemoteServiceNames.CHECK_IN_SERVICE);
    }

    // ---------- AuditLogExporter (extracted from AuditLogService)

    @Test public void auditCsvExportNeutralisesSpreadsheetFormulas() {
        AuditLogService audit = new AuditLogService("JUnit", 90);
        audit.recordAuditEntry("TEST", pairs("userId", "=HYPERLINK(\"x\")", "category", "SYSTEM"));
        String csv = audit.exportAuditLog("CSV");
        assertTrue(csv.startsWith("entryId,key,value\n"));
        assertTrue(csv.contains("\"'=HYPERLINK(\"\"x\"\")\""));
        assertTrue(audit.exportAuditLog("JSON").contains("HYPERLINK"));
    }

    @Test public void auditFilteredLookupsReturnOnlyMatchingEntries() {
        AuditLogService audit = new AuditLogService("JUnit", 90);
        audit.recordAuditEntry("LOGIN", pairs("userId", "U-1", "category", "AUTHENTICATION"));
        audit.recordAuditEntry("LOGIN", pairs("userId", "U-2", "category", "AUTHENTICATION"));
        assertEquals(1, audit.filterByUser("U-1").size());
        assertEquals(2, audit.filterByCategory("AUTHENTICATION").size());
        assertTrue(audit.filterByUser("nobody").isEmpty());
    }

    // ===================================================================== fakes

    private static final class FakeInventory implements EventTicketInventory {
        final List<TicketType> types = new ArrayList<>();
        boolean capacityOk = true;
        int available = 0;
        @Override public List<TicketType> getTicketTypes(String id) { return new ArrayList<>(types); }
        @Override public boolean validateTotalCapacity(String id, int capacity) { return capacityOk; }
        @Override public int getAvailableQuantity(String ticketTypeId) { return available; }
    }

    private static final class FakeCanceller implements EventBookingCanceller {
        String eventId;
        String reason;
        @Override public int cancelEventBookings(String id, String why) { eventId = id; reason = why; return 0; }
    }

    private static final class FakeReleaser implements EventResourceReleaser {
        String eventId;
        @Override public Boolean releaseEventResources(String id) { eventId = id; return true; }
    }

    private static final class MemoryEvents extends SyncedRepository<Event> {
        private final ArrayList<Event> rows = new ArrayList<>();
        MemoryEvents() { super("unused-test", Event.class, Event::getEventId); }
        @Override public boolean save(Event e) { rows.removeIf(x -> x.getEventId().equals(e.getEventId())); rows.add(e); return true; }
        @Override public ArrayList<Event> findAll() { return new ArrayList<>(rows); }
        @Override public Event findById(String id) { for (Event e : rows) if (e.getEventId().equals(id)) return e; return null; }
        @Override public boolean delete(String id) { return rows.removeIf(e -> e.getEventId().equals(id)); }
    }
}
