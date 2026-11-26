package kidscheckin.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * SHA-256 hashing for the course demo only. Unsalted SHA-256 is NOT safe for
 * real passwords; a production system should use bcrypt or Argon2.
 */
public final class PasswordUtil {

    private PasswordUtil() { }

    public static String hash(String plainText) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(plainText.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public static boolean matches(String plainText, String storedHash) {
        return storedHash != null && hash(plainText).equals(storedHash);
    }
}
