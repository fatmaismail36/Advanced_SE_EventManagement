package eventmangementsystem.payment;

import eventmangementsystem.util.KeyValuePair;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;

/**
 * «entity» PromotionRule - the conditions of one promotion (class diagram, package 4).
 *
 * DateTime attributes are ISO-8601 strings such as "2026-12-20T18:00"
 * (approved decision P03, same convention as model.Event).
 * Every constructor and update is validated, so a PromotionRule object can never
 * hold an invalid definition.
 */
public class PromotionRule {

    public static final String TYPE_EARLY_BIRD = "EARLY_BIRD";
    public static final String TYPE_GROUP = "GROUP";
    public static final String TYPE_VOUCHER = "VOUCHER";

    public static final String UNIT_PERCENTAGE = "PERCENTAGE";
    public static final String UNIT_FIXED_AMOUNT = "FIXED_AMOUNT";

    private String ruleId;
    private String eventId;
    private String promotionCode;
    private String promotionType;
    private float discountValue;
    private String discountUnit;
    private String validFrom;
    private String validUntil;
    private String earlyBirdDeadline;   // [0..1]
    private Integer minGroupSize;       // [0..1]
    private int usageLimit;             // 0 = unlimited
    private boolean active;

    /** [P] Full constructor; throws IllegalArgumentException if the definition is invalid. */
    public PromotionRule(String ruleId, String eventId, String promotionCode, String promotionType,
                         float discountValue, String discountUnit, String validFrom, String validUntil,
                         String earlyBirdDeadline, Integer minGroupSize, int usageLimit, boolean active) {
        requireText(ruleId, "ruleId");
        requireText(eventId, "eventId");
        requireText(promotionCode, "promotionCode");
        requireText(promotionType, "promotionType");
        this.ruleId = ruleId.trim();
        this.eventId = eventId.trim();
        this.promotionCode = normaliseCode(promotionCode);
        this.promotionType = promotionType.trim().toUpperCase();
        String error = validate(this.promotionType, discountValue, discountUnit, validFrom, validUntil,
                earlyBirdDeadline, minGroupSize, usageLimit);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        this.discountValue = discountValue;
        this.discountUnit = discountUnit.trim().toUpperCase();
        this.validFrom = validFrom.trim();
        this.validUntil = validUntil.trim();
        this.earlyBirdDeadline = blankToNull(earlyBirdDeadline);
        this.minGroupSize = minGroupSize;
        this.usageLimit = usageLimit;
        this.active = active;
    }

    /** True when the rule is switched on and {@code at} lies inside [validFrom, validUntil]. */
    public boolean isActive(String at) {
        if (!active || at == null) {
            return false;
        }
        LocalDateTime moment = parse(at);
        LocalDateTime from = parse(validFrom);
        LocalDateTime until = parseEnd(validUntil);
        if (moment == null || from == null || until == null) {
            return false;
        }
        return !moment.isBefore(from) && !moment.isAfter(until);
    }

    /** True when another redemption is allowed; usageLimit 0 means unlimited. */
    public boolean hasQuotaRemaining(int usedCount) {
        return usageLimit == 0 || usedCount < usageLimit;
    }

    public void deactivate() {
        active = false;
    }

    /**
     * Applies changes atomically: either every change is valid and applied, or nothing changes.
     * Allowed keys: discountValue, discountUnit, validFrom, validUntil, earlyBirdDeadline,
     * minGroupSize, usageLimit, active. ruleId, eventId, promotionCode and promotionType are immutable.
     */
    public boolean updateRule(ArrayList<KeyValuePair<String, String>> changes) {
        if (changes == null || changes.isEmpty()) {
            return false;
        }
        float newValue = discountValue;
        String newUnit = discountUnit;
        String newFrom = validFrom;
        String newUntil = validUntil;
        String newDeadline = earlyBirdDeadline;
        Integer newMinGroup = minGroupSize;
        int newLimit = usageLimit;
        boolean newActive = active;
        try {
            for (KeyValuePair<String, String> change : changes) {
                if (change == null || change.getKey() == null) {
                    return false;
                }
                String value = change.getValue();
                switch (change.getKey()) {
                    case "discountValue" -> newValue = Float.parseFloat(value.trim());
                    case "discountUnit" -> newUnit = value.trim().toUpperCase();
                    case "validFrom" -> newFrom = value.trim();
                    case "validUntil" -> newUntil = value.trim();
                    case "earlyBirdDeadline" -> newDeadline = blankToNull(value);
                    case "minGroupSize" -> newMinGroup = blankToNull(value) == null ? null : Integer.valueOf(value.trim());
                    case "usageLimit" -> newLimit = Integer.parseInt(value.trim());
                    case "active" -> newActive = parseBoolean(value);
                    default -> { return false; }   // unknown or immutable key
                }
            }
        } catch (RuntimeException e) {   // NumberFormatException, NullPointerException
            return false;
        }
        if (validate(promotionType, newValue, newUnit, newFrom, newUntil, newDeadline, newMinGroup, newLimit) != null) {
            return false;
        }
        discountValue = newValue;
        discountUnit = newUnit;
        validFrom = newFrom;
        validUntil = newUntil;
        earlyBirdDeadline = newDeadline;
        minGroupSize = newMinGroup;
        usageLimit = newLimit;
        active = newActive;
        return true;
    }

    // ----- [P] read-only getters (not drawn on the diagram) -----
    public String getRuleId() { return ruleId; }
    public String getEventId() { return eventId; }
    public String getPromotionCode() { return promotionCode; }
    public String getPromotionType() { return promotionType; }
    public float getDiscountValue() { return discountValue; }
    public String getDiscountUnit() { return discountUnit; }
    public String getValidFrom() { return validFrom; }
    public String getValidUntil() { return validUntil; }
    public String getEarlyBirdDeadline() { return earlyBirdDeadline; }
    public Integer getMinGroupSize() { return minGroupSize; }
    public int getUsageLimit() { return usageLimit; }
    public boolean getActive() { return active; }

    /** Codes are stored trimmed and upper-case, so "early10" and "EARLY10" are the same code. */
    public static String normaliseCode(String code) {
        return code == null ? null : code.trim().toUpperCase();
    }

    // ----- validation helpers -----
    private static String validate(String type, float value, String unit, String from, String until,
                                   String deadline, Integer minGroup, int limit) {
        if (!TYPE_EARLY_BIRD.equals(type) && !TYPE_GROUP.equals(type) && !TYPE_VOUCHER.equals(type)) {
            return "promotionType must be EARLY_BIRD, GROUP or VOUCHER";
        }
        if (unit == null || !(UNIT_PERCENTAGE.equalsIgnoreCase(unit.trim()) || UNIT_FIXED_AMOUNT.equalsIgnoreCase(unit.trim()))) {
            return "discountUnit must be PERCENTAGE or FIXED_AMOUNT";
        }
        if (Float.isNaN(value) || value <= 0f) {
            return "discountValue must be greater than 0";
        }
        if (UNIT_PERCENTAGE.equalsIgnoreCase(unit.trim()) && value > 100f) {
            return "a percentage discount cannot exceed 100";
        }
        LocalDateTime fromTime = parse(from);
        LocalDateTime untilTime = parseEnd(until);
        if (fromTime == null || untilTime == null) {
            return "validFrom and validUntil must be ISO dates such as 2026-12-20T18:00";
        }
        if (!fromTime.isBefore(untilTime)) {
            return "validFrom must be before validUntil";
        }
        if (TYPE_EARLY_BIRD.equals(type)) {
            if (parse(deadline) == null) {
                return "an EARLY_BIRD promotion needs an earlyBirdDeadline";
            }
        } else if (blankToNull(deadline) != null && parse(deadline) == null) {
            return "earlyBirdDeadline must be an ISO date";
        }
        if (TYPE_GROUP.equals(type) && (minGroupSize(minGroup) < 2)) {
            return "a GROUP promotion needs minGroupSize of at least 2";
        }
        if (limit < 0) {
            return "usageLimit cannot be negative (0 = unlimited)";
        }
        return null;
    }

    private static int minGroupSize(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * [P] Accepts "yyyy-MM-ddTHH:mm[:ss]" (local), an ISO instant/offset such as "...Z" or "...+02:00"
     * (converted to the server's local time) and a plain date "yyyy-MM-dd" (start of that day).
     * Returns null when the text cannot be read, so the rule fails closed.
     */
    static LocalDateTime parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String t = text.trim();
        try {
            return LocalDateTime.parse(t);
        } catch (DateTimeParseException ignored) {
            // try the other accepted forms
        }
        try {
            return java.time.OffsetDateTime.parse(t).atZoneSameInstant(java.time.ZoneId.systemDefault()).toLocalDateTime();
        } catch (DateTimeParseException ignored) {
            // try a plain date
        }
        try {
            return java.time.LocalDate.parse(t).atStartOfDay();
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** [P] Like parse(), but a plain date means the END of that day (for validUntil and deadlines). */
    static LocalDateTime parseEnd(String text) {
        if (text != null && text.trim().length() == 10) {
            try {
                return java.time.LocalDate.parse(text.trim()).atTime(23, 59, 59);
            } catch (DateTimeParseException e) {
                return null;
            }
        }
        return parse(text);
    }

    private static boolean parseBoolean(String value) {
        String v = value == null ? "" : value.trim();
        if ("true".equalsIgnoreCase(v)) return true;
        if ("false".equalsIgnoreCase(v)) return false;
        throw new IllegalArgumentException("active must be true or false");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }

    @Override
    public String toString() {
        return ruleId + " | " + promotionCode + " | " + promotionType + " | " + discountValue + " " + discountUnit
                + " | " + validFrom + " -> " + validUntil + (active ? " | active" : " | inactive");
    }
}
