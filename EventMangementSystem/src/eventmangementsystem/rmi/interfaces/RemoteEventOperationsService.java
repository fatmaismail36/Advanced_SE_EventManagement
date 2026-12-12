package eventmangementsystem.rmi.interfaces;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

/**
 * Remote interface of the eventoperations services (one RMI object, shared server instances).
 * Every method takes the caller's sessionId first; the acting user is always
 * derived from that session on the server.
 */
public interface RemoteEventOperationsService extends Remote {

    /** Remote Observer bridge: EventManager notifications after sequence number afterSeq. */
    List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> pollEventChanges(String sessionId, long afterSeq) throws RemoteException;

    Boolean cancelEvent(String sessionId, String eventId, String reason) throws RemoteException;

    String createEvent(String sessionId, String organizerId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> details) throws RemoteException;

    String duplicateEvent(String sessionId, String eventId, java.time.LocalDateTime newDate) throws RemoteException;

    int getEventCapacity(String sessionId, String eventId) throws RemoteException;

    eventmangementsystem.model.Event getEventDetails(String sessionId, String eventId) throws RemoteException;

    List<eventmangementsystem.model.Event> listOrganizerEvents(String sessionId, String organizerId) throws RemoteException;

    Boolean publishEvent(String sessionId, String eventId) throws RemoteException;

    Boolean updateEvent(String sessionId, String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> changes) throws RemoteException;

    List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> browseEvents(String sessionId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> filters) throws RemoteException;

    List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> filterEventsByCategory(String sessionId, String category) throws RemoteException;

    void rebuildIndex(String sessionId) throws RemoteException;

    List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> searchEvents(String sessionId, String query) throws RemoteException;

    int size(String sessionId) throws RemoteException;

    List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> sortEventsByDate(String sessionId, List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> events) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> viewEventDetails(String sessionId, String eventId) throws RemoteException;

    String getDeliveryChannel(String sessionId) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>>> getFailedNotifications(String sessionId) throws RemoteException;

    List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> getNotificationsForRecipient(String sessionId, String recipientId) throws RemoteException;

    int getRetryLimit(String sessionId) throws RemoteException;

    int getUnreadCount(String sessionId, String recipientId) throws RemoteException;

    Boolean markAsRead(String sessionId, String notificationId) throws RemoteException;

    Boolean retryFailedNotification(String sessionId, String notificationId) throws RemoteException;

    Boolean sendQRTicket(String sessionId, String ticketId, String attendeeId) throws RemoteException;

    Boolean allocateEquipment(String sessionId, String eventId, List<String> equipmentIds) throws RemoteException;

    Boolean allocateVenue(String sessionId, String eventId, String venueId) throws RemoteException;

    Boolean checkResourceAvailability(String sessionId, String resourceId, java.time.LocalDateTime start, java.time.LocalDateTime end) throws RemoteException;

    List<String> findAvailableEquipment(String sessionId, String equipmentType, java.time.LocalDateTime start, java.time.LocalDateTime end, int quantity) throws RemoteException;

    List<String> findAvailableVenues(String sessionId, java.time.LocalDateTime start, java.time.LocalDateTime end, int minCapacity) throws RemoteException;

    String getDeviceHolder(String sessionId, String deviceId) throws RemoteException;

    List<String> getEventEquipment(String sessionId, String eventId) throws RemoteException;

    String getEventVenue(String sessionId, String eventId) throws RemoteException;

    Boolean reallocateResource(String sessionId, String eventId, String oldResourceId, String newResourceId) throws RemoteException;

    Boolean registerEquipment(String sessionId, eventmangementsystem.model.Equipment item) throws RemoteException;

    Boolean registerVenue(String sessionId, eventmangementsystem.model.Venue venue) throws RemoteException;

    Boolean releaseEventResources(String sessionId, String eventId) throws RemoteException;

    Boolean validateResourceAllocation(String sessionId, String eventId) throws RemoteException;

    int getEntranceStaffCount(String sessionId, String eventId) throws RemoteException;

    List<String> getStaffEvents(String sessionId, String staffId) throws RemoteException;

    String getStaffStatus(String sessionId, String staffId) throws RemoteException;

    List<String> listEntranceStaffIds(String sessionId, String eventId) throws RemoteException;

    Boolean registerEntranceStaff(String sessionId, String eventId, String staffId) throws RemoteException;

    Boolean removeEntranceStaff(String sessionId, String eventId, String staffId) throws RemoteException;

    Boolean updateStaffStatus(String sessionId, String staffId, String status) throws RemoteException;

    Boolean validateStaffEligibility(String sessionId, String eventId, String staffId) throws RemoteException;

    Boolean acceptShift(String sessionId, String staffId, String shiftId) throws RemoteException;

    Boolean assignEntranceGate(String sessionId, String staffId, String gateId, String shiftId) throws RemoteException;

    String assignStaffShift(String sessionId, String staffId, String eventId, java.time.LocalDateTime start, java.time.LocalDateTime end) throws RemoteException;

    Double calculateStaffWorkload(String sessionId, String staffId) throws RemoteException;

    Boolean checkStaffAvailability(String sessionId, String staffId, java.time.LocalDateTime start, java.time.LocalDateTime end) throws RemoteException;

    List<eventmangementsystem.model.StaffShift> getEventStaffAssignments(String sessionId, String eventId) throws RemoteException;

    int getMaxHoursPerStaff(String sessionId) throws RemoteException;

    List<eventmangementsystem.model.StaffShift> getStaffSchedule(String sessionId, String staffId) throws RemoteException;

    Boolean reassignStaffShift(String sessionId, String shiftId, String newStaffId) throws RemoteException;

    Boolean validateShiftCoverage(String sessionId, String eventId) throws RemoteException;

    Boolean verifyStaffAssignment(String sessionId, String staffId, String eventId, String gateId, java.time.LocalDateTime at) throws RemoteException;

    Boolean assignTicketZoneAccess(String sessionId, String ticketTypeId, List<String> zoneIds) throws RemoteException;

    String createEventZone(String sessionId, String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> zoneData) throws RemoteException;

    List<String> getAllowedZonesForTicketType(String sessionId, String ticketTypeId) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getEventZoneGrants(String sessionId, String eventId) throws RemoteException;

    List<eventmangementsystem.model.EventZone> getEventZones(String sessionId, String eventId) throws RemoteException;

    Boolean removeEventZone(String sessionId, String eventId, String zoneId) throws RemoteException;

    Boolean removeZoneAccess(String sessionId, String ticketTypeId, String zoneId) throws RemoteException;

    Boolean updateEventZone(String sessionId, String zoneId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> changes) throws RemoteException;

    boolean isZoneAllowed(String sessionId, String ticketTypeId, String zoneId) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getEntranceGateActivity(String sessionId, String eventId) throws RemoteException;

    int getRefreshIntervalSeconds(String sessionId) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> refreshDashboard(String sessionId, String eventId) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> viewRealTimeAttendanceDashboard(String sessionId, String eventId) throws RemoteException;

    List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> getRecentCheckIns(String sessionId, String eventId) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> calculateOperationsSummary(String sessionId, String eventId) throws RemoteException;

    Boolean deleteReport(String sessionId, String reportId) throws RemoteException;

    String exportReport(String sessionId, String reportId, String format) throws RemoteException;

    String generateEventReport(String sessionId, String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> filters) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getEventPerformanceSummary(String sessionId, String eventId) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getReport(String sessionId, String reportId) throws RemoteException;

    List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> listReports(String sessionId, String eventId) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> calculateTicketSales(String sessionId, String eventId) throws RemoteException;

    ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> calculateBookingStatistics(String sessionId, String eventId) throws RemoteException;

}
