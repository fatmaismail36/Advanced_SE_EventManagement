package eventmangementsystem.event;

import eventmangementsystem.model.TicketType;
import java.util.List;

/**
 * What the event side (EventManager, EventCatalog) needs to know about an
 * event's ticket inventory.
 *
 * Dependency Inversion: the event package owns this small interface and the
 * booking package's TicketInventoryManager implements it, so the event
 * package no longer depends on the concrete booking manager (this removed
 * the event <-> booking package cycle). Interface Segregation: only the
 * three read operations the event side uses are exposed.
 */
public interface EventTicketInventory {

    /** The ticket types configured for the event (empty if none). */
    List<TicketType> getTicketTypes(String eventId);

    /** True if the ticket types of the event fit inside the given capacity. */
    boolean validateTotalCapacity(String eventId, int eventCapacity);

    /** Tickets of this type that can still be sold. */
    int getAvailableQuantity(String ticketTypeId);
}
