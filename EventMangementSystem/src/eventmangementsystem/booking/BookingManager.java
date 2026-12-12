/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.booking;

import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.event.EventManager;
import eventmangementsystem.event.NotificationService;
import eventmangementsystem.model.Booking;
import eventmangementsystem.model.Event;
import eventmangementsystem.model.BookingItem;
import eventmangementsystem.model.TicketType;
import eventmangementsystem.model.GroupInvitation;
import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.time.LocalDateTime;

public class BookingManager {

    private ArrayList<Booking> bookings =
            new ArrayList<>();

    private ArrayList<GroupInvitation> invitations =
            new ArrayList<>();

    private int pendingHoldMinutes = 15;

    private TicketInventoryManager ticketInventoryManager;

    private SeatReservationManager seatReservationManager;

    private ArrayList<KeyValuePair<String, String>>
            bookingFailures = new ArrayList<>();

    private ArrayList<KeyValuePair<String, WaitingListOffer>>
            offersByBooking = new ArrayList<>();

    private ArrayList<String> bookingsWithSeats =
            new ArrayList<>();

    // Constructor
    public BookingManager(
            TicketInventoryManager ticketInventoryManager,
            SeatReservationManager seatReservationManager) {

        this.ticketInventoryManager =
                Objects.requireNonNull(ticketInventoryManager);

        this.seatReservationManager =
                Objects.requireNonNull(seatReservationManager);
    }

    // ----- MongoDB storage (null = in-memory only) -----
    // "bookings": one document per booking, with its items, tickets
    // and group invitations inside it
    private SyncedRepository<BookingRecord> bookingStore;

    // JSON last written to MongoDB, so only changed bookings are saved
    private final ArrayList<KeyValuePair<String, String>> savedState =
            new ArrayList<>();

    // Saves a changed waiting list offer (set by WaitingListManager)
    private Consumer<WaitingListOffer> offerSaver;

    // Rawan's EventManager, to check the event status (may be null)
    private EventManager eventManager;

    // UML attribute notificationService (Rawan). Null = not connected
    // (stand-alone tests). Set once, after NotificationService exists.
    private volatile NotificationService notificationService;

    public void setNotificationService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Sends a notification AFTER a successful change. A failed message
    // never undoes the booking change; NotificationService keeps failed
    // ones for retry.
    private void notifyQuietly(java.util.function.Function<NotificationService, Boolean> send) {
        NotificationService service = notificationService;
        if (service == null) {
            return;
        }
        try {
            send.apply(service);
        } catch (RuntimeException e) {
            System.err.println("Notification failed: " + e.getMessage());
        }
    }

    /** Private storage format of "bookings". */
    private static class BookingRecord {
        String bookingId;
        Booking booking;
        String failureReason;     // from bookingFailures
        boolean withSeats;        // from bookingsWithSeats
        String offerId;           // from offersByBooking
    }

    // persistent = true: load from MongoDB now and save every change.
    // DatabaseManager.init(...) must have been called first.
    public BookingManager(
            TicketInventoryManager ticketInventoryManager,
            SeatReservationManager seatReservationManager,
            boolean persistent) {

        this(ticketInventoryManager, seatReservationManager);

        if (!persistent) {
            return;
        }

        bookingStore = new SyncedRepository<>(
                "bookings", BookingRecord.class,
                r -> r.bookingId);

        for (BookingRecord r : bookingStore.findAll()) {

            if (r.booking == null) {
                continue;
            }

            bookings.add(r.booking);

            // Same objects as inside the booking
            invitations.addAll(r.booking.getInvitations());

            if (r.failureReason != null) {
                bookingFailures.add(new KeyValuePair<>(
                        r.bookingId, r.failureReason));
            }

            if (r.withSeats) {
                bookingsWithSeats.add(r.bookingId);
            }
            // Offer links are restored by WaitingListManager
        }

        persistChanges();   // records what was loaded; writes nothing
    }

    // Create an individual booking
    public synchronized String createPendingBooking(
            String attendeeId,
            ArrayList<KeyValuePair<String, String>> selection) {
        try {

            return createBooking(
                    attendeeId,
                    getValue(selection, "eventId"),
                    selection,
                    "INDIVIDUAL"
            );
        } finally {
            persistChanges();
        }
    }

    // Create a group booking
    public synchronized String createGroupBooking(
            String attendeeId,
            String eventId,
            ArrayList<KeyValuePair<String, String>> details) {
        try {

            return createBooking(
                    attendeeId,
                    eventId,
                    details,
                    "GROUP"
            );
        } finally {
            persistChanges();
        }
    }

    // Internal booking creation
    private String createBooking(
            String attendeeId,
            String eventId,
            ArrayList<KeyValuePair<String, String>> selection,
            String bookingType) {

        if (attendeeId == null || attendeeId.isBlank()
                || eventId == null || eventId.isBlank()
                || selection == null) {
            return null;
        }

        String ticketTypeId =
                getValue(selection, "ticketTypeId");

        TicketType type =
                ticketInventoryManager.getTicketType(ticketTypeId);

        if (type == null
                || !eventId.equals(type.getEventId())) {
            return null;
        }

        // Only published events accept bookings
        if (!isEventBookable(eventId)) {
            return null;
        }

        int quantity;

        try {
            quantity = Integer.parseInt(
                    getValue(selection, "quantity"));
        } catch (NumberFormatException e) {
            return null;
        }

        if (quantity <= 0) {
            return null;
        }

        String bookingId = UUID.randomUUID().toString();

        Booking booking = new Booking(
                bookingId,
                attendeeId,
                eventId,
                bookingType
        );

        BookingItem item = new BookingItem(
                UUID.randomUUID().toString(),
                ticketTypeId,
                quantity,
                type.getPrice()
        );

        booking.addItem(item);

        String seats = getValue(selection, "seatIds");

        String[] selectedSeats = null;

        if (seats != null && !seats.isBlank()) {

            selectedSeats = seats.split(",", -1);

            if (selectedSeats.length != quantity) {
                return null;
            }

            for (int i = 0; i < selectedSeats.length; i++) {

                selectedSeats[i] = selectedSeats[i].trim();

                if (!selectedSeats[i].startsWith(eventId + ":")) {
                    return null;
                }

                for (int j = 0; j < i; j++) {
                    if (selectedSeats[i].equals(selectedSeats[j])) {
                        return null;
                    }
                }
            }
        }

        // Hold ticket inventory
        if (!ticketInventoryManager.holdTicketInventory(
                bookingId, ticketTypeId, quantity)) {

            return null;
        }

        // Reserve selected seats if required
        if (selectedSeats != null) {

            for (String seat : selectedSeats) {

                if (!seatReservationManager.reserveSpecificSeat(
                        bookingId, seat)) {

                    seatReservationManager.releaseSeatReservation(
                            bookingId);

                    ticketInventoryManager.releaseTicketInventory(
                            bookingId);

                    return null;
                }
            }

            bookingsWithSeats.add(bookingId);
        }

        bookings.add(booking);

        return bookingId;
    }

    // Create a booking from an accepted waiting list offer
    public synchronized String createPendingBookingFromOffer(
            WaitingListOffer offer) {
        try {

            if (offer == null) {
                return null;
            }

            synchronized (offer) {

                if (offer.isExpired()
                        || !"AWAITING_PAYMENT".equals(offer.getStatus())) {

                    return null;
                }

                if (offer.getBookingId() != null) {

                    Booking existing =
                            getBookingDetails(offer.getBookingId());

                    return existing != null
                            && "PENDING".equals(existing.getStatus())
                            ? existing.getBookingId() : null;
                }

                TicketType type =
                        ticketInventoryManager.getTicketType(
                                offer.getTicketTypeId());

                if (type == null) {
                    return null;
                }

                String bookingId =
                        UUID.randomUUID().toString();

                Booking booking = new Booking(
                        bookingId,
                        offer.getAttendeeId(),
                        type.getEventId(),
                        "INDIVIDUAL"
                );

                booking.addItem(new BookingItem(
                        UUID.randomUUID().toString(),
                        type.getTicketTypeId(),
                        1,
                        type.getPrice()
                ));

                // Transfer the existing hold.
                // Do not reserve another ticket.
                if (!ticketInventoryManager.transferOfferHoldToBooking(
                        offer.getOfferId(), bookingId)) {

                    return null;
                }

                try {
                    offer.setBookingId(bookingId);
                } catch (IllegalStateException e) {

                    ticketInventoryManager.releaseTicketInventory(
                            bookingId);

                    return null;
                }

                bookings.add(booking);

                offersByBooking.add(new KeyValuePair<>(
                        bookingId, offer));

                return bookingId;
            }
        } finally {
            persistChanges();
        }
    }

    // Confirm a booking after verified payment
    public synchronized boolean confirmBooking(
            String bookingId, String paymentStatus) {
        try {

            Booking booking = getBookingDetails(bookingId);

            // "SUCCESSFUL" is Fatma's Payment.SUCCESSFUL (CheckoutService);
            // "SUCCESS" is kept for the existing callers and tests.
            if (booking == null
                    || !("SUCCESS".equalsIgnoreCase(paymentStatus)
                    || "SUCCESSFUL".equalsIgnoreCase(paymentStatus))) {

                return false;
            }

            if ("CONFIRMED".equals(booking.getStatus())) {
                return true;
            }

            if (!"PENDING".equals(booking.getStatus())) {
                return false;
            }

            if (isBookingExpired(booking)) {

                recordBookingFailure(
                        bookingId, "Booking hold expired.");

                return false;
            }

            WaitingListOffer offer = findOffer(bookingId);

            if (offer != null
                    && (offer.isExpired()
                    || !"AWAITING_PAYMENT".equals(offer.getStatus()))) {

                recordBookingFailure(
                        bookingId, "Waiting list offer is inactive.");

                return false;
            }

            // Confirm the existing inventory allocation
            if (!ticketInventoryManager.confirmTicketAllocation(
                    bookingId)) {

                return false;
            }

            // Confirm seats only when seats were selected
            if (bookingsWithSeats.contains(bookingId)) {

                if (!seatReservationManager.confirmSeatReservation(
                        bookingId)) {

                    recordBookingFailure(
                            bookingId, "Seat reservation expired.");

                    return false;
                }
            }

            boolean confirmed = booking.confirm();

            if (confirmed) {
                notifyQuietly(n -> n.sendBookingConfirmation(bookingId));
            }

            return confirmed;
        } finally {
            persistChanges();
        }
    }

    // Find a booking by ID
    public synchronized Booking getBookingDetails(
            String bookingId) {

        if (bookingId == null) {
            return null;
        }

        for (Booking booking : bookings) {

            if (bookingId.equals(booking.getBookingId())) {
                return booking;
            }
        }

        return null;
    }

    // Basic ownership verification
    public synchronized boolean verifyBookingAccess(
            String userId,
            String bookingId,
            String action) {

        Booking booking = getBookingDetails(bookingId);

        if (booking == null
                || action == null
                || action.isBlank()) {

            return false;
        }

        // Full role and permission checks will be
        // integrated with AuthorizationService.
        return booking.isOwnedBy(userId);
    }

    // Retrieve all bookings for an event
    public synchronized List<Booking> getEventBookings(
            String eventId) {

        List<Booking> result = new ArrayList<>();

        for (Booking booking : bookings) {

            if (eventId != null
                    && eventId.equals(booking.getEventId())) {

                result.add(booking);
            }
        }

        return result;
    }

    // Update a pending booking status
    public synchronized boolean updateBookingStatus(
            String bookingId, String action) {
        try {

            Booking booking = getBookingDetails(bookingId);

            if (booking == null || action == null) {
                return false;
            }

            if ("CANCEL".equalsIgnoreCase(action)
                    && "PENDING".equals(booking.getStatus())) {

                if (!booking.cancel()) {
                    return false;
                }

                ticketInventoryManager.releaseTicketInventory(
                        bookingId);

                seatReservationManager.releaseSeatReservation(
                        bookingId);

                WaitingListOffer offer = findOffer(bookingId);

                if (offer != null) {
                    if (offer.isExpired()) {
                        offer.expire();
                    } else {
                        offer.decline();
                    }
                }

                return true;
            }

            if ("FAIL".equalsIgnoreCase(action)) {

                return recordBookingFailure(
                        bookingId, "Booking failed.");
            }

            // Fatma's CheckoutService asks before taking payment: only a
            // PENDING booking whose hold has not ended (and whose waiting-list
            // offer, if any, is still awaiting payment) may be checked out.
            // The booking stays PENDING; it is confirmed only after payment.
            if ("START_CHECKOUT".equalsIgnoreCase(action)) {

                if (!"PENDING".equals(booking.getStatus())
                        || isBookingExpired(booking)) {
                    return false;
                }

                WaitingListOffer offer = findOffer(bookingId);

                return offer == null
                        || (!offer.isExpired()
                        && "AWAITING_PAYMENT".equals(offer.getStatus()));
            }

            // The checkout was cancelled: nothing to change, the booking
            // keeps its hold until it ends (or the attendee cancels it).
            if ("CANCEL_CHECKOUT".equalsIgnoreCase(action)) {

                return "PENDING".equals(booking.getStatus());
            }

            // Confirmed booking cancellation will be
            // handled by CancellationManager.
            return false;
        } finally {
            persistChanges();
        }
    }

    // Record a booking failure and release resources
    public synchronized boolean recordBookingFailure(
            String bookingId, String reason) {
        try {

            Booking booking = getBookingDetails(bookingId);

            if (booking == null
                    || !booking.markFailed(reason)) {

                return false;
            }

            bookingFailures.add(new KeyValuePair<>(
                    bookingId, reason));

            ticketInventoryManager.releaseTicketInventory(
                    bookingId);

            seatReservationManager.releaseSeatReservation(
                    bookingId);

            WaitingListOffer offer = findOffer(bookingId);

            if (offer != null) {

                if (offer.isExpired()) {
                    offer.expire();
                } else {
                    offer.decline();
                }
            }

            return true;
        } finally {
            persistChanges();
        }
    }

    /** true when the attendee chose seats for this booking (checkout finalisation). */
    public synchronized boolean hasSeatSelection(String bookingId) {
        return bookingId != null && bookingsWithSeats.contains(bookingId);
    }

    /** The waiting-list offer this booking was created for, or null (used by checkout finalisation). */
    public synchronized String getWaitingListOfferId(String bookingId) {
        WaitingListOffer offer = bookingId == null ? null : findOffer(bookingId);
        return offer == null ? null : offer.getOfferId();
    }

    // Find an associated waiting list offer
    private WaitingListOffer findOffer(String bookingId) {

        for (KeyValuePair<String, WaitingListOffer> entry
                : offersByBooking) {

            if (entry.getKey().equals(bookingId)) {
                return entry.getValue();
            }
        }

        return null;
    }

    // Check booking hold expiration
    private boolean isBookingExpired(Booking booking) {

        return !LocalDateTime.now().isBefore(
                booking.getBookingDate()
                        .plusMinutes(pendingHoldMinutes));
    }

    // Read a value from a KeyValuePair list
    private String getValue(
            ArrayList<KeyValuePair<String, String>> details,
            String key) {

        if (details == null) {
            return null;
        }

        for (KeyValuePair<String, String> entry : details) {

            if (entry != null
                    && key.equals(entry.getKey())) {

                return entry.getValue();
            }
        }

        return null;
   
    }
    
public synchronized List<Booking> getAttendeeBookings(
        String attendeeId) {

    List<Booking> result = new ArrayList<>();

    for (Booking booking : bookings) {

        if (attendeeId != null
                && attendeeId.equals(booking.getAttendeeId())) {

            result.add(booking);
        }
    }

    return result;
}

    // Invitations addressed to one e-mail (any case), for the
    // "Invitations sent to me" list on the My Bookings screen.
    public synchronized List<GroupInvitation> getInvitationsForEmail(
            String email) {

        List<GroupInvitation> result = new ArrayList<>();

        if (email == null || email.isBlank()) {
            return result;
        }

        for (GroupInvitation invitation : invitations) {

            if (invitation.isAddressedTo(email)) {
                result.add(invitation);
            }
        }

        return result;
    }

    // Retrieve invitation IDs for a booking
    public synchronized List<String> getInvitationIds(
            String bookingId) {

        List<String> result = new ArrayList<>();

        for (GroupInvitation invitation : invitations) {

            if (bookingId != null
                    && bookingId.equals(invitation.getBookingId())) {

                result.add(invitation.getInvitationId());
            }
        }

        return result;
    }

    // Retrieve invitation statuses for a booking
    public synchronized List<GroupInvitation> getInvitationStatus(
            String bookingId) {

        List<GroupInvitation> result = new ArrayList<>();

        for (GroupInvitation invitation : invitations) {

            if (bookingId != null
                    && bookingId.equals(invitation.getBookingId())) {

                result.add(invitation);
            }
        }

        return result;
    }

    public synchronized List<String> createGroupInvitations(
            String bookingId,
            List<ArrayList<KeyValuePair<String, String>>> inviteeDetails) {
        try {

            List<String> invitationIds = new ArrayList<>();

            Booking booking = getBookingDetails(bookingId);

            if (booking == null
                    || !"GROUP".equals(booking.getBookingType())
                    || !"CONFIRMED".equals(booking.getStatus())
                    || inviteeDetails == null) {

                return invitationIds;
            }

            for (ArrayList<KeyValuePair<String, String>> details
                    : inviteeDetails) {

                String email = getValue(details, "email");

                // Skip missing or clearly invalid email addresses
                if (email == null || email.isBlank()
                        || !email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                    continue;
                }

                // Retry protection: this email already has a
                // pending or accepted invitation for this booking
                boolean emailAlreadyInvited = false;

                for (GroupInvitation existing : invitations) {

                    if (bookingId.equals(existing.getBookingId())
                            && existing.isAddressedTo(email)
                            && !"DECLINED".equals(existing.getStatus())) {

                        emailAlreadyInvited = true;
                        break;
                    }
                }

                if (emailAlreadyInvited) {
                    continue;
                }

                for (eventmangementsystem.model.Ticket ticket
                        : booking.getTickets()) {

                    if (!ticket.isValid()
                            || ticket.getAttendeeId() != null) {
                        continue;
                    }

                    boolean alreadyInvited = false;

                    for (GroupInvitation existing : invitations) {

                        if (bookingId.equals(existing.getBookingId())
                                && ticket.getTicketId().equals(
                                        existing.getTicketId())
                                && !"DECLINED".equals(
                                        existing.getStatus())) {

                            alreadyInvited = true;
                            break;
                        }
                    }

                    if (alreadyInvited) {
                        continue;
                    }

                    String invitationId =
                            UUID.randomUUID().toString();

                    GroupInvitation invitation =
                            new GroupInvitation(
                                    invitationId,
                                    bookingId,
                                    ticket.getTicketId(),
                                    email);

                    booking.addInvitation(invitation);
                    invitations.add(invitation);
                    invitationIds.add(invitationId);

                    notifyQuietly(n -> n.sendGroupInvitation(invitationId));

                    break;
                }
            }

            return invitationIds;
        } finally {
            persistChanges();
        }
    }

    public synchronized boolean assignTicketToAttendee(
            String bookingId,
            String ticketId,
            ArrayList<KeyValuePair<String, String>> inviteeDetails) {
        try {

            Booking booking = getBookingDetails(bookingId);

            if (booking == null
                    || !"CONFIRMED".equals(booking.getStatus())
                    || !"GROUP".equals(booking.getBookingType())
                    || ticketId == null
                    || inviteeDetails == null) {

                return false;
            }

            String attendeeId =
                    getValue(inviteeDetails, "attendeeId");

            String email =
                    getValue(inviteeDetails, "email");

            if (attendeeId == null || attendeeId.isBlank()
                    || email == null || email.isBlank()) {

                return false;
            }

            // Find the pending invitation for this ticket and email,
            // then use the same rules as acceptInvitation()
            for (GroupInvitation invitation : invitations) {

                if (bookingId.equals(invitation.getBookingId())
                        && ticketId.equals(invitation.getTicketId())
                        && "PENDING".equals(invitation.getStatus())
                        && invitation.isAddressedTo(email)) {

                    return acceptInvitation(
                            invitation.getInvitationId(),
                            attendeeId,
                            email);
                }
            }

            return false;
        } finally {
            persistChanges();
        }
    }

    // Accept an invitation and assign its ticket.
    // attendeeId and email must come from the authenticated
    // session (AuthorizationService), never from client input.
    public synchronized boolean acceptInvitation(
            String invitationId,
            String attendeeId,
            String email) {
        try {

            if (invitationId == null || invitationId.isBlank()
                    || attendeeId == null || attendeeId.isBlank()
                    || email == null || email.isBlank()) {

                return false;
            }

            GroupInvitation invitation = null;

            for (GroupInvitation existing : invitations) {

                if (invitationId.equals(existing.getInvitationId())) {
                    invitation = existing;
                    break;
                }
            }

            // Only the intended recipient may respond
            if (invitation == null
                    || !invitation.isAddressedTo(email)) {

                return false;
            }

            // Identical retry: already accepted by this attendee
            if ("ACCEPTED".equals(invitation.getStatus())) {
                return attendeeId.equals(
                        invitation.getAcceptedByAttendeeId());
            }

            if (!"PENDING".equals(invitation.getStatus())) {
                return false;
            }

            Booking booking =
                    getBookingDetails(invitation.getBookingId());

            if (booking == null
                    || !"GROUP".equals(booking.getBookingType())
                    || !"CONFIRMED".equals(booking.getStatus())) {

                return false;
            }

            eventmangementsystem.model.Ticket target = null;

            for (eventmangementsystem.model.Ticket ticket
                    : booking.getTickets()) {

                // One ticket per person in the same group booking
                if (ticket.isValid()
                        && attendeeId.equals(ticket.getAttendeeId())) {

                    return false;
                }

                if (ticket.getTicketId().equals(
                        invitation.getTicketId())) {

                    target = ticket;
                }
            }

            // Ticket must still be valid and unassigned
            if (target == null
                    || !target.isValid()
                    || target.getAttendeeId() != null) {

                return false;
            }

            // All checks passed: assign the ticket, then
            // record the acceptance on the invitation
            if (!target.assignToAttendee(attendeeId)) {
                return false;
            }

            return invitation.accept(attendeeId);
        } finally {
            persistChanges();
        }
    }

    public synchronized boolean declineInvitation(
            String invitationId) {
        try {

            if (invitationId == null
                    || invitationId.isBlank()) {

                return false;
            }

            for (GroupInvitation invitation : invitations) {

                if (invitationId.equals(
                        invitation.getInvitationId())) {

                    Booking booking = getBookingDetails(
                            invitation.getBookingId());

                    if (booking == null
                            || !"CONFIRMED".equals(
                                    booking.getStatus())) {

                        return false;
                    }

                    return invitation.decline();
                }
            }

            return false;
        } finally {
            persistChanges();
        }
    }

    // How many minutes a PENDING booking holds its tickets (shown as a
    // countdown on the Book Tickets screen).
    public int getPendingHoldMinutes() {
        return pendingHoldMinutes;
    }

    // Connect Rawan's EventManager (UML dependency BookingManager ->
    // EventManager). Without it, event status is not checked.
    public synchronized void setEventManager(EventManager eventManager) {
        this.eventManager = eventManager;
    }

    // True if the event may take new bookings: it exists and is
    // PUBLISHED (not draft, cancelled, completed or archived)
    synchronized boolean isEventBookable(String eventId) {

        if (eventManager == null) {
            return true;   // stand-alone mode (unit tests)
        }

        try {
            Event event = eventManager.getEventDetails(eventId);
            return event != null
                    && Event.PUBLISHED.equals(event.getStatus());
        } catch (RuntimeException e) {
            System.err.println("Could not read event " + eventId
                    + ": " + e.getMessage());
            return false;
        }
    }

    // ----- Package helpers used by the other booking classes -----

    // All bookings (TicketIssuer rebuilds its ticket list from them)
    synchronized List<Booking> getAllBookings() {
        return new ArrayList<>(bookings);
    }

    // Re-link a booking to its offer after a restart
    synchronized void linkOffer(
            String bookingId, WaitingListOffer offer) {

        if (bookingId != null && offer != null
                && findOffer(bookingId) == null) {

            offersByBooking.add(new KeyValuePair<>(bookingId, offer));
        }
    }

    // WaitingListManager saves offers that BookingManager changes
    synchronized void setOfferSaver(Consumer<WaitingListOffer> saver) {
        this.offerSaver = saver;
    }

    // Save changed bookings (and their linked offers) to MongoDB.
    // Also called by TicketIssuer and CancellationManager after they
    // change a booking. A failed write is retried on the next change.
    synchronized void persistChanges() {

        if (offerSaver != null) {
            for (KeyValuePair<String, WaitingListOffer> entry
                    : offersByBooking) {
                offerSaver.accept(entry.getValue());
            }
        }

        if (bookingStore == null) {
            return;   // in-memory mode
        }

        for (Booking booking : bookings) {

            BookingRecord r = new BookingRecord();
            r.bookingId = booking.getBookingId();
            r.booking = booking;
            r.withSeats = bookingsWithSeats.contains(r.bookingId);

            for (KeyValuePair<String, String> failure : bookingFailures) {
                if (failure.getKey().equals(r.bookingId)) {
                    r.failureReason = failure.getValue();
                }
            }

            WaitingListOffer offer = findOffer(r.bookingId);
            r.offerId = offer == null ? null : offer.getOfferId();

            String json = bookingStore.toJson(r);

            if (!json.equals(KeyValuePair.valueOf(savedState, r.bookingId))) {
                try {
                    bookingStore.save(r);
                    KeyValuePair.put(savedState, r.bookingId, json);
                } catch (RuntimeException e) {
                    System.err.println("Could not save booking "
                            + r.bookingId + ": " + e.getMessage());
                    // never report an operation as done when MongoDB did not store it
                    throw new IllegalStateException("The change could not be saved to the database. Please try again.", e);
                }
            }
        }
    }
}
