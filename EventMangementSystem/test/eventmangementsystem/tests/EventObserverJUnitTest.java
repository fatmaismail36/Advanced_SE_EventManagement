package eventmangementsystem.tests;

import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.event.*;
import eventmangementsystem.model.Event;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import static eventmangementsystem.tests.TestData.*;

/** Real EventManager and EventCatalog with an isolated in-memory repository. */
public class EventObserverJUnitTest {
    private EventManager manager;
    private EventCatalog catalog;
    private String id;
    @Before public void setUp() {
        manager=new EventManager(new MemoryEvents(),null,"Africa/Cairo");
        catalog=new EventCatalog(manager);
        manager.attach(catalog);
        LocalDateTime start=LocalDateTime.now(ZoneId.of("Africa/Cairo")).plusDays(10);
        id=manager.createEvent("ORG-TEST",pairs("eventName","JUnit Conference","startDate",start.toString(),"endDate",start.plusHours(3).toString(),"location","Cairo","capacity","50","category","Conference"));
        assertNotNull(id);
    }
    @Test public void publicationUpdatesCatalog() {
        assertEquals(0,catalog.size());
        assertTrue(manager.publishEvent(id));
        assertEquals(1,catalog.size());
        assertEquals("JUnit Conference",value(catalog.viewEventDetails(id),"eventName"));
    }
    @Test public void eventUpdateRefreshesCatalog() {
        assertTrue(manager.publishEvent(id));
        assertTrue(manager.updateEvent(id,pairs("eventName","Updated Conference")));
        assertEquals("Updated Conference",value(catalog.viewEventDetails(id),"eventName"));
    }
    @Test public void cancellationRemovesCatalogEntry() {
        assertTrue(manager.publishEvent(id));
        assertTrue(manager.cancelEvent(id,"JUnit cancellation"));
        assertEquals(0,catalog.size());
    }
    private static final class MemoryEvents extends SyncedRepository<Event> {
        private final ArrayList<Event> rows=new ArrayList<>();
        MemoryEvents(){super("unused-test",Event.class,Event::getEventId);}
        @Override public boolean save(Event e){rows.removeIf(x->x.getEventId().equals(e.getEventId()));rows.add(e);return true;}
        @Override public ArrayList<Event> findAll(){return new ArrayList<>(rows);}
        @Override public Event findById(String id){for(Event e:rows)if(e.getEventId().equals(id))return e;return null;}
        @Override public boolean delete(String id){return rows.removeIf(e->e.getEventId().equals(id));}
    }
}
