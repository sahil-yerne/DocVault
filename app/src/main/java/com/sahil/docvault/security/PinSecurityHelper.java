package com.sahil.docvault.security;

import android.util.Base64;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PinSecurityHelper {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 65536;
    private static final int KEY_LENGTH = 256; // bits
    private static final int SALT_LENGTH = 16; // bytes

    public static final String[] SECURITY_QUESTIONS = {
            "What is your mother's maiden name?",
            "What was the name of your first pet?",
            "What city were you born in?",
            "What was the name of your first school?",
            "What is your favorite book?"
    };

    public static String normalizeAnswer(String answer) {
        return answer == null ? "" : answer.trim().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Generates a cryptographically secure random salt.
     */
    public static byte[] generateSalt() {
        byte[] salt = new byte[SALT_LENGTH];
        SecureRandom random = new SecureRandom();
        random.nextBytes(salt);
        return salt;
    }

    /**
     * Generates a random salt encoded as Base64 string.
     */
    public static String generateSaltBase64() {
        return Base64.encodeToString(generateSalt(), Base64.NO_WRAP);
    }

    /**
     * Hashes a PIN using PBKDF2WithHmacSHA256 with 65536 iterations and 256-bit key.
     */
    public static byte[] hashPin(String pin, byte[] salt) {
        try {
            KeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            return factory.generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new RuntimeException("Error hashing PIN with PBKDF2", e);
        }
    }

    /**
     * Hashes a PIN given a Base64 encoded salt and returns a Base64 encoded hash.
     */
    public static String hashPin(String pin, String saltBase64) {
        byte[] salt = Base64.decode(saltBase64, Base64.NO_WRAP);
        byte[] hash = hashPin(pin, salt);
        return Base64.encodeToString(hash, Base64.NO_WRAP);
    }

    /**
     * Verifies a PIN against a salt and stored hash in constant time.
     */
    public static boolean verifyPin(String pin, byte[] salt, byte[] storedHash) {
        if (pin == null || salt == null || storedHash == null) {
            return false;
        }
        byte[] computedHash = hashPin(pin, salt);
        return MessageDigest.isEqual(computedHash, storedHash);
    }

    /**
     * Verifies a PIN against Base64 encoded salt and stored hash.
     */
    public static boolean verifyPin(String pin, String saltBase64, String storedHashBase64) {
        if (pin == null || saltBase64 == null || storedHashBase64 == null) {
            return false;
        }
        try {
            byte[] salt = Base64.decode(saltBase64, Base64.NO_WRAP);
            byte[] storedHash = Base64.decode(storedHashBase64, Base64.NO_WRAP);
            return verifyPin(pin, salt, storedHash);
        } catch (Exception e) {
            return false;
        }
    }
}
