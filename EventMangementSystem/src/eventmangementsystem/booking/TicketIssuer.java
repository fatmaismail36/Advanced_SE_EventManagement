/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.booking;

import eventmangementsystem.model.Booking;
import eventmangementsystem.model.BookingItem;
import eventmangementsystem.model.Ticket;
import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class TicketIssuer {

    private String qrSigningKeyRef;

    private ArrayList<Ticket> issuedTickets =
            new ArrayList<>();

    private ArrayList<KeyValuePair<String, List<String>>>
            ticketsByBooking = new ArrayList<>();

    private BookingManager bookingManager;

    // Constructor
    public TicketIssuer(BookingManager bookingManager,
                        String qrSigningKeyRef) {

        this.bookingManager =
                Objects.requireNonNull(bookingManager);

        this.qrSigningKeyRef =
                Objects.requireNonNull(qrSigningKeyRef);

        // After a restart: tickets are stored inside their bookings,
        // so rebuild the lists from the same Ticket objects
        for (Booking booking : bookingManager.getAllBookings()) {

            List<String> ticketIds = new ArrayList<>();

            for (Ticket ticket : booking.getTickets()) {
                issuedTickets.add(ticket);
                ticketIds.add(ticket.getTicketId());
            }

            if (!ticketIds.isEmpty()) {
                ticketsByBooking.add(new KeyValuePair<>(
                        booking.getBookingId(), ticketIds));
            }
        }
    }

    // Private helper: tickets are saved inside their booking
    private void persistChanges() {
        bookingManager.persistChanges();
    }

    // Issue tickets for a confirmed booking
    public synchronized List<Ticket> issueTicketsForBooking(
            String bookingId) {
        try {

            Booking booking =
                    bookingManager.getBookingDetails(bookingId);

            if (booking == null
                    || !"CONFIRMED".equals(booking.getStatus())) {

                return new ArrayList<>();
            }

            // Prevent duplicate ticket issuance
            List<Ticket> existing =
                    getIssuedTickets(bookingId);

            if (!existing.isEmpty()) {
                return existing;
            }

            ArrayList<Ticket> newTickets =
                    new ArrayList<>();

            ArrayList<String> ticketIds =
                    new ArrayList<>();

            boolean firstTicket = true;

            for (BookingItem item : booking.getItems()) {

                for (int i = 0; i < item.getQuantity(); i++) {

                    String ticketId =
                            UUID.randomUUID().toString();

                    String qrPayload =
                            createSignedPayload(ticketId);

                    String attendeeId =
                            booking.getAttendeeId();

                    // Leave additional group tickets unassigned
                    if ("GROUP".equalsIgnoreCase(
                            booking.getBookingType())
                            && !firstTicket) {

                        attendeeId = null;
                    }

                    Ticket ticket = new Ticket(
                            ticketId,
                            bookingId,
                            item.getTicketTypeId(),
                            attendeeId,
                            qrPayload
                    );

                    newTickets.add(ticket);
                    ticketIds.add(ticketId);

                    firstTicket = false;
                }
            }

            // Associate the tickets with the booking
            for (Ticket ticket : newTickets) {
                booking.addTicket(ticket);
                issuedTickets.add(ticket);
            }

            ticketsByBooking.add(new KeyValuePair<>(
                    bookingId, ticketIds));

            return new ArrayList<>(newTickets);
        } finally {
            persistChanges();
        }
    }

    // Return the signed QR payload of an issued ticket
    public synchronized String generateQRTicket(
            String ticketId) {

        Ticket ticket = getTicketDetails(ticketId);

        if (ticket == null || !ticket.isValid()) {
            return null;
        }

        return ticket.getQrPayload();
    }

    // Revoke all tickets belonging to a booking
    public synchronized boolean revokeTickets(
            String bookingId) {
        try {

            List<Ticket> tickets =
                    getIssuedTickets(bookingId);

            if (tickets.isEmpty()) {
                return false;
            }

            for (Ticket ticket : tickets) {

                if (ticket.isValid()) {
                    ticket.revoke();
                }
            }

            return true;
        } finally {
            persistChanges();
        }
    }

    // Get tickets issued for a specific booking
    public synchronized List<Ticket> getIssuedTickets(
            String bookingId) {

        List<Ticket> result = new ArrayList<>();

        if (bookingId == null) {
            return result;
        }

        for (Ticket ticket : issuedTickets) {

            if (bookingId.equals(ticket.getBookingId())) {
                result.add(ticket);
            }
        }

        return result;
    }

    // Retrieve valid tickets assigned to an attendee
    public synchronized List<Ticket> getReceivedQRTickets(
            String attendeeId) {

        List<Ticket> result = new ArrayList<>();

        if (attendeeId == null) {
            return result;
        }

        for (Ticket ticket : issuedTickets) {

            if (attendeeId.equals(ticket.getAttendeeId())
                    && ticket.isValid()) {

                result.add(ticket);
            }
        }

        return result;
    }

    // Find a ticket by its unique ID
    public synchronized Ticket getTicketDetails(
            String ticketId) {

        if (ticketId == null) {
            return null;
        }

        for (Ticket ticket : issuedTickets) {

            if (ticketId.equals(ticket.getTicketId())) {
                return ticket;
            }
        }

        return null;
    }

    // Generate a signed QR payload using HMAC-SHA256
    private String createSignedPayload(String ticketId) {

        // Resolve the signing key using its reference
        String secretKey = System.getenv(qrSigningKeyRef);

        if (secretKey == null || secretKey.isBlank()) {

            throw new IllegalStateException(
                    "QR signing key is not configured.");
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec keySpec = new SecretKeySpec(
                    secretKey.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(keySpec);

            byte[] signature = mac.doFinal(
                    ticketId.getBytes(StandardCharsets.UTF_8));

            String encodedSignature =
                    Base64.getUrlEncoder()
                            .withoutPadding()
                            .encodeToString(signature);

            return ticketId + "." + encodedSignature;

        } catch (GeneralSecurityException e) {

            throw new IllegalStateException(
                    "Unable to sign QR payload.", e);
        }
    }
}
