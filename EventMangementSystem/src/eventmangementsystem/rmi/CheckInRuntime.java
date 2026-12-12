/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.rmi;

/**
 *
 * @author zeina
 */

import eventmangementsystem.checkin.CheckInManager;
import eventmangementsystem.checkin.OfflineSyncManager;
import eventmangementsystem.checkin.TicketValidator;
import eventmangementsystem.checkin.ZonePermissionValidator;
import eventmangementsystem.db.DatabaseConfig;
import eventmangementsystem.db.DatabaseManager;
import eventmangementsystem.rmi.interfaces.RemoteCheckInService;
import com.mongodb.ConnectionString;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import java.rmi.RemoteException;
import java.rmi.AlreadyBoundException;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.Objects;
import org.bson.Document;

/** Optional composition helper. The team owns registry and database lifecycle. */
public final class CheckInRuntime {
    private CheckInRuntime() { }

    // Call after DatabaseManager.init(config), on the server only.
    public static CheckInRemoteFacade createPersistentFacade(String keyRef) {
        if (keyRef == null || keyRef.isBlank()) {
            throw new IllegalArgumentException("Verification key reference required");
        }
        if (!DatabaseManager.get().isSharedAvailable()) {
            throw new IllegalStateException("Shared attendance database unavailable");
        }
        CheckInManager manager = CheckInManager.usingSharedDatabase();
        return new CheckInRemoteFacade(manager, new TicketValidator(keyRef),
                new ZonePermissionValidator());
    }

    // The caller supplies the team's existing registry and agreed service name.
    // Use only once per facade; do not publish the preliminary facade to production.
    public static RemoteCheckInService register(Registry registry, String serviceName,
            CheckInRemoteFacade facade) throws RemoteException, AlreadyBoundException {
        Objects.requireNonNull(registry, "Registry required");
        Objects.requireNonNull(facade, "Facade required");
        if (serviceName == null || serviceName.isBlank()) {
            throw new IllegalArgumentException("Service name required");
        }
        RemoteCheckInService stub = (RemoteCheckInService)
                UnicastRemoteObject.exportObject(facade, 0);
        boolean bound = false;
        try {
            registry.bind(serviceName, stub);
            bound = true;
            return stub;
        } finally {
            if (!bound) UnicastRemoteObject.unexportObject(facade, true);
        }
    }
}
