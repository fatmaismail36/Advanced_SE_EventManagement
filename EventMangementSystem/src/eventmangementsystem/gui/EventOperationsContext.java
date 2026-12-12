package eventmangementsystem.gui;

import eventmangementsystem.rmi.client.RemoteEventifyBackend;

import eventmangementsystem.rmi.client.AttendanceDashboardServiceClient;
import eventmangementsystem.rmi.client.BookingHistoryServiceClient;
import eventmangementsystem.rmi.client.BookingManagerClient;
import eventmangementsystem.rmi.client.CancellationManagerClient;
import eventmangementsystem.rmi.client.EntranceStaffManagerClient;
import eventmangementsystem.rmi.client.EventCatalogClient;
import eventmangementsystem.rmi.client.EventManagerClient;
import eventmangementsystem.rmi.client.EventReportGeneratorClient;
import eventmangementsystem.rmi.client.NotificationServiceClient;
import eventmangementsystem.rmi.client.ResourceAllocatorClient;
import eventmangementsystem.rmi.client.SeatReservationManagerClient;
import eventmangementsystem.rmi.client.StaffShiftSchedulerClient;
import eventmangementsystem.rmi.client.TicketInventoryManagerClient;
import eventmangementsystem.rmi.client.TicketIssuerClient;
import eventmangementsystem.rmi.client.WaitingListManagerClient;
import eventmangementsystem.rmi.client.ZoneAccessManagerClient;
import eventmangementsystem.rmi.interfaces.RemoteBookingService;
import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;
import eventmangementsystem.util.KeyValuePair;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * EventOperationsContext  (GUI helper - Rawan; integrated)
 *
 * The ONE place the Swing screens of Rawan and Andro get their services
 * from. It no longer opens MongoDB or creates managers in the GUI: every
 * accessor (eventManager(), bookingManager(), ...) returns a small client
 * object with the same method names, which calls the server with the
 * signed-in user's session. The server (EventManagementServer ->
 * ApplicationServices) owns the single shared instance of every manager,
 * the single AuthorizationService, and decides every permission. The
 * Observer pattern is kept: EventManager stays the Subject on the server;
 * a screen attached with eventManager().attach(...) is notified through the
 * server's EventChangeFeed observer.
 *
 * Connected with {@link #connectRemote(Supplier)} by the real application
 * (MainFrame after Nany's login). Session = SessionContext's session.
 *
 * Refactoring: the former in-process TEST mode (init(String), signIn,
 * useSession, server(), endpoints()) had no callers and made this GUI class
 * build the server composition root (ApplicationServices), so the gui and
 * rmi packages depended on each other. It was removed; the client now only
 * talks to the remote contracts (GUI -> client services -> remote interfaces).
 */
public final class EventOperationsContext {

    private static EventOperationsContext instance;

    private final Supplier<RemoteEventOperationsService> eventOps;
    private final Supplier<RemoteBookingService> bookings;
    private final Supplier<String> session;

    private final ResourceAllocatorClient resourceAllocator;
    private final EventManagerClient eventManager;
    private final EventCatalogClient eventCatalog;
    private final NotificationServiceClient notificationService;
    private final EntranceStaffManagerClient entranceStaffManager;
    private final StaffShiftSchedulerClient staffShiftScheduler;
    private final ZoneAccessManagerClient zoneAccessManager;
    private final AttendanceDashboardServiceClient attendanceDashboardService;
    private final EventReportGeneratorClient eventReportGenerator;
    private final TicketInventoryManagerClient ticketInventoryManager;
    private final SeatReservationManagerClient seatReservationManager;
    private final BookingManagerClient bookingManager;
    private final TicketIssuerClient ticketIssuer;
    private final WaitingListManagerClient waitingListManager;
    private final CancellationManagerClient cancellationManager;
    private final BookingHistoryServiceClient bookingHistoryService;

    private EventOperationsContext(Supplier<RemoteEventOperationsService> eventOps,
                                   Supplier<RemoteBookingService> bookings,
                                   Supplier<String> session) {
        this.eventOps = eventOps;
        this.bookings = bookings;
        this.session = session;
        resourceAllocator = new ResourceAllocatorClient(eventOps, session);
        eventManager = new EventManagerClient(eventOps, session);
        eventCatalog = new EventCatalogClient(eventOps, session);
        notificationService = new NotificationServiceClient(eventOps, session);
        entranceStaffManager = new EntranceStaffManagerClient(eventOps, session);
        staffShiftScheduler = new StaffShiftSchedulerClient(eventOps, session);
        zoneAccessManager = new ZoneAccessManagerClient(eventOps, session);
        attendanceDashboardService = new AttendanceDashboardServiceClient(eventOps, session);
        eventReportGenerator = new EventReportGeneratorClient(eventOps, session);
        ticketInventoryManager = new TicketInventoryManagerClient(bookings, session);
        seatReservationManager = new SeatReservationManagerClient(bookings, session);
        bookingManager = new BookingManagerClient(bookings, session);
        ticketIssuer = new TicketIssuerClient(bookings, session);
        waitingListManager = new WaitingListManagerClient(bookings, session);
        cancellationManager = new CancellationManagerClient(bookings, session);
        bookingHistoryService = new BookingHistoryServiceClient(bookings, session);
    }

    // ===================================================== connecting

    /**
     * The real application: connects to the RMI server found by Nany's
     * SessionContext, using its signed-in session for every call.
     */
    public static synchronized EventOperationsContext connectRemote(Supplier<String> session) {
        if (session == null) {
            throw new IllegalArgumentException("session is required");
        }
        SessionContext sc = SessionContext.get();
        instance = new EventOperationsContext(
                () -> lookup(sc::eventOperations), () -> lookup(sc::booking), session);
        // Fatma's screens use the same server and session
        EventifyBackends.install(new RemoteEventifyBackend(() -> lookup(sc::commerce),
                () -> lookup(sc::payment), session));
        return instance;
    }

    private interface Lookup<T> {
        T get() throws RemoteException;
    }

    private static <T> T lookup(Lookup<T> lookup) {
        try {
            return lookup.get();
        } catch (RemoteException e) {
            throw eventmangementsystem.rmi.client.RemoteFailure.of(e);
        }
    }

    /** The connected context. */
    public static synchronized EventOperationsContext get() {
        if (instance == null) {
            throw new IllegalStateException("Sign in through the application first (no server connection).");
        }
        return instance;
    }

    /** true once the application (or a test) connected the context. */
    public static synchronized boolean isConnected() {
        return instance != null;
    }

    /** Forgets the connection (sign-out of the application). */
    public static synchronized void disconnect() {
        if (instance != null) {
            instance.eventManager.detachAll();
            instance = null;
        }
    }

    // ===================================================== signed-in user

    private String sessionId() {
        return session.get();
    }

    private ArrayList<KeyValuePair<String, String>> access() {
        String sid = sessionId();
        if (sid == null) {
            return new ArrayList<>();
        }
        try {
            return SessionContext.get().auth().getUserAccess(sid);
        } catch (RemoteException | RuntimeException e) {
            return new ArrayList<>();
        }
    }

    /** "Full Name (ROLE1,ROLE2)" of the signed-in user, or "not signed in". */
    public String describeCurrentUser() {
        String name = null;
        String roles = "";
        for (KeyValuePair<String, String> kv : access()) {
            if ("fullName".equals(kv.getKey())) name = kv.getValue();
            if ("roles".equals(kv.getKey())) roles = kv.getValue();
        }
        return name == null ? "not signed in" : name + " (" + (roles.isBlank() ? "no role" : roles) + ")";
    }

    /** The signed-in user's ID (from the server session), or null. */
    public String currentUserId() {
        for (KeyValuePair<String, String> kv : access()) {
            if ("userId".equals(kv.getKey())) return kv.getValue();
        }
        return null;
    }

    public boolean isSignedIn() { return currentUserId() != null; }

    public ArrayList<KeyValuePair<String, String>> currentUserAccess() { return access(); }

    /** The signed-in user's permissions (empty when signed out). */
    public List<String> currentPermissions() {
        for (KeyValuePair<String, String> kv : access()) {
            if ("permissions".equals(kv.getKey()) && !kv.getValue().isBlank()) {
                return Arrays.asList(kv.getValue().split(","));
            }
        }
        return new ArrayList<>();
    }

    // ===================================================== services (client stand-ins)

    public ResourceAllocatorClient resourceAllocator() { return resourceAllocator; }
    public EventManagerClient eventManager() { return eventManager; }
    public EventCatalogClient eventCatalog() { return eventCatalog; }
    public NotificationServiceClient notificationService() { return notificationService; }
    public EntranceStaffManagerClient entranceStaffManager() { return entranceStaffManager; }
    public StaffShiftSchedulerClient staffShiftScheduler() { return staffShiftScheduler; }
    public ZoneAccessManagerClient zoneAccessManager() { return zoneAccessManager; }
    public AttendanceDashboardServiceClient attendanceDashboardService() { return attendanceDashboardService; }
    public EventReportGeneratorClient eventReportGenerator() { return eventReportGenerator; }
    public TicketInventoryManagerClient ticketInventoryManager() { return ticketInventoryManager; }
    public SeatReservationManagerClient seatReservationManager() { return seatReservationManager; }
    public BookingManagerClient bookingManager() { return bookingManager; }
    public TicketIssuerClient ticketIssuer() { return ticketIssuer; }
    public WaitingListManagerClient waitingListManager() { return waitingListManager; }
    public CancellationManagerClient cancellationManager() { return cancellationManager; }
    public BookingHistoryServiceClient bookingHistoryService() { return bookingHistoryService; }
}
