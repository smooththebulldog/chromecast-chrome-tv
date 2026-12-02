package fr.chrometv.raccourci;

import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class PinSecurity {
    static final int MAX_ERRORS = 3;
    static final long LOCK_MS = 30000L;
    static boolean valid(String pin) { return pin != null && pin.matches("[0-9]{4}|[0-9]{6}"); }
    static String create(String pin) {
        if (!valid(pin)) throw new IllegalArgumentException("PIN invalide");
        byte[] salt = new byte[16]; new SecureRandom().nextBytes(salt);
        return hex(salt) + ":" + hex(derive(pin, salt));
    }
    static boolean verify(String pin, String stored) {
        if (!valid(pin) || stored == null) return false;
        try {
            String[] parts = stored.split(":", -1);
            if (parts.length != 2 || parts[0].length() != 32 || parts[1].length() != 64) return false;
            return MessageDigest.isEqual(unhex(parts[1]), derive(pin, unhex(parts[0])));
        } catch (IllegalArgumentException e) { return false; }
    }
    static long remaining(long deadline, long now) {
        if (deadline <= now) return 0;
        return Math.min(LOCK_MS, deadline - now);
    }
    private static byte[] derive(String pin, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, 120000, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded(); }
        catch (Exception e) { throw new IllegalStateException("Calcul PIN indisponible", e); }
        finally { spec.clearPassword(); }
    }
    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte v : b) { s.append(Character.forDigit((v & 255) >>> 4, 16)); s.append(Character.forDigit(v & 15, 16)); }
        return s.toString();
    }
    private static byte[] unhex(String s) {
        byte[] b = new byte[s.length()/2];
        for(int i=0;i<b.length;i++) {
            int a=Character.digit(s.charAt(i*2),16), c=Character.digit(s.charAt(i*2+1),16);
            if(a<0||c<0) throw new IllegalArgumentException(); b[i]=(byte)(a*16+c);
        }
        return b;
    }
}
