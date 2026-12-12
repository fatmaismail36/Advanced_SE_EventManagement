/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */


package eventmangementsystem.booking;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Objects;
import eventmangementsystem.util.KeyValuePair;

public class WaitingListOffer implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // sent to the Swing client over RMI as a read-only copy

    private String offerId;
    private String attendeeId;
    private String ticketTypeId;
    private LocalDateTime expiresAt;
    private String bookingId;
    private OfferState currentState;

    public WaitingListOffer(String offerId,
                            String attendeeId,
                            String ticketTypeId,
                            LocalDateTime expiresAt) {

        this.offerId = Objects.requireNonNull(offerId);
        this.attendeeId = Objects.requireNonNull(attendeeId);
        this.ticketTypeId = Objects.requireNonNull(ticketTypeId);
        this.expiresAt = Objects.requireNonNull(expiresAt);

        this.bookingId = null;
        this.currentState = new OfferedState();
    }

    public synchronized boolean accept() {
        return currentState.accept(this);
    }

    public synchronized boolean decline() {
        return currentState.decline(this);
    }

    public synchronized boolean expire() {
        return currentState.expire(this);
    }

    public synchronized boolean confirmPurchase() {
        return currentState.confirmPurchase(this);
    }

    public synchronized String getStatus() {
        return currentState.getStatus();
    }

    public synchronized ArrayList<KeyValuePair<String, String>>
            getOfferDetails() {

        ArrayList<KeyValuePair<String, String>> details =
                new ArrayList<>();

        details.add(new KeyValuePair<>(
                "offerId", offerId));

        details.add(new KeyValuePair<>(
                "attendeeId", attendeeId));

        details.add(new KeyValuePair<>(
                "ticketTypeId", ticketTypeId));

        details.add(new KeyValuePair<>(
                "expiresAt", expiresAt.toString()));

        details.add(new KeyValuePair<>(
                "bookingId", bookingId));

        details.add(new KeyValuePair<>(
                "status", getStatus()));

        return details;
    }

    public synchronized void setBookingId(String bookingId) {

        if (!(currentState instanceof AwaitingPaymentState)) {
            throw new IllegalStateException(
                    "Offer must be awaiting payment.");
        }

        if (isExpired()) {
            throw new IllegalStateException(
                    "Offer deadline has passed.");
        }

        if (bookingId == null || bookingId.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid booking ID.");
        }

        if (this.bookingId != null
                && !this.bookingId.equals(bookingId)) {

            throw new IllegalStateException(
                    "Booking already assigned.");
        }

        this.bookingId = bookingId;
    }

    // Rebuild an offer saved in MongoDB (used by WaitingListManager).
    // Puts back the saved state object; it is not a state transition.
    static WaitingListOffer restore(String offerId,
                                    String attendeeId,
                                    String ticketTypeId,
                                    LocalDateTime expiresAt,
                                    String bookingId,
                                    String status) {

        WaitingListOffer offer = new WaitingListOffer(
                offerId, attendeeId, ticketTypeId, expiresAt);

        offer.bookingId = bookingId;

        switch (status == null ? "OFFERED" : status) {
            case "AWAITING_PAYMENT" -> offer.currentState = new AwaitingPaymentState();
            case "FULFILLED" -> offer.currentState = new FulfilledState();
            case "DECLINED" -> offer.currentState = new DeclinedState();
            case "EXPIRED" -> offer.currentState = new ExpiredState();
            default -> offer.currentState = new OfferedState();
        }

        return offer;
    }

    synchronized void setState(OfferState state) {
        this.currentState = Objects.requireNonNull(state);
    }

    public boolean isExpired() {
        return !LocalDateTime.now().isBefore(expiresAt);
    }

    public String getOfferId() {
        return offerId;
    }

    public String getAttendeeId() {
        return attendeeId;
    }

    public String getTicketTypeId() {
        return ticketTypeId;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public synchronized String getBookingId() {
        return bookingId;
    }
}
