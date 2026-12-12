package eventmangementsystem.payment;

import eventmangementsystem.model.Booking;

/**
 * «interface» DiscountStrategy - Strategy pattern (class diagram, package 4).
 * Each concrete strategy owns one discount algorithm; PromotionManager (the
 * context) selects the strategy by PromotionRule.promotionType and delegates.
 */
public interface DiscountStrategy {

    /** True when this strategy's condition holds for the booking under the rule. */
    boolean isApplicable(Booking booking, PromotionRule rule);

    /** Discount amount (never negative, never above the booking total); 0 when not applicable. */
    float calculateDiscount(Booking booking, PromotionRule rule);
}
