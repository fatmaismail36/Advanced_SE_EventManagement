package eventmangementsystem.payment;

import eventmangementsystem.model.Booking;
import eventmangementsystem.model.BookingItem;
import java.util.List;

/**
 * Concrete Strategy: group discount.
 * Applies when the booking contains at least rule.minGroupSize tickets in total.
 */
public class GroupDiscountStrategy implements DiscountStrategy {

    @Override
    public boolean isApplicable(Booking booking, PromotionRule rule) {
        if (booking == null || rule == null || !PromotionRule.TYPE_GROUP.equals(rule.getPromotionType())
                || rule.getMinGroupSize() == null) {
            return false;
        }
        return countTickets(booking.getItems()) >= rule.getMinGroupSize();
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

    private int countTickets(List<BookingItem> items) {
        int count = 0;
        if (items != null) {
            for (BookingItem item : items) {
                if (item != null && item.getQuantity() > 0) {
                    count += item.getQuantity();
                }
            }
        }
        return count;
    }
}
