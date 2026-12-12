package eventmangementsystem.gui;

import eventmangementsystem.util.KeyValuePair;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Locale;
import javax.swing.Icon;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/**
 * BookingUi (GUI helper - Andro)
 * Small helpers shared by Andro's booking screens: messages, reading
 * key/value data, date and price formatting, and the event card icon.
 *
 * Tests run with -Dgui.silent=true: then no dialog opens and the
 * message is kept in lastError / lastInfo so the test can check it.
 */
public final class BookingUi {

    /** The last warning shown (null = none since the last reset). */
    static String lastError = null;
    /** The last information text shown (details, inbox, results). */
    static String lastInfo = null;

    private BookingUi() {
    }

    static boolean silent() {
        return Boolean.getBoolean("gui.silent");
    }

    /** Runs a button action; a mistake or database problem becomes a message box. */
    static void run(Component parent, Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException | SecurityException | IllegalStateException
                | UnsupportedOperationException e) {
            // messages from this screen or from the server's rules, meant for the user
            error(parent, e.getMessage());
        } catch (com.mongodb.MongoException e) {
            error(parent, "Database problem: " + e.getMessage());
        } catch (RuntimeException e) {
            error(parent, "Something went wrong: " + e);
        }
    }

    static void error(Component parent, String message) {
        lastError = message;
        if (silent()) {
            System.out.println("GUI MESSAGE: " + message);
        } else {
            JOptionPane.showMessageDialog(parent, message, "Bookings & Tickets", JOptionPane.WARNING_MESSAGE);
        }
    }

    static void info(Component parent, String title, String message) {
        lastInfo = message;
        if (silent()) {
            System.out.println("GUI INFO: " + message.replace("\n", " | "));
            return;
        }
        if (message.contains("\n")) {
            JTextArea area = new JTextArea(message);
            area.setEditable(false);
            area.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setColumns(46);
            area.setRows(Math.min(18, message.split("\n", -1).length + 1));
            JOptionPane.showMessageDialog(parent, new JScrollPane(area), title, JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /** Lets the user pick one option; in silent (test) mode the first is picked. */
    static String choose(Component parent, String question, String[] options) {
        if (options.length == 1 || silent()) {
            return options[0];
        }
        Object picked = JOptionPane.showInputDialog(parent, question, "Bookings & Tickets",
                JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        return picked == null ? null : picked.toString();
    }

    /** The value of one key, or null. */
    static String value(ArrayList<KeyValuePair<String, String>> data, String key) {
        return KeyValuePair.valueOf(data, key);
    }

    static String orDash(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }

    /** "2026-12-20T18:00" -> "Sun 20 Dec 2026, 18:00" (unchanged if not a date). */
    static String niceDate(String iso) {
        if (iso == null || iso.isBlank()) {
            return "-";
        }
        try {
            return LocalDateTime.parse(iso).format(
                    DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm", Locale.ENGLISH));
        } catch (DateTimeParseException e) {
            return iso;
        }
    }

    static String money(float amount) {
        return String.format(Locale.ROOT, "EGP %.2f", amount);
    }

    static String money(String amount) {
        try {
            return money(Float.parseFloat(amount));
        } catch (NumberFormatException | NullPointerException e) {
            return "-";
        }
    }

    // ===================== Event card icon =====================

    private static final Color[] PALETTE = {
        new Color(29, 78, 216), new Color(13, 148, 136), new Color(124, 58, 237),
        new Color(234, 88, 12), new Color(219, 39, 119), new Color(22, 163, 74)
    };

    /** Same category = same colour, so cards of one category look alike. */
    static Color categoryColor(String category) {
        String c = category == null ? "" : category.trim().toLowerCase(Locale.ROOT);
        return PALETTE[Math.floorMod(c.hashCode(), PALETTE.length)];
    }

    /** A rounded coloured square with a small white calendar, drawn in code. */
    static Icon calendarIcon(Color background, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(background);
                g2.fillRoundRect(x, y, size, size, 12, 12);
                int w = size / 2, h = size * 2 / 5;
                int cx = x + (size - w) / 2, cy = y + (size - h) / 2 + 2;
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(cx, cy, w, h, 4, 4);
                g2.drawLine(cx, cy + h / 3, cx + w, cy + h / 3);
                g2.drawLine(cx + w / 4, cy - 4, cx + w / 4, cy + 2);
                g2.drawLine(cx + w * 3 / 4, cy - 4, cx + w * 3 / 4, cy + 2);
                for (int r = 0; r < 2; r++) {
                    for (int k = 0; k < 3; k++) {
                        g2.fillRect(cx + 4 + k * (w - 8) / 3 + 1, cy + h / 3 + 4 + r * 5, 2, 2);
                    }
                }
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }
}
