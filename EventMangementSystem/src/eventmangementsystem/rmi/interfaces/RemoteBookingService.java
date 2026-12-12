package eventmangementsystem.rmi.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

/**
 * Remote interface of the booking services (one RMI object, shared server instances).
 * Every method takes the caller's sessionId first; the acting user is always
 * derived from that session on the server.
 */
public interface RemoteBookingService extends Remote {

    boolean acceptInvitation(String sessionId, String invitationId, String attendeeId, String email) throws RemoteException;

    String createGroupBooking(String sessionId, String attendeeId, String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> details) throws RemoteException;

    List<String> createGroupInvitations(String sessionId, String bookingId, List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> inviteeDetails) throws RemoteException;

    String createPendingBooking(String sessionId, String attendeeId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> selection) throws RemoteException;

    boolean declineInvitation(String sessionId, String invitationId) throws RemoteException;

    eventmangementsystem.model.Booking getBookingDetails(String sessionId, String bookingId) throws RemoteException;

    List<eventmangementsystem.model.Booking> getEventBookings(String sessionId, String eventId) throws RemoteException;

    List<eventmangementsystem.model.GroupInvitation> getInvitationsForEmail(String sessionId, String email) throws RemoteException;

    int getPendingHoldMinutes(String sessionId) throws RemoteException;

    List<eventmangementsystem.model.Booking> getAttendeeBookings(String sessionId, String attendeeId) throws RemoteException;

    String getBookingAttendeeId(String sessionId, String bookingId) throws RemoteException;

    List<eventmangementsystem.model.Booking> viewBookingHistory(String sessionId, String attendeeId) throws RemoteException;

    boolean cancelBooking(String sessionId, String attendeeId, String bookingId) throws RemoteException;

    String getCancellationReason(String sessionId, String bookingId) throws RemoteException;

    String getCancellationStatus(String sessionId, String bookingId) throws RemoteException;

    String getRefundStatus(String sessionId, String bookingId) throws RemoteException;

    String retryRefund(String sessionId, String bookingId) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getSeatMap(String sessionId, String eventId) throws RemoteException;

    boolean registerSeat(String sessionId, String eventId, String zoneId, String seatId) throws RemoteException;

    boolean configureTicketTypes(String sessionId, String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> configs) throws RemoteException;

    int getAvailableQuantity(String sessionId, String ticketTypeId) throws RemoteException;

    eventmangementsystem.model.TicketType getTicketType(String sessionId, String ticketTypeId) throws RemoteException;

    List<eventmangementsystem.model.TicketType> getTicketTypes(String sessionId, String eventId) throws RemoteException;

    boolean setTicketCapacity(String sessionId, String ticketTypeId, int quantity) throws RemoteException;

    boolean setTicketPrice(String sessionId, String ticketTypeId, float price) throws RemoteException;

    String generateQRTicket(String sessionId, String ticketId) throws RemoteException;

    List<eventmangementsystem.model.Ticket> getReceivedQRTickets(String sessionId, String attendeeId) throws RemoteException;

    List<eventmangementsystem.model.Ticket> issueTicketsForBooking(String sessionId, String bookingId) throws RemoteException;

    String acceptOffer(String sessionId, String attendeeId, String offerId) throws RemoteException;

    boolean declineOffer(String sessionId, String attendeeId, String offerId) throws RemoteException;

    boolean expireOffer(String sessionId, String offerId) throws RemoteException;

    List<eventmangementsystem.booking.WaitingListOffer> getActiveOffers(String sessionId, String attendeeId) throws RemoteException;

    List<eventmangementsystem.booking.WaitingListOffer> getOffersForAttendee(String sessionId, String attendeeId) throws RemoteException;

    List<String> getQueue(String sessionId, String ticketTypeId) throws RemoteException;

    int getWaitingListPosition(String sessionId, String attendeeId, String ticketTypeId) throws RemoteException;

    List<String> getWaitingListsForAttendee(String sessionId, String attendeeId) throws RemoteException;

    boolean joinWaitingList(String sessionId, String attendeeId, String ticketTypeId) throws RemoteException;

    boolean leaveWaitingList(String sessionId, String attendeeId, String ticketTypeId) throws RemoteException;

    int getQueueSize(String sessionId, String ticketTypeId) throws RemoteException;

}
