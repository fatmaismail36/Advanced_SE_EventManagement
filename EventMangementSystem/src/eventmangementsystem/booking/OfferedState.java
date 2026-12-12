/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */




package eventmangementsystem.booking;

public class OfferedState extends OfferState {

    @Override
    public boolean accept(WaitingListOffer offer) {
        if (offer.isExpired()) {
            return false;
        }

        offer.setState(new AwaitingPaymentState());
        return true;
    }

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
    public String getStatus() {
        return "OFFERED";
    }
}
