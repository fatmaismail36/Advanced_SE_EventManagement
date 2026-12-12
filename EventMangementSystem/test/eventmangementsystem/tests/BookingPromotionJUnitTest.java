package eventmangementsystem.tests;

import eventmangementsystem.model.Booking;
import eventmangementsystem.model.BookingItem;
import eventmangementsystem.payment.*;
import java.time.LocalDateTime;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class BookingPromotionJUnitTest {
    private Booking booking;
    @Before public void setUp() {
        booking=new Booking("B-TEST","A-TEST","EV-TEST","INDIVIDUAL");
        booking.addItem(new BookingItem("I-TEST","TT-TEST",2,500f));
    }
    private PromotionRule rule(String type, float amount, String unit, String deadline, Integer minimum) {
        LocalDateTime now=booking.getBookingDate();
        return new PromotionRule("R-TEST","EV-TEST","TEST10",type,amount,unit,
            now.minusDays(2).toString(),now.plusDays(2).toString(),deadline,minimum,0,true);
    }
    @Test public void voucherDiscountChangesAuthoritativeBookingTotal() {
        DiscountStrategy strategy=new VoucherDiscountStrategy();
        PromotionRule r=rule("VOUCHER",10,"PERCENTAGE",null,null);
        assertEquals(1000f,booking.calculateTotal(),0.01f);
        assertTrue(strategy.isApplicable(booking,r));
        float discount=strategy.calculateDiscount(booking,r);
        assertEquals(100f,discount,0.01f);
        booking.applyDiscount(discount);
        assertEquals(900f,booking.calculateTotal(),0.01f);
    }
    @Test public void groupMinimumIsEnforced() {
        DiscountStrategy s=new GroupDiscountStrategy();
        assertEquals(100f,s.calculateDiscount(booking,rule("GROUP",10,"PERCENTAGE",null,2)),0.01f);
        assertEquals(0f,s.calculateDiscount(booking,rule("GROUP",10,"PERCENTAGE",null,3)),0.01f);
    }
    @Test public void earlyBirdDeadlineIsEnforced() {
        DiscountStrategy s=new EarlyBirdDiscountStrategy();
        assertEquals(100f,s.calculateDiscount(booking,rule("EARLY_BIRD",10,"PERCENTAGE",booking.getBookingDate().plusDays(1).toString(),null)),0.01f);
        assertEquals(0f,s.calculateDiscount(booking,rule("EARLY_BIRD",10,"PERCENTAGE",booking.getBookingDate().minusDays(1).toString(),null)),0.01f);
    }
    @Test public void fixedDiscountCannotExceedTotal() {
        assertEquals(1000f,new VoucherDiscountStrategy().calculateDiscount(booking,rule("VOUCHER",1500,"FIXED_AMOUNT",null,null)),0.01f);
    }
    @Test(expected=IllegalArgumentException.class) public void invalidTicketQuantityRejected() {
        new BookingItem("BAD","TT-TEST",0,500f);
    }
    @Test(expected=IllegalArgumentException.class) public void excessiveBookingDiscountRejected() { booking.applyDiscount(1001f); }
}
