package com.clinic.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

// Turns a plain password into a SHA-256 hash, so passwords are never stored as plain text.
// seed.sql was made with the same method, e.g. hash("admin123") starts with "240be518".
public class PasswordUtil {

    public static String hash(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(password.getBytes(StandardCharsets.UTF_8));

            // Write each byte as 2 hex characters -> 64 characters in total
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            // Every Java version includes SHA-256, so this should never happen
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
