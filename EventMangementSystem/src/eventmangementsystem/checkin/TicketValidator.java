/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.checkin;

/**
 *
 * @author zeina
 */

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;

public class TicketValidator {

    private final String qrVerificationKeyRef;

    public TicketValidator(String qrVerificationKeyRef) {
        this.qrVerificationKeyRef = qrVerificationKeyRef;
    }

    // Validate that a QR payload is not null or empty
    public boolean verifyQRPayloadFormat(String qrPayload) {

        return qrPayload != null
                && !qrPayload.isBlank();
    }

    // Validate the actual signed QR structure
    // Expected format: ticketId.signature
    private boolean verifySignedQRStructure(String qrPayload) {

        if (!verifyQRPayloadFormat(qrPayload)) {
            return false;
        }

        String[] parts = qrPayload.split("\\.", -1);

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {

            return false;
        }

        return decodeSignature(parts[1]).length > 0;
    }

    // Andro's TicketIssuer signs with URL-safe Base64 without padding
    // ('-' and '_'); standard Base64 is still accepted. Returns an empty
    // array when the text is neither.
    private static byte[] decodeSignature(String encoded) {

        try {
            return Base64.getUrlDecoder().decode(encoded);
        } catch (IllegalArgumentException urlSafeFailed) {
            try {
                return Base64.getDecoder().decode(encoded);
            } catch (IllegalArgumentException e) {
                return new byte[0];
            }
        }
    }

    // Extract ticket ID from a signed QR payload
    public String extractTicketId(String qrPayload) {

        if (!verifySignedQRStructure(qrPayload)) {
            return null;
        }

        return qrPayload.split("\\.", -1)[0];
    }

    // Decode a Base64 X.509 RSA public key
    private PublicKey decodePublicVerificationKey(
            String encodedPublicKey)
            throws GeneralSecurityException {

        byte[] keyBytes =
                Base64.getDecoder().decode(encodedPublicKey);

        X509EncodedKeySpec keySpec =
                new X509EncodedKeySpec(keyBytes);

        KeyFactory keyFactory =
                KeyFactory.getInstance("RSA");

        return keyFactory.generatePublic(keySpec);
    }

    // Verify the authenticity of a signed QR payload
    public boolean verifyTicketAuthenticity(
            String qrPayload,
            String encodedPublicKey) {

        if (!verifySignedQRStructure(qrPayload)) {
            return false;
        }

        if (encodedPublicKey == null
                || encodedPublicKey.isBlank()) {

            return false;
        }

        try {

            String[] parts = qrPayload.split("\\.", -1);

            String ticketId = parts[0];

            byte[] signatureBytes =
                    Base64.getDecoder().decode(parts[1]);

            PublicKey publicKey =
                    decodePublicVerificationKey(
                            encodedPublicKey);

            Signature verifier =
                    Signature.getInstance("SHA256withRSA");

            verifier.initVerify(publicKey);

            verifier.update(
                    ticketId.getBytes(StandardCharsets.UTF_8));

            return verifier.verify(signatureBytes);

        } catch (GeneralSecurityException
                | IllegalArgumentException e) {

            return false;
        }
    }

    // Generate SHA-256 hash from QR payload
    private String calculateQRPayloadHash(String qrPayload) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hashBytes = digest.digest(
                    qrPayload.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hashBytes);

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "SHA-256 algorithm unavailable", e);
        }
    }

    // Validate the format of a SHA-256 hash
    private boolean verifyHashFormat(String hash) {

        return hash != null
                && hash.matches("[a-fA-F0-9]{64}");
    }

    // Compare scanned QR against trusted cached hash
    public boolean verifyCachedQRPayload(
            String qrPayload,
            String expectedHash) {

        if (!verifyQRPayloadFormat(qrPayload)) {
            return false;
        }

        if (!verifyHashFormat(expectedHash)) {
            return false;
        }

        String calculatedHash =
                calculateQRPayloadHash(qrPayload);

        byte[] calculatedBytes =
                HexFormat.of().parseHex(calculatedHash);

        byte[] expectedBytes =
                HexFormat.of().parseHex(expectedHash);

        return MessageDigest.isEqual(
                calculatedBytes, expectedBytes);
    }

    // Return the verification key reference
    public String getQrVerificationKeyRef() {

        return qrVerificationKeyRef;
    }
}