package com.rental.util;

import org.apache.commons.codec.binary.Base32;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.time.Instant;

/**
 * RFC 6238 TOTP using HmacSHA1, 30-second window, 6 digits.
 * Compatible with Google Authenticator / Authy / Microsoft Authenticator.
 */
public final class TotpUtil {

    private static final long TIME_STEP_SECONDS = 30L;
    private static final int CODE_DIGITS = 6;
    private static final String HMAC_ALGO = "HmacSHA1";

    private TotpUtil() {}

    public static String generateBase32Secret() {
        byte[] randomBytes = new byte[20]; // 160-bit
        new SecureRandom().nextBytes(randomBytes);
        Base32 base32 = new Base32();
        // strip '=' padding for nicer display
        return base32.encodeToString(randomBytes).replace("=", "");
    }

    /**
     * Build otpauth:// URI that authenticator apps understand.
     * issuer => your app label ("WheelchairRental" etc.)
     * accountName => usually the user's email.
     */
    public static String buildOtpAuthUri(String base32Secret, String accountName, String issuer) {
        String label = urlEncode(issuer) + ":" + urlEncode(accountName);
        return "otpauth://totp/" + label
                + "?secret=" + base32Secret
                + "&issuer=" + urlEncode(issuer)
                + "&digits=" + CODE_DIGITS
                + "&period=" + TIME_STEP_SECONDS;
    }

    private static String urlEncode(String s) {
        return s
                .replace(" ", "%20")
                .replace(":", "%3A")
                .replace("@", "%40");
    }

    /**
     * Strict single-window check.
     */
    public static boolean verifyCode(String secretBase32, String codeFromUser) {
        if (secretBase32 == null || secretBase32.isBlank()) return false;
        if (codeFromUser == null || codeFromUser.isBlank()) return false;

        String expectedNow = currentCode(secretBase32);
        return safeEquals(expectedNow, codeFromUser);
    }

    /**
     * Production-style verification: allow +/-1 timestep for clock drift.
     */
    public static boolean verifyCodeWithDrift(String secretBase32, String codeFromUser) {
        if (secretBase32 == null || secretBase32.isBlank()) return false;
        if (codeFromUser == null || codeFromUser.isBlank()) return false;

        long currentBucket = Instant.now().getEpochSecond() / TIME_STEP_SECONDS;
        for (long bucket = currentBucket - 1; bucket <= currentBucket + 1; bucket++) {
            String candidate = generateCodeForBucket(secretBase32, bucket);
            if (safeEquals(candidate, codeFromUser)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Useful for debugging internally (never send to user).
     */
    public static String currentCode(String secretBase32) {
        long currentBucket = Instant.now().getEpochSecond() / TIME_STEP_SECONDS;
        return generateCodeForBucket(secretBase32, currentBucket);
    }

    private static String generateCodeForBucket(String secretBase32, long bucket) {
        try {
            Base32 base32 = new Base32();
            byte[] keyBytes = base32.decode(secretBase32);

            ByteBuffer bb = ByteBuffer.allocate(8);
            bb.putLong(bucket);
            byte[] counterBytes = bb.array();

            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(new SecretKeySpec(keyBytes, HMAC_ALGO));
            byte[] hmac = mac.doFinal(counterBytes);

            int offset = hmac[hmac.length - 1] & 0x0F;
            int binary =
                    ((hmac[offset] & 0x7f) << 24) |
                    ((hmac[offset + 1] & 0xff) << 16) |
                    ((hmac[offset + 2] & 0xff) << 8) |
                    (hmac[offset + 3] & 0xff);

            int otp = binary % (int) Math.pow(10, CODE_DIGITS);
            return String.format("%0" + CODE_DIGITS + "d", otp);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean safeEquals(String a, String b) {
        if (a == null || b == null) return false;
        if (a.length() != b.length()) return false;
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }
}
