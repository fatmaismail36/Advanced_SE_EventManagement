package eventmangementsystem.payment;

import eventmangementsystem.model.Booking;

/**
 * Concrete Strategy: voucher discount.
 * A voucher has no extra condition beyond a valid, active VOUCHER rule
 * (validity, event, owner and quota are checked by PromotionManager) and a
 * booking with something to pay.
 */
public class VoucherDiscountStrategy implements DiscountStrategy {

    @Override
    public boolean isApplicable(Booking booking, PromotionRule rule) {
        return booking != null && rule != null
                && PromotionRule.TYPE_VOUCHER.equals(rule.getPromotionType())
                && booking.calculateTotal() > 0f;
    }

    @Override
    public float calculateDiscount(Booking booking, PromotionRule rule) {
        if (!isApplicable(booking, rule)) {
            return 0f;
        }
        float total = booking.calculateTotal();
        float discount = PromotionRule.UNIT_PERCENTAGE.equals(rule.getDiscountUnit())
                ? total * rule.getDiscountValue() / 100f
                : rule.getDiscountValue();
        return Math.round(Math.min(discount, total) * 100f) / 100f;
    }
}
