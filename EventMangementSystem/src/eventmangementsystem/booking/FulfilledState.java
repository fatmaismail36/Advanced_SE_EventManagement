/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.booking;

public class FulfilledState extends OfferState {

    @Override
    public String getStatus() {
        return "FULFILLED";
    }
}