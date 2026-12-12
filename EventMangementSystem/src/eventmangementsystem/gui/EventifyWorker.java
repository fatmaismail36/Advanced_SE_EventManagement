package eventmangementsystem.gui;

import com.mongodb.MongoException;
import com.mongodb.MongoSecurityException;
import java.awt.Component;
import java.awt.Cursor;
import java.rmi.RemoteException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

/**
 * Runs backend calls on a SwingWorker thread so the Swing event thread is never blocked, then hands
 * the result (or a readable error) back on the event thread.
 */
public final class EventifyWorker {

    /** Work done off the event thread. */
    @FunctionalInterface
    public interface Task<T> {
        T run() throws Exception;
    }

    private EventifyWorker() {
    }

    /** Runs the task; errors are shown in a dialog. The given components are disabled while it runs. */
    public static <T> void run(Component owner, Task<T> task, Consumer<T> onSuccess, JComponent... busy) {
        run(owner, task, onSuccess, error -> showError(owner, error), busy);
    }

    /** Runs the task with a custom error handler. */
    public static <T> void run(Component owner, Task<T> task, Consumer<T> onSuccess, Consumer<Throwable> onError,
                               JComponent... busy) {
        Cursor previous = owner == null ? null : owner.getCursor();
        if (owner != null) {
            owner.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        boolean[] wasEnabled = new boolean[busy.length];
        for (int i = 0; i < busy.length; i++) {
            wasEnabled[i] = busy[i].isEnabled();
            busy[i].setEnabled(false);
        }
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.run();
            }

            @Override
            protected void done() {
                if (owner != null) {
                    owner.setCursor(previous);
                }
                for (int i = 0; i < busy.length; i++) {
                    busy[i].setEnabled(wasEnabled[i]);
                }
                T result;
                try {
                    result = get();
                } catch (ExecutionException e) {
                    onError.accept(e.getCause() == null ? e : e.getCause());
                    return;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                onSuccess.accept(result);
            }
        }.execute();
    }

    /** A message a user can act on, from any backend error (wording kept in util.FriendlyErrors). */
    public static String friendly(Throwable error) {
        return eventmangementsystem.util.FriendlyErrors.describe(error);
    }

    public static void showError(Component owner, Throwable error) {
        if (!(error instanceof MongoException) && !(error instanceof UnsupportedOperationException)
                && !(error instanceof IllegalArgumentException)
                && !(error instanceof IllegalStateException)) {
            error.printStackTrace();
        }
        JOptionPane.showMessageDialog(owner, friendly(error), "EVENTIFY", JOptionPane.WARNING_MESSAGE);
    }
}
