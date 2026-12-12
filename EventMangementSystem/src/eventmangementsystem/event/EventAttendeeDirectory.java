package eventmangementsystem.event;

import java.util.List;

/**
 * Answers "who must be notified?" for NotificationService (implemented by
 * the booking package's BookingHistoryService).
 *
 * Owned by the event package so NotificationService depends on this
 * abstraction rather than on the booking package (Dependency Inversion;
 * removes the event <-> booking cycle). Only the four look-ups the
 * notification side needs are exposed (Interface Segregation).
 */
public interface EventAttendeeDirectory {

    /** Attendees holding active bookings for the event. */
    List<String> getEventAttendeeIds(String eventId);

    /** Attendees affected by a change to the event (bookings and waiting lists). */
    List<String> getAffectedAttendeeIds(String eventId);

    /** Attendee who owns the booking, or null. */
    String getBookingAttendeeId(String bookingId);

    /** E-mail address the group invitation was sent to, or null. */
    String getInvitationRecipient(String invitationId);
}
