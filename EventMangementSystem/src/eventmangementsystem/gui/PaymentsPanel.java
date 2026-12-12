package eventmangementsystem.gui;

import eventmangementsystem.payment.EventifyBackend;

import eventmangementsystem.payment.EventifyBackend.Feature;
import eventmangementsystem.rmi.dto.EventifyViews.PaymentView;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.JOptionPane;
import javax.swing.RowFilter;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

/**
 * Screen 4 - Payments: payment attempts and their details.
 *
 * Records come from the payments collection of the shared database. Refresh Status reads the record again;
 * when PaymentProcessor is connected it also re-checks a pending payment (never charges again). Retry Payment goes through RemotePaymentService with a
 * new requestId, and only after a failed payment. Nothing is calculated here.
 * Layout: NetBeans GUI Builder form PaymentsPanel.form.
 */
public class PaymentsPanel extends javax.swing.JPanel implements EventifyScreen {

    private EventifyBackend backend;
    private EventifyNavigator navigator;
    private final List<PaymentView> rows = new ArrayList<>();
    private final TableRowSorter<TableModel> sorter;
    private String searchText = "";

    public PaymentsPanel() {
        initComponents();
        EventifyTheme.polish(this);
        sorter = EventifyTheme.styleTable(tblPayments, 5);
        EventifyTheme.styleScroll(scrPayments, scrNotes);
        int[] widths = {90, 80, 80, 100, 110, 120, 130, 150};
        for (int i = 0; i < widths.length; i++) {
            tblPayments.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        btnLoadPayments.addActionListener(e -> refreshData());
        txtBookingFilter.addActionListener(e -> refreshData());
        cboStatusFilter.addActionListener(e -> applyFilters());
        btnViewDetails.addActionListener(e -> {
            PaymentView p = selected(true);
            if (p != null) {
                showDetails(p);
            }
        });
        btnRefreshStatus.addActionListener(e -> refreshSelected());
        btnRetryPayment.addActionListener(e -> retrySelected());
        btnViewRefunds.addActionListener(e -> {
            PaymentView p = selected(true);
            if (p != null) {
                navigator.openRefundsForPayment(p.paymentId());
            }
        });
        tblPayments.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                PaymentView p = selected(false);
                if (p != null) {
                    showDetails(p);
                }
                updateButtons();
            }
        });
        tblPayments.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selected(false) != null) {
                    tabDetails.setSelectedIndex(0);
                }
            }
        });
        clearDetails();
        updateButtons();
    }

    @Override
    public void bind(EventifyBackend backend, EventifyNavigator navigator) {
        this.backend = backend;
        this.navigator = navigator;
        String notice = backend.unavailableReason(Feature.REMOTE_PAYMENT);
        if (backend.isGatewaySimulated()) {
            notice = PaymentFlow.SIMULATED_NOTICE + (notice == null ? "" : " " + notice);
        }
        EventifyTheme.showNotice(lblServiceNotice, notice);
        refreshData();
    }

    /** Opens the screen filtered on one booking. */
    public void showBooking(String bookingId) {
        txtBookingFilter.setText(bookingId == null ? "" : bookingId);
        refreshData();
    }

    @Override
    public void refreshData() {
        String booking = txtBookingFilter.getText().trim();
        EventifyTheme.showEmptyText(tblPayments, "Loading...");
        EventifyWorker.run(this, () -> backend.listPayments(booking.isEmpty() ? null : booking), list -> {
            String keep = selected(false) == null ? null : selected(false).paymentId();
            rows.clear();
            rows.addAll(list);
            List<Object[]> data = new ArrayList<>();
            for (PaymentView p : list) {
                data.add(new Object[]{p.paymentId(), p.bookingId(), p.attendeeId(), EventifyTheme.money(p.amount()), p.method(),
                    p.status(), p.date(), p.reference()});
            }
            EventifyTheme.setRows(tblPayments, data);
            EventifyTheme.showEmptyText(tblPayments, booking.isEmpty() ? "No payments recorded." : "No payments for booking " + booking + ".");
            applyFilters();
            select(keep);
            updateButtons();
            if (isShowing()) {
                navigator.setStatus("Payments loaded: " + list.size() + ".");
            }
        }, error -> {
            rows.clear();
            EventifyTheme.setRows(tblPayments, List.of());
            EventifyTheme.showEmptyText(tblPayments, EventifyWorker.friendly(error));
            lblRowCount.setText("unavailable");
            clearDetails();
            updateButtons();
            if (isShowing()) {
                navigator.setStatus(EventifyWorker.friendly(error));
            }
        }, btnLoadPayments);
    }

    private void select(String paymentId) {
        if (paymentId == null) {
            clearDetails();
            return;
        }
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).paymentId().equals(paymentId)) {
                int view = tblPayments.convertRowIndexToView(i);
                if (view >= 0) {
                    tblPayments.setRowSelectionInterval(view, view);
                    showDetails(rows.get(i));
                }
                return;
            }
        }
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
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(status) + "$", 5));
        }
        if (!searchText.isBlank()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(searchText)));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        lblRowCount.setText(tblPayments.getRowCount() + " of " + rows.size() + " payments");
    }

    private PaymentView selected(boolean tell) {
        int row = tblPayments.getSelectedRow();
        if (row < 0) {
            if (tell) {
                JOptionPane.showMessageDialog(this, "Select a payment in the table first.", "Payments", JOptionPane.INFORMATION_MESSAGE);
            }
            return null;
        }
        return rows.get(tblPayments.convertRowIndexToModel(row));
    }

    private void updateButtons() {
        PaymentView p = selected(false);
        btnViewDetails.setEnabled(p != null);
        btnRefreshStatus.setEnabled(p != null);
        btnRetryPayment.setEnabled(p != null && "FAILED".equals(p.status()) && backend.unavailableReason(Feature.REMOTE_PAYMENT) == null);
        btnViewRefunds.setEnabled(p != null);
    }

    private void showDetails(PaymentView p) {
        lblValPaymentId.setText(p.paymentId());
        lblValBookingId.setText(p.bookingId());
        lblValAttendeeId.setText(p.attendeeId());
        lblValAmount.setText(EventifyTheme.money(p.amount()));
        lblValMethod.setText(p.method());
        lblValStatus.setText(p.status());
        lblValStatus.setForeground(EventifyTheme.statusColor(p.status()));
        lblValDate.setText(p.date());
        lblValReference.setText(p.reference());
        lblValReference.setToolTipText(p.reference());
        lblValRefundable.setText("-");
        EventifyWorker.run(this, () -> backend.refundableInfo(p.paymentId()), info -> {
            if (p.equals(selected(false))) {
                lblValRefundable.setText(EventifyTheme.money(info.remainingRefundable()));
                lblValRefundable.setToolTipText(info.note());
            }
        }, error -> navigator.setStatus(EventifyWorker.friendly(error)));
        lblValFinalised.setText(p.finalised());
        lblValSource.setText(p.source());
        String meaning = switch (p.status()) {
            case "SUCCESSFUL" -> "The gateway reported this payment as successful. Refunds are possible up to the refundable amount.";
            case "PENDING" -> "Waiting for the gateway. Refresh Status asks the gateway again; it never charges twice.";
            case "FAILED" -> "The gateway refused this payment. Retry Payment starts a new attempt with a new request id.";
            default -> "";
        };
        txtNotes.setText((backend.isGatewaySimulated() ? PaymentFlow.SIMULATED_NOTICE + "\n\n" : "") + meaning
                + "\n\nThe payment method is not stored on Payment.");
        txtNotes.setCaretPosition(0);
        lblDetailsHint.setText("Showing " + p.paymentId() + ".");
    }

    private void clearDetails() {
        for (javax.swing.JLabel l : new javax.swing.JLabel[]{lblValPaymentId, lblValBookingId, lblValAttendeeId, lblValAmount,
            lblValMethod, lblValStatus, lblValDate, lblValReference, lblValRefundable, lblValFinalised, lblValSource}) {
            l.setText("-");
        }
        txtNotes.setText("");
        lblDetailsHint.setText("Select a row, then click View Details.");
    }

    private void refreshSelected() {
        PaymentView p = selected(true);
        if (p == null) {
            return;
        }
        EventifyWorker.run(this, () -> {
            if ("PENDING".equals(p.status()) && backend.unavailableReason(Feature.PAYMENT_PROCESSOR) == null) {
                return "Payment " + p.paymentId() + ": " + backend.recheckPayment(p.paymentId())
                        + " (re-checked with the gateway, nothing charged).";
            }
            for (PaymentView stored : backend.listPayments(p.bookingId())) {
                if (stored.paymentId().equals(p.paymentId())) {
                    return "Payment " + p.paymentId() + ": " + stored.status() + " (stored record; the gateway was not asked).";
                }
            }
            return "Payment " + p.paymentId() + " is no longer stored.";
        }, message -> {
            if (navigator != null) {
                navigator.setStatus(message);
            }
            JOptionPane.showMessageDialog(this, message + (backend.isGatewaySimulated() ? "\n\n" + PaymentFlow.SIMULATED_NOTICE : ""),
                    "Payment status", JOptionPane.INFORMATION_MESSAGE);
            refreshData();
        }, btnRefreshStatus);
    }

    private void retrySelected() {
        PaymentView p = selected(true);
        if (p == null) {
            return;
        }
        if (!"FAILED".equals(p.status())) {
            JOptionPane.showMessageDialog(this, "Retry is only possible after a failed payment.", "Payments", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Retry the payment for booking " + p.bookingId() + "?"
                + (backend.isGatewaySimulated() ? "\n\n" + PaymentFlow.SIMULATED_NOTICE : ""), "Retry payment",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        String requestId = PaymentFlow.newRequestId(p.bookingId());
        EventifyWorker.run(this, () -> backend.retryPayment(p.bookingId(), requestId), status -> {
            PaymentFlow.onStatus(p.bookingId(), status);
            JOptionPane.showMessageDialog(this, PaymentFlow.describe(status, backend.isGatewaySimulated()), "Retry payment",
                    PaymentFlow.PAYMENT_SUCCESSFUL.equals(status) ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
            refreshData();
        }, btnRetryPayment);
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
        lblBookingFilter = new javax.swing.JLabel();
        txtBookingFilter = new javax.swing.JTextField();
        btnLoadPayments = new javax.swing.JButton();
        lblStatusFilter = new javax.swing.JLabel();
        cboStatusFilter = new javax.swing.JComboBox<>();
        pnlTableCard = new javax.swing.JPanel();
        pnlTableHeader = new javax.swing.JPanel();
        lblTableTitle = new javax.swing.JLabel();
        lblRowCount = new javax.swing.JLabel();
        scrPayments = new javax.swing.JScrollPane();
        tblPayments = new javax.swing.JTable();
        pnlTableActions = new javax.swing.JPanel();
        btnViewDetails = new javax.swing.JButton();
        btnRefreshStatus = new javax.swing.JButton();
        btnRetryPayment = new javax.swing.JButton();
        btnViewRefunds = new javax.swing.JButton();
        pnlDetailsCard = new javax.swing.JPanel();
        lblDetailsTitle = new javax.swing.JLabel();
        tabDetails = new javax.swing.JTabbedPane();
        pnlOverview = new javax.swing.JPanel();
        lblCapPaymentId = new javax.swing.JLabel();
        lblValPaymentId = new javax.swing.JLabel();
        lblCapBookingId = new javax.swing.JLabel();
        lblValBookingId = new javax.swing.JLabel();
        lblCapAttendeeId = new javax.swing.JLabel();
        lblValAttendeeId = new javax.swing.JLabel();
        lblCapAmount = new javax.swing.JLabel();
        lblValAmount = new javax.swing.JLabel();
        lblCapMethod = new javax.swing.JLabel();
        lblValMethod = new javax.swing.JLabel();
        lblCapStatus = new javax.swing.JLabel();
        lblValStatus = new javax.swing.JLabel();
        lblCapDate = new javax.swing.JLabel();
        lblValDate = new javax.swing.JLabel();
        lblCapReference = new javax.swing.JLabel();
        lblValReference = new javax.swing.JLabel();
        pnlOverviewFiller = new javax.swing.JPanel();
        pnlAudit = new javax.swing.JPanel();
        lblCapRefundable = new javax.swing.JLabel();
        lblValRefundable = new javax.swing.JLabel();
        lblCapFinalised = new javax.swing.JLabel();
        lblValFinalised = new javax.swing.JLabel();
        lblCapSource = new javax.swing.JLabel();
        lblValSource = new javax.swing.JLabel();
        lblNotes = new javax.swing.JLabel();
        scrNotes = new javax.swing.JScrollPane();
        txtNotes = new javax.swing.JTextArea();
        lblDetailsHint = new javax.swing.JLabel();

        setBackground(new java.awt.Color(245, 246, 250));
        setLayout(new java.awt.GridBagLayout());

        pnlHeader.setBackground(new java.awt.Color(32, 52, 81));
        pnlHeader.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(204, 204, 255));
        lblTitle.setText("Payments");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        pnlHeader.add(lblTitle, gridBagConstraints);

        lblSubtitle.setForeground(new java.awt.Color(255, 255, 255));
        lblSubtitle.setText("Payment attempts recorded by PaymentProcessor");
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

        lblBookingFilter.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblBookingFilter.setForeground(new java.awt.Color(255, 255, 255));
        lblBookingFilter.setText("Booking ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        pnlHeader.add(lblBookingFilter, gridBagConstraints);

        txtBookingFilter.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtBookingFilter.setForeground(new java.awt.Color(38, 52, 74));
        txtBookingFilter.setColumns(9);
        txtBookingFilter.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtBookingFilter.setToolTipText("Leave empty to show the latest payments of every booking");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        pnlHeader.add(txtBookingFilter, gridBagConstraints);

        btnLoadPayments.setBackground(new java.awt.Color(66, 133, 212));
        btnLoadPayments.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnLoadPayments.setForeground(new java.awt.Color(255, 255, 255));
        btnLoadPayments.setText("Load");
        btnLoadPayments.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnLoadPayments.setBorderPainted(false);
        btnLoadPayments.setFocusPainted(false);
        btnLoadPayments.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoadPaymentsActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 16);
        pnlHeader.add(btnLoadPayments, gridBagConstraints);

        lblStatusFilter.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblStatusFilter.setForeground(new java.awt.Color(255, 255, 255));
        lblStatusFilter.setText("Status");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
        pnlHeader.add(lblStatusFilter, gridBagConstraints);

        cboStatusFilter.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        cboStatusFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All", "SUCCESSFUL", "PENDING", "FAILED" }));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 5;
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
        lblTableTitle.setText("Payment Records");
        pnlTableHeader.add(lblTableTitle, java.awt.BorderLayout.WEST);

        lblRowCount.setForeground(new java.awt.Color(120, 131, 151));
        lblRowCount.setText("0 payments");
        pnlTableHeader.add(lblRowCount, java.awt.BorderLayout.EAST);

        pnlTableCard.add(pnlTableHeader, java.awt.BorderLayout.NORTH);

        scrPayments.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(227, 230, 238)));
        scrPayments.setPreferredSize(new java.awt.Dimension(460, 380));

        tblPayments.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblPayments.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Payment ID", "Booking ID", "Attendee ID", "Amount", "Payment Method", "Payment Status", "Payment Date", "Transaction Reference"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblPayments.setFillsViewportHeight(true);
        tblPayments.setGridColor(new java.awt.Color(227, 230, 238));
        tblPayments.setRowHeight(32);
        tblPayments.setSelectionBackground(new java.awt.Color(236, 231, 251));
        tblPayments.setSelectionForeground(new java.awt.Color(38, 52, 74));
        scrPayments.setViewportView(tblPayments);

        pnlTableCard.add(scrPayments, java.awt.BorderLayout.CENTER);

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

        btnRetryPayment.setBackground(new java.awt.Color(117, 87, 217));
        btnRetryPayment.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRetryPayment.setForeground(new java.awt.Color(255, 255, 255));
        btnRetryPayment.setText("Retry Payment");
        btnRetryPayment.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnRetryPayment.setBorderPainted(false);
        btnRetryPayment.setFocusPainted(false);
        pnlTableActions.add(btnRetryPayment);

        btnViewRefunds.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnViewRefunds.setForeground(new java.awt.Color(117, 87, 217));
        btnViewRefunds.setText("View Refunds");
        btnViewRefunds.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(117, 87, 217), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnViewRefunds.setFocusPainted(false);
        pnlTableActions.add(btnViewRefunds);

        pnlTableCard.add(pnlTableActions, java.awt.BorderLayout.SOUTH);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.66;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 16);
        add(pnlTableCard, gridBagConstraints);

        pnlDetailsCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlDetailsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        pnlDetailsCard.setPreferredSize(new java.awt.Dimension(320, 480));
        pnlDetailsCard.setLayout(new java.awt.BorderLayout(0, 10));

        lblDetailsTitle.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblDetailsTitle.setForeground(new java.awt.Color(32, 52, 81));
        lblDetailsTitle.setText("Payment Details");
        pnlDetailsCard.add(lblDetailsTitle, java.awt.BorderLayout.NORTH);

        tabDetails.setBackground(new java.awt.Color(255, 255, 255));
        tabDetails.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N

        pnlOverview.setBackground(new java.awt.Color(255, 255, 255));
        pnlOverview.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 10, 10, 10));
        pnlOverview.setLayout(new java.awt.GridBagLayout());

        lblCapPaymentId.setForeground(new java.awt.Color(120, 131, 151));
        lblCapPaymentId.setText("Payment ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 12);
        pnlOverview.add(lblCapPaymentId, gridBagConstraints);

        lblValPaymentId.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblValPaymentId.setForeground(new java.awt.Color(38, 52, 74));
        lblValPaymentId.setText("-");
        lblValPaymentId.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlOverview.add(lblValPaymentId, gridBagConstraints);

        lblCapBookingId.setForeground(new java.awt.Color(120, 131, 151));
        lblCapBookingId.setText("Booking ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 12);
        pnlOverview.add(lblCapBookingId, gridBagConstraints);

        lblValBookingId.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblValBookingId.setForeground(new java.awt.Color(38, 52, 74));
        lblValBookingId.setText("-");
        lblValBookingId.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlOverview.add(lblValBookingId, gridBagConstraints);

        lblCapAttendeeId.setForeground(new java.awt.Color(120, 131, 151));
        lblCapAttendeeId.setText("Attendee ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 12);
        pnlOverview.add(lblCapAttendeeId, gridBagConstraints);

        lblValAttendeeId.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblValAttendeeId.setForeground(new java.awt.Color(38, 52, 74));
        lblValAttendeeId.setText("-");
        lblValAttendeeId.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlOverview.add(lblValAttendeeId, gridBagConstraints);

        lblCapAmount.setForeground(new java.awt.Color(120, 131, 151));
        lblCapAmount.setText("Amount");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 12);
        pnlOverview.add(lblCapAmount, gridBagConstraints);

        lblValAmount.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblValAmount.setForeground(new java.awt.Color(38, 52, 74));
        lblValAmount.setText("-");
        lblValAmount.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlOverview.add(lblValAmount, gridBagConstraints);

        lblCapMethod.setForeground(new java.awt.Color(120, 131, 151));
        lblCapMethod.setText("Payment Method");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 12);
        pnlOverview.add(lblCapMethod, gridBagConstraints);

        lblValMethod.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblValMethod.setForeground(new java.awt.Color(38, 52, 74));
        lblValMethod.setText("-");
        lblValMethod.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlOverview.add(lblValMethod, gridBagConstraints);

        lblCapStatus.setForeground(new java.awt.Color(120, 131, 151));
        lblCapStatus.setText("Payment Status");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 12);
        pnlOverview.add(lblCapStatus, gridBagConstraints);

        lblValStatus.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblValStatus.setForeground(new java.awt.Color(38, 52, 74));
        lblValStatus.setText("-");
        lblValStatus.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlOverview.add(lblValStatus, gridBagConstraints);

        lblCapDate.setForeground(new java.awt.Color(120, 131, 151));
        lblCapDate.setText("Payment Date");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 12);
        pnlOverview.add(lblCapDate, gridBagConstraints);

        lblValDate.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblValDate.setForeground(new java.awt.Color(38, 52, 74));
        lblValDate.setText("-");
        lblValDate.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlOverview.add(lblValDate, gridBagConstraints);

        lblCapReference.setForeground(new java.awt.Color(120, 131, 151));
        lblCapReference.setText("Transaction Reference");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 12);
        pnlOverview.add(lblCapReference, gridBagConstraints);

        lblValReference.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblValReference.setForeground(new java.awt.Color(38, 52, 74));
        lblValReference.setText("-");
        lblValReference.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlOverview.add(lblValReference, gridBagConstraints);

        pnlOverviewFiller.setBackground(new java.awt.Color(255, 255, 255));
        pnlOverviewFiller.setOpaque(false);
        pnlOverviewFiller.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        pnlOverview.add(pnlOverviewFiller, gridBagConstraints);

        tabDetails.addTab("Overview", pnlOverview);

        pnlAudit.setBackground(new java.awt.Color(255, 255, 255));
        pnlAudit.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 10, 10, 10));
        pnlAudit.setLayout(new java.awt.GridBagLayout());

        lblCapRefundable.setForeground(new java.awt.Color(120, 131, 151));
        lblCapRefundable.setText("Refundable Amount");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 12);
        pnlAudit.add(lblCapRefundable, gridBagConstraints);

        lblValRefundable.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblValRefundable.setForeground(new java.awt.Color(38, 52, 74));
        lblValRefundable.setText("-");
        lblValRefundable.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlAudit.add(lblValRefundable, gridBagConstraints);

        lblCapFinalised.setForeground(new java.awt.Color(120, 131, 151));
        lblCapFinalised.setText("Checkout Finalised");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 12);
        pnlAudit.add(lblCapFinalised, gridBagConstraints);

        lblValFinalised.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblValFinalised.setForeground(new java.awt.Color(38, 52, 74));
        lblValFinalised.setText("-");
        lblValFinalised.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlAudit.add(lblValFinalised, gridBagConstraints);

        lblCapSource.setForeground(new java.awt.Color(120, 131, 151));
        lblCapSource.setText("Data Source");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 12);
        pnlAudit.add(lblCapSource, gridBagConstraints);

        lblValSource.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblValSource.setForeground(new java.awt.Color(38, 52, 74));
        lblValSource.setText("-");
        lblValSource.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlAudit.add(lblValSource, gridBagConstraints);

        lblNotes.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblNotes.setForeground(new java.awt.Color(74, 85, 104));
        lblNotes.setText("Notes");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(6, 0, 4, 0);
        pnlAudit.add(lblNotes, gridBagConstraints);

        scrNotes.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(227, 230, 238)));
        scrNotes.setPreferredSize(new java.awt.Dimension(260, 110));

        txtNotes.setForeground(new java.awt.Color(38, 52, 74));
        txtNotes.setColumns(20);
        txtNotes.setRows(5);
        txtNotes.setLineWrap(true);
        txtNotes.setWrapStyleWord(true);
        txtNotes.setEditable(false);
        txtNotes.setBackground(new java.awt.Color(248, 249, 252));
        scrNotes.setViewportView(txtNotes);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        pnlAudit.add(scrNotes, gridBagConstraints);

        tabDetails.addTab("Refunds & Audit", pnlAudit);

        pnlDetailsCard.add(tabDetails, java.awt.BorderLayout.CENTER);

        lblDetailsHint.setForeground(new java.awt.Color(120, 131, 151));
        lblDetailsHint.setText("Select a row, then click View Details.");
        lblDetailsHint.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        pnlDetailsCard.add(lblDetailsHint, java.awt.BorderLayout.SOUTH);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.34;
        gridBagConstraints.weighty = 1.0;
        add(pnlDetailsCard, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void btnLoadPaymentsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoadPaymentsActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnLoadPaymentsActionPerformed

    /**
     * Opens this screen on its own, without the main window.
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        EventifyWindow.open("Payments", PaymentsPanel::new);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnLoadPayments;
    private javax.swing.JButton btnRefreshStatus;
    private javax.swing.JButton btnRetryPayment;
    private javax.swing.JButton btnViewDetails;
    private javax.swing.JButton btnViewRefunds;
    private javax.swing.JComboBox<String> cboStatusFilter;
    private javax.swing.JLabel lblBookingFilter;
    private javax.swing.JLabel lblCapAmount;
    private javax.swing.JLabel lblCapAttendeeId;
    private javax.swing.JLabel lblCapBookingId;
    private javax.swing.JLabel lblCapDate;
    private javax.swing.JLabel lblCapFinalised;
    private javax.swing.JLabel lblCapMethod;
    private javax.swing.JLabel lblCapPaymentId;
    private javax.swing.JLabel lblCapReference;
    private javax.swing.JLabel lblCapRefundable;
    private javax.swing.JLabel lblCapSource;
    private javax.swing.JLabel lblCapStatus;
    private javax.swing.JLabel lblDetailsHint;
    private javax.swing.JLabel lblDetailsTitle;
    private javax.swing.JLabel lblNotes;
    private javax.swing.JLabel lblRowCount;
    private javax.swing.JLabel lblServiceNotice;
    private javax.swing.JLabel lblStatusFilter;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTableTitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblValAmount;
    private javax.swing.JLabel lblValAttendeeId;
    private javax.swing.JLabel lblValBookingId;
    private javax.swing.JLabel lblValDate;
    private javax.swing.JLabel lblValFinalised;
    private javax.swing.JLabel lblValMethod;
    private javax.swing.JLabel lblValPaymentId;
    private javax.swing.JLabel lblValReference;
    private javax.swing.JLabel lblValRefundable;
    private javax.swing.JLabel lblValSource;
    private javax.swing.JLabel lblValStatus;
    private javax.swing.JPanel pnlAudit;
    private javax.swing.JPanel pnlDetailsCard;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlOverview;
    private javax.swing.JPanel pnlOverviewFiller;
    private javax.swing.JPanel pnlTableActions;
    private javax.swing.JPanel pnlTableCard;
    private javax.swing.JPanel pnlTableHeader;
    private javax.swing.JScrollPane scrNotes;
    private javax.swing.JScrollPane scrPayments;
    private javax.swing.JTabbedPane tabDetails;
    private javax.swing.JTable tblPayments;
    private javax.swing.JTextField txtBookingFilter;
    private javax.swing.JTextArea txtNotes;
    // End of variables declaration//GEN-END:variables
}
