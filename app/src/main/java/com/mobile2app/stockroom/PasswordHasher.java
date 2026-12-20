package com.mobile2app.stockroom;

import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Salted PBKDF2; plaintext passwords are never written to SQLite or preferences. */
public final class PasswordHasher {
    public static final int ITERATIONS = 120000;
    private PasswordHasher() { }
    public static byte[] newSalt() { byte[] salt = new byte[16]; new SecureRandom().nextBytes(salt); return salt; }
    public static byte[] derive(char[] password, byte[] salt, int iterations) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }
    public static boolean matches(char[] password, byte[] salt, int iterations, byte[] stored) throws Exception {
        return MessageDigest.isEqual(stored, derive(password, salt, iterations));
    }
}
