package eventmangementsystem.rmi;

import eventmangementsystem.analytics.AttendanceDashboardService;
import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.analytics.EventReportGenerator;
import eventmangementsystem.analytics.SystemHealthMonitor;
import eventmangementsystem.auth.AuthorizationService;
import eventmangementsystem.auth.RolePermissionManager;
import eventmangementsystem.auth.UserAccountManager;
import eventmangementsystem.booking.BookingHistoryService;
import eventmangementsystem.booking.BookingManager;
import eventmangementsystem.booking.CancellationManager;
import eventmangementsystem.booking.SeatReservationManager;
import eventmangementsystem.booking.TicketInventoryManager;
import eventmangementsystem.booking.TicketIssuer;
import eventmangementsystem.booking.WaitingListManager;
import eventmangementsystem.checkin.CheckInManager;
import eventmangementsystem.checkin.IssuedCacheRegistry;
import eventmangementsystem.checkin.IssuedTicketDirectory;
import eventmangementsystem.checkin.SuspiciousActivityDetector;
import eventmangementsystem.checkin.TicketValidator;
import eventmangementsystem.checkin.ZonePermissionValidator;
import eventmangementsystem.db.AuditLogRepository;
import eventmangementsystem.db.DatabaseManager;
import eventmangementsystem.db.RolePermissionRepository;
import eventmangementsystem.db.UserRepository;
import eventmangementsystem.event.EventCatalog;
import eventmangementsystem.event.EventManager;
import eventmangementsystem.event.NotificationService;
import eventmangementsystem.payment.CheckoutService;
import eventmangementsystem.payment.EarlyBirdDiscountStrategy;
import eventmangementsystem.payment.GroupDiscountStrategy;
import eventmangementsystem.payment.PaymentProcessor;
import eventmangementsystem.payment.PaymentRecordsRepository;
import eventmangementsystem.payment.PromotionManager;
import eventmangementsystem.payment.PromotionRule;
import eventmangementsystem.payment.VoucherDiscountStrategy;
import eventmangementsystem.staff.EntranceStaffManager;
import eventmangementsystem.staff.ResourceAllocator;
import eventmangementsystem.staff.StaffShiftScheduler;
import eventmangementsystem.staff.ZoneAccessManager;
import java.util.function.BiPredicate;

/**
 * THE server composition root (integration infrastructure).
 *
 * Builds exactly ONE instance of every stateful application service and
 * connects them, using each class's own constructor and connect/set methods.
 * EventManagementServer creates one ApplicationServices and every remote
 * endpoint receives the same objects, so all of them share one
 * AuthorizationService (one session table), one AuditLogService, one
 * BookingManager, and so on. The Swing client never builds any of these.
 *
 * The construction order and wiring were moved here from the former
 * client-side EventOperationsContext (Rawan/Andro wiring) and from the
 * former EventManagementServer constructor (Nany's security services and
 * Zeinab's check-in facade). Fatma's payment subsystem is wired here for
 * the first time (CheckoutService <-> PaymentProcessor via
 * setCheckoutHandler, decision P04).
 *
 * Every security-aware manager is connected with RequestSession.SUPPLIER:
 * the session of the remote request on the current thread.
 */
public final class ApplicationServices {

    /** Environment variable holding the ticket QR signing key (server only). */
    public static final String QR_KEY_REFERENCE = "QR_SIGNING_KEY";

    /** How long a checkout may wait for payment (CheckoutService). */
    public static final int PAYMENT_TIMEOUT_SECONDS = 900;

    // ----- Nany: security, audit, monitoring -----
    private final AuditLogService auditLogService;
    private final UserAccountManager userAccountManager;
    private final RolePermissionManager rolePermissionManager;
    private final AuthorizationService authorizationService;
    private final SuspiciousActivityDetector suspiciousActivityDetector;
    private final SystemHealthMonitor systemHealthMonitor;

    // ----- Rawan: events, staff, resources, reporting -----
    private final ResourceAllocator resourceAllocator;
    private final EventManager eventManager;
    private final EventCatalog eventCatalog;
    private final NotificationService notificationService;
    private final EventChangeFeed eventChangeFeed;
    private final EntranceStaffManager entranceStaffManager;
    private final StaffShiftScheduler staffShiftScheduler;
    private final ZoneAccessManager zoneAccessManager;
    private final AttendanceDashboardService attendanceDashboardService;
    private final EventReportGenerator eventReportGenerator;

    // ----- Andro: booking -----
    private final TicketInventoryManager ticketInventoryManager;
    private final SeatReservationManager seatReservationManager;
    private final BookingManager bookingManager;
    private final TicketIssuer ticketIssuer;
    private final WaitingListManager waitingListManager;
    private final CancellationManager cancellationManager;
    private final BookingHistoryService bookingHistoryService;

    // ----- Fatma: promotions, checkout, payments -----
    private final PromotionManager promotionManager;
    private final PaymentProcessor paymentProcessor;
    private final CheckoutService checkoutService;
    private final PaymentRecordsRepository paymentRecordsRepository;
    private final PaymentRemoteAdapter paymentRemoteAdapter;

    // ----- Zeinab: check-in -----
    private final CheckInManager checkInManager;
    private final CheckInRemoteFacade checkInRemoteFacade;

    private final java.util.concurrent.ScheduledExecutorService maintenance;

    /**
     * @param resetTokenDelivery how password-reset tokens are delivered; return
     *        false when no secure channel exists (recovery is then unavailable)
     */
    public ApplicationServices(DatabaseManager databaseManager,
                               BiPredicate<String, String> resetTokenDelivery) {
        if (databaseManager == null) {
            throw new IllegalArgumentException("DatabaseManager is required.");
        }
        if (System.getenv(QR_KEY_REFERENCE) == null || System.getenv(QR_KEY_REFERENCE).isBlank()) {
            throw new IllegalStateException("Configuration error: the " + QR_KEY_REFERENCE
                    + " environment variable (ticket QR signing key) is not set on the server.");
        }

        // 1. Nany: audit, accounts, roles
        auditLogService = new AuditLogService("EventManagementServer", 90, new AuditLogRepository());
        userAccountManager = new UserAccountManager(auditLogService, resetTokenDelivery, new UserRepository());
        rolePermissionManager = new RolePermissionManager(userAccountManager, new RolePermissionRepository());

        // 2. Rawan: events and the Observer wiring
        resourceAllocator = new ResourceAllocator();
        eventManager = new EventManager(resourceAllocator);
        eventCatalog = new EventCatalog(eventManager);
        notificationService = new NotificationService();
        eventManager.attach(eventCatalog);            // Observer
        eventManager.attach(notificationService);     // Observer
        eventChangeFeed = new EventChangeFeed();
        eventManager.attach(eventChangeFeed);         // Observer (remote clients poll it)

        // 3. Nany: ONE AuthorizationService. Event-specific rule: the event's
        //    organizer, or a SUPER_ADMIN (formerly configured only on the client).
        AuthorizationService.EventAccessChecker eventAccess = (userId, eventId, action) ->
                userId != null && (userId.equals(eventManager.getEventOrganizerId(eventId))
                        || rolePermissionManager.getUserRoles(userId).contains("SUPER_ADMIN"));
        authorizationService = new AuthorizationService(userAccountManager, rolePermissionManager,
                auditLogService, eventAccess, 30, 5, 15);
        eventManager.connectSecurity(authorizationService, RequestSession.SUPPLIER);
        resourceAllocator.connectSecurity(authorizationService, RequestSession.SUPPLIER);

        // 4. Andro: booking side (persistent, authoritative database)
        ticketInventoryManager = new TicketInventoryManager(true);
        seatReservationManager = new SeatReservationManager(true);
        bookingManager = new BookingManager(ticketInventoryManager, seatReservationManager, true);
        bookingManager.setEventManager(eventManager);
        ticketIssuer = new TicketIssuer(bookingManager, QR_KEY_REFERENCE);
        waitingListManager = new WaitingListManager(bookingManager, ticketInventoryManager, true);
        cancellationManager = new CancellationManager(bookingManager, ticketInventoryManager,
                seatReservationManager, ticketIssuer, waitingListManager, true);
        bookingHistoryService = new BookingHistoryService(bookingManager);
        eventManager.connectBookingServices(ticketInventoryManager, cancellationManager);
        eventCatalog.connectTicketInventory(ticketInventoryManager);
        notificationService.connectBookingHistory(bookingHistoryService);
        bookingManager.setNotificationService(notificationService);
        cancellationManager.setNotificationService(notificationService);
        waitingListManager.setNotificationService(notificationService);

        // 5. Rawan: staff, zones, attendance, reports
        entranceStaffManager = new EntranceStaffManager(eventManager, userAccountManager);
        entranceStaffManager.connectSecurity(authorizationService, RequestSession.SUPPLIER);
        staffShiftScheduler = new StaffShiftScheduler(entranceStaffManager, eventManager);
        staffShiftScheduler.connectSecurity(authorizationService, RequestSession.SUPPLIER);
        zoneAccessManager = new ZoneAccessManager(eventManager);
        zoneAccessManager.connectSecurity(authorizationService, RequestSession.SUPPLIER);
        zoneAccessManager.connectTicketInventory(ticketInventoryManager);
        attendanceDashboardService = new AttendanceDashboardService(eventManager);
        attendanceDashboardService.connectSecurity(authorizationService, RequestSession.SUPPLIER);
        eventReportGenerator = new EventReportGenerator(eventManager, attendanceDashboardService,
                staffShiftScheduler, resourceAllocator);
        eventReportGenerator.connectBookingServices(bookingManager, ticketInventoryManager, waitingListManager);
        eventReportGenerator.connectSecurity(authorizationService, RequestSession.SUPPLIER);

        // 6. Nany: Chain of Responsibility + health monitoring
        suspiciousActivityDetector = new SuspiciousActivityDetector(auditLogService);
        systemHealthMonitor = new SystemHealthMonitor(auditLogService, databaseManager, 2000);
        systemHealthMonitor.restoreActiveAlerts();

        // 7. Fatma: Strategy pattern + checkout + payment (Remote Adapter)
        promotionManager = new PromotionManager(bookingManager, false);
        promotionManager.registerDiscountStrategy(PromotionRule.TYPE_EARLY_BIRD, new EarlyBirdDiscountStrategy());
        promotionManager.registerDiscountStrategy(PromotionRule.TYPE_GROUP, new GroupDiscountStrategy());
        promotionManager.registerDiscountStrategy(PromotionRule.TYPE_VOUCHER, new VoucherDiscountStrategy());
        paymentProcessor = new PaymentProcessor("SimulatedGateway", "simulated://local", auditLogService);
        checkoutService = new CheckoutService(bookingManager, paymentProcessor, promotionManager,
                ticketInventoryManager, seatReservationManager, ticketIssuer, notificationService,
                waitingListManager, authorizationService, PAYMENT_TIMEOUT_SECONDS);
        paymentProcessor.setCheckoutHandler(checkoutService);   // breaks the construction cycle (P04)
        paymentRecordsRepository = new PaymentRecordsRepository();
        paymentRemoteAdapter = new PaymentRemoteAdapter(paymentProcessor, authorizationService, bookingManager);
        cancellationManager.connectPaymentProcessor(paymentProcessor);
        eventReportGenerator.connectPaymentServices(paymentProcessor, paymentRecordsRepository);

        // 8. Zeinab: check-in Remote Facade (Template Method processes inside),
        //    connected to the SAME audit log, detector and online services.
        checkInManager = CheckInManager.usingSharedDatabase();
        checkInRemoteFacade = new CheckInRemoteFacade(checkInManager,
                new TicketValidator(QR_KEY_REFERENCE), new ZonePermissionValidator());
        checkInRemoteFacade.connectAuditServices(auditLogService, suspiciousActivityDetector);
        checkInRemoteFacade.connectOnlineServices(authorizationService, entranceStaffManager,
                staffShiftScheduler, eventManager, zoneAccessManager,
                new IssuedTicketDirectory(), new IssuedCacheRegistry());
        attendanceDashboardService.connectCheckInManager(checkInManager);

        // 9. Server timers: waiting-list offers expire on time (State pattern
        //    OFFERED/AWAITING_PAYMENT -> EXPIRED) even when no client is open.
        maintenance = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ems-maintenance");
            t.setDaemon(true);
            return t;
        });
        maintenance.scheduleWithFixedDelay(() -> {
            try {
                waitingListManager.expireDueOffers();
            } catch (RuntimeException e) {
                System.err.println("[maintenance] offer expiry failed: " + e.getMessage());
            }
        }, 30, 30, java.util.concurrent.TimeUnit.SECONDS);
    }

    /** Stops the server timers (EventManagementServer.stopServer). */
    public void shutdown() {
        maintenance.shutdownNow();
    }

    // ----- getters (one shared instance each) -----
    public AuditLogService auditLogService() { return auditLogService; }
    public UserAccountManager userAccountManager() { return userAccountManager; }
    public RolePermissionManager rolePermissionManager() { return rolePermissionManager; }
    public AuthorizationService authorizationService() { return authorizationService; }
    public SuspiciousActivityDetector suspiciousActivityDetector() { return suspiciousActivityDetector; }
    public SystemHealthMonitor systemHealthMonitor() { return systemHealthMonitor; }
    public ResourceAllocator resourceAllocator() { return resourceAllocator; }
    public EventManager eventManager() { return eventManager; }
    public EventCatalog eventCatalog() { return eventCatalog; }
    public NotificationService notificationService() { return notificationService; }
    public EventChangeFeed eventChangeFeed() { return eventChangeFeed; }
    public EntranceStaffManager entranceStaffManager() { return entranceStaffManager; }
    public StaffShiftScheduler staffShiftScheduler() { return staffShiftScheduler; }
    public ZoneAccessManager zoneAccessManager() { return zoneAccessManager; }
    public AttendanceDashboardService attendanceDashboardService() { return attendanceDashboardService; }
    public EventReportGenerator eventReportGenerator() { return eventReportGenerator; }
    public TicketInventoryManager ticketInventoryManager() { return ticketInventoryManager; }
    public SeatReservationManager seatReservationManager() { return seatReservationManager; }
    public BookingManager bookingManager() { return bookingManager; }
    public TicketIssuer ticketIssuer() { return ticketIssuer; }
    public WaitingListManager waitingListManager() { return waitingListManager; }
    public CancellationManager cancellationManager() { return cancellationManager; }
    public BookingHistoryService bookingHistoryService() { return bookingHistoryService; }
    public PromotionManager promotionManager() { return promotionManager; }
    public PaymentProcessor paymentProcessor() { return paymentProcessor; }
    public CheckoutService checkoutService() { return checkoutService; }
    public PaymentRecordsRepository paymentRecordsRepository() { return paymentRecordsRepository; }
    public PaymentRemoteAdapter paymentRemoteAdapter() { return paymentRemoteAdapter; }
    public CheckInManager checkInManager() { return checkInManager; }
    public CheckInRemoteFacade checkInRemoteFacade() { return checkInRemoteFacade; }
}
