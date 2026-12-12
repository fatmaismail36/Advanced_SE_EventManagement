/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.model;

import java.time.LocalDateTime;

public class Ticket implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // sent to the Swing client over RMI as a read-only copy

    private String ticketId;
    private String bookingId;
    private String ticketTypeId;
    private String attendeeId;
    private String qrPayload;
    private String status;
    private LocalDateTime issuedAt;

    // Default constructor
    public Ticket() {
    }

    // Parameterized constructor
    public Ticket(String ticketId,
                  String bookingId,
                  String ticketTypeId,
                  String attendeeId,
                  String qrPayload) {

        this.ticketId = ticketId;
        this.bookingId = bookingId;
        this.ticketTypeId = ticketTypeId;
        this.attendeeId = attendeeId;
        this.qrPayload = qrPayload;
        this.status = "VALID";
        this.issuedAt = LocalDateTime.now();
    }

    // Assign a ticket to an attendee
    public boolean assignToAttendee(String attendeeId) {

        if (attendeeId == null || attendeeId.isBlank()) {
            return false;
        }

        if (!isValid()) {
            return false;
        }

        if (this.attendeeId != null) {
            return this.attendeeId.equals(attendeeId);
        }

        this.attendeeId = attendeeId;
        return true;
    }

    // Revoke the ticket
    public boolean revoke() {

        if (!isValid()) {
            return false;
        }

        this.status = "REVOKED";
        return true;
    }

    // Return the current ticket status
    public String getTicketStatus() {
        return status;
    }

    // Check whether the ticket is valid
    public boolean isValid() {
        return "VALID".equals(status);
    }

    // Getters
    public String getTicketId() {
        return ticketId;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getTicketTypeId() {
        return ticketTypeId;
    }

    public String getAttendeeId() {
        return attendeeId;
    }

    public String getQrPayload() {
        return qrPayload;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }
}
