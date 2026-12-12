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

public interface RemoteAuthenticationService
        extends Remote {

    String login(
            String email,
            String password)
            throws RemoteException;

    Boolean logout(String sessionId)
            throws RemoteException;

    Boolean validateSession(String sessionId)
            throws RemoteException;

    // Access of the session's user: userId, fullName, accountType,
    // accountStatus, roles, permissions. Empty if the session is invalid.
    ArrayList<KeyValuePair<String, String>> getUserAccess(
            String sessionId)
            throws RemoteException;

    // Public account policy (e.g. minPasswordLength, maxPasswordLength)
    ArrayList<KeyValuePair<String, String>> getAccountPolicy()
            throws RemoteException;

    // Public registration: always creates an ATTENDEE account.
    // Returns true only when the account and its role were stored.
    Boolean registerAttendee(
            ArrayList<KeyValuePair<String, String>> userData)
            throws RemoteException;

    // True only when a real delivery channel for reset tokens exists
    Boolean isPasswordResetAvailable()
            throws RemoteException;

    // Generic answer: never reveals whether the account exists
    Boolean requestPasswordReset(String email)
            throws RemoteException;

    Boolean completePasswordReset(
            String token,
            String newPassword)
            throws RemoteException;
}

