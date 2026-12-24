package com.mytvhome;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Companion control website: phone/PC on the same Wi-Fi opens
 * http://<TV-IP>:8771/ (inbound LAN page served BY the TV).
 *
 * Security (v1.2):
 * - Private/LAN clients only; public IPs are refused.
 * - 6-digit one-time pairing PIN (regenerated after every successful
 *   pair, so a photographed QR code cannot be reused).
 * - Per-IP lockout after 5 wrong PINs (5 minutes).
 * - 256-bit session tokens, expiring after 12 hours, max 8 sessions.
 * - Constant-time PIN/key comparison, bounded headers/body (64 KB),
 *   no CORS wildcard (same-origin only), security response headers.
 * - Never port-forward this port. It is plain HTTP on the home LAN
 *   because a TV cannot present a publicly trusted TLS certificate
 *   for a LAN IP; the PIN + expiring token is the protection, and
 *   outbound app traffic (weather/home server) is HTTPS-only.
 */
public class ControlServer {
    public static final int PORT = 8771;
    private static final SecureRandom RNG = new SecureRandom();
    private static final long SESSION_MS = 12L * 60 * 60 * 1000;
    private static final int MAX_BODY = 64 * 1024;
    private static final int MAX_HEADER = 16 * 1024;

    /** Current one-time pairing PIN (shown on TV / in QR). */
    public static volatile String PIN = newPin();
    public static String newPinPublic() { return newPin(); }
    private static String newPin() {
        return String.format("%06d", RNG.nextInt(1_000_000));
    }

    private final Map<String, Long> sessions = new HashMap<>(); // token -> expiry
    private final Map<String, int[]> fails = new HashMap<>();   // ip -> {count, lockUntilSec}
    private final Map<String, Long> lockUntil = new HashMap<>();

    public interface Host {
        String stateJson();
        boolean apply(String path, JSONObject body);
        String requiredKey();
        String controlHtml();
    }

    private final Host host;
    private volatile boolean running;
    private ServerSocket server;
    private Thread thread;

    public ControlServer(Host host) { this.host = host; }

    public void start() {
        if (running) return;
        running = true;
        PIN = newPin(); // fresh PIN every launcher start
        thread = new Thread(() -> {
            try {
                server = new ServerSocket(PORT);
                while (running) {
                    Socket client = server.accept();
                    Thread t = new Thread(() -> handle(client));
                    t.setDaemon(true);
                    t.start();
                }
            } catch (Exception ignore) {
                // Port busy / no network: launcher keeps working without it.
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        running = false;
        synchronized (sessions) { sessions.clear(); }
        try { if (server != null) server.close(); } catch (Exception ignore) {}
    }

    private static boolean isPrivate(InetAddress a) {
        return a != null && (a.isLoopbackAddress() || a.isSiteLocalAddress()
                || a.isLinkLocalAddress());
    }

    private void handle(Socket client) {
        try {
            if (!isPrivate(client.getInetAddress())) { client.close(); return; }
            String ip = client.getInetAddress().getHostAddress();
            client.setSoTimeout(8000);
            BufferedInputStream in = new BufferedInputStream(client.getInputStream());
            String head = readUntil(in, "\r\n\r\n", MAX_HEADER);
            if (head == null) { client.close(); return; }
            String[] lines = head.split("\r\n");
            String[] parts = lines[0].split(" ");
            String method = parts.length > 0 ? parts[0] : "GET";
            String path = parts.length > 1 ? parts[1] : "/";
            int q = path.indexOf('?');
            if (q >= 0) path = path.substring(0, q);
            if (!path.matches("/[A-Za-z0-9/_\\-\\.]*")) path = "/invalid";

            int length = 0;
            String auth = "";
            for (int i = 1; i < lines.length; i++) {
                String lower = lines[i].toLowerCase();
                if (lower.startsWith("content-length:")) {
                    try { length = Integer.parseInt(lines[i].substring(15).trim()); }
                    catch (Exception e) { length = -1; }
                } else if (lower.startsWith("authorization:"))
                    auth = lines[i].substring(14).trim();
                else if (lower.startsWith("x-tv-key:"))
                    auth = lines[i].substring(9).trim();
            }
            OutputStream out = client.getOutputStream();
            if (length < 0 || length > MAX_BODY) {
                respond(out, 413, "application/json", "{\"ok\":false,\"error\":\"too large\"}");
                client.close(); return;
            }
            byte[] bodyBytes = readN(in, length);
            String body = new String(bodyBytes, StandardCharsets.UTF_8);

            if (path.equals("/") || path.equals("/index.html")
                    || path.equals("/control.html")) {
                if (!method.equals("GET")) respond(out, 405, "text/plain", "method");
                else respond(out, 200, "text/html; charset=utf-8", host.controlHtml());
            } else if (path.equals("/api/pair") && method.equals("POST")) {
                long now = System.currentTimeMillis();
                synchronized (fails) {
                    if (now < lockUntil.getOrDefault(ip, 0L)) {
                        respond(out, 429, "application/json",
                                "{\"ok\":false,\"error\":\"wait\"}");
                        client.close(); return;
                    }
                }
                JSONObject json;
                try { json = new JSONObject(body); }
                catch (Exception e) { json = new JSONObject(); }
                String given = json.optString("pin", "");
                if (given.matches("\\d{6}") && constantTimeEquals(PIN, given)) {
                    synchronized (fails) { fails.remove(ip); lockUntil.remove(ip); }
                    PIN = newPin(); // one-time: old QR/PIN now useless
                    byte[] raw = new byte[32];
                    RNG.nextBytes(raw);
                    StringBuilder sb = new StringBuilder();
                    for (byte b : raw) sb.append(String.format("%02x", b));
                    String token = sb.toString();
                    synchronized (sessions) {
                        sessions.entrySet().removeIf(e -> e.getValue() < now);
                        while (sessions.size() >= 8) {
                            String oldest = null; long best = Long.MAX_VALUE;
                            for (Map.Entry<String, Long> e : sessions.entrySet())
                                if (e.getValue() < best) { best = e.getValue(); oldest = e.getKey(); }
                            if (oldest == null) break;
                            sessions.remove(oldest);
                        }
                        sessions.put(token, now + SESSION_MS);
                    }
                    respond(out, 200, "application/json",
                            "{\"ok\":true,\"token\":\"" + token + "\"}");
                } else {
                    synchronized (fails) {
                        int[] f = fails.getOrDefault(ip, new int[]{0});
                        if (++f[0] >= 5) {
                            lockUntil.put(ip, now + 5 * 60000L);
                            f[0] = 0;
                        }
                        fails.put(ip, f);
                    }
                    respond(out, 401, "application/json",
                            "{\"ok\":false,\"error\":\"wrong PIN\"}");
                }
            } else if (path.startsWith("/api/")) {
                if (!keyOk(auth)) {
                    respond(out, 401, "application/json",
                            "{\"ok\":false,\"error\":\"pair first\"}");
                } else if (path.equals("/api/state") && method.equals("GET")) {
                    respond(out, 200, "application/json", host.stateJson());
                } else if (method.equals("POST")) {
                    JSONObject json;
                    try { json = new JSONObject(body); }
                    catch (Exception e) {
                        respond(out, 400, "application/json", "{\"ok\":false}");
                        client.close(); return;
                    }
                    boolean ok = host.apply(path, json);
                    respond(out, ok ? 200 : 400, "application/json",
                            "{\"ok\":" + ok + "}");
                } else {
                    respond(out, 405, "application/json", "{\"ok\":false}");
                }
            } else {
                respond(out, 404, "text/plain", "not found");
            }
            out.flush();
            client.close();
        } catch (Exception ignore) {
            try { client.close(); } catch (Exception ignore2) {}
        }
    }

    private boolean keyOk(String auth) {
        String a = auth.startsWith("Bearer ") ? auth.substring(7).trim() : auth.trim();
        if (a.isEmpty()) return false;
        long now = System.currentTimeMillis();
        synchronized (sessions) {
            Long exp = sessions.get(a);
            if (exp != null && exp > now) return true;
            if (exp != null) sessions.remove(a);
        }
        String key = host.requiredKey();
        return key != null && key.length() >= 8 && constantTimeEquals(key, a);
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8));
    }

    private static String readUntil(BufferedInputStream in, String end, int max)
            throws Exception {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] e = end.getBytes(StandardCharsets.UTF_8);
        int matched = 0, ch;
        while ((ch = in.read()) >= 0) {
            buf.write(ch);
            if (buf.size() > max) return null;
            if (ch == e[matched]) {
                if (++matched == e.length)
                    return buf.toString("UTF-8");
            } else matched = (ch == e[0]) ? 1 : 0;
        }
        return null;
    }

    private static byte[] readN(BufferedInputStream in, int n) throws Exception {
        byte[] out = new byte[n];
        int got = 0;
        while (got < n) {
            int r = in.read(out, got, n - got);
            if (r < 0) break;
            got += r;
        }
        return out;
    }

    private void respond(OutputStream out, int code, String type, String body)
            throws Exception {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String status = code == 200 ? "OK" : code == 401 ? "Unauthorized"
                : code == 404 ? "Not Found" : code == 405 ? "Method Not Allowed"
                : code == 413 ? "Payload Too Large" : code == 429 ? "Too Many Requests"
                : "Bad Request";
        String head = "HTTP/1.1 " + code + " " + status + "\r\n"
                + "Content-Type: " + type + "\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Cache-Control: no-store\r\n"
                + "X-Content-Type-Options: nosniff\r\n"
                + "X-Frame-Options: DENY\r\n"
                + "Referrer-Policy: no-referrer\r\n"
                + "Content-Security-Policy: default-src 'self'; "
                + "script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; "
                + "img-src 'self' data:; connect-src 'self'\r\n"
                + "Connection: close\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.UTF_8));
        out.write(bytes);
    }

    /** First LAN IPv4 address, for showing the control URL on the TV. */
    public static String localIp() {
        try {
            for (NetworkInterface ni : Collections.list(
                    NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InetAddress addr : Collections.list(ni.getInetAddresses())) {
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()
                            && addr.isSiteLocalAddress())
                        return addr.getHostAddress();
                }
            }
        } catch (Exception ignore) {}
        return "";
    }
}
