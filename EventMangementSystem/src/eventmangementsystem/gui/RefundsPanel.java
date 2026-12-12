package eventmangementsystem.gui;

import eventmangementsystem.payment.EventifyBackend;

import eventmangementsystem.payment.EventifyBackend.Feature;
import eventmangementsystem.rmi.dto.EventifyViews.RefundView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundableInfo;
import java.awt.Font;
import java.math.BigDecimal;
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
 * Screen 5 - Refunds.
 *
 * PaymentProcessor performs the refund: it checks that the payment succeeded and reserves the amount
 * atomically, so no request can refund more than the payment. This screen only checks that the input is
 * a positive amount and shows the figures PaymentProcessor reports; it cannot bypass the limit.
 * Layout: NetBeans GUI Builder form RefundsPanel.form.
 */
public class RefundsPanel extends javax.swing.JPanel implements EventifyScreen {

    private static final Pattern PAYMENT_ID = Pattern.compile("[A-Za-z0-9_-]{3,60}");

    private EventifyBackend backend;
    private EventifyNavigator navigator;
    private final List<RefundView> rows = new ArrayList<>();
    private final TableRowSorter<TableModel> sorter;
    private RefundableInfo loaded;
    private String searchText = "";

    public RefundsPanel() {
        initComponents();
        EventifyTheme.polish(this);
        sorter = EventifyTheme.styleTable(tblRefunds, 4);
        EventifyTheme.styleScroll(scrRefunds, scrRefundNotes);
        btnLoadPayment.addActionListener(e -> loadPayment(false));
        txtPaymentId.addActionListener(e -> loadPayment(false));
        btnViewRefundable.addActionListener(e -> loadPayment(true));
        btnRequestRefund.addActionListener(e -> requestRefund());
        btnRefreshStatus.addActionListener(e -> refreshSelected());
        btnViewDetails.addActionListener(e -> showDetails());
        cboStatusFilter.addActionListener(e -> applyFilters());
        tblRefunds.getSelectionModel().addListSelectionListener(e -> updateButtons());
        clearAmounts();
        updateButtons();
    }

    @Override
    public void bind(EventifyBackend backend, EventifyNavigator navigator) {
        this.backend = backend;
        this.navigator = navigator;
        String notice = backend.unavailableReason(Feature.PAYMENT_PROCESSOR);
        if (backend.isGatewaySimulated()) {
            notice = PaymentFlow.SIMULATED_NOTICE + (notice == null ? "" : " " + notice);
        }
        EventifyTheme.showNotice(lblServiceNotice, notice);
        refreshData();
    }

    /** Opens the screen with a payment loaded in the request form. */
    public void showPayment(String paymentId) {
        txtPaymentId.setText(paymentId == null ? "" : paymentId);
        loadPayment(false);
    }

    // ------------------------------------------------------------------ list

    @Override
    public void refreshData() {
        EventifyTheme.showEmptyText(tblRefunds, "Loading...");
        EventifyWorker.run(this, () -> backend.listRefunds(), list -> {
            rows.clear();
            rows.addAll(list);
            List<Object[]> data = new ArrayList<>();
            for (RefundView r : rows) {
                data.add(new Object[]{r.refundId(), r.paymentId(), EventifyTheme.money(r.amount()), r.reason(), r.status(), r.requestedAt()});
            }
            EventifyTheme.setRows(tblRefunds, data);
            EventifyTheme.showEmptyText(tblRefunds, "No refunds recorded.");
            applyFilters();
            updateButtons();
            if (isShowing()) {
                navigator.setStatus("Refunds loaded: " + list.size() + ".");
            }
        }, error -> {
            rows.clear();
            EventifyTheme.setRows(tblRefunds, List.of());
            EventifyTheme.showEmptyText(tblRefunds, EventifyWorker.friendly(error));
            lblRowCount.setText("unavailable");
            updateButtons();
            if (isShowing()) {
                navigator.setStatus(EventifyWorker.friendly(error));
            }
        });
    }

    @Override
    public void applySearch(String text) {
        searchText = text == null ? "" : text;
        applyFilters();
    }

    private void applyFilters() {
        List<RowFilter<Object, Object>> filters = new ArrayList<>();
        String status = (String) cboStatusFilter.getSelectedItem();
        if (status != null && !"All".equals(status)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(status) + "$", 4));
        }
        if (!searchText.isBlank()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(searchText)));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        lblRowCount.setText(tblRefunds.getRowCount() + " of " + rows.size() + " refunds");
    }

    private RefundView selected(boolean tell) {
        int row = tblRefunds.getSelectedRow();
        if (row < 0) {
            if (tell) {
                JOptionPane.showMessageDialog(this, "Select a refund in the table first.", "Refunds", JOptionPane.INFORMATION_MESSAGE);
            }
            return null;
        }
        return rows.get(tblRefunds.convertRowIndexToModel(row));
    }

    private void updateButtons() {
        boolean any = selected(false) != null;
        btnViewDetails.setEnabled(any);
        btnRefreshStatus.setEnabled(any);
    }

    private void showDetails() {
        RefundView r = selected(true);
        if (r == null) {
            return;
        }
        String text = String.join("\n",
                "Refund ID     : " + r.refundId(),
                "Payment ID    : " + r.paymentId(),
                "Refund Amount : " + EventifyTheme.money(r.amount()),
                "Reason        : " + r.reason(),
                "Status        : " + r.status(),
                "Requested     : " + r.requestedAt(),
                "Completed     : " + r.completedAt(),
                "",
                "Source: " + r.source());
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Refund details", JOptionPane.PLAIN_MESSAGE);
    }

    private void refreshSelected() {
        RefundView r = selected(true);
        if (r == null) {
            return;
        }
        EventifyWorker.run(this, () -> backend.refundStatus(r.refundId()), status -> {
            String shown = status == null ? "unknown" : status;
            if (navigator != null) {
                navigator.setStatus("Refund " + r.refundId() + ": " + shown);
            }
            JOptionPane.showMessageDialog(this, "Refund " + r.refundId() + " status: " + shown
                    + (backend.isGatewaySimulated() ? "\n\n" + PaymentFlow.SIMULATED_NOTICE : ""), "Refund status", JOptionPane.INFORMATION_MESSAGE);
            refreshData();
        }, btnRefreshStatus);
    }

    // ------------------------------------------------------------------ request form

    private String paymentId() {
        String id = txtPaymentId.getText().trim();
        if (!PAYMENT_ID.matcher(id).matches()) {
            JOptionPane.showMessageDialog(this, "Enter a valid Payment ID, as shown on the Payments screen.", "Refunds", JOptionPane.WARNING_MESSAGE);
            txtPaymentId.requestFocusInWindow();
            return null;
        }
        return id;
    }

    private void loadPayment(boolean popup) {
        String id = paymentId();
        if (id == null) {
            return;
        }
        EventifyWorker.run(this, () -> backend.refundableInfo(id), info -> {
            loaded = info;
            lblOriginalValue.setText(EventifyTheme.money(info.originalAmount()));
            lblRefundedValue.setText(EventifyTheme.money(info.alreadyRefunded()));
            lblRemainingValue.setText(EventifyTheme.money(info.remainingRefundable()));
            lblRemainingValue.setForeground(EventifyTheme.GREEN);
            lblRefundStatusValue.setText(info.latestRefundStatus().replace('_', ' '));
            lblRefundStatusValue.setForeground(EventifyTheme.statusColor(info.latestRefundStatus()));
            lblRequestHint.setText("Payment " + info.paymentId() + " is " + info.paymentStatus() + ". " + info.note());
            lblRequestHint.setToolTipText(lblRequestHint.getText());
            btnRequestRefund.setEnabled("SUCCESSFUL".equals(info.paymentStatus()) && backend.unavailableReason(Feature.PAYMENT_PROCESSOR) == null);
            if (popup) {
                JOptionPane.showMessageDialog(this, "Payment " + info.paymentId() + " (" + info.paymentStatus() + ")\n"
                        + "Remaining refundable amount: " + EventifyTheme.money(info.remainingRefundable())
                        + "\n\n" + (info.note().isEmpty() ? "Reported by PaymentProcessor." : info.note()),
                        "Refundable amount", JOptionPane.INFORMATION_MESSAGE);
            }
            searchText = info.paymentId();
            applyFilters();
        }, error -> {
            clearAmounts();
            EventifyWorker.showError(this, error);
        }, btnLoadPayment, btnViewRefundable);
    }

    private void clearAmounts() {
        loaded = null;
        lblOriginalValue.setText("-");
        lblRefundedValue.setText("-");
        lblRemainingValue.setText("-");
        lblRefundStatusValue.setText("-");
        lblRequestHint.setText("Load the payment first. Limits come from PaymentProcessor.");
        btnRequestRefund.setEnabled(false);
    }

    private void requestRefund() {
        String id = paymentId();
        if (id == null) {
            return;
        }
        if (loaded == null || !loaded.paymentId().equals(id)) {
            JOptionPane.showMessageDialog(this, "Click Load Payment first, so the refundable amount is known.", "Refunds",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(txtRefundAmount.getText().trim().replace(",", ""));
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Refund Amount must be a number such as 150 or 150.50.", "Refunds", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (amount.signum() <= 0 || amount.scale() > 2) {
            JOptionPane.showMessageDialog(this, "Refund Amount must be greater than 0 with at most 2 decimals.", "Refunds",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        String notes = txtRefundNotes.getText().trim();
        String reason = cboRefundReason.getSelectedItem() + (notes.isEmpty() ? "" : ": " + notes);
        if ("Other".equals(cboRefundReason.getSelectedItem()) && notes.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Describe the reason when you choose Other.", "Refunds", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Request a refund of " + EventifyTheme.money(amount.toPlainString())
                + " for payment " + id + "?\nReason: " + reason
                + (backend.isGatewaySimulated() ? "\n\n" + PaymentFlow.SIMULATED_NOTICE : ""), "Request refund",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        // PaymentProcessor validates the amount against the refundable amount and may refuse it.
        EventifyWorker.run(this, () -> {
            String refundId = backend.requestRefund(id, amount.floatValue(), reason);
            return new String[]{refundId, backend.refundStatus(refundId)};
        }, result -> {
            JOptionPane.showMessageDialog(this, "Refund " + result[0] + " requested.\nStatus: " + result[1]
                    + (backend.isGatewaySimulated() ? "\n\n" + PaymentFlow.SIMULATED_NOTICE : ""), "Refunds", JOptionPane.INFORMATION_MESSAGE);
            txtRefundAmount.setText("");
            txtRefundNotes.setText("");
            refreshData();
            loadPayment(false);
        }, btnRequestRefund);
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

        pnlHeader = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblSubtitle = new javax.swing.JLabel();
        lblServiceNotice = new javax.swing.JLabel();
        lblStatusFilter = new javax.swing.JLabel();
        cboStatusFilter = new javax.swing.JComboBox<>();
        pnlTableCard = new javax.swing.JPanel();
        pnlTableHeader = new javax.swing.JPanel();
        lblTableTitle = new javax.swing.JLabel();
        lblRowCount = new javax.swing.JLabel();
        scrRefunds = new javax.swing.JScrollPane();
        tblRefunds = new javax.swing.JTable();
        pnlTableActions = new javax.swing.JPanel();
        btnViewDetails = new javax.swing.JButton();
        btnRefreshStatus = new javax.swing.JButton();
        pnlRequestCard = new javax.swing.JPanel();
        lblRequestTitle = new javax.swing.JLabel();
        lblRequestHint = new javax.swing.JLabel();
        lblPaymentId = new javax.swing.JLabel();
        txtPaymentId = new javax.swing.JTextField();
        btnLoadPayment = new javax.swing.JButton();
        pnlAmounts = new javax.swing.JPanel();
        lblOriginalCaption = new javax.swing.JLabel();
        lblOriginalValue = new javax.swing.JLabel();
        lblRefundedCaption = new javax.swing.JLabel();
        lblRefundedValue = new javax.swing.JLabel();
        lblRemainingCaption = new javax.swing.JLabel();
        lblRemainingValue = new javax.swing.JLabel();
        lblRefundStatusCaption = new javax.swing.JLabel();
        lblRefundStatusValue = new javax.swing.JLabel();
        btnViewRefundable = new javax.swing.JButton();
        lblRefundAmount = new javax.swing.JLabel();
        txtRefundAmount = new javax.swing.JTextField();
        lblRefundReason = new javax.swing.JLabel();
        cboRefundReason = new javax.swing.JComboBox<>();
        scrRefundNotes = new javax.swing.JScrollPane();
        txtRefundNotes = new javax.swing.JTextArea();
        btnRequestRefund = new javax.swing.JButton();
        pnlRequestFiller = new javax.swing.JPanel();

        setBackground(new java.awt.Color(245, 246, 250));
        setLayout(new java.awt.GridBagLayout());

        pnlHeader.setBackground(new java.awt.Color(32, 52, 81));
        pnlHeader.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(204, 204, 255));
        lblTitle.setText("Refunds");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        pnlHeader.add(lblTitle, gridBagConstraints);

        lblSubtitle.setForeground(new java.awt.Color(255, 255, 255));
        lblSubtitle.setText("Refund validation and limits are enforced by PaymentProcessor");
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

        lblStatusFilter.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblStatusFilter.setForeground(new java.awt.Color(255, 255, 255));
        lblStatusFilter.setText("Status");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        pnlHeader.add(lblStatusFilter, gridBagConstraints);

        cboStatusFilter.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cboStatusFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All", "COMPLETED", "PENDING", "FAILED" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        pnlHeader.add(cboStatusFilter, gridBagConstraints);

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
        lblTableTitle.setText("Refund Requests");
        pnlTableHeader.add(lblTableTitle, java.awt.BorderLayout.WEST);

        lblRowCount.setForeground(new java.awt.Color(120, 131, 151));
        lblRowCount.setText("0 refunds");
        pnlTableHeader.add(lblRowCount, java.awt.BorderLayout.EAST);

        pnlTableCard.add(pnlTableHeader, java.awt.BorderLayout.NORTH);

        scrRefunds.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(227, 230, 238)));
        scrRefunds.setPreferredSize(new java.awt.Dimension(440, 380));

        tblRefunds.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblRefunds.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Refund ID", "Payment ID", "Refund Amount", "Refund Reason", "Refund Status", "Request Date"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblRefunds.setFillsViewportHeight(true);
        tblRefunds.setGridColor(new java.awt.Color(227, 230, 238));
        tblRefunds.setRowHeight(32);
        tblRefunds.setSelectionBackground(new java.awt.Color(236, 231, 251));
        tblRefunds.setSelectionForeground(new java.awt.Color(38, 52, 74));
        scrRefunds.setViewportView(tblRefunds);

        pnlTableCard.add(scrRefunds, java.awt.BorderLayout.CENTER);

        pnlTableActions.setBackground(new java.awt.Color(255, 255, 255));
        pnlTableActions.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));

        btnViewDetails.setBackground(new java.awt.Color(66, 133, 212));
        btnViewDetails.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnViewDetails.setForeground(new java.awt.Color(255, 255, 255));
        btnViewDetails.setText("View Details");
        btnViewDetails.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnViewDetails.setBorderPainted(false);
        btnViewDetails.setFocusPainted(false);
        pnlTableActions.add(btnViewDetails);

        btnRefreshStatus.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRefreshStatus.setForeground(new java.awt.Color(66, 133, 212));
        btnRefreshStatus.setText("Refresh Status");
        btnRefreshStatus.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(66, 133, 212), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnRefreshStatus.setFocusPainted(false);
        pnlTableActions.add(btnRefreshStatus);

        pnlTableCard.add(pnlTableActions, java.awt.BorderLayout.SOUTH);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.6;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 16);
        add(pnlTableCard, gridBagConstraints);

        pnlRequestCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlRequestCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        pnlRequestCard.setPreferredSize(new java.awt.Dimension(340, 600));
        pnlRequestCard.setLayout(new java.awt.GridBagLayout());

        lblRequestTitle.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblRequestTitle.setForeground(new java.awt.Color(32, 52, 81));
        lblRequestTitle.setText("Refund Request");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        pnlRequestCard.add(lblRequestTitle, gridBagConstraints);

        lblRequestHint.setForeground(new java.awt.Color(120, 131, 151));
        lblRequestHint.setText("Load the payment first. Limits come from PaymentProcessor.");
        lblRequestHint.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(2, 0, 10, 0);
        pnlRequestCard.add(lblRequestHint, gridBagConstraints);

        lblPaymentId.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblPaymentId.setForeground(new java.awt.Color(74, 85, 104));
        lblPaymentId.setText("Payment ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlRequestCard.add(lblPaymentId, gridBagConstraints);

        txtPaymentId.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtPaymentId.setForeground(new java.awt.Color(38, 52, 74));
        txtPaymentId.setColumns(12);
        txtPaymentId.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtPaymentId.setToolTipText("Payment ID as shown on the Payments screen");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        pnlRequestCard.add(txtPaymentId, gridBagConstraints);

        btnLoadPayment.setBackground(new java.awt.Color(66, 133, 212));
        btnLoadPayment.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnLoadPayment.setForeground(new java.awt.Color(255, 255, 255));
        btnLoadPayment.setText("Load Payment");
        btnLoadPayment.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnLoadPayment.setBorderPainted(false);
        btnLoadPayment.setFocusPainted(false);
        btnLoadPayment.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoadPaymentActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        pnlRequestCard.add(btnLoadPayment, gridBagConstraints);

        pnlAmounts.setBackground(new java.awt.Color(248, 249, 252));
        pnlAmounts.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createEmptyBorder(10, 12, 4, 12)));
        pnlAmounts.setLayout(new java.awt.GridBagLayout());

        lblOriginalCaption.setForeground(new java.awt.Color(120, 131, 151));
        lblOriginalCaption.setText("Original Payment Amount");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 12);
        pnlAmounts.add(lblOriginalCaption, gridBagConstraints);

        lblOriginalValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblOriginalValue.setForeground(new java.awt.Color(38, 52, 74));
        lblOriginalValue.setText("-");
        lblOriginalValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlAmounts.add(lblOriginalValue, gridBagConstraints);

        lblRefundedCaption.setForeground(new java.awt.Color(120, 131, 151));
        lblRefundedCaption.setText("Already Refunded");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 12);
        pnlAmounts.add(lblRefundedCaption, gridBagConstraints);

        lblRefundedValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblRefundedValue.setForeground(new java.awt.Color(38, 52, 74));
        lblRefundedValue.setText("-");
        lblRefundedValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlAmounts.add(lblRefundedValue, gridBagConstraints);

        lblRemainingCaption.setForeground(new java.awt.Color(120, 131, 151));
        lblRemainingCaption.setText("Remaining Refundable");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 12);
        pnlAmounts.add(lblRemainingCaption, gridBagConstraints);

        lblRemainingValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblRemainingValue.setForeground(new java.awt.Color(38, 52, 74));
        lblRemainingValue.setText("-");
        lblRemainingValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlAmounts.add(lblRemainingValue, gridBagConstraints);

        lblRefundStatusCaption.setForeground(new java.awt.Color(120, 131, 151));
        lblRefundStatusCaption.setText("Refund Status");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 12);
        pnlAmounts.add(lblRefundStatusCaption, gridBagConstraints);

        lblRefundStatusValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblRefundStatusValue.setForeground(new java.awt.Color(38, 52, 74));
        lblRefundStatusValue.setText("-");
        lblRefundStatusValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlAmounts.add(lblRefundStatusValue, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(12, 0, 8, 0);
        pnlRequestCard.add(pnlAmounts, gridBagConstraints);

        btnViewRefundable.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnViewRefundable.setForeground(new java.awt.Color(117, 87, 217));
        btnViewRefundable.setText("View Refundable Amount");
        btnViewRefundable.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(117, 87, 217), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnViewRefundable.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        pnlRequestCard.add(btnViewRefundable, gridBagConstraints);

        lblRefundAmount.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblRefundAmount.setForeground(new java.awt.Color(74, 85, 104));
        lblRefundAmount.setText("Refund Amount");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlRequestCard.add(lblRefundAmount, gridBagConstraints);

        txtRefundAmount.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtRefundAmount.setForeground(new java.awt.Color(38, 52, 74));
        txtRefundAmount.setColumns(10);
        txtRefundAmount.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtRefundAmount.setToolTipText("Must not exceed the remaining refundable amount");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlRequestCard.add(txtRefundAmount, gridBagConstraints);

        lblRefundReason.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblRefundReason.setForeground(new java.awt.Color(74, 85, 104));
        lblRefundReason.setText("Refund Reason");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlRequestCard.add(lblRefundReason, gridBagConstraints);

        cboRefundReason.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cboRefundReason.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Event cancelled", "Event rescheduled", "Duplicate booking", "Customer request", "Other" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlRequestCard.add(cboRefundReason, gridBagConstraints);

        scrRefundNotes.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(227, 230, 238)));
        scrRefundNotes.setPreferredSize(new java.awt.Dimension(300, 70));

        txtRefundNotes.setForeground(new java.awt.Color(38, 52, 74));
        txtRefundNotes.setColumns(20);
        txtRefundNotes.setRows(3);
        txtRefundNotes.setLineWrap(true);
        txtRefundNotes.setWrapStyleWord(true);
        scrRefundNotes.setViewportView(txtRefundNotes);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        pnlRequestCard.add(scrRefundNotes, gridBagConstraints);

        btnRequestRefund.setBackground(new java.awt.Color(117, 87, 217));
        btnRequestRefund.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRequestRefund.setForeground(new java.awt.Color(255, 255, 255));
        btnRequestRefund.setText("Request Refund");
        btnRequestRefund.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnRequestRefund.setBorderPainted(false);
        btnRequestRefund.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        pnlRequestCard.add(btnRequestRefund, gridBagConstraints);

        pnlRequestFiller.setBackground(new java.awt.Color(255, 255, 255));
        pnlRequestFiller.setOpaque(false);
        pnlRequestFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        pnlRequestCard.add(pnlRequestFiller, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.4;
        gridBagConstraints.weighty = 1.0;
        add(pnlRequestCard, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void btnLoadPaymentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoadPaymentActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnLoadPaymentActionPerformed

    /**
     * Opens this screen on its own, without the main window.
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        EventifyWindow.open("Refunds", RefundsPanel::new);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnLoadPayment;
    private javax.swing.JButton btnRefreshStatus;
    private javax.swing.JButton btnRequestRefund;
    private javax.swing.JButton btnViewDetails;
    private javax.swing.JButton btnViewRefundable;
    private javax.swing.JComboBox<String> cboRefundReason;
    private javax.swing.JComboBox<String> cboStatusFilter;
    private javax.swing.JLabel lblOriginalCaption;
    private javax.swing.JLabel lblOriginalValue;
    private javax.swing.JLabel lblPaymentId;
    private javax.swing.JLabel lblRefundAmount;
    private javax.swing.JLabel lblRefundReason;
    private javax.swing.JLabel lblRefundStatusCaption;
    private javax.swing.JLabel lblRefundStatusValue;
    private javax.swing.JLabel lblRefundedCaption;
    private javax.swing.JLabel lblRefundedValue;
    private javax.swing.JLabel lblRemainingCaption;
    private javax.swing.JLabel lblRemainingValue;
    private javax.swing.JLabel lblRequestHint;
    private javax.swing.JLabel lblRequestTitle;
    private javax.swing.JLabel lblRowCount;
    private javax.swing.JLabel lblServiceNotice;
    private javax.swing.JLabel lblStatusFilter;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTableTitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlAmounts;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlRequestCard;
    private javax.swing.JPanel pnlRequestFiller;
    private javax.swing.JPanel pnlTableActions;
    private javax.swing.JPanel pnlTableCard;
    private javax.swing.JPanel pnlTableHeader;
    private javax.swing.JScrollPane scrRefundNotes;
    private javax.swing.JScrollPane scrRefunds;
    private javax.swing.JTable tblRefunds;
    private javax.swing.JTextField txtPaymentId;
    private javax.swing.JTextField txtRefundAmount;
    private javax.swing.JTextArea txtRefundNotes;
    // End of variables declaration//GEN-END:variables
}
