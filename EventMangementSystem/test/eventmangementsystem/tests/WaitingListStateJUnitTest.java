package eventmangementsystem.tests;

import eventmangementsystem.booking.WaitingListOffer;
import java.time.LocalDateTime;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** State transitions only; payment verification belongs to the checkout integration. */
public class WaitingListStateJUnitTest {
    private WaitingListOffer offer;
    @Before public void setUp() { offer=new WaitingListOffer("O-TEST","A-TEST","TT-TEST",LocalDateTime.now().plusHours(1)); }
    @Test public void validStateTransitionSequence() {
        assertEquals("OFFERED",offer.getStatus());
        assertTrue(offer.accept());
        assertEquals("AWAITING_PAYMENT",offer.getStatus());
        assertFalse(offer.confirmPurchase());
        offer.setBookingId("B-TEST");
        assertTrue(offer.confirmPurchase());
        assertEquals("FULFILLED",offer.getStatus());
        assertFalse(offer.confirmPurchase());
        assertFalse(offer.decline());
    }
    @Test public void declineIsTerminal() {
        assertTrue(offer.decline());
        assertEquals("DECLINED",offer.getStatus());
        assertFalse(offer.accept());
    }
    @Test public void expiredOfferCannotBeAccepted() {
        WaitingListOffer expired=new WaitingListOffer("O-OLD","A-TEST","TT-TEST",LocalDateTime.now().minusHours(1));
        assertFalse(expired.accept());
        assertTrue(expired.expire());
        assertEquals("EXPIRED",expired.getStatus());
        assertFalse(expired.confirmPurchase());
    }
    @Test public void unexpiredOfferCannotExpire() { assertFalse(offer.expire()); assertEquals("OFFERED",offer.getStatus()); }
    @Test(expected=IllegalStateException.class) public void cannotAssignBookingBeforeAcceptance() { offer.setBookingId("B-TEST"); }
}
