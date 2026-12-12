package eventmangementsystem.rmi;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteBookingService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

/**
 * Server endpoint of RemoteBookingService: checks the session and the per-method rule
 * (permission, event ownership, booking/ticket/invitation ownership) with the
 * ONE shared AuthorizationService, then calls the SAME manager instance from
 * ApplicationServices. Methods marked server-only in the policy table (payment
 * confirmation, ticket issue, offer fulfilment, password-reset delivery) are
 * deliberately not exposed.
 */
final class BookingRemoteEndpoint implements RemoteBookingService {

    private final ApplicationServices s;
    private final RemoteRequestGate gate;

    BookingRemoteEndpoint(ApplicationServices services, RemoteRequestGate gate) {
        this.s = services;
        this.gate = gate;
    }

    @Override
    public boolean acceptInvitation(String sessionId, String invitationId, String attendeeId, String email) {
        return gate.call(sessionId, "bookingManager.acceptInvitation", uid -> {
            gate.requirePermission(uid, "BOOK_TICKETS");
            gate.requireSelf(uid, attendeeId);
            gate.requireOwnEmail(uid, email);
            gate.requireInvitee(uid, invitationId);
            return s.bookingManager().acceptInvitation(invitationId, attendeeId, email);
        });
    }

    @Override
    public String createGroupBooking(String sessionId, String attendeeId, String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> details) {
        return gate.call(sessionId, "bookingManager.createGroupBooking", uid -> {
            gate.requirePermission(uid, "BOOK_TICKETS");
            gate.requireSelf(uid, attendeeId);
            return s.bookingManager().createGroupBooking(attendeeId, eventId, details);
        });
    }

    @Override
    public List<String> createGroupInvitations(String sessionId, String bookingId, List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> inviteeDetails) {
        return gate.call(sessionId, "bookingManager.createGroupInvitations", uid -> {
            gate.requirePermission(uid, "BOOK_TICKETS");
            gate.requireBookingOwner(uid, bookingId);
            return s.bookingManager().createGroupInvitations(bookingId, inviteeDetails);
        });
    }

    @Override
    public String createPendingBooking(String sessionId, String attendeeId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> selection) {
        return gate.call(sessionId, "bookingManager.createPendingBooking", uid -> {
            gate.requirePermission(uid, "BOOK_TICKETS");
            gate.requireSelf(uid, attendeeId);
            return s.bookingManager().createPendingBooking(attendeeId, selection);
        });
    }

    @Override
    public boolean declineInvitation(String sessionId, String invitationId) {
        return gate.call(sessionId, "bookingManager.declineInvitation", uid -> {
            gate.requireInvitee(uid, invitationId);
            return s.bookingManager().declineInvitation(invitationId);
        });
    }

    @Override
    public eventmangementsystem.model.Booking getBookingDetails(String sessionId, String bookingId) {
        return gate.call(sessionId, "bookingManager.getBookingDetails", uid -> {
            gate.requireBookingViewer(uid, bookingId);
            return s.bookingManager().getBookingDetails(bookingId);
        });
    }

    @Override
    public List<eventmangementsystem.model.Booking> getEventBookings(String sessionId, String eventId) {
        return gate.call(sessionId, "bookingManager.getEventBookings", uid -> {
            gate.requireEvent(uid, eventId, "VIEW_EVENT_REPORTS");
            return s.bookingManager().getEventBookings(eventId);
        });
    }

    @Override
    public List<eventmangementsystem.model.GroupInvitation> getInvitationsForEmail(String sessionId, String email) {
        return gate.call(sessionId, "bookingManager.getInvitationsForEmail", uid -> {
            gate.requireOwnEmail(uid, email);
            return s.bookingManager().getInvitationsForEmail(email);
        });
    }

    @Override
    public int getPendingHoldMinutes(String sessionId) {
        return gate.call(sessionId, "bookingManager.getPendingHoldMinutes", uid -> {
            return s.bookingManager().getPendingHoldMinutes();
        });
    }

    @Override
    public List<eventmangementsystem.model.Booking> getAttendeeBookings(String sessionId, String attendeeId) {
        return gate.call(sessionId, "bookingManager.getAttendeeBookings", uid -> {
            gate.requirePermission(uid, "VIEW_OWN_BOOKINGS");
            gate.requireSelf(uid, attendeeId);
            return s.bookingManager().getAttendeeBookings(attendeeId);
        });
    }

    @Override
    public String getBookingAttendeeId(String sessionId, String bookingId) {
        return gate.call(sessionId, "bookingHistoryService.getBookingAttendeeId", uid -> {
            gate.requireBookingViewer(uid, bookingId);
            return s.bookingHistoryService().getBookingAttendeeId(bookingId);
        });
    }

    @Override
    public List<eventmangementsystem.model.Booking> viewBookingHistory(String sessionId, String attendeeId) {
        return gate.call(sessionId, "bookingHistoryService.viewBookingHistory", uid -> {
            gate.requirePermission(uid, "VIEW_OWN_BOOKINGS");
            gate.requireSelf(uid, attendeeId);
            return s.bookingHistoryService().viewBookingHistory(attendeeId);
        });
    }

    @Override
    public boolean cancelBooking(String sessionId, String attendeeId, String bookingId) {
        return gate.call(sessionId, "cancellationManager.cancelBooking", uid -> {
            gate.requirePermission(uid, "CANCEL_BOOKING");
            gate.requireSelf(uid, attendeeId);
            return s.cancellationManager().cancelBooking(attendeeId, bookingId);
        });
    }

    @Override
    public String getCancellationReason(String sessionId, String bookingId) {
        return gate.call(sessionId, "cancellationManager.getCancellationReason", uid -> {
            gate.requireBookingViewer(uid, bookingId);
            return s.cancellationManager().getCancellationReason(bookingId);
        });
    }

    @Override
    public String getCancellationStatus(String sessionId, String bookingId) {
        return gate.call(sessionId, "cancellationManager.getCancellationStatus", uid -> {
            gate.requireBookingViewer(uid, bookingId);
            return s.cancellationManager().getCancellationStatus(bookingId);
        });
    }

    @Override
    public String getRefundStatus(String sessionId, String bookingId) {
        return gate.call(sessionId, "cancellationManager.getRefundStatus", uid -> {
            gate.requireBookingViewer(uid, bookingId);
            return s.cancellationManager().getRefundStatus(bookingId);
        });
    }

    @Override
    public String retryRefund(String sessionId, String bookingId) {
        return gate.call(sessionId, "cancellationManager.retryRefund", uid -> {
            gate.requirePermission(uid, "CANCEL_BOOKING");
            gate.requireBookingOwner(uid, bookingId);
            return s.cancellationManager().retryRefund(bookingId);
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getSeatMap(String sessionId, String eventId) {
        return gate.call(sessionId, "seatReservationManager.getSeatMap", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.seatReservationManager().getSeatMap(eventId);
        });
    }

    @Override
    public boolean registerSeat(String sessionId, String eventId, String zoneId, String seatId) {
        return gate.call(sessionId, "seatReservationManager.registerSeat", uid -> {
            gate.requireEvent(uid, eventId, "MANAGE_EVENTS");
            return s.seatReservationManager().registerSeat(eventId, zoneId, seatId);
        });
    }

    @Override
    public boolean configureTicketTypes(String sessionId, String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> configs) {
        return gate.call(sessionId, "ticketInventoryManager.configureTicketTypes", uid -> {
            gate.requireEvent(uid, eventId, "MANAGE_EVENTS");
            return s.ticketInventoryManager().configureTicketTypes(eventId, configs);
        });
    }

    @Override
    public int getAvailableQuantity(String sessionId, String ticketTypeId) {
        return gate.call(sessionId, "ticketInventoryManager.getAvailableQuantity", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.ticketInventoryManager().getAvailableQuantity(ticketTypeId);
        });
    }

    @Override
    public eventmangementsystem.model.TicketType getTicketType(String sessionId, String ticketTypeId) {
        return gate.call(sessionId, "ticketInventoryManager.getTicketType", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.ticketInventoryManager().getTicketType(ticketTypeId);
        });
    }

    @Override
    public List<eventmangementsystem.model.TicketType> getTicketTypes(String sessionId, String eventId) {
        return gate.call(sessionId, "ticketInventoryManager.getTicketTypes", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.ticketInventoryManager().getTicketTypes(eventId);
        });
    }

    @Override
    public boolean setTicketCapacity(String sessionId, String ticketTypeId, int quantity) {
        return gate.call(sessionId, "ticketInventoryManager.setTicketCapacity", uid -> {
            gate.requireEventOfTicketType(uid, ticketTypeId, "MANAGE_EVENTS");
            return s.ticketInventoryManager().setTicketCapacity(ticketTypeId, quantity);
        });
    }

    @Override
    public boolean setTicketPrice(String sessionId, String ticketTypeId, float price) {
        return gate.call(sessionId, "ticketInventoryManager.setTicketPrice", uid -> {
            gate.requireEventOfTicketType(uid, ticketTypeId, "MANAGE_EVENTS");
            return s.ticketInventoryManager().setTicketPrice(ticketTypeId, price);
        });
    }

    @Override
    public String generateQRTicket(String sessionId, String ticketId) {
        return gate.call(sessionId, "ticketIssuer.generateQRTicket", uid -> {
            gate.requireTicketOwner(uid, ticketId);
            return s.ticketIssuer().generateQRTicket(ticketId);
        });
    }

    @Override
    public List<eventmangementsystem.model.Ticket> getReceivedQRTickets(String sessionId, String attendeeId) {
        return gate.call(sessionId, "ticketIssuer.getReceivedQRTickets", uid -> {
            gate.requirePermission(uid, "VIEW_OWN_BOOKINGS");
            gate.requireSelf(uid, attendeeId);
            return s.ticketIssuer().getReceivedQRTickets(attendeeId);
        });
    }

    @Override
    public List<eventmangementsystem.model.Ticket> issueTicketsForBooking(String sessionId, String bookingId) {
        return gate.call(sessionId, "ticketIssuer.issueTicketsForBooking", uid -> {
            gate.requireBookingOwner(uid, bookingId);
            return s.ticketIssuer().issueTicketsForBooking(bookingId);
        });
    }

    @Override
    public String acceptOffer(String sessionId, String attendeeId, String offerId) {
        return gate.call(sessionId, "waitingListManager.acceptOffer", uid -> {
            gate.requirePermission(uid, "JOIN_WAITING_LIST");
            gate.requireSelf(uid, attendeeId);
            return s.waitingListManager().acceptOffer(attendeeId, offerId);
        });
    }

    @Override
    public boolean declineOffer(String sessionId, String attendeeId, String offerId) {
        return gate.call(sessionId, "waitingListManager.declineOffer", uid -> {
            gate.requireSelf(uid, attendeeId);
            return s.waitingListManager().declineOffer(attendeeId, offerId);
        });
    }

    @Override
    public boolean expireOffer(String sessionId, String offerId) {
        return gate.call(sessionId, "waitingListManager.expireOffer", uid -> {
            return s.waitingListManager().expireOffer(offerId);
        });
    }

    @Override
    public List<eventmangementsystem.booking.WaitingListOffer> getActiveOffers(String sessionId, String attendeeId) {
        return gate.call(sessionId, "waitingListManager.getActiveOffers", uid -> {
            gate.requireSelf(uid, attendeeId);
            return s.waitingListManager().getActiveOffers(attendeeId);
        });
    }

    @Override
    public List<eventmangementsystem.booking.WaitingListOffer> getOffersForAttendee(String sessionId, String attendeeId) {
        return gate.call(sessionId, "waitingListManager.getOffersForAttendee", uid -> {
            gate.requireSelf(uid, attendeeId);
            return s.waitingListManager().getOffersForAttendee(attendeeId);
        });
    }

    @Override
    public List<String> getQueue(String sessionId, String ticketTypeId) {
        return gate.call(sessionId, "waitingListManager.getQueue", uid -> {
            gate.requireEventOfTicketType(uid, ticketTypeId, "MANAGE_EVENTS");
            return s.waitingListManager().getQueue(ticketTypeId);
        });
    }

    @Override
    public int getWaitingListPosition(String sessionId, String attendeeId, String ticketTypeId) {
        return gate.call(sessionId, "waitingListManager.getWaitingListPosition", uid -> {
            gate.requireSelf(uid, attendeeId);
            return s.waitingListManager().getWaitingListPosition(attendeeId, ticketTypeId);
        });
    }

    @Override
    public List<String> getWaitingListsForAttendee(String sessionId, String attendeeId) {
        return gate.call(sessionId, "waitingListManager.getWaitingListsForAttendee", uid -> {
            gate.requireSelf(uid, attendeeId);
            return s.waitingListManager().getWaitingListsForAttendee(attendeeId);
        });
    }

    @Override
    public boolean joinWaitingList(String sessionId, String attendeeId, String ticketTypeId) {
        return gate.call(sessionId, "waitingListManager.joinWaitingList", uid -> {
            gate.requirePermission(uid, "JOIN_WAITING_LIST");
            gate.requireSelf(uid, attendeeId);
            return s.waitingListManager().joinWaitingList(attendeeId, ticketTypeId);
        });
    }

    @Override
    public boolean leaveWaitingList(String sessionId, String attendeeId, String ticketTypeId) {
        return gate.call(sessionId, "waitingListManager.leaveWaitingList", uid -> {
            gate.requireSelf(uid, attendeeId);
            return s.waitingListManager().leaveWaitingList(attendeeId, ticketTypeId);
        });
    }

    @Override
    public int getQueueSize(String sessionId, String ticketTypeId) {
        return gate.call(sessionId, "waitingListManager.getQueueSize", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.waitingListManager().getQueueSize(ticketTypeId);
        });
    }

}
