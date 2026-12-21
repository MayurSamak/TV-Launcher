package com.mytvhome;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import android.speech.tts.TextToSpeech;
import org.json.JSONObject;
import java.net.InetAddress;
import java.net.NetworkInterface;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {

    private static final String NAME = "user";       // change to your name
    private static final String PLACE = "Sirsi";
    private static final String WEATHER_URL =
            "https://api.open-meteo.com/v1/forecast?latitude=14.62&longitude=74.84"
            + "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m"
            + "&timezone=Asia%2FKolkata";
    private static final String[] FAVOURITES = {
            "netflix", "prime", "hotstar", "zee5", "sony", "airtel", "youtube"
    };

    private OrbView orb;
    private TextView greeting, temp, cond, detail, assist;
    private TextToSpeech tts;
    private static WebServer server;
    private String hint = "";
    private final Runnable assistReset = new Runnable() {
        @Override public void run() { orb.setActive(false); assist.setText(hint); }
    };
    private LinearLayout favBox, pillRow;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() { updateGreeting(); handler.postDelayed(this, 60000); }
    };
    private final Runnable weatherTick = new Runnable() {
        @Override public void run() { fetchWeather(); handler.postDelayed(this, 15 * 60000); }
    };

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable glass(int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x55101828);
        g.setCornerRadius(dp(radiusDp));
        g.setStroke(dp(1), 0x33FFFFFF);
        return g;
    }

    private Drawable focusBg(Drawable normal, int radiusDp) {
        GradientDrawable f = new GradientDrawable();
        f.setColor(0x44FFFFFF);
        f.setCornerRadius(dp(radiusDp));
        f.setStroke(dp(3), Color.WHITE);
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, f);
        s.addState(new int[]{}, normal);
        return s;
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout frame = new FrameLayout(this);
        orb = new OrbView(this);
        frame.addView(orb, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(40), dp(24), dp(40), dp(20));

        // Top bar: date left, clock right
        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEE d MMM");
        date.setFormat24Hour("EEE d MMM");
        date.setTextSize(20);
        date.setTextColor(0xCCFFFFFF);
        topBar.addView(date, new LinearLayout.LayoutParams(0, -2, 1f));
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm a");
        clock.setFormat24Hour("h:mm a");
        clock.setTextSize(44);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clock.setTextColor(Color.WHITE);
        topBar.addView(clock);
        content.addView(topBar, new LinearLayout.LayoutParams(-1, -2));

        // Middle: left card, centre, right card
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.HORIZONTAL);

        favBox = new LinearLayout(this);
        favBox.setOrientation(LinearLayout.VERTICAL);
        favBox.setBackground(glass(18));
        favBox.setPadding(dp(14), dp(12), dp(14), dp(10));
        favBox.addView(text("FAVOURITES", 13, 0xAAFFFFFF));
        LinearLayout.LayoutParams lcp = new LinearLayout.LayoutParams(dp(250), -2);
        lcp.topMargin = dp(12);
        mid.addView(favBox, lcp);

        LinearLayout centre = new LinearLayout(this);
        centre.setOrientation(LinearLayout.VERTICAL);
        centre.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));
        greeting = text("", 40, Color.WHITE);
        greeting.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        greeting.setGravity(Gravity.CENTER_HORIZONTAL);
        greeting.setShadowLayer(12, 0, 2, 0x88000000);
        centre.addView(greeting, new LinearLayout.LayoutParams(-1, -2));
        cond = text("", 18, 0xCCFFFFFF);
        cond.setGravity(Gravity.CENTER_HORIZONTAL);
        cond.setPadding(0, dp(6), 0, dp(10));
        centre.addView(cond, new LinearLayout.LayoutParams(-1, -2));
        assist = text("", 17, 0xFF80D8FF);
        assist.setGravity(Gravity.CENTER_HORIZONTAL);
        assist.setPadding(0, 0, 0, dp(8));
        centre.addView(assist, new LinearLayout.LayoutParams(-1, -2));
        mid.addView(centre, new LinearLayout.LayoutParams(0, -1, 1f));

        LinearLayout wbox = new LinearLayout(this);
        wbox.setOrientation(LinearLayout.VERTICAL);
        wbox.setBackground(glass(18));
        wbox.setPadding(dp(18), dp(12), dp(18), dp(16));
        wbox.addView(text("WEATHER · " + PLACE.toUpperCase(Locale.ENGLISH), 13, 0xAAFFFFFF));
        temp = text("--°", 52, Color.WHITE);
        temp.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        wbox.addView(temp);
        detail = text("Loading...", 15, 0xCCFFFFFF);
        wbox.addView(detail);
        LinearLayout.LayoutParams rcp = new LinearLayout.LayoutParams(dp(250), -2);
        rcp.topMargin = dp(12);
        mid.addView(wbox, rcp);

        content.addView(mid, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Bottom pill bar
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, dp(6), 0, dp(6));
        pillRow = new LinearLayout(this);
        scroll.addView(pillRow);
        content.addView(scroll, new LinearLayout.LayoutParams(-1, -2));

        frame.addView(content, new FrameLayout.LayoutParams(-1, -1));

        hint = "Talk to Jarvis from your phone: http://" + localIp() + ":8080";
        assist.setText(hint);
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override public void onInit(int status) {
                if (status == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("en", "IN"));
            }
        });
        Assistant.listener = new Assistant.Listener() {
            @Override public void onCommand(String q, String reply) {
                assist.setText("You: " + q + "\nJarvis: " + reply);
                orb.setActive(true);
                handler.removeCallbacks(assistReset);
                handler.postDelayed(assistReset, 8000);
                if (tts != null) tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "reply");
            }
        };
        if (server == null) { server = new WebServer(this); server.start(); }
        setContentView(frame);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(tick);
        handler.removeCallbacks(weatherTick);
        handler.post(tick);
        handler.post(weatherTick);
        loadApps();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
        handler.removeCallbacks(weatherTick);
    }

    private String localIp() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces()))
                for (InetAddress a : Collections.list(ni.getInetAddresses()))
                    if (!a.isLoopbackAddress() && a instanceof java.net.Inet4Address) return a.getHostAddress();
        } catch (Exception ignore) { }
        return "TV-IP";
    }

    @Override
    protected void onDestroy() {
        Assistant.listener = null;
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    private void updateGreeting() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String g;
        if (h >= 21 || h < 5) g = "Good night";
        else if (h < 12) g = "Good morning";
        else if (h < 17) g = "Good afternoon";
        else g = "Good evening";
        greeting.setText(g + ", " + NAME);
        orb.setHour(h);
    }

    private void fetchWeather() {
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(WEATHER_URL).openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(8000);
                    BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();
                    JSONObject cur = new JSONObject(sb.toString()).getJSONObject("current");
                    final int t = (int) Math.round(cur.getDouble("temperature_2m"));
                    final int hum = cur.getInt("relative_humidity_2m");
                    final int code = cur.getInt("weather_code");
                    final int wind = (int) Math.round(cur.getDouble("wind_speed_10m"));
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            String d = describe(code);
                            temp.setText(t + "°C");
                            detail.setText(d + "\nHumidity " + hum + "%\nWind " + wind + " km/h");
                            cond.setText(PLACE + " · " + d + " · " + t + "°C");
                            Assistant.weather = PLACE + ": " + d + ", " + t + " degrees, humidity " + hum + " percent.";
                            orb.setRain((code >= 51 && code <= 67) || (code >= 80 && code <= 82) || code >= 95);
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() { detail.setText("No internet"); }
                    });
                }
            }
        }).start();
    }

    private String describe(int c) {
        if (c == 0) return "Clear sky";
        if (c <= 3) return "Partly cloudy";
        if (c == 45 || c == 48) return "Fog";
        if (c >= 51 && c <= 57) return "Drizzle";
        if (c >= 61 && c <= 67) return "Rain";
        if (c >= 71 && c <= 77) return "Snow";
        if (c >= 80 && c <= 82) return "Showers";
        if (c >= 95) return "Thunderstorm";
        return "Cloudy";
    }

    private int rank(String label, String pkg) {
        String s = (label + " " + pkg).toLowerCase(Locale.ENGLISH);
        for (int i = 0; i < FAVOURITES.length; i++) if (s.contains(FAVOURITES[i])) return i;
        return FAVOURITES.length;
    }

    private void loadApps() {
        final PackageManager pm = getPackageManager();
        List<ResolveInfo> all = new ArrayList<>();
        all.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        all.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));
        Set<String> seen = new HashSet<>();
        List<ResolveInfo> apps = new ArrayList<>();
        for (ResolveInfo ri : all) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
            apps.add(ri);
        }
        Collections.sort(apps, new Comparator<ResolveInfo>() {
            @Override public int compare(ResolveInfo a, ResolveInfo c) {
                int ra = rank(a.loadLabel(pm).toString(), a.activityInfo.packageName);
                int rc = rank(c.loadLabel(pm).toString(), c.activityInfo.packageName);
                if (ra != rc) return ra - rc;
                return a.loadLabel(pm).toString().compareToIgnoreCase(c.loadLabel(pm).toString());
            }
        });

        while (favBox.getChildCount() > 1) favBox.removeViewAt(1);
        pillRow.removeAllViews();
        int favCount = 0;
        for (ResolveInfo ri : apps) {
            boolean fav = rank(ri.loadLabel(pm).toString(), ri.activityInfo.packageName) < FAVOURITES.length;
            if (fav && favCount < 5) { favBox.addView(makeRow(pm, ri)); favCount++; }
            else pillRow.addView(makePill(pm, ri));
        }
        if (favBox.getChildCount() > 1) favBox.getChildAt(1).requestFocus();
        else if (pillRow.getChildCount() > 0) pillRow.getChildAt(0).requestFocus();
    }

    private void wire(View v, final PackageManager pm, final ResolveInfo ri, final float zoom) {
        v.setFocusable(true);
        v.setClickable(true);
        v.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View x, boolean f) {
                float s = f ? zoom : 1f;
                x.animate().scaleX(s).scaleY(s).setDuration(150).start();
            }
        });
        v.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) {
                Intent i = pm.getLaunchIntentForPackage(ri.activityInfo.packageName);
                if (i != null) startActivity(i);
            }
        });
    }

    private View makeRow(PackageManager pm, ResolveInfo ri) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(6), dp(8), dp(6));
        row.setBackground(focusBg(new ColorDrawable(Color.TRANSPARENT), 12));
        ImageView img = new ImageView(this);
        img.setImageDrawable(ri.loadIcon(pm));
        row.addView(img, new LinearLayout.LayoutParams(dp(36), dp(36)));
        TextView n = text(ri.loadLabel(pm).toString(), 17, Color.WHITE);
        n.setSingleLine(true);
        n.setEllipsize(TextUtils.TruncateAt.END);
        n.setPadding(dp(12), 0, 0, 0);
        row.addView(n);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(6);
        row.setLayoutParams(lp);
        wire(row, pm, ri, 1.04f);
        return row;
    }

    private View makePill(PackageManager pm, ResolveInfo ri) {
        LinearLayout pill = new LinearLayout(this);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(14), dp(8), dp(18), dp(8));
        pill.setBackground(focusBg(glass(22), 22));
        ImageView img = new ImageView(this);
        img.setImageDrawable(ri.loadIcon(pm));
        pill.addView(img, new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView n = text(ri.loadLabel(pm).toString(), 15, Color.WHITE);
        n.setSingleLine(true);
        n.setPadding(dp(10), 0, 0, 0);
        pill.addView(n);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(5), 0, dp(5), 0);
        pill.setLayoutParams(lp);
        wire(pill, pm, ri, 1.08f);
        return pill;
    }
}
