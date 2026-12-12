package eventmangementsystem.gui;

import eventmangementsystem.payment.EventifyBackend;

import eventmangementsystem.payment.EventifyBackend.Feature;
import eventmangementsystem.rmi.dto.EventifyViews.PromotionView;
import eventmangementsystem.payment.PromotionRule;
import eventmangementsystem.util.KeyValuePair;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.RowFilter;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

/**
 * Screen 2 - Promotions Management (server JVM, PromotionManager).
 *
 * Lists, creates, edits and deactivates promotion rules. The screen only checks that the inputs are
 * complete and well formed; the rules themselves (percentage limit, date order, strategy requirements,
 * duplicate codes) are enforced by PromotionManager / PromotionRule, and no discount is calculated here.
 * Layout: NetBeans GUI Builder form PromotionsPanel.form.
 */
public class PromotionsPanel extends javax.swing.JPanel implements EventifyScreen {

    private static final String[] TYPES = {PromotionRule.TYPE_EARLY_BIRD, PromotionRule.TYPE_GROUP, PromotionRule.TYPE_VOUCHER};
    private static final Pattern CODE = Pattern.compile("[A-Za-z0-9_-]{3,30}");

    private EventifyBackend backend;
    private EventifyNavigator navigator;
    private final List<PromotionView> rows = new ArrayList<>();
    private final TableRowSorter<TableModel> sorter;
    private String editingRuleId;   // null while creating a new rule

    public PromotionsPanel() {
        initComponents();
        EventifyTheme.polish(this);
        sorter = EventifyTheme.styleTable(tblPromotions, 7);
        EventifyTheme.styleScroll(scrPromotions);
        tblPromotions.getColumnModel().getColumn(0).setPreferredWidth(80);
        tblPromotions.getColumnModel().getColumn(1).setPreferredWidth(150);

        cboStrategy.addActionListener(e -> updateStrategyFields());
        btnLoadEvent.addActionListener(e -> refreshData());
        txtEventFilter.addActionListener(e -> refreshData());
        btnRefresh.addActionListener(e -> refreshData());
        btnAddPromotion.addActionListener(e -> startNewPromotion());
        btnEditPromotion.addActionListener(e -> editSelected());
        btnViewDetails.addActionListener(e -> showDetails());
        btnDeactivate.addActionListener(e -> deactivateSelected());
        btnSavePromotion.addActionListener(e -> save());
        btnClearForm.addActionListener(e -> startNewPromotion());
        tblPromotions.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showDetails();
                }
            }
        });
        tblPromotions.getSelectionModel().addListSelectionListener(e -> updateButtons());
        // Promotion Name is saved with the rule (promotion_rules.promotionName); empty = the code
        startNewPromotion();
        updateButtons();
    }

    @Override
    public void bind(EventifyBackend backend, EventifyNavigator navigator) {
        this.backend = backend;
        this.navigator = navigator;
        EventifyTheme.showNotice(lblServiceNotice, backend.unavailableReason(Feature.PROMOTIONS));
        refreshData();
    }

    // ------------------------------------------------------------------ list

    @Override
    public void refreshData() {
        String eventId = txtEventFilter.getText().trim();
        EventifyTheme.showEmptyText(tblPromotions, "Loading...");
        EventifyWorker.run(this, () -> backend.listPromotions(eventId), list -> {
            showRows(list);
            EventifyTheme.showEmptyText(tblPromotions, eventId.isEmpty() ? "No promotions recorded."
                    : "No promotions for event " + eventId + ".");
            if (isShowing()) {
                navigator.setStatus("Promotions loaded: " + list.size() + ".");
            }
        }, error -> {
            showRows(List.of());
            lblRowCount.setText("unavailable");
            EventifyTheme.showEmptyText(tblPromotions, EventifyWorker.friendly(error));
            if (isShowing()) {
                navigator.setStatus(EventifyWorker.friendly(error));
            }
        }, btnLoadEvent, btnRefresh);
    }

    private void showRows(List<PromotionView> list) {
        rows.clear();
        rows.addAll(list);
        List<Object[]> data = new ArrayList<>();
        for (PromotionView p : list) {
            data.add(new Object[]{p.ruleId(), p.code(),
                typeLabel(p.type()), discountLabel(p.discountValue(), p.discountUnit()), p.validFrom(), p.validUntil(),
                limitLabel(p), p.status()});
        }
        EventifyTheme.setRows(tblPromotions, data);
        lblRowCount.setText(list.size() + (list.size() == 1 ? " promotion" : " promotions")
                + (txtEventFilter.getText().isBlank() ? "" : " for " + txtEventFilter.getText().trim()));
        updateButtons();
    }

    private PromotionView selected(boolean tell) {
        int row = tblPromotions.getSelectedRow();
        if (row < 0) {
            if (tell) {
                JOptionPane.showMessageDialog(this, "Select a promotion in the table first.", "Promotions",
                        JOptionPane.INFORMATION_MESSAGE);
            }
            return null;
        }
        return rows.get(tblPromotions.convertRowIndexToModel(row));
    }

    private void updateButtons() {
        PromotionView p = selected(false);
        boolean connected = backend != null && backend.unavailableReason(Feature.PROMOTIONS) == null;
        btnAddPromotion.setEnabled(connected);
        btnSavePromotion.setEnabled(connected);
        btnEditPromotion.setEnabled(connected && p != null);
        btnViewDetails.setEnabled(p != null);
        btnDeactivate.setEnabled(connected && p != null && p.active());
    }

    @Override
    public void applySearch(String text) {
        sorter.setRowFilter(text == null || text.isBlank() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(text)));
    }

    // ------------------------------------------------------------------ form

    /** Clears the form for a new rule. */
    public void startNewPromotion() {
        editingRuleId = null;
        lblFormTitle.setText("New Promotion");
        lblFormMode.setText("Fill in the rule and click Save Promotion.");
        txtEventId.setText(txtEventFilter.getText().trim());
        txtVoucherCode.setText("");
        txtDiscountValue.setText("");
        rdoPercentage.setSelected(true);
        txtStartDate.setText(LocalDate.now().toString());
        txtEndDate.setText(LocalDate.now().plusMonths(1).toString());
        txtEarlyBirdDeadline.setText("");
        spnMinGroupSize.setValue(5);
        spnMaxUsage.setValue(100);
        chkActive.setSelected(true);
        cboStrategy.setSelectedIndex(0);
        setIdentityEditable(true);
        updateStrategyFields();
        txtEventId.requestFocusInWindow();
    }

    private void editSelected() {
        PromotionView p = selected(true);
        if (p == null) {
            return;
        }
        editingRuleId = p.ruleId();
        lblFormTitle.setText("Edit Promotion " + p.ruleId());
        lblFormMode.setText("Code, event and strategy cannot change. Other fields are saved through PromotionManager.");
        txtEventId.setText(p.eventId());
        txtVoucherCode.setText(p.code());
        txtDiscountValue.setText(p.discountValue());
        rdoFixedAmount.setSelected(PromotionRule.UNIT_FIXED_AMOUNT.equals(p.discountUnit()));
        rdoPercentage.setSelected(!PromotionRule.UNIT_FIXED_AMOUNT.equals(p.discountUnit()));
        txtStartDate.setText(p.validFrom());
        txtEndDate.setText(p.validUntil());
        txtEarlyBirdDeadline.setText(p.earlyBirdDeadline());
        spnMinGroupSize.setValue(parseInt(p.minGroupSize(), 5));
        spnMaxUsage.setValue(parseInt(p.usageLimit(), 0));
        chkActive.setSelected(p.active());
        for (int i = 0; i < TYPES.length; i++) {
            if (TYPES[i].equals(p.type())) {
                cboStrategy.setSelectedIndex(i);
            }
        }
        setIdentityEditable(false);
        updateStrategyFields();
    }

    private void setIdentityEditable(boolean editable) {
        txtEventId.setEditable(editable);
        txtVoucherCode.setEditable(editable);
        cboStrategy.setEnabled(editable);
    }

    private void updateStrategyFields() {
        String type = TYPES[Math.max(0, cboStrategy.getSelectedIndex())];
        boolean earlyBird = PromotionRule.TYPE_EARLY_BIRD.equals(type);
        boolean group = PromotionRule.TYPE_GROUP.equals(type);
        txtEarlyBirdDeadline.setEnabled(earlyBird);
        lblEarlyBirdDeadline.setEnabled(earlyBird);
        spnMinGroupSize.setEnabled(group);
        lblMinGroupSize.setEnabled(group);
    }

    private void save() {
        String type = TYPES[cboStrategy.getSelectedIndex()];
        String unit = rdoFixedAmount.isSelected() ? PromotionRule.UNIT_FIXED_AMOUNT : PromotionRule.UNIT_PERCENTAGE;
        String eventId = txtEventId.getText().trim();
        String code = txtVoucherCode.getText().trim();
        String value = txtDiscountValue.getText().trim();
        String from = txtStartDate.getText().trim();
        String until = txtEndDate.getText().trim();
        String deadline = txtEarlyBirdDeadline.getText().trim();

        // Input checks only: complete and well formed. The business rules are checked by PromotionManager.
        List<String> problems = new ArrayList<>();
        if (editingRuleId == null) {
            if (eventId.isEmpty()) {
                problems.add("Event ID is required.");
            }
            if (!CODE.matcher(code).matches()) {
                problems.add("Voucher / Promotion Code: 3 to 30 letters, digits, - or _.");
            }
        }
        try {
            if (new BigDecimal(value).signum() <= 0) {
                problems.add("Discount Value must be greater than 0.");
            }
        } catch (NumberFormatException e) {
            problems.add("Discount Value must be a number, e.g. 20 or 12.50.");
        }
        if (!isDate(from)) {
            problems.add("Start Date must look like 2026-12-01.");
        }
        if (!isDate(until)) {
            problems.add("End Date must look like 2027-01-31.");
        }
        if (PromotionRule.TYPE_EARLY_BIRD.equals(type) && !isDate(deadline)) {
            problems.add("Early Bird needs an Early-bird Deadline such as 2026-12-31.");
        }
        if (!problems.isEmpty()) {
            JOptionPane.showMessageDialog(this, String.join("\n", problems), "Please check the form", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ArrayList<KeyValuePair<String, String>> fields = new ArrayList<>();
        fields.add(new KeyValuePair<>("discountValue", value));
        fields.add(new KeyValuePair<>("discountUnit", unit));
        fields.add(new KeyValuePair<>("validFrom", from));
        fields.add(new KeyValuePair<>("validUntil", until));
        if (PromotionRule.TYPE_EARLY_BIRD.equals(type)) {
            fields.add(new KeyValuePair<>("earlyBirdDeadline", deadline));
        }
        if (PromotionRule.TYPE_GROUP.equals(type)) {
            fields.add(new KeyValuePair<>("minGroupSize", String.valueOf(spnMinGroupSize.getValue())));
        }
        fields.add(new KeyValuePair<>("usageLimit", String.valueOf(spnMaxUsage.getValue())));
        fields.add(new KeyValuePair<>("active", String.valueOf(chkActive.isSelected())));

        if (editingRuleId == null) {
            fields.add(0, new KeyValuePair<>("promotionType", type));
            fields.add(0, new KeyValuePair<>("promotionCode", code));
            fields.add(new KeyValuePair<>("promotionName", txtPromoName.getText().trim()));
            EventifyWorker.run(this, () -> backend.createPromotion(eventId, fields), ruleId -> {
                JOptionPane.showMessageDialog(this, "Promotion created: " + ruleId,
                        "Promotions", JOptionPane.INFORMATION_MESSAGE);
                startNewPromotion();
                refreshData();
            }, btnSavePromotion);
        } else {
            String ruleId = editingRuleId;
            EventifyWorker.run(this, () -> backend.updatePromotion(ruleId, fields), saved -> {
                if (saved) {
                    JOptionPane.showMessageDialog(this, "Promotion " + ruleId + " updated.", "Promotions",
                            JOptionPane.INFORMATION_MESSAGE);
                    startNewPromotion();
                    refreshData();
                } else {
                    JOptionPane.showMessageDialog(this, "The changes were refused, nothing was saved.\n"
                            + "Check the values (e.g. a percentage cannot exceed 100, start before end).",
                            "Promotions", JOptionPane.WARNING_MESSAGE);
                }
            }, btnSavePromotion);
        }
    }

    // ------------------------------------------------------------------ details / deactivate

    private void showDetails() {
        PromotionView p = selected(true);
        if (p == null) {
            return;
        }
        String text = String.join("\n",
                "Promotion ID        : " + p.ruleId(),
                "Event ID            : " + p.eventId(),
                "Code                : " + p.code(),
                "Discount Strategy   : " + typeLabel(p.type()),
                "Discount            : " + discountLabel(p.discountValue(), p.discountUnit()),
                "Valid From          : " + p.validFrom(),
                "Valid Until         : " + p.validUntil(),
                "Early-bird Deadline : " + blankDash(p.earlyBirdDeadline()),
                "Min. Group Size     : " + blankDash(p.minGroupSize()),
                "Usage Limit         : " + ("0".equals(p.usageLimit()) ? "Unlimited" : p.usageLimit()),
                "Times Used          : " + p.usedCount(),
                "Status              : " + p.status(),
                "",
                "Source: shared MongoDB.");
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Promotion details", JOptionPane.PLAIN_MESSAGE);
    }

    private void deactivateSelected() {
        PromotionView p = selected(true);
        if (p == null) {
            return;
        }
        if (!p.active()) {
            JOptionPane.showMessageDialog(this, "Promotion " + p.ruleId() + " is already inactive.", "Promotions",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Deactivate promotion " + p.ruleId() + " (" + p.code() + ")?\n"
                + "Attendees will no longer be able to use this code.", "Deactivate promotion", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        EventifyWorker.run(this, () -> backend.deactivatePromotion(p.ruleId()), done -> {
            if (!done) {
                JOptionPane.showMessageDialog(this, "Unknown promotion rule, nothing changed.", "Promotions", JOptionPane.WARNING_MESSAGE);
            }
            refreshData();
        }, btnDeactivate);
    }

    // ------------------------------------------------------------------ display helpers (formatting only)

    static String typeLabel(String type) {
        if (PromotionRule.TYPE_EARLY_BIRD.equals(type)) {
            return "Early Bird";
        }
        if (PromotionRule.TYPE_GROUP.equals(type)) {
            return "Group Discount";
        }
        if (PromotionRule.TYPE_VOUCHER.equals(type)) {
            return "Voucher";
        }
        return type;
    }

    static String discountLabel(String value, String unit) {
        return PromotionRule.UNIT_FIXED_AMOUNT.equals(unit) ? EventifyTheme.CURRENCY + " " + value : value + " %";
    }

    private static String limitLabel(PromotionView p) {
        if ("0".equals(p.usageLimit())) {
            return "Unlimited";
        }
        return "-".equals(p.usedCount()) ? p.usageLimit() : p.usedCount() + " / " + p.usageLimit();
    }

    private static boolean isDate(String text) {
        try {
            LocalDate.parse(text.length() > 10 ? text.substring(0, 10) : text);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    private static int parseInt(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static String blankDash(String text) {
        return text == null || text.isBlank() ? "-" : text;
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        grpDiscountUnit = new javax.swing.ButtonGroup();
        pnlHeader = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblSubtitle = new javax.swing.JLabel();
        lblServiceNotice = new javax.swing.JLabel();
        lblEventFilter = new javax.swing.JLabel();
        txtEventFilter = new javax.swing.JTextField();
        btnLoadEvent = new javax.swing.JButton();
        pnlTableCard = new javax.swing.JPanel();
        pnlTableHeader = new javax.swing.JPanel();
        lblTableTitle = new javax.swing.JLabel();
        lblRowCount = new javax.swing.JLabel();
        scrPromotions = new javax.swing.JScrollPane();
        tblPromotions = new javax.swing.JTable();
        pnlTableActions = new javax.swing.JPanel();
        btnAddPromotion = new javax.swing.JButton();
        btnEditPromotion = new javax.swing.JButton();
        btnViewDetails = new javax.swing.JButton();
        btnDeactivate = new javax.swing.JButton();
        btnRefresh = new javax.swing.JButton();
        pnlFormCard = new javax.swing.JPanel();
        lblFormTitle = new javax.swing.JLabel();
        lblFormMode = new javax.swing.JLabel();
        lblPromoName = new javax.swing.JLabel();
        txtPromoName = new javax.swing.JTextField();
        lblEventId = new javax.swing.JLabel();
        lblStrategy = new javax.swing.JLabel();
        txtEventId = new javax.swing.JTextField();
        cboStrategy = new javax.swing.JComboBox<>();
        lblDiscountValue = new javax.swing.JLabel();
        lblDiscountUnit = new javax.swing.JLabel();
        txtDiscountValue = new javax.swing.JTextField();
        pnlDiscountUnit = new javax.swing.JPanel();
        rdoPercentage = new javax.swing.JRadioButton();
        rdoFixedAmount = new javax.swing.JRadioButton();
        lblVoucherCode = new javax.swing.JLabel();
        txtVoucherCode = new javax.swing.JTextField();
        lblStartDate = new javax.swing.JLabel();
        lblEndDate = new javax.swing.JLabel();
        txtStartDate = new javax.swing.JTextField();
        txtEndDate = new javax.swing.JTextField();
        lblEarlyBirdDeadline = new javax.swing.JLabel();
        lblMinGroupSize = new javax.swing.JLabel();
        txtEarlyBirdDeadline = new javax.swing.JTextField();
        spnMinGroupSize = new javax.swing.JSpinner();
        lblMaxUsage = new javax.swing.JLabel();
        spnMaxUsage = new javax.swing.JSpinner();
        chkAllowStacking = new javax.swing.JCheckBox();
        chkActive = new javax.swing.JCheckBox();
        sepForm = new javax.swing.JSeparator();
        pnlFormButtons = new javax.swing.JPanel();
        btnSavePromotion = new javax.swing.JButton();
        btnClearForm = new javax.swing.JButton();
        pnlFormFiller = new javax.swing.JPanel();

        setBackground(new java.awt.Color(245, 246, 250));
        setLayout(new java.awt.GridBagLayout());

        pnlHeader.setBackground(new java.awt.Color(32, 52, 81));
        pnlHeader.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(204, 204, 255));
        lblTitle.setText("Promotions Management");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        pnlHeader.add(lblTitle, gridBagConstraints);

        lblSubtitle.setForeground(new java.awt.Color(255, 255, 255));
        lblSubtitle.setText("Early Bird, Group and Voucher discounts (Strategy pattern, PromotionManager)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(2, 0, 0, 0);
        pnlHeader.add(lblSubtitle, gridBagConstraints);

        lblServiceNotice.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblServiceNotice.setForeground(new java.awt.Color(32, 52, 81));
        lblServiceNotice.setText("Service status");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 0, 0);
        pnlHeader.add(lblServiceNotice, gridBagConstraints);

        lblEventFilter.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblEventFilter.setForeground(new java.awt.Color(255, 255, 255));
        lblEventFilter.setText("Event ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        pnlHeader.add(lblEventFilter, gridBagConstraints);

        txtEventFilter.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtEventFilter.setForeground(new java.awt.Color(38, 52, 74));
        txtEventFilter.setColumns(9);
        txtEventFilter.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtEventFilter.setToolTipText("Leave empty to show the promotions of every event");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        pnlHeader.add(txtEventFilter, gridBagConstraints);

        btnLoadEvent.setBackground(new java.awt.Color(66, 133, 212));
        btnLoadEvent.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnLoadEvent.setForeground(new java.awt.Color(255, 255, 255));
        btnLoadEvent.setText("Load");
        btnLoadEvent.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnLoadEvent.setBorderPainted(false);
        btnLoadEvent.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        pnlHeader.add(btnLoadEvent, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        add(pnlHeader, gridBagConstraints);

        pnlTableCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlTableCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        pnlTableCard.setLayout(new java.awt.BorderLayout(0, 12));

        pnlTableHeader.setBackground(new java.awt.Color(255, 255, 255));
        pnlTableHeader.setLayout(new java.awt.BorderLayout());

        lblTableTitle.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblTableTitle.setForeground(new java.awt.Color(32, 52, 81));
        lblTableTitle.setText("Promotion Rules");
        pnlTableHeader.add(lblTableTitle, java.awt.BorderLayout.WEST);

        lblRowCount.setForeground(new java.awt.Color(120, 131, 151));
        lblRowCount.setText("0 promotions");
        pnlTableHeader.add(lblRowCount, java.awt.BorderLayout.EAST);

        pnlTableCard.add(pnlTableHeader, java.awt.BorderLayout.NORTH);

        scrPromotions.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(227, 230, 238)));
        scrPromotions.setPreferredSize(new java.awt.Dimension(460, 360));

        tblPromotions.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblPromotions.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Promotion ID", "Promotion Name", "Discount Type", "Discount Value", "Start Date", "End Date", "Usage Limit", "Status"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblPromotions.setFillsViewportHeight(true);
        tblPromotions.setGridColor(new java.awt.Color(227, 230, 238));
        tblPromotions.setRowHeight(32);
        tblPromotions.setSelectionBackground(new java.awt.Color(236, 231, 251));
        tblPromotions.setSelectionForeground(new java.awt.Color(38, 52, 74));
        scrPromotions.setViewportView(tblPromotions);

        pnlTableCard.add(scrPromotions, java.awt.BorderLayout.CENTER);

        pnlTableActions.setBackground(new java.awt.Color(255, 255, 255));
        pnlTableActions.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));

        btnAddPromotion.setBackground(new java.awt.Color(117, 87, 217));
        btnAddPromotion.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnAddPromotion.setForeground(new java.awt.Color(255, 255, 255));
        btnAddPromotion.setText("Add Promotion");
        btnAddPromotion.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnAddPromotion.setBorderPainted(false);
        btnAddPromotion.setFocusPainted(false);
        pnlTableActions.add(btnAddPromotion);

        btnEditPromotion.setBackground(new java.awt.Color(66, 133, 212));
        btnEditPromotion.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnEditPromotion.setForeground(new java.awt.Color(255, 255, 255));
        btnEditPromotion.setText("Edit Promotion");
        btnEditPromotion.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnEditPromotion.setBorderPainted(false);
        btnEditPromotion.setFocusPainted(false);
        pnlTableActions.add(btnEditPromotion);

        btnViewDetails.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnViewDetails.setForeground(new java.awt.Color(117, 87, 217));
        btnViewDetails.setText("View Details");
        btnViewDetails.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(117, 87, 217), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnViewDetails.setFocusPainted(false);
        pnlTableActions.add(btnViewDetails);

        btnDeactivate.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnDeactivate.setForeground(new java.awt.Color(217, 83, 79));
        btnDeactivate.setText("Deactivate Promotion");
        btnDeactivate.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(217, 83, 79), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnDeactivate.setFocusPainted(false);
        pnlTableActions.add(btnDeactivate);

        btnRefresh.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRefresh.setForeground(new java.awt.Color(120, 131, 151));
        btnRefresh.setText("Refresh");
        btnRefresh.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(120, 131, 151), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnRefresh.setFocusPainted(false);
        pnlTableActions.add(btnRefresh);

        pnlTableCard.add(pnlTableActions, java.awt.BorderLayout.SOUTH);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.64;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 16);
        add(pnlTableCard, gridBagConstraints);

        pnlFormCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlFormCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        pnlFormCard.setPreferredSize(new java.awt.Dimension(340, 640));
        pnlFormCard.setLayout(new java.awt.GridBagLayout());

        lblFormTitle.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblFormTitle.setForeground(new java.awt.Color(32, 52, 81));
        lblFormTitle.setText("New Promotion");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        pnlFormCard.add(lblFormTitle, gridBagConstraints);

        lblFormMode.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        lblFormMode.setForeground(new java.awt.Color(120, 131, 151));
        lblFormMode.setText("Fill in the rule and click Save Promotion.");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(2, 0, 10, 0);
        pnlFormCard.add(lblFormMode, gridBagConstraints);

        lblPromoName.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblPromoName.setForeground(new java.awt.Color(74, 85, 104));
        lblPromoName.setText("Promotion Name");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlFormCard.add(lblPromoName, gridBagConstraints);

        txtPromoName.setColumns(20);
        txtPromoName.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtPromoName.setForeground(new java.awt.Color(38, 52, 74));
        txtPromoName.setToolTipText("Saved with the rule; left empty, the promotion code is used as the name");
        txtPromoName.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtPromoName.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                txtPromoNameActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlFormCard.add(txtPromoName, gridBagConstraints);

        lblEventId.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblEventId.setForeground(new java.awt.Color(74, 85, 104));
        lblEventId.setText("Event ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 8);
        pnlFormCard.add(lblEventId, gridBagConstraints);

        lblStrategy.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblStrategy.setForeground(new java.awt.Color(74, 85, 104));
        lblStrategy.setText("Discount Strategy");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlFormCard.add(lblStrategy, gridBagConstraints);

        txtEventId.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtEventId.setForeground(new java.awt.Color(38, 52, 74));
        txtEventId.setColumns(8);
        txtEventId.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtEventId.setToolTipText("ID of the event the rule belongs to");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 0.5;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 8);
        pnlFormCard.add(txtEventId, gridBagConstraints);

        cboStrategy.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cboStrategy.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Early Bird", "Group Discount", "Voucher" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 0.5;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlFormCard.add(cboStrategy, gridBagConstraints);

        lblDiscountValue.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblDiscountValue.setForeground(new java.awt.Color(74, 85, 104));
        lblDiscountValue.setText("Discount Value");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 8);
        pnlFormCard.add(lblDiscountValue, gridBagConstraints);

        lblDiscountUnit.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblDiscountUnit.setForeground(new java.awt.Color(74, 85, 104));
        lblDiscountUnit.setText("Discount Unit");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlFormCard.add(lblDiscountUnit, gridBagConstraints);

        txtDiscountValue.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtDiscountValue.setForeground(new java.awt.Color(38, 52, 74));
        txtDiscountValue.setColumns(8);
        txtDiscountValue.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtDiscountValue.setToolTipText("Number greater than 0 (max 100 for a percentage)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 8);
        pnlFormCard.add(txtDiscountValue, gridBagConstraints);

        pnlDiscountUnit.setBackground(new java.awt.Color(255, 255, 255));
        pnlDiscountUnit.setLayout(new java.awt.GridLayout(2, 1));

        rdoPercentage.setBackground(new java.awt.Color(255, 255, 255));
        grpDiscountUnit.add(rdoPercentage);
        rdoPercentage.setForeground(new java.awt.Color(38, 52, 74));
        rdoPercentage.setSelected(true);
        rdoPercentage.setText("Percentage (%)");
        pnlDiscountUnit.add(rdoPercentage);

        rdoFixedAmount.setBackground(new java.awt.Color(255, 255, 255));
        grpDiscountUnit.add(rdoFixedAmount);
        rdoFixedAmount.setForeground(new java.awt.Color(38, 52, 74));
        rdoFixedAmount.setText("Fixed amount");
        pnlDiscountUnit.add(rdoFixedAmount);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlFormCard.add(pnlDiscountUnit, gridBagConstraints);

        lblVoucherCode.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblVoucherCode.setForeground(new java.awt.Color(74, 85, 104));
        lblVoucherCode.setText("Voucher / Promotion Code");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlFormCard.add(lblVoucherCode, gridBagConstraints);

        txtVoucherCode.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtVoucherCode.setForeground(new java.awt.Color(38, 52, 74));
        txtVoucherCode.setColumns(12);
        txtVoucherCode.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtVoucherCode.setToolTipText("Code the attendee types at checkout");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlFormCard.add(txtVoucherCode, gridBagConstraints);

        lblStartDate.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblStartDate.setForeground(new java.awt.Color(74, 85, 104));
        lblStartDate.setText("Start Date (yyyy-MM-dd)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 8);
        pnlFormCard.add(lblStartDate, gridBagConstraints);

        lblEndDate.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblEndDate.setForeground(new java.awt.Color(74, 85, 104));
        lblEndDate.setText("End Date (yyyy-MM-dd)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlFormCard.add(lblEndDate, gridBagConstraints);

        txtStartDate.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtStartDate.setForeground(new java.awt.Color(38, 52, 74));
        txtStartDate.setColumns(8);
        txtStartDate.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtStartDate.setToolTipText("validFrom, e.g. 2026-12-01");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 8);
        pnlFormCard.add(txtStartDate, gridBagConstraints);

        txtEndDate.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtEndDate.setForeground(new java.awt.Color(38, 52, 74));
        txtEndDate.setColumns(8);
        txtEndDate.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtEndDate.setToolTipText("validUntil, e.g. 2027-01-31");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlFormCard.add(txtEndDate, gridBagConstraints);

        lblEarlyBirdDeadline.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblEarlyBirdDeadline.setForeground(new java.awt.Color(74, 85, 104));
        lblEarlyBirdDeadline.setText("Early-bird Deadline");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 8);
        pnlFormCard.add(lblEarlyBirdDeadline, gridBagConstraints);

        lblMinGroupSize.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblMinGroupSize.setForeground(new java.awt.Color(74, 85, 104));
        lblMinGroupSize.setText("Min. Group Size");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlFormCard.add(lblMinGroupSize, gridBagConstraints);

        txtEarlyBirdDeadline.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtEarlyBirdDeadline.setForeground(new java.awt.Color(38, 52, 74));
        txtEarlyBirdDeadline.setColumns(8);
        txtEarlyBirdDeadline.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtEarlyBirdDeadline.setToolTipText("Required for Early Bird, e.g. 2026-12-31");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 8);
        pnlFormCard.add(txtEarlyBirdDeadline, gridBagConstraints);

        spnMinGroupSize.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        spnMinGroupSize.setModel(new javax.swing.SpinnerNumberModel(5, 2, 500, 1));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlFormCard.add(spnMinGroupSize, gridBagConstraints);

        lblMaxUsage.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblMaxUsage.setForeground(new java.awt.Color(74, 85, 104));
        lblMaxUsage.setText("Maximum Usage (0 = unlimited)");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 14;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlFormCard.add(lblMaxUsage, gridBagConstraints);

        spnMaxUsage.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        spnMaxUsage.setModel(new javax.swing.SpinnerNumberModel(100, 0, 1000000, 1));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 15;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 8);
        pnlFormCard.add(spnMaxUsage, gridBagConstraints);

        chkAllowStacking.setBackground(new java.awt.Color(255, 255, 255));
        chkAllowStacking.setForeground(new java.awt.Color(38, 52, 74));
        chkAllowStacking.setText("Allow stacking with other promotions");
        chkAllowStacking.setEnabled(false);
        chkAllowStacking.setToolTipText("Stacking is one PromotionManager setting (discountStackingEnabled), not stored per rule.");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 16;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        pnlFormCard.add(chkAllowStacking, gridBagConstraints);

        chkActive.setBackground(new java.awt.Color(255, 255, 255));
        chkActive.setForeground(new java.awt.Color(38, 52, 74));
        chkActive.setSelected(true);
        chkActive.setText("Active");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 17;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        pnlFormCard.add(chkActive, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 18;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(8, 0, 10, 0);
        pnlFormCard.add(sepForm, gridBagConstraints);

        pnlFormButtons.setBackground(new java.awt.Color(255, 255, 255));
        pnlFormButtons.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));

        btnSavePromotion.setBackground(new java.awt.Color(117, 87, 217));
        btnSavePromotion.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnSavePromotion.setForeground(new java.awt.Color(255, 255, 255));
        btnSavePromotion.setText("Save Promotion");
        btnSavePromotion.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnSavePromotion.setBorderPainted(false);
        btnSavePromotion.setFocusPainted(false);
        pnlFormButtons.add(btnSavePromotion);

        btnClearForm.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnClearForm.setForeground(new java.awt.Color(120, 131, 151));
        btnClearForm.setText("Clear");
        btnClearForm.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(120, 131, 151), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnClearForm.setFocusPainted(false);
        pnlFormButtons.add(btnClearForm);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 19;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        pnlFormCard.add(pnlFormButtons, gridBagConstraints);

        pnlFormFiller.setBackground(new java.awt.Color(255, 255, 255));
        pnlFormFiller.setOpaque(false);
        pnlFormFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 20;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        pnlFormCard.add(pnlFormFiller, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.36;
        gridBagConstraints.weighty = 1.0;
        add(pnlFormCard, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void txtPromoNameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtPromoNameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtPromoNameActionPerformed

    /**
     * Opens this screen on its own, without the main window.
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        EventifyWindow.open("Promotions", PromotionsPanel::new);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAddPromotion;
    private javax.swing.JButton btnClearForm;
    private javax.swing.JButton btnDeactivate;
    private javax.swing.JButton btnEditPromotion;
    private javax.swing.JButton btnLoadEvent;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnSavePromotion;
    private javax.swing.JButton btnViewDetails;
    private javax.swing.JComboBox<String> cboStrategy;
    private javax.swing.JCheckBox chkActive;
    private javax.swing.JCheckBox chkAllowStacking;
    private javax.swing.ButtonGroup grpDiscountUnit;
    private javax.swing.JLabel lblDiscountUnit;
    private javax.swing.JLabel lblDiscountValue;
    private javax.swing.JLabel lblEarlyBirdDeadline;
    private javax.swing.JLabel lblEndDate;
    private javax.swing.JLabel lblEventFilter;
    private javax.swing.JLabel lblEventId;
    private javax.swing.JLabel lblFormMode;
    private javax.swing.JLabel lblFormTitle;
    private javax.swing.JLabel lblMaxUsage;
    private javax.swing.JLabel lblMinGroupSize;
    private javax.swing.JLabel lblPromoName;
    private javax.swing.JLabel lblRowCount;
    private javax.swing.JLabel lblServiceNotice;
    private javax.swing.JLabel lblStartDate;
    private javax.swing.JLabel lblStrategy;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTableTitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblVoucherCode;
    private javax.swing.JPanel pnlDiscountUnit;
    private javax.swing.JPanel pnlFormButtons;
    private javax.swing.JPanel pnlFormCard;
    private javax.swing.JPanel pnlFormFiller;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlTableActions;
    private javax.swing.JPanel pnlTableCard;
    private javax.swing.JPanel pnlTableHeader;
    private javax.swing.JRadioButton rdoFixedAmount;
    private javax.swing.JRadioButton rdoPercentage;
    private javax.swing.JScrollPane scrPromotions;
    private javax.swing.JSeparator sepForm;
    private javax.swing.JSpinner spnMaxUsage;
    private javax.swing.JSpinner spnMinGroupSize;
    private javax.swing.JTable tblPromotions;
    private javax.swing.JTextField txtDiscountValue;
    private javax.swing.JTextField txtEarlyBirdDeadline;
    private javax.swing.JTextField txtEndDate;
    private javax.swing.JTextField txtEventFilter;
    private javax.swing.JTextField txtEventId;
    private javax.swing.JTextField txtPromoName;
    private javax.swing.JTextField txtStartDate;
    private javax.swing.JTextField txtVoucherCode;
    // End of variables declaration//GEN-END:variables
}
