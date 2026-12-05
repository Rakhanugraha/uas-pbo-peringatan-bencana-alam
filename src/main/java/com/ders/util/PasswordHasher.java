package com.ders.util;

import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/** Hash password menggunakan BCrypt dengan salt acak per akun. */
public final class PasswordHasher {
    private PasswordHasher() { }

    public static String hash(String password) {
        if (password == null) throw new IllegalArgumentException("Password wajib diisi.");
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }

    public static boolean verifikasi(String password, String encoded) {
        if (password == null || encoded == null) return false;
        if (isBcryptHash(encoded)) {
            try {
                return BCrypt.checkpw(password, encoded);
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }
        String[] parts=encoded.split(":",2);
        if(parts.length!=2) return false;
        try {
            byte[] salt=Base64.getDecoder().decode(parts[0]);
            byte[] expected=Base64.getDecoder().decode(parts[1]);
            return MessageDigest.isEqual(expected,legacyDigest(salt,password));
        } catch(IllegalArgumentException ex) { return false; }
    }

    public static boolean isBcryptHash(String encoded) {
        return encoded!=null && (encoded.startsWith("$2a$") || encoded.startsWith("$2b$") || encoded.startsWith("$2y$"));
    }

    private static byte[] legacyDigest(byte[] salt,String password) {
        try {
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            digest.update(salt);
            return digest.digest(password.getBytes(StandardCharsets.UTF_8));
        } catch(NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 tidak tersedia",ex);
        }
    }
}
