package eventmangementsystem.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Enumeration;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

/**
 * EVENTIFY look and feel: the colour palette, fonts and the table styling shared by every screen.
 *
 * Layout and component properties live in the NetBeans forms (.form files). This class only adds what
 * the GUI Builder cannot express on its own: table header/cell renderers, status colours and the
 * look-and-feel defaults. It contains no business logic.
 */
public final class EventifyTheme {

    public static final Color NAVY = new Color(0x20, 0x34, 0x51);
    public static final Color NAVY_HOVER = new Color(0x2B, 0x42, 0x64);
    public static final Color NAVY_ACTIVE = new Color(0x34, 0x4E, 0x77);
    public static final Color BACKGROUND = new Color(0xF5, 0xF6, 0xFA);
    public static final Color WHITE = Color.WHITE;
    public static final Color PURPLE = new Color(0x75, 0x57, 0xD9);
    public static final Color BLUE = new Color(0x42, 0x85, 0xD4);
    public static final Color GREEN = new Color(0x2E, 0xAD, 0x72);
    public static final Color ORANGE = new Color(0xE9, 0xA2, 0x3B);
    public static final Color RED = new Color(0xD9, 0x53, 0x4F);
    public static final Color TEXT = new Color(0x26, 0x34, 0x4A);
    public static final Color MUTED = new Color(0x78, 0x83, 0x97);
    public static final Color LINE = new Color(0xE3, 0xE6, 0xEE);
    public static final Color SOFT = new Color(0xF8, 0xF9, 0xFC);
    public static final Color SIDEBAR_TEXT = new Color(0xC9, 0xD3, 0xE3);
    public static final Color SELECTION = new Color(0xEC, 0xE7, 0xFB);

    /** Currency label shown next to amounts. Amounts themselves always come from the backend. */
    public static final String CURRENCY = "EGP";

    public static final String FONT_FAMILY = "Segoe UI";

    private EventifyTheme() {
    }

    /** Cross-platform (Metal) look and feel, so the palette colours of the forms are painted as designed. */
    public static void install() {
        UIManager.put("swing.boldMetal", Boolean.FALSE);
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            System.err.println("[EVENTIFY] Could not set the look and feel: " + e.getMessage());
        }
        FontUIResource base = new FontUIResource(FONT_FAMILY, Font.PLAIN, 13);
        Enumeration<Object> keys = UIManager.getLookAndFeelDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (key != null && key.toString().endsWith(".font")) {
                UIManager.put(key, base);
            }
        }
        UIManager.put("Button.select", new ColorUIResource(0xDAD2F5));
        UIManager.put("Button.focus", new ColorUIResource(PURPLE));
        UIManager.put("TabbedPane.selected", new ColorUIResource(WHITE));
        UIManager.put("TabbedPane.contentAreaColor", new ColorUIResource(WHITE));
        UIManager.put("TabbedPane.background", new ColorUIResource(SOFT));
        UIManager.put("TabbedPane.borderHightlightColor", new ColorUIResource(LINE));
        UIManager.put("TabbedPane.darkShadow", new ColorUIResource(LINE));
        UIManager.put("TabbedPane.focus", new ColorUIResource(WHITE));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(SELECTION));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("List.selectionBackground", new ColorUIResource(SELECTION));
        UIManager.put("List.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("TextField.selectionBackground", new ColorUIResource(SELECTION));
        UIManager.put("TextArea.selectionBackground", new ColorUIResource(SELECTION));
        UIManager.put("OptionPane.background", new ColorUIResource(WHITE));
        UIManager.put("Panel.background", new ColorUIResource(BACKGROUND));
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("ToolTip.background", new ColorUIResource(NAVY));
        UIManager.put("ToolTip.foreground", new ColorUIResource(WHITE));
        UIManager.put("ToolTip.border", new javax.swing.plaf.BorderUIResource(BorderFactory.createEmptyBorder(6, 8, 6, 8)));
    }

    /**
     * Applies the EVENTIFY table style and installs a row sorter.
     * @param statusColumns model indexes of columns drawn as coloured status badges
     * @return the sorter, so a screen can filter rows (display only)
     */
    public static TableRowSorter<TableModel> styleTable(JTable table, int... statusColumns) {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setIntercellSpacing(new java.awt.Dimension(0, 1));
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(LINE);
        table.setRowHeight(34);
        table.setBackground(WHITE);
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new HeaderRenderer());
        header.setPreferredSize(new java.awt.Dimension(header.getPreferredSize().width, 36));
        table.setDefaultRenderer(Object.class, new CellRenderer());
        StatusRenderer status = new StatusRenderer();
        for (int column : statusColumns) {
            if (column < table.getColumnModel().getColumnCount()) {
                table.getColumnModel().getColumn(column).setCellRenderer(status);
            }
        }
        TableRowSorter<TableModel> sorter = new TableRowSorter<>(table.getModel());
        table.setRowSorter(sorter);
        return sorter;
    }

    /**
     * Runtime touches for every button inside a screen: hand cursor, and a filled (coloured) button is
     * drawn lighter while disabled so it clearly looks unavailable.
     */
    public static void polish(java.awt.Container root) {
        for (Component c : root.getComponents()) {
            if ((c instanceof javax.swing.JButton || c instanceof javax.swing.JComboBox)
                    && c.getBackground() instanceof javax.swing.plaf.UIResource) {
                c.setBackground(WHITE);   // NetBeans leaves out a white background when it saves a form
            }
            if (c instanceof javax.swing.JButton b) {
                b.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
                if (!b.isBorderPainted() && WHITE.equals(b.getForeground())) {
                    Color normal = b.getBackground();
                    Color faded = new Color((normal.getRed() + 255 * 2) / 3, (normal.getGreen() + 255 * 2) / 3,
                            (normal.getBlue() + 255 * 2) / 3);
                    b.addPropertyChangeListener("enabled", e -> b.setBackground(b.isEnabled() ? normal : faded));
                    b.setBackground(b.isEnabled() ? normal : faded);
                }
            } else if (c instanceof java.awt.Container child) {
                polish(child);
            }
        }
    }

    /** White viewport and a light border for table scroll panes. */
    public static void styleScroll(JScrollPane... panes) {
        for (JScrollPane pane : panes) {
            pane.getViewport().setBackground(WHITE);
            pane.getVerticalScrollBar().setUnitIncrement(16);
        }
    }

    /** Text in the middle of a table while it has no rows: an empty state, or the reason nothing is shown. */
    public static void showEmptyText(JTable table, String text) {
        JLabel label = (JLabel) table.getClientProperty("eventify.emptyText");
        if (label == null) {
            label = new JLabel("", SwingConstants.CENTER);
            label.setForeground(MUTED);
            table.putClientProperty("eventify.emptyText", label);
            table.setFillsViewportHeight(true);
            table.setLayout(new java.awt.GridBagLayout());
            table.add(label);
        }
        label.setText(text);
        label.setToolTipText(text);
        label.setMinimumSize(new java.awt.Dimension(0, label.getPreferredSize().height));
        label.setVisible(table.getModel().getRowCount() == 0);
        table.revalidate();
        table.repaint();
    }

    /** Shows the first line of a message on a notice label and all of it in the tooltip; null hides it. */
    public static void showNotice(JLabel label, String message) {
        label.setVisible(message != null);
        label.setText(message == null ? " " : message.split("\n")[0]);
        label.setToolTipText(message == null ? null : "<html>" + message.replace("\n", "<br>") + "</html>");
        label.setMinimumSize(new java.awt.Dimension(0, label.getPreferredSize().height));
    }

    /** Replaces every row of a form-generated table model. */
    public static void setRows(JTable table, java.util.List<Object[]> rows) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        for (Object[] row : rows) {
            model.addRow(row);
        }
    }

    /** Colour for a status word returned by the backend (display only). */
    public static Color statusColor(String status) {
        String s = status == null ? "" : status.toUpperCase();
        if (s.contains("SUCCESS") || s.equals("COMPLETED") || s.equals("ACTIVE") || s.equals("VALID")) {
            return GREEN;
        }
        if (s.contains("PENDING") || s.equals("STARTED") || s.contains("NOT CURRENT") || s.contains("SCHEDULED")) {
            return ORANGE;
        }
        if (s.contains("FAIL") || s.contains("REJECT") || s.contains("CANCEL") || s.contains("EXPIRED")
                || s.contains("LIMIT") || s.contains("UNAVAILABLE") || s.contains("NOT_FOUND")) {
            return RED;
        }
        if (s.equals("INACTIVE")) {
            return MUTED;
        }
        return BLUE;
    }

    /** Shows a status word on a label as a filled badge. */
    public static void showBadge(JLabel label, String status) {
        String text = status == null || status.isBlank() ? "NOT STARTED" : status.replace('_', ' ');
        label.setText(text);
        label.setOpaque(true);
        label.setBackground(status == null || status.isBlank() ? MUTED : statusColor(status));
        label.setForeground(WHITE);
    }

    /** "1,200.00" -> "EGP 1,200.00"; blank or "-" stays "-". Formatting only. */
    public static String money(String amount) {
        if (amount == null || amount.isBlank() || amount.equals("-")) {
            return "-";
        }
        return CURRENCY + " " + amount;
    }

    private static Color tint(Color c) {
        return new Color((c.getRed() + 255 * 6) / 7, (c.getGreen() + 255 * 6) / 7, (c.getBlue() + 255 * 6) / 7);
    }

    // ------------------------------------------------------------------ renderers

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        HeaderRenderer() {
            setHorizontalAlignment(SwingConstants.LEFT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setFont(new Font(FONT_FAMILY, Font.BOLD, 12));
            setForeground(MUTED);
            setBackground(SOFT);
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                    BorderFactory.createEmptyBorder(0, 12, 0, 8)));
            return this;
        }
    }

    private static class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
            setForeground(TEXT);
            setBackground(isSelected ? SELECTION : (row % 2 == 0 ? WHITE : SOFT));
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));
            return this;
        }
    }

    /** Draws a status word as a small rounded pill in its status colour. */
    private static final class StatusRenderer extends CellRenderer {
        private Color pill = GREEN;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String text = value == null ? "" : value.toString();
            setText(text.replace('_', ' '));
            pill = statusColor(text);
            setForeground(pill.darker());
            setFont(new Font(FONT_FAMILY, Font.BOLD, 11));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (getText() != null && !getText().isEmpty()) {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                FontMetrics fm = g2.getFontMetrics(getFont());
                int w = fm.stringWidth(getText()) + 18;
                int h = 22;
                int y = (getHeight() - h) / 2;
                g2.setColor(tint(pill));
                g2.fillRoundRect(6, y, w, h, h, h);
            }
            g2.dispose();
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 15, 0, 8));
            super.paintComponent(g);
            setOpaque(true);
        }
    }
}
