package app.fitnesscoach.household;

import java.security.SecureRandom;

/** Short, unambiguous invite codes (no 0/O or 1/I/L). */
public final class InviteCodes {

    private static final char[] ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int LENGTH = 10;

    private InviteCodes() {
    }

    public static String generate() {
        char[] code = new char[LENGTH];
        for (int i = 0; i < LENGTH; i++) {
            code[i] = ALPHABET[RANDOM.nextInt(ALPHABET.length)];
        }
        return new String(code);
    }

    public static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase().replace("-", "").replace(" ", "");
    }
}
