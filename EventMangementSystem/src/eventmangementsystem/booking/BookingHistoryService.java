/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.booking;

import eventmangementsystem.event.EventAttendeeDirectory;
import eventmangementsystem.model.Booking;
import eventmangementsystem.model.GroupInvitation;
import eventmangementsystem.model.Ticket;
import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class BookingHistoryService implements EventAttendeeDirectory {

    private ArrayList<KeyValuePair<String, List<String>>>
            bookingsByAttendee = new ArrayList<>();

    private BookingManager bookingManager;

    // Constructor
    public BookingHistoryService(
            BookingManager bookingManager) {

        this.bookingManager =
                Objects.requireNonNull(bookingManager);
    }

    // View an attendee's booking history
    public synchronized List<Booking> viewBookingHistory(
            String attendeeId) {

        if (attendeeId == null || attendeeId.isBlank()) {
            return new ArrayList<>();
        }

        List<Booking> bookings =
                bookingManager.getAttendeeBookings(attendeeId);

        List<String> bookingIds = new ArrayList<>();

        for (Booking booking : bookings) {

            bookingIds.add(booking.getBookingId());
        }

        // Refresh the attendee's booking index
        bookingsByAttendee.removeIf(entry ->
                attendeeId.equals(entry.getKey()));

        bookingsByAttendee.add(new KeyValuePair<>(
                attendeeId, bookingIds));

        // Display newest bookings first
        bookings.sort((first, second) ->
                second.getBookingDate().compareTo(
                        first.getBookingDate()));

        return bookings;
    }

    // Retrieve details of a specific owned booking
    public synchronized Booking getPastBookingDetails(
            String attendeeId, String bookingId) {

        if (!bookingManager.verifyBookingAccess(
                attendeeId, bookingId, "VIEW")) {

            return null;
        }

        return bookingManager.getBookingDetails(bookingId);
    }

    // Retrieve attendee IDs for an event
    @Override
    public synchronized List<String> getEventAttendeeIds(
            String eventId) {

        List<String> attendeeIds = new ArrayList<>();

        List<Booking> bookings =
                bookingManager.getEventBookings(eventId);

        for (Booking booking : bookings) {

            // Ignore pending, cancelled and failed bookings
            if (!"CONFIRMED".equals(booking.getStatus())) {
                continue;
            }

            String ownerId = booking.getAttendeeId();

            if (ownerId != null
                    && !attendeeIds.contains(ownerId)) {

                attendeeIds.add(ownerId);
            }

            // Include attendees with assigned valid tickets
            for (Ticket ticket : booking.getTickets()) {

                String attendeeId = ticket.getAttendeeId();

                if (ticket.isValid()
                        && attendeeId != null
                        && !attendeeIds.contains(attendeeId)) {

                    attendeeIds.add(attendeeId);
                }
            }
        }

        return attendeeIds;
    }

    // ----- Lookups for NotificationService (Rawan) -----
    // Not synchronized: they keep no state here, and taking this lock
    // before BookingManager's could deadlock with a booking thread.

    // The attendee who owns a booking, or null
    @Override
    public String getBookingAttendeeId(String bookingId) {

        Booking booking = bookingManager.getBookingDetails(bookingId);

        return booking == null ? null : booking.getAttendeeId();
    }

    // The email a group invitation was sent to, or null
    @Override
    public String getInvitationRecipient(String invitationId) {

        if (invitationId == null) {
            return null;
        }

        for (Booking booking : bookingManager.getAllBookings()) {

            for (GroupInvitation invitation : booking.getInvitations()) {

                if (invitationId.equals(invitation.getInvitationId())) {
                    return invitation.getInviteeEmail();
                }
            }
        }

        return null;
    }

    // Everyone affected by an event cancellation: owners and ticket
    // holders of CONFIRMED bookings, and of bookings that are now
    // CANCELLED (event cancellation cancels bookings BEFORE the
    // observers are told, so getEventAttendeeIds would find nobody)
    @Override
    public List<String> getAffectedAttendeeIds(String eventId) {

        List<String> attendeeIds = new ArrayList<>();

        for (Booking booking : bookingManager.getEventBookings(eventId)) {

            if (!"CONFIRMED".equals(booking.getStatus())
                    && !"CANCELLED".equals(booking.getStatus())) {
                continue;
            }

            if (booking.getAttendeeId() != null
                    && !attendeeIds.contains(booking.getAttendeeId())) {

                attendeeIds.add(booking.getAttendeeId());
            }

            for (Ticket ticket : booking.getTickets()) {

                String attendeeId = ticket.getAttendeeId();

                if (attendeeId != null
                        && !attendeeIds.contains(attendeeId)) {

                    attendeeIds.add(attendeeId);
                }
            }
        }

        return attendeeIds;
    }
}

