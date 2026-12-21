package com.mytvhome;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

public class WebServer extends Thread {
    private final Context app;
    private final Handler main = new Handler(Looper.getMainLooper());

    public WebServer(Context c) {
        app = c.getApplicationContext();
        setDaemon(true);
    }

    @Override
    public void run() {
        try (ServerSocket ss = new ServerSocket()) {
            ss.setReuseAddress(true);
            ss.bind(new InetSocketAddress(8080));
            while (true) {
                Socket s = ss.accept();
                try { serve(s); } catch (Exception ignore) { }
                finally { try { s.close(); } catch (Exception ignore) { } }
            }
        } catch (Exception ignore) { }
    }

    private void serve(Socket s) throws Exception {
        s.setSoTimeout(4000);
        BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
        String line = r.readLine();
        if (line == null) return;
        String h;
        while ((h = r.readLine()) != null && !h.isEmpty()) { }
        String[] p = line.split(" ");
        String path = p.length > 1 ? p[1] : "/";
        String body, type = "text/html; charset=utf-8";
        if (path.startsWith("/cmd?q=")) {
            final String q = URLDecoder.decode(path.substring(7), "UTF-8");
            FutureTask<String> ft = new FutureTask<>(() -> {
                String reply = Assistant.handle(app, q);
                Assistant.Listener l = Assistant.listener;
                if (l != null) l.onCommand(q, reply);
                return reply;
            });
            main.post(ft);
            body = ft.get(5, TimeUnit.SECONDS);
            type = "text/plain; charset=utf-8";
        } else {
            body = PAGE;
        }
        byte[] b = body.getBytes("UTF-8");
        OutputStream o = s.getOutputStream();
        o.write(("HTTP/1.1 200 OK\r\nContent-Type: " + type + "\r\nContent-Length: " + b.length
                + "\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
        o.write(b);
        o.flush();
    }

    private static final String PAGE = """
<!doctype html><html><head><meta name=viewport content="width=device-width,initial-scale=1"><title>Jarvis</title>
<style>body{margin:0;background:#0b1020;color:#fff;font-family:sans-serif;text-align:center;padding:24px}
h1{font-weight:300}#mic{width:120px;height:120px;border-radius:50%;border:0;font-size:48px;background:radial-gradient(circle at 35% 35%,#fff,#29b6f6 40%,#0b3a6b);margin:20px}
input{width:80%;padding:14px;font-size:18px;border-radius:12px;border:0}
button.c{margin:6px;padding:10px 14px;border-radius:20px;border:1px solid #456;background:#16203a;color:#fff;font-size:15px}
#out{margin-top:20px;font-size:18px;color:#80d8ff;min-height:50px}</style></head><body>
<h1>Jarvis</h1><button id=mic>🎤</button><div><input id=q placeholder="Type, or use your keyboard mic"></div>
<div id=chips></div><div id=out></div>
<script>
function send(t){t=t.trim();if(!t)return;out.textContent='...';fetch('/cmd?q='+encodeURIComponent(t)).then(r=>r.text()).then(x=>out.textContent=x).catch(()=>out.textContent='TV not reachable')}
q.addEventListener('keydown',e=>{if(e.key==='Enter'){send(q.value);q.value=''}});
['open netflix','open youtube','go home','weather','play arijit singh songs','watch RRR on netflix'].forEach(t=>{var b=document.createElement('button');b.className='c';b.textContent=t;b.onclick=()=>send(t);chips.appendChild(b)});
var SR=window.SpeechRecognition||window.webkitSpeechRecognition;
mic.onclick=()=>{if(!SR){out.textContent='Tap the text box and use your keyboard mic';return}var r=new SR();r.lang='en-IN';r.onresult=e=>{var t=e.results[0][0].transcript;q.value=t;send(t)};r.onerror=()=>out.textContent='Mic blocked here. Use the keyboard mic in the text box.';out.textContent='Listening...';r.start()};
</script></body></html>
""";
}
