/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.rmi.client;

/**
 *
 * @author DELL
 */

import eventmangementsystem.rmi.interfaces.RemoteServiceNames;
import eventmangementsystem.rmi.interfaces.RemoteCheckInService;
import eventmangementsystem.rmi.interfaces.RemotePaymentService;
import eventmangementsystem.rmi.interfaces.RemoteAuthenticationService;
import eventmangementsystem.rmi.interfaces.RemoteHealthService;
import eventmangementsystem.rmi.interfaces.RemoteAdministrationService;
import eventmangementsystem.rmi.interfaces.RemoteBookingService;
import eventmangementsystem.rmi.interfaces.RemoteCommerceService;
import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.NotBoundException;
import java.rmi.registry.Registry;
import java.rmi.registry.LocateRegistry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class RemoteServiceLocator {

    // Original UML attributes
    private final String registryHost;
    private final int registryPort;

    // Shared service registration names
    public static final String CHECK_IN_SERVICE =
            RemoteServiceNames.CHECK_IN_SERVICE;

    public static final String PAYMENT_SERVICE =
            RemoteServiceNames.PAYMENT_SERVICE;
    public static final String AUTHENTICATION_SERVICE =
        RemoteServiceNames.AUTHENTICATION_SERVICE;

public static final String HEALTH_SERVICE =
        RemoteServiceNames.HEALTH_SERVICE;

    // Integration: services of the single server composition root
    public static final String EVENT_OPERATIONS_SERVICE = RemoteServiceNames.EVENT_OPERATIONS_SERVICE;
    public static final String BOOKING_SERVICE = RemoteServiceNames.BOOKING_SERVICE;
    public static final String COMMERCE_SERVICE = RemoteServiceNames.COMMERCE_SERVICE;

    public static final String ADMINISTRATION_SERVICE =
            RemoteServiceNames.ADMINISTRATION_SERVICE;

    // Constructor with default local configuration
    public RemoteServiceLocator() {

        this("localhost", 1099);
    }

    // Constructor with configurable registry location
    public RemoteServiceLocator(
            String registryHost,
            int registryPort) {

        if (registryHost == null ||
                registryHost.isBlank()) {

            throw new IllegalArgumentException(
                    "Registry host is required.");
        }

        if (registryPort <= 0 ||
                registryPort > 65535) {

            throw new IllegalArgumentException(
                    "Registry port must be between 1 and 65535.");
        }

        this.registryHost = registryHost.trim();
        this.registryPort = registryPort;
    }

    // 1. Retrieve the remote check-in service
    public RemoteCheckInService getCheckInService()
            throws RemoteException {

        return lookupService(
                CHECK_IN_SERVICE,
                RemoteCheckInService.class);
    }

    // 2. Retrieve the remote payment service
    public RemotePaymentService getPaymentService()
            throws RemoteException {

        return lookupService(
                PAYMENT_SERVICE,
                RemotePaymentService.class);
    }

    // Supporting generic remote service lookup
    public <T extends Remote> T lookupService(
            String serviceName,
            Class<T> serviceType)
            throws RemoteException {

        if (serviceName == null ||
                serviceName.isBlank()) {

            throw new IllegalArgumentException(
                    "Service name is required.");
        }

        if (serviceType == null ||
                !serviceType.isInterface() ||
                !Remote.class.isAssignableFrom(serviceType)) {

            throw new IllegalArgumentException(
                    "A valid remote interface is required.");
        }

        try {

            Registry registry = getRegistry();

            // Locate the registered remote object
            Remote remoteObject =
                    registry.lookup(serviceName.trim());

            // Verify that the returned reference matches
            // the expected remote interface
            if (!serviceType.isInstance(remoteObject)) {

                throw new RemoteException(
                        "Service has an incompatible remote type: "
                        + serviceName);
            }

            return serviceType.cast(remoteObject);

        } catch (NotBoundException e) {

            throw new RemoteException(
                    "Remote service is not registered: "
                    + serviceName,
                    e);
        }
    }

    // Supporting method: check registry availability
    public Boolean isRegistryAvailable() {

        try {

            Registry registry = getRegistry();

            // Actual remote call to the registry
            registry.list();

            return true;

        } catch (RemoteException e) {

            return false;
        }
    }

    // Supporting method: retrieve registered service names
    public List<String> getAvailableServices()
            throws RemoteException {

        Registry registry = getRegistry();

        String[] registeredServices =
                registry.list();

        Arrays.sort(registeredServices);

        return new ArrayList<>(
                Arrays.asList(registeredServices));
    }

    // Supporting method: check whether a service is registered
    public Boolean isServiceRegistered(
            String serviceName)
            throws RemoteException {

        if (serviceName == null ||
                serviceName.isBlank()) {

            return false;
        }

        return getAvailableServices()
                .contains(serviceName.trim());
    }

    // Supporting method: obtain registry reference
    private Registry getRegistry()
            throws RemoteException {

        return LocateRegistry.getRegistry(
                registryHost,
                registryPort);
    }

    // Get registry host
    public String getRegistryHost() {

        return registryHost;
    }

    // Get registry port
    public int getRegistryPort() {

        return registryPort;
    }
    public RemoteAuthenticationService
        getAuthenticationService()
        throws RemoteException {

    return lookupService(
            AUTHENTICATION_SERVICE,
            RemoteAuthenticationService.class);
}

public RemoteHealthService getHealthService()
        throws RemoteException {

    return lookupService(
            HEALTH_SERVICE,
            RemoteHealthService.class);
}

    public RemoteAdministrationService getAdministrationService()
            throws RemoteException {

        return lookupService(
                ADMINISTRATION_SERVICE,
                RemoteAdministrationService.class);
    }

    public RemoteEventOperationsService getEventOperationsService() throws RemoteException {
        return lookupService(EVENT_OPERATIONS_SERVICE, RemoteEventOperationsService.class);
    }

    public RemoteBookingService getBookingService() throws RemoteException {
        return lookupService(BOOKING_SERVICE, RemoteBookingService.class);
    }

    public RemoteCommerceService getCommerceService() throws RemoteException {
        return lookupService(COMMERCE_SERVICE, RemoteCommerceService.class);
    }
}
