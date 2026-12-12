package eventmangementsystem.rmi.interfaces;

/**
 * The RMI registry names of the remote services: the one place both sides
 * of the contract read them from.
 *
 * Before, the server (EventManagementServer) read these names from the
 * client-side RemoteServiceLocator, so the server depended on client code.
 * Keeping them next to the remote interfaces gives both sides the same
 * dependency direction: client -> contract <- server.
 */
public final class RemoteServiceNames {

    public static final String CHECK_IN_SERVICE = "CheckInService";
    public static final String PAYMENT_SERVICE = "PaymentService";
    public static final String AUTHENTICATION_SERVICE = "AuthenticationService";
    public static final String HEALTH_SERVICE = "HealthService";
    public static final String ADMINISTRATION_SERVICE = "AdministrationService";
    public static final String EVENT_OPERATIONS_SERVICE = "EventOperationsService";
    public static final String BOOKING_SERVICE = "BookingService";
    public static final String COMMERCE_SERVICE = "CommerceService";

    private RemoteServiceNames() {
    }
}
