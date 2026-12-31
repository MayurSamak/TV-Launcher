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
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Companion control website: phone/PC on the same Wi-Fi opens
 * http://<TV-IP>:8771/ (inbound LAN page served BY the TV).
 *
 * Security (v1.5 audit + v1.6 auto-reset, highest priority):
 * - Disconnect (phone button or TV button) invalidates ALL session
 *   tokens and rotates the PIN: the next device must pair with the
 *   fresh PIN shown on the TV. Lockout counters are NOT reset, so
 *   disconnect cannot be used to escape anti-grinding lockouts.
 * - Sessions are bound to the paired device IP (a stolen token is
 *   useless from another device), pairing is atomic (one PIN can
 *   never pair two devices at once), duplicate sensitive headers
 *   are refused (request-smuggling defence).
 * - Private/LAN clients only; Host header must be a private IP or
 *   localhost (DNS-rebinding defence), Origin must match Host,
 *   cross-site fetch metadata refused, JSON content-type required.
 * - 6-digit one-time pairing PIN: expires after 10 minutes, is NOT
 *   inside the QR code (scan opens page, human types PIN from TV),
 *   regenerated after every successful pair.
 * - Per-IP lockout (5 wrong = 5 min) AND global pairing lockout
 *   (15 wrong from anywhere = 10 min), so rotating IPs cannot grind.
 * - 256-bit session tokens, stored only as SHA-256 hashes, expiring
 *   after 4 hours, max 4 sessions. The home-server TV key is NOT a
 *   web credential any more (no credential reuse across systems).
 * - Bounded everything: 8 worker threads, 32 queued, 4 concurrent
 *   connections per IP, 600 requests/min/IP, 16 KB headers, 32 KB
 *   body, exact Content-Length, no chunked encoding, GET/POST only,
 *   exact path whitelist, security response headers, no CORS.
 * - Never port-forward this port. It is plain HTTP on the home LAN
 *   because a TV cannot present a publicly trusted TLS certificate
 *   for a LAN IP; PIN + expiring token is the protection, and
 *   outbound app traffic (weather/home server) is HTTPS-only.
 */
public class ControlServer {
    public static final int PORT = 8771;
    private static final SecureRandom RNG = new SecureRandom();
    private static final long SESSION_MS = 4L * 60 * 60 * 1000;
    private static final long PIN_MS = 10L * 60 * 1000;
    private static final int MAX_BODY = 32 * 1024;
    private static final int MAX_HEADER = 16 * 1024;
    private static final Set<String> PATHS = new HashSet<>();
    static {
        Collections.addAll(PATHS, "/", "/index.html", "/control.html",
                "/api/pair", "/api/state", "/api/note", "/api/note/clear",
                "/api/command", "/api/wallpaper/next", "/api/guest",
                "/api/lights", "/api/music", "/api/screen", "/api/memory/add",
                "/api/memory/delete", "/api/settings", "/api/remote",
                "/api/text", "/api/mouse", "/api/assistant", "/api/theme",
                "/api/app", "/api/disconnect");
    }

    /** Current one-time pairing PIN (shown on TV, never in QR). */
    public static volatile String PIN = newPin();
    private static volatile long pinExpiresAt = System.currentTimeMillis() + PIN_MS;

    private static String newPin() {
        return String.format("%06d", RNG.nextInt(1_000_000));
    }
    /** Rotate PIN now (New PIN button); returns the fresh PIN. */
    public static synchronized String rotatePin() {
        String fresh;
        do { fresh = newPin(); } while (fresh.equals(PIN));
        PIN = fresh;
        pinExpiresAt = System.currentTimeMillis() + PIN_MS;
        return PIN;
    }
    public static String newPinPublic() { return rotatePin(); }
    /** Call before showing the Remote screen: expired PIN is replaced. */
    public static synchronized String ensureFreshPin() {
        if (System.currentTimeMillis() > pinExpiresAt) rotatePin();
        return PIN;
    }
    /** When the displayed PIN stops working (v2.1: the Remote screen
     *  refreshes itself before this, never shows a dead PIN). */
    public static long pinExpiresAt() { return pinExpiresAt; }

    private static final class Session {
        final long expiresAt; final String ip;
        Session(long expiresAt, String ip) { this.expiresAt = expiresAt; this.ip = ip; }
    }
    private final Map<String, Session> sessions = new HashMap<>(); // sha256(token) -> session
    private final Map<String, int[]> fails = new HashMap<>();   // ip -> {count}
    private final Map<String, Long> lockUntil = new HashMap<>();
    private int globalFails;
    private long globalLockUntil;
    private final ConcurrentHashMap<String, AtomicInteger> concurrent =
            new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, long[]> rate =
            new ConcurrentHashMap<>(); // ip -> {windowStart, count}

    public interface Host {
        String stateJson();
        boolean apply(String path, JSONObject body);
        String controlHtml();
        /** A device disconnected: sessions cleared, PIN rotated.
         *  Refresh the QR/PIN screen if it is showing. */
        void onRemoteReset();
    }

    /** Live paired-device count (expired sessions pruned). */
    public int sessionCount() {
        long now = System.currentTimeMillis();
        synchronized (sessions) {
            sessions.entrySet().removeIf(e -> e.getValue().expiresAt < now);
            return sessions.size();
        }
    }

    /**
     * Auto-reset: kill every session token and rotate the PIN, so
     * the next connection is a brand-new session with a new PIN.
     * Synchronized with pair() so a pairing in flight cannot slip a
     * fresh token in after the reset. Lockouts deliberately kept.
     */
    public synchronized String disconnectAllFromTv() {
        synchronized (sessions) { sessions.clear(); }
        return rotatePin();
    }

    private final Host host;
    private volatile boolean running;
    private ServerSocket server;
    private ThreadPoolExecutor pool;

    public ControlServer(Host host) { this.host = host; }

    public void start() {
        if (running) return;
        running = true;
        rotatePin(); // fresh PIN every launcher start
        pool = new ThreadPoolExecutor(4, 8, 30, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(32),
                r -> { Thread t = new Thread(r); t.setDaemon(true); return t; },
                (r, e) -> { /* queue full: drop, never grow unbounded */ });
        Thread thread = new Thread(() -> {
            try {
                server = new ServerSocket(PORT);
                while (running) {
                    Socket client = server.accept();
                    try { pool.execute(() -> handle(client)); }
                    catch (Exception e) {
                        try { client.close(); } catch (Exception ignore) {}
                    }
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
        if (pool != null) pool.shutdownNow();
        try { if (server != null) server.close(); } catch (Exception ignore) {}
    }

    private static boolean isPrivate(InetAddress a) {
        return a != null && (a.isLoopbackAddress() || a.isSiteLocalAddress()
                || a.isLinkLocalAddress());
    }

    /** Host header must name this TV by private IP/localhost:8771. */
    private static boolean hostOk(String host) {
        if (host == null || host.isEmpty() || host.length() > 64) return false;
        String h = host.trim().toLowerCase();
        int colon = h.lastIndexOf(':');
        if (colon >= 0) {
            if (!h.substring(colon + 1).equals(String.valueOf(PORT))) return false;
            h = h.substring(0, colon);
        }
        if (h.equals("localhost") || h.equals("127.0.0.1")) return true;
        if (!h.matches("\\d{1,3}(\\.\\d{1,3}){3}")) return false;
        try { return isPrivate(InetAddress.getByName(h)); }
        catch (Exception e) { return false; }
    }

    private boolean rateOk(String ip) {
        long now = System.currentTimeMillis();
        long[] w = rate.computeIfAbsent(ip, k -> new long[]{now, 0});
        synchronized (w) {
            if (now - w[0] > 60000) { w[0] = now; w[1] = 0; }
            return ++w[1] <= 600;
        }
    }

    private void handle(Socket client) {
        String ip = "";
        AtomicInteger conc = null;
        try {
            if (!isPrivate(client.getInetAddress())) { client.close(); return; }
            ip = client.getInetAddress().getHostAddress();
            conc = concurrent.computeIfAbsent(ip, k -> new AtomicInteger());
            if (conc.incrementAndGet() > 4 || !rateOk(ip)) {
                client.close(); return;
            }
            client.setSoTimeout(8000);
            BufferedInputStream in = new BufferedInputStream(client.getInputStream());
            String head = readUntil(in, "\r\n\r\n", MAX_HEADER);
            if (head == null) { client.close(); return; }
            String[] lines = head.split("\r\n");
            String[] parts = lines[0].split(" ");
            if (parts.length != 3
                    || !(parts[2].equals("HTTP/1.1") || parts[2].equals("HTTP/1.0"))
                    || !(parts[0].equals("GET") || parts[0].equals("POST"))) {
                client.close(); return;
            }
            String method = parts[0];
            String path = parts[1];
            int q = path.indexOf('?');
            if (q >= 0) path = path.substring(0, q);
            OutputStream out = client.getOutputStream();
            if (!PATHS.contains(path)) {
                respond(out, 404, "text/plain", "not found");
                client.close(); return;
            }
            int length = 0; boolean seenLength = false;
            Set<String> seenHeaders = new HashSet<>();
            String auth = "", hostHeader = null, origin = null, ctype = "", fetchSite = "";
            for (int i = 1; i < lines.length; i++) {
                int c = lines[i].indexOf(':');
                if (c <= 0) { client.close(); return; }
                String name = lines[i].substring(0, c).trim().toLowerCase();
                String value = lines[i].substring(c + 1).trim();
                // Duplicate sensitive headers = smuggling attempt.
                if ((name.equals("host") || name.equals("origin")
                        || name.equals("authorization")
                        || name.equals("content-type")
                        || name.equals("sec-fetch-site"))
                        && !seenHeaders.add(name)) {
                    client.close(); return;
                }
                switch (name) {
                    case "content-length":
                        if (seenLength) { client.close(); return; }
                        seenLength = true;
                        try { length = Integer.parseInt(value); }
                        catch (Exception e) { length = -1; }
                        break;
                    case "transfer-encoding": client.close(); return;
                    case "authorization": auth = value; break;
                    case "host": hostHeader = value; break;
                    case "origin": origin = value; break;
                    case "content-type": ctype = value.toLowerCase(); break;
                    case "sec-fetch-site": fetchSite = value.toLowerCase(); break;
                    default: break;
                }
            }
            if (!hostOk(hostHeader)
                    || (origin != null && !origin.equals("http://" + hostHeader))
                    || fetchSite.equals("cross-site")) {
                respond(out, 403, "text/plain", "forbidden");
                client.close(); return;
            }
            if (length < 0 || length > MAX_BODY
                    || (method.equals("POST")
                        && !ctype.startsWith("application/json"))) {
                respond(out, 413, "application/json", "{\"ok\":false}");
                client.close(); return;
            }
            byte[] bodyBytes = readN(in, length);
            if (bodyBytes.length != length) { client.close(); return; }
            String body = new String(bodyBytes, StandardCharsets.UTF_8);

            if (path.equals("/") || path.equals("/index.html")
                    || path.equals("/control.html")) {
                if (!method.equals("GET")) respond(out, 405, "text/plain", "method");
                else respond(out, 200, "text/html; charset=utf-8", host.controlHtml());
            } else if (path.equals("/api/pair") && method.equals("POST")) {
                pair(out, ip, body);
            } else if (path.startsWith("/api/")) {
                if (!keyOk(auth, ip)) {
                    respond(out, 401, "application/json",
                            "{\"ok\":false,\"error\":\"pair first\"}");
                } else if (path.equals("/api/disconnect")
                        && method.equals("POST")) {
                    // Auto-reset: this token (and every other session)
                    // dies now, PIN rotates, TV shows the fresh PIN.
                    disconnectAllFromTv();
                    respond(out, 200, "application/json",
                            "{\"ok\":true,\"reset\":true}");
                    try { host.onRemoteReset(); } catch (Exception ignore) {}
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
        } finally {
            if (conc != null) conc.decrementAndGet();
        }
    }

    // Synchronized: PIN check + rotation + session creation are one
    // atomic step, so the same PIN can never pair two devices, and
    // disconnect-reset cannot race a pairing.
    private synchronized void pair(OutputStream out, String ip, String body) throws Exception {
        long now = System.currentTimeMillis();
        synchronized (fails) {
            if (now < lockUntil.getOrDefault(ip, 0L) || now < globalLockUntil) {
                respond(out, 429, "application/json",
                        "{\"ok\":false,\"error\":\"wait\"}");
                return;
            }
        }
        JSONObject json;
        try { json = new JSONObject(body); }
        catch (Exception e) { json = new JSONObject(); }
        String given = json.optString("pin", "");
        boolean ok = given.matches("\\d{6}")
                && now <= pinExpiresAt
                && constantTimeEquals(PIN, given);
        if (ok) {
            synchronized (fails) {
                fails.remove(ip); lockUntil.remove(ip);
                globalFails = 0;
            }
            rotatePin(); // one-time: old PIN now useless
            byte[] raw = new byte[32];
            RNG.nextBytes(raw);
            StringBuilder sb = new StringBuilder();
            for (byte b : raw) sb.append(String.format("%02x", b));
            String token = sb.toString();
            synchronized (sessions) {
                sessions.entrySet().removeIf(e -> e.getValue().expiresAt < now);
                while (sessions.size() >= 4) {
                    String oldest = null; long best = Long.MAX_VALUE;
                    for (Map.Entry<String, Session> e : sessions.entrySet())
                        if (e.getValue().expiresAt < best) {
                            best = e.getValue().expiresAt; oldest = e.getKey();
                        }
                    if (oldest == null) break;
                    sessions.remove(oldest);
                }
                sessions.put(sha256(token), new Session(now + SESSION_MS, ip));
            }
            respond(out, 200, "application/json",
                    "{\"ok\":true,\"token\":\"" + token + "\"}");
        } else {
            synchronized (fails) {
                if (fails.size() > 256) { fails.clear(); lockUntil.clear(); }
                int[] f = fails.getOrDefault(ip, new int[]{0});
                if (++f[0] >= 5) {
                    lockUntil.put(ip, now + 5 * 60000L);
                    f[0] = 0;
                }
                fails.put(ip, f);
                if (++globalFails >= 15) {
                    globalLockUntil = now + 10 * 60000L;
                    globalFails = 0;
                    rotatePin(); // grinding anywhere kills the PIN
                }
            }
            respond(out, 401, "application/json",
                    "{\"ok\":false,\"error\":\"wrong PIN\"}");
        }
    }

    private boolean keyOk(String auth, String ip) {
        String a = auth.startsWith("Bearer ") ? auth.substring(7).trim() : "";
        if (!a.matches("[0-9a-f]{64}")) return false;
        long now = System.currentTimeMillis();
        String hash = sha256(a);
        synchronized (sessions) {
            Session s = sessions.get(hash);
            // Token is bound to the paired device IP: a copied token
            // does not work from any other phone/PC on the Wi-Fi.
            if (s != null && s.expiresAt > now && s.ip.equals(ip)) return true;
            if (s != null && s.expiresAt <= now) sessions.remove(hash);
        }
        return false;
    }

    private static String sha256(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256")
                    .digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return ""; }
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
        if (got != n) return new byte[0];
        return out;
    }

    private void respond(OutputStream out, int code, String type, String body)
            throws Exception {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String status = code == 200 ? "OK" : code == 401 ? "Unauthorized"
                : code == 403 ? "Forbidden" : code == 404 ? "Not Found"
                : code == 405 ? "Method Not Allowed"
                : code == 413 ? "Payload Too Large" : code == 429 ? "Too Many Requests"
                : "Bad Request";
        String head = "HTTP/1.1 " + code + " " + status + "\r\n"
                + "Content-Type: " + type + "\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Cache-Control: no-store\r\n"
                + "X-Content-Type-Options: nosniff\r\n"
                + "X-Frame-Options: DENY\r\n"
                + "Referrer-Policy: no-referrer\r\n"
                + "Cross-Origin-Opener-Policy: same-origin\r\n"
                + "Cross-Origin-Resource-Policy: same-origin\r\n"
                + "Permissions-Policy: camera=(), microphone=(), geolocation=()\r\n"
                + "Content-Security-Policy: default-src 'none'; "
                + "script-src 'unsafe-inline'; style-src 'unsafe-inline'; "
                + "img-src data:; connect-src 'self'; base-uri 'none'; "
                + "form-action 'none'; frame-ancestors 'none'\r\n"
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
