/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.rmi.interfaces;

/**
 *
 * @author DELL
 */
import java.rmi.Remote;
import java.rmi.RemoteException;

import eventmangementsystem.rmi.dto.ScanRequestDTO;
import eventmangementsystem.rmi.dto.ScanResultDTO;
import eventmangementsystem.rmi.dto.OfflineCheckInBatchDTO;
import eventmangementsystem.rmi.dto.SynchronizationResultDTO;
import eventmangementsystem.rmi.dto.ValidationCacheDTO;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;

public interface RemoteCheckInService extends Remote {

    public ScanResultDTO processCheckIn(
            ScanRequestDTO request)
            throws RemoteException;

    public SynchronizationResultDTO synchronizeOfflineRecords(
            OfflineCheckInBatchDTO batch)
            throws RemoteException;

    public ValidationCacheDTO downloadValidationCache(
            String sessionId,
            String eventId)
            throws RemoteException;

    // Events, gates, shifts and zones of the signed-in staff member
    default ArrayList<ArrayList<KeyValuePair<String, String>>>
            getStaffAssignments(String sessionId)
            throws RemoteException {

        throw new RemoteException("Not supported by this service.");
    }

    // Attendance and scan counts of one event
    default ArrayList<KeyValuePair<String, String>>
            getCheckInStatistics(String sessionId, String eventId)
            throws RemoteException {

        throw new RemoteException("Not supported by this service.");
    }

    // Recent accepted and rejected scans of one event (newest first)
    default ArrayList<ArrayList<KeyValuePair<String, String>>>
            getRecentScanResults(String sessionId, String eventId)
            throws RemoteException {

        throw new RemoteException("Not supported by this service.");
    }
}
