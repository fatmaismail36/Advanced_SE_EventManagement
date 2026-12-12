package eventmangementsystem.checkin;

import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.model.Booking;
import eventmangementsystem.model.Event;
import eventmangementsystem.model.Ticket;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * Read-only view of the tickets issued by TicketIssuer / BookingManager.
 *
 * Tickets are stored inside their booking in the "bookings" collection
 * (BookingManager's format). This class reads that collection again on
 * every lookup, so a booking confirmed by any client is seen at once by
 * the check-in server. It never writes.
 */
public class IssuedTicketDirectory {

    /** A ticket together with the booking it belongs to. */
    public static final class IssuedTicket {

        private final Ticket ticket;
        private final Booking booking;

        IssuedTicket(Ticket ticket, Booking booking) {
            this.ticket = ticket;
            this.booking = booking;
        }

        public Ticket getTicket() {
            return ticket;
        }

        public Booking getBooking() {
            return booking;
        }
    }

    /** Same shape as BookingManager's stored record; extra fields are ignored. */
    private static final class BookingRecord {
        String bookingId;
        Booking booking;
    }

    private final SyncedRepository<BookingRecord> bookings;

    /** DatabaseManager.init(...) must have been called first. */
    public IssuedTicketDirectory() {
        this.bookings = new SyncedRepository<>("bookings", BookingRecord.class, r -> r.bookingId);
    }

    /** Finds an issued ticket by its ID, or null if no booking holds it. */
    public IssuedTicket findTicket(String ticketId) {
        if (ticketId == null || ticketId.isBlank()) {
            return null;
        }
        for (BookingRecord record : bookings.findAll()) {
            if (record == null || record.booking == null) {
                continue;
            }
            for (Ticket ticket : record.booking.getTickets()) {
                if (ticketId.equals(ticket.getTicketId())) {
                    return new IssuedTicket(ticket, record.booking);
                }
            }
        }
        return null;
    }

    /** Every issued ticket of one event (tickets of all its bookings). */
    public List<IssuedTicket> findTicketsForEvent(String eventId) {
        List<IssuedTicket> result = new ArrayList<>();
        if (eventId == null || eventId.isBlank()) {
            return result;
        }
        for (BookingRecord record : bookings.findAll()) {
            if (record == null || record.booking == null
                    || !eventId.equals(record.booking.getEventId())) {
                continue;
            }
            for (Ticket ticket : record.booking.getTickets()) {
                result.add(new IssuedTicket(ticket, record.booking));
            }
        }
        return result;
    }

    /**
     * Shared server-side ticket rules (online check-in and offline
     * reconciliation). Returns null when the ticket may enter, otherwise
     * the rejection reason. Does NOT check for an earlier admission:
     * each process does that in its own way.
     *
     * Authenticity: TicketIssuer signs QR codes with a server secret
     * (HMAC), so the scanned payload is compared, in constant time, with
     * the signed payload stored for the ticket.
     */
    public static String rejectionReason(IssuedTicket issued, String qrPayload,
                                         String eventId, Event event, boolean allowCompletedEvent) {
        if (issued == null) {
            return "TICKET_NOT_FOUND";
        }
        Ticket ticket = issued.getTicket();
        String stored = ticket.getQrPayload();
        if (stored == null || qrPayload == null || !MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8), qrPayload.getBytes(StandardCharsets.UTF_8))) {
            return "INVALID_QR_SIGNATURE";
        }
        if (eventId == null || !eventId.equals(issued.getBooking().getEventId())) {
            return "TICKET_NOT_FOR_EVENT";
        }
        boolean open = event != null && (Event.PUBLISHED.equals(event.getStatus())
                || (allowCompletedEvent && Event.COMPLETED.equals(event.getStatus())));
        if (!open) {
            return "EVENT_NOT_OPEN_FOR_ENTRY";
        }
        if (!"CONFIRMED".equals(issued.getBooking().getStatus())) {
            return "BOOKING_NOT_CONFIRMED";
        }
        if (!ticket.isValid()) {
            return "TICKET_NOT_VALID";
        }
        if (ticket.getTicketTypeId() == null || ticket.getTicketTypeId().isBlank()) {
            return "INCOMPLETE_TICKET_INFORMATION";
        }
        return null;
    }
}
