package kidscheckin.util;

import java.security.SecureRandom;

/**
 * Generates short check-in codes. Letters and digits that look alike
 * (0/O, 1/I/L) are excluded so codes are easy to read off a sticker.
 */
public final class CodeGenerator {

    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private CodeGenerator() { }

    public static String newCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
