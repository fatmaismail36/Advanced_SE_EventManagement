/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.rmi.interfaces;

/**
 *
 * @author DELL
 */

import eventmangementsystem.util.KeyValuePair;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.ArrayList;

public interface RemoteHealthService extends Remote {

    ArrayList<KeyValuePair<String, String>>
            getSystemHealth(String sessionId)
            throws RemoteException;

    ArrayList<KeyValuePair<String, String>>
            getSystemMetrics(String sessionId)
            throws RemoteException;

    ArrayList<ArrayList<KeyValuePair<String, String>>>
            getActiveAlerts(String sessionId)
            throws RemoteException;

    Boolean resolveAlert(String sessionId, String alertId)
            throws RemoteException;

    ArrayList<ArrayList<KeyValuePair<String, String>>>
            getErrorLog(String sessionId)
            throws RemoteException;

    void configureAlertThreshold(
            String sessionId,
            int thresholdMs)
            throws RemoteException;
}
