package eventmangementsystem.gui;

import eventmangementsystem.payment.EventifyBackend;

import eventmangementsystem.payment.EventifyBackend.Feature;
import eventmangementsystem.rmi.dto.EventifyViews.BookingPreview;
import eventmangementsystem.rmi.dto.EventifyViews.TicketLine;
import eventmangementsystem.util.KeyValuePair;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.JOptionPane;
import javax.swing.Timer;

/**
 * Screen 3 - Checkout (decision H-1: runs in the server JVM).
 *
 * Booking information, ticket items and the order summary come from the backend: CheckoutService
 * prices the order and PromotionManager validates the code; this screen never calculates a discount or
 * confirms a booking. Payment goes through RemotePaymentService (pay, retry, status) with the requestId
 * rule from {@link PaymentFlow}, polling every 2 seconds while a payment is pending.
 * Layout: NetBeans GUI Builder form CheckoutPanel.form.
 */
public class CheckoutPanel extends javax.swing.JPanel implements EventifyScreen {

    private static final Pattern BOOKING_ID = Pattern.compile("[A-Za-z0-9_-]{3,60}");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");

    private EventifyBackend backend;
    private EventifyNavigator navigator;
    private BookingPreview booking;
    private String checkoutId;
    private String checkoutStatus = "NONE";
    private String paymentStatus;
    private Timer pollTimer;
    private int polls;

    public CheckoutPanel() {
        initComponents();
        EventifyTheme.polish(this);
        EventifyTheme.styleTable(tblTicketItems);
        EventifyTheme.styleScroll(scrTicketItems, scrActivityLog);

        btnLoadBooking.addActionListener(e -> loadBooking());
        txtBookingId.addActionListener(e -> loadBooking());
        btnApplyPromotion.addActionListener(e -> applyPromotion());
        txtPromoCode.addActionListener(e -> applyPromotion());
        btnStartCheckout.addActionListener(e -> startCheckout());
        btnContinuePayment.addActionListener(e -> continuePayment());
        btnRefreshStatus.addActionListener(e -> refreshStatus());
        btnCancelCheckout.addActionListener(e -> cancelCheckout());
        btnClear.addActionListener(e -> startNewCheckout());
        clearSummary();
        updateButtons();
    }

    @Override
    public void bind(EventifyBackend backend, EventifyNavigator navigator) {
        this.backend = backend;
        this.navigator = navigator;
        String notice = backend.unavailableReason(Feature.CHECKOUT);
        if (notice == null) {
            notice = backend.unavailableReason(Feature.REMOTE_PAYMENT);
        }
        if (notice == null && backend.isGatewaySimulated()) {
            notice = PaymentFlow.SIMULATED_NOTICE;
        }
        EventifyTheme.showNotice(lblServiceNotice, notice);
        EventifyTheme.showEmptyText(tblTicketItems, "No booking loaded.");
        updateButtons();
    }

    @Override
    public void refreshData() {
        if (checkoutId != null) {
            refreshStatus();
        }
    }

    /** Clears the screen for a new checkout. */
    public void startNewCheckout() {
        stopPolling();
        booking = null;
        checkoutId = null;
        checkoutStatus = "NONE";
        paymentStatus = null;
        txtBookingId.setText("");
        txtAttendeeId.setText("");
        txtEventId.setText("");
        txtBookingType.setText("");
        txtBookingDate.setText("");
        txtPromoCode.setText("");
        EventifyTheme.setRows(tblTicketItems, List.of());
        EventifyTheme.showEmptyText(tblTicketItems, "No booking loaded.");
        lblBookingSource.setText("Booking details are provided by the booking service.");
        clearSummary();
        updateButtons();
        txtBookingId.requestFocusInWindow();
    }

    // ------------------------------------------------------------------ booking

    private String bookingId() {
        String id = txtBookingId.getText().trim();
        if (!BOOKING_ID.matcher(id).matches()) {
            JOptionPane.showMessageDialog(this, "Enter a valid Booking ID: letters, digits, - or _.", "Checkout", JOptionPane.WARNING_MESSAGE);
            txtBookingId.requestFocusInWindow();
            return null;
        }
        return id;
    }

    private void loadBooking() {
        String id = bookingId();
        if (id == null) {
            return;
        }
        stopPolling();
        checkoutId = null;
        clearSummary();
        EventifyWorker.run(this, () -> {
            BookingPreview preview = null;
            String problem = null;
            try {
                preview = backend.loadBooking(id);
            } catch (UnsupportedOperationException e) {
                problem = e.getMessage();
            }
            return new Object[]{preview, problem, backend.checkoutStatus(id)};
        }, result -> {
            booking = (BookingPreview) result[0];
            checkoutStatus = (String) result[2];
            if (booking != null) {
                txtAttendeeId.setText(booking.attendeeId());
                txtEventId.setText(booking.eventId());
                txtBookingType.setText(booking.bookingType());
                txtBookingDate.setText(booking.bookingDate());
                List<Object[]> rows = new ArrayList<>();
                for (TicketLine t : booking.items()) {
                    rows.add(new Object[]{t.ticketType(), t.quantity(), EventifyTheme.money(t.unitPrice()), EventifyTheme.money(t.subtotal())});
                }
                EventifyTheme.setRows(tblTicketItems, rows);
                EventifyTheme.showEmptyText(tblTicketItems, "This booking has no ticket lines.");
                lblBaseAmountValue.setText(EventifyTheme.money(booking.baseAmount()));
                lblBookingSource.setText(booking.source());
                log("Booking " + id + " loaded. Checkout status: " + checkoutStatus + ".");
            } else {
                txtAttendeeId.setText("-");
                txtEventId.setText("-");
                txtBookingType.setText("-");
                txtBookingDate.setText("-");
                EventifyTheme.setRows(tblTicketItems, List.of());
                EventifyTheme.showEmptyText(tblTicketItems, "Booking details unavailable.");
                lblBookingSource.setText("Booking not loaded: check the Booking ID and that you are signed in as the attendee who made it.");
                log(((String) result[1]).split("\n")[0]);
            }
            lblPaymentStatusValue.setToolTipText("Checkout status: " + checkoutStatus);
            updateButtons();
        }, error -> {
            String problem = EventifyWorker.friendly(error).split("\n")[0];
            lblBookingSource.setText("Booking " + id + " was not loaded.");
            log("Booking " + id + " not loaded. " + problem);
            EventifyWorker.showError(this, error);
        }, btnLoadBooking);
    }

    // ------------------------------------------------------------------ promotion code

    private void applyPromotion() {
        String id = bookingId();
        if (id == null) {
            return;
        }
        String code = txtPromoCode.getText().trim();
        if (code.isEmpty()) {
            showFeedback("Enter a promotion code first.", EventifyTheme.MUTED);
            return;
        }
        if (checkoutId != null && isOpen(checkoutStatus)) {
            JOptionPane.showMessageDialog(this, "A code cannot be changed on an open checkout.\n"
                    + "Cancel the checkout, then start it again with the new code.", "Checkout", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String attendee = booking == null ? "" : booking.attendeeId();
        EventifyWorker.run(this, () -> backend.validatePromotion(code, attendee, id), valid -> {
            if (valid) {
                showFeedback("Code " + code.toUpperCase() + " is valid for this booking. CheckoutService applies it when you start checkout.",
                        EventifyTheme.GREEN);
                lblDiscountValue.setText("applied at checkout");
                log("Promotion " + code.toUpperCase() + " validated by PromotionManager.");
            } else {
                showFeedback("Code " + code.toUpperCase() + " is not valid for this booking.", EventifyTheme.RED);
                lblDiscountValue.setText("-");
                log("Promotion " + code.toUpperCase() + " refused.");
            }
        }, btnApplyPromotion);
    }

    private void showFeedback(String text, java.awt.Color color) {
        lblPromoFeedback.setText(text);
        lblPromoFeedback.setToolTipText(text);
        lblPromoFeedback.setForeground(color);
    }

    // ------------------------------------------------------------------ checkout

    private void startCheckout() {
        String id = bookingId();
        if (id == null) {
            return;
        }
        String code = txtPromoCode.getText().trim();
        EventifyWorker.run(this, () -> {
            String newId = backend.startCheckout(id, code.isEmpty() ? null : code);
            return new Object[]{newId, backend.orderSummary(newId)};
        }, result -> {
            checkoutId = (String) result[0];
            @SuppressWarnings("unchecked")
            List<KeyValuePair<String, String>> summary = (List<KeyValuePair<String, String>>) result[1];
            showSummary(summary);
            log("Checkout " + checkoutId + " started" + (code.isEmpty() ? "" : " with code " + code.toUpperCase()) + ".");
        }, btnStartCheckout);
    }

    private void showSummary(List<KeyValuePair<String, String>> summary) {
        if (summary == null || summary.isEmpty()) {
            log("Order summary not found.");
            return;
        }
        String promo = value(summary, "promoCode");
        lblCheckoutIdValue.setText(value(summary, "checkoutId"));
        lblBaseAmountValue.setText(EventifyTheme.money(value(summary, "subtotal")));
        lblDiscountValue.setText("- " + EventifyTheme.money(value(summary, "discount")));
        lblFinalTotalValue.setText(EventifyTheme.money(value(summary, "total")));
        lblExpiresValue.setText(value(summary, "expiresAt").replace('T', ' '));
        if (promo != null && !promo.isBlank()) {
            txtPromoCode.setText(promo);
            showFeedback("Code " + promo + " applied by CheckoutService.", EventifyTheme.GREEN);
        }
        checkoutStatus = value(summary, "status");
        lblPaymentStatusValue.setToolTipText("Checkout status: " + checkoutStatus);
        showPaymentBadge();
        updateButtons();
    }

    private void refreshStatus() {
        String id = bookingId();
        if (id == null) {
            return;
        }
        String currentCheckout = checkoutId;
        EventifyWorker.run(this, () -> {
            String status = backend.checkoutStatus(id);
            List<KeyValuePair<String, String>> summary = currentCheckout == null ? null : backend.orderSummary(currentCheckout);
            String payment;
            try {
                payment = backend.queryPaymentStatus(id);
            } catch (Exception e) {
                payment = null;
            }
            return new Object[]{status, summary, payment};
        }, result -> {
            checkoutStatus = (String) result[0];
            @SuppressWarnings("unchecked")
            List<KeyValuePair<String, String>> summary = (List<KeyValuePair<String, String>>) result[1];
            if (summary != null) {
                showSummary(summary);
            }
            if (result[2] != null) {
                paymentStatus = (String) result[2];
            }
            showPaymentBadge();
            updateButtons();
            log("Status refreshed: checkout " + checkoutStatus + (paymentStatus == null ? "" : ", payment " + paymentStatus) + ".");
        }, btnRefreshStatus);
    }

    private void cancelCheckout() {
        if (checkoutId == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Cancel checkout " + checkoutId + "?\nReserved tickets are released.",
                "Cancel checkout", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        String id = checkoutId;
        EventifyWorker.run(this, () -> backend.cancelCheckout(id), cancelled -> {
            if (cancelled) {
                log("Checkout " + id + " cancelled.");
                checkoutStatus = "CANCELLED";
                showPaymentBadge();
            } else {
                JOptionPane.showMessageDialog(this, "Cannot cancel now: a payment is pending or done, or the checkout is completed.",
                        "Checkout", JOptionPane.INFORMATION_MESSAGE);
            }
            updateButtons();
        }, btnCancelCheckout);
    }

    // ------------------------------------------------------------------ payment (RemotePaymentService)

    private void continuePayment() {
        String id = bookingId();
        if (id == null || checkoutId == null) {
            return;
        }
        boolean retry = PaymentFlow.PAYMENT_FAILED.equals(paymentStatus) || "PAYMENT_FAILED".equals(checkoutStatus);
        String message = (retry ? "Retry the payment for booking " : "Pay for booking ") + id + "?\n"
                + "Amount (fixed by the server): " + lblFinalTotalValue.getText()
                + (backend.isGatewaySimulated() ? "\n\n" + PaymentFlow.SIMULATED_NOTICE : "");
        if (JOptionPane.showConfirmDialog(this, message, retry ? "Retry payment" : "Continue to payment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String requestId = retry ? PaymentFlow.newRequestId(id) : PaymentFlow.requestIdFor(id);
        log((retry ? "Retrying" : "Submitting") + " payment (request " + requestId.substring(0, 8) + "...).");
        EventifyWorker.run(this, () -> retry ? backend.retryPayment(id, requestId) : backend.submitPayment(id, requestId),
                status -> handlePaymentStatus(id, status, true),
                error -> {
                    log("Cannot reach the payment server. The same request will be repeated on retry.");
                    EventifyWorker.showError(this, error);
                }, btnContinuePayment);
    }

    private void handlePaymentStatus(String bookingId, String status, boolean tellUser) {
        paymentStatus = status;
        PaymentFlow.onStatus(bookingId, status);
        log("Payment status: " + status + (backend.isGatewaySimulated() ? " (simulated gateway)." : "."));
        showPaymentBadge();
        if (PaymentFlow.PAYMENT_PENDING.equals(status)) {
            startPolling(bookingId);
        } else {
            stopPolling();
        }
        if (tellUser && !PaymentFlow.PAYMENT_PENDING.equals(status)) {
            int type = PaymentFlow.PAYMENT_SUCCESSFUL.equals(status) ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE;
            JOptionPane.showMessageDialog(this, PaymentFlow.describe(status, backend.isGatewaySimulated()), "Payment", type);
        }
        if (!PaymentFlow.PAYMENT_PENDING.equals(status)) {
            refreshStatus();
        }
        updateButtons();
    }

    private void startPolling(String bookingId) {
        if (pollTimer != null && pollTimer.isRunning()) {
            return;
        }
        polls = 0;
        pollTimer = new Timer(PaymentFlow.POLL_INTERVAL_MILLIS, e -> {
            polls++;
            if (polls > PaymentFlow.MAX_POLLS) {
                stopPolling();
                log("Still pending after 30 seconds. Click Refresh Status to check again.");
                return;
            }
            EventifyWorker.run(this, () -> backend.queryPaymentStatus(bookingId), status -> {
                if (!PaymentFlow.PAYMENT_PENDING.equals(status)) {
                    handlePaymentStatus(bookingId, status, true);
                }
            }, error -> log("Status check failed: " + EventifyWorker.friendly(error)));
        });
        pollTimer.start();
        log("Payment pending. Checking the status every 2 seconds (up to 30 seconds).");
    }

    private void stopPolling() {
        if (pollTimer != null) {
            pollTimer.stop();
        }
    }

    // ------------------------------------------------------------------ state helpers

    private void showPaymentBadge() {
        String shown = paymentStatus != null && !PaymentFlow.NO_PAYMENT.equals(paymentStatus) ? paymentStatus
                : ("NONE".equals(checkoutStatus) ? null : checkoutStatus);
        EventifyTheme.showBadge(lblPaymentStatusValue, shown);
        if (paymentStatus != null && paymentStatus.equals(shown) && backend.isGatewaySimulated()) {
            lblPaymentStatusValue.setText("SIMULATED: " + lblPaymentStatusValue.getText());
        }
    }

    private void clearSummary() {
        lblCheckoutIdValue.setText("-");
        lblBaseAmountValue.setText("-");
        lblDiscountValue.setText("-");
        lblFinalTotalValue.setText("-");
        lblExpiresValue.setText("-");
        showFeedback(" ", EventifyTheme.MUTED);
        paymentStatus = null;
        EventifyTheme.showBadge(lblPaymentStatusValue, null);
    }

    private void updateButtons() {
        boolean open = checkoutId != null && isOpen(checkoutStatus);
        boolean paying = PaymentFlow.PAYMENT_PENDING.equals(paymentStatus) || "PAYMENT_PENDING".equals(checkoutStatus);
        boolean checkout = backend != null && backend.unavailableReason(Feature.CHECKOUT) == null;
        boolean payment = backend != null && backend.unavailableReason(Feature.REMOTE_PAYMENT) == null;
        btnApplyPromotion.setEnabled(backend != null && backend.unavailableReason(Feature.PROMOTIONS) == null);
        btnStartCheckout.setEnabled(checkout && (checkoutId == null || "CANCELLED".equals(checkoutStatus) || "EXPIRED".equals(checkoutStatus)));
        btnContinuePayment.setEnabled(payment && open && !paying);
        btnContinuePayment.setText("PAYMENT_FAILED".equals(checkoutStatus) || PaymentFlow.PAYMENT_FAILED.equals(paymentStatus)
                ? "Retry Payment" : "Continue Payment");
        btnCancelCheckout.setEnabled(checkout && open && !paying);
        btnRefreshStatus.setEnabled(checkout);
    }

    private static boolean isOpen(String status) {
        return "STARTED".equals(status) || "PAYMENT_FAILED".equals(status);
    }

    private void log(String text) {
        if (text == null) {
            return;
        }
        txtActivityLog.append("[" + LocalTime.now().format(CLOCK) + "] " + text + "\n");
        txtActivityLog.setCaretPosition(txtActivityLog.getDocument().getLength());
        if (navigator != null) {
            navigator.setStatus(text);
        }
    }

    private static String value(List<KeyValuePair<String, String>> pairs, String key) {
        return KeyValuePair.textOf(pairs, key);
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
        pnlBookingCard = new javax.swing.JPanel();
        lblBookingTitle = new javax.swing.JLabel();
        lblBookingId = new javax.swing.JLabel();
        txtBookingId = new javax.swing.JTextField();
        btnLoadBooking = new javax.swing.JButton();
        lblAttendeeId = new javax.swing.JLabel();
        lblEventId = new javax.swing.JLabel();
        txtAttendeeId = new javax.swing.JTextField();
        txtEventId = new javax.swing.JTextField();
        lblBookingType = new javax.swing.JLabel();
        lblBookingDate = new javax.swing.JLabel();
        txtBookingType = new javax.swing.JTextField();
        txtBookingDate = new javax.swing.JTextField();
        lblTicketItems = new javax.swing.JLabel();
        scrTicketItems = new javax.swing.JScrollPane();
        tblTicketItems = new javax.swing.JTable();
        lblBookingSource = new javax.swing.JLabel();
        pnlSummaryCard = new javax.swing.JPanel();
        lblSummaryTitle = new javax.swing.JLabel();
        lblCheckoutIdCaption = new javax.swing.JLabel();
        lblCheckoutIdValue = new javax.swing.JLabel();
        lblBaseAmountCaption = new javax.swing.JLabel();
        lblBaseAmountValue = new javax.swing.JLabel();
        lblPromoCode = new javax.swing.JLabel();
        txtPromoCode = new javax.swing.JTextField();
        btnApplyPromotion = new javax.swing.JButton();
        lblPromoFeedback = new javax.swing.JLabel();
        lblDiscountCaption = new javax.swing.JLabel();
        lblDiscountValue = new javax.swing.JLabel();
        sepSummary = new javax.swing.JSeparator();
        lblFinalTotalCaption = new javax.swing.JLabel();
        lblFinalTotalValue = new javax.swing.JLabel();
        lblPaymentStatusCaption = new javax.swing.JLabel();
        lblPaymentStatusValue = new javax.swing.JLabel();
        lblExpiresCaption = new javax.swing.JLabel();
        lblExpiresValue = new javax.swing.JLabel();
        pnlCheckoutButtons = new javax.swing.JPanel();
        btnStartCheckout = new javax.swing.JButton();
        btnContinuePayment = new javax.swing.JButton();
        btnRefreshStatus = new javax.swing.JButton();
        btnCancelCheckout = new javax.swing.JButton();
        btnClear = new javax.swing.JButton();
        lblActivityLog = new javax.swing.JLabel();
        scrActivityLog = new javax.swing.JScrollPane();
        txtActivityLog = new javax.swing.JTextArea();

        setBackground(new java.awt.Color(245, 246, 250));
        setLayout(new java.awt.GridBagLayout());

        pnlHeader.setBackground(new java.awt.Color(32, 52, 81));
        pnlHeader.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(204, 204, 255));
        lblTitle.setText("Checkout");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        pnlHeader.add(lblTitle, gridBagConstraints);

        lblSubtitle.setForeground(new java.awt.Color(255, 255, 255));
        lblSubtitle.setText("Server-side checkout with CheckoutService and PromotionManager. Payment uses RemotePaymentService.");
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

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        add(pnlHeader, gridBagConstraints);

        pnlBookingCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlBookingCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        pnlBookingCard.setLayout(new java.awt.GridBagLayout());

        lblBookingTitle.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblBookingTitle.setForeground(new java.awt.Color(32, 52, 81));
        lblBookingTitle.setText("Booking Information");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        pnlBookingCard.add(lblBookingTitle, gridBagConstraints);

        lblBookingId.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblBookingId.setForeground(new java.awt.Color(74, 85, 104));
        lblBookingId.setText("Booking ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlBookingCard.add(lblBookingId, gridBagConstraints);

        txtBookingId.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtBookingId.setForeground(new java.awt.Color(38, 52, 74));
        txtBookingId.setColumns(14);
        txtBookingId.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtBookingId.setToolTipText("Booking ID from the booking module");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 8);
        pnlBookingCard.add(txtBookingId, gridBagConstraints);

        btnLoadBooking.setBackground(new java.awt.Color(66, 133, 212));
        btnLoadBooking.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnLoadBooking.setForeground(new java.awt.Color(255, 255, 255));
        btnLoadBooking.setText("Load Booking");
        btnLoadBooking.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnLoadBooking.setBorderPainted(false);
        btnLoadBooking.setFocusPainted(false);
        btnLoadBooking.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoadBookingActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        pnlBookingCard.add(btnLoadBooking, gridBagConstraints);

        lblAttendeeId.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblAttendeeId.setForeground(new java.awt.Color(74, 85, 104));
        lblAttendeeId.setText("Attendee ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 8);
        pnlBookingCard.add(lblAttendeeId, gridBagConstraints);

        lblEventId.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblEventId.setForeground(new java.awt.Color(74, 85, 104));
        lblEventId.setText("Event ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlBookingCard.add(lblEventId, gridBagConstraints);

        txtAttendeeId.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtAttendeeId.setForeground(new java.awt.Color(38, 52, 74));
        txtAttendeeId.setColumns(10);
        txtAttendeeId.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtAttendeeId.setEditable(false);
        txtAttendeeId.setBackground(new java.awt.Color(248, 249, 252));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 0.5;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 8);
        pnlBookingCard.add(txtAttendeeId, gridBagConstraints);

        txtEventId.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtEventId.setForeground(new java.awt.Color(38, 52, 74));
        txtEventId.setColumns(10);
        txtEventId.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtEventId.setEditable(false);
        txtEventId.setBackground(new java.awt.Color(248, 249, 252));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 0.5;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        pnlBookingCard.add(txtEventId, gridBagConstraints);

        lblBookingType.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblBookingType.setForeground(new java.awt.Color(74, 85, 104));
        lblBookingType.setText("Booking Type");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 8);
        pnlBookingCard.add(lblBookingType, gridBagConstraints);

        lblBookingDate.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblBookingDate.setForeground(new java.awt.Color(74, 85, 104));
        lblBookingDate.setText("Booking Date");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlBookingCard.add(lblBookingDate, gridBagConstraints);

        txtBookingType.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtBookingType.setForeground(new java.awt.Color(38, 52, 74));
        txtBookingType.setColumns(10);
        txtBookingType.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtBookingType.setEditable(false);
        txtBookingType.setBackground(new java.awt.Color(248, 249, 252));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 8);
        pnlBookingCard.add(txtBookingType, gridBagConstraints);

        txtBookingDate.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtBookingDate.setForeground(new java.awt.Color(38, 52, 74));
        txtBookingDate.setColumns(10);
        txtBookingDate.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtBookingDate.setEditable(false);
        txtBookingDate.setBackground(new java.awt.Color(248, 249, 252));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        pnlBookingCard.add(txtBookingDate, gridBagConstraints);

        lblTicketItems.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblTicketItems.setForeground(new java.awt.Color(32, 52, 81));
        lblTicketItems.setText("Ticket Items");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(8, 0, 6, 0);
        pnlBookingCard.add(lblTicketItems, gridBagConstraints);

        scrTicketItems.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(227, 230, 238)));
        scrTicketItems.setPreferredSize(new java.awt.Dimension(380, 170));

        tblTicketItems.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblTicketItems.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Ticket Type", "Quantity", "Unit Price", "Subtotal"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblTicketItems.setGridColor(new java.awt.Color(227, 230, 238));
        tblTicketItems.setRowHeight(32);
        tblTicketItems.setSelectionBackground(new java.awt.Color(236, 231, 251));
        tblTicketItems.setSelectionForeground(new java.awt.Color(38, 52, 74));
        tblTicketItems.setFillsViewportHeight(true);
        scrTicketItems.setViewportView(tblTicketItems);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        pnlBookingCard.add(scrTicketItems, gridBagConstraints);

        lblBookingSource.setForeground(new java.awt.Color(120, 131, 151));
        lblBookingSource.setText("Booking details are provided by the booking service.");
        lblBookingSource.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.gridwidth = 3;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(8, 0, 0, 0);
        pnlBookingCard.add(lblBookingSource, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.58;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 16);
        add(pnlBookingCard, gridBagConstraints);

        pnlSummaryCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlSummaryCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        pnlSummaryCard.setPreferredSize(new java.awt.Dimension(340, 560));
        pnlSummaryCard.setLayout(new java.awt.GridBagLayout());

        lblSummaryTitle.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblSummaryTitle.setForeground(new java.awt.Color(32, 52, 81));
        lblSummaryTitle.setText("Order Summary");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 10, 0);
        pnlSummaryCard.add(lblSummaryTitle, gridBagConstraints);

        lblCheckoutIdCaption.setForeground(new java.awt.Color(120, 131, 151));
        lblCheckoutIdCaption.setText("Checkout ID");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlSummaryCard.add(lblCheckoutIdCaption, gridBagConstraints);

        lblCheckoutIdValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblCheckoutIdValue.setForeground(new java.awt.Color(38, 52, 74));
        lblCheckoutIdValue.setText("-");
        lblCheckoutIdValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlSummaryCard.add(lblCheckoutIdValue, gridBagConstraints);

        lblBaseAmountCaption.setForeground(new java.awt.Color(120, 131, 151));
        lblBaseAmountCaption.setText("Base Amount");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlSummaryCard.add(lblBaseAmountCaption, gridBagConstraints);

        lblBaseAmountValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblBaseAmountValue.setForeground(new java.awt.Color(38, 52, 74));
        lblBaseAmountValue.setText("0.00");
        lblBaseAmountValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlSummaryCard.add(lblBaseAmountValue, gridBagConstraints);

        lblPromoCode.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblPromoCode.setForeground(new java.awt.Color(74, 85, 104));
        lblPromoCode.setText("Promotion Code");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(8, 0, 4, 0);
        pnlSummaryCard.add(lblPromoCode, gridBagConstraints);

        txtPromoCode.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        txtPromoCode.setForeground(new java.awt.Color(38, 52, 74));
        txtPromoCode.setColumns(10);
        txtPromoCode.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(213, 218, 227), 1, true), javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        txtPromoCode.setToolTipText("Optional promotion code");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 8);
        pnlSummaryCard.add(txtPromoCode, gridBagConstraints);

        btnApplyPromotion.setBackground(new java.awt.Color(117, 87, 217));
        btnApplyPromotion.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnApplyPromotion.setForeground(new java.awt.Color(255, 255, 255));
        btnApplyPromotion.setText("Apply Promotion");
        btnApplyPromotion.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnApplyPromotion.setBorderPainted(false);
        btnApplyPromotion.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 4, 0);
        pnlSummaryCard.add(btnApplyPromotion, gridBagConstraints);

        lblPromoFeedback.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        lblPromoFeedback.setForeground(new java.awt.Color(120, 131, 151));
        lblPromoFeedback.setText(" ");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlSummaryCard.add(lblPromoFeedback, gridBagConstraints);

        lblDiscountCaption.setForeground(new java.awt.Color(120, 131, 151));
        lblDiscountCaption.setText("Discount Amount");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlSummaryCard.add(lblDiscountCaption, gridBagConstraints);

        lblDiscountValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblDiscountValue.setText("0.00");
        lblDiscountValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        lblDiscountValue.setForeground(new java.awt.Color(46, 173, 114));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 6;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlSummaryCard.add(lblDiscountValue, gridBagConstraints);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 7;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 8, 0);
        pnlSummaryCard.add(sepSummary, gridBagConstraints);

        lblFinalTotalCaption.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblFinalTotalCaption.setForeground(new java.awt.Color(38, 52, 74));
        lblFinalTotalCaption.setText("Final Total");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        pnlSummaryCard.add(lblFinalTotalCaption, gridBagConstraints);

        lblFinalTotalValue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblFinalTotalValue.setForeground(new java.awt.Color(117, 87, 217));
        lblFinalTotalValue.setText("0.00");
        lblFinalTotalValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 8;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        pnlSummaryCard.add(lblFinalTotalValue, gridBagConstraints);

        lblPaymentStatusCaption.setForeground(new java.awt.Color(120, 131, 151));
        lblPaymentStatusCaption.setText("Payment Status");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(10, 0, 6, 0);
        pnlSummaryCard.add(lblPaymentStatusCaption, gridBagConstraints);

        lblPaymentStatusValue.setFont(new java.awt.Font("Segoe UI", 1, 11)); // NOI18N
        lblPaymentStatusValue.setForeground(new java.awt.Color(255, 255, 255));
        lblPaymentStatusValue.setText("NOT STARTED");
        lblPaymentStatusValue.setBackground(new java.awt.Color(120, 131, 151));
        lblPaymentStatusValue.setOpaque(true);
        lblPaymentStatusValue.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblPaymentStatusValue.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 10, 4, 10));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 9;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        gridBagConstraints.insets = new java.awt.Insets(10, 0, 6, 0);
        pnlSummaryCard.add(lblPaymentStatusValue, gridBagConstraints);

        lblExpiresCaption.setForeground(new java.awt.Color(120, 131, 151));
        lblExpiresCaption.setText("Checkout Expires");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlSummaryCard.add(lblExpiresCaption, gridBagConstraints);

        lblExpiresValue.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblExpiresValue.setForeground(new java.awt.Color(38, 52, 74));
        lblExpiresValue.setText("-");
        lblExpiresValue.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 10;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 6, 0);
        pnlSummaryCard.add(lblExpiresValue, gridBagConstraints);

        pnlCheckoutButtons.setBackground(new java.awt.Color(255, 255, 255));
        pnlCheckoutButtons.setLayout(new java.awt.GridLayout(2, 2, 8, 8));

        btnStartCheckout.setBackground(new java.awt.Color(117, 87, 217));
        btnStartCheckout.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnStartCheckout.setForeground(new java.awt.Color(255, 255, 255));
        btnStartCheckout.setText("Start Checkout");
        btnStartCheckout.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnStartCheckout.setBorderPainted(false);
        btnStartCheckout.setFocusPainted(false);
        btnStartCheckout.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnStartCheckoutActionPerformed(evt);
            }
        });
        pnlCheckoutButtons.add(btnStartCheckout);

        btnContinuePayment.setBackground(new java.awt.Color(46, 173, 114));
        btnContinuePayment.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnContinuePayment.setForeground(new java.awt.Color(255, 255, 255));
        btnContinuePayment.setText("Continue Payment");
        btnContinuePayment.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnContinuePayment.setBorderPainted(false);
        btnContinuePayment.setFocusPainted(false);
        pnlCheckoutButtons.add(btnContinuePayment);

        btnRefreshStatus.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRefreshStatus.setForeground(new java.awt.Color(66, 133, 212));
        btnRefreshStatus.setText("Refresh Status");
        btnRefreshStatus.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(66, 133, 212), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnRefreshStatus.setFocusPainted(false);
        pnlCheckoutButtons.add(btnRefreshStatus);

        btnCancelCheckout.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnCancelCheckout.setForeground(new java.awt.Color(217, 83, 79));
        btnCancelCheckout.setText("Cancel Checkout");
        btnCancelCheckout.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(217, 83, 79), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnCancelCheckout.setFocusPainted(false);
        pnlCheckoutButtons.add(btnCancelCheckout);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 11;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(10, 0, 8, 0);
        pnlSummaryCard.add(pnlCheckoutButtons, gridBagConstraints);

        btnClear.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnClear.setForeground(new java.awt.Color(120, 131, 151));
        btnClear.setText("Clear");
        btnClear.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(120, 131, 151), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnClear.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 12;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        pnlSummaryCard.add(btnClear, gridBagConstraints);

        lblActivityLog.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblActivityLog.setForeground(new java.awt.Color(74, 85, 104));
        lblActivityLog.setText("Activity");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 13;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(12, 0, 4, 0);
        pnlSummaryCard.add(lblActivityLog, gridBagConstraints);

        scrActivityLog.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(227, 230, 238)));
        scrActivityLog.setPreferredSize(new java.awt.Dimension(300, 90));

        txtActivityLog.setForeground(new java.awt.Color(38, 52, 74));
        txtActivityLog.setColumns(20);
        txtActivityLog.setRows(4);
        txtActivityLog.setLineWrap(true);
        txtActivityLog.setWrapStyleWord(true);
        txtActivityLog.setEditable(false);
        txtActivityLog.setBackground(new java.awt.Color(248, 249, 252));
        scrActivityLog.setViewportView(txtActivityLog);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 14;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weighty = 1.0;
        pnlSummaryCard.add(scrActivityLog, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.42;
        gridBagConstraints.weighty = 1.0;
        add(pnlSummaryCard, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    private void btnLoadBookingActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoadBookingActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnLoadBookingActionPerformed

    private void btnStartCheckoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnStartCheckoutActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_btnStartCheckoutActionPerformed

    /**
     * Opens this screen on its own, without the main window.
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        EventifyWindow.open("Checkout", CheckoutPanel::new);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnApplyPromotion;
    private javax.swing.JButton btnCancelCheckout;
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnContinuePayment;
    private javax.swing.JButton btnLoadBooking;
    private javax.swing.JButton btnRefreshStatus;
    private javax.swing.JButton btnStartCheckout;
    private javax.swing.JLabel lblActivityLog;
    private javax.swing.JLabel lblAttendeeId;
    private javax.swing.JLabel lblBaseAmountCaption;
    private javax.swing.JLabel lblBaseAmountValue;
    private javax.swing.JLabel lblBookingDate;
    private javax.swing.JLabel lblBookingId;
    private javax.swing.JLabel lblBookingSource;
    private javax.swing.JLabel lblBookingTitle;
    private javax.swing.JLabel lblBookingType;
    private javax.swing.JLabel lblCheckoutIdCaption;
    private javax.swing.JLabel lblCheckoutIdValue;
    private javax.swing.JLabel lblDiscountCaption;
    private javax.swing.JLabel lblDiscountValue;
    private javax.swing.JLabel lblEventId;
    private javax.swing.JLabel lblExpiresCaption;
    private javax.swing.JLabel lblExpiresValue;
    private javax.swing.JLabel lblFinalTotalCaption;
    private javax.swing.JLabel lblFinalTotalValue;
    private javax.swing.JLabel lblPaymentStatusCaption;
    private javax.swing.JLabel lblPaymentStatusValue;
    private javax.swing.JLabel lblPromoCode;
    private javax.swing.JLabel lblPromoFeedback;
    private javax.swing.JLabel lblServiceNotice;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblSummaryTitle;
    private javax.swing.JLabel lblTicketItems;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBookingCard;
    private javax.swing.JPanel pnlCheckoutButtons;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlSummaryCard;
    private javax.swing.JScrollPane scrActivityLog;
    private javax.swing.JScrollPane scrTicketItems;
    private javax.swing.JSeparator sepSummary;
    private javax.swing.JTable tblTicketItems;
    private javax.swing.JTextArea txtActivityLog;
    private javax.swing.JTextField txtAttendeeId;
    private javax.swing.JTextField txtBookingDate;
    private javax.swing.JTextField txtBookingId;
    private javax.swing.JTextField txtBookingType;
    private javax.swing.JTextField txtEventId;
    private javax.swing.JTextField txtPromoCode;
    // End of variables declaration//GEN-END:variables
}
