package com.mytvhome;
/** REMOVED in v1.2 for security: this was an unauthenticated LAN web
 *  server (port 8080) that executed Jarvis commands for anyone on the
 *  Wi-Fi. It is now a no-op stub so uploading this file over the old
 *  one disables it. Phone/PC control uses ControlServer (PIN-paired). */
public class WebServer extends Thread {
    public WebServer(android.content.Context c) { setDaemon(true); }
    @Override public void run() { /* intentionally does nothing */ }
}
