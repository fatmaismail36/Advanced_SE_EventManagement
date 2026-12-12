package eventmangementsystem.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * EventSys colours, fonts and small reusable styling helpers (Nany's GUI).
 *
 * The forms (.form files) hold each component's own colours and fonts, so
 * they stay editable in NetBeans Design View. This class only adds what the
 * form editor cannot express: flat button painting, table header styling,
 * status colours and small drawn icons. No business logic here.
 *
 * @author Nany
 */
public final class UITheme {

    // ---------- Palette ----------
    public static final Color BRAND = new Color(156, 181, 205);        // #9CB5CD
    public static final Color TITLE_BLUE = new Color(33, 76, 161);     // #214CA1
    public static final Color BACKGROUND = new Color(240, 240, 240);   // #F0F0F0
    public static final Color SURFACE = Color.WHITE;                   // #FFFFFF
    public static final Color PURPLE = new Color(162, 61, 181);        // #A23DB5
    public static final Color CORAL = new Color(217, 119, 119);        // #D97777
    public static final Color PRIMARY = new Color(52, 152, 219);       // #3498DB
    public static final Color SUCCESS = new Color(76, 175, 80);        // #4CAF50
    public static final Color WARNING = new Color(240, 161, 43);       // #F0A12B
    public static final Color NEUTRAL = new Color(158, 158, 158);      // #9E9E9E
    public static final Color NAVIGATION = new Color(96, 125, 139);    // #607D8B
    public static final Color DANGER = new Color(220, 38, 38);         // #DC2626
    public static final Color TEXT = new Color(51, 51, 51);            // #333333
    public static final Color TEXT_MUTED = new Color(100, 116, 139);   // #64748B
    public static final Color BORDER = new Color(210, 210, 210);       // #D2D2D2

    // ---------- Fonts ----------
    public static final Font PAGE_TITLE = new Font("SansSerif", Font.BOLD, 26);
    public static final Font SECTION = new Font("SansSerif", Font.BOLD, 18);
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font SMALL = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font BUTTON = new Font("SansSerif", Font.BOLD, 14);
    public static final Font TABLE = new Font("SansSerif", Font.PLAIN, 13);

    private UITheme() {
    }

    /**
     * Paints buttons flat with the background/foreground set in the form,
     * whatever the look and feel (Nimbus/Windows ignore button colours).
     */
    public static void flatButtons(AbstractButton... buttons) {
        for (AbstractButton b : buttons) {
            b.setUI(new BasicButtonUI());
            b.setOpaque(b.isContentAreaFilled());
            b.setFocusPainted(false);
            b.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        }
    }

    /** Header colours, row height and a light selection for information tables. */
    public static void styleTable(JTable table) {
        table.setRowHeight(32);
        table.setFont(TABLE);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(230, 230, 230));
        table.setSelectionBackground(new Color(221, 235, 247));
        table.setSelectionForeground(TEXT);
        table.setAutoCreateRowSorter(true);
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        DefaultTableCellRenderer hr = new DefaultTableCellRenderer();
        hr.setBackground(BRAND);
        hr.setForeground(TITLE_BLUE);
        hr.setFont(new Font("SansSerif", Font.BOLD, 13));
        hr.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 8, 0, 8));
        header.setDefaultRenderer(hr);
        header.setPreferredSize(new java.awt.Dimension(header.getPreferredSize().width, 34));
    }

    /** Colour for HEALTHY / DEGRADED / UNAVAILABLE / UNKNOWN and account statuses. */
    public static Color statusColor(String status) {
        if (status == null) {
            return NEUTRAL;
        }
        switch (status.trim().toUpperCase()) {
            case "HEALTHY":
            case "ACTIVE":
            case "ACCEPTED":
            case "SUCCESS":
            case "GRANTED":
            case "CONFIRMED":
            case "ADMITTED":
                return SUCCESS;
            case "DEGRADED":
            case "SUSPENDED":
            case "WARNING":
            case "PROVISIONAL":
            case "PENDING":
                return WARNING;
            case "UNAVAILABLE":
            case "REJECTED":
            case "FAILED":
            case "INACTIVE":
            case "REVOKED":
            case "CONFLICT":
            case "REJECTED_ON_SYNC":
                return DANGER;
            default:
                return NEUTRAL;
        }
    }

    /** Table renderer that colours a status column's text. */
    public static DefaultTableCellRenderer statusRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean selected, boolean focus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, selected, focus, row, col);
                l.setForeground(statusColor(value == null ? null : value.toString()));
                l.setFont(l.getFont().deriveFont(Font.BOLD));
                return l;
            }
        };
    }

    /** Shows a status word in its status colour. */
    public static void showStatus(JLabel label, String status) {
        label.setText(status == null ? "UNKNOWN" : status);
        label.setForeground(statusColor(status));
    }

    // ---------- Small drawn icons (no external image files) ----------

    public static Icon calendarIcon(int size, Color color) {
        return new LineIcon(size, color) {
            @Override
            void draw(Graphics2D g, int s) {
                g.drawRoundRect(1, 3, s - 3, s - 5, 4, 4);
                g.drawLine(1, s / 3 + 1, s - 2, s / 3 + 1);
                g.drawLine(s / 3, 0, s / 3, 5);
                g.drawLine(2 * s / 3, 0, 2 * s / 3, 5);
            }
        };
    }

    public static Icon checkIcon(int size, Color color) {
        return new LineIcon(size, color) {
            @Override
            void draw(Graphics2D g, int s) {
                g.drawOval(1, 1, s - 3, s - 3);
                g.drawLine(s / 4 + 1, s / 2, s / 2 - 1, 3 * s / 4 - 1);
                g.drawLine(s / 2 - 1, 3 * s / 4 - 1, 3 * s / 4, s / 3);
            }
        };
    }

    public static Icon dotIcon(int size, Color color) {
        return new LineIcon(size, color) {
            @Override
            void draw(Graphics2D g, int s) {
                g.fillOval(1, 1, s - 2, s - 2);
            }
        };
    }

    private abstract static class LineIcon implements Icon {
        private final int size;
        private final Color color;

        LineIcon(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        abstract void draw(Graphics2D g, int s);

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(1.5f, size / 12f)));
            g2.translate(x, y);
            draw(g2, size);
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
    }
}
