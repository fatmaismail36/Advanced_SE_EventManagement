package eventmangementsystem.gui;

import java.awt.BorderLayout;
import java.awt.Container;
import java.util.function.Supplier;
import javax.swing.JFrame;
import javax.swing.JPanel;

/**
 * TeamScreenPage - a MainFrame page that shows a teammate's screen.
 *
 * The screen is still the teammate's own NetBeans form (a JFrame): its
 * content pane is moved into this page, so all its buttons, handlers and
 * patterns keep working. The JFrame object is kept until the screen is
 * replaced, then disposed (so timers in dispose() are stopped).
 *
 * A fresh screen is built each time the page is opened from the sidebar,
 * so it always shows the signed-in user's current data.
 */
final class TeamScreenPage extends JPanel implements NavigationManager.Page {

    private final Supplier<JFrame> home;
    private JFrame current;

    TeamScreenPage(Supplier<JFrame> home) {
        super(new BorderLayout());
        this.home = home;
        setBackground(UITheme.BACKGROUND);
    }

    /** Replaces the shown screen with {@code screen}. */
    void showScreen(JFrame screen) {
        JFrame old = current;
        current = screen;
        Container content = screen.getContentPane();
        screen.setContentPane(new JPanel());          // the frame itself is never shown
        removeAll();
        if (screen.getJMenuBar() != null) {
            add(screen.getJMenuBar(), BorderLayout.NORTH);
        }
        add(content, BorderLayout.CENTER);
        revalidate();
        repaint();
        if (old != null && old != screen) {
            old.dispose();
        }
    }

    /** True when {@code screen} is the one shown here. */
    boolean shows(JFrame screen) {
        return current == screen;
    }

    @Override
    public void pageShown() {
        if (current == null) {
            showScreen(home.get());
        }
    }

    /** Sidebar click: start again from this page's home screen. */
    void restart() {
        showScreen(home.get());
    }

    @Override
    public void clearSessionData() {
        if (current != null) {
            current.dispose();
            current = null;
        }
        removeAll();
        revalidate();
        repaint();
    }
}
