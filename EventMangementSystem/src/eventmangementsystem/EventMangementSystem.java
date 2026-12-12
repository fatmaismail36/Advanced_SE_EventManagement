package eventmangementsystem;

/**
 * Start of the whole application: Run Project (F6) runs this class.
 *
 * It opens the ONE authenticated window, MainFrame, on Nany's login page.
 * After sign-in MainFrame shows the pages of the user's role (admin,
 * organizer, attendee, entrance staff) inside the same window. The client
 * opens no database connection: every operation goes to the RMI server.
 *
 * Start the server first (EventManagementServer, Run File / Shift+F6),
 * with the QR_SIGNING_KEY and EMS_GATEWAY_SECRET environment variables set.
 * Server address: -Deventsys.rmi.host=... -Deventsys.rmi.port=... (default localhost:1099).
 */
public class EventMangementSystem {

    public static void main(String[] args) {
        eventmangementsystem.gui.MainFrame.main(args);
    }
}
