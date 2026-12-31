package com.mytvhome;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;

/** All on-TV settings. Safety (v1.5): the TV never holds a Home
 *  Assistant token or any house password — only its own revocable TV
 *  key, stored AES-256-GCM encrypted with an AndroidKeyStore key
 *  (never plaintext; legacy plaintext is migrated then erased).
 *  Guest PIN is PBKDF2-HMAC-SHA256, 120k rounds, constant-time check.
 *  Home-server URL is validated: https only, real host, no userinfo,
 *  query or fragment (no credential-smuggling or redirect tricks). */
public class HomeStore {
    private final SharedPreferences p;

    public HomeStore(Context c) { p = c.getSharedPreferences("mytvhome", Context.MODE_PRIVATE); }

    public String name1() { return p.getString("name1", "Mayur"); }
    public String name2() { return p.getString("name2", ""); }
    public boolean home1() { return p.getBoolean("home1", true); }
    public boolean home2() { return p.getBoolean("home2", false); }
    public boolean sampleData() { return p.getBoolean("sample", true); }
    public String themeName() { return p.getString("theme", "Aura"); }
    public void saveTheme(String n) { p.edit().putString("theme", cap(n, 40)).apply(); }
    public String place() { return p.getString("place", "Sirsi"); }

    public String serverUrl() {
        String u = p.getString("server", "");
        return validServerUrl(u) ? u : "";
    }
    public static boolean validServerUrl(String u) {
        if (u == null || u.isEmpty() || u.length() > 300) return false;
        try {
            URI uri = new URI(u.trim());
            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null && !uri.getHost().isEmpty()
                    && uri.getUserInfo() == null
                    && uri.getQuery() == null && uri.getFragment() == null;
        } catch (Exception e) { return false; }
    }
    private static String normalizeServer(String u) {
        if (u == null) return "";
        String t = u.trim();
        while (t.endsWith("/")) t = t.substring(0, t.length() - 1);
        return validServerUrl(t) ? t : "";
    }
    private static String cap(String s, int n) {
        if (s == null) return "";
        String t = s.trim();
        return t.length() > n ? t.substring(0, n) : t;
    }

    public void save(String n1, String n2, boolean h1, boolean h2,
                     boolean sample, String server, String tvKey) {
        SharedPreferences.Editor e = p.edit()
                .putString("name1", cap(n1, 60)).putString("name2", cap(n2, 60))
                .putBoolean("home1", h1).putBoolean("home2", h2)
                .putBoolean("sample", sample)
                .putString("server", normalizeServer(server))
                .remove("tvkey"); // plaintext slot always erased
        String key = cap(tvKey, 256);
        String enc = key.isEmpty() ? "" : encrypt(key);
        if (enc.isEmpty()) e.remove("tvkey_enc");
        else e.putString("tvkey_enc", enc);
        e.apply();
    }

    public String tvKey() {
        String enc = p.getString("tvkey_enc", "");
        if (!enc.isEmpty()) {
            String dec = decrypt(enc);
            return dec == null ? "" : dec;
        }
        String legacy = p.getString("tvkey", "");
        if (!legacy.isEmpty()) { // migrate + erase plaintext
            String e = encrypt(legacy);
            SharedPreferences.Editor ed = p.edit().remove("tvkey");
            if (!e.isEmpty()) ed.putString("tvkey_enc", e);
            ed.apply();
            return e.isEmpty() ? "" : legacy;
        }
        return "";
    }

    private static SecretKey keyStoreKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias("mytvhome_tvkey")) {
            return ((KeyStore.SecretKeyEntry) ks.getEntry(
                    "mytvhome_tvkey", null)).getSecretKey();
        }
        KeyGenerator gen = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder("mytvhome_tvkey",
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return gen.generateKey();
    }
    private static String encrypt(String plain) {
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, keyStoreKey());
            byte[] iv = c.getIV();
            byte[] ct = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return Base64.encodeToString(iv, Base64.NO_WRAP) + ":"
                    + Base64.encodeToString(ct, Base64.NO_WRAP);
        } catch (Exception e) { return ""; } // never fall back to plaintext
    }
    private static String decrypt(String stored) {
        try {
            String[] parts = stored.split(":", 2);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, keyStoreKey(), new GCMParameterSpec(
                    128, Base64.decode(parts[0], Base64.NO_WRAP)));
            return new String(c.doFinal(
                    Base64.decode(parts[1], Base64.NO_WRAP)),
                    StandardCharsets.UTF_8);
        } catch (Exception e) { return null; }
    }

    public String greetingName() {
        boolean a = home1(), b = home2() && !name2().isEmpty();
        if (a && b) return name1() + " & " + name2();
        if (a) return name1();
        if (b) return name2();
        return "Guest";
    }
    public boolean nobodyHome() { return !home1() && !(home2() && !name2().isEmpty()); }

    public boolean hasPin() { return p.contains("pinhash"); }

    // v2.1: guest mode + PIN lockout persist across recreate/restart.
    // In-memory only before: recreating the activity silently left
    // guest mode, and restarting cleared the wrong-PIN lockout.
    public boolean guestOn() { return p.getBoolean("guest_on", false); }
    public void setGuestOn(boolean on) {
        p.edit().putBoolean("guest_on", on).apply();
    }
    public int pinTries() { return p.getInt("pin_tries", 0); }
    public long pinLockUntil() { return p.getLong("pin_lock_until", 0); }
    public void savePinLock(int tries, long lockUntil) {
        p.edit().putInt("pin_tries", tries)
                .putLong("pin_lock_until", lockUntil).apply();
    }

    public void setPin(String pin) {
        if (pin == null || pin.length() < 4 || pin.length() > 12) return;
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        p.edit().putString("pinsalt", hex(salt))
                .putString("pinhash", "pbkdf2$" + pbkdf2(salt, pin)).apply();
    }

    public boolean checkPin(String pin) {
        if (!hasPin() || pin == null || pin.length() > 12) return false;
        String stored = p.getString("pinhash", "");
        byte[] salt = unhex(p.getString("pinsalt", ""));
        if (stored.startsWith("pbkdf2$")) {
            return MessageDigest.isEqual(
                    stored.substring(7).getBytes(StandardCharsets.UTF_8),
                    pbkdf2(salt, pin).getBytes(StandardCharsets.UTF_8));
        }
        // Legacy single-round SHA-256: verify once, then upgrade.
        boolean ok = MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8),
                legacyHash(salt, pin).getBytes(StandardCharsets.UTF_8));
        if (ok) setPin(pin);
        return ok;
    }

    private static String pbkdf2(byte[] salt, String pin) {
        try {
            PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, 120000, 256);
            byte[] dk = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            spec.clearPassword();
            return hex(dk);
        } catch (Exception e) { return ""; }
    }
    private static String legacyHash(byte[] salt, String pin) {
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            d.update(salt);
            return hex(d.digest(pin.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { return ""; }
    }
    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte v : b) s.append(String.format("%02x", v));
        return s.toString();
    }
    private static byte[] unhex(String s) {
        try {
            byte[] out = new byte[s.length() / 2];
            for (int i = 0; i < out.length; i++)
                out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
            return out;
        } catch (Exception e) { return new byte[0]; }
    }
}
