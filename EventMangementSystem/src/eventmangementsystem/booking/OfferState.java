/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */



package eventmangementsystem.booking;

public abstract class OfferState implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // part of a WaitingListOffer copy sent over RMI

    public boolean accept(WaitingListOffer offer) {
        return false;
    }

    public boolean decline(WaitingListOffer offer) {
        return false;
    }

    public boolean expire(WaitingListOffer offer) {
        return false;
    }

    public boolean confirmPurchase(WaitingListOffer offer) {
        return false;
    }

    public abstract String getStatus();
}
