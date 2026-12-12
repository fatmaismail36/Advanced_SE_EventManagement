package eventmangementsystem.event;

/**
 * Cancels the bookings of a cancelled event (implemented by the booking
 * package's CancellationManager). Owned by the event package so that
 * EventManager depends on this abstraction, not on the booking package
 * (Dependency Inversion; removes the event <-> booking cycle).
 */
public interface EventBookingCanceller {

    /**
     * Cancels every eligible booking of the event, closes its waiting lists
     * and starts the refunds.
     *
     * @return the number of bookings cancelled
     */
    int cancelEventBookings(String eventId, String reason);
}
