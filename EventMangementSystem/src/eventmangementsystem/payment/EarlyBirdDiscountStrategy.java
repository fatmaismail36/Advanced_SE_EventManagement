package eventmangementsystem.payment;

import eventmangementsystem.model.Booking;
import java.time.LocalDateTime;

/**
 * Concrete Strategy: early-bird discount.
 * Applies when the booking was made on or before the rule's earlyBirdDeadline.
 */
public class EarlyBirdDiscountStrategy implements DiscountStrategy {

    @Override
    public boolean isApplicable(Booking booking, PromotionRule rule) {
        if (booking == null || rule == null || !PromotionRule.TYPE_EARLY_BIRD.equals(rule.getPromotionType())) {
            return false;
        }
        LocalDateTime deadline = PromotionRule.parseEnd(rule.getEarlyBirdDeadline());
        LocalDateTime bookedAt = booking.getBookingDate();
        return deadline != null && bookedAt != null && !bookedAt.isAfter(deadline);
    }

    @Override
    public float calculateDiscount(Booking booking, PromotionRule rule) {
        if (!isApplicable(booking, rule)) {
            return 0f;
        }
        float total = booking.calculateTotal();
        if (total <= 0f) {
            return 0f;
        }
        float discount = PromotionRule.UNIT_PERCENTAGE.equals(rule.getDiscountUnit())
                ? total * rule.getDiscountValue() / 100f
                : rule.getDiscountValue();
        return Math.round(Math.min(discount, total) * 100f) / 100f;
    }
}
