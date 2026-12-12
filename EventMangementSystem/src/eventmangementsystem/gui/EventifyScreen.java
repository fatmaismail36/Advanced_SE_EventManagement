package eventmangementsystem.gui;

import eventmangementsystem.payment.EventifyBackend;

/** A screen shown in the main window's CardLayout. */
public interface EventifyScreen {

    /** Gives the screen its backend and navigator, then loads its data. */
    void bind(EventifyBackend backend, EventifyNavigator navigator);

    /** Reloads the screen's data from the backend (in a background thread). */
    void refreshData();

    /** Filters the screen's main table by the top-bar search text (display only). */
    default void applySearch(String text) {
    }
}
