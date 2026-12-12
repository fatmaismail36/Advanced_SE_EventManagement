/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.booking;

import eventmangementsystem.event.EventTicketInventory;
import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.model.TicketType;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class TicketInventoryManager implements EventTicketInventory {

    private ArrayList<TicketType> ticketTypes =
            new ArrayList<>();

    private ArrayList<KeyValuePair<String,
            ArrayList<KeyValuePair<String, String>>>>
            bookingHolds = new ArrayList<>();

    private ArrayList<KeyValuePair<String,
            ArrayList<KeyValuePair<String, String>>>>
            offerHolds = new ArrayList<>();

    private ArrayList<KeyValuePair<String,
            ArrayList<KeyValuePair<String, String>>>>
            confirmedAllocations = new ArrayList<>();

    // ----- MongoDB storage (null = in-memory only) -----
    // "ticket_types"      : one TicketType per document
    // "inventory_holds"   : one document per booking hold, offer hold
    //                       or confirmed allocation
    private SyncedRepository<TicketType> ticketTypeStore;
    private SyncedRepository<HoldRecord> holdStore;

    // JSON last written to MongoDB, so only changed records are saved
    private final ArrayList<KeyValuePair<String, String>> savedState =
            new ArrayList<>();

    /** Private storage format of "inventory_holds". */
    private static class HoldRecord {
        String holdId;
        String kind;          // BOOKING, OFFER or CONFIRMED
        ArrayList<KeyValuePair<String, String>> items;
    }

    // In-memory only (used by the unit tests)
    public TicketInventoryManager() {
    }

    // persistent = true: load from MongoDB now and save every change.
    // DatabaseManager.init(...) must have been called first.
    public TicketInventoryManager(boolean persistent) {

        if (!persistent) {
            return;
        }

        ticketTypeStore = new SyncedRepository<>(
                "ticket_types", TicketType.class,
                TicketType::getTicketTypeId);

        holdStore = new SyncedRepository<>(
                "inventory_holds", HoldRecord.class,
                r -> r.holdId);

        ticketTypes.addAll(ticketTypeStore.findAll());

        for (HoldRecord r : holdStore.findAll()) {

            ArrayList<KeyValuePair<String,
                    ArrayList<KeyValuePair<String, String>>>> target =
                    "OFFER".equals(r.kind) ? offerHolds
                    : "CONFIRMED".equals(r.kind) ? confirmedAllocations
                    : bookingHolds;

            target.add(new KeyValuePair<>(r.holdId,
                    r.items == null ? new ArrayList<>() : r.items));
        }

        persistChanges();   // records what was loaded; writes nothing
    }

    // Configure a ticket category
    public synchronized boolean configureTicketTypes(
            String eventId,
            ArrayList<KeyValuePair<String, String>> configs) {
        try {

            if (eventId == null || eventId.isBlank()
                    || configs == null) {
                return false;
            }

            try {
                String ticketTypeId =
                        getConfigValue(configs, "ticketTypeId");

                String typeName =
                        getConfigValue(configs, "typeName");

                float price = Float.parseFloat(
                        getConfigValue(configs, "price"));

                int capacity = Integer.parseInt(
                        getConfigValue(configs, "capacity"));

                if (ticketTypeId.isBlank()
                        || typeName.isBlank()
                        || getTicketType(ticketTypeId) != null) {
                    return false;
                }

                TicketType ticketType = new TicketType(
                        ticketTypeId,
                        eventId,
                        typeName,
                        price,
                        capacity
                );

                ticketTypes.add(ticketType);
                return true;

            } catch (IllegalArgumentException e) {
                return false;
            }
        } finally {
            persistChanges();
        }
    }

    // Update ticket price
    public synchronized boolean setTicketPrice(
            String ticketTypeId, float price) {
        try {

            TicketType type = getTicketType(ticketTypeId);

            return type != null && type.updatePrice(price);
        } finally {
            persistChanges();
        }
    }

    // Update ticket capacity
    public synchronized boolean setTicketCapacity(
            String ticketTypeId, int quantity) {
        try {

            TicketType type = getTicketType(ticketTypeId);

            return type != null && type.updateCapacity(quantity);
        } finally {
            persistChanges();
        }
    }

    // Ensure ticket capacities do not exceed event capacity
    @Override
    public synchronized boolean validateTotalCapacity(
            String eventId, int eventCapacity) {

        if (eventId == null || eventCapacity < 0) {
            return false;
        }

        long totalCapacity = 0;

        for (TicketType type : ticketTypes) {
            if (eventId.equals(type.getEventId())) {
                totalCapacity += type.getCapacity();
            }
        }

        return totalCapacity <= eventCapacity;
    }

    // Get all ticket categories for an event
    @Override
    public synchronized List<TicketType> getTicketTypes(
            String eventId) {

        List<TicketType> result = new ArrayList<>();

        for (TicketType type : ticketTypes) {
            if (eventId != null
                    && eventId.equals(type.getEventId())) {
                result.add(type);
            }
        }

        return result;
    }

    // Find a ticket category by its ID
    public synchronized TicketType getTicketType(
            String ticketTypeId) {

        for (TicketType type : ticketTypes) {
            if (ticketTypeId != null
                    && ticketTypeId.equals(
                            type.getTicketTypeId())) {
                return type;
            }
        }

        return null;
    }

    // Get the ticket price
    public synchronized float getTicketPrice(
            String ticketTypeId) {

        TicketType type = getTicketType(ticketTypeId);

        if (type == null) {
            throw new IllegalArgumentException(
                    "Ticket type not found.");
        }

        return type.getPrice();
    }

    // Get the remaining ticket quantity
    @Override
    public synchronized int getAvailableQuantity(
            String ticketTypeId) {

        TicketType type = getTicketType(ticketTypeId);

        if (type == null) {
            throw new IllegalArgumentException(
                    "Ticket type not found.");
        }

        return type.getAvailableQuantity();
    }

    // Check availability
    public synchronized boolean checkTicketAvailability(
            String ticketTypeId, int quantity) {

        TicketType type = getTicketType(ticketTypeId);

        return type != null
                && type.checkAvailability(quantity);
    }

    // Temporarily hold inventory for a booking
    public synchronized boolean holdTicketInventory(
            String bookingId,
            String ticketTypeId,
            int quantity) {
        try {

            if (bookingId == null || bookingId.isBlank()
                    || quantity <= 0) {
                return false;
            }

            if (findHold(confirmedAllocations, bookingId)
                    != null) {
                return false;
            }

            TicketType type = getTicketType(ticketTypeId);

            if (type == null) {
                return false;
            }

            ArrayList<KeyValuePair<String, String>> hold =
                    findHold(bookingHolds, bookingId);

            if (hold != null) {
                for (KeyValuePair<String, String> entry : hold) {
                    if (ticketTypeId.equals(entry.getKey())) {
                        // Identical retry: do not deduct twice
                        return quantity ==
                                Integer.parseInt(entry.getValue());
                    }
                }
            }

            if (!type.decreaseAvailableQuantity(quantity)) {
                return false;
            }

            if (hold == null) {
                hold = new ArrayList<>();

                bookingHolds.add(new KeyValuePair<>(
                        bookingId, hold));
            }

            hold.add(new KeyValuePair<>(
                    ticketTypeId, String.valueOf(quantity)));

            return true;
        } finally {
            persistChanges();
        }
    }

    // Confirm a previously held allocation
    public synchronized boolean confirmTicketAllocation(
            String bookingId) {
        try {

            if (findHold(confirmedAllocations, bookingId)
                    != null) {
                return true;
            }

            ArrayList<KeyValuePair<String, String>> hold =
                    findHold(bookingHolds, bookingId);

            if (hold == null) {
                return false;
            }

            confirmedAllocations.add(
                    new KeyValuePair<>(bookingId, hold));

            removeHold(bookingHolds, bookingId);

            // Inventory was already deducted during the hold.
            return true;
        } finally {
            persistChanges();
        }
    }

    // Release pending or confirmed booking inventory
    public synchronized boolean releaseTicketInventory(
            String bookingId) {
        try {

            if (findHold(bookingHolds, bookingId) != null) {
                return releaseHold(bookingHolds, bookingId);
            }

            return releaseHold(
                    confirmedAllocations, bookingId);
        } finally {
            persistChanges();
        }
    }

    // Hold exactly one ticket for a waiting list offer
    public synchronized boolean holdInventoryForOffer(
            String offerId,
            String ticketTypeId,
            int quantity) {
        try {

            if (offerId == null || offerId.isBlank()
                    || quantity != 1) {
                return false;
            }

            ArrayList<KeyValuePair<String, String>> existing =
                    findHold(offerHolds, offerId);

            if (existing != null) {
                return existing.size() == 1
                        && ticketTypeId != null
                        && ticketTypeId.equals(
                                existing.get(0).getKey());
            }

            TicketType type = getTicketType(ticketTypeId);

            if (type == null
                    || !type.decreaseAvailableQuantity(quantity)) {
                return false;
            }

            ArrayList<KeyValuePair<String, String>> hold =
                    new ArrayList<>();

            hold.add(new KeyValuePair<>(
                    ticketTypeId, String.valueOf(quantity)));

            offerHolds.add(new KeyValuePair<>(
                    offerId, hold));

            return true;
        } finally {
            persistChanges();
        }
    }

    // Transfer an offer hold to a pending booking
    public synchronized boolean transferOfferHoldToBooking(
            String offerId, String bookingId) {
        try {

            if (bookingId == null || bookingId.isBlank()) {
                return false;
            }

            if (findHold(bookingHolds, bookingId) != null
                    || findHold(confirmedAllocations, bookingId)
                            != null) {
                return false;
            }

            ArrayList<KeyValuePair<String, String>> hold =
                    findHold(offerHolds, offerId);

            if (hold == null) {
                return false;
            }

            bookingHolds.add(new KeyValuePair<>(
                    bookingId, hold));

            removeHold(offerHolds, offerId);

            // Transfer only: do not deduct inventory again.
            return true;
        } finally {
            persistChanges();
        }
    }

    // Release inventory from a declined or expired offer
    public synchronized boolean releaseOfferHold(
            String offerId) {
        try {

            return releaseHold(offerHolds, offerId);
        } finally {
            persistChanges();
        }
    }

    // Private helper: find configuration value
    private String getConfigValue(
            ArrayList<KeyValuePair<String, String>> configs,
            String key) {

        for (KeyValuePair<String, String> entry : configs) {
            if (key.equals(entry.getKey())
                    && entry.getValue() != null) {
                return entry.getValue();
            }
        }

        throw new IllegalArgumentException(
                "Missing configuration: " + key);
    }

    // Private helper: locate a hold or allocation
    private ArrayList<KeyValuePair<String, String>> findHold(
            ArrayList<KeyValuePair<String,
                    ArrayList<KeyValuePair<String, String>>>>
                    holds,
            String id) {

        if (id == null) {
            return null;
        }

        for (KeyValuePair<String,
                ArrayList<KeyValuePair<String, String>>>
                entry : holds) {

            if (id.equals(entry.getKey())) {
                return entry.getValue();
            }
        }

        return null;
    }

    // Private helper: remove a hold or allocation
    private void removeHold(
            ArrayList<KeyValuePair<String,
                    ArrayList<KeyValuePair<String, String>>>>
                    holds,
            String id) {

        holds.removeIf(entry ->
                id != null && id.equals(entry.getKey()));
    }

    // Private helper: restore held inventory
    private boolean releaseHold(
            ArrayList<KeyValuePair<String,
                    ArrayList<KeyValuePair<String, String>>>>
                    holds,
            String id) {

        ArrayList<KeyValuePair<String, String>> hold =
                findHold(holds, id);

        if (hold == null) {
            return false;
        }

        // Validate the complete release first
        for (KeyValuePair<String, String> entry : hold) {

            TicketType type = getTicketType(entry.getKey());

            int quantity =
                    Integer.parseInt(entry.getValue());

            if (type == null || quantity <= 0
                    || quantity > type.getCapacity()
                            - type.getAvailableQuantity()) {
                return false;
            }
        }

        // Restore the allocated tickets
        for (KeyValuePair<String, String> entry : hold) {

            TicketType type = getTicketType(entry.getKey());

            type.restoreAvailableQuantity(
                    Integer.parseInt(entry.getValue()));
        }

        removeHold(holds, id);

        return true;
    }

    // Private helper: save changed records to MongoDB and delete
    // removed ones. A failed write is retried on the next change.
    private void persistChanges() {

        if (ticketTypeStore == null) {
            return;   // in-memory mode
        }

        HashSet<String> current = new HashSet<>();

        for (TicketType type : ticketTypes) {

            String key = "type:" + type.getTicketTypeId();
            current.add(key);
            String json = ticketTypeStore.toJson(type);

            if (!json.equals(KeyValuePair.valueOf(savedState, key))) {
                try {
                    ticketTypeStore.save(type);
                    KeyValuePair.put(savedState, key, json);
                } catch (RuntimeException e) {
                    System.err.println("Could not save ticket type "
                            + type.getTicketTypeId() + ": " + e.getMessage());
                    // never report an operation as done when MongoDB did not store it
                    throw new IllegalStateException("The change could not be saved to the database. Please try again.", e);
                }
            }
        }

        saveHolds(bookingHolds, "BOOKING", current);
        saveHolds(offerHolds, "OFFER", current);
        saveHolds(confirmedAllocations, "CONFIRMED", current);

        // Delete holds that no longer exist
        for (String key : KeyValuePair.keys(savedState)) {

            if (current.contains(key)) {
                continue;
            }

            try {
                if (key.startsWith("hold:")) {
                    holdStore.delete(key.substring(5));
                } else {
                    ticketTypeStore.delete(key.substring(5));
                }
                KeyValuePair.remove(savedState, key);
            } catch (RuntimeException e) {
                System.err.println("Could not delete " + key
                        + ": " + e.getMessage());
                // never report an operation as done when MongoDB did not store it
                throw new IllegalStateException("The change could not be saved to the database. Please try again.", e);
            }
        }
    }

    // Private helper: save the holds of one list
    private void saveHolds(
            ArrayList<KeyValuePair<String,
                    ArrayList<KeyValuePair<String, String>>>> holds,
            String kind,
            HashSet<String> current) {

        for (KeyValuePair<String,
                ArrayList<KeyValuePair<String, String>>> entry : holds) {

            HoldRecord r = new HoldRecord();
            r.holdId = entry.getKey();
            r.kind = kind;
            r.items = entry.getValue();

            String key = "hold:" + r.holdId;
            current.add(key);
            String json = holdStore.toJson(r);

            if (!json.equals(KeyValuePair.valueOf(savedState, key))) {
                try {
                    holdStore.save(r);
                    KeyValuePair.put(savedState, key, json);
                } catch (RuntimeException e) {
                    System.err.println("Could not save hold "
                            + r.holdId + ": " + e.getMessage());
                    // never report an operation as done when MongoDB did not store it
                    throw new IllegalStateException("The change could not be saved to the database. Please try again.", e);
                }
            }
        }
    }
}

