/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.booking;

public class AwaitingPaymentState extends OfferState {

    @Override
    public boolean decline(WaitingListOffer offer) {

        if (offer.isExpired()) {
            return false;
        }

        offer.setState(new DeclinedState());
        return true;
    }

    @Override
    public boolean expire(WaitingListOffer offer) {

        if (!offer.isExpired()) {
            return false;
        }

        offer.setState(new ExpiredState());
        return true;
    }

    @Override
    public boolean confirmPurchase(WaitingListOffer offer) {

        if (offer.isExpired()) {
            return false;
        }

        if (offer.getBookingId() == null) {
            return false;
        }

        offer.setState(new FulfilledState());
        return true;
    }

    @Override
    public String getStatus() {
        return "AWAITING_PAYMENT";
    }
}
