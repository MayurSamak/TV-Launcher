package com.mytvhome;

import android.content.Context;
import android.content.SharedPreferences;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/** All on-TV settings. Safety rule: the TV never holds a Home Assistant
 *  token or any house password — only its own revocable TV key, which the
 *  home server can kill on its own. Guest PIN is stored salted+hashed. */
public class HomeStore {
    private final SharedPreferences p;

    public HomeStore(Context c) { p = c.getSharedPreferences("mytvhome", Context.MODE_PRIVATE); }

    public String name1() { return p.getString("name1", "Mayur"); }
    public String name2() { return p.getString("name2", ""); }
    public boolean home1() { return p.getBoolean("home1", true); }
    public boolean home2() { return p.getBoolean("home2", false); }
    public boolean sampleData() { return p.getBoolean("sample", true); }
    public String serverUrl() { return p.getString("server", ""); }
    public String tvKey() { return p.getString("tvkey", ""); }
    public String themeName() { return p.getString("theme", "Aura"); }
    public void saveTheme(String n) { p.edit().putString("theme", n).apply(); }
    public String place() { return p.getString("place", "Sirsi"); }

    public void save(String n1, String n2, boolean h1, boolean h2,
                     boolean sample, String server, String tvKey) {
        p.edit().putString("name1", n1).putString("name2", n2)
                .putBoolean("home1", h1).putBoolean("home2", h2)
                .putBoolean("sample", sample)
                .putString("server", server.trim())
                .putString("tvkey", tvKey.trim()).apply();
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

    public void setPin(String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        p.edit().putString("pinsalt", hex(salt))
                .putString("pinhash", hash(salt, pin)).apply();
    }

    public boolean checkPin(String pin) {
        if (!hasPin() || pin == null) return false;
        return hash(unhex(p.getString("pinsalt", "")), pin)
                .equals(p.getString("pinhash", ""));
    }

    private static String hash(byte[] salt, String pin) {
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
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++)
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        return out;
    }
}
