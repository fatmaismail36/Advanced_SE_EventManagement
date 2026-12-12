/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.rmi.dto;

/**
 *
 * @author zeina
 */
import java.io.Serializable;
import java.time.Instant;

public class CachedTicketDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String ticketId;
    private String ticketTypeId;
    private String qrPayloadHash;
    private String ticketStatus;

    private boolean bookingConfirmedAndPaid;

    private Instant validFrom;
    private Instant validUntil;

    private boolean checkedIn;

    public CachedTicketDTO() {
    }

    public String getTicketId() {
        return ticketId;
    }

    public void setTicketId(String ticketId) {
        this.ticketId = ticketId;
    }

    public String getTicketTypeId() {
        return ticketTypeId;
    }

    public void setTicketTypeId(String ticketTypeId) {
        this.ticketTypeId = ticketTypeId;
    }

    public String getQrPayloadHash() {
        return qrPayloadHash;
    }

    public void setQrPayloadHash(String qrPayloadHash) {
        this.qrPayloadHash = qrPayloadHash;
    }

    public String getTicketStatus() {
        return ticketStatus;
    }

    public void setTicketStatus(String ticketStatus) {
        this.ticketStatus = ticketStatus;
    }

    public boolean isBookingConfirmedAndPaid() {
        return bookingConfirmedAndPaid;
    }

    public void setBookingConfirmedAndPaid(
            boolean bookingConfirmedAndPaid) {
        this.bookingConfirmedAndPaid =
                bookingConfirmedAndPaid;
    }

    public Instant getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(Instant validFrom) {
        this.validFrom = validFrom;
    }

    public Instant getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(Instant validUntil) {
        this.validUntil = validUntil;
    }

    public boolean isCheckedIn() {
        return checkedIn;
    }

    public void setCheckedIn(boolean checkedIn) {
        this.checkedIn = checkedIn;
    }
}