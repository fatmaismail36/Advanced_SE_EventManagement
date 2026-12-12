package eventmangementsystem.payment;

import eventmangementsystem.util.KeyValuePair;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * The SIMULATED payment gateway used by PaymentProcessor (approved team
 * decision U06: there is no real bank connection in this coursework).
 *
 * Extracted from PaymentProcessor (Extract Class, Single Responsibility):
 * PaymentProcessor keeps the payment workflow (idempotent requests, payment
 * and refund records, verification, booking finalisation, audit), while this
 * class owns everything that represents "the gateway's side": its HMAC key,
 * its private ledger of charges, charge / query / refund answers and the
 * signed callback it sends back. Behaviour, system properties and messages
 * are unchanged:
 *   ems.gateway.secret / EMS_GATEWAY_SECRET  HMAC key (at least 32 characters)
 *   ems.gateway.testMode=true                use the TEST-ONLY key
 *   ems.gateway.mode = SUCCESS|FAILURE|PENDING
 *   ems.gateway.refundMode = COMPLETED|FAILED
 *
 * Package-private: only PaymentProcessor talks to the gateway.
 */
final class SimulatedPaymentGateway {

    static final String SUCCESS = PaymentProcessor.GATEWAY_SUCCESS;
    static final String FAILURE = PaymentProcessor.GATEWAY_FAILURE;
    static final String PENDING = PaymentProcessor.GATEWAY_PENDING;
    static final String UNKNOWN = "UNKNOWN";

    private static final long SIMULATED_PENDING_MILLIS = 10_000L;
    /** Used ONLY when -Dems.gateway.testMode=true (smoke tests); never in a normal run. */
    private static final String TEST_ONLY_SECRET = "ems-simulated-gateway-TEST-ONLY-key-0001";
    private static final int MIN_SECRET_LENGTH = 32;

    private final String secret;   // HMAC key of the simulated gateway, never logged

    // reference -> {bookingId, amount, status, createdMillis}. Unique references;
    // every access is synchronized on the list.
    private final ArrayList<KeyValuePair<String, String[]>> ledger = new ArrayList<>();

    SimulatedPaymentGateway() {
        this.secret = resolveSecret();
    }

    /** Secret from -Dems.gateway.secret or EMS_GATEWAY_SECRET; the test-only key needs testMode. */
    private static String resolveSecret() {
        String value = System.getProperty("ems.gateway.secret");
        if (value == null || value.isBlank()) {
            value = System.getenv("EMS_GATEWAY_SECRET");
        }
        if (value != null && !value.isBlank()) {
            if (value.trim().length() < MIN_SECRET_LENGTH) {
                throw new IllegalStateException("ems.gateway.secret must be at least " + MIN_SECRET_LENGTH + " characters");
            }
            return value.trim();
        }
        if (Boolean.getBoolean("ems.gateway.testMode")) {
            System.err.println("[PaymentProcessor] WARNING: ems.gateway.testMode=true - using the TEST-ONLY gateway key");
            return TEST_ONLY_SECRET;
        }
        throw new IllegalStateException("Gateway secret missing: set -Dems.gateway.secret=<32+ chars> "
                + "or the EMS_GATEWAY_SECRET environment variable (see the integration guide)");
    }

    /** Records a charge; its outcome is taken from -Dems.gateway.mode (default SUCCESS). */
    void charge(String reference, String bookingId, float amount) {
        String mode = System.getProperty("ems.gateway.mode", SUCCESS).trim().toUpperCase(Locale.ROOT);
        if (!FAILURE.equals(mode) && !PENDING.equals(mode)) {
            mode = SUCCESS;
        }
        String[] charge = new String[] {bookingId, String.format(Locale.ROOT, "%.2f", amount), mode,
            String.valueOf(System.currentTimeMillis())};
        synchronized (ledger) {
            KeyValuePair.put(ledger, reference, charge);
        }
    }

    /** SUCCESS, FAILURE, PENDING or UNKNOWN. A PENDING charge settles to SUCCESS after 10 seconds. */
    String query(String reference) {
        if (reference == null) {
            return UNKNOWN;
        }
        synchronized (ledger) {   // read-and-settle is one atomic step
            String[] charge = KeyValuePair.valueOf(ledger, reference);
            if (charge == null) {
                return UNKNOWN;
            }
            if (PENDING.equals(charge[2])
                    && System.currentTimeMillis() - Long.parseLong(charge[3]) >= SIMULATED_PENDING_MILLIS) {
                charge[2] = SUCCESS;   // the simulated bank settles a pending charge after 10 seconds
            }
            return charge[2];
        }
    }

    /** COMPLETED, or FAILED when -Dems.gateway.refundMode=FAILED. */
    String refund(String reference, float amount) {
        String mode = System.getProperty("ems.gateway.refundMode", Refund.COMPLETED).trim().toUpperCase(Locale.ROOT);
        return Refund.FAILED.equals(mode) ? Refund.FAILED : Refund.COMPLETED;
    }

    /**
     * The signed callback the simulated gateway sends for a charge, or null
     * if the reference is unknown.
     */
    ArrayList<KeyValuePair<String, String>> signedCallback(String reference) {
        String[] charge;
        synchronized (ledger) {
            charge = KeyValuePair.valueOf(ledger, reference);
        }
        if (charge == null) {
            return null;
        }
        String status = query(reference);
        ArrayList<KeyValuePair<String, String>> payload = new ArrayList<>();
        payload.add(new KeyValuePair<>("reference", reference));
        payload.add(new KeyValuePair<>("bookingId", charge[0]));
        payload.add(new KeyValuePair<>("amount", charge[1]));
        payload.add(new KeyValuePair<>("status", status));
        payload.add(new KeyValuePair<>("signature", sign(reference, charge[0], charge[1], status)));
        return payload;
    }

    /** HMAC-SHA256 over "reference|bookingId|amount|status", compared in constant time. */
    boolean verifySignature(ArrayList<KeyValuePair<String, String>> payload, String signature) {
        if (signature == null || signature.isBlank()) {
            return false;
        }
        String expected = sign(KeyValuePair.valueOf(payload, "reference"), KeyValuePair.valueOf(payload, "bookingId"),
                KeyValuePair.valueOf(payload, "amount"), KeyValuePair.valueOf(payload, "status"));
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8));
    }

    private String sign(String reference, String bookingId, String amount, String status) {
        String data = reference + "|" + bookingId + "|" + amount + "|" + status;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }
}
