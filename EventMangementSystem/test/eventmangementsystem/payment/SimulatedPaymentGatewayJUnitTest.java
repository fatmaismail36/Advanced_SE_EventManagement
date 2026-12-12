package eventmangementsystem.payment;

import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * SimulatedPaymentGateway was extracted from PaymentProcessor. These tests pin
 * the behaviour PaymentProcessor relies on: signed callbacks verify, any
 * tampering is rejected, the configured outcome modes are honoured and a
 * missing or weak secret fails closed. No database is used.
 */
public class SimulatedPaymentGatewayJUnitTest {

    private static final String SECRET = "junit-only-gateway-secret-0123456789abcdef";

    @Before public void setUp() {
        System.setProperty("ems.gateway.secret", SECRET);
        System.clearProperty("ems.gateway.mode");
        System.clearProperty("ems.gateway.refundMode");
    }

    @After public void tearDown() {
        System.clearProperty("ems.gateway.secret");
        System.clearProperty("ems.gateway.mode");
        System.clearProperty("ems.gateway.refundMode");
        System.clearProperty("ems.gateway.testMode");
    }

    @Test public void signedCallbackVerifiesAndTamperingIsRejected() {
        SimulatedPaymentGateway gateway = new SimulatedPaymentGateway();
        gateway.charge("REF-1", "BKG-1", 150.5f);
        ArrayList<KeyValuePair<String, String>> payload = gateway.signedCallback("REF-1");
        assertNotNull(payload);
        assertEquals("150.50", KeyValuePair.valueOf(payload, "amount"));
        assertEquals("SUCCESS", KeyValuePair.valueOf(payload, "status"));
        String signature = KeyValuePair.valueOf(payload, "signature");
        assertTrue(gateway.verifySignature(payload, signature));
        KeyValuePair.put(payload, "amount", "1.00");
        assertFalse("changed amount must not verify", gateway.verifySignature(payload, signature));
        assertFalse(gateway.verifySignature(payload, ""));
    }

    @Test public void unknownReferenceIsUnknownAndHasNoCallback() {
        SimulatedPaymentGateway gateway = new SimulatedPaymentGateway();
        assertEquals(SimulatedPaymentGateway.UNKNOWN, gateway.query("NOPE"));
        assertEquals(SimulatedPaymentGateway.UNKNOWN, gateway.query(null));
        assertNull(gateway.signedCallback("NOPE"));
    }

    @Test public void configuredOutcomesAreHonoured() {
        SimulatedPaymentGateway gateway = new SimulatedPaymentGateway();
        System.setProperty("ems.gateway.mode", "failure");
        gateway.charge("REF-F", "BKG-2", 10f);
        assertEquals("FAILURE", gateway.query("REF-F"));
        System.setProperty("ems.gateway.mode", "PENDING");
        gateway.charge("REF-P", "BKG-3", 10f);
        assertEquals("PENDING", gateway.query("REF-P"));
        assertEquals(Refund.COMPLETED, gateway.refund("REF-F", 5f));
        System.setProperty("ems.gateway.refundMode", "FAILED");
        assertEquals(Refund.FAILED, gateway.refund("REF-F", 5f));
    }

    @Test public void differentSecretsProduceDifferentSignatures() {
        SimulatedPaymentGateway first = new SimulatedPaymentGateway();
        first.charge("REF-S", "BKG-4", 20f);
        ArrayList<KeyValuePair<String, String>> payload = first.signedCallback("REF-S");
        System.setProperty("ems.gateway.secret", "another-junit-secret-ABCDEFGHIJKLMNOPQRSTUV");
        SimulatedPaymentGateway second = new SimulatedPaymentGateway();
        assertFalse(second.verifySignature(payload, KeyValuePair.valueOf(payload, "signature")));
    }

    @Test(expected = IllegalStateException.class)
    public void weakSecretFailsClosed() {
        System.setProperty("ems.gateway.secret", "too-short");
        new SimulatedPaymentGateway();
    }
}
