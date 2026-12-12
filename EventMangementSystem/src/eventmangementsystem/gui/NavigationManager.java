package eventmangementsystem.gui;

import java.awt.CardLayout;
import java.util.ArrayList;
import java.util.List;
import eventmangementsystem.util.KeyValuePair;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * Switches the pages shown in MainFrame's contentPanel (CardLayout).
 *
 * Pages are registered once with a rule that says whether the current
 * session may open them. Teammates' dashboards can be registered here too
 * (see registerTeamPage) without changing MainFrame. Navigation is only a
 * display decision: the server still authorizes every operation.
 *
 * @author Nany
 */
public final class NavigationManager {

    /** Optional hooks for pages that load data or hold sensitive data. */
    public interface Page {

        /** Called each time the page is shown (e.g. load fresh data). */
        void pageShown();

        /** Called at sign-out: remove all user and audit data from the page. */
        void clearSessionData();
    }

    // Page names used by MainFrame
    public static final String LOGIN = "LOGIN";
    public static final String ADMIN_DASHBOARD = "ADMIN_DASHBOARD";
    public static final String USERS = "USERS";
    public static final String AUDIT = "AUDIT";
    public static final String HEALTH = "HEALTH";
    public static final String ORGANIZER_DASHBOARD = "ORGANIZER_DASHBOARD";
    public static final String ATTENDEE_DASHBOARD = "ATTENDEE_DASHBOARD";
    public static final String STAFF_DASHBOARD = "STAFF_DASHBOARD";
    // Fatma's EVENTIFY screens (payments, refunds, promotions, checkout)
    public static final String COMMERCE = "COMMERCE";
    // Zeinab's entrance staff pages (GUI11-GUI15; the dashboard is STAFF_DASHBOARD)
    public static final String ONLINE_CHECK_IN = "ONLINE_CHECK_IN";
    public static final String VALIDATION_RESULTS = "VALIDATION_RESULTS";
    public static final String OFFLINE_CHECK_IN = "OFFLINE_CHECK_IN";
    public static final String OFFLINE_SYNC = "OFFLINE_SYNC";

    private final JPanel contentPanel;
    private final CardLayout cards;
    // page name -> page and page name -> access rule, in registration order (unique names)
    private final ArrayList<KeyValuePair<String, JComponent>> pages = new ArrayList<>();
    private final ArrayList<KeyValuePair<String, BooleanSupplier>> rules = new ArrayList<>();
    private final List<Consumer<String>> listeners = new ArrayList<>();
    private String currentPage;

    /** Uses the CardLayout panel created by the MainFrame form. */
    public NavigationManager(JPanel contentPanel) {
        if (!(contentPanel.getLayout() instanceof CardLayout)) {
            throw new IllegalArgumentException("contentPanel must use CardLayout");
        }
        this.contentPanel = contentPanel;
        this.cards = (CardLayout) contentPanel.getLayout();
    }

    /** Registers a page and the rule deciding whether it may be shown. */
    public void register(String name, JComponent page, BooleanSupplier allowed) {
        KeyValuePair.put(pages, name, page);
        KeyValuePair.put(rules, name, allowed);
        contentPanel.add(page, name);
    }

    /**
     * Integration point for teammates (Rawan, Andro, Zeinab): register
     * their dashboard panel under ORGANIZER_DASHBOARD, ATTENDEE_DASHBOARD
     * or STAFF_DASHBOARD. It replaces the "not connected yet" page.
     */
    public void registerTeamPage(String name, JComponent page, BooleanSupplier allowed) {
        JComponent old = KeyValuePair.remove(pages, name);
        if (old != null) {
            contentPanel.remove(old);
        }
        register(name, page, allowed);
    }

    public boolean isRegistered(String name) {
        return KeyValuePair.containsKey(pages, name);
    }

    public boolean canShow(String name) {
        BooleanSupplier rule = KeyValuePair.valueOf(rules, name);
        return rule != null && rule.getAsBoolean();
    }

    /** Shows the page if it exists and is allowed; returns false otherwise. */
    public boolean show(String name) {
        if (!canShow(name)) {
            return false;
        }
        cards.show(contentPanel, name);
        currentPage = name;
        JComponent page = KeyValuePair.valueOf(pages, name);
        if (page instanceof Page p) {
            p.pageShown();
        }
        for (Consumer<String> l : listeners) {
            l.accept(name);
        }
        return true;
    }

    public String getCurrentPage() {
        return currentPage;
    }

    public void addPageListener(Consumer<String> listener) {
        listeners.add(listener);
    }

    /** Sign-out: wipe data held by every page. */
    public void clearSessionData() {
        for (KeyValuePair<String, JComponent> entry : pages) {
            if (entry.getValue() instanceof Page p) {
                p.clearSessionData();
            }
        }
    }
}
