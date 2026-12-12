package eventmangementsystem.gui;

import eventmangementsystem.payment.EventifyBackend;

import eventmangementsystem.rmi.dto.EventifyViews.DashboardStats;
import eventmangementsystem.rmi.dto.EventifyViews.PaymentView;
import eventmangementsystem.rmi.dto.EventifyViews.PromotionView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundView;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.RowFilter;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

/**
 * Screen 1 - Dashboard: four statistic cards, active promotions, recent transactions, recent refunds and
 * quick actions. All figures come from the EventifyBackend; nothing is calculated here.
 * Layout: NetBeans GUI Builder form DashboardPanel.form.
 */
public class DashboardPanel extends javax.swing.JPanel implements EventifyScreen {

    private EventifyBackend backend;
    private EventifyNavigator navigator;
    private final TableRowSorter<TableModel> transactionSorter;

    /** Real records loaded in the background. */
    private record Snapshot(DashboardStats stats, List<PaymentView> payments, List<RefundView> refunds,
                            List<PromotionView> promotions) {
    }

    public DashboardPanel() {
        initComponents();
        EventifyTheme.polish(this);
        transactionSorter = EventifyTheme.styleTable(tblTransactions, 4);
        EventifyTheme.styleTable(tblActivePromotions);
        EventifyTheme.styleTable(tblRefunds, 4);
        EventifyTheme.styleScroll(scrTransactions, scrActivePromotions, scrRefunds);

        btnViewAllPayments.addActionListener(e -> navigator.showScreen(EventifyNavigator.PAYMENTS));
        btnViewAllRefunds.addActionListener(e -> navigator.showScreen(EventifyNavigator.REFUNDS));
        btnQuickCreatePromotion.addActionListener(e -> navigator.openNewPromotion());
        btnQuickNewCheckout.addActionListener(e -> navigator.openNewCheckout());
        btnQuickViewPayments.addActionListener(e -> navigator.showScreen(EventifyNavigator.PAYMENTS));
        btnQuickRequestRefund.addActionListener(e -> navigator.showScreen(EventifyNavigator.REFUNDS));
    }

    @Override
    public void bind(EventifyBackend backend, EventifyNavigator navigator) {
        this.backend = backend;
        this.navigator = navigator;
        EventifyTheme.showNotice(lblServiceNotice, backend.isGatewaySimulated() ? "Payment gateway: SIMULATED" : null);
        refreshData();
    }

    @Override
    public void refreshData() {
        EventifyTheme.showEmptyText(tblTransactions, "Loading...");
        EventifyTheme.showEmptyText(tblActivePromotions, "Loading...");
        EventifyTheme.showEmptyText(tblRefunds, "Loading...");
        EventifyWorker.run(this, () -> new Snapshot(backend.dashboardStats(), backend.recentPayments(8),
                backend.recentRefunds(6), backend.activePromotions()), this::show,
                error -> showProblem(EventifyWorker.friendly(error)));
    }

    /** Nothing could be read: no figures and no rows, only the reason. */
    private void showProblem(String problem) {
        show(new Snapshot(new DashboardStats("-", "Unavailable", "-", "Unavailable", "-", "Unavailable", "-", "Unavailable"),
                List.of(), List.of(), List.of()));
        lblActivePromotionsCount.setText("unavailable");
        EventifyTheme.showEmptyText(tblTransactions, problem);
        EventifyTheme.showEmptyText(tblActivePromotions, "Unavailable");
        EventifyTheme.showEmptyText(tblRefunds, problem);
        navigator.setStatus(problem);
    }

    private void show(Snapshot s) {
        DashboardStats d = s.stats();
        lblStatTotalValue.setText(d.totalPayments());
        lblStatTotalNote.setText(d.totalPaymentsNote());
        lblStatSuccessfulValue.setText(d.successfulPayments());
        lblStatSuccessfulNote.setText(d.successfulNote());
        lblStatPendingValue.setText(d.pendingPayments());
        lblStatPendingNote.setText(d.pendingNote());
        lblStatRefundsValue.setText(d.totalRefunds());
        lblStatRefundsNote.setText(d.refundsNote());

        List<Object[]> rows = new ArrayList<>();
        for (PaymentView p : s.payments()) {
            rows.add(new Object[]{p.paymentId(), p.bookingId(), EventifyTheme.money(p.amount()), p.method(), p.status(), p.date()});
        }
        EventifyTheme.setRows(tblTransactions, rows);
        EventifyTheme.showEmptyText(tblTransactions, "No payments recorded.");

        rows = new ArrayList<>();
        for (PromotionView p : s.promotions()) {
            String discount = PromotionsPanel.discountLabel(p.discountValue(), p.discountUnit());
            String used = "0".equals(p.usageLimit()) ? p.usedCount() : p.usedCount() + " / " + p.usageLimit();
            rows.add(new Object[]{p.code(), PromotionsPanel.typeLabel(p.type()), discount, used});
        }
        EventifyTheme.setRows(tblActivePromotions, rows);
        lblActivePromotionsCount.setText(s.promotions().size() + " active");
        EventifyTheme.showEmptyText(tblActivePromotions, "No active promotions.");

        rows = new ArrayList<>();
        for (RefundView r : s.refunds()) {
            rows.add(new Object[]{r.refundId(), r.paymentId(), EventifyTheme.money(r.amount()), r.reason(), r.status(), r.requestedAt()});
        }
        EventifyTheme.setRows(tblRefunds, rows);
        EventifyTheme.showEmptyText(tblRefunds, "No refunds recorded.");
        if (isShowing()) {
            navigator.setStatus("Dashboard loaded.");
        }
    }

    @Override
    public void applySearch(String text) {
        transactionSorter.setRowFilter(text == null || text.isBlank() ? null
                : RowFilter.regexFilter("(?i)" + Pattern.quote(text)));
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
        pnlStats = new javax.swing.JPanel();
        pnlStatTotal = new javax.swing.JPanel();
        lblStatTotalTitle = new javax.swing.JLabel();
        lblStatTotalValue = new javax.swing.JLabel();
        lblStatTotalNote = new javax.swing.JLabel();
        pnlStatSuccessful = new javax.swing.JPanel();
        lblStatSuccessfulTitle = new javax.swing.JLabel();
        lblStatSuccessfulValue = new javax.swing.JLabel();
        lblStatSuccessfulNote = new javax.swing.JLabel();
        pnlStatPending = new javax.swing.JPanel();
        lblStatPendingTitle = new javax.swing.JLabel();
        lblStatPendingValue = new javax.swing.JLabel();
        lblStatPendingNote = new javax.swing.JLabel();
        pnlStatRefunds = new javax.swing.JPanel();
        lblStatRefundsTitle = new javax.swing.JLabel();
        lblStatRefundsValue = new javax.swing.JLabel();
        lblStatRefundsNote = new javax.swing.JLabel();
        pnlMiddle = new javax.swing.JPanel();
        pnlTransactionsCard = new javax.swing.JPanel();
        pnlTransactionsHeader = new javax.swing.JPanel();
        lblTransactionsTitle = new javax.swing.JLabel();
        btnViewAllPayments = new javax.swing.JButton();
        scrTransactions = new javax.swing.JScrollPane();
        tblTransactions = new javax.swing.JTable();
        pnlPromotionsCard = new javax.swing.JPanel();
        pnlPromotionsHeader = new javax.swing.JPanel();
        lblActivePromotionsTitle = new javax.swing.JLabel();
        lblActivePromotionsCount = new javax.swing.JLabel();
        scrActivePromotions = new javax.swing.JScrollPane();
        tblActivePromotions = new javax.swing.JTable();
        pnlBottom = new javax.swing.JPanel();
        pnlRefundsCard = new javax.swing.JPanel();
        pnlRefundsHeader = new javax.swing.JPanel();
        lblRecentRefundsTitle = new javax.swing.JLabel();
        btnViewAllRefunds = new javax.swing.JButton();
        scrRefunds = new javax.swing.JScrollPane();
        tblRefunds = new javax.swing.JTable();
        pnlQuickActionsCard = new javax.swing.JPanel();
        lblQuickActionsTitle = new javax.swing.JLabel();
        btnQuickCreatePromotion = new javax.swing.JButton();
        btnQuickNewCheckout = new javax.swing.JButton();
        btnQuickViewPayments = new javax.swing.JButton();
        btnQuickRequestRefund = new javax.swing.JButton();
        lblQuickActionsHint = new javax.swing.JLabel();

        setBackground(new java.awt.Color(245, 246, 250));
        setLayout(new java.awt.GridBagLayout());

        pnlHeader.setBackground(new java.awt.Color(32, 52, 81));
        pnlHeader.setLayout(new java.awt.GridBagLayout());

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(204, 204, 255));
        lblTitle.setText("Overview");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        pnlHeader.add(lblTitle, gridBagConstraints);

        lblSubtitle.setForeground(new java.awt.Color(255, 255, 255));
        lblSubtitle.setText("Payments, promotions and refunds at a glance");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(2, 0, 0, 0);
        pnlHeader.add(lblSubtitle, gridBagConstraints);

        lblServiceNotice.setFont(new java.awt.Font("Segoe UI", 1, 11)); // NOI18N
        lblServiceNotice.setForeground(new java.awt.Color(255, 255, 255));
        lblServiceNotice.setText("Service status");
        lblServiceNotice.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(233, 162, 59), 1, true), javax.swing.BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
        pnlHeader.add(lblServiceNotice, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        add(pnlHeader, gridBagConstraints);

        pnlStats.setBackground(new java.awt.Color(245, 246, 250));
        pnlStats.setLayout(new java.awt.GridLayout(1, 4, 16, 0));

        pnlStatTotal.setBackground(new java.awt.Color(255, 255, 255));
        pnlStatTotal.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 4, 0, 0, new java.awt.Color(117, 87, 217)), javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16))));
        pnlStatTotal.setLayout(new java.awt.GridBagLayout());

        lblStatTotalTitle.setFont(new java.awt.Font("Segoe UI", 1, 11)); // NOI18N
        lblStatTotalTitle.setForeground(new java.awt.Color(120, 131, 151));
        lblStatTotalTitle.setText("TOTAL PAYMENTS");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        pnlStatTotal.add(lblStatTotalTitle, gridBagConstraints);

        lblStatTotalValue.setFont(new java.awt.Font("Segoe UI", 1, 26)); // NOI18N
        lblStatTotalValue.setForeground(new java.awt.Color(38, 52, 74));
        lblStatTotalValue.setText("0");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 2, 0);
        pnlStatTotal.add(lblStatTotalValue, gridBagConstraints);

        lblStatTotalNote.setForeground(new java.awt.Color(117, 87, 217));
        lblStatTotalNote.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        pnlStatTotal.add(lblStatTotalNote, gridBagConstraints);

        pnlStats.add(pnlStatTotal);

        pnlStatSuccessful.setBackground(new java.awt.Color(255, 255, 255));
        pnlStatSuccessful.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 4, 0, 0, new java.awt.Color(46, 173, 114)), javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16))));
        pnlStatSuccessful.setLayout(new java.awt.GridBagLayout());

        lblStatSuccessfulTitle.setFont(new java.awt.Font("Segoe UI", 1, 11)); // NOI18N
        lblStatSuccessfulTitle.setForeground(new java.awt.Color(120, 131, 151));
        lblStatSuccessfulTitle.setText("SUCCESSFUL PAYMENTS");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        pnlStatSuccessful.add(lblStatSuccessfulTitle, gridBagConstraints);

        lblStatSuccessfulValue.setFont(new java.awt.Font("Segoe UI", 1, 26)); // NOI18N
        lblStatSuccessfulValue.setForeground(new java.awt.Color(38, 52, 74));
        lblStatSuccessfulValue.setText("0");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 2, 0);
        pnlStatSuccessful.add(lblStatSuccessfulValue, gridBagConstraints);

        lblStatSuccessfulNote.setForeground(new java.awt.Color(46, 173, 114));
        lblStatSuccessfulNote.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        pnlStatSuccessful.add(lblStatSuccessfulNote, gridBagConstraints);

        pnlStats.add(pnlStatSuccessful);

        pnlStatPending.setBackground(new java.awt.Color(255, 255, 255));
        pnlStatPending.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 4, 0, 0, new java.awt.Color(233, 162, 59)), javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16))));
        pnlStatPending.setLayout(new java.awt.GridBagLayout());

        lblStatPendingTitle.setFont(new java.awt.Font("Segoe UI", 1, 11)); // NOI18N
        lblStatPendingTitle.setForeground(new java.awt.Color(120, 131, 151));
        lblStatPendingTitle.setText("PENDING PAYMENTS");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        pnlStatPending.add(lblStatPendingTitle, gridBagConstraints);

        lblStatPendingValue.setFont(new java.awt.Font("Segoe UI", 1, 26)); // NOI18N
        lblStatPendingValue.setForeground(new java.awt.Color(38, 52, 74));
        lblStatPendingValue.setText("0");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 2, 0);
        pnlStatPending.add(lblStatPendingValue, gridBagConstraints);

        lblStatPendingNote.setForeground(new java.awt.Color(233, 162, 59));
        lblStatPendingNote.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        pnlStatPending.add(lblStatPendingNote, gridBagConstraints);

        pnlStats.add(pnlStatPending);

        pnlStatRefunds.setBackground(new java.awt.Color(255, 255, 255));
        pnlStatRefunds.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 4, 0, 0, new java.awt.Color(66, 133, 212)), javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16))));
        pnlStatRefunds.setLayout(new java.awt.GridBagLayout());

        lblStatRefundsTitle.setFont(new java.awt.Font("Segoe UI", 1, 11)); // NOI18N
        lblStatRefundsTitle.setForeground(new java.awt.Color(120, 131, 151));
        lblStatRefundsTitle.setText("TOTAL REFUNDS");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.weightx = 1.0;
        pnlStatRefunds.add(lblStatRefundsTitle, gridBagConstraints);

        lblStatRefundsValue.setFont(new java.awt.Font("Segoe UI", 1, 26)); // NOI18N
        lblStatRefundsValue.setForeground(new java.awt.Color(38, 52, 74));
        lblStatRefundsValue.setText("0");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        gridBagConstraints.insets = new java.awt.Insets(4, 0, 2, 0);
        pnlStatRefunds.add(lblStatRefundsValue, gridBagConstraints);

        lblStatRefundsNote.setForeground(new java.awt.Color(66, 133, 212));
        lblStatRefundsNote.setText("-");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.WEST;
        pnlStatRefunds.add(lblStatRefundsNote, gridBagConstraints);

        pnlStats.add(pnlStatRefunds);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        add(pnlStats, gridBagConstraints);

        pnlMiddle.setBackground(new java.awt.Color(245, 246, 250));
        pnlMiddle.setLayout(new java.awt.GridBagLayout());

        pnlTransactionsCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlTransactionsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        pnlTransactionsCard.setLayout(new java.awt.BorderLayout(0, 12));

        pnlTransactionsHeader.setBackground(new java.awt.Color(255, 255, 255));
        pnlTransactionsHeader.setLayout(new java.awt.BorderLayout());

        lblTransactionsTitle.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblTransactionsTitle.setForeground(new java.awt.Color(32, 52, 81));
        lblTransactionsTitle.setText("Recent Transactions");
        pnlTransactionsHeader.add(lblTransactionsTitle, java.awt.BorderLayout.WEST);

        btnViewAllPayments.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnViewAllPayments.setForeground(new java.awt.Color(66, 133, 212));
        btnViewAllPayments.setText("View all");
        btnViewAllPayments.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(66, 133, 212), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnViewAllPayments.setFocusPainted(false);
        pnlTransactionsHeader.add(btnViewAllPayments, java.awt.BorderLayout.EAST);

        pnlTransactionsCard.add(pnlTransactionsHeader, java.awt.BorderLayout.NORTH);

        scrTransactions.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(227, 230, 238)));
        scrTransactions.setPreferredSize(new java.awt.Dimension(420, 170));

        tblTransactions.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblTransactions.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Payment ID", "Booking ID", "Amount", "Method", "Status", "Date"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblTransactions.setGridColor(new java.awt.Color(227, 230, 238));
        tblTransactions.setRowHeight(32);
        tblTransactions.setSelectionBackground(new java.awt.Color(236, 231, 251));
        tblTransactions.setSelectionForeground(new java.awt.Color(38, 52, 74));
        tblTransactions.setFillsViewportHeight(true);
        scrTransactions.setViewportView(tblTransactions);

        pnlTransactionsCard.add(scrTransactions, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.62;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 16);
        pnlMiddle.add(pnlTransactionsCard, gridBagConstraints);

        pnlPromotionsCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlPromotionsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        pnlPromotionsCard.setLayout(new java.awt.BorderLayout(0, 12));

        pnlPromotionsHeader.setBackground(new java.awt.Color(255, 255, 255));
        pnlPromotionsHeader.setLayout(new java.awt.BorderLayout());

        lblActivePromotionsTitle.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblActivePromotionsTitle.setForeground(new java.awt.Color(32, 52, 81));
        lblActivePromotionsTitle.setText("Active Promotions");
        pnlPromotionsHeader.add(lblActivePromotionsTitle, java.awt.BorderLayout.WEST);

        lblActivePromotionsCount.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblActivePromotionsCount.setForeground(new java.awt.Color(46, 173, 114));
        lblActivePromotionsCount.setText("0 active");
        pnlPromotionsHeader.add(lblActivePromotionsCount, java.awt.BorderLayout.EAST);

        pnlPromotionsCard.add(pnlPromotionsHeader, java.awt.BorderLayout.NORTH);

        scrActivePromotions.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(227, 230, 238)));
        scrActivePromotions.setPreferredSize(new java.awt.Dimension(240, 170));

        tblActivePromotions.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblActivePromotions.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Code", "Strategy", "Discount", "Used"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblActivePromotions.setGridColor(new java.awt.Color(227, 230, 238));
        tblActivePromotions.setRowHeight(32);
        tblActivePromotions.setSelectionBackground(new java.awt.Color(236, 231, 251));
        tblActivePromotions.setSelectionForeground(new java.awt.Color(38, 52, 74));
        tblActivePromotions.setFillsViewportHeight(true);
        scrActivePromotions.setViewportView(tblActivePromotions);

        pnlPromotionsCard.add(scrActivePromotions, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.38;
        gridBagConstraints.weighty = 1.0;
        pnlMiddle.add(pnlPromotionsCard, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 0.5;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 16, 0);
        add(pnlMiddle, gridBagConstraints);

        pnlBottom.setBackground(new java.awt.Color(245, 246, 250));
        pnlBottom.setLayout(new java.awt.GridBagLayout());

        pnlRefundsCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlRefundsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        pnlRefundsCard.setLayout(new java.awt.BorderLayout(0, 12));

        pnlRefundsHeader.setBackground(new java.awt.Color(255, 255, 255));
        pnlRefundsHeader.setLayout(new java.awt.BorderLayout());

        lblRecentRefundsTitle.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblRecentRefundsTitle.setForeground(new java.awt.Color(32, 52, 81));
        lblRecentRefundsTitle.setText("Recent Refunds");
        pnlRefundsHeader.add(lblRecentRefundsTitle, java.awt.BorderLayout.WEST);

        btnViewAllRefunds.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnViewAllRefunds.setForeground(new java.awt.Color(66, 133, 212));
        btnViewAllRefunds.setText("View all");
        btnViewAllRefunds.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(66, 133, 212), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnViewAllRefunds.setFocusPainted(false);
        pnlRefundsHeader.add(btnViewAllRefunds, java.awt.BorderLayout.EAST);

        pnlRefundsCard.add(pnlRefundsHeader, java.awt.BorderLayout.NORTH);

        scrRefunds.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(227, 230, 238)));
        scrRefunds.setPreferredSize(new java.awt.Dimension(420, 150));

        tblRefunds.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblRefunds.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Refund ID", "Payment ID", "Amount", "Reason", "Status", "Requested"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblRefunds.setGridColor(new java.awt.Color(227, 230, 238));
        tblRefunds.setRowHeight(32);
        tblRefunds.setSelectionBackground(new java.awt.Color(236, 231, 251));
        tblRefunds.setSelectionForeground(new java.awt.Color(38, 52, 74));
        tblRefunds.setFillsViewportHeight(true);
        scrRefunds.setViewportView(tblRefunds);

        pnlRefundsCard.add(scrRefunds, java.awt.BorderLayout.CENTER);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.62;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 16);
        pnlBottom.add(pnlRefundsCard, gridBagConstraints);

        pnlQuickActionsCard.setBackground(new java.awt.Color(255, 255, 255));
        pnlQuickActionsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(227, 230, 238), 1, true), javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        pnlQuickActionsCard.setLayout(new java.awt.GridBagLayout());

        lblQuickActionsTitle.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblQuickActionsTitle.setForeground(new java.awt.Color(32, 52, 81));
        lblQuickActionsTitle.setText("Quick Actions");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 12, 0);
        pnlQuickActionsCard.add(lblQuickActionsTitle, gridBagConstraints);

        btnQuickCreatePromotion.setBackground(new java.awt.Color(117, 87, 217));
        btnQuickCreatePromotion.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnQuickCreatePromotion.setForeground(new java.awt.Color(255, 255, 255));
        btnQuickCreatePromotion.setText("Create Promotion");
        btnQuickCreatePromotion.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnQuickCreatePromotion.setBorderPainted(false);
        btnQuickCreatePromotion.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlQuickActionsCard.add(btnQuickCreatePromotion, gridBagConstraints);

        btnQuickNewCheckout.setBackground(new java.awt.Color(66, 133, 212));
        btnQuickNewCheckout.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnQuickNewCheckout.setForeground(new java.awt.Color(255, 255, 255));
        btnQuickNewCheckout.setText("New Checkout");
        btnQuickNewCheckout.setBorder(javax.swing.BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnQuickNewCheckout.setBorderPainted(false);
        btnQuickNewCheckout.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlQuickActionsCard.add(btnQuickNewCheckout, gridBagConstraints);

        btnQuickViewPayments.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnQuickViewPayments.setForeground(new java.awt.Color(117, 87, 217));
        btnQuickViewPayments.setText("View Payments");
        btnQuickViewPayments.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(117, 87, 217), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnQuickViewPayments.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        gridBagConstraints.insets = new java.awt.Insets(0, 0, 8, 0);
        pnlQuickActionsCard.add(btnQuickViewPayments, gridBagConstraints);

        btnQuickRequestRefund.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnQuickRequestRefund.setForeground(new java.awt.Color(117, 87, 217));
        btnQuickRequestRefund.setText("Request Refund");
        btnQuickRequestRefund.setBorder(javax.swing.BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(new java.awt.Color(117, 87, 217), 1, true), javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnQuickRequestRefund.setFocusPainted(false);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        pnlQuickActionsCard.add(btnQuickRequestRefund, gridBagConstraints);

        lblQuickActionsHint.setForeground(new java.awt.Color(120, 131, 151));
        lblQuickActionsHint.setText("Each action opens the matching screen.");
        lblQuickActionsHint.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 5;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.NORTHWEST;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(10, 0, 0, 0);
        pnlQuickActionsCard.add(lblQuickActionsHint, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.38;
        gridBagConstraints.weighty = 1.0;
        pnlBottom.add(pnlQuickActionsCard, gridBagConstraints);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 0.5;
        add(pnlBottom, gridBagConstraints);
    }// </editor-fold>//GEN-END:initComponents

    /**
     * Opens this screen on its own, without the main window.
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        EventifyWindow.open("Dashboard", DashboardPanel::new);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnQuickCreatePromotion;
    private javax.swing.JButton btnQuickNewCheckout;
    private javax.swing.JButton btnQuickRequestRefund;
    private javax.swing.JButton btnQuickViewPayments;
    private javax.swing.JButton btnViewAllPayments;
    private javax.swing.JButton btnViewAllRefunds;
    private javax.swing.JLabel lblActivePromotionsCount;
    private javax.swing.JLabel lblActivePromotionsTitle;
    private javax.swing.JLabel lblQuickActionsHint;
    private javax.swing.JLabel lblQuickActionsTitle;
    private javax.swing.JLabel lblRecentRefundsTitle;
    private javax.swing.JLabel lblServiceNotice;
    private javax.swing.JLabel lblStatPendingNote;
    private javax.swing.JLabel lblStatPendingTitle;
    private javax.swing.JLabel lblStatPendingValue;
    private javax.swing.JLabel lblStatRefundsNote;
    private javax.swing.JLabel lblStatRefundsTitle;
    private javax.swing.JLabel lblStatRefundsValue;
    private javax.swing.JLabel lblStatSuccessfulNote;
    private javax.swing.JLabel lblStatSuccessfulTitle;
    private javax.swing.JLabel lblStatSuccessfulValue;
    private javax.swing.JLabel lblStatTotalNote;
    private javax.swing.JLabel lblStatTotalTitle;
    private javax.swing.JLabel lblStatTotalValue;
    private javax.swing.JLabel lblSubtitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTransactionsTitle;
    private javax.swing.JPanel pnlBottom;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlMiddle;
    private javax.swing.JPanel pnlPromotionsCard;
    private javax.swing.JPanel pnlPromotionsHeader;
    private javax.swing.JPanel pnlQuickActionsCard;
    private javax.swing.JPanel pnlRefundsCard;
    private javax.swing.JPanel pnlRefundsHeader;
    private javax.swing.JPanel pnlStatPending;
    private javax.swing.JPanel pnlStatRefunds;
    private javax.swing.JPanel pnlStatSuccessful;
    private javax.swing.JPanel pnlStatTotal;
    private javax.swing.JPanel pnlStats;
    private javax.swing.JPanel pnlTransactionsCard;
    private javax.swing.JPanel pnlTransactionsHeader;
    private javax.swing.JScrollPane scrActivePromotions;
    private javax.swing.JScrollPane scrRefunds;
    private javax.swing.JScrollPane scrTransactions;
    private javax.swing.JTable tblActivePromotions;
    private javax.swing.JTable tblRefunds;
    private javax.swing.JTable tblTransactions;
    // End of variables declaration//GEN-END:variables
}
