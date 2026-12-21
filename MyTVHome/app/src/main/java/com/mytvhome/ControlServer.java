package com.mytvhome;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.security.SecureRandom;

/**
 * Companion control website server: phone/PC on the same Wi-Fi opens
 * http://<TV-IP>:8771/ and controls the launcher (side note, wallpaper,
 * lights/music, guest mode, Jarvis commands, memory, settings).
 *
 * Safety: LAN only — never port-forward this. If a TV key is set in
 * Settings, every /api/ call must send it (Authorization: Bearer <key>
 * or X-TV-Key). With no key set, anyone on the home Wi-Fi can control
 * the TV, so set a key. Big actions still go through the approval
 * gate: a control-website "lock the door" command is queued for a
 * phone yes like any other Jarvis command, never executed here.
 */
public class ControlServer {
    public static final int PORT = 8771;
    private static final SecureRandom RNG = new SecureRandom();
    public static final String PIN = String.format("%04d", RNG.nextInt(10000));
    private final Set<String> paired = Collections.synchronizedSet(new HashSet<>());
    private int pairFails; private long pairLockUntil;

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
        thread = new Thread(() -> {
            try {
                server = new ServerSocket(PORT);
                while (running) {
                    Socket client = server.accept();
                    new Thread(() -> handle(client)).start();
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
        try { if (server != null) server.close(); } catch (Exception ignore) {}
    }

    private void handle(Socket client) {
        try {
            client.setSoTimeout(8000);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(client.getInputStream(), "UTF-8"));
            String requestLine = in.readLine();
            if (requestLine == null) { client.close(); return; }
            String[] parts = requestLine.split(" ");
            String method = parts.length > 0 ? parts[0] : "GET";
            String path = parts.length > 1 ? parts[1] : "/";
            int q = path.indexOf('?');
            if (q >= 0) path = path.substring(0, q);

            int length = 0;
            String auth = "";
            String header;
            while ((header = in.readLine()) != null && !header.isEmpty()) {
                String lower = header.toLowerCase();
                if (lower.startsWith("content-length:"))
                    length = Integer.parseInt(header.substring(15).trim());
                else if (lower.startsWith("authorization:"))
                    auth = header.substring(14).trim();
                else if (lower.startsWith("x-tv-key:"))
                    auth = header.substring(9).trim();
            }
            StringBuilder body = new StringBuilder();
            for (int i = 0; i < length; i++) {
                int ch = in.read();
                if (ch < 0) break;
                body.append((char) ch);
            }

            OutputStream out = client.getOutputStream();
            if (method.equals("OPTIONS")) {
                respond(out, 204, "text/plain", "");
            } else if (path.equals("/") || path.equals("/index.html")
                    || path.equals("/control.html")) {
                respond(out, 200, "text/html; charset=utf-8", host.controlHtml());
            } else if (path.equals("/api/pair") && method.equals("POST")) {
                JSONObject json; try { json = new JSONObject(body.toString()); } catch (Exception e) { json = new JSONObject(); }
                if (System.currentTimeMillis() < pairLockUntil) {
                    respond(out, 429, "application/json", "{\"ok\":false,\"error\":\"wait\"}");
                } else if (PIN.equals(json.optString("pin"))) {
                    pairFails = 0;
                    String token = Long.toHexString(RNG.nextLong()) + Long.toHexString(RNG.nextLong());
                    paired.add(token);
                    respond(out, 200, "application/json", "{\"ok\":true,\"token\":\"" + token + "\"}");
                } else {
                    if (++pairFails >= 5) { pairLockUntil = System.currentTimeMillis() + 60000; pairFails = 0; }
                    respond(out, 401, "application/json", "{\"ok\":false,\"error\":\"wrong PIN\"}");
                }
            } else if (path.startsWith("/api/")) {
                if (!keyOk(auth)) {
                    respond(out, 401, "application/json",
                            "{\"ok\":false,\"error\":\"TV key required\"}");
                } else if (path.equals("/api/state")) {
                    respond(out, 200, "application/json", host.stateJson());
                } else if (method.equals("POST")) {
                    JSONObject json;
                    try { json = new JSONObject(body.toString()); }
                    catch (Exception e) { json = new JSONObject(); }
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
        String a = auth.startsWith("Bearer ") ? auth.substring(7) : auth;
        if (paired.contains(a)) return true;
        String key = host.requiredKey();
        return key != null && !key.isEmpty() && a.equals(key);
    }

    private void respond(OutputStream out, int code, String type, String body)
            throws Exception {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String head = "HTTP/1.1 " + code + " OK\r\n"
                + "Content-Type: " + type + "\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Access-Control-Allow-Origin: *\r\n"
                + "Access-Control-Allow-Headers: Content-Type, Authorization, X-TV-Key\r\n"
                + "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n"
                + "Cache-Control: no-store\r\nConnection: close\r\n\r\n";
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
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress())
                        return addr.getHostAddress();
                }
            }
        } catch (Exception ignore) {}
        return "";
    }
}
