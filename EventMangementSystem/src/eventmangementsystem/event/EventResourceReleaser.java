package eventmangementsystem.event;

/**
 * Frees the venue resources an event reserved (implemented by the staff
 * package's ResourceAllocator). Owned by the event package so EventManager
 * does not depend on the staff package, which itself depends on events
 * (Dependency Inversion; removes the event <-> staff cycle).
 */
public interface EventResourceReleaser {

    /** Frees everything the event reserved. False if it had nothing. */
    Boolean releaseEventResources(String eventId);
}
