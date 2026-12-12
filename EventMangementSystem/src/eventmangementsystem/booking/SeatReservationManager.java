/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.booking;

import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.util.KeyValuePair;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SeatReservationManager {

    private ArrayList<KeyValuePair<String, String>>
            seatStatuses = new ArrayList<>();

    private ArrayList<KeyValuePair<String,
            ArrayList<KeyValuePair<String, String>>>>
            seatHoldsByBooking = new ArrayList<>();

    private int seatHoldExpiryMinutes = 15;

    // Stores confirmed reservations
    private ArrayList<KeyValuePair<String, String>>
            confirmedReservations = new ArrayList<>();

    // ----- MongoDB storage (null = in-memory only) -----
    // "seat_reservations": one document per seat
    private SyncedRepository<SeatRecord> seatStore;

    // JSON last written to MongoDB, so only changed seats are saved
    private final ArrayList<KeyValuePair<String, String>> savedState =
            new ArrayList<>();

    /** Private storage format of "seat_reservations". */
    private static class SeatRecord {
        String seatId;            // eventId:zoneId:seatId
        String status;            // AVAILABLE, HELD or RESERVED
        String bookingId;         // holder or owner, if any
        String holdExpiresAt;     // only while HELD
    }

    // In-memory only (used by the unit tests)
    public SeatReservationManager() {
    }

    // persistent = true: load from MongoDB now and save every change.
    // DatabaseManager.init(...) must have been called first.
    public SeatReservationManager(boolean persistent) {

        if (!persistent) {
            return;
        }

        seatStore = new SyncedRepository<>(
                "seat_reservations", SeatRecord.class,
                r -> r.seatId);

        for (SeatRecord r : seatStore.findAll()) {

            seatStatuses.add(new KeyValuePair<>(r.seatId, r.status));

            if ("RESERVED".equals(r.status) && r.bookingId != null) {

                confirmedReservations.add(
                        new KeyValuePair<>(r.seatId, r.bookingId));

            } else if ("HELD".equals(r.status) && r.bookingId != null
                    && r.holdExpiresAt != null) {

                ArrayList<KeyValuePair<String, String>> holds =
                        findBookingHolds(r.bookingId);

                if (holds == null) {
                    holds = new ArrayList<>();
                    seatHoldsByBooking.add(
                            new KeyValuePair<>(r.bookingId, holds));
                }

                holds.add(new KeyValuePair<>(r.seatId, r.holdExpiresAt));
            }
        }

        persistChanges();   // records what was loaded; writes nothing
    }

    // Register a seat for an event and zone
    public synchronized boolean registerSeat(
            String eventId, String zoneId, String seatId) {
        try {

            if (!validPart(eventId)
                    || !validPart(zoneId)
                    || !validPart(seatId)) {
                return false;
            }

            String fullSeatId =
                    eventId + ":" + zoneId + ":" + seatId;

            if (getSeatStatus(fullSeatId) != null) {
                return false;
            }

            seatStatuses.add(new KeyValuePair<>(
                    fullSeatId, "AVAILABLE"));

            return true;
        } finally {
            persistChanges();
        }
    }

    // Get all seats and their statuses for an event
    public synchronized ArrayList<KeyValuePair<String, String>>
            getSeatMap(String eventId) {

        expireSeatHolds();

        ArrayList<KeyValuePair<String, String>> result =
                new ArrayList<>();

        if (!validPart(eventId)) {
            return result;
        }

        for (KeyValuePair<String, String> seat : seatStatuses) {

            if (seat.getKey().startsWith(eventId + ":")) {

                result.add(new KeyValuePair<>(
                        seat.getKey(), seat.getValue()));
            }
        }

        return result;
    }

    // List available seats in a particular zone
    public synchronized List<String> listAvailableSeats(
            String eventId, String zoneId) {

        expireSeatHolds();

        List<String> result = new ArrayList<>();

        if (!validPart(eventId) || !validPart(zoneId)) {
            return result;
        }

        String prefix = eventId + ":" + zoneId + ":";

        for (KeyValuePair<String, String> seat : seatStatuses) {

            if (seat.getKey().startsWith(prefix)
                    && "AVAILABLE".equals(seat.getValue())) {

                result.add(seat.getKey());
            }
        }

        return result;
    }

    // Verify seat availability
    public synchronized boolean verifySeatAvailability(
            String seatId) {

        expireSeatHolds();

        return "AVAILABLE".equals(getSeatStatus(seatId));
    }

    // Reserve a specific seat
    public synchronized boolean reserveSpecificSeat(
            String bookingId, String seatId) {
        try {

            expireSeatHolds();

            if (bookingId == null || bookingId.isBlank()) {
                return false;
            }

            ArrayList<KeyValuePair<String, String>> holds =
                    findBookingHolds(bookingId);

            // Prevent duplicate reservation
            if (holds != null) {

                for (KeyValuePair<String, String> hold : holds) {

                    if (hold.getKey().equals(seatId)) {
                        return true;
                    }
                }
            }

            for (KeyValuePair<String, String> reservation
                    : confirmedReservations) {

                if (bookingId.equals(reservation.getValue())) {
                    return seatId != null
                            && bookingId.equals(
                                    getConfirmedOwner(seatId));
                }
            }

            return holdSeat(bookingId, seatId);
        } finally {
            persistChanges();
        }
    }

    // Confirm reserved seats after successful payment
    public synchronized boolean confirmSeatReservation(
            String bookingId) {
        try {

            expireSeatHolds();

            if (bookingId == null || bookingId.isBlank()) {
                return false;
            }

            ArrayList<KeyValuePair<String, String>> holds =
                    findBookingHolds(bookingId);

            if (holds == null || holds.isEmpty()) {

                for (KeyValuePair<String, String> reservation
                        : confirmedReservations) {

                    if (bookingId.equals(reservation.getValue())) {
                        return true;
                    }
                }

                return false;
            }

            for (KeyValuePair<String, String> hold : holds) {

                updateSeatStatus(hold.getKey(), "RESERVED");

                confirmedReservations.add(new KeyValuePair<>(
                        hold.getKey(), bookingId));
            }

            seatHoldsByBooking.removeIf(entry ->
                    bookingId.equals(entry.getKey()));

            return true;
        } finally {
            persistChanges();
        }
    }

    // Release pending or confirmed reservations
    public synchronized boolean releaseSeatReservation(
            String bookingId) {
        try {

            if (bookingId == null || bookingId.isBlank()) {
                return false;
            }

            boolean released = false;

            ArrayList<KeyValuePair<String, String>> holds =
                    findBookingHolds(bookingId);

            if (holds != null) {

                for (KeyValuePair<String, String> hold : holds) {

                    updateSeatStatus(
                            hold.getKey(), "AVAILABLE");

                    released = true;
                }

                seatHoldsByBooking.removeIf(entry ->
                        bookingId.equals(entry.getKey()));
            }

            for (int i = confirmedReservations.size() - 1;
                    i >= 0; i--) {

                KeyValuePair<String, String> reservation =
                        confirmedReservations.get(i);

                if (bookingId.equals(reservation.getValue())) {

                    updateSeatStatus(
                            reservation.getKey(), "AVAILABLE");

                    confirmedReservations.remove(i);

                    released = true;
                }
            }

            return released;
        } finally {
            persistChanges();
        }
    }

    // Release expired booking holds
    public synchronized int expireSeatHolds() {
        try {

            int expiredSeats = 0;

            LocalDateTime now = LocalDateTime.now();

            for (int i = seatHoldsByBooking.size() - 1;
                    i >= 0; i--) {

                ArrayList<KeyValuePair<String, String>> holds =
                        seatHoldsByBooking.get(i).getValue();

                for (int j = holds.size() - 1; j >= 0; j--) {

                    KeyValuePair<String, String> hold =
                            holds.get(j);

                    LocalDateTime expiry =
                            LocalDateTime.parse(hold.getValue());

                    if (!now.isBefore(expiry)) {

                        // Expire the entire booking's seat hold
                        for (KeyValuePair<String, String> entry
                                : holds) {

                            updateSeatStatus(
                                    entry.getKey(), "AVAILABLE");

                            expiredSeats++;
                        }

                        holds.clear();
                        break;
                    }
                }

                if (holds.isEmpty()) {
                    seatHoldsByBooking.remove(i);
                }
            }

            return expiredSeats;
        } finally {
            persistChanges();
        }
    }

    // Private method to hold a seat temporarily
    private boolean holdSeat(
            String bookingId, String seatId) {

        if (!"AVAILABLE".equals(getSeatStatus(seatId))) {
            return false;
        }

        ArrayList<KeyValuePair<String, String>> holds =
                findBookingHolds(bookingId);

        if (holds == null) {

            holds = new ArrayList<>();

            seatHoldsByBooking.add(new KeyValuePair<>(
                    bookingId, holds));
        }

        String expiry;

        if (holds.isEmpty()) {
            expiry = LocalDateTime.now()
                    .plusMinutes(seatHoldExpiryMinutes)
                    .toString();
        } else {
            expiry = holds.get(0).getValue();
        }

        holds.add(new KeyValuePair<>(seatId, expiry));

        updateSeatStatus(seatId, "HELD");

        return true;
    }

    // Find a seat's current status
    private String getSeatStatus(String seatId) {

        for (KeyValuePair<String, String> seat : seatStatuses) {

            if (seat.getKey().equals(seatId)) {
                return seat.getValue();
            }
        }

        return null;
    }

    // Update seat status
    private void updateSeatStatus(
            String seatId, String status) {

        for (int i = 0; i < seatStatuses.size(); i++) {

            if (seatStatuses.get(i).getKey().equals(seatId)) {

                seatStatuses.set(i,
                        new KeyValuePair<>(seatId, status));

                return;
            }
        }
    }

    // Find all seats held by a booking
    private ArrayList<KeyValuePair<String, String>>
            findBookingHolds(String bookingId) {

        for (KeyValuePair<String,
                ArrayList<KeyValuePair<String, String>>> entry
                : seatHoldsByBooking) {

            if (entry.getKey().equals(bookingId)) {
                return entry.getValue();
            }
        }

        return null;
    }

    // Find the owner of a confirmed seat
    private String getConfirmedOwner(String seatId) {

        for (KeyValuePair<String, String> reservation
                : confirmedReservations) {

            if (reservation.getKey().equals(seatId)) {
                return reservation.getValue();
            }
        }

        return null;
    }

    // Validate individual seat identifier components
    private boolean validPart(String value) {

        return value != null
                && !value.isBlank()
                && !value.contains(":");
    }

    // Private helper: save seats whose status, holder or expiry
    // changed. A failed write is retried on the next change.
    private void persistChanges() {

        if (seatStore == null) {
            return;   // in-memory mode
        }

        for (KeyValuePair<String, String> seat : seatStatuses) {

            SeatRecord r = new SeatRecord();
            r.seatId = seat.getKey();
            r.status = seat.getValue();
            r.bookingId = getConfirmedOwner(r.seatId);

            if (r.bookingId == null) {

                for (KeyValuePair<String,
                        ArrayList<KeyValuePair<String, String>>> entry
                        : seatHoldsByBooking) {

                    for (KeyValuePair<String, String> hold
                            : entry.getValue()) {

                        if (hold.getKey().equals(r.seatId)) {
                            r.bookingId = entry.getKey();
                            r.holdExpiresAt = hold.getValue();
                        }
                    }
                }
            }

            String json = seatStore.toJson(r);

            if (!json.equals(KeyValuePair.valueOf(savedState, r.seatId))) {
                try {
                    seatStore.save(r);
                    KeyValuePair.put(savedState, r.seatId, json);
                } catch (RuntimeException e) {
                    System.err.println("Could not save seat "
                            + r.seatId + ": " + e.getMessage());
                    // never report an operation as done when MongoDB did not store it
                    throw new IllegalStateException("The change could not be saved to the database. Please try again.", e);
                }
            }
        }
    }
}
