package com.mytvhome;

import android.app.ActivityManager;
import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Assistant {
    public interface Listener { void onCommand(String q, String reply); }

    public static volatile Listener listener;
    public static volatile String weather = "I don't have the weather yet.";

    private static String norm(String s) {
        return s.toLowerCase(Locale.ENGLISH).replaceAll("[^a-z0-9]", "");
    }

    private static String after(String q, String... prefixes) {
        for (String p : prefixes) if (q.startsWith(p)) return q.substring(p.length()).trim();
        return null;
    }

    public static String handle(Context ctx, String raw) {
        String q = raw.toLowerCase(Locale.ENGLISH).trim()
                .replaceAll("^(hey |ok |okay )?jarvis[ ,]*", "")
                .replaceAll("[?.!]+$", "").replaceAll(" please$", "").trim();
        if (q.isEmpty()) return "Try: open Netflix, play a song, or go home.";
        if (q.equals("home") || q.equals("go home") || q.equals("close") || q.equals("go back")) {
            goHome(ctx);
            return "Going home.";
        }
        String a;
        if ((a = after(q, "close ", "stop ", "exit ", "quit ", "kill ")) != null) return close(ctx, a);
        if ((a = after(q, "open ", "launch ", "start ", "run ")) != null) return open(ctx, a);
        if ((a = after(q, "install ", "download ")) != null) return store(ctx, a, "Searching the Play Store for " + a + ".");
        if ((a = after(q, "play ", "listen to ", "sing ")) != null)
            return youtube(ctx, a.replaceAll(" on youtube$", ""));
        if ((a = after(q, "watch ", "show me ", "show ", "find ", "search for ", "search ")) != null)
            return watch(ctx, a);
        if (q.contains("weather") || q.contains("temperature")) return weather;
        if (q.contains("time")) return "It's " + new SimpleDateFormat("h:mm a", Locale.ENGLISH).format(new Date()) + ".";
        if (q.contains("date") || q.contains("day"))
            return "Today is " + new SimpleDateFormat("EEEE, d MMMM", Locale.ENGLISH).format(new Date()) + ".";
        return "Sorry, I didn't understand: " + q;
    }

    private static ResolveInfo findApp(Context ctx, String name) {
        String n = norm(name);
        if (n.length() < 2) return null;
        PackageManager pm = ctx.getPackageManager();
        List<ResolveInfo> all = new ArrayList<>();
        all.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        all.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));
        for (ResolveInfo ri : all) {
            if (ri.activityInfo.packageName.equals(ctx.getPackageName())) continue;
            String ln = norm(ri.loadLabel(pm).toString());
            if (ln.length() >= 2 && (ln.contains(n) || n.contains(ln))) return ri;
        }
        return null;
    }

    private static boolean launch(Context ctx, String pkg) {
        Intent i = ctx.getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) return false;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(i);
        return true;
    }

    private static void goHome(Context ctx) {
        ctx.startActivity(new Intent(ctx, AvanHomeActivity.class).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    private static String open(Context ctx, String name) {
        ResolveInfo ri = findApp(ctx, name);
        if (ri != null && launch(ctx, ri.activityInfo.packageName))
            return "Opening " + ri.loadLabel(ctx.getPackageManager()) + ".";
        return store(ctx, name, "I couldn't find " + name + " on this TV. Searching the Play Store.");
    }

    private static String store(Context ctx, String name, String ok) {
        try {
            ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=" + Uri.encode(name)))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return ok;
        } catch (Exception e) {
            return "I couldn't open the Play Store.";
        }
    }

    private static String close(final Context ctx, String name) {
        ResolveInfo ri = findApp(ctx, name);
        if (ri == null) return "I couldn't find " + name + ".";
        final String pkg = ri.activityInfo.packageName;
        goHome(ctx);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() {
                ((ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE)).killBackgroundProcesses(pkg);
            }
        }, 800);
        return "Closing " + ri.loadLabel(ctx.getPackageManager()) + ".";
    }

    private static String youtube(Context ctx, String query) {
        try {
            ctx.startActivity(new Intent(Intent.ACTION_SEARCH).setPackage("com.google.android.youtube.tv")
                    .putExtra(SearchManager.QUERY, query).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return "Searching YouTube for " + query + ".";
        } catch (Exception e) {
            try {
                ctx.startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(query)))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return "Searching YouTube for " + query + ".";
            } catch (Exception e2) {
                return "YouTube isn't available on this TV.";
            }
        }
    }

    private static String watch(Context ctx, String arg) {
        int k = arg.lastIndexOf(" on ");
        if (k < 0) k = arg.lastIndexOf(" in ");
        String title = arg, app = null;
        if (k > 0) { title = arg.substring(0, k).trim(); app = arg.substring(k + 4).trim(); }
        title = title.replaceAll("^(the )?(movie|film|song) ", "");
        if (app == null) return youtube(ctx, title) + " Say 'watch " + title + " on Netflix' to use an OTT app.";
        ResolveInfo ri = findApp(ctx, app);
        if (ri == null) return store(ctx, app, "I couldn't find " + app + " on this TV. Searching the Play Store.");
        String pkg = ri.activityInfo.packageName;
        if (pkg.contains("netflix")) {
            try {
                ctx.startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.netflix.com/search?q=" + Uri.encode(title)))
                        .setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return "Searching Netflix for " + title + ".";
            } catch (Exception ignore) { }
        }
        launch(ctx, pkg);
        return "Opened " + ri.loadLabel(ctx.getPackageManager()) + ". Search for " + title + " there.";
    }
}
