package eventmangementsystem.rmi.interfaces;

import eventmangementsystem.rmi.dto.EventifyViews.BookingPreview;
import eventmangementsystem.rmi.dto.EventifyViews.DashboardStats;
import eventmangementsystem.rmi.dto.EventifyViews.PaymentView;
import eventmangementsystem.rmi.dto.EventifyViews.PromotionView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundView;
import eventmangementsystem.rmi.dto.EventifyViews.RefundableInfo;
import eventmangementsystem.util.KeyValuePair;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

/**
 * Remote interface for Fatma's EVENTIFY screens (promotions, checkout,
 * payment records, refunds). It mirrors EventifyBackend with the caller's
 * sessionId first. Payment submission itself stays on RemotePaymentService
 * (Remote Adapter); this service only forwards to it on the server.
 */
public interface RemoteCommerceService extends Remote {

    boolean isGatewaySimulated(String sessionId) throws RemoteException;
    String databaseProblem(String sessionId) throws RemoteException;

    DashboardStats dashboardStats(String sessionId) throws RemoteException;
    List<PaymentView> recentPayments(String sessionId, int max) throws RemoteException;
    List<RefundView> recentRefunds(String sessionId, int max) throws RemoteException;
    List<PromotionView> activePromotions(String sessionId) throws RemoteException;

    List<PromotionView> listPromotions(String sessionId, String eventId) throws RemoteException;
    String createPromotion(String sessionId, String eventId, ArrayList<KeyValuePair<String, String>> rule) throws RemoteException;
    boolean updatePromotion(String sessionId, String ruleId, ArrayList<KeyValuePair<String, String>> changes) throws RemoteException;
    boolean deactivatePromotion(String sessionId, String ruleId) throws RemoteException;

    BookingPreview loadBooking(String sessionId, String bookingId) throws RemoteException;
    boolean validatePromotion(String sessionId, String code, String attendeeId, String bookingId) throws RemoteException;
    String checkoutStatus(String sessionId, String bookingId) throws RemoteException;
    String startCheckout(String sessionId, String bookingId, String promoCode) throws RemoteException;
    List<KeyValuePair<String, String>> orderSummary(String sessionId, String checkoutId) throws RemoteException;
    boolean cancelCheckout(String sessionId, String checkoutId) throws RemoteException;

    List<PaymentView> listPayments(String sessionId, String bookingId) throws RemoteException;
    String recheckPayment(String sessionId, String paymentId) throws RemoteException;
    List<RefundView> listRefunds(String sessionId) throws RemoteException;
    RefundableInfo refundableInfo(String sessionId, String paymentId) throws RemoteException;
    String requestRefund(String sessionId, String paymentId, float amount, String reason) throws RemoteException;
    String refundStatus(String sessionId, String refundId) throws RemoteException;
}
