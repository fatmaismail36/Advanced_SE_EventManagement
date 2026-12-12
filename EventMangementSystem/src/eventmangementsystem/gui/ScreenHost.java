package eventmangementsystem.gui;

import java.util.function.Consumer;
import javax.swing.JFrame;

/**
 * ScreenHost - lets the team's existing screens (NetBeans JFrame forms)
 * run inside the one signed-in MainFrame instead of in separate windows.
 *
 * MainFrame installs an embedder after sign-in. A screen that opens another
 * screen (Rawan's menu, the Back buttons) calls {@link #open(JFrame, JFrame)}:
 * inside MainFrame the next screen replaces the current page; when a screen
 * is started on its own (or in a test) it simply opens as a window, exactly
 * like before. The forms themselves are not changed.
 */
public final class ScreenHost {

    private static volatile Consumer<JFrame> embedder;

    private ScreenHost() {
    }

    /** MainFrame: shows each opened screen inside its content area. */
    public static void install(Consumer<JFrame> screenEmbedder) {
        embedder = screenEmbedder;
    }

    /** Sign-out: screens open as windows again. */
    public static void uninstall() {
        embedder = null;
    }

    /** True while the screens are shown inside MainFrame. */
    public static boolean isEmbedded() {
        return embedder != null;
    }

    /** Opens {@code next} and closes {@code current} (or replaces it inside MainFrame). */
    public static void open(JFrame next, JFrame current) {
        Consumer<JFrame> e = embedder;
        if (e != null) {
            e.accept(next);              // MainFrame disposes the screen it replaces
            return;
        }
        next.setVisible(true);
        if (current != null && current != next) {
            current.dispose();
        }
    }
}
