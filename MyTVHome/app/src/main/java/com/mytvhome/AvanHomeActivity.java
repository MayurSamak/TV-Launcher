package com.mytvhome;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.role.RoleManager;
import android.database.Cursor;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemClock;
import android.provider.CalendarContract;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.VideoView;

import com.mytvhome.wallpaper.WallpaperCarousel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Avan-TV-style home screen for MyTVHome.
 * Built here: colour-burst opening, weather-loop background (canvas loop,
 * or real MP4 from /sdcard/MyTVHome/weather/<condition>.mp4 when present),
 * who's-home greeting, guest mode + PIN, Lights/Music/Cricket/News screens
 * (sample data until a home server is configured), Ask Jarvis panel,
 * D-pad focus everywhere, settings.
 * Planned (needs home server, see SERVER-CONTRACT.md): real Hue/Home
 * Assistant control, presence from phones, live cricket/news feeds.
 * Assistant: English/Hindi/Hinglish voice or text with one shared
 * memory, editable memory screen, morning brief, day panel, 30-minute
 * house checks (silent unless it matters), approval gate for big
 * actions (phone yes), gesture placeholder, self-build queue.
 * Side note on Home, set from the companion control website
 * (assets/control.html, served by ControlServer on the LAN) or the
 * home server. Safety: no house keys on the TV — only a revocable TV
 * key for the server; locks/alarm/spending/sending never run from TV.
 */
public class AvanHomeActivity extends Activity {
    private HomeStore store;
    private AssistantStore assistant;
    private ControlServer controlServer;
    private LinearLayout sideNotePanel;
    private boolean memoryZoom;
    private WeatherLoopView weatherBg;
    private VideoView videoBg;
    private ColourBurstView burst;
    private WallpaperCarousel wallpaper;
    private TextView greeting, weatherLine, statusLine, whoLine, dateLine;
    private LinearLayout panel, navRow, homeLayout, todayPanel, homeNowPanel, suggestCol;
    private LinearLayout utilityBar; // 5 neutral circular icons, top-right (no theme)
    private View themeFx; // theme light overlay: HOME ONLY (MAYUR 2026-12-21)
    private LinearLayout appsDock, appsDockRow;
    private LinearLayout topRowView, dockRowView; // hidden in a section (v2.2 full section only) // bottom brand apps: separate tiles, NO combined dock/tab background (MAYUR 2026-12-21)
    private final java.util.List<Button> navButtons = new ArrayList<>();
    private final java.util.List<String> navNames = new ArrayList<>();
    private Theme theme = Theme.ALL[0];
    private View overlayDim;
    private View remoteCursor; // touchpad-mouse cursor from control website
    private float cursorX = -1, cursorY = -1;
    private static boolean skipBurstOnce;
    private static final java.util.Map<String,Boolean> lightState = new java.util.HashMap<>();
    // Jarvis identity is fixed: blue orb, NO border/frame around the
    // Jarvis section in any theme (MAYUR, 2026-12-20).
    private static final int JARVIS_BLUE = 0xFF5FD4FF;
    private static final int JARVIS_BLUE_DEEP = 0xFF0B6FA8;
    private boolean onHome() { return "Home".equals(screen); }
    /** Theme light overlay applies to HOME only — Settings and every
     *  inner screen stay neutral default (MAYUR 2026-12-21). */
    private int accent() { return onHome() ? theme.accent : 0xFFFFFFFF; }
    private static int withAlpha(int argb, int a) {
        return (argb & 0x00FFFFFF) | (a << 24);
    }
    /** Colour grading ONLY on the SELECTED bottom option
     *  (MAYUR 2026-12-21): lightened accent -> accent -> accent2
     *  of the selected theme, left to right, on the selected
     *  Home/Jarvis pill, the TODAY / HOME NOW / LIVE SIDE NOTE
     *  title underlines, and Set-as-default-launcher. Panel
     *  bodies/icons stay neutral dark glass / white. */
    private int[] themeGrading(int alpha) {
        // Per-theme grading (MAYUR 2026-12-23): each theme's own
        // 3-stop gradient on selected dock pill + Set-as-default.
        // Gradient Pink-Orange = his approved uploaded grading.
        // Panels stay dark glass, no wash over wallpaper.
        return new int[]{withAlpha(theme.grade1, alpha),
                withAlpha(theme.grade2, alpha),
                withAlpha(theme.grade3, alpha)};
    }
    private int ink() { return onHome() && theme.light ? 0xFF14202A : Color.WHITE; }
    private ScrollView scrollPanel;
    private volatile boolean guest;
    private int pinTries;
    private long pinLockUntil;
    private String shownRemotePin; // PIN currently on Remote/Checks screen (v2.1)
    private boolean guestNeedsPin; // guest was wanted but no PIN set (v2.1)
    private volatile String screen = "Home";
    private int showGen; // stale focus posts must never yank focus back (v1.7)
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String tempText = "--°C", condText = "Loading weather…";
    private OrbView orb;
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean ttsReady, listening;
    // Assistant wake/sleep (MAYUR 2026-12-21): auto-asks on launcher
    // open, sleeps on no-reply / "sleep" / "don't want" / "off",
    // wakes on "Jarvis", hold-OK, orb tap, or the control website.
    private boolean assistantAwake = false; // OFF until hold-OK / website (MAYUR 2026-12-23)
    private boolean greetingListen;   // listening for the auto-greet reply
    private boolean pendingWake;      // hold-OK waiting on mic permission
    private int voiceRetries;         // one automatic re-listen on no-match
    private long listenStartedAt;
    private boolean wakeListen;       // asleep: listening only for "Jarvis"
    private static boolean greetedThisProcess;
    private long okDownAt; private boolean okLongFired;
    private final Runnable okLongPress = () -> {
        okLongFired = true; wakeAssistant(true);
    };
    private final java.util.List<View> appTiles = new ArrayList<>();
    private final java.util.List<View> utilityButtons = new ArrayList<>();
    private static final int REQ_MIC = 42;
    private static final int REQ_CALENDAR = 43;
    private static final int REQ_HOME_ROLE = 44;
    private String weatherDetail = "Open-Meteo \u00B7 Sirsi";
    private boolean weatherReal; // true once Open-Meteo (or its cache) loaded
    private final Runnable weatherRefresh = new Runnable() {
        @Override public void run() {
            fetchWeather();
            handler.postDelayed(this, 30L * 60 * 1000); // refresh 30 min
        }
    };

    // AUTO-FIT (MAYUR 2026-12-23): approved design canvas is
    // ~1600x900dp. On a density-2 TV (960x540dp) the old fixed dp
    // sizes overflowed = half-cut panels. uiScale shrinks/grows
    // EVERY dp + text
    // size to the real TV (720p Nokia, 1080p, 4K, any inch size) so
    // Today / Live note / Home Now / Jarvis chips never clip.
    private float uiScale = 1f;
    private boolean lowEnd;
    private View splashView;
    private int wallpaperThumbGen;
    private final java.util.concurrent.ExecutorService thumbExec =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private final java.util.List<View> chipButtons = new ArrayList<>();
    private final java.util.List<View> homeExtraButtons = new ArrayList<>(); // Today/HomeNow buttons, D-pad reachable (v2.0)
    private Button defaultLauncherBtn; // Home Now Set-default (v2.2 spatial D-pad path)
    private Button allowCalendarBtn;
    private final java.util.Map<Button, DockIconDrawable> optionIcons = new java.util.WeakHashMap<>();
    private java.util.Map<String,String> appCache; // label->package, built once
    private void computeUiScale() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float wDp = dm.widthPixels / dm.density, hDp = dm.heightPixels / dm.density;
        uiScale = Math.max(0.45f, Math.min(1.1f, Math.min(wDp / 1600f, hDp / 900f)));
        long ram = 0;
        try { ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            ((ActivityManager) getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
            ram = mi.totalMem; } catch (Exception ignore) {}
        lowEnd = dm.widthPixels <= 1280 || (ram > 0 && ram <= 2200L * 1024 * 1024);
    }
    private int dp(int v) { return Math.max(1, (int) (v * uiScale
            * getResources().getDisplayMetrics().density + 0.5f)); }
    private void ts(TextView t, float sp) {
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sp * uiScale); }

    /** Production glass box — SAME neutral dark glass in every theme
     *  (near-black translucent, white hairline, soft top highlight).
     *  Theme shows only as a whisper of accent on the edge + shape;
     *  never a colour wash over the box or wallpaper. Glass/Frost
     *  themes get paler, clearer frosted fill. LayerDrawable:
     *  accent glow halo (outer, faint) + neutral fill + top light. */
    private Drawable glass(int r) {
        // PERF (2026-12-23): ONE gradient drawable (was 3 stacked
        // layers = 3x overdraw per panel on low-end GPU). Same look:
        // neutral dark glass, white hairline, no colour wash.
        boolean themed = onHome();
        int rad = themed ? Math.min(r + 4, Math.min(theme.radius, 24)) : Math.min(r + 4, 20);
        boolean frost = themed && theme.effect == Theme.FROST && !theme.light;
        int[] fill = themed && theme.light
                ? new int[]{0x73F4F6F8, 0x66E9EDF1}
                : frost ? new int[]{0x2A141C26, 0x1F0C0F16}
                        : new int[]{0x6610131A, 0x590B0E14}; // 35-40% tint: wallpaper shows through
        GradientDrawable body = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, fill);
        body.setCornerRadius(dp(rad));
        body.setStroke(Math.max(1, dp(1)), themed && theme.light ? 0x2E000000
                : frost ? 0x47FFFFFF : 0x30FFFFFF);
        return body;
    }
    /** Section panel like MAYUR reference photos (v1.7): solid dark
     *  rounded panel, home screen not seen behind it. */
    private Drawable sectionPanelBg() {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF191B21, 0xFF12141A});
        g.setCornerRadius(dp(28));
        g.setStroke(Math.max(1, dp(1)), 0x33FFFFFF);
        return g;
    }
    /** GLOSSY GLASS section options (v2.0, MAYUR reference photo:
     *  Inputs dropdown). ONLY options inside sections — home
     *  screen, layout and section panel unchanged. Dark grey
     *  translucent glass, top shine band, subtle light border,
     *  white text/icons. Focused = white glossy row, black
     *  text/icon, theme-colour edge only, like HDMI 1 in photo. */
    private Drawable glossyGlass(int r, int top, int bottom) {
        GradientDrawable base = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, bottom});
        base.setCornerRadius(dp(r));
        base.setStroke(Math.max(1, dp(1)), 0x59FFFFFF);
        GradientDrawable sheen = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x33FFFFFF, 0x0DFFFFFF, 0x00000000, 0x14000000});
        sheen.setCornerRadius(dp(r));
        return new android.graphics.drawable.LayerDrawable(
                new Drawable[]{base, sheen});
    }
    private Drawable whiteGlossyFocus(int r, int edge) {
        GradientDrawable base = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFFFFFFFF, 0xFFE9EBF0});
        base.setCornerRadius(dp(r));
        base.setStroke(dp(2), edge); // theme colour edge only
        GradientDrawable sheen = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x66FFFFFF, 0x00FFFFFF});
        sheen.setCornerRadius(dp(r));
        return new android.graphics.drawable.LayerDrawable(
                new Drawable[]{base, sheen});
    }
    private Drawable sectionCardBg() {
        return glossyGlass(20, 0xD93A3D44, 0xD924262B);
    }
    private Drawable sectionBtnBg() {
        return glossyGlass(16, 0xCC43464E, 0xCC2B2D33);
    }
    /** v1.8 clicked/focused option: CORRECT shape (same corner
     *  radius as the unfocused option, so no shape jump) filled
     *  with the APPLIED THEME gradient + white edge, clearly
     *  visible on the full home screen and in sections. */
    private GradientDrawable themeGradientBg(int r, int strokeDp) {
        GradientDrawable f = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, themeGrading(255));
        f.setCornerRadius(dp(r));
        f.setStroke(dp(strokeDp), Color.WHITE);
        return f;
    }
    private Drawable focusBg(Drawable normal, int r) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused},
                onHome() ? themeGradientBg(r, 3)
                        : whiteGlossyFocus(r, theme.accent));
        s.addState(new int[]{}, normal);
        return s;
    }
    /** Gradient RING card (app tiles/cards/fields): applied-theme
     *  gradient outer shape, dark inner card inset by the ring, so
     *  the real app icon/text stays readable inside. */
    private Drawable gradientRingBg(int r, int innerColor) {
        GradientDrawable outer = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, themeGrading(255));
        outer.setCornerRadius(dp(r));
        GradientDrawable inner = new GradientDrawable();
        inner.setColor(innerColor);
        inner.setCornerRadius(dp(Math.max(4, r - 3)));
        android.graphics.drawable.LayerDrawable layers =
                new android.graphics.drawable.LayerDrawable(
                        new Drawable[]{outer, inner});
        layers.setLayerInset(1, dp(3), dp(3), dp(3), dp(3));
        return layers;
    }
    private Drawable focusRingBg(Drawable normal, int r, int innerColor) {
        // Section field: white glossy ring edge, dark inner (text readable)
        GradientDrawable outer = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFFFFFFFF, 0xFFE9EBF0});
        outer.setCornerRadius(dp(r));
        GradientDrawable inner = new GradientDrawable();
        inner.setColor(innerColor);
        inner.setCornerRadius(dp(Math.max(4, r - 3)));
        android.graphics.drawable.LayerDrawable ring =
                new android.graphics.drawable.LayerDrawable(
                        new Drawable[]{outer, inner});
        ring.setLayerInset(1, dp(3), dp(3), dp(3), dp(3));
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, ring);
        s.addState(new int[]{}, normal);
        return s;
    }
    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s); ts(t, sp);
        t.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        t.setLineSpacing(0, 1.12f); t.setIncludeFontPadding(false);
        t.setTextColor(onHome() && theme.light && (color == Color.WHITE || color == 0xDDFFFFFF
                || color == 0xBBFFFFFF || color == 0xEEFFFFFF || color == 0xCCFFFFFF)
                ? ink() : color);
        // Readability over transparent glass: soft shadow so white
        // text stays clear on bright wallpaper (MAYUR 2026-12-23).
        if (!(onHome() && theme.light))
            t.setShadowLayer(dp(3), 0, dp(1), 0x99000000);
        return t;
    }
    private Button button(String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label); ts(b, 15); b.setTextColor(ink());
        b.setTag(ink());
        b.setAllCaps(false);
        // v1.8 icon pack: EVERY option gets a proper vector icon
        // (bottom dock, More, Settings, Jarvis chips, sections) —
        // no option is text-only where an icon belongs. Icon and
        // label share the ink, focused = theme gradeInk on the
        // applied-theme gradient pill.
        DockIconDrawable optIcon = new DockIconDrawable(label, dp(18), ink());
        optionIcons.put(b, optIcon);
        b.setCompoundDrawablesWithIntrinsicBounds(optIcon, null, null, null);
        b.setCompoundDrawablePadding(dp(7));
        // Focus radius = normal radius exactly (no shape jump):
        // home glass(22) resolves to min(26, theme radius, 24),
        // section button is 16.
        int btnRad = onHome() ? Math.min(26, Math.min(theme.radius, 24)) : 16;
        b.setBackground(focusBg(onHome() ? glass(22) : sectionBtnBg(), btnRad));
        b.setPadding(dp(16), dp(8), dp(16), dp(8));
        b.setFocusable(true);
        final boolean sectionBtn = !onHome();
        b.setOnFocusChangeListener((v, f) -> {
            Button bb = (Button) v;
            Object tag = bb.getTag();
            int normalInk = tag instanceof Integer ? (Integer) tag : ink();
            int focusInk = sectionBtn ? 0xFF111318 : onAccentText();
            bb.setTextColor(f ? focusInk : normalInk);
            DockIconDrawable ic = optionIcons.get(bb);
            if (ic != null) ic.setColor(f ? focusInk : normalInk);
            bb.setTypeface(Typeface.create("sans-serif",
                    f ? Typeface.BOLD : Typeface.NORMAL));
            v.setTranslationZ(f ? dp(4) : 0f); // v2.0: NEVER bringToFront in a LinearLayout row — it reorders children, focused option slides to row end
            v.animate().scaleX(f ? 1.03f : 1f).scaleY(f ? 1.03f : 1f).setDuration(100).start();
        });
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(4), dp(3), dp(4), dp(3));
        b.setLayoutParams(lp);
        return b;
    }
    /** Default WHITE light overlay for top + bottom bars in every
     *  theme (MAYUR 2026-12-21): white translucent glass, no theme
     *  colour, wallpaper still shows through. */
    private Drawable slimGlass(int r) {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0x59FFFFFF, 0x38FFFFFF});
        g.setCornerRadius(dp(r));
        g.setStroke(dp(1), 0x66FFFFFF);
        return g;
    }
    /** Black highlight pill behind a top-icon name label. */
    private Drawable blackPill() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x73000000); g.setCornerRadius(dp(10));
        g.setStroke(dp(1), 0x40FFFFFF);
        return g;
    }
    /** Top-right icon: crisp vector TopIconView, 52dp circle, same
     *  stroke/optical centre for all 5 (production grade). Neutral
     *  white in every theme — theme is NOT applied at the top. */
    private TopIconView utilityButton(int type, String desc, View.OnClickListener click) {
        TopIconView b = new TopIconView(this, type);
        // v2.2: top icons NEVER take theme colour — white/bold
        // highlight only (MAYUR on-TV catch).
        b.setContentDescription(desc);
        b.setOnFocusChangeListener((v, f) -> {
            v.invalidate();
            v.setTranslationZ(f ? dp(4) : 0f); // v2.0: no bringToFront (would drop icon below its label)
            v.animate().scaleX(f ? 1.06f : 1f).scaleY(f ? 1.06f : 1f).setDuration(140).start();
        });
        b.setOnClickListener(click);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48))); // slightly bigger top icons (MAYUR 2026-12-23)
        utilityButtons.add(b);
        return b;
    }
    /** Icon + its name BELOW it, name on a black highlight pill.
     *  Alignment (MAYUR 2026-12-21): every one of the 5 items uses
     *  the SAME fixed column, icon size, label size and centre line,
     *  so Monitor/Input/Wallpaper/Theme/Settings sit in one straight row
     *  with equal gaps — labels never touch or drift. */
    private LinearLayout utilityItem(int type, String name, View.OnClickListener click) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        col.setClipChildren(false); col.setClipToPadding(false);
        // Equal-weight columns: 5 icons in one straight line,
        // evenly spaced across the Home Now panel width below
        // (MAYUR 2026-12-23).
        col.setLayoutParams(new LinearLayout.LayoutParams(0, dp(80), 1f));
        TopIconView icon = utilityButton(type, name, click);
        LinearLayout.LayoutParams iconLp =
                new LinearLayout.LayoutParams(dp(48), dp(48));
        iconLp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(icon, iconLp);
        TextView label = new TextView(this);
        label.setText(name); ts(label, 12); label.setLetterSpacing(0.02f); label.setIncludeFontPadding(false); label.setTextColor(Color.WHITE);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setBackground(null); // no pill/glass behind name — directly on wallpaper (MAYUR 2026-12-23)
        // Pill wraps its own text and centres under its icon, so the
        // 5 labels sit in one straight line with clear gaps and never
        // touch each other (MAYUR 2026-12-23).
        label.setPadding(dp(8), 0, dp(8), 0);
        label.setMaxWidth(dp(66));
        LinearLayout.LayoutParams llp =
                new LinearLayout.LayoutParams(-2, dp(24));
        llp.gravity = Gravity.CENTER_HORIZONTAL;
        llp.setMargins(0, dp(6), 0, 0);
        col.addView(label, llp);
        return col;
    }
    private LinearLayout buildUtilityBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        bar.setClipChildren(false); bar.setClipToPadding(false);
        // 5 icons fully SEPARATE: no combined tab/box behind them.
        bar.setBackground(null);
        bar.setPadding(0, 0, 0, 0);
        bar.setContentDescription("Monitor, input, wallpaper, theme and settings");
        bar.addView(utilityItem(TopIconView.MONITOR, "Monitor", v -> show("Display")));
        bar.addView(utilityItem(TopIconView.INPUT, "Input", v -> show("Input")));
        bar.addView(utilityItem(TopIconView.WALLPAPER, "Wallpaper", v -> show("Wallpaper")));
        // 5th top icon (MAYUR 2026-12-23): Theme opens the Themes
        // popup instantly (isPopup -> overlay card + X close, focus
        // lands inside, Back/X returns home). D-pad row wiring in
        // wireFocus()/moveFocusRow() reads utilityButtons, so all
        // 5 icons are wired left/right + down to the orb.
        bar.addView(utilityItem(TopIconView.THEME, "Theme", v -> show("Themes")));
        bar.addView(utilityItem(TopIconView.SETTINGS, "Settings",
                v -> { if (guest) { show("Guest"); status("Settings is not available in guest mode."); }
                       else show("Settings"); }));
        // Bar width = Home Now panel width (synced after layout
        // below), so the 5 icons sit in one straight line neatly
        // aligned over the Home Now panel (MAYUR 2026-12-23).
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(334), -2);
        lp.setMargins(dp(12), 0, 0, 0); // Home/time nearer icons (MAYUR 2026-12-23)
        bar.setLayoutParams(lp);
        return bar;
    }
    private LinearLayout card(String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        // v2.2: NO inner card/tab. The section panel itself is
        // the one full section; content sits directly on it
        // (before: panel + inner card = double panel).
        c.setBackground(null);
        c.setPadding(dp(22), dp(14), dp(22), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, 0);
        c.setLayoutParams(lp);
        TextView h = text(title, 19, Color.WHITE);
        h.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        c.addView(h);
        panel.addView(c);
        return c;
    }
    private void line(LinearLayout c, String s) {
        TextView t = text(s, 16, 0xDDFFFFFF);
        t.setPadding(0, dp(5), 0, 0);
        c.addView(t);
    }
    private LinearLayout rowOf(LinearLayout parent) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        parent.addView(r);
        return r;
    }


    private LinearLayout sidePanel(String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        // Panels NEUTRAL (MAYUR 2026-12-21): plain dark glass,
        // NO theme grading wash. The theme colour highlight lives
        // ONLY on the selected bottom option.
        // NO BORDER LINE (MAYUR 2026-12-23): Today / Live Side Note /
        // Home Now = transparent glass only, NO white border, NO
        // inner highlight line. Wallpaper visible through, neat radius.
        GradientDrawable neutral = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0x590B0E14, 0x4D080A0F, 0x570A0D12}); // 30-35% tint: wallpaper clearly visible
        neutral.setCornerRadius(dp(20));
        // No stroke: no border line on side panels.
        c.setBackground(neutral);
        c.setClipToPadding(true); c.setClipChildren(true);
        c.setPadding(dp(20), dp(17), dp(20), dp(13));
        TextView h = text(title, 12, theme.grade2); // reference title: coral-red, TODAY/HOME NOW/LIVE SIDE NOTE
        h.setSingleLine(true); h.setEllipsize(TextUtils.TruncateAt.END);
        h.setMaxLines(1);
        h.setLetterSpacing(0.32f);
        h.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        h.setPadding(0, 0, 0, dp(10));
        c.addView(h);
        // No title underline (MAYUR 2026-12-21).
        return c;
    }
    private void infoRow(LinearLayout parent, String icon, String title, String sub) {
        infoRow(parent, icon, title, sub, false);
    }
    private void infoRow(LinearLayout parent, String icon, String title, String sub, boolean homePanel) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setClipToPadding(true); r.setClipChildren(true);
        r.setPadding(0, dp(homePanel ? 6 : 4), 0, dp(homePanel ? 6 : 4));
        r.setMinimumHeight(dp(homePanel ? 58 : 50)); // reference row spacing on home panels
        // Production vector icon (PanelIconView) — same tile/stroke/
        // centre for every row, no unicode-glyph size mismatch.
        PanelIconView ic = new PanelIconView(this,
                PanelIconView.kindFor(icon), Color.WHITE); // neutral panel icons
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(dp(44), dp(44));
        icLp.gravity = Gravity.CENTER_VERTICAL;
        r.addView(ic, icLp); // same icon tile, same x, every row
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setClipToPadding(true); col.setClipChildren(true);
        col.setPadding(dp(14), 0, 0, 0); // name column starts at same x
        col.setGravity(Gravity.CENTER_VERTICAL);
        TextView rt = text(title, homePanel ? 17 : 16, Color.WHITE); // reference row-title size
        rt.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        rt.setSingleLine(true); rt.setMaxLines(1);
        rt.setEllipsize(TextUtils.TruncateAt.END);
        rt.setMinimumWidth(0); col.setMinimumWidth(0); // never push past panel border
        if (Build.VERSION.SDK_INT >= 26) // shrink long clock/date text to fit inside panel
            rt.setAutoSizeTextTypeUniformWithConfiguration(
                    Math.max(9, (int) (11 * uiScale)), Math.max(11, (int) ((homePanel ? 17 : 16) * uiScale)),
                    1, TypedValue.COMPLEX_UNIT_DIP);
        rt.setIncludeFontPadding(false);
        rt.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        col.addView(rt, new LinearLayout.LayoutParams(-1, dp(homePanel ? 23 : 21))); // fixed name line
        if (sub != null && !sub.isEmpty()) {
            TextView rs = text(sub, homePanel ? 14 : 13, 0xCCFFFFFF); // reference detail size/brightness
            rs.setSingleLine(true); rs.setMaxLines(1);
            rs.setEllipsize(TextUtils.TruncateAt.END);
            rs.setIncludeFontPadding(false);
            rs.setPadding(0, dp(2), 0, 0);
            rs.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            col.addView(rs, new LinearLayout.LayoutParams(-1, dp(homePanel ? 20 : 18))); // fixed detail line
        }
        // Weight is the fix: text column gets ONLY the panel width
        // left after the icon, so long titles/details ellipsize
        // inside the left/right section instead of overflowing it.
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, dp(homePanel ? 56 : 52), 1f);
        colLp.gravity = Gravity.CENTER_VERTICAL;
        r.addView(col, colLp);
        parent.addView(r, new LinearLayout.LayoutParams(-1, dp(homePanel ? 58 : 50))); // aligned row grid
    }

    private ImageView wallpaperView() {
        ImageView v = new ImageView(this);
        v.setScaleType(ImageView.ScaleType.CENTER_CROP); // neat fit
        v.setAdjustViewBounds(false);
        v.setCropToPadding(false);
        v.setPadding(0, 0, 0, 0);
        return v;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        computeUiScale();
        store = new HomeStore(this);
        theme = Theme.byName(store.themeName());
        assistant = new AssistantStore(this);
        // v2.1: guest mode persists across recreate/restart (explicit
        // guest-on, or nobody home). It can only be ON when a household
        // PIN exists to leave it — with no PIN we never trap the owner
        // in guest mode; status says set a PIN first (below).
        pinTries = store.pinTries();
        pinLockUntil = store.pinLockUntil();
        guest = store.guestOn() || store.nobodyHome();
        if (guest && !store.hasPin()) {
            guest = false;
            guestNeedsPin = true;
            store.setGuestOn(false);
        } else if (guest) {
            store.setGuestOn(true); // persist nobody-home guest too
        }

        FrameLayout root = new FrameLayout(this);
        root.setFitsSystemWindows(false); // wallpaper edge-to-edge, no bars
        root.setPadding(0, 0, 0, 0);
        weatherBg = new WeatherLoopView(this);
        // PERF: animated weather canvas sat INVISIBLE under the
        // wallpaper redrawing at 60fps forever. Hidden unless a
        // weather preview explicitly turns it on.
        weatherBg.setVisibility(View.GONE);
        root.addView(weatherBg, new FrameLayout.LayoutParams(-1, -1));
        videoBg = new VideoView(this);
        videoBg.setVisibility(View.GONE);
        root.addView(videoBg, new FrameLayout.LayoutParams(-1, -1));
        // Wallpaper NEAT FIT (MAYUR 2026-12-21): full home screen,
        // centre-crop only — fills every edge, keeps 16:9 shape,
        // NO stretch, NO black bars, NO padding. 8K/4K sources are
        // 16:9 so on a 16:9 TV nothing is cropped at all.
        ImageView wallFront = wallpaperView();
        root.addView(wallFront, new FrameLayout.LayoutParams(-1, -1));
        ImageView wallBack = wallpaperView();
        root.addView(wallBack, new FrameLayout.LayoutParams(-1, -1));
        wallpaper = new WallpaperCarousel(this, wallFront, wallBack);
        wallpaper.start();
        // NO glass/scrim/effect layer behind the home screen
        // (MAYUR 2026-12-23): wallpaper neat, aligned full screen
        // edge-to-edge, nothing behind date/Home/time/top icons.
        themeFx = null;
        overlayDim = new View(this);
        overlayDim.setBackgroundColor(0xF205070B); // v1.7 section open: home screen NOT seen behind panel
        overlayDim.setVisibility(View.GONE);
        root.addView(overlayDim, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        // Top time/icons stay, but NEUTRAL: no bar box, no theme colour
        // applied there (MAYUR 2026-12-20). Plain refined type over the
        // wallpaper; theme lives in panels/dock/focus below.
        content.setBackground(null); // nothing behind home content
        content.setPadding(dp(40), dp(18), dp(40), dp(14));
        LinearLayout topRow = new LinearLayout(this);
        topRowView = topRow;
        topRow.setBackground(null); // no glass/bar behind date, Home, time, 5 icons
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout topLeft = new LinearLayout(this);
        topLeft.setOrientation(LinearLayout.VERTICAL);
        dateLine = text("", 38, 0xFFFFFFFF); // date/day SAME size as time (MAYUR 2026-12-23)
        dateLine.setSingleLine(true);
        dateLine.setEllipsize(android.text.TextUtils.TruncateAt.END);
        dateLine.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        dateLine.setIncludeFontPadding(false);
        topLeft.addView(dateLine);
        weatherLine = text("", 15, 0xD9FFFFFF);
        weatherLine.setPadding(0, dp(3), 0, 0);
        topLeft.addView(weatherLine);
        topRow.addView(topLeft, new LinearLayout.LayoutParams(0, -2, 1f));
        whoLine = text("", 14, 0xD9FFFFFF);
        topRow.addView(whoLine);
        TextView bell = text("  ● 3", 13, 0xFFFFC46B);
        topRow.addView(bell);
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm"); clock.setFormat24Hour("HH:mm");
        ts(clock, 38); // time SAME size as date/day (MAYUR 2026-12-23)
        clock.setTextColor(Color.WHITE);
        clock.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); // Time Bold
        clock.setIncludeFontPadding(false);
        clock.setPadding(dp(20), 0, dp(2), 0);
        topRow.addView(clock);
        utilityBar = buildUtilityBar();
        topRow.addView(utilityBar);
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(-1, -2);
        topLp.setMargins(0, 0, 0, dp(12));
        content.addView(topRow, topLp);

        // Home overlay: Today (left) | orb+greeting+suggestions | Home Now (right)
        homeLayout = new LinearLayout(this);
        homeLayout.setOrientation(LinearLayout.HORIZONTAL);
        homeLayout.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);
        todayPanel = sidePanel("TODAY");
        leftCol.addView(todayPanel, new LinearLayout.LayoutParams(-1, -2));
        sideNotePanel = sidePanel("SIDE NOTE");
        sideNotePanel.setMinimumHeight(dp(0)); // compact note, screenshot proportions (MAYUR 2026-12-23)
        sideNotePanel.setPadding(dp(20), dp(17), dp(20), dp(13)); // same padding grid as TODAY/HOME NOW
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(-1, -2);
        noteLp.setMargins(0, dp(12), 0, 0);
        leftCol.addView(sideNotePanel, noteLp);
        homeLayout.addView(leftCol, new LinearLayout.LayoutParams(0, -2, 0.7f)); // 22% width like uploaded screenshot
        LinearLayout centre = new LinearLayout(this);
        centre.setOrientation(LinearLayout.VERTICAL);
        centre.setGravity(Gravity.CENTER_HORIZONTAL);
        // Jarvis section: NO border, NO frame, NO box — orb + text float
        // directly on the wallpaper in every theme.
        centre.setPadding(dp(20), dp(6), dp(20), dp(6));
        LinearLayout.LayoutParams centreLp = new LinearLayout.LayoutParams(0, -2, 1.7f); // wide centre, wallpaper visible
        centreLp.setMargins(dp(22), 0, dp(22), 0);
        orb = new OrbView(this);
        orb.setThemeColors(JARVIS_BLUE, JARVIS_BLUE_DEEP); // always default blue
        orb.setFocusable(true);
        orb.setClickable(true);
        orb.setContentDescription("Jarvis orb — hold OK to talk");
        orb.setSleeping(true); // OFF at start (2026-12-23)
        orb.setOnClickListener(v -> wakeAssistant(true)); // tap orb = talk now
        orb.setOnFocusChangeListener((v, f) -> v.invalidate());
        LinearLayout.LayoutParams orbLp = new LinearLayout.LayoutParams(dp(150), dp(150));
        orbLp.gravity = Gravity.CENTER_HORIZONTAL;
        centre.addView(orb, orbLp); // atom orb, auto-fit size, centred
        greeting = text("", 38, Color.WHITE);
        greeting.setSingleLine(true); greeting.setMaxLines(1); // ONE "HOME" only, never double
        greeting.setGravity(Gravity.CENTER);
        greeting.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        greeting.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        greeting.setLetterSpacing(0.22f);
        greeting.setPadding(0, dp(14), 0, 0);
        // Full centre-column width so HOME, JARVIS SUGGESTS and the
        // chips row share one exact centre line (MAYUR 2026-12-23).
        centre.addView(greeting, new LinearLayout.LayoutParams(-1, -2));
        TextView sugHead = text("JARVIS SUGGESTS", 11, JARVIS_BLUE);
        sugHead.setGravity(Gravity.CENTER);
        sugHead.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        sugHead.setSingleLine(true);
        sugHead.setLetterSpacing(0.34f);
        sugHead.setPadding(0, dp(14), 0, dp(8));
        centre.addView(sugHead, new LinearLayout.LayoutParams(-1, -2));
        // Suggestion chips: ONE horizontal row, equal cells, clear
        // gaps — never overlap each other/HOME/panels/app row
        // (MAYUR 2026-12-23).
        suggestCol = new LinearLayout(this);
        suggestCol.setOrientation(LinearLayout.HORIZONTAL);
        suggestCol.setGravity(Gravity.CENTER);
        suggestCol.setPadding(dp(4), 0, dp(4), 0);
        suggestCol.setClipChildren(false); suggestCol.setClipToPadding(false);
        centre.addView(suggestCol, new LinearLayout.LayoutParams(-1, -2));
        homeLayout.addView(centre, centreLp);
        homeNowPanel = sidePanel("HOME NOW");
        homeLayout.addView(homeNowPanel, new LinearLayout.LayoutParams(0, -2, 0.7f)); // 22% width like uploaded screenshot
        // Keep the 5 top icons in one straight line exactly over
        // the Home Now panel: same width, same left/right edges
        // (top row and panel share the content right edge), at
        // any TV size/resolution (MAYUR 2026-12-23).
        homeNowPanel.addOnLayoutChangeListener((v, l, t, r, bot, ol, ot, orr, ob) -> {
            int w = r - l;
            if (w > 0 && utilityBar != null
                    && utilityBar.getLayoutParams().width != w) {
                utilityBar.getLayoutParams().width = w;
                utilityBar.requestLayout();
            }
        });
        LinearLayout.LayoutParams homeLp = new LinearLayout.LayoutParams(-1, 0, 1f);
        homeLp.setMargins(0, 0, 0, dp(18)); // MORE vertical space: Side Note/Home Now -> apps set (final approved 2026-12-21)
        content.addView(homeLayout, homeLp);

        scrollPanel = new ScrollView(this);
        scrollPanel.setVerticalScrollBarEnabled(false);
        scrollPanel.setFocusable(false); // v2.2: container never takes D-pad focus
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(36), dp(6), dp(36), dp(6));
        scrollPanel.addView(panel);
        scrollPanel.setVisibility(View.GONE);
        content.addView(scrollPanel, new LinearLayout.LayoutParams(-1, 0, 1f));

        statusLine = text("", 13, Color.WHITE);
        statusLine.setPadding(dp(4), 0, 0, dp(2));
        content.addView(statusLine);

        // Bottom side: brand apps row/dock above the nav dock
        // (MAYUR 2026-12-21). Home only; layout above unchanged.
        appsDockRow = new LinearLayout(this);
        appsDockRow.setOrientation(LinearLayout.HORIZONTAL);
        appsDockRow.setGravity(Gravity.CENTER);
        // App section is SEPARATE individual tiles (MAYUR 2026-12-23):
        // no full tab/bar/box behind them at any level, gaps between
        // tiles, wallpaper shows through the gaps. Clip off so the
        // white-light selection glow/scale is never cut.
        appsDockRow.setBackground(null);
        appsDockRow.setClipChildren(false); appsDockRow.setClipToPadding(false);
        HorizontalScrollView appsScroll = new HorizontalScrollView(this);
        appsScroll.setHorizontalScrollBarEnabled(false);
        appsScroll.setFocusable(false); // v2.2: tiles take focus, not the scroller
        appsScroll.setBackground(null);
        appsScroll.setClipChildren(false); appsScroll.setClipToPadding(false);
        appsDock = new LinearLayout(this);
        appsDock.setOrientation(LinearLayout.HORIZONTAL);
        appsDock.setGravity(Gravity.CENTER);
        appsDock.setPadding(dp(10), dp(10), dp(10), dp(10));
        appsDock.setBackground(null); // SEPARATE tiles only — no combined tab/dock box behind apps
        appsDock.setClipChildren(false); appsDock.setClipToPadding(false);
        appsScroll.addView(appsDock);
        appsDockRow.addView(appsScroll, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams appsLp = new LinearLayout.LayoutParams(-1, -2);
        appsLp.setMargins(0, dp(4), 0, dp(16)); // MORE vertical space: apps set -> Home/Jarvis nav set (final approved 2026-12-21)
        content.addView(appsDockRow, appsLp);

        // Bottom: ONE COMBINED dock tab (MAYUR 2026-12-23):
        // Home, Jarvis and all options together inside a single
        // oval capsule/bar, like his original approved screenshot.
        // Selected option = pink-orange grading pill inside it.
        LinearLayout dockRow = new LinearLayout(this);
        dockRowView = dockRow;
        dockRow.setOrientation(LinearLayout.HORIZONTAL);
        dockRow.setGravity(Gravity.CENTER);
        dockRow.setBackground(null);
        dockRow.setClipChildren(false); dockRow.setClipToPadding(false);
        navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        // Bottom icon set alignment fixed (MAYUR 2026-12-21): ONE
        // neat centred combined capsule, every option in an
        // EQUAL-WIDTH cell (weight 1 in buildNav) so icon+name
        // sit on one straight centre line — no option wider, no
        // selected pill clipped at the row edge. No scroll view: the dock
        // always fits and stays centred on every screen size.
        GradientDrawable dockCapsule = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xD90A0C11, 0xCC07090D, 0xD9090B10}); // dark glass capsule
        dockCapsule.setCornerRadius(dp(29)); // TRUE OVAL capsule: radius = half of 58dp dock height (reference proportions)
        dockCapsule.setStroke(Math.max(1, dp(1)), 0x59FFFFFF); // thin light outline
        navRow.setBackground(dockCapsule); // ONE combined tab for all options
        navRow.setPadding(dp(10), dp(6), dp(10), dp(6));
        navRow.setGravity(Gravity.CENTER_VERTICAL);
        navRow.setClipChildren(false); navRow.setClipToPadding(false);
        dockRow.addView(navRow, new LinearLayout.LayoutParams(-1, dp(58)));
        LinearLayout.LayoutParams dockLp = new LinearLayout.LayoutParams(-1, dp(58));
        dockLp.setMargins(dp(140), 0, dp(140), 0); // reference width: centred capsule, equal space both sides
        content.addView(dockRow, dockLp);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));
        // Remote touchpad cursor (control website): hidden until the
        // phone/PC touchpad moves; click taps at the cursor point.
        remoteCursor = new View(this) {
            @Override protected void onDraw(android.graphics.Canvas cv) {
                android.graphics.Paint p = new android.graphics.Paint(
                        android.graphics.Paint.ANTI_ALIAS_FLAG);
                p.setColor(0xFFFFFFFF);
                android.graphics.Path path = new android.graphics.Path();
                float u = dp(1);
                path.moveTo(2 * u, 1 * u); path.lineTo(2 * u, 20 * u);
                path.lineTo(7 * u, 15.5f * u); path.lineTo(10 * u, 22 * u);
                path.lineTo(13 * u, 20.5f * u); path.lineTo(10 * u, 14 * u);
                path.lineTo(16 * u, 14 * u); path.close();
                cv.drawPath(path, p);
            }
        };
        remoteCursor.setVisibility(View.GONE);
        root.addView(remoteCursor, new FrameLayout.LayoutParams(dp(24), dp(26)));

        // SPLASH (MAYUR 2026-12-23): his yellow NFS car photo first,
        // then the launcher. Any key/tap skips it.
        FrameLayout splashBox = new FrameLayout(this);
        splashBox.setBackgroundColor(0xFF05070D);
        ImageView splash = new ImageView(this);
        splash.setScaleType(ImageView.ScaleType.CENTER_CROP);
        try (java.io.InputStream in = getAssets().open("splash.jpg")) {
            android.graphics.BitmapFactory.Options o =
                    new android.graphics.BitmapFactory.Options();
            o.inSampleSize = 2; // 1920x1080 source -> light on low-end TV
            o.inPreferredConfig = android.graphics.Bitmap.Config.RGB_565;
            splash.setImageBitmap(android.graphics.BitmapFactory.decodeStream(in, null, o));
        } catch (Throwable ignore) {}
        splashBox.addView(splash, new FrameLayout.LayoutParams(-1, -1));
        // Dark road scrim so the name sits ON the road, readable.
        View roadScrim = new View(this);
        roadScrim.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x00000000, 0x00000000, 0xB3000000, 0xE6000000}));
        splashBox.addView(roadScrim, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout splashText = new LinearLayout(this);
        splashText.setOrientation(LinearLayout.VERTICAL);
        splashText.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView splashName = new TextView(this);
        splashName.setText("MS TV LAUNCHER");
        splashName.setTextColor(Color.WHITE);
        splashName.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD_ITALIC));
        ts(splashName, 64);
        splashName.setLetterSpacing(0.14f);
        splashName.setGravity(Gravity.CENTER);
        splashName.setIncludeFontPadding(false);
        splashName.setShadowLayer(dp(10), 0, dp(5), 0xFF000000);
        splashText.addView(splashName);
        View splashBar = new View(this);
        GradientDrawable barGrad = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFFF58C9D, 0xFFF26060, 0xFFF78E3B});
        barGrad.setCornerRadius(dp(4));
        splashBar.setBackground(barGrad);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(dp(520), dp(7));
        barLp.gravity = Gravity.CENTER_HORIZONTAL;
        barLp.setMargins(0, dp(14), 0, dp(12));
        splashText.addView(splashBar, barLp);
        TextView splashSub = new TextView(this);
        splashSub.setText("BY  MAYUR  SAMAK");
        splashSub.setTextColor(0xFFFFD9A8);
        splashSub.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        ts(splashSub, 19);
        splashSub.setLetterSpacing(0.42f);
        splashSub.setGravity(Gravity.CENTER);
        splashSub.setIncludeFontPadding(false);
        splashSub.setShadowLayer(dp(6), 0, dp(3), 0xFF000000);
        splashText.addView(splashSub);
        FrameLayout.LayoutParams stLp = new FrameLayout.LayoutParams(-1, -2);
        stLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        stLp.setMargins(dp(60), 0, dp(60), dp(64)); // on the road, lower third
        splashBox.addView(splashText, stLp);
        splashBox.setOnClickListener(v -> hideSplash());
        splashView = splashBox;
        root.addView(splashBox, new FrameLayout.LayoutParams(-1, -1));

        setContentView(root);
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(new Locale("en", "IN"));
                if (r == TextToSpeech.LANG_MISSING_DATA
                        || r == TextToSpeech.LANG_NOT_SUPPORTED)
                    tts.setLanguage(Locale.ENGLISH);
                ttsReady = true;
                // Voice greeting only (2026-12-23): Jarvis itself
                // stays OFF until hold-OK / control website.
                if (!greetedThisProcess && !guest) {
                    greetedThisProcess = true;
                    handler.postDelayed(() ->
                            speak("Hey, User. Welcome to Launcher!"), 400);
                }
            }
        });
        buildNav();
        show("Home");
        loadWeatherCache();
        handler.post(weatherRefresh); // real weather now + every 30 min
        startControlServer();
        scheduleAssistantChecks();
        if (skipBurstOnce) { skipBurstOnce = false; hideSplash(); }
        handler.postDelayed(this::hideSplash, 2200);
        // Jarvis OFF on open by default (MAYUR 2026-12-23): no
        // wake-word listening. Hold OK or use the control website.
        // v2.1: auto-ask is honoured when it was turned ON from the
        // control website (before, the setting did nothing).
        if (guestNeedsPin) {
            status("Set a household PIN in Settings first — guest mode stays off until then.");
        } else if (assistant.autoAssistant() && !guest) {
            status("Jarvis auto-ask on — hold OK to talk any time.");
            handler.postDelayed(() -> {
                if (assistant.autoAssistant() && !guest) wakeAssistant(true);
            }, 2500); // after the splash
        } else {
            status("Jarvis off — hold OK to talk.");
        }
    }

    private void hideSplash() {
        if (splashView == null || splashView.getVisibility() != View.VISIBLE) return;
        splashView.animate().alpha(0f).setDuration(350)
                .withEndAction(() -> splashView.setVisibility(View.GONE)).start();
    }
    private boolean isPopup(String s) {
        return s.equals("Display") || s.equals("Input") || s.equals("Wallpaper")
                || s.equals("Settings") || s.equals("Themes") || s.equals("AddApp")
                || s.equals("Remote");
    }
    /** Explicit D-pad wiring: every row knows up/down/left/right. */
    private void wireFocus() {
        java.util.List<java.util.List<View>> rows = homeRows();
        for (java.util.List<View> row : rows)
            for (View v : row) if (v.getId() == View.NO_ID) v.setId(View.generateViewId());
        for (int r = 0; r < rows.size(); r++) {
            java.util.List<View> row = rows.get(r);
            for (int i = 0; i < row.size(); i++) {
                View v = row.get(i);
                v.setNextFocusLeftId(row.get(Math.max(0, i - 1)).getId());
                v.setNextFocusRightId(row.get(Math.min(row.size() - 1, i + 1)).getId());
                if (r > 0) { java.util.List<View> up = rows.get(r - 1);
                    v.setNextFocusUpId(up.get(Math.min(i, up.size() - 1)).getId()); }
                if (r < rows.size() - 1) { java.util.List<View> dn = rows.get(r + 1);
                    v.setNextFocusDownId(dn.get(Math.min(i, dn.size() - 1)).getId()); }
            }
        }
    }
    @Override protected void onDestroy() {
        // v2.1 leak fixes: weatherRefresh re-posted itself every
        // 30 min forever, thumbExec threads never shut down, and
        // queued thumbnail decodes kept the dead activity alive.
        handler.removeCallbacks(weatherRefresh);
        handler.removeCallbacks(assistantTick);
        handler.removeCallbacks(okLongPress);
        handler.removeCallbacksAndMessages(null);
        wallpaperThumbGen++; // cancel queued thumbnail decodes
        thumbExec.shutdownNow();
        if (controlServer != null) controlServer.stop();
        if (wallpaper != null) wallpaper.stop(); // also cancels decode
        stopListening();
        if (recognizer != null) { recognizer.destroy(); recognizer = null; }
        if (tts != null) { tts.stop(); tts.shutdown(); tts = null; }
        super.onDestroy();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (splashView != null && splashView.getVisibility() == View.VISIBLE
                && e.getAction() == KeyEvent.ACTION_DOWN) {
            hideSplash();
            // A hold-OK during splash still counts (fall through for OK).
            if (!(e.getKeyCode() == KeyEvent.KEYCODE_DPAD_CENTER
                    || e.getKeyCode() == KeyEvent.KEYCODE_ENTER)) return true;
        }
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            // v2.2: Back in a section -> Home; Back ON Home is
            // consumed (a launcher must never finish/exit on Back).
            if (e.getAction() == KeyEvent.ACTION_DOWN && !onHome())
                show("Home");
            return true;
        }
        int code = e.getKeyCode();
        // Voice-assistant / mic key on the remote = wake Jarvis.
        if (e.getAction() == KeyEvent.ACTION_DOWN
                && (code == KeyEvent.KEYCODE_VOICE_ASSIST
                || code == KeyEvent.KEYCODE_ASSIST
                || code == KeyEvent.KEYCODE_SEARCH
                || code == KeyEvent.KEYCODE_MEDIA_RECORD)) {
            wakeAssistant(true); return true;
        }
        // HOLD OK (600ms) anywhere = assistant on. Short OK still
        // clicks/opens the focused item exactly as before.
        if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                || code == KeyEvent.KEYCODE_NUMPAD_ENTER) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                okDownAt = SystemClock.uptimeMillis(); okLongFired = false;
                handler.removeCallbacks(okLongPress);
                handler.postDelayed(okLongPress, 600);
            } else if (e.getAction() == KeyEvent.ACTION_DOWN && !okLongFired
                    && SystemClock.uptimeMillis() - okDownAt >= 600) {
                // Some remotes only send key repeats: fire from repeat too.
                handler.removeCallbacks(okLongPress);
                okLongPress.run();
                return true;
            } else if (e.getAction() == KeyEvent.ACTION_UP) {
                handler.removeCallbacks(okLongPress);
                if (okLongFired) { okLongFired = false; return true; } // no click after hold
            }
        }
        // DETERMINISTIC D-PAD (v1.7): Android focusSearch jumped
        // between dock/panel/home rows, so Home -> Jarvis came back
        // and the selected option was not the focused option. Every
        // direction is now explicit, clamped (no wrap), and OK
        // opens exactly the white-focused option.
        if (e.getAction() == KeyEvent.ACTION_DOWN
                && (code == KeyEvent.KEYCODE_DPAD_LEFT
                || code == KeyEvent.KEYCODE_DPAD_RIGHT
                || code == KeyEvent.KEYCODE_DPAD_UP
                || code == KeyEvent.KEYCODE_DPAD_DOWN)) {
            View f = getCurrentFocus();
            boolean right = code == KeyEvent.KEYCODE_DPAD_RIGHT;
            boolean down = code == KeyEvent.KEYCODE_DPAD_DOWN;
            boolean horiz = right || code == KeyEvent.KEYCODE_DPAD_LEFT;
            // Text fields keep Left/Right for the cursor.
            if (f instanceof EditText && horiz)
                return super.dispatchKeyEvent(e);
            int di = navButtons.indexOf(f);
            if (di >= 0) { // on the dock
                if (horiz) {
                    int ni = right ? Math.min(navButtons.size() - 1, di + 1)
                            : Math.max(0, di - 1);
                    focusView(navButtons.get(ni));
                    return true;
                }
                if (down) return true; // dock is the bottom row: stay
                // UP from dock: into the section, or Home rows above.
                if (!onHome()) {
                    // Up from dock enters the LAST section row,
                    // nearest column to this dock tab (v2.0) —
                    // not a jump to the first option at the top.
                    java.util.List<java.util.List<View>> rows = panelRows();
                    if (!rows.isEmpty()) {
                        java.util.List<View> last = rows.get(rows.size() - 1);
                        int col = Math.min(di, last.size() - 1);
                        if (f.getWidth() > 0 && last.get(0).getWidth() > 0) {
                            int[] fp = new int[2]; f.getLocationOnScreen(fp);
                            float fx = fp[0] + f.getWidth() / 2f;
                            float best = Float.MAX_VALUE;
                            for (int i = 0; i < last.size(); i++) {
                                int[] vp = new int[2];
                                last.get(i).getLocationOnScreen(vp);
                                float d = Math.abs(vp[0]
                                        + last.get(i).getWidth() / 2f - fx);
                                if (d < best) { best = d; col = i; }
                            }
                        }
                        focusView(last.get(col));
                    }
                    return true;
                }
                return moveFocusRow(false);
            }
            if (onHome()) {
                // v2.2 spatial paths to the side-panel buttons
                // (Set as default launcher was not reachable):
                // Right from last chip -> Set default, Left back;
                // Left from first chip -> Allow calendar;
                // Down from top Settings icon -> Set default,
                // Up from Set default -> top Settings icon.
                if (horiz && right && !chipButtons.isEmpty()
                        && f == chipButtons.get(chipButtons.size() - 1)
                        && defaultLauncherBtn != null) {
                    focusView(defaultLauncherBtn); return true;
                }
                if (horiz && !right && f == defaultLauncherBtn
                        && !chipButtons.isEmpty()) {
                    focusView(chipButtons.get(chipButtons.size() - 1));
                    return true;
                }
                if (horiz && !right && !chipButtons.isEmpty()
                        && f == chipButtons.get(0)
                        && allowCalendarBtn != null) {
                    focusView(allowCalendarBtn); return true;
                }
                if (horiz && right && f == allowCalendarBtn
                        && !chipButtons.isEmpty()) {
                    focusView(chipButtons.get(0)); return true;
                }
                if (!horiz && down && utilityButtons.size() > 4
                        && f == utilityButtons.get(4)
                        && defaultLauncherBtn != null) {
                    focusView(defaultLauncherBtn); return true;
                }
                if (!horiz && !down && f == defaultLauncherBtn
                        && utilityButtons.size() > 4) {
                    focusView(utilityButtons.get(4)); return true;
                }
                if (horiz) {
                    // Explicit Left/Right inside the current Home row.
                    java.util.List<View> row = homeRowOf(f);
                    if (row != null) {
                        int i = row.indexOf(f);
                        int ni = right ? Math.min(row.size() - 1, i + 1)
                                : Math.max(0, i - 1);
                        focusView(row.get(ni));
                        return true;
                    }
                    return moveFocusRow(true); // nothing focused: land on dock
                }
                return moveFocusRow(down);
            }
            // Inside a section panel: deterministic row navigation (v2.0),
            // never focusSearch into the hidden home screen / dock.
            if (moveInPanel(f, code)) return true;
            if (down) return true; // v2.2 full section: bottom stays (dock hidden, Back = Home)
            return true; // top/side edge of section: stay, no jump back
        }
        return super.dispatchKeyEvent(e);
    }

    @Override public void onBackPressed() {
        // v2.2: system/gesture Back path (not dispatchKeyEvent):
        // section -> Home, Home -> consumed, never finish().
        if (!onHome()) show("Home");
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        // v2.2: Home button while a section is open (singleTask
        // redelivery) goes Home instead of staying in the section.
        if (intent != null && (intent.hasCategory(Intent.CATEGORY_HOME)
                || Intent.ACTION_MAIN.equals(intent.getAction())))
            show("Home");
    }

    /** Home rows in visual order; empty rows skipped so Down can
     *  never get trapped on an empty apps row (v1.7). */
    private java.util.List<java.util.List<View>> homeRows() {
        java.util.List<java.util.List<View>> rows = new ArrayList<>();
        if (!utilityButtons.isEmpty()) rows.add(new ArrayList<>(utilityButtons));
        if (orb != null) rows.add(java.util.Collections.singletonList((View) orb));
        if (!chipButtons.isEmpty()) rows.add(new ArrayList<>(chipButtons));
        if (!homeExtraButtons.isEmpty()) rows.add(new ArrayList<>(homeExtraButtons));
        if (!appTiles.isEmpty()) rows.add(new ArrayList<>(appTiles));
        rows.add(new ArrayList<View>(navButtons));
        return rows;
    }
    private java.util.List<View> homeRowOf(View f) {
        if (f == null) return null;
        for (java.util.List<View> row : homeRows())
            if (row.contains(f)) return row;
        return null;
    }
    /** Which home row + index has focus, by row identity (v2.2),
     *  so a rebuild can restore the same spot even though the
     *  chip/panel button views themselves are recreated. */
    private String[] homeFocusTag() {
        View f = getCurrentFocus();
        if (f == null) return null;
        if (f == orb) return new String[]{"orb", "0"};
        java.util.List<?>[] lists = {utilityButtons, chipButtons,
                homeExtraButtons, appTiles, navButtons};
        String[] names = {"utility", "chip", "extra", "app", "nav"};
        for (int i = 0; i < lists.length; i++) {
            int idx = lists[i].indexOf(f);
            if (idx >= 0) return new String[]{names[i],
                    String.valueOf(idx)};
        }
        return null;
    }
    private boolean restoreHomeFocus(String[] tag) {
        if (tag == null) return false;
        java.util.List<View> row = null;
        switch (tag[0]) {
            case "orb": if (orb != null) { focusView(orb); return true; }
                return false;
            case "utility": row = new ArrayList<>(utilityButtons); break;
            case "chip": row = new ArrayList<>(chipButtons); break;
            case "extra": row = new ArrayList<>(homeExtraButtons); break;
            case "app": row = new ArrayList<>(appTiles); break;
            case "nav": row = new ArrayList<View>(navButtons); break;
            default: return false;
        }
        if (row.isEmpty()) return false;
        int idx = 0;
        try { idx = Integer.parseInt(tag[1]); } catch (Exception ignore) {}
        focusView(row.get(Math.max(0, Math.min(idx, row.size() - 1))));
        return true;
    }
    /** Focus + scroll-follows-focus (v2.0). Our dispatchKeyEvent
     *  intercepts D-pad before ScrollView/HorizontalScrollView can
     *  arrow-scroll, so plain requestFocus() left focus below the
     *  fold / off the side, hidden behind the dock or panel edge.
     *  requestRectangleOnScreen makes every scroll parent reveal
     *  the focused option with a margin. */
    private void focusView(View v) {
        if (v == null) return;
        v.requestFocus();
        v.post(() -> {
            if (!v.isFocused() || !v.isAttachedToWindow()) return;
            int pad = dp(18);
            v.requestRectangleOnScreen(new android.graphics.Rect(
                    -pad, -pad, v.getWidth() + pad, v.getHeight() + pad), false);
        });
    }
    /** Explicit Home row navigation so UP/DOWN never gets lost. */
    private boolean moveFocusRow(boolean down) {
        View f = getCurrentFocus();
        java.util.List<java.util.List<View>> rows = homeRows();
        int cur = -1, idx = 0;
        for (int i = 0; i < rows.size(); i++) {
            int j = rows.get(i).indexOf(f);
            if (j >= 0) { cur = i; idx = j; break; }
        }
        if (cur < 0) { // nothing focused yet: land on Home tab / orb
            java.util.List<View> nav = rows.get(rows.size() - 1);
            View target = down && !nav.isEmpty() ? nav.get(0) : orb;
            if (target != null) focusView(target);
            return true;
        }
        int next = down ? cur + 1 : cur - 1;
        if (next < 0 || next >= rows.size()) return true; // stay, no wrap jump
        java.util.List<View> row = rows.get(next);
        if (row.isEmpty()) return true;
        int col;
        if (next == rows.size() - 1) {
            // Down into the dock lands on the CURRENT screen tab
            // (Home on Home), not a column-scaled random option.
            col = Math.max(0, navNames.indexOf(screen));
            col = Math.min(col, row.size() - 1);
        } else {
            col = Math.min(idx, row.size() - 1);
            if (rows.get(cur).size() > 1 && row.size() > 1)
                col = Math.round(idx * (row.size() - 1f) / (rows.get(cur).size() - 1f));
        }
        focusView(row.get(col));
        return true;
    }
    /** Scroll containers are never options themselves (v2.2):
     *  HorizontalScrollView/ScrollView report focusable, so the
     *  collectors used to stop at the More scroller and its 15
     *  buttons were unreachable by D-pad. Always recurse into
     *  them and collect the real options inside. */
    private boolean isScrollContainer(View v) {
        return v instanceof ScrollView || v instanceof HorizontalScrollView;
    }
    /** All visible focusable options inside the section panel. */
    private void collectFocusable(View v, java.util.List<View> out) {
        if (v == null || v.getVisibility() != View.VISIBLE) return;
        if (!isScrollContainer(v) && v.isFocusable() && v.isEnabled())
            out.add(v);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++)
                collectFocusable(g.getChildAt(i), out);
        }
    }
    /** Panel focus rows (v2.0): every horizontal LinearLayout in
     *  the section is ONE row in visual order (AddApp/Apps/theme/
     *  wallpaper 4-5 per row, More scroll row, button rows);
     *  fields/checkboxes are their own row. Deterministic — the
     *  old geometric nearest-centre search skipped options when
     *  rows were partly below the fold and focus slid behind. */
    private void collectPanelRows(View v, java.util.List<java.util.List<View>> rows) {
        if (v == null || v.getVisibility() != View.VISIBLE) return;
        if (isScrollContainer(v)) { // v2.2: recurse, never a row itself
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++)
                collectPanelRows(g.getChildAt(i), rows);
            return;
        }
        if (v.isFocusable() && v.isEnabled()) {
            rows.add(java.util.Collections.singletonList(v));
            return;
        }
        if (v instanceof LinearLayout
                && ((LinearLayout) v).getOrientation() == LinearLayout.HORIZONTAL) {
            java.util.List<View> row = new ArrayList<>();
            collectFocusable(v, row);
            if (!row.isEmpty()) { rows.add(row); return; }
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++)
                collectPanelRows(g.getChildAt(i), rows);
        }
    }
    private java.util.List<java.util.List<View>> panelRows() {
        java.util.List<java.util.List<View>> rows = new ArrayList<>();
        collectPanelRows(panel, rows);
        return rows;
    }
    /** Section D-pad (v2.0): Left/Right step through EVERY option
     *  in row order — Right on the 4th card goes to the 1st card
     *  of the next row, Left on the 1st goes back to the 4th of
     *  the row above — so no option in a 4-option row is skipped.
     *  Up/Down go to the nearest column in the row above/below.
     *  Returns false ONLY on Down at the last row (dock tab). */
    private boolean moveInPanel(View f, int code) {
        java.util.List<java.util.List<View>> rows = panelRows();
        if (rows.isEmpty()) return false;
        int cur = -1, idx = 0;
        for (int i = 0; i < rows.size(); i++) {
            int j = rows.get(i).indexOf(f);
            if (j >= 0) { cur = i; idx = j; break; }
        }
        if (cur < 0) { // focus lost/hidden: land on first real option
            View first = firstFocusable(panel);
            focusView(first != null ? first : rows.get(0).get(0));
            return true;
        }
        java.util.List<View> row = rows.get(cur);
        if (code == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (idx < row.size() - 1) focusView(row.get(idx + 1));
            else if (cur < rows.size() - 1) focusView(rows.get(cur + 1).get(0));
            return true; // last option overall: stay
        }
        if (code == KeyEvent.KEYCODE_DPAD_LEFT) {
            if (idx > 0) focusView(row.get(idx - 1));
            else if (cur > 0) {
                java.util.List<View> up = rows.get(cur - 1);
                focusView(up.get(up.size() - 1));
            }
            return true; // first option overall: stay
        }
        boolean down = code == KeyEvent.KEYCODE_DPAD_DOWN;
        int next = down ? cur + 1 : cur - 1;
        if (next < 0) return true; // top row: stay, no jump to dock/home
        if (next >= rows.size()) return false; // bottom: caller -> dock tab
        java.util.List<View> target = rows.get(next);
        // Down from the popup X returns to the first option.
        if (down && f.getContentDescription() != null
                && "Close".equals(f.getContentDescription().toString())) {
            focusView(target.get(0));
            return true;
        }
        // Nearest column by centre X (exact column in equal grids);
        // fall back to same index before first layout.
        int col = Math.min(idx, target.size() - 1);
        if (f.getWidth() > 0 && target.get(0).getWidth() > 0) {
            int[] fp = new int[2]; f.getLocationOnScreen(fp);
            float fx = fp[0] + f.getWidth() / 2f;
            float best = Float.MAX_VALUE;
            for (int i = 0; i < target.size(); i++) {
                View v = target.get(i);
                int[] vp = new int[2]; v.getLocationOnScreen(vp);
                float d = Math.abs(vp[0] + v.getWidth() / 2f - fx);
                if (d < best) { best = d; col = i; }
            }
        }
        focusView(target.get(col));
        return true;
    }

    private int blendWhite(int c, float f) {
        int r = (int)(Color.red(c) + (255 - Color.red(c)) * f);
        int g = (int)(Color.green(c) + (255 - Color.green(c)) * f);
        int b = (int)(Color.blue(c) + (255 - Color.blue(c)) * f);
        return Color.rgb(r, g, b);
    }
    private int onAccentText() {
        return theme.gradeInk; // readable text on this theme grading
    }
    /** Selected bottom tab (Home / Jarvis / any screen) is filled
     *  with the SELECTED THEME accent->accent2 gradient, so changing
     *  theme recolours the Home/Jarvis tab (MAYUR 2026-12-21).
     *  Unselected tabs stay transparent glass; focus gets accent ring. */
    private void refreshNavSelection() {
        for (int i = 0; i < navButtons.size(); i++) {
            Button b = navButtons.get(i);
            boolean selected = navNames.get(i).equals(screen)
                    || (screen.equals("Apps") && navNames.get(i).equals("Media Wall"));
            // Colour grading like MAYUR screenshot: soft light
            // accent -> accent -> accent2 (theme-based, every theme)
            GradientDrawable sel = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    themeGrading(255));
            sel.setCornerRadius(dp(999)); // true oval pill
            sel.setStroke(Math.max(1, dp(1)), 0xCCFFFFFF); // thin light border
            // v1.8: FOCUSED dock option = true oval pill filled
            // with the APPLIED THEME gradient + thick white edge
            // (selected-but-unfocused = same gradient, thin edge),
            // so the option you are about to click is unmistakable
            // and its shape never jumps.
            GradientDrawable foc = themeGradientBg(999, 3);
            GradientDrawable un = new GradientDrawable();
            un.setColor(0x00000000); un.setCornerRadius(dp(999)); // true oval pill
            un.setStroke(0, 0x00000000); // transparent — sits directly on wallpaper
            StateListDrawable sd = new StateListDrawable();
            sd.addState(new int[]{android.R.attr.state_focused}, foc);
            sd.addState(new int[]{}, selected ? sel : un);
            b.setBackground(sd);
            boolean focused = b.isFocused();
            int navInk = (focused || selected) ? onAccentText()
                    : (theme.light ? 0xFF14202A : 0xE6FFFFFF);
            b.setTextColor(navInk);
            // Vector dock icon, recoloured with its label, intrinsic
            // bounds so it can never render blank/clipped on TV. This is
            // drawn, not a font glyph, so it cannot disappear on TVs
            // whose font lacks the old unicode symbols.
            DockIconDrawable dockIcon = new DockIconDrawable(
                    navNames.get(i), dp(20), navInk); // v1.8 full-size bottom icon pack, same optical size every option
            optionIcons.put(b, dockIcon);
            b.setCompoundDrawablesWithIntrinsicBounds(dockIcon, null, null, null);
            b.setCompoundDrawablePadding(dp(7));
            b.setTypeface(Typeface.create("sans-serif",
                    (selected || focused) ? Typeface.BOLD : Typeface.NORMAL));
        }
    }

    /** More: every other screen, so bottom row stays neat. */
    private void showMore() {
        LinearLayout c = card("More");
        line(c, "Memory, Brief, Day, Checks, Approvals, Build, Gestures, Car, Energy, Security, Prayer and Try it — kept here so the bottom home row stays neat.");
        String[] rest = {"Remote", "Memory", "Brief", "Day", "Checks", "Approvals",
                "Build", "Gestures", "Car", "Energy", "Security",
                "Prayer", "Try it", "Themes", "Account"};
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String s : rest) row.addView(button(s, v -> show(s)));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setFocusable(false); // v2.2: More buttons take focus, not the scroller
        hs.addView(row);
        c.addView(hs);
        panel.addView(c);
    }

    private void buildNav() {
        navRow.removeAllViews();
        navButtons.clear(); navNames.clear();
        navRow.setGravity(Gravity.CENTER);
        // Bottom HOME icon set — neat main row only (MAYUR 2026-12-21):
        // Home, Jarvis, Lights, Media Wall, Music, Cricket, News,
        // More, Settings. Everything else lives inside More.
        String[] screens = guest
                ? new String[]{"Home", "Media Wall", "Music", "Cricket", "News", "Guest"}
                : new String[]{"Home", "Jarvis", "Lights", "Media Wall", "Music",
                        "Cricket", "News", "More", "Settings"};
        navRow.setWeightSum(screens.length);
        for (String s : screens) {
            Button b = button(s.equals("Media Wall") ? "Media" : s, v -> show(s)); // reference label "Media"
            ts(b, 20); // reference dock text size: big readable labels
            b.setGravity(Gravity.CENTER); // icon+name centred in its equal cell
            b.setSingleLine(true); b.setIncludeFontPadding(false);
            b.setEllipsize(android.text.TextUtils.TruncateAt.END);
            b.setMinHeight(dp(46)); b.setMinimumHeight(dp(46));
            b.setMinWidth(0); b.setMinimumWidth(0);
            b.setPadding(dp(4), 0, dp(4), 0); // equal cells give the spacing, not padding
            // v1.9 overlap fix: NO focus scale in the dock — the
            // 1.02 lift made the focused Jarvis pill touch/overlap
            // the neighbouring Home pill in the photo. Gradient
            // pill + white edge alone shows focus, shape exact.
            b.setOnFocusChangeListener((v, f) -> {
                refreshNavSelection(); // theme-gradient focus pill
                v.setScaleX(1f); v.setScaleY(1f);
            });
            // EQUAL cell for every option (0 width + weight 1):
            // Home/Jarvis/Lights/Media Wall/Music/Cricket/News/
            // More/Settings all same width, same height, same
            // centre line in the dock row.
            LinearLayout.LayoutParams nlp =
                    new LinearLayout.LayoutParams(0, dp(46), 1f);
            nlp.setMargins(dp(5), 0, dp(5), 0); // v1.9: clear 10dp gap, pills never touch
            b.setLayoutParams(nlp);
            navButtons.add(b); navNames.add(s);
            navRow.addView(b);
        }
        refreshNavSelection();
        // v1.7: never yank focus back to Home on rebuild — land on
        // the current screen tab (Home only on first start).
        int selTab = Math.max(0, navNames.indexOf(screen));
        if (!navButtons.isEmpty())
            focusView(navButtons.get(Math.min(selTab, navButtons.size() - 1)));
        buildAppsDock();
    }

    /** Bottom apps row: only user-added apps + Add tile (2026-12-23).
     *  Disney+, Spotify, JioCinema, Zee5, SonyLIV, Play Store,
     *  Settings. Real installed app icon when present, otherwise a
     *  brand-colour tile. D-pad focus: scale + accent ring. Tap
     *  opens the app (openApp: honest not-installed -> Media Wall).
     *  Guest mode hides Play Store + Settings. */
    private void buildAppsDock() {
        if (appsDock == null) return;
        appsDock.removeAllViews(); appTiles.clear();
        // NO pre-set app tiles (MAYUR 2026-12-23): the row starts
        // with ONLY the "+" Add tile. Apps appear only after the
        // user adds them from the TV's installed apps, with real
        // original icons, launching the real app. Persisted.
        for (String pkg : pinnedPackages()) {
            try {
                String label = getPackageManager()
                        .getApplicationLabel(getPackageManager()
                                .getApplicationInfo(pkg, 0)).toString();
                appsDock.addView(appTile(label, pkg, true));
            } catch (Exception ignore) {}
        }
        if (!guest) appsDock.addView(plusTile());
        wireFocus();
    }
    /** Added apps in the order the user added them (persisted). */
    private java.util.List<String> pinnedPackages() {
        android.content.SharedPreferences sp = getSharedPreferences("dock", 0);
        java.util.List<String> out = new ArrayList<>();
        String order = sp.getString("pinned_order", "");
        if (order != null && !order.isEmpty())
            for (String pkg : order.split(",")) if (!pkg.isEmpty()) out.add(pkg);
        if (out.isEmpty()) // migrate older unordered set
            out.addAll(sp.getStringSet("pinned", new HashSet<>()));
        return out;
    }
    private void savePinned(java.util.List<String> pkgs) {
        StringBuilder sb = new StringBuilder();
        for (String pkg : pkgs) { if (sb.length() > 0) sb.append(','); sb.append(pkg); }
        getSharedPreferences("dock", 0).edit()
                .putString("pinned_order", sb.toString())
                .putStringSet("pinned", new HashSet<>(pkgs)).apply();
    }
    private void launchPackage(String pkg) {
        try {
            Intent i = getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
            if (i == null) i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); return; }
        } catch (Exception ignore) {}
        status("That app cannot be opened from here.");
    }
    /** White-light selection overlay (MAYUR 2026-12-23), real-TV
     *  style: bright white translucent wash over the tile + thick
     *  white ring + outer white glow layer. Used for app tiles and
     *  the "+" tile; top 5 icons draw the same in TopIconView. */
    private Drawable whiteLightBg(int cornerRad) {
        // v1.8: focused app tile/card = applied-theme GRADIENT
        // ring in the tile's exact rounded shape (outer radius =
        // tile radius, no oversized glow layer), dark inner card
        // so the real app icon colours stay fully visible.
        return gradientRingBg(cornerRad, 0xFF1A1E26);
    }
    private View.OnFocusChangeListener whiteLightFocus() {
        return (v, f) -> {
            v.setTranslationZ(f ? dp(4) : 0f); // v2.0: no bringToFront (reorders app row)
            v.setElevation(f ? dp(12) : 0f);
            v.animate().scaleX(f ? 1.05f : 1f).scaleY(f ? 1.05f : 1f)
                    .setDuration(140).start();
        };
    }
    /** Real installed-app icon as a bitmap (v1.4 fix). Setting an
     *  AdaptiveIconDrawable / leanback banner drawable straight on an
     *  ImageView rendered invisible/clipped on many TVs (no bounds,
     *  huge intrinsic size). Drawing it into a fixed bitmap with
     *  explicit bounds always shows the real icon. */
    private android.graphics.Bitmap appIconBitmap(String pkg, int sizePx) {
        try {
            PackageManager pm = getPackageManager();
            Drawable d = null;
            try { d = pm.getApplicationIcon(pkg); } catch (Throwable ignore) {}
            if (d == null) {
                Intent li = pm.getLeanbackLaunchIntentForPackage(pkg);
                if (li == null) li = pm.getLaunchIntentForPackage(pkg);
                if (li != null && li.getComponent() != null)
                    d = pm.getActivityIcon(li.getComponent());
            }
            if (d == null) return null;
            return drawableBitmap(d, sizePx);
        } catch (Throwable t) { return null; }
    }
    private android.graphics.Bitmap drawableBitmap(Drawable d, int sizePx) {
        try {
            int size = Math.max(24, sizePx);
            android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(
                    size, size, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas cv = new android.graphics.Canvas(bmp);
            // Adaptive icons: background full-bleed + foreground inset,
            // exactly how the TV home screen masks them.
            if (Build.VERSION.SDK_INT >= 26
                    && d instanceof android.graphics.drawable.AdaptiveIconDrawable) {
                android.graphics.drawable.AdaptiveIconDrawable ad =
                        (android.graphics.drawable.AdaptiveIconDrawable) d;
                Drawable bg = ad.getBackground(), fg = ad.getForeground();
                if (bg != null) { bg.setBounds(0, 0, size, size); bg.draw(cv); }
                else cv.drawColor(0xFFFFFFFF);
                if (fg != null) {
                    int inset = (int) (size * 0.16f);
                    fg.setBounds(inset, inset, size - inset, size - inset);
                    fg.draw(cv);
                }
                return bmp;
            }
            int iw = d.getIntrinsicWidth(), ih = d.getIntrinsicHeight();
            if (iw > size * 2 && ih > 0) { // wide TV banner: centre-crop square
                float scale = (float) size / ih;
                int w = Math.round(iw * scale);
                d.setBounds((size - w) / 2, 0, (size + w) / 2, size);
            } else {
                d.setBounds(0, 0, size, size);
            }
            d.draw(cv);
            return bmp;
        } catch (Throwable t) { return null; }
    }
    private ImageView appIconView(String pkg, String label, int sizeDp) {
        ImageView img = new ImageView(this);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        img.setAdjustViewBounds(false);
        android.graphics.Bitmap bmp = appIconBitmap(pkg, dp(sizeDp) * 2);
        if (bmp != null) img.setImageBitmap(bmp);
        else { // v1.8 icon-pack fallback: proper app icon, never blank
            img.setImageDrawable(new DockIconDrawable("Apps", dp(sizeDp),
                    Color.WHITE));
            img.setContentDescription(label);
        }
        return img;
    }

    /** One dock tile for a real installed app (real icon + label). */
    private LinearLayout appTile(String name, String pkg, boolean pinnedApp) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setFocusable(true); tile.setClickable(true);
        tile.setContentDescription("Open " + name);
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0x731A1E26, 0x6611141A});
        bg.setCornerRadius(dp(16));
        bg.setStroke(Math.max(1, dp(1)), withAlpha(theme.accent, 110));
        StateListDrawable sd = new StateListDrawable();
        sd.addState(new int[]{android.R.attr.state_focused}, whiteLightBg(16));
        sd.addState(new int[]{}, bg);
        tile.setBackground(sd);
        tile.setClipChildren(false); tile.setClipToPadding(false);
        tile.setPadding(dp(6), dp(6), dp(6), dp(6));
        android.graphics.Bitmap iconBmp = appIconBitmap(pkg, dp(144)); // v2.2 big tile icon
        if (iconBmp != null) {
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            img.setImageBitmap(iconBmp);
            tile.addView(img, new LinearLayout.LayoutParams(dp(72), dp(72)));
        } else { // v1.8 icon-pack fallback instead of a bare letter
            ImageView g = new ImageView(this);
            g.setScaleType(ImageView.ScaleType.FIT_CENTER);
            g.setImageDrawable(new DockIconDrawable("Apps", dp(64),
                    Color.WHITE));
            tile.addView(g, new LinearLayout.LayoutParams(-1, dp(72)));
        }
        TextView label = text(name, 15, Color.WHITE);
        label.setGravity(Gravity.CENTER); label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setIncludeFontPadding(false);
        label.setPadding(0, dp(4), 0, 0);
        tile.addView(label, new LinearLayout.LayoutParams(-1, dp(22)));
        tile.setOnFocusChangeListener(whiteLightFocus());
        tile.setOnClickListener(v -> launchPackage(pkg)); // real app, original icon
        // v2.2: NO long-press remove on pinned tiles. Hold-OK is
        // Jarvis (600 ms); the old long-click fired first and
        // deleted the pinned app instead of waking Jarvis.
        // Remove an app in + Add app (tap the pinned app again).
        tile.setLongClickable(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(168), dp(116));
        lp.setMargins(dp(8), dp(6), dp(8), dp(6)); // 16dp gap between app cards, like reference App library
        tile.setLayoutParams(lp);
        appTiles.add(tile);
        return tile;
    }
    /** "+" tile: add apps from the TV's installed apps (MAYUR 2026-12-23). */
    private LinearLayout plusTile() {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setFocusable(true); tile.setClickable(true);
        tile.setContentDescription("Add app to dock");
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x661A1E26); bg.setCornerRadius(dp(16));
        bg.setStroke(Math.max(1, dp(1)), 0x66FFFFFF);
        StateListDrawable sd = new StateListDrawable();
        sd.addState(new int[]{android.R.attr.state_focused}, whiteLightBg(16));
        sd.addState(new int[]{}, bg);
        tile.setBackground(sd);
        ImageView plus = new ImageView(this); // v1.8 vector add icon
        plus.setScaleType(ImageView.ScaleType.FIT_CENTER);
        plus.setImageDrawable(new DockIconDrawable("Add app", dp(56),
                Color.WHITE));
        tile.addView(plus, new LinearLayout.LayoutParams(-1, dp(72)));
        TextView label = text("Add app", 15, Color.WHITE);
        label.setGravity(Gravity.CENTER); label.setIncludeFontPadding(false);
        tile.addView(label, new LinearLayout.LayoutParams(-1, dp(22)));
        tile.setOnFocusChangeListener(whiteLightFocus());
        tile.setOnClickListener(v -> show("AddApp"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(168), dp(116));
        lp.setMargins(dp(8), dp(6), dp(8), dp(6)); // 16dp gap between app cards, like reference App library
        tile.setLayoutParams(lp);
        appTiles.add(tile);
        return tile;
    }
    /** App-library card (v1.7, reference photo): dark card, real
     *  icon centred, name under it, 16dp gap to the next card,
     *  focused = thick white ring on dark card. */
    private LinearLayout sectionAppCard(String label, String pkg,
            boolean marked, View.OnClickListener click) {
        LinearLayout cardV = new LinearLayout(this);
        cardV.setOrientation(LinearLayout.VERTICAL);
        cardV.setGravity(Gravity.CENTER);
        cardV.setPadding(dp(12), dp(16), dp(12), dp(12));
        Drawable normal = glossyGlass(20, 0xD93A3D44, 0xD924262B);
        Drawable focused = whiteGlossyFocus(20, theme.accent); // white row like reference
        StateListDrawable sd = new StateListDrawable();
        sd.addState(new int[]{android.R.attr.state_focused}, focused);
        sd.addState(new int[]{}, normal);
        cardV.setBackground(sd);
        cardV.setFocusable(true); cardV.setClickable(true);
        cardV.setContentDescription(label);
        ImageView img = appIconView(pkg, label, 64);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(64), dp(64));
        ilp.gravity = Gravity.CENTER_HORIZONTAL;
        cardV.addView(img, ilp);
        TextView n = text((marked ? "\u2713 " : "") + label, 15, Color.WHITE);
        n.setGravity(Gravity.CENTER); n.setSingleLine(true);
        n.setEllipsize(TextUtils.TruncateAt.END);
        n.setPadding(0, dp(10), 0, 0);
        cardV.addView(n, new LinearLayout.LayoutParams(-1, -2));
        cardV.setOnFocusChangeListener((v, f) -> {
            n.setTextColor(f ? 0xFF111318 : Color.WHITE);
            v.setTranslationZ(f ? dp(4) : 0f); // v2.0: no bringToFront (focused card slid to end of its 4-card row)
            v.animate().scaleX(f ? 1.03f : 1f).scaleY(f ? 1.03f : 1f)
                    .setDuration(120).start();
        });
        cardV.setOnClickListener(click);
        return cardV;
    }
    /** App picker popup: every installed TV app, real icon, tap = pin/unpin. */
    private void showAppPicker() {
        LinearLayout c = card("Add app to dock — tap to add, tap again to remove");
        PackageManager pm = getPackageManager();
        java.util.Set<String> pinned = new HashSet<>(getSharedPreferences("dock", 0)
                .getStringSet("pinned", new HashSet<>()));
        List<String[]> apps = new ArrayList<>();
        for (java.util.Map.Entry<String,String> e : installedApps().entrySet()) {
            try {
                String label = pm.getApplicationLabel(
                        pm.getApplicationInfo(e.getValue(), 0)).toString();
                apps.add(new String[]{label, e.getValue()});
            } catch (Exception ignore) {}
        }
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        LinearLayout row = null;
        for (int i = 0; i < apps.size(); i++) {
            if (i % 4 == 0) row = rowOf(c);
            String label = apps.get(i)[0], pkg = apps.get(i)[1];
            boolean isPinned = pinned.contains(pkg);
            LinearLayout cardV = sectionAppCard(label, pkg, isPinned, v -> {
                java.util.List<String> pp = pinnedPackages();
                if (pp.contains(pkg)) { pp.remove(pkg); status(label + " removed from dock."); }
                else { pp.add(pkg); status(label + " added to dock."); }
                savePinned(pp);
                buildAppsDock();
                show("AddApp"); // refresh checkmarks, stay in picker
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(150), 1f);
            lp.setMargins(dp(8), dp(8), dp(8), dp(8)); // 16dp app gap like reference
            cardV.setLayoutParams(lp);
            row.addView(cardV);
        }
        if (apps.isEmpty()) line(c, "No installed apps found on this TV.");
        LinearLayout r = rowOf(c);
        r.addView(button("Done", v -> show("Home")));
    }

    private void updateGreeting() {
        greeting.setText("HOME"); // just HOME, not the name (MAYUR 2026-12-21)
        java.text.SimpleDateFormat df =
                new java.text.SimpleDateFormat("EEE d MMM", Locale.ENGLISH); // day + date like reference, fits same size as time
        dateLine.setText(df.format(new java.util.Date()));
        // Weather is REAL (Open-Meteo) — never tagged SAMPLE.
        // Only an offline, never-loaded fallback is labelled.
        weatherLine.setText(condText + " " + tempText + " \u00B7 " + store.place()
                + (weatherReal ? "" : " \u00B7 offline"));
        whoLine.setText(guest ? "○ Guest" : "● Home");
    }

    private void show(String s) {
        if (guest && !s.equals("Home") && !s.equals("Media Wall")
                && !s.equals("Music") && !s.equals("Cricket")
                && !s.equals("News") && !s.equals("Guest")
                && !s.equals("Input") && !s.equals("Account")
                && !s.equals("Wallpaper") && !s.equals("Display")) s = "Guest";
        // v2.0 same-screen rebuild (AddApp pin/unpin, wallpaper
        // select, Lights toggle, theme apply, delete...): remember
        // WHICH option was focused so focus returns to that same
        // option, not the first one. Index in panel order.
        final int restoreIdx;
        if (s.equals(screen) && !s.equals("Home")) {
            java.util.List<View> before = new ArrayList<>();
            collectFocusable(panel, before);
            restoreIdx = before.indexOf(getCurrentFocus());
        } else restoreIdx = -1;
        // v2.2: same-screen Home rebuild (weather refresh, theme
        // apply) must not yank focus from chips/panels to the Home
        // tab. Remember WHICH home row + index had focus; the new
        // chip/panel button at that spot gets it back below.
        final String[] homeRestore = (s.equals("Home")
                && screen.equals("Home")) ? homeFocusTag() : null;
        screen = s;
        final int gen = ++showGen;
        refreshNavSelection(); // Home/Jarvis tab colour = selected theme
        if (themeFx != null) themeFx.setVisibility(s.equals("Home") ? View.VISIBLE : View.GONE); // theme overlay Home only
        boolean popup = isPopup(s);
        boolean home = s.equals("Home");
        // SECTION PANEL (v1.7, reference photos): any section open
        // = solid dark panel only, home screen NOT seen behind it.
        // Home layout itself is unchanged when you go back.
        if (overlayDim != null)
            overlayDim.setVisibility(home ? View.GONE : View.VISIBLE);
        panel.removeAllViews();
        homeLayout.setVisibility(home ? View.VISIBLE : View.GONE);
        if (appsDockRow != null)
            appsDockRow.setVisibility(home ? View.VISIBLE : View.GONE);
        // v2.2 FULL SECTION ONLY: clicked option opens ONE full
        // section — no inner card/tab, and no header/dock tab
        // around it. Back (or Close) returns Home with dock.
        if (topRowView != null)
            topRowView.setVisibility(home ? View.VISIBLE : View.GONE);
        if (dockRowView != null)
            dockRowView.setVisibility(home ? View.VISIBLE : View.GONE);
        scrollPanel.setVisibility(home ? View.GONE : View.VISIBLE);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(-1, 0, 1f);
        // v2.2: every section is ONE full section (popups too —
        // no narrow inner tab at 210dp side margins).
        if (!home) spLp.setMargins(0, dp(6), 0, dp(6));
        scrollPanel.setBackground(home ? null : sectionPanelBg());
        scrollPanel.setLayoutParams(spLp);
        updateGreeting();
        try {
        switch (s) {
            case "Apps": case "Media Wall": showApps(); break;
            case "Car": showSimple("Car", "Range, fuel and battery from Home Assistant via the home server."); break;
            case "Energy": showSimple("Energy", "Today's usage and cost from Home Assistant via the home server."); break;
            case "Security": showSimple("Security", "All quiet. Locks and alarm are never controlled from the remote."); break;
            case "Prayer": showSimple("Prayer", "Prayer times for " + store.place() + " (server feed)."); break;
            case "Try it": showTryIt(); break;
            case "Lights": showLights(); break;
            case "Music": showMusic(); break;
            case "Cricket": showCricket(); break;
            case "News": showNews(); break;
            case "Jarvis": showJarvis(); break;
            case "Memory": showMemory(); break;
            case "Brief": showBrief(); break;
            case "Day": showDay(); break;
            case "Checks": showChecks(); break;
            case "Approvals": showApprovals(); break;
            case "Build": showBuild(); break;
            case "Gestures": showGestures(); break;
            case "More": showMore(); break;
            case "Settings": showSettings(); break;
            case "Remote": showRemote(); break;
            case "Input": showInputDevices(); break;
            case "Account": showAccount(); break;
            case "Themes": showThemes(); break;
            case "Wallpaper": showWallpaperOverlay(); break;
            case "Display": showSimple("Monitor / Display",
                    "Display, picture and HDMI-CEC settings live in TV Settings. "
                    + "Use the Input icon for Sources, Wallpaper icon to change wallpaper.",
                    false); break; // real guidance, not sample data
            case "Guest": showGuest(); break;
            case "AddApp": showAppPicker(); break;
            default: showHome();
        }
        } catch (Throwable t) {
            // v1.4: no option may crash the launcher. Show a safe card.
            try {
                panel.removeAllViews();
                LinearLayout c = card(s);
                line(c, "This option could not open on this TV. Press Back for Home.");
                LinearLayout r = rowOf(c);
                r.addView(button("Back home", v -> show("Home")));
            } catch (Throwable ignore) {}
            status(s + " could not open — Back for Home.");
        }
        if (popup) {
            // X close button pinned at the top of the popup card.
            LinearLayout xRow = new LinearLayout(this);
            xRow.setGravity(Gravity.END);
            Button x = button("\u2715", v -> show("Home"));
            x.setContentDescription("Close");
            ts(x, 18);
            xRow.addView(x, new LinearLayout.LayoutParams(dp(56), dp(48)));
            panel.addView(xRow, 0);
        }
        // LIGHTWEIGHT TRANSITIONS (MAYUR 2026-12-23): short
        // fade+rise/scale only, hardware-accelerated transforms,
        // no blur — smooth on low-end and every brand TV.
        if (popup) {
            scrollPanel.setAlpha(0f);
            scrollPanel.setScaleX(0.97f); scrollPanel.setScaleY(0.97f);
            scrollPanel.setTranslationY(dp(14));
            scrollPanel.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .translationY(0).setDuration(200).start();
        } else if (!home) {
            scrollPanel.setAlpha(0f); scrollPanel.setTranslationY(dp(18));
            scrollPanel.animate().alpha(1f).translationY(0)
                    .setDuration(220).start();
        } else {
            homeLayout.setAlpha(0f); homeLayout.setTranslationY(dp(10));
            homeLayout.animate().alpha(1f).translationY(0)
                    .setDuration(200).start();
            if (appsDockRow != null) {
                appsDockRow.setAlpha(0f);
                appsDockRow.animate().alpha(1f).setDuration(240).start();
            }
        }
        if (home) {
            wireFocus();
            if (homeRestore != null && restoreHomeFocus(homeRestore)) {
                // focus preserved across the rebuild (v2.2)
            } else {
                // Returning Home: focus stays where it was if still
                // valid; only a lost focus lands, on the Home tab.
                View f = getCurrentFocus();
                if (f == null || homeRowOf(f) == null) {
                    if (!navButtons.isEmpty()) focusView(navButtons.get(0));
                }
            }
        } else {
            // Land focus inside the opened section, never lost.
            // Generation guard: a stale post from an earlier screen
            // must never pull focus back (Home/Jarvis bounce, v1.7).
            if (restoreIdx < 0) scrollPanel.scrollTo(0, 0); // new section starts at top, first options visible
            scrollPanel.post(() -> {
                if (gen != showGen) return;
                View first = null;
                if (restoreIdx >= 0) {
                    java.util.List<View> opts = new ArrayList<>();
                    collectFocusable(panel, opts);
                    if (!opts.isEmpty())
                        first = opts.get(Math.min(restoreIdx, opts.size() - 1));
                }
                if (first == null && restoreIdx < 0
                        && (screen.equals("Remote")
                            || screen.equals("Checks"))) {
                    // v2.2: opening Remote/Checks must show the
                    // QR/PIN at the top — focus Close/top WITHOUT
                    // scrolling past it to Disconnect/Save below.
                    View top = closeButton(panel);
                    if (top == null) top = firstFocusable(panel);
                    if (top != null) { focusAtTop(top); return; }
                }
                if (first == null && restoreIdx < 0
                        && (screen.equals("Memory")
                            || screen.equals("Approvals"))) {
                    // v2.2: never open on Delete/Cancel request.
                    first = firstSafeButton();
                }
                if (first == null) first = firstFocusable(panel);
                if (first != null) focusView(first);
                else if (!navButtons.isEmpty()) {
                    int sel = Math.max(0, navNames.indexOf(screen));
                    focusView(navButtons.get(Math.min(sel, navButtons.size() - 1)));
                }
            });
        }
    }
    private View firstFocusable(View v) {
        if (v == null || v.getVisibility() != View.VISIBLE) return null;
        // v2.2: skip scroll containers (recurse to real options)
        // and the popup X (Down from X is handled in moveInPanel).
        if (!isScrollContainer(v) && v.isFocusable() && v.isEnabled()
                && !(v instanceof Button
                     && "\u2715".equals(((Button) v).getText().toString())))
            return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View f = firstFocusable(g.getChildAt(i));
                if (f != null) return f;
            }
        }
        return null;
    }
    /** Popup X / Close button at the top of the panel, or null. */
    private View closeButton(View v) {
        if (v == null || v.getVisibility() != View.VISIBLE) return null;
        if (v instanceof Button
                && ("\u2715".equals(((Button) v).getText().toString())
                    || "Close".equals(String.valueOf(
                            v.getContentDescription()))))
            return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View f = closeButton(g.getChildAt(i));
                if (f != null) return f;
            }
        }
        return null;
    }
    /** First safe (non-destructive) button, for initial focus on
     *  Memory/Approvals (v2.2): opening the screen must never land
     *  on Delete / Cancel request, where one stray OK destroys. */
    private View firstSafeButton() {
        java.util.List<View> opts = new ArrayList<>();
        collectFocusable(panel, opts);
        for (View v : opts) {
            if (!(v instanceof Button)) continue;
            String t = ((Button) v).getText().toString().trim();
            if (t.equals("\u2715") || t.startsWith("Delete")
                    || t.startsWith("Cancel") || t.startsWith("Remove")
                    || t.startsWith("Disconnect")) continue;
            return v;
        }
        return null;
    }
    /** Focus without scrolling the panel (v2.2 Remote/Checks):
     *  QR/PIN stays on screen, panel pinned to the top. */
    private void focusAtTop(View v) {
        if (v == null) return;
        v.requestFocus();
        scrollPanel.post(() -> scrollPanel.scrollTo(0, 0));
    }

    private void showHome() {
        // v2.3 (MAYUR catch): TODAY (left) + LIVE SIDE NOTE below
        // it, above the big app tiles, + HOME NOW (right) are
        // ALWAYS on Home — never hidden. Previous home layout.
        todayPanel.setVisibility(View.VISIBLE);
        homeNowPanel.setVisibility(View.VISIBLE);
        sideNotePanel.setVisibility(View.VISIBLE);
        homeExtraButtons.clear();
        defaultLauncherBtn = null; allowCalendarBtn = null;
        // Rebuild side panels (keep title child only; no underlines).
        while (todayPanel.getChildCount() > 1) todayPanel.removeViewAt(1);
        while (homeNowPanel.getChildCount() > 1) homeNowPanel.removeViewAt(1);
        suggestCol.removeAllViews();
        if (guest) {
            infoRow(todayPanel, "▦", "Apps & casting", "Nothing private", true);
            infoRow(todayPanel, "☀", condText + " " + tempText, weatherDetail, true);
            infoRow(todayPanel, "★", "Cricket", "Live scores", true);
            infoRow(homeNowPanel, "○", "Guest mode", "PIN unlock in Guest", true);
            infoRow(homeNowPanel, "⬢", networkTitle(), networkDetail(), true);
        } else {
            // TODAY — real calendar (if permission) + real weather.
            infoRow(todayPanel, "☀", condText + " " + tempText + " · " + store.place(),
                    weatherDetail, true);
            java.util.List<String[]> events = todayEvents();
            if (events == null) {
                infoRow(todayPanel, "CAL", "Calendar", "Permission needed — tap below", true);
                Button allow = button("Allow calendar", v -> requestCalendar());
                allow.setSingleLine(true); allow.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, dp(42));
                alp.setMargins(0, dp(4), 0, dp(2)); allow.setLayoutParams(alp);
                todayPanel.addView(allow);
                allowCalendarBtn = allow;
                homeExtraButtons.add(allow); // D-pad reachable (v2.0)
            } else if (events.isEmpty()) {
                infoRow(todayPanel, "CAL", "Calendar", "No events today", true);
            } else {
                // v2.3: ONE calendar row (first event, +count of the
                // rest). Uncapped events grew TODAY until it pushed
                // the LIVE SIDE NOTE below it off the home screen
                // (MAYUR catch) — previous home layout proportions.
                String[] e = events.get(0);
                String sub = e[1] + (events.size() > 1
                        ? " · +" + (events.size() - 1) + " more today" : "");
                infoRow(todayPanel, "CAL", e[0], sub, true);
            }
            infoRow(todayPanel, "◷", new java.text.SimpleDateFormat(
                    "EEE d MMM · h:mm a", Locale.ENGLISH).format(new java.util.Date()),
                    "Real TV clock", true);
            // HOME NOW — real device/network state Android exposes.
            // Lights/car/energy stay labelled sample/server: a launcher
            // cannot invent house sensors without the home server.
            infoRow(homeNowPanel, "⬢", networkTitle(), networkDetail(), true);
            infoRow(homeNowPanel, "▣", Build.MANUFACTURER + " " + Build.MODEL,
                    "Android " + Build.VERSION.RELEASE + " · up " + uptimeText(), true);
            infoRow(homeNowPanel, "⚡", storageText(), ramText(), true);
            infoRow(homeNowPanel, "▦", installedAppsText(),
                    wallpaperText(), true);
            infoRow(homeNowPanel, "⌂", isDefaultLauncher()
                            ? "Default launcher: ON" : "Default launcher: not set",
                    isDefaultLauncher()
                            ? "Home opens this · tap below to change/unlock"
                            : "Tap below — choose this or TV launcher", true);
            // Another option in Home Now (MAYUR 2026-12-21):
            Button def = button(isDefaultLauncher()
                    ? "Default launcher settings" : "Set as default launcher",
                    v -> requestDefaultLauncher());
            // Match bottom Home/Jarvis selected grading + true oval
            // pill shape exactly (MAYUR 2026-12-23): radius is half
            // the 48dp button height, so both ends are full semicircles
            // like the selected dock option — not a rectangle.
            GradientDrawable defBg = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT, themeGrading(255));
            defBg.setCornerRadius(dp(24)); defBg.setStroke(Math.max(1, dp(1)), 0xCCFFFFFF); // thin light border
            GradientDrawable defBgF = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT, themeGrading(255));
            defBgF.setCornerRadius(dp(24)); defBgF.setStroke(dp(3), Color.WHITE);
            StateListDrawable defSd = new StateListDrawable();
            defSd.addState(new int[]{android.R.attr.state_focused}, defBgF);
            defSd.addState(new int[]{}, defBg);
            def.setBackground(defSd); def.setTextColor(onAccentText());
            DockIconDrawable defIcon = new DockIconDrawable("Home", dp(20),
                    onAccentText());
            optionIcons.put(def, defIcon);
            def.setCompoundDrawablesWithIntrinsicBounds(defIcon, null, null, null);
            def.setCompoundDrawablePadding(dp(7));
            ts(def, 15); def.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            def.setSingleLine(true);
            def.setEllipsize(TextUtils.TruncateAt.END);
            def.setGravity(Gravity.CENTER);
            def.setFocusable(true); def.setClickable(true); // v2.2 reachable + OK clicks
            def.setContentDescription(isDefaultLauncher()
                    ? "Default launcher settings — choose TV launcher or this launcher"
                    : "Set as default launcher");
            def.setMinHeight(0); def.setMinimumHeight(0);
            def.setPadding(dp(12), 0, dp(12), 0); // v2.2: label fits inside panel
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, dp(48));
            dlp.setMargins(0, dp(5), 0, dp(3)); def.setLayoutParams(dlp);
            homeNowPanel.addView(def);
            defaultLauncherBtn = def;
            homeExtraButtons.add(def); // D-pad reachable (v2.0/v2.2 spatial)
            infoRow(homeNowPanel, "⌂ ", store.serverUrl().isEmpty()
                            ? "Lights / car / energy" : "House server connected",
                    store.serverUrl().isEmpty()
                            ? "Sample until home server set"
                            : "Real values come from your home server", true);
        }
        updateSideNote();
        String[][] chips = guest
                ? new String[][]{{"Cricket score", "Cricket"}, {"Open apps", "Media Wall"}}
                : new String[][]{{"Lights warm", "Lights"},
                        {"Cricket score", "Cricket"},
                        {"Next wallpaper", "Wallpaper"}};
        chipButtons.clear();
        for (String[] chip : chips) {
            // v2.2: chips do what their label says. "Lights warm"
            // sets warm (all rooms on) then opens Lights;
            // "Next wallpaper" advances the wallpaper in place
            // (before both only opened the section).
            Button b = button(chip[0], v -> {
                if (chip[0].equals("Lights warm")) lightsWarm(true);
                else if (chip[0].equals("Next wallpaper")) {
                    wallpaper.next();
                    status("Next wallpaper.");
                } else show(chip[1]);
            });
            DockIconDrawable chipIcon = new DockIconDrawable(chip[0], dp(18),
                    JARVIS_BLUE); // v1.8 chip's own icon, not all Jarvis
            optionIcons.put(b, chipIcon);
            b.setCompoundDrawablesWithIntrinsicBounds(chipIcon, null, null, null);
            b.setCompoundDrawablePadding(dp(6));
            ts(b, 14);
            b.setSingleLine(true); b.setEllipsize(TextUtils.TruncateAt.END);
            b.setGravity(Gravity.CENTER);
            b.setMinWidth(0); b.setMinimumWidth(0);
            b.setPadding(dp(10), 0, dp(10), 0);
            // v1.9 overlap fix (MAYUR voice, 2026-12-31): chips
            // below JARVIS SUGGESTS must never touch each other.
            // No focus scale on chips (the generic 1.03 lift made
            // neighbouring pills overlap in the photo), and a
            // clear 16dp gap between equal-width cells.
            b.setOnFocusChangeListener((v, f) -> {
                Button bb = (Button) v;
                Object tag = bb.getTag();
                int normalInk = tag instanceof Integer ? (Integer) tag : ink();
                bb.setTextColor(f ? onAccentText() : normalInk);
                DockIconDrawable ic = optionIcons.get(bb);
                if (ic != null) ic.setColor(f ? onAccentText() : normalInk);
                bb.setTypeface(Typeface.create("sans-serif",
                        f ? Typeface.BOLD : Typeface.NORMAL));
                v.setScaleX(1f); v.setScaleY(1f); // never grow into neighbours
            });
            LinearLayout.LayoutParams clp =
                    new LinearLayout.LayoutParams(0, dp(44), 1f);
            clp.setMargins(dp(8), dp(4), dp(8), dp(4)); // 16dp between chips
            b.setLayoutParams(clp);
            chipButtons.add(b);
            suggestCol.addView(b);
        }
    }

    // ---- Real Home Now / Today helpers (no fake numbers) ----
    private String networkTitle() {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n = cm == null ? null : cm.getActiveNetwork();
            if (n == null) return "Internet: offline";
            NetworkCapabilities cap = cm.getNetworkCapabilities(n);
            if (cap == null) return "Internet: connected";
            if (cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                String ssid = "";
                try {
                    WifiManager wm = (WifiManager) getApplicationContext()
                            .getSystemService(Context.WIFI_SERVICE);
                    WifiInfo wi = wm == null ? null : wm.getConnectionInfo();
                    if (wi != null && wi.getSSID() != null)
                        ssid = wi.getSSID().replace("\"", "");
                    if (wi != null && wi.getLinkSpeed() > 0)
                        return "Wi-Fi " + ssid + " · " + wi.getLinkSpeed() + " Mb/s link";
                } catch (Exception ignore) {}
                return "Wi-Fi connected" + (ssid.isEmpty() ? "" : " · " + ssid);
            }
            if (cap.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
                return "Ethernet connected";
            if (cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
                return "Mobile data connected";
            return "Internet connected";
        } catch (Exception e) { return "Internet: unknown"; }
    }
    private String networkDetail() {
        // v2.1: NO TV IP / control address on Home, guest or normal —
        // anyone in the room could read the phone-remote address off
        // the home screen. It lives only in Settings > Phone Remote
        // (QR + PIN screen), which guests cannot open.
        return guest ? "Address hidden in guest mode"
                     : "Phone Remote QR in Settings";
    }
    private String uptimeText() {
        long m = SystemClock.elapsedRealtime() / 60000;
        return m < 60 ? m + " min" : (m / 60) + "h " + (m % 60) + "m";
    }
    private String storageText() {
        try {
            StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
            long free = fs.getAvailableBytes(), total = fs.getTotalBytes();
            return String.format(Locale.ENGLISH, "Storage %.1f / %.1f GB free",
                    free / 1e9, total / 1e9);
        } catch (Exception e) { return "Storage unknown"; }
    }
    private String ramText() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            return String.format(Locale.ENGLISH, "RAM %.1f / %.1f GB free",
                    mi.availMem / 1e9, mi.totalMem / 1e9);
        } catch (Exception e) { return "RAM unknown"; }
    }
    private String installedAppsText() {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
            int n = getPackageManager().queryIntentActivities(i, 0).size();
            return n + " TV apps installed";
        } catch (Exception e) { return "Apps unknown"; }
    }
    private String wallpaperText() {
        if (wallpaper == null || wallpaper.files().isEmpty())
            return "Wallpaper: upload 8K parts";
        return "Wallpaper " + (wallpaper.currentIndex() + 1) + " of "
                + wallpaper.files().size() + " · changes every 30 min";
    }
    private void requestCalendar() {
        if (Build.VERSION.SDK_INT >= 23)
            requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, REQ_CALENDAR);
    }
    /** Today's real calendar events, or null if permission not granted. */
    private java.util.List<String[]> todayEvents() {
        if (checkSelfPermission(Manifest.permission.READ_CALENDAR)
                != PackageManager.PERMISSION_GRANTED) return null;
        java.util.List<String[]> out = new ArrayList<>();
        try {
            Calendar day = Calendar.getInstance();
            day.set(Calendar.HOUR_OF_DAY, 0); day.set(Calendar.MINUTE, 0);
            day.set(Calendar.SECOND, 0); day.set(Calendar.MILLISECOND, 0);
            long begin = day.getTimeInMillis(), end = begin + 86400000L;
            Uri uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
                    .appendPath(String.valueOf(begin)).appendPath(String.valueOf(end)).build();
            Cursor cur = getContentResolver().query(uri,
                    new String[]{CalendarContract.Instances.TITLE,
                            CalendarContract.Instances.BEGIN,
                            CalendarContract.Instances.ALL_DAY},
                    null, null, CalendarContract.Instances.BEGIN + " ASC");
            if (cur != null) {
                java.text.SimpleDateFormat tf =
                        new java.text.SimpleDateFormat("h:mm a", Locale.ENGLISH);
                while (cur.moveToNext() && out.size() < 3) {
                    String title = cur.getString(0);
                    out.add(new String[]{title == null ? "Event" : title,
                            cur.getInt(2) == 1 ? "All day · real calendar"
                                    : tf.format(new java.util.Date(cur.getLong(1)))
                                            + " · real calendar"});
                }
                cur.close();
            }
        } catch (Exception ignore) {}
        return out;
    }
    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == REQ_CALENDAR) {
            status(res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED
                    ? "Calendar allowed — Today is real now."
                    : "Calendar not allowed — Today shows weather only.");
            show("Home");
        } else if (req == REQ_MIC) {
            if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) {
                if (pendingWake) { pendingWake = false; wakeAssistant(true); }
                else startListening();
            } else {
                pendingWake = false;
                fallbackToChips("Microphone permission denied — allow it in TV Settings > Apps > TV Launcher > Permissions, or tap a command:");
            }
        }
    }

    // ---- Default launcher (power on / Home button opens this) ----
    public boolean isDefaultLauncher() {
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = getPackageManager()
                    .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
            return ri != null && ri.activityInfo != null
                    && getPackageName().equals(ri.activityInfo.packageName);
        } catch (Exception e) { return false; }
    }
    private void requestDefaultLauncher() {
        // v2.2 reversible lock/unlock: not default -> HOME role
        // dialog (choose this launcher = lock Home to it; cancel
        // = keep the TV launcher). Already default -> open the
        // system Home-app chooser so MAYUR can switch BACK to the
        // TV's own launcher any time (before it only said
        // "already default" and offered no way back).
        boolean held = isDefaultLauncher();
        try {
            if (!held && Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = (RoleManager) getSystemService(Context.ROLE_SERVICE);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)
                        && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    startActivityForResult(
                            rm.createRequestRoleIntent(RoleManager.ROLE_HOME), REQ_HOME_ROLE);
                    status("Choose MS TV Launcher to lock Home to it, "
                            + "or Cancel to keep the TV launcher.");
                    return;
                }
            }
        } catch (Exception ignore) {}
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            status(held
                    ? "Pick the TV launcher to unlock/reverse, or "
                            + "MS TV Launcher to stay locked to this."
                    : "Pick MS TV Launcher as Home app to lock, "
                            + "or the TV launcher to keep it.");
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception e2) { /* status below still guides */ }
            status("TV Settings > Apps > Default apps > Home app: "
                    + "pick MS TV Launcher (lock) or TV launcher (unlock).");
        }
    }

    /** Side note from phone/PC control website or home server. */
    private void updateSideNote() {
        if (sideNotePanel == null) return;
        while (sideNotePanel.getChildCount() > 1) sideNotePanel.removeViewAt(1);
        // v2.3 (MAYUR catch): the LIVE SIDE NOTE card is ALWAYS on
        // Home, below TODAY and above the app tiles, like the
        // previous home layout. Before, no note set = panel GONE,
        // so on a fresh TV the whole card was missing. No note now
        // shows an honest placeholder; guest mode shows no private
        // note text. A real note from phone/PC replaces it live.
        sideNotePanel.setVisibility(View.VISIBLE);
        boolean hasNote = !guest && assistant.sideNoteVisible();
        TextView head = (TextView) sideNotePanel.getChildAt(0);
        head.setText("\u25CF LIVE \u00B7 " + (hasNote
                ? assistant.sideNoteTitle().toUpperCase(Locale.ENGLISH)
                : "SIDE NOTE"));
        ts(head, 12); head.setTextColor(theme.grade2); // reference coral-red title
        head.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        head.setLetterSpacing(0.22f);
        head.setSingleLine(true);
        head.setEllipsize(TextUtils.TruncateAt.END);
        // No LIVE title underline (MAYUR 2026-12-21).
        // Inside like MAYUR reference (2026-12-23): first line =
        // big bold headline, remaining lines = regular body text.
        String note = hasNote ? assistant.sideNoteText()
                : guest ? "Guest mode\nPrivate note hidden. Unlock to see it."
                : "No note yet\nAdd a note from phone / PC control.";
        int nl = note.indexOf('\n');
        String headline = nl >= 0 ? note.substring(0, nl) : note;
        String rest = nl >= 0 ? note.substring(nl + 1) : "";
        TextView body = text(headline, 26, Color.WHITE);
        body.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        body.setMaxLines(2); body.setEllipsize(TextUtils.TruncateAt.END);
        body.setLineSpacing(0, 1.15f);
        body.setPadding(0, dp(10), 0, dp(4));
        sideNotePanel.addView(body, new LinearLayout.LayoutParams(-1, -2));
        if (!rest.trim().isEmpty()) {
            TextView restView = text(rest.trim(), 17, 0xF2FFFFFF);
            restView.setMaxLines(3); restView.setEllipsize(TextUtils.TruncateAt.END);
            restView.setLineSpacing(0, 1.3f);
            restView.setPadding(0, dp(4), 0, dp(4));
            sideNotePanel.addView(restView, new LinearLayout.LayoutParams(-1, -2));
        }
        TextView live = text("Live \u00B7 updates from phone / PC", 13, 0xD9FFFFFF);
        live.setPadding(0, dp(14), 0, 0);
        live.setSingleLine(true); live.setEllipsize(TextUtils.TruncateAt.END);
        sideNotePanel.addView(live, new LinearLayout.LayoutParams(-1, -2));
    }

    // v2.1: hardcoded screens are ALWAYS labelled sample, whatever
    // the sample-data toggle says — turning the toggle off used to
    // present invented Music/Cricket/News/Brief/Day data as real.
    private String sampleTag() { return " · sample"; }

    /** Editable memory: facts, preferences, unfinished. Same store for
     *  voice and text; guests never see it. */
    private void showMemory() {
        LinearLayout c = card("Memory — what Jarvis remembers");
        line(c, "Say \"remember that ...\", \"I prefer ...\" or \"remind me to ...\" "
                + "(English, Hindi or Hinglish), or add below. Delete anything, any time.");
        // v2.2: safe initial focus (never opens on Delete).
        LinearLayout top = rowOf(c);
        top.addView(button("Back home", v -> show("Home")));
        java.util.List<JSONObject> all = assistant.memory();
        if (all.isEmpty()) line(c, "Nothing remembered yet.");
        for (int i = 0; i < all.size(); i++) {
            JSONObject e = all.get(i);
            LinearLayout r = rowOf(c);
            TextView t = text("[" + e.optString("kind") + "] " + e.optString("text"),
                    memoryZoom ? 22 : 16, Color.WHITE);
            r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            final int idx = i;
            r.addView(button("Delete", v -> {
                assistant.deleteMemory(idx);
                serverPost("/tv/memory/delete", "{\"index\":" + idx + "}");
                show("Memory");
            }));
        }
        EditText add = field(c, "Add to memory", "", false);
        LinearLayout r = rowOf(c);
        for (String kind : new String[]{"fact", "preference", "unfinished"}) {
            r.addView(button("Add " + kind, v -> {
                String text = add.getText().toString().trim();
                if (text.isEmpty()) return;
                assistant.addMemory(kind, text);
                serverPost("/tv/memory", "{\"kind\":\"" + kind + "\",\"text\":"
                        + JSONObject.quote(text) + "}");
                show("Memory");
            }));
        }
        LinearLayout r2 = rowOf(c);
        r2.addView(button(memoryZoom ? "Zoom out" : "Zoom in (two-hands gesture)",
                v -> { memoryZoom = !memoryZoom; show("Memory"); }));
        line(c, "Memory syncs through the home server when one is set; "
                + "it stays editable and deletable here either way.");
    }

    private String briefText() {
        StringBuilder b = new StringBuilder();
        b.append(store.place()).append(": ").append(condText).append(", ")
                .append(tempText).append(". ");
        java.util.List<JSONObject> open = assistant.memoryOfKind("unfinished");
        if (!open.isEmpty()) {
            b.append("Unfinished: ");
            for (int i = 0; i < Math.min(3, open.size()); i++) {
                if (i > 0) b.append("; ");
                b.append(open.get(i).optString("text"));
            }
            b.append(". ");
        }
        if (!assistant.lastAlert().isEmpty())
            b.append("House check: ").append(assistant.lastAlert()).append(". ");
        if (assistant.sideNoteVisible())
            b.append("Side note: ").append(assistant.sideNoteText()).append(".");
        return b.toString();
    }

    /** "7:30"/"07:30" -> "07:30"; null if not a real HH:mm (v2.2). */
    private static String normalizeBriefTime(String raw) {
        if (raw == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^(\\d{1,2}):([0-5]\\d)$")
                .matcher(raw.trim());
        if (!m.matches()) return null;
        int h = Integer.parseInt(m.group(1));
        if (h > 23) return null;
        return String.format(Locale.ENGLISH, "%02d:%s", h, m.group(2));
    }
    private void showBrief() {
        LinearLayout c = card("Morning brief" + sampleTag());
        line(c, briefText());
        line(c, "Today (sample/server): dinner with family 19:30 · gym 18:30 · "
                + "car battery 9%, plug in tonight.");
        line(c, "Calendar and email are read-only through the home server; "
                + "nothing private is shown to guests.");
        LinearLayout r = rowOf(c);
        r.addView(button("Speak brief", v -> speak(briefText())));
        r.addView(button("My day", v -> show("Day")));
        CheckBox on = new CheckBox(this);
        on.setText("Show morning brief automatically"); styleCheck(on); on.setChecked(assistant.briefEnabled());
        c.addView(on);
        EditText time = field(c, "Brief time (HH:mm)", assistant.briefTime(), false);
        LinearLayout r2 = rowOf(c);
        r2.addView(button("Save brief settings", v -> {
            // v2.2: validate HH:mm — an invalid time used to save
            // silently and the brief simply never fired.
            String norm = normalizeBriefTime(time.getText().toString());
            if (norm == null) {
                status("Not saved: brief time must be HH:mm "
                        + "(00:00-23:59), e.g. 07:30.");
                focusView(time);
                return;
            }
            time.setText(norm);
            assistant.saveBrief(on.isChecked(), norm);
            status("Morning brief " + (on.isChecked() ? "on at " : "off, was ")
                    + assistant.briefTime());
        }));
    }

    /** Knows my day: calendar/email read-only, car charge, investments
     *  summary — all server-fed, sample-labelled until connected. */
    private void showDay() {
        LinearLayout c = card("My day" + sampleTag());
        line(c, "Calendar (read-only): Dinner with family today 19:30 · "
                + "Car service tomorrow 09:00 · Gym today 18:30");
        line(c, "Email (read-only): 3 unread, nothing urgent (summary only, "
                + "no message bodies on TV)");
        line(c, "Car: battery 9% · fuel 62% · range 212 mi — plug in tonight");
        line(c, "Investments: summary only from the home server; no account "
                + "numbers, no trading from the TV");
        line(c, "Sample data above — the values on this screen are "
                + "hardcoded until real calendar/email/car/investment "
                + "feeds are wired through the home server.");
        LinearLayout r = rowOf(c);
        r.addView(button("Morning brief", v -> show("Brief")));
        r.addView(button("Refresh from server", v -> {
            serverPost("/tv/day/refresh", "{}");
            status(store.serverUrl().isEmpty()
                    ? "No home server set — showing sample day."
                    : "Asked the home server to refresh your day.");
        }));
    }

    /** Phone Remote QR — big, clear, first thing in Settings/More/Jarvis.
     *  QR carries NO PIN (v1.5): scan opens page, human types the PIN
     *  shown on TV. PIN is one-time and expires in 10 minutes.
     *  v1.6: disconnecting (phone or TV button) auto-resets — every
     *  session token dies, PIN rotates, this screen shows the new
     *  PIN for the next device. */
    private void showRemote() {
        LinearLayout c = card("\u25A6 Phone Remote \u2014 QR + PIN");
        addRemoteQr(c);
        int connected = controlServer == null ? 0 : controlServer.sessionCount();
        line(c, connected == 0
                ? "No device connected. Pair with the PIN above."
                : connected + " device(s) connected. Disconnect resets "
                        + "everything: all sessions end and a new PIN starts.");
        LinearLayout r = rowOf(c);
        r.addView(button("Disconnect all + New PIN", v -> {
            if (controlServer != null) controlServer.disconnectAllFromTv();
            else ControlServer.rotatePin();
            show("Remote");
            status("Disconnected all devices. New PIN ready above.");
        }));
        r.addView(button("New PIN only", v -> { ControlServer.rotatePin(); show("Remote"); }));
        r.addView(button("Close", v -> show("Home")));
    }
    private void addRemoteQr(LinearLayout c) {
        shownRemotePin = ControlServer.ensureFreshPin();
        line(c, "1. Phone and TV same Wi-Fi.  2. Scan QR with phone camera.  "
                + "3. Type the PIN below on the phone (valid 10 minutes, "
                + "one-time). PC: open http://" + controlAddress()
                + " Disconnecting any device ends all sessions and "
                + "starts a new PIN. Never port-forward this.");
        try {
            String url = "http://" + controlAddress() + "/";
            com.google.zxing.common.BitMatrix m = new com.google.zxing.MultiFormatWriter()
                    .encode(url, com.google.zxing.BarcodeFormat.QR_CODE, 440, 440);
            android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(
                    440, 440, android.graphics.Bitmap.Config.ARGB_8888);
            for (int x = 0; x < 440; x++) for (int y = 0; y < 440; y++)
                bmp.setPixel(x, y, m.get(x, y) ? android.graphics.Color.BLACK : android.graphics.Color.WHITE);
            android.widget.ImageView qr = new android.widget.ImageView(this);
            qr.setImageBitmap(bmp); qr.setBackgroundColor(android.graphics.Color.WHITE);
            qr.setContentDescription("Phone remote QR code");
            int q = dp(260);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(q, q);
            lp.gravity = Gravity.CENTER_HORIZONTAL;
            qr.setLayoutParams(lp);
            c.addView(qr);
        } catch (Exception ignore) {}
        TextView pin = text("PIN: " + shownRemotePin, 34, Color.WHITE);
        pin.setGravity(Gravity.CENTER); c.addView(pin);
        TextView addr = text("http://" + controlAddress(), 22, Color.WHITE);
        addr.setGravity(Gravity.CENTER); c.addView(addr);
    }
    private void showChecks() {
        LinearLayout c = card("House checks — every 30 minutes");
        line(c, "Doors, leaks and internet, checked every "
                + assistant.checkIntervalMinutes() + " minutes. Silent unless "
                + "it matters: no alert, no sound, no screen change.");
        line(c, "Last check: " + (assistant.lastCheckAt() == 0 ? "not yet"
                : new java.text.SimpleDateFormat("HH:mm", Locale.ENGLISH)
                        .format(new java.util.Date(assistant.lastCheckAt())))
                + (assistant.lastAlert().isEmpty() ? " · all quiet"
                        : " · alert: " + assistant.lastAlert()));
        CheckBox on = check(c, "Checks on", assistant.checksEnabled());
        CheckBox doors = check(c, "Doors", assistant.checkDoors());
        CheckBox leaks = check(c, "Leaks", assistant.checkLeaks());
        CheckBox net = check(c, "Internet down", assistant.checkInternet());
        LinearLayout langRow = rowOf(c);
        Button langBtn = button("Jarvis language: " + assistant.language(), v -> {
            String[] langs = {"auto", "en", "hi", "hinglish"};
            int next = 0;
            for (int i = 0; i < langs.length; i++)
                if (langs[i].equals(assistant.language())) next = (i + 1) % langs.length;
            assistant.setLanguage(langs[next]);
            ((Button) v).setText("Jarvis language: " + langs[next]);
            status("Jarvis language: " + langs[next]
                    + " (auto detects English/Hindi/Hinglish per command)");
        });
        langRow.addView(langBtn);
        addRemoteQr(c);
        LinearLayout r = rowOf(c);
        r.addView(button("Save", v -> {
            assistant.saveChecks(on.isChecked(), doors.isChecked(),
                    leaks.isChecked(), net.isChecked());
            serverPost("/tv/checks/config", checksJson());
            status("House checks saved.");
        }));
        r.addView(button("Check now", v -> runHouseCheck(true)));
        line(c, "Real 24/7 checks run on the home server/Home Assistant "
                + "(sensors live there); the TV app also checks while it runs "
                + "and only speaks up when the server reports a problem.");
    }

    private void styleCheck(CheckBox b) {
        b.setTextColor(Color.WHITE);
        b.setBackground(focusBg(glossyGlass(14, 0xB843464E, 0xB82B2D33), 14));
        b.setPadding(dp(12), dp(8), dp(16), dp(8));
        b.setOnFocusChangeListener((v, f) ->
                ((CheckBox) v).setTextColor(f ? 0xFF111318 : Color.WHITE));
    }
    private CheckBox check(LinearLayout c, String label, boolean value) {
        CheckBox b = new CheckBox(this);
        b.setText(label); b.setChecked(value);
        styleCheck(b);
        c.addView(b);
        return b;
    }

    private String checksJson() {
        return "{\"enabled\":" + assistant.checksEnabled()
                + ",\"doors\":" + assistant.checkDoors()
                + ",\"leaks\":" + assistant.checkLeaks()
                + ",\"internet\":" + assistant.checkInternet()
                + ",\"intervalMinutes\":" + assistant.checkIntervalMinutes() + "}";
    }

    private void showApprovals() {
        LinearLayout c = card("Approvals — asks first");
        line(c, "Locks, alarm, spending and sending never happen from the TV. "
                + "Jarvis queues them here and they run only after your yes "
                + "on your phone (home server).");
        // v2.2: safe initial focus (never opens on Cancel request).
        LinearLayout top = rowOf(c);
        top.addView(button("Back home", v -> show("Home")));
        java.util.List<JSONObject> all = assistant.approvals();
        if (all.isEmpty()) line(c, "Nothing waiting for approval.");
        for (int i = 0; i < all.size(); i++) {
            JSONObject e = all.get(i);
            LinearLayout r = rowOf(c);
            TextView t = text("[" + e.optString("action") + "] "
                    + e.optString("detail") + " — " + e.optString("status"),
                    16, Color.WHITE);
            r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            final int idx = i;
            r.addView(button("Cancel request", v -> {
                assistant.deleteApproval(idx);
                show("Approvals");
            }));
        }
        line(c, store.serverUrl().isEmpty()
                ? "No home server set: requests stay queued on the TV and "
                        + "nothing is executed."
                : "Pending requests were sent to the home server for phone approval.");
    }

    private void showBuild() {
        LinearLayout c = card("Builds itself");
        line(c, "Ask for a feature: Jarvis plans it, you approve on your "
                + "phone, then the home server builds and tests it. "
                + "Nothing is built or installed without approval.");
        EditText feature = field(c, "Feature to build", "", false);
        LinearLayout r = rowOf(c);
        r.addView(button("Plan it", v -> {
            String f = feature.getText().toString().trim();
            if (f.isEmpty()) return;
            queueBuild(f);
            show("Build");
        }));
        java.util.List<JSONObject> all = assistant.buildQueue();
        if (all.isEmpty()) line(c, "No build requests yet.");
        for (int i = 0; i < all.size(); i++) {
            JSONObject e = all.get(i);
            LinearLayout row = rowOf(c);
            TextView t = text(e.optString("feature") + " — plan → approve → "
                    + "build → test · " + e.optString("status"), 16, Color.WHITE);
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            final int idx = i;
            row.addView(button("Remove", v -> {
                assistant.deleteBuild(idx);
                show("Build");
            }));
        }
    }

    private void queueBuild(String feature) {
        assistant.requestBuild(feature);
        serverPost("/tv/self-build", "{\"feature\":" + JSONObject.quote(feature)
                + ",\"steps\":[\"plan\",\"approve\",\"build\",\"test\"]}");
    }

    private void showGestures() {
        LinearLayout c = card("Hand gestures");
        line(c, "Open palm = stop Jarvis mid-sentence. Two hands = zoom the "
                + "memory map. Saying \"stop\" / \"ruko\" does the same today.");
        line(c, "Honest status: real gesture recognition needs a camera on "
                + "or facing the TV plus a hand-tracking model (e.g. MediaPipe "
                + "on the home server). This build has the actions wired and "
                + "a camera placeholder — no camera is read yet.");
        TextView cam = text("▣  Camera placeholder — no camera connected", 16, 0xBBFFFFFF);
        cam.setGravity(Gravity.CENTER);
        cam.setBackground(glass(14));
        cam.setPadding(dp(20), dp(46), dp(20), dp(46));
        c.addView(cam);
        LinearLayout r = rowOf(c);
        r.addView(button("Simulate open palm — stop", v -> stopJarvis()));
        r.addView(button("Simulate two hands — zoom memory", v -> {
            memoryZoom = true;
            show("Memory");
        }));
    }

    private void stopJarvis() { sleepAssistant(false); }

    private void showSimple(String title, String body) {
        showSimple(title, body, true); // hardcoded content = sample
    }
    private void showSimple(String title, String body, boolean sample) {
        LinearLayout c = card(title + (sample ? " · sample" : ""));
        line(c, body);
    }
    private void showTryIt() {
        LinearLayout c = card("Try it — weather & wallpaper preview");
        line(c, "Preview every weather loop below; wallpaper changes every 30 minutes.");
        // v2.2: VISIBLE preview inside the card. Before, buttons
        // set the full-screen weather layer that sits BEHIND the
        // wallpaper + solid panel, so nothing visibly changed.
        WeatherLoopView preview = new WeatherLoopView(this);
        preview.setCondition(weatherBg.getCondition());
        preview.setFocusable(false);
        LinearLayout.LayoutParams plp =
                new LinearLayout.LayoutParams(-1, dp(220));
        plp.setMargins(0, dp(8), 0, dp(8));
        c.addView(preview, plp);
        LinearLayout r = rowOf(c);
        for (String cond : new String[]{"clear", "cloudy", "rain", "storm", "snow", "fog", "night"})
            r.addView(button(cond, v -> {
                preview.setCondition(cond);
                setWeatherLoop(cond);
            }));
    }

    private void showApps() {
        LinearLayout c = card("Apps");
        PackageManager pm = getPackageManager();
        List<ResolveInfo> all = new ArrayList<>();
        all.addAll(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        all.addAll(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));
        Set<String> seen = new HashSet<>();
        List<ResolveInfo> apps = new ArrayList<>();
        for (ResolveInfo ri : all) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
            if (guest && (pkg.contains("vending") || pkg.contains("settings"))) continue; // hide store/settings from guests
            apps.add(ri);
        }
        Collections.sort(apps, new Comparator<ResolveInfo>() {
            @Override public int compare(ResolveInfo a, ResolveInfo b) {
                return a.loadLabel(pm).toString()
                        .compareToIgnoreCase(b.loadLabel(pm).toString());
            }
        });
        LinearLayout row = null;
        for (int i = 0; i < apps.size(); i++) {
            if (i % 5 == 0) row = rowOf(c);
            ResolveInfo ri = apps.get(i);
            String label = String.valueOf(ri.loadLabel(pm));
            String pkg = ri.activityInfo.packageName;
            LinearLayout cardV = sectionAppCard(label, pkg, false,
                    v -> launchPackage(pkg));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(150), 1f);
            lp.setMargins(dp(8), dp(8), dp(8), dp(8)); // 16dp app gap like reference
            cardV.setLayoutParams(lp);
            row.addView(cardV);
        }
        if (apps.isEmpty()) line(c, "No launchable apps found.");
    }

    /** "Lights warm" (v2.2): every room on (warm tiles), told to
     *  the home server when set, then Lights opens showing it.
     *  Sample-labelled in status when no server is connected. */
    private void lightsWarm(boolean open) {
        for (String room : new String[]{"Living room", "Bedroom",
                "Kitchen", "TV backlight"})
            lightState.put(room, true);
        serverPost("/tv/lights", "{\"action\":\"warm\"}");
        if (open) show("Lights");
        status("Lights warm — all rooms on"
                + (store.serverUrl().isEmpty()
                        ? " (sample, no home server)" : ""));
    }
    private void showLights() {
        LinearLayout c = card("Lights"
                + (store.serverUrl().isEmpty() ? " · sample" : ""));
        line(c, "Real control runs through your home server → Home Assistant → Hue.");
        line(c, "Hue Sync: edge colours follow the picture; music mode pulses with songs (server-side).");
        String[] rooms = {"Living room", "Bedroom", "Kitchen", "TV backlight"};
        LinearLayout tiles = rowOf(c);
        for (String room : rooms) {
            boolean on = lightState.getOrDefault(room, true);
            Button tile = tileButton((on ? "\u2600" : "\u25CB") + "\n" + room
                    + "\n" + (on ? "On" : "Off"), v -> {
                boolean now = !lightState.getOrDefault(room, true);
                lightState.put(room, now);
                serverPost("/tv/lights", "{\"room\":\"" + room + "\",\"on\":" + now + "}");
                status(room + " \u2192 " + (now ? "on" : "off")
                        + (store.serverUrl().isEmpty() ? " (sample, no server)" : ""));
                show("Lights");
            });
            if (on) { // bulb on = warm yellow tile
                GradientDrawable y = new GradientDrawable();
                y.setColor(0x66FFC93D); y.setCornerRadius(dp(16));
                y.setStroke(dp(2), 0xFFFFC93D);
                Drawable yf = whiteGlossyFocus(20, theme.accent); // white focused row, reference
                StateListDrawable sd = new StateListDrawable();
                sd.addState(new int[]{android.R.attr.state_focused}, yf);
                sd.addState(new int[]{}, y);
                tile.setBackground(sd);
                tile.setTextColor(0xFFFFE9A8);
            } // off = outline glass tile (tileButton default)
            tiles.addView(tile);
        }
    }

    private void showMusic() {
        LinearLayout c = card("Music · sample"); // hardcoded: always labelled (v2.1)
        line(c, "Now playing (sample): Finding Her — Kushagra");
        line(c, "Speakers: TV · Living room · Bedroom (Music Assistant via home server)");
        LinearLayout r = rowOf(c);
        final boolean[] playing = {false};
        r.addView(button("Play", v -> {
            playing[0] = !playing[0];
            ((Button) v).setText(playing[0] ? "Pause" : "Play");
            serverPost("/tv/music", "{\"action\":\"" + (playing[0] ? "play" : "pause") + "\"}");
            status(playing[0] ? "Music playing — lights sync to music (server)" : "Music paused");
        }));
        r.addView(button("Next", v -> status("Next track (sample)")));
        LinearLayout r2 = rowOf(c);
        r2.addView(button("Open Spotify", v -> openApp("spotify")));
        r2.addView(button("Music on YouTube", v ->
                searchInService("youtube", "music", "Opening music on YouTube.")));
    }

    private void showCricket() {
        LinearLayout c = card("Cricket · sample"); // hardcoded: always labelled (v2.1)
        line(c, "IND 287/6 (50)  vs  AUS 254 all out — India won by 33 runs (sample)");
        line(c, "Live scorecard + ball-by-ball arrive from a free feed via the home server.");
        LinearLayout r = rowOf(c);
        r.addView(button("Live cricket on YouTube", v ->
                searchInService("youtube", "live cricket score", "Opening live cricket.")));
        r.addView(button("Cricket highlights", v ->
                searchInService("youtube", "cricket highlights", "Opening cricket highlights.")));
    }

    private void showNews() {
        LinearLayout c = card("News · sample"); // hardcoded: always labelled (v2.1)
        line(c, "• Sample headline one — replace with your feed.");
        line(c, "• Sample headline two — guests may see this screen.");
        line(c, "Private things (mail, money, health, address) never appear on TV.");
        LinearLayout r = rowOf(c);
        r.addView(button("Live news on YouTube", v ->
                searchInService("youtube", "live news", "Opening live news.")));
        r.addView(button("Today's top news", v ->
                searchInService("youtube", "top news today", "Opening today's news.")));
    }

    private void showJarvis() {
        LinearLayout c = card("Ask Jarvis");
        line(c, "Speak or type — English, Hindi or Hinglish. Voice and text "
                + "share the same memory. Language: " + assistant.language()
                + " (change in Settings).");
        line(c, "Try: open YouTube · play Arijit Singh songs · watch RRR on "
                + "Netflix · yaad rakho ... · morning brief · mera din · "
                + "ghar check karo · lock the door (asks phone first)");
        LinearLayout r0 = rowOf(c);
        r0.addView(button("Jarvis mic — speak", v -> startListening()));
        r0.addView(button("\u25A6 Phone Remote QR", v -> show("Remote")));
        EditText typed = field(c, "Type a command", "", false);
        LinearLayout r1 = rowOf(c);
        r1.addView(button("Run command", v -> {
            String q = typed.getText().toString().trim();
            if (!q.isEmpty()) handleCommand(q);
        }));
        String[] chips = {"Open YouTube", "Open Netflix", "Play Arijit Singh songs",
                "Watch RRR on Netflix", "Morning brief", "Mera din",
                "Ghar check karo", "Meri memory dikhao", "Weather",
                "Go home", "Lights off", "Next wallpaper", "Close YouTube"};
        LinearLayout row = null;
        for (int i = 0; i < chips.length; i++) {
            if (i % 3 == 0) row = rowOf(c);
            String chip = chips[i];
            row.addView(button(chip, v -> handleCommand(chip)));
        }
        java.util.List<JSONObject> recent = assistant.conversation();
        if (!recent.isEmpty()) {
            line(c, "Recent (voice + text, same memory):");
            for (int i = Math.max(0, recent.size() - 5); i < recent.size(); i++) {
                JSONObject e = recent.get(i);
                line(c, "· [" + e.optString("source") + "/" + e.optString("lang")
                        + "] " + e.optString("text"));
            }
        }
    }

    private EditText field(LinearLayout c, String label, String value, boolean secret) {
        line(c, label);
        EditText e = new EditText(this);
        e.setText(value); e.setTextColor(Color.WHITE); ts(e, 17);
        e.setBackground(focusRingBg(glossyGlass(16, 0xCC43464E, 0xCC2B2D33), 16, 0xFF232529)); // glossy field, white ring focus
        e.setPadding(dp(16), dp(10), dp(16), dp(10));
        if (secret) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        c.addView(e, new LinearLayout.LayoutParams(-1, -2)); // auto-fit width
        return e;
    }


    /** Apply + persist theme IN PLACE (v1.7). The old recreate()
     *  restarted the wallpaper carousel (manual wallpaper reset)
     *  and threw focus back to Home. Now: same wallpaper, same
     *  screen, focus returns to the theme you just picked.
     *  Jarvis blue orb, no border — unchanged. */
    private void applyTheme(Theme t) {
        // v2.2: capture focus BEFORE buildAppsDock/show rebuild
        // (app tiles + chips/panels are recreated) so applying a
        // theme never yanks focus to Home/first option.
        final String[] homeTag = onHome() ? homeFocusTag() : null;
        theme = t;
        store.saveTheme(t.name);
        // v2.2: top icons stay white in every theme (no recolour).
        refreshNavSelection();
        buildAppsDock(); // app tile accent ring follows theme
        // Side-panel titles take the new theme grading colour.
        for (LinearLayout pn : new LinearLayout[]{todayPanel, homeNowPanel, sideNotePanel}) {
            if (pn != null && pn.getChildCount() > 0
                    && pn.getChildAt(0) instanceof TextView)
                ((TextView) pn.getChildAt(0)).setTextColor(theme.grade2);
        }
        String stay = screen;
        show(stay); // rebuild current section/home with new theme
        if (stay.equals("Home") && homeTag != null)
            restoreHomeFocus(homeTag); // same chip/panel/tile spot
        status("Theme: " + t.name + " · wallpaper unchanged");
        if ("Themes".equals(stay)) {
            handler.post(() -> {
                java.util.List<View> opts = new ArrayList<>();
                collectFocusable(panel, opts);
                for (View v : opts) {
                    if (v instanceof Button && ((Button) v).getText() != null
                            && ((Button) v).getText().toString().contains(t.name)) {
                        focusView(v);
                        break;
                    }
                }
            });
        }
    }

    /** Theme picker: all themes, swatch dot + name, checkmark = current. */
    private void showThemes() {
        LinearLayout c = card("Themes — current: " + theme.name);
        line(c, "Production themes: neutral dark glass boxes always — no colour wash over the wallpaper. Theme light overlay applies to HOME only — Settings and inner screens stay neutral default, top icons stay neutral white, bottom apps are separate tiles and the Home/Jarvis bottom tab takes the theme colour. Jarvis orb stays default blue with no border. Saved on TV.");
        LinearLayout row = null;
        for (int i = 0; i < Theme.ALL.length; i++) {
            if (i % 4 == 0) row = rowOf(c);
            final Theme t = Theme.ALL[i];
            Button b = button((t.name.equals(theme.name) ? "\u2713 " : "\u25CF ") + t.name,
                    v -> applyTheme(t));
            b.setTextColor(t.gradeInk); b.setTag(t.gradeInk);
            DockIconDrawable thIcon = optionIcons.get(b);
            if (thIcon != null) thIcon.setColor(t.gradeInk);
            GradientDrawable sw = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{t.grade1, t.grade2, t.grade3});
            sw.setCornerRadius(dp(t.radius));
            sw.setStroke(dp(2), t.accent);
            StateListDrawable thSd = new StateListDrawable();
            thSd.addState(new int[]{android.R.attr.state_focused},
                    whiteGlossyFocus(t.radius, t.accent));
            thSd.addState(new int[]{}, sw);
            b.setBackground(thSd);
            row.addView(b);
        }
        LinearLayout r = rowOf(c);
        r.addView(button("Back to Settings", v -> show("Settings")));
        r.addView(button("Close", v -> show("Home")));
    }

    /** Tile button: glass tile + icon on top (v1.8 icon pack),
     *  focused = applied-theme gradient in the exact tile shape. */
    private Button tileButton(String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label); ts(b, 16); b.setTextColor(ink());
        b.setTag(ink());
        b.setAllCaps(false);
        DockIconDrawable tileIcon = new DockIconDrawable(label, dp(24), ink());
        optionIcons.put(b, tileIcon);
        b.setCompoundDrawablesWithIntrinsicBounds(null, tileIcon, null, null);
        b.setCompoundDrawablePadding(dp(4));
        Drawable normal = glossyGlass(20, 0xCC43464E, 0xCC2B2D33);
        StateListDrawable sd = new StateListDrawable();
        sd.addState(new int[]{android.R.attr.state_focused},
                whiteGlossyFocus(20, theme.accent));
        sd.addState(new int[]{}, normal);
        b.setBackground(sd);
        b.setPadding(dp(18), dp(14), dp(18), dp(14));
        b.setFocusable(true);
        b.setOnFocusChangeListener((v, f) -> {
            Button bb = (Button) v;
            Object tag = bb.getTag();
            int normalInk = tag instanceof Integer ? (Integer) tag : ink();
            bb.setTextColor(f ? 0xFF111318 : normalInk);
            DockIconDrawable ic = optionIcons.get(bb);
            if (ic != null) ic.setColor(f ? 0xFF111318 : normalInk);
            v.animate().scaleX(f ? 1.04f : 1f).scaleY(f ? 1.04f : 1f).setDuration(100).start();
        });
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(210), dp(92));
        lp.setMargins(dp(6), dp(6), dp(6), dp(6));
        b.setLayoutParams(lp);
        return b;
    }

    /** Wallpaper overlay: thumbnails, checkmark on current, Add/Delete/Close. */
    private void showWallpaperOverlay() {
        wallpaperThumbGen++; // cancel stale thumbnail decodes
        LinearLayout c = card("Wallpaper + Theme");
        // Theme selection lives here (MAYUR 2026-12-23): top-right
        // Wallpaper icon -> Wallpaper choices + Theme choices.
        if (!guest) { // guests cannot change theme either (v2.1)
            LinearLayout tr = rowOf(c);
            tr.addView(button("\u25CF Theme: " + theme.name + " — change theme",
                    v -> show("Themes")));
        }
        line(c, "Wallpaper — changes every 30 min");
        java.util.List<String> files = wallpaper.files();
        if (files.isEmpty()) line(c, "No wallpaper assets in this build yet — upload the 8K parts.");
        int cur = wallpaper.currentIndex();
        LinearLayout row = null;
        for (int i = 0; i < files.size(); i++) {
            if (i % 4 == 0) row = rowOf(c);
            final int idx = i;
            final String path = files.get(i);
            FrameLayout tile = new FrameLayout(this);
            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.setBackground(glass(12));
            tile.addView(thumb, new FrameLayout.LayoutParams(-1, -1));
            TextView mark = text(idx == cur ? "\u2713" : "", 26, 0xFF7CFFB2);
            mark.setGravity(Gravity.TOP | Gravity.END);
            tile.addView(mark, new FrameLayout.LayoutParams(-1, -2));
            boolean custom = path.startsWith("custom:");
            String num = custom ? "Custom"
                    : path.substring(path.lastIndexOf('-') + 1).replace(".jpg", "");
            TextView lab = text(custom ? num : "#" + num, 14, Color.WHITE);
            lab.setGravity(Gravity.BOTTOM | Gravity.START);
            tile.addView(lab, new FrameLayout.LayoutParams(-1, -1));
            tile.setFocusable(true); tile.setClickable(true);
            StateListDrawable wpSd = new StateListDrawable();
            GradientDrawable wpOuter = new GradientDrawable();
            wpOuter.setColor(Color.WHITE); wpOuter.setCornerRadius(dp(14));
            GradientDrawable wpInner = new GradientDrawable();
            wpInner.setColor(0x00000000); wpInner.setCornerRadius(dp(11));
            android.graphics.drawable.LayerDrawable wpRing =
                    new android.graphics.drawable.LayerDrawable(
                            new Drawable[]{wpOuter, wpInner});
            wpRing.setLayerInset(1, dp(3), dp(3), dp(3), dp(3));
            wpSd.addState(new int[]{android.R.attr.state_focused}, wpRing);
            wpSd.addState(new int[]{}, new GradientDrawable());
            tile.setBackground(wpSd);
            tile.setContentDescription("Wallpaper " + num);
            tile.setOnFocusChangeListener((v, f) ->
                    v.animate().scaleX(f ? 1.04f : 1f).scaleY(f ? 1.04f : 1f).setDuration(100).start());
            tile.setOnClickListener(v -> { wallpaper.select(idx); show("Wallpaper"); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(250), dp(141));
            lp.setMargins(dp(6), dp(6), dp(6), dp(6));
            tile.setLayoutParams(lp);
            row.addView(tile);
            // v1.4 crash fix: was 18 parallel threads decoding 8K
            // thumbs at once = OOM crash on low-end TV. Now ONE
            // sequential worker, sampled down to tile size, RGB565,
            // cancelled when the overlay is rebuilt/closed.
            final int gen = wallpaperThumbGen;
            thumbExec.execute(() -> {
                if (gen != wallpaperThumbGen) return;
                try {
                    android.graphics.BitmapFactory.Options bounds =
                            new android.graphics.BitmapFactory.Options();
                    bounds.inJustDecodeBounds = true; bounds.inScaled = false;
                    try (java.io.InputStream in = openWallpaperThumb(path)) {
                        if (in == null) return;
                        android.graphics.BitmapFactory.decodeStream(in, null, bounds);
                    }
                    int sample = 1;
                    while (bounds.outWidth / (sample * 2) >= 320
                            && bounds.outHeight / (sample * 2) >= 180) sample *= 2;
                    android.graphics.BitmapFactory.Options o =
                            new android.graphics.BitmapFactory.Options();
                    o.inSampleSize = sample; o.inScaled = false;
                    o.inPreferredConfig = android.graphics.Bitmap.Config.RGB_565;
                    android.graphics.Bitmap bmp;
                    try (java.io.InputStream in = openWallpaperThumb(path)) {
                        if (in == null) return;
                        bmp = android.graphics.BitmapFactory.decodeStream(in, null, o);
                    }
                    if (bmp == null) return;
                    handler.post(() -> {
                        if (gen == wallpaperThumbGen && thumb.isAttachedToWindow())
                            thumb.setImageBitmap(bmp);
                        else if (!bmp.isRecycled()) bmp.recycle();
                    });
                } catch (Throwable ignore) {} // OOM here must never crash
            });
        }
        LinearLayout r = rowOf(c);
        // v2.1: guests can view/next wallpapers but cannot Add,
        // Delete or Restore — those change the owner's carousel.
        if (!guest) {
            r.addView(button("\uFF0B Add", v -> {
                try {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.setType("image/*");
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                            | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    startActivityForResult(i, 77);
                } catch (Exception e) { status("No file picker on this TV."); }
            }));
            r.addView(button("\u2715 Delete current", v -> {
                if (cur < 0 || cur >= files.size()) return;
                // Last-wallpaper guard: never empty the carousel.
                if (files.size() <= 1) {
                    status("Last wallpaper — cannot delete it.");
                    return;
                }
                String gone = files.get(cur);
                if (gone.startsWith("custom:")) {
                    // Deleting the custom image removes it for real
                    // and releases its persisted read permission.
                    try {
                        getContentResolver().releasePersistableUriPermission(
                                Uri.parse(gone.substring(7)),
                                Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Exception ignore) {}
                    getSharedPreferences("wallpaper", 0).edit()
                            .remove("custom_uri").apply();
                    wallpaper.reload();
                    status("Custom wallpaper removed.");
                } else {
                    java.util.Set<String> hid = new HashSet<>(
                            getSharedPreferences("wallpaper", 0)
                                    .getStringSet("hidden", new HashSet<>()));
                    hid.add(gone);
                    getSharedPreferences("wallpaper", 0).edit()
                            .putStringSet("hidden", hid).apply();
                    wallpaper.reload();
                    status("Wallpaper removed from carousel (Restore brings it back).");
                }
                show("Wallpaper");
            }));
            // Restore: deleted built-ins were gone forever before.
            java.util.Set<String> hidNow = getSharedPreferences("wallpaper", 0)
                    .getStringSet("hidden", new HashSet<>());
            if (!hidNow.isEmpty())
                r.addView(button("Restore deleted (" + hidNow.size() + ")", v -> {
                    getSharedPreferences("wallpaper", 0).edit()
                            .remove("hidden").apply();
                    wallpaper.reload();
                    status("Deleted wallpapers restored.");
                    show("Wallpaper");
                }));
        }
        r.addView(button("Next wallpaper", v -> { wallpaper.next(); show("Wallpaper"); }));
        r.addView(button("Close", v -> show("Home")));
    }

    private java.io.InputStream openWallpaperThumb(String path) throws Exception {
        if (path.startsWith("custom:"))
            return getContentResolver().openInputStream(
                    Uri.parse(path.substring(7)));
        return getAssets().open(path);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 77 && res == RESULT_OK && data != null && data.getData() != null) {
            if (guest) { // guests cannot add wallpapers (v2.1)
                status("Guests cannot add wallpapers.");
                return;
            }
            try {
                getContentResolver().takePersistableUriPermission(data.getData(),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignore) {}
            getSharedPreferences("wallpaper", 0).edit()
                    .putString("custom_uri", data.getData().toString()).apply();
            // v2.1: the picked image actually joins + shows in the
            // carousel now (before it was saved and never displayed).
            wallpaper.reload();
            java.util.List<String> now = wallpaper.files();
            int idx = now.indexOf("custom:" + data.getData().toString());
            if (idx >= 0) wallpaper.select(idx);
            show("Wallpaper");
            status("Wallpaper added and showing — it stays in the carousel.");
        }
        if (req == REQ_HOME_ROLE) {
            status(isDefaultLauncher()
                    ? "Default launcher ON (locked) — Home opens this. "
                            + "Tap Default launcher settings to unlock/reverse."
                    : "TV launcher kept — tap Set as default launcher "
                            + "any time to lock Home to this.");
            show("Home");
        }
    }

    private void showSettings() {
        LinearLayout c = card("Settings");
        LinearLayout qrRow = rowOf(c);
        qrRow.addView(button("\u25A6 Phone Remote \u2014 QR + PIN", v -> show("Remote")));
        line(c, "Scan QR with phone camera (same Wi-Fi) to control this TV.");
        LinearLayout tr = rowOf(c);
        tr.addView(button("\u25CF Theme: " + theme.name + " — change", v -> show("Themes")));
        tr.addView(button("Account", v -> show("Account")));
        tr.addView(button("Wallpaper", v -> show("Wallpaper")));
        LinearLayout dr = rowOf(c);
        dr.addView(button(isDefaultLauncher()
                ? "\u2302 Default launcher: ON" : "\u2302 Set as default launcher (power-on)",
                v -> requestDefaultLauncher()));
        dr.addView(button("Allow calendar (Today)", v -> requestCalendar()));
        line(c, "Default launcher (reversible lock/unlock): tap the "
                + "button and choose MS TV Launcher to lock Home/power-on "
                + "to this launcher, or choose the TV's own launcher to "
                + "unlock and go back. Change any time in TV Settings > "
                + "Apps > Default apps > Home app — nothing is permanent.");
        EditText n1 = field(c, "Name 1", store.name1(), false);
        EditText n2 = field(c, "Name 2 (optional)", store.name2(), false);
        CheckBox h1 = new CheckBox(this); h1.setText("Name 1 is home"); styleCheck(h1);
        h1.setChecked(store.home1()); c.addView(h1);
        CheckBox h2 = new CheckBox(this); h2.setText("Name 2 is home"); styleCheck(h2);
        h2.setChecked(store.home2()); c.addView(h2);
        CheckBox sample = new CheckBox(this); sample.setText("Sample-data mode (sample labels always shown)"); styleCheck(sample); sample.setChecked(store.sampleData()); c.addView(sample);
        EditText server = field(c, "Home server URL https:// only (blank = sample)", store.serverUrl(), false);
        EditText key = field(c, "Revocable TV key (never a Home Assistant token)", store.tvKey(), true);
        EditText pin = field(c, store.hasPin() ? "New guest/household PIN (blank = keep)" : "Set guest/household PIN", "", true);
        pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        LinearLayout r = rowOf(c);
        r.addView(button("Save", v -> {
            // v2.2: validate BEFORE saving. An invalid server URL
            // used to be silently dropped (erasing the old one)
            // and a short PIN silently ignored, both under a
            // cheerful "Saved." — now nothing saves and the bad
            // field is named + focused.
            String url = server.getText().toString().trim();
            while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
            if (!url.isEmpty() && !HomeStore.validServerUrl(url)) {
                status("Not saved: home server URL must be "
                        + "https://host (no password/query), "
                        + "or blank for sample.");
                focusView(server);
                return;
            }
            String newPin = pin.getText().toString().trim();
            if (!newPin.isEmpty() && !newPin.matches("\\d{4,12}")) {
                status("Not saved: PIN must be 4-12 digits "
                        + "(blank keeps the current PIN).");
                focusView(pin);
                return;
            }
            store.save(n1.getText().toString(), n2.getText().toString(),
                    h1.isChecked(), h2.isChecked(), sample.isChecked(),
                    url, key.getText().toString());
            if (!newPin.isEmpty()) store.setPin(newPin);
            // v2.1: who's-home updates guest mode LIVE. Nobody home
            // turns guest on now (not only after a restart) — but
            // only with a PIN set, else we would trap the owner.
            // Someone home keeps/returns the launcher out of guest.
            // (Settings is unreachable in guest mode, so this can
            // never be used to escape guest mode without the PIN.)
            if (store.nobodyHome()) {
                if (setGuest(true)) {
                    show("Home");
                    status("Saved. Nobody home — guest mode on.");
                } else {
                    show("Home"); // setGuest status: set PIN first
                }
            } else {
                if (guest) setGuest(false);
                status("Saved. Greeting: " + store.greetingName());
                show("Home");
            }
        }));
    }

    /** Input Devices: real TV inputs from TvInputManager when the TV
     *  exposes them, otherwise a labelled sample HDMI list. Switching uses
     *  the standard passthrough-input intent; some TVs only allow source
     *  switching from their own remote/source menu — then we say so. */
    private void showInputDevices() {
        LinearLayout c = card("Sources");
        List<TvInputInfo> inputs = new ArrayList<>();
        try {
            TvInputManager tim = (TvInputManager) getSystemService(Context.TV_INPUT_SERVICE);
            if (tim != null && tim.getTvInputList() != null) inputs = tim.getTvInputList();
        } catch (Exception ignore) {}
        if (inputs.isEmpty()) {
            line(c, "Sample inputs — this TV did not expose its input list to the launcher.");
            String[] sample = {"HDMI 1", "HDMI 2", "HDMI 3", "HDMI 4", "AV", "USB-C"};
            LinearLayout tiles = null;
            for (int i = 0; i < sample.length; i++) {
                if (i % 3 == 0) tiles = rowOf(c); // v2.0: 6 in one row overflowed the popup, last tiles clipped/unreachable
                String name = sample[i];
                tiles.addView(tileButton("\u21C4\n" + name, v -> switchInput(null, name)));
            }
        } else {
            line(c, "Inputs reported by this TV:");
            LinearLayout tiles = null;
            for (int i = 0; i < inputs.size(); i++) {
                if (i % 3 == 0) tiles = rowOf(c); // v2.0: wrap, never clip behind popup edge
                TvInputInfo info = inputs.get(i);
                CharSequence label = info.loadLabel(this);
                String name = label != null ? label.toString() : info.getId();
                String id = info.getId();
                tiles.addView(tileButton("\u21C4\n" + name, v -> switchInput(id, name)));
            }
        }
        LinearLayout r = rowOf(c);
        r.addView(button("TV source settings", v -> {
            try {
                startActivity(new Intent("android.settings.TV_INPUT_SETTINGS")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception e) {
                status("This TV does not open source settings from apps — use the Source button on the TV remote.");
            }
        }));
        r.addView(button("Close", v -> show("Home")));
    }

    private void switchInput(String inputId, String name) {
        if (inputId != null) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW,
                        TvContract.buildChannelUriForPassthroughInput(inputId));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                status("Switching to " + name + "\u2026");
                return;
            } catch (Exception ignore) {}
        }
        status("Cannot switch to " + name + " from the launcher on this TV — "
                + "use the Source/Input button on the TV remote, or connect the home server.");
    }

    /** Account: profile, who's home, guest state and sign-in status.
     *  No passwords are held on the TV; real sign-in is via home server. */
    private void showAccount() {
        LinearLayout c = card("Account");
        infoRow(c, "\u25C9", guest ? "Guest" : store.greetingName(),
                guest ? "Guest mode is ON — nothing private is shown"
                      : "Household profile \u00B7 " + (store.nobodyHome() ? "nobody home" : "home"));
        infoRow(c, "\u2302", "Who's home",
                guest ? "Hidden in guest mode"
                      : (store.name1() + (store.home1() ? " \u00B7 home" : " \u00B7 away")
                         + (store.name2().isEmpty() ? ""
                            : "   " + store.name2() + (store.home2() ? " \u00B7 home" : " \u00B7 away"))));
        boolean serverSet = !store.serverUrl().isEmpty();
        infoRow(c, "\u26BF", "Sign-in",
                serverSet ? "Home server set — account syncs from the server (no password on TV)"
                          : "Sample account — connect the home server in Settings to sign in");
        LinearLayout r = rowOf(c);
        r.addView(button(guest ? "I live here — unlock" : "Guest mode", v -> show("Guest")));
        if (!guest) r.addView(button("Settings", v -> show("Settings")));
        r.addView(button("Input devices", v -> show("Input")));
        r.addView(button("Back home", v -> show("Home")));
    }

    /** Turn guest mode on/off + persist (v2.1). Guest ON requires a
     *  household PIN to leave it again — without one we refuse and
     *  say set a PIN first, instead of trapping the owner. Returns
     *  whether guest mode is now in the requested state. */
    private boolean setGuest(boolean on) {
        if (on && !store.hasPin()) {
            status("Set a household PIN in Settings first — guest mode not turned on.");
            return false;
        }
        guest = on;
        store.setGuestOn(on);
        buildNav();
        return true;
    }

    private void showGuest() {
        LinearLayout c = card(guest ? "Guest mode is ON" : "Guest mode");
        line(c, "Guests get apps, casting, cricket, news. No names, calendar, lights, or Jarvis control.");
        line(c, "One-time guest PINs are approved on the owner's phone via the home server (planned).");
        if (!guest && !store.hasPin())
            line(c, "Set a household PIN in Settings first — guest mode "
                    + "needs a PIN so you can unlock it again.");
        EditText pin = field(c, "Household PIN", "", true);
        pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        LinearLayout r = rowOf(c);
        r.addView(button(guest ? "I live here — unlock" : "Turn guest mode on", v -> {
            if (!guest) {
                if (setGuest(true)) { show("Home"); status("Guest mode on"); }
                return; // no PIN: status already says set one first
            }
            if (System.currentTimeMillis() < pinLockUntil) { status("Locked — wait a few minutes."); return; }
            if (store.checkPin(pin.getText().toString())) {
                pinTries = 0; pinLockUntil = 0;
                store.savePinLock(0, 0); // lockout state persisted (v2.1)
                setGuest(false); show("Home"); status("Welcome home");
            } else if (++pinTries >= 3) {
                pinLockUntil = System.currentTimeMillis() + 5 * 60000;
                pinTries = 0;
                store.savePinLock(pinTries, pinLockUntil);
                status("Three wrong PINs — locked 5 minutes.");
            } else {
                store.savePinLock(pinTries, pinLockUntil);
                status("Wrong PIN (" + pinTries + "/3)");
            }
        }));
    }


    // ================= Jarvis voice commands =================
    // Orb tap / "Jarvis mic" -> SpeechRecognizer -> VoiceCommandParser ->
    // launch app / search / screen / lights / music / guest / wallpaper.
    // No mic permission or no recognizer -> Jarvis screen with typed box +
    // command chips (fallback, never a dead end).

    private void startListening() {
        if (listening) return; // never stack recognizer sessions
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                        != PackageManager.PERMISSION_GRANTED) {
            status("Jarvis needs microphone permission…");
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            fallbackToChips("No speech recognizer on this TV — type or tap a command:");
            return;
        }
        try {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(this);
                recognizer.setRecognitionListener(new RecognitionListener() {
                    @Override public void onReadyForSpeech(Bundle p) {
                        listening = true;
                        if (orb != null) orb.setListening(true);
                        status(wakeListen ? "Jarvis sleeping — say \"Jarvis\" to wake" : "Listening… say \"open YouTube\"");
                    }
                    @Override public void onBeginningOfSpeech() {
                        if (orb != null) orb.setListening(true);
                    }
                    @Override public void onRmsChanged(float rms) {
                        if (orb != null) orb.setLevel(rms);
                    }
                    @Override public void onBufferReceived(byte[] b) {}
                    @Override public void onEndOfSpeech() { stopListeningUi(); }
                    @Override public void onError(int error) {
                        stopListeningUi();
                        if (wakeListen) { // asleep: keep quietly waiting for "Jarvis"
                            scheduleWakeListen();
                            return;
                        }
                        if (greetingListen && (error == SpeechRecognizer.ERROR_NO_MATCH
                                || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                            // No response to "What can I do?" -> sleep quietly.
                            greetingListen = false;
                            sleepAssistant(false);
                            return;
                        }
                        greetingListen = false;
                        if ((error == SpeechRecognizer.ERROR_NO_MATCH
                                || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                                || error == SpeechRecognizer.ERROR_CLIENT
                                || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                                || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT)
                                && assistantAwake && voiceRetries < 1) {
                            voiceRetries++;
                            status("Didn't hear that — listening again, speak now…");
                            speak("Say again?");
                            handler.postDelayed(() -> {
                                if (assistantAwake) startListening();
                            }, 1100);
                            return;
                        }
                        voiceRetries = 0;
                        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS)
                            fallbackToChips("Microphone permission denied — type or tap a command:");
                        else if (error == SpeechRecognizer.ERROR_NO_MATCH
                                || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                            reply("I didn't catch that. Try \"open YouTube\" or tap a command.");
                        else
                            reply("Voice is unavailable right now. Tap a command instead.");
                        if (error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                                && !screen.equals("Jarvis")) show("Jarvis");
                    }
                    @Override public void onResults(Bundle results) {
                        stopListeningUi();
                        ArrayList<String> heard = results.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION);
                        if (heard == null || heard.isEmpty()) {
                            reply("I didn't catch that. Try \"open YouTube\".");
                            return;
                        }
                        String said = heard.get(0);
                        if (wakeListen) {
                            String lowSaid = said.toLowerCase(Locale.ENGLISH);
                            if (lowSaid.contains("jarvis") || lowSaid.contains("wake")) {
                                wakeListen = false;
                                wakeAssistant(true);
                            } else scheduleWakeListen();
                            return;
                        }
                        greetingListen = false;
                        voiceRetries = 0;
                        status("Heard: \"" + said + "\"");
                        handleCommand(said, "voice");
                    }
                    @Override public void onPartialResults(Bundle partial) {
                        ArrayList<String> heard = partial.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION);
                        if (heard != null && !heard.isEmpty()) {
                            if (wakeListen && heard.get(0).toLowerCase(Locale.ENGLISH)
                                    .contains("jarvis")) {
                                wakeListen = false;
                                stopListening();
                                wakeAssistant(true);
                                return;
                            }
                            if (!wakeListen)
                                status("Listening… \"" + heard.get(0) + "\"");
                        }
                    }
                    @Override public void onEvent(int type, Bundle params) {}
                });
            }
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,
                    assistant.language().equals("hi") ? "hi-IN" : "en-IN");
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Say: open YouTube");
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-IN");
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L);
            if (tts != null) tts.stop(); // mic must not hear Jarvis itself
            listening = true;
            listenStartedAt = SystemClock.uptimeMillis();
            status("Listening… speak now");
            // cancel() is async: starting instantly = ERROR_CLIENT/busy
            // on many TVs (the old "not hearing" bug). Short settle delay.
            recognizer.cancel();
            handler.postDelayed(() -> {
                if (!listening) return;
                try { recognizer.startListening(intent); }
                catch (Exception e) {
                    listening = false;
                    fallbackToChips("Voice could not start — type or tap a command:");
                }
            }, 300);
        } catch (Exception e) {
            stopListeningUi();
            fallbackToChips("Voice could not start — type or tap a command:");
        }
    }

    private void stopListeningUi() {
        listening = false;
        if (orb != null) orb.setListening(false);
    }

    private void stopListening() {
        stopListeningUi();
        if (recognizer != null) {
            try { recognizer.stopListening(); } catch (Exception ignore) {}
        }
    }

    private void fallbackToChips(String reason) {
        stopListeningUi();
        show(guest ? "Guest" : "Jarvis");
        status(reason);
        speak("Microphone is off. Type or tap a command.");
    }

    private void speak(String text) { speak(text, VoiceCommandParser.Lang.EN); }

    private void speak(String text, VoiceCommandParser.Lang lang) {
        if (ttsReady && tts != null) {
            Locale loc = lang == VoiceCommandParser.Lang.HI
                    ? new Locale("hi", "IN") : new Locale("en", "IN");
            int r = tts.setLanguage(loc);
            if (r == TextToSpeech.LANG_MISSING_DATA
                    || r == TextToSpeech.LANG_NOT_SUPPORTED)
                tts.setLanguage(new Locale("en", "IN"));
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis");
        }
    }

    /** Status line + spoken reply. */
    private void reply(String text) {
        status("Jarvis: " + text);
        speak(text);
    }

    /** Wake Jarvis and ask what to do (auto on open, hold-OK,
     *  "Jarvis" wake word, orb tap, website Wake button). */
    void wakeAssistant(boolean ask) {
        if (guest) { status("Assistant is off in guest mode."); return; }
        // Permission FIRST: asking after the spoken prompt meant the
        // dialog ate the listening window (hold-OK "did nothing").
        if (ask && Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                        != PackageManager.PERMISSION_GRANTED) {
            pendingWake = true;
            status("Jarvis needs microphone permission — tap Allow, then speak.");
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        assistantAwake = true; wakeListen = false; voiceRetries = 0;
        if (orb != null) orb.setSleeping(false);
        if (ask) {
            greetingListen = true;
            status("Jarvis: What can I do for you?");
            if (ttsReady && tts != null) {
                // Listen when the question FINISHES speaking (old fixed
                // 2.3s timer started the mic while TTS still talked, so
                // Jarvis heard itself / missed MAYUR). Fallback timer
                // covers TVs whose TTS never calls back.
                final boolean[] started = {false};
                Runnable begin = () -> {
                    if (!started[0] && assistantAwake) {
                        started[0] = true; startListening();
                    }
                };
                tts.setOnUtteranceProgressListener(
                        new android.speech.tts.UtteranceProgressListener() {
                    @Override public void onStart(String id) {}
                    @Override public void onDone(String id) {
                        if ("jarvis-ask".equals(id)) handler.post(begin);
                    }
                    @Override public void onError(String id) {
                        if ("jarvis-ask".equals(id)) handler.post(begin);
                    }
                });
                tts.speak("What can I do for you?",
                        TextToSpeech.QUEUE_FLUSH, null, "jarvis-ask");
                handler.postDelayed(begin, 4000);
            } else {
                startListening();
            }
        }
    }

    /** Sleep/off: stop talking+listening, dim orb, wait for "Jarvis". */
    void sleepAssistant(boolean sayBye) {
        assistantAwake = false; greetingListen = false;
        stopListening();
        if (tts != null && !sayBye) tts.stop();
        if (orb != null) orb.setSleeping(true);
        status("Jarvis off — hold OK, or wake from the control website.");
        if (sayBye) speak("Okay, Jarvis off. Hold OK to talk again.");
        scheduleWakeListen();
    }

    /** While asleep, quietly re-listen in short rounds for "Jarvis".
     *  Honest limit: Android SpeechRecognizer is round-based, not a
     *  true always-on hotword DSP — rounds restart automatically. */
    private void scheduleWakeListen() {
        // OFF means off (MAYUR 2026-12-23): no wake-word listening
        // rounds burning CPU/mic. Hold OK or website wakes Jarvis.
        if (true) return;
        if (assistantAwake || guest) return;
        handler.postDelayed(() -> {
            if (!assistantAwake && !guest
                    && SpeechRecognizer.isRecognitionAvailable(this)
                    && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                            == PackageManager.PERMISSION_GRANTED) {
                wakeListen = true;
                startListening();
            }
        }, 900);
    }

    /** Execute one voice/typed/chip command. */
    void handleCommand(String raw) { handleCommand(raw, "text"); }

    void handleCommand(String raw, String source) {
        if (raw != null && raw.length() > 300) raw = raw.substring(0, 300);
        String low = raw == null ? "" : raw.toLowerCase(Locale.ENGLISH);
        // v2.1: "lights band karo" / "music band karo" / "guest mode
        // band karo" are lights/music/guest commands, NOT Jarvis
        // sleep. The old generic "band karo" sleep check ran first
        // and swallowed them. Only a bare/assistant "band karo"
        // sleeps Jarvis; the rest fall through to the parser.
        boolean deviceBand = low.contains("light") || low.contains("music")
                || low.contains("guest");
        // Sleep / off phrases (MAYUR 2026-12-21): "sleep", "don't
        // want", "not now", "off assistant", "stop", Hindi too.
        if (!deviceBand && (low.contains("sleep") || low.contains("so jao")
                || low.contains("don't want") || low.contains("dont want")
                || low.contains("do not want") || low.contains("not now")
                || low.contains("no thanks") || low.contains("off assistant")
                || low.contains("assistant off") || low.contains("turn off assistant")
                || low.contains("turn yourself off")
                || low.trim().equals("stop") || low.contains("be quiet")
                || low.contains("chup") || low.contains("band karo"))) {
            sleepAssistant(true);
            return;
        }
        // Wake phrases: just "Jarvis" / "hey Jarvis" / "wake up".
        String bare = low.replaceAll("[^a-z ]", "").trim();
        if (bare.equals("jarvis") || bare.equals("hey jarvis")
                || bare.equals("wake up") || bare.equals("jarvis wake up")) {
            wakeAssistant(true);
            return;
        }
        if (!assistantAwake) assistantAwake = true; // any real command wakes
        if (orb != null) orb.setSleeping(false);
        if (guest && (low.contains("theme") || low.contains("source")
                || low.contains("hdmi"))) {
            reply("That is not available in guest mode.");
            return;
        }
        if (low.contains("theme")) {
            Theme t = Theme.match(low.replace("theme", "").replace("change", "")
                    .replace("to", "").replace("apply", "").trim());
            if (t != null) { reply("Theme: " + t.name); applyTheme(t); return; }
            show("Themes"); reply("Pick a theme."); return;
        }
        if (low.contains("wallpaper")) {
            // v2.2: "next wallpaper" advances (the generic check
            // used to swallow it and only open the overlay, so the
            // parser's WALLPAPER_NEXT never ran). Plain "wallpaper"
            // still opens the picker.
            if (low.contains("next") || low.contains("change")
                    || low.contains("agla") || low.contains("badlo")) {
                if (wallpaper != null) wallpaper.next();
                if (screen.equals("Wallpaper")) show("Wallpaper");
                reply("Next wallpaper.");
            } else { show("Wallpaper"); reply("Wallpaper."); }
            return;
        }
        if (low.contains("source") || low.contains("hdmi")) { show("Input"); reply("Sources."); return; }
        VoiceCommandParser.Command c = VoiceCommandParser.parse(raw);
        // One shared memory: voice, text and chips all land in the same log.
        assistant.logTurn(source, c.lang.name().toLowerCase(Locale.ENGLISH), raw);
        boolean privateCmd = c.type == VoiceCommandParser.Type.REMEMBER
                || c.type == VoiceCommandParser.Type.FORGET
                || c.type == VoiceCommandParser.Type.MORNING_BRIEF
                || c.type == VoiceCommandParser.Type.DAY
                || c.type == VoiceCommandParser.Type.HOUSE_CHECK
                || c.type == VoiceCommandParser.Type.APPROVAL
                || c.type == VoiceCommandParser.Type.BUILD_REQUEST
                || c.type == VoiceCommandParser.Type.GOOD_NIGHT
                || c.type == VoiceCommandParser.Type.MEMORY_ZOOM;
        if (guest && privateCmd) {
            reply("That is not available in guest mode.");
            return;
        }
        switch (c.type) {
            case STOP:
                stopJarvis();
                break;
            case REMEMBER:
                assistant.addMemory(c.target, c.query);
                serverPost("/tv/memory", "{\"kind\":\"" + c.target
                        + "\",\"text\":" + JSONObject.quote(c.query) + "}");
                reply(c.lang == VoiceCommandParser.Lang.EN
                        ? "Remembered: " + c.query
                        : "Yaad kar liya: " + c.query);
                break;
            case FORGET: {
                int n = assistant.forget(c.query);
                serverPost("/tv/memory/forget",
                        "{\"text\":" + JSONObject.quote(c.query) + "}");
                reply(n > 0 ? "Forgotten (" + n + ")."
                        : "I had nothing matching that in memory.");
                break;
            }
            case MEMORY_ZOOM:
                memoryZoom = true;
                show("Memory");
                reply("Memory map, zoomed in.");
                break;
            case MORNING_BRIEF:
                show("Brief");
                speak(briefText(), c.lang);
                status("Jarvis: morning brief");
                break;
            case DAY:
                show("Day");
                reply("Your day" + (store.serverUrl().isEmpty()
                        ? " (sample until the home server is connected)." : "."));
                break;
            case HOUSE_CHECK:
                show("Checks");
                runHouseCheck(true);
                break;
            case APPROVAL:
                // Asks first: queue it, phone decides, TV never executes.
                assistant.requestApproval(c.target, c.query);
                serverPost("/tv/approvals", "{\"action\":\"" + c.target
                        + "\",\"detail\":" + JSONObject.quote(c.query) + "}");
                show("Approvals");
                reply("I will ask on your phone first. Nothing done yet.");
                break;
            case BUILD_REQUEST:
                if (c.query.isEmpty()) {
                    show("Build");
                    reply("Tell me the feature, and I will plan it for your approval.");
                } else {
                    queueBuild(c.query);
                    show("Build");
                    reply("Planned: " + c.query
                            + ". Approve on your phone, then it builds and tests.");
                }
                break;
            case HOME:
                show("Home");
                reply("Home.");
                break;
            case WEATHER:
                show("Home");
                reply(store.place() + ": " + condText + ", " + tempText + ".");
                break;
            case HELP:
                show(guest ? "Guest" : "Jarvis");
                reply("Say open YouTube, open Netflix, play Arijit Singh songs, "
                        + "watch RRR on Netflix, weather, go home, or close YouTube.");
                break;
            case OPEN_APP:
                openApp(c.target);
                break;
            case PLAY_SEARCH: {
                String svc = c.service.isEmpty()
                        ? (findPackage("spotify") != null ? "spotify" : "youtube")
                        : c.service;
                searchInService(svc, c.query, "Playing " + titleCase(c.query) + " on "
                        + displayName(svc) + ".");
                break;
            }
            case WATCH_TITLE:
                // Netflix/Prime expose search, not guaranteed autoplay:
                // open the title search inside the app, user picks the result.
                searchInService(c.service, c.query,
                        "Opening " + titleCase(c.query) + " search on "
                                + displayName(c.service) + ".");
                break;
            case CLOSE_APP:
                closeApp(c.target);
                break;
            case SCREEN:
                if (guest && !c.target.equals("Music") && !c.target.equals("Cricket")
                        && !c.target.equals("News") && !c.target.equals("Media Wall")
                        && !c.target.equals("Guest")) {
                    reply(c.target + " is not available in guest mode.");
                } else {
                    show(c.target);
                    reply(c.target + ".");
                }
                break;
            case LIGHTS:
                if (guest) { reply("Lights are not available in guest mode."); break; }
                if (c.target.equals("warm")) { lightsWarm(true); break; }
                serverPost("/tv/lights", "{\"action\":\"" + c.target + "\"}");
                show("Lights");
                reply("Lights " + c.target + "."
                        + (store.serverUrl().isEmpty() ? " Sample only, no home server yet." : ""));
                break;
            case MUSIC:
                serverPost("/tv/music", "{\"action\":\"" + c.target + "\"}");
                show("Music");
                reply(c.target.equals("play") ? "Playing music."
                        : c.target.equals("pause") ? "Music paused." : "Next track.");
                break;
            case GUEST_ON:
                if (setGuest(true)) { show("Home"); reply("Guest mode on."); }
                else reply("Set a household PIN in Settings first.");
                break;
            case GUEST_OFF:
                show("Guest");
                reply("Enter the household PIN to leave guest mode.");
                break;
            case WALLPAPER_NEXT:
                if (wallpaper != null) wallpaper.next();
                reply("Next wallpaper.");
                break;
            case GOOD_NIGHT:
                serverPost("/tv/scene", "{\"ask\":\"good night\"}");
                reply("Good night.");
                break;
            default:
                show(guest ? "Guest" : "Jarvis");
                reply("I didn't understand \"" + raw + "\". Try open YouTube, "
                        + "play Arijit Singh songs, or weather.");
        }
    }

    private static String titleCase(String s) {
        if (s.equals("rrr")) return "RRR";
        StringBuilder out = new StringBuilder();
        for (String w : s.split(" ")) {
            if (w.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return out.toString();
    }

    private static String displayName(String key) {
        switch (key) {
            case "youtube": return "YouTube";
            case "netflix": return "Netflix";
            case "prime": return "Prime Video";
            case "hotstar": return "Hotstar";
            case "disney": return "Disney+";
            case "spotify": return "Spotify";
            default: return titleCase(key);
        }
    }

    /** Known TV/phone packages for common apps, best first. */
    private static String[] knownPackages(String target) {
        switch (VoiceCommandParser.normalize(target)) {
            case "youtube": case "you tube":
                return new String[]{"com.google.android.youtube.tv", "com.google.android.youtube"};
            case "netflix":
                return new String[]{"com.netflix.ninja", "com.netflix.mediaclient"};
            case "prime": case "prime video": case "amazon prime": case "amazon prime video":
                return new String[]{"com.amazon.amazonvideo.livingroom",
                        "com.amazon.avod.thirdpartyclient", "com.amazon.avod"};
            case "hotstar": case "disney hotstar":
                return new String[]{"in.startv.hotstar", "com.hotstar.android"};
            case "disney": case "disney plus":
                return new String[]{"com.disney.disneyplus", "in.startv.hotstar"};
            case "spotify":
                return new String[]{"com.spotify.tv.android", "com.spotify.music"};
            case "plex": return new String[]{"com.plexapp.android"};
            case "vlc": return new String[]{"org.videolan.vlc"};
            case "chrome": return new String[]{"com.android.chrome"};
            case "play store": case "google play": case "google play store":
                return new String[]{"com.android.vending"};
            case "settings": case "android settings":
                return new String[]{"com.android.tv.settings", "com.android.settings"};
            case "jiocinema": case "jio cinema":
                return new String[]{"com.jio.media.ondemand", "com.jio.jioplay.tv"};
            case "zee5": return new String[]{"com.zee5.aosp", "com.graymatrix.did"};
            case "sonyliv": case "sony liv":
                return new String[]{"com.sonyliv", "com.sony.sonyliv"};
            default: return new String[0];
        }
    }

    private boolean packageExists(String pkg) {
        try { getPackageManager().getPackageInfo(pkg, 0); return true; }
        catch (Exception e) { return false; }
    }

    /**
     * Resolve a spoken app name to an installed package: known aliases
     * first, then any installed launcher/leanback app by label or package.
     * Returns null when the app is not installed (or not visible — the
     * manifest <queries> block in docs/README-AVAN.md fixes visibility).
     */
    /** Installed launchable apps, queried ONCE (was: full query per
     *  dock tile + per command = seconds of lag on low-end TV). */
    private java.util.Map<String,String> installedApps() {
        if (appCache != null) return appCache;
        appCache = new java.util.LinkedHashMap<>();
        PackageManager pm = getPackageManager();
        List<ResolveInfo> all = new ArrayList<>();
        all.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        all.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER), 0));
        for (ResolveInfo ri : all) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            appCache.putIfAbsent(VoiceCommandParser.normalize(
                    ri.loadLabel(pm).toString()), pkg);
        }
        return appCache;
    }
    private String findPackage(String target) {
        String want = VoiceCommandParser.normalize(target);
        String cached = installedApps().get(want);
        if (cached != null) return cached;
        for (String pkg : knownPackages(want))
            if (packageExists(pkg)) return pkg;
        PackageManager pm = getPackageManager();
        List<ResolveInfo> all = new ArrayList<>();
        all.addAll(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        all.addAll(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));
        String containsMatch = null;
        for (ResolveInfo ri : all) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            String label = VoiceCommandParser.normalize(ri.loadLabel(pm).toString());
            if (label.equals(want)) return pkg;
            if (containsMatch == null && (label.contains(want) || want.contains(label)
                    || pkg.toLowerCase(Locale.ENGLISH).contains(want.replace(" ", ""))))
                containsMatch = pkg;
        }
        return containsMatch;
    }

    private boolean guestBlocked(String target, String pkg) {
        if (!guest) return false;
        String t = VoiceCommandParser.normalize(target);
        return t.contains("settings") || t.contains("play store")
                || (pkg != null && (pkg.contains("settings") || pkg.contains("vending")));
    }

    private void openApp(String target) {
        String name = displayName(VoiceCommandParser.serviceKey(target).isEmpty()
                ? target : VoiceCommandParser.serviceKey(target));
        if (VoiceCommandParser.normalize(target).equals("settings")) {
            if (guest) { reply("Settings is not available in guest mode."); return; }
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                reply("Opening Settings.");
            } catch (Exception e) { show("Settings"); reply("Settings."); }
            return;
        }
        String pkg = findPackage(target);
        if (guestBlocked(target, pkg)) {
            reply(name + " is not available in guest mode.");
            return;
        }
        if (pkg == null) {
            show("Media Wall");
            reply(name + " is not installed on this TV. Here are your apps.");
            return;
        }
        Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch == null) {
            // Leanback-only apps sometimes need the leanback launcher intent.
            launch = new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER).setPackage(pkg);
        }
        try {
            startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            reply("Opening " + name + ".");
        } catch (Exception e) {
            show("Media Wall");
            reply("Could not open " + name + ". Here are your apps.");
        }
    }

    /** Open a search inside YouTube/Spotify/Netflix/Prime/Hotstar/Disney+. */
    private void searchInService(String service, String query, String spoken) {
        String pkg = findPackage(service);
        String url;
        switch (service) {
            case "youtube":
                url = "https://www.youtube.com/results?search_query=" + Uri.encode(query); break;
            case "spotify":
                url = "spotify:search:" + Uri.encode(query); break;
            case "netflix":
                url = "https://www.netflix.com/search?q=" + Uri.encode(query); break;
            case "prime":
                url = "https://www.primevideo.com/search/ref=atv_nb_sr?phrase="
                        + Uri.encode(query); break;
            case "hotstar":
                url = "https://www.hotstar.com/in/search?q=" + Uri.encode(query); break;
            case "disney":
                url = "https://www.disneyplus.com/search?q=" + Uri.encode(query); break;
            default:
                openApp(service); return;
        }
        if (pkg == null) {
            show("Media Wall");
            reply(displayName(service) + " is not installed on this TV. Here are your apps.");
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
            reply(spoken);
        } catch (Exception e) {
            // App present but rejected the deep link: open the app itself.
            try {
                Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
                if (launch != null) {
                    startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    reply("Opening " + displayName(service) + " — search for "
                            + titleCase(query) + " there.");
                    return;
                }
            } catch (Exception ignore) {}
            reply("Could not open " + displayName(service) + " search.");
        }
    }

    /**
     * "Close YouTube": honest Android limit — a launcher cannot force-close
     * another app's foreground process without accessibility/device-admin.
     * What it can do: killBackgroundProcesses (needs the
     * KILL_BACKGROUND_PROCESSES permission) and return home, which is
     * exactly the state the named app is in while Jarvis is listening.
     */
    private void closeApp(String target) {
        String name = displayName(VoiceCommandParser.serviceKey(target).isEmpty()
                ? target : VoiceCommandParser.serviceKey(target));
        String pkg = findPackage(target);
        show("Home");
        if (pkg == null) {
            reply(name + " is not installed, so there is nothing to close. Home.");
            return;
        }
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) am.killBackgroundProcesses(pkg);
        } catch (Exception ignore) {}
        status("Jarvis: closed " + name + " in the background and returned home. "
                + "Android does not let a launcher force-close a foreground app.");
        speak("Closed " + name + ". Home.");
    }


    // ================= assistant checks / brief / control =================

    private final Runnable assistantTick = new Runnable() {
        @Override public void run() {
            // 30-minute house checks + morning brief, while the launcher
            // process runs. The home server does the real 24/7 job.
            if (assistant.checksEnabled()
                    && System.currentTimeMillis() - assistant.lastCheckAt()
                            >= assistant.checkIntervalMinutes() * 60000L)
                runHouseCheck(false);
            maybeMorningBrief();
            pollSideNote();
            // v2.1: PIN screen never shows a dead PIN. While Remote/
            // Checks is open, refresh it before the PIN expires
            // (rotate + re-show inside the last 90 s) and whenever
            // the PIN changed under it (pair/disconnect rotation).
            if (screen.equals("Remote") || screen.equals("Checks")) {
                long left = ControlServer.pinExpiresAt()
                        - System.currentTimeMillis();
                if (left < 90000) ControlServer.rotatePin();
                else ControlServer.ensureFreshPin();
                if (!ControlServer.PIN.equals(shownRemotePin)) {
                    show(screen);
                    status("New PIN ready above (valid 10 minutes).");
                }
            }
            handler.postDelayed(this, 60000);
        }
    };

    private void scheduleAssistantChecks() {
        handler.postDelayed(assistantTick, 60000);
    }

    private void maybeMorningBrief() {
        if (!assistant.briefEnabled() || guest) return;
        String now = new java.text.SimpleDateFormat("HH:mm", Locale.ENGLISH)
                .format(new java.util.Date());
        String today = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
                .format(new java.util.Date());
        if (now.equals(assistant.briefTime())
                && !today.equals(assistant.lastBriefDay())) {
            assistant.markBriefShown(today);
            show("Brief");
            speak(briefText());
        }
    }

    /**
     * Doors/leaks/internet check. Silent unless it matters: with no
     * server (sample) or an all-quiet reply, nothing is spoken and the
     * screen does not change. A server alert is shown + spoken once.
     */
    private void runHouseCheck(boolean manual) {
        String base = store.serverUrl();
        if (!base.isEmpty() && !base.startsWith("https://")) {
            if (manual) reply("Home server must use https:// for security.");
            return;
        }
        if (base.isEmpty()) {
            assistant.recordCheck("");
            if (manual) reply("House check (sample): doors, leaks and "
                    + "internet all quiet. Connect the home server for real sensors.");
            return;
        }
        new Thread(() -> {
            String alert = "";
            try {
                HttpURLConnection c = (HttpURLConnection)
                        new URL(base + "/tv/checks/status").openConnection();
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(6000); c.setReadTimeout(6000);
                if (!store.tvKey().isEmpty())
                    c.setRequestProperty("Authorization", "Bearer " + store.tvKey());
                BufferedReader r = new BufferedReader(
                        new InputStreamReader(c.getInputStream()));
                StringBuilder sb = new StringBuilder(); String line;
                while ((line = r.readLine()) != null) { sb.append(line); if (sb.length() > 262144) throw new Exception("response too large"); }
                r.close();
                JSONObject o = new JSONObject(sb.toString());
                JSONArray alerts = o.optJSONArray("alerts");
                if (alerts != null && alerts.length() > 0) {
                    StringBuilder a = new StringBuilder();
                    for (int i = 0; i < alerts.length(); i++) {
                        if (a.length() > 0) a.append("; ");
                        a.append(alerts.optString(i));
                    }
                    alert = a.toString();
                }
            } catch (Exception e) {
                if (assistant.checkInternet())
                    alert = "internet/home server unreachable";
            }
            final String found = alert;
            runOnUiThread(() -> {
                assistant.recordCheck(found);
                if (!found.isEmpty()) {
                    status("House check alert: " + found);
                    speak("House check: " + found);
                } else if (manual) {
                    reply("House check: all quiet.");
                }
                if (screen.equals("Checks")) show("Checks");
            });
        }).start();
    }

    /** Side note can also be pushed by the home server; poll once a
     *  minute alongside the checks. No server = control website only. */
    private void pollSideNote() {
        String base = store.serverUrl();
        if (!base.startsWith("https://")) return; // HTTPS only (v1.2)
        if (base.isEmpty()) return;
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection)
                        new URL(base + "/tv/note").openConnection();
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(5000); c.setReadTimeout(5000);
                if (!store.tvKey().isEmpty())
                    c.setRequestProperty("Authorization", "Bearer " + store.tvKey());
                BufferedReader r = new BufferedReader(
                        new InputStreamReader(c.getInputStream()));
                StringBuilder sb = new StringBuilder(); String line;
                while ((line = r.readLine()) != null) { sb.append(line); if (sb.length() > 262144) throw new Exception("response too large"); }
                r.close();
                JSONObject o = new JSONObject(sb.toString());
                runOnUiThread(() -> {
                    assistant.setSideNote(o.optString("title", "Side note"),
                            o.optString("text", ""), o.optBoolean("visible", false),
                            o.optLong("expiresAt", 0));
                    if (screen.equals("Home")) updateSideNote();
                });
            } catch (Exception ignore) { /* keep last note */ }
        }).start();
    }

    // ---- companion control website (phone/PC, same Wi-Fi) -------------

    private String controlAddress() {
        String ip = ControlServer.localIp();
        return (ip.isEmpty() ? "<TV-IP>" : ip) + ":" + ControlServer.PORT;
    }

    private void startControlServer() {
        controlServer = new ControlServer(new ControlServer.Host() {
            @Override public String stateJson() { return controlStateJson(); }
            @Override public boolean apply(String path, JSONObject body) {
                // v2.1: report the ACTUAL result, not "accepted".
                // UI work runs on the main thread; the control-server
                // worker waits (bounded) for its true/false, so the
                // phone page can honestly say Done / TV said no.
                if (Looper.myLooper() == Looper.getMainLooper())
                    return applyControl(path, body);
                final boolean[] result = {false};
                final java.util.concurrent.CountDownLatch done =
                        new java.util.concurrent.CountDownLatch(1);
                handler.post(() -> {
                    try { result[0] = applyControl(path, body); }
                    catch (Throwable ignore) { result[0] = false; }
                    done.countDown();
                });
                try {
                    return done.await(5, java.util.concurrent.TimeUnit.SECONDS)
                            && result[0];
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
            @Override public void onRemoteReset() {
                // Phone disconnected: sessions cleared, PIN rotated.
                // Refresh QR/PIN screen if showing, else tell the user.
                handler.post(() -> {
                    if (screen.equals("Remote") || screen.equals("Checks"))
                        show(screen);
                    status("Device disconnected \u2014 sessions reset, "
                            + "new PIN in Settings \u2192 Phone Remote.");
                });
            }
            @Override public String controlHtml() {
                try (java.io.InputStream in = getAssets().open("control.html")) {
                    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[8192]; int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    return out.toString("UTF-8");
                } catch (Exception e) {
                    return "<html><body><h1>My TV Home control</h1>"
                            + "<p>control.html asset missing.</p></body></html>";
                }
            }
        });
        controlServer.start();
    }

    private String controlStateJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("screen", screen);
            o.put("guest", guest);
            o.put("greeting", guest ? "Guest" : store.greetingName());
            o.put("weather", condText + " " + tempText);
            o.put("place", store.place());
            o.put("sample", store.sampleData());
            o.put("language", assistant.language());
            o.put("assistantAwake", assistantAwake);
            o.put("autoAssistant", assistant.autoAssistant());
            o.put("theme", theme.name);
            JSONObject note = new JSONObject();
            note.put("title", guest ? "" : assistant.sideNoteTitle());
            note.put("text", guest ? "" : assistant.sideNoteText());
            note.put("visible", !guest && assistant.sideNoteVisible());
            o.put("note", note);
            JSONObject checks = new JSONObject(checksJson());
            checks.put("lastCheckAt", assistant.lastCheckAt());
            checks.put("lastAlert", assistant.lastAlert());
            o.put("checks", checks);
            o.put("briefEnabled", assistant.briefEnabled());
            o.put("briefTime", assistant.briefTime());
            o.put("approvalsPending", guest ? 0 : assistant.approvals().size());
            o.put("buildQueue", guest ? 0 : assistant.buildQueue().size());
            JSONArray mem = new JSONArray();
            if (!guest) for (JSONObject e : assistant.memory()) mem.put(e);
            o.put("memory", mem);
        } catch (Exception ignore) {}
        return o.toString();
    }

    private static String cap(String v, int n) {
        if (v == null) return "";
        return v.length() > n ? v.substring(0, n) : v;
    }
    private static String whitelist(String v, String... allowed) {
        for (String a : allowed) if (a.equals(v)) return v;
        return allowed[0];
    }
    private static double clamp(double v) {
        return Double.isNaN(v) ? 0 : Math.max(-200, Math.min(200, v));
    }

    /** Apply one control-website action on the UI thread.
     *  Returns the actual success (v2.1) — unknown/invalid/blocked
     *  actions return false instead of a blanket "accepted".
     *  Guest gate (v2.1): in guest mode the paired phone may only
     *  use guest-safe actions (guest screens, music, next wallpaper,
     *  navigation/volume/media remote keys, guest-on). Memory,
     *  settings, theme, apps, Jarvis wake/auto, side note, lights,
     *  commands, typed text, mouse and the remote mic are blocked.
     *  State + disconnect are handled in ControlServer and stay
     *  available (state is already guest-redacted). */
    private boolean applyControl(String path, JSONObject b) {
        if (guest && !guestControlAllowed(path, b)) {
            status("Not available in guest mode (control website).");
            return false;
        }
        switch (path) {
            case "/api/note":
                assistant.setSideNote(cap(b.optString("title", "Side note"), 80),
                        cap(b.optString("text", ""), 500),
                        b.optBoolean("visible", true),
                        Math.min(b.optLong("expiresAt", 0),
                                System.currentTimeMillis() + 7L * 86400000));
                if (screen.equals("Home")) updateSideNote();
                status("Side note updated from control website.");
                return true;
            case "/api/note/clear":
                assistant.clearSideNote();
                if (screen.equals("Home")) updateSideNote();
                return true;
            case "/api/command": {
                String cmd = cap(b.optString("command", ""), 200).trim();
                if (cmd.isEmpty()) return false;
                handleCommand(cmd, "text");
                return true;
            }
            case "/api/wallpaper/next":
                if (wallpaper == null || wallpaper.files().isEmpty()) return false;
                wallpaper.next();
                status("Next wallpaper (control website).");
                return true;
            case "/api/guest":
                if (!b.optBoolean("on", true)) {
                    status("Guest mode off needs the household PIN on TV.");
                    return false;
                }
                if (!setGuest(true)) return false; // no PIN: set one first
                show("Home");
                status("Guest mode on (control website).");
                return true;
            case "/api/lights": {
                String act = b.optString("action", "");
                if (!act.equals("on") && !act.equals("off")
                        && !act.equals("dim") && !act.equals("bright"))
                    return false;
                serverPost("/tv/lights", "{\"action\":\"" + act + "\"}");
                show("Lights");
                status("Lights " + act + " (control website).");
                return true;
            }
            case "/api/music": {
                String act = b.optString("action", "");
                if (!act.equals("play") && !act.equals("pause")
                        && !act.equals("next") && !act.equals("prev")
                        && !act.equals("stop"))
                    return false;
                serverPost("/tv/music", "{\"action\":\"" + act + "\"}");
                show("Music");
                status("Music " + act + " (control website).");
                return true;
            }
            case "/api/screen": {
                // v2.1: "Media Wall" (what control.html sends) was
                // missing from this list, so Apps silently went Home.
                String scr = b.optString("screen", "");
                if (scr.equals("Media")) scr = "Media Wall";
                String[] allowed = {"Home", "Jarvis", "Lights",
                        "Media Wall", "Music", "Cricket", "News", "More",
                        "Settings", "Remote", "Themes", "Wallpaper",
                        "Guest", "Memory", "Checks", "Day", "Brief",
                        "Approvals", "Build", "Account", "Input",
                        "Display", "Apps"};
                boolean ok = false;
                for (String a : allowed) if (a.equals(scr)) ok = true;
                if (!ok) return false;
                show(scr);
                return true;
            }
            case "/api/memory/add": {
                // v2.1: "unfinished" (what control.html sends) was
                // missing, so it silently saved as "fact".
                String kind = b.optString("kind", "");
                if (!kind.equals("fact") && !kind.equals("preference")
                        && !kind.equals("unfinished"))
                    return false;
                String text = cap(b.optString("text", ""), 300).trim();
                if (text.isEmpty()) return false;
                assistant.addMemory(kind, text);
                if (screen.equals("Memory")) show("Memory");
                return true;
            }
            case "/api/memory/delete": {
                int idx = b.optInt("index", -1);
                if (idx < 0 || idx >= assistant.memory().size()) return false;
                assistant.deleteMemory(idx);
                if (screen.equals("Memory")) show("Memory");
                return true;
            }
            case "/api/settings": {
                boolean any = false;
                if (b.has("language")) {
                    assistant.setLanguage(whitelist(b.optString("language"),
                            "auto", "en", "hi", "hinglish"));
                    any = true;
                }
                if (b.has("briefEnabled") || b.has("briefTime")) {
                    assistant.saveBrief(
                            b.optBoolean("briefEnabled", assistant.briefEnabled()),
                            b.optString("briefTime", "").matches("([01]\\d|2[0-3]):[0-5]\\d")
                                    ? b.optString("briefTime") : assistant.briefTime());
                    any = true;
                }
                if (b.has("checksEnabled")) {
                    assistant.saveChecks(b.optBoolean("checksEnabled"),
                            b.optBoolean("doors", assistant.checkDoors()),
                            b.optBoolean("leaks", assistant.checkLeaks()),
                            b.optBoolean("internet", assistant.checkInternet()));
                    any = true;
                }
                if (any) status("Settings updated from control website.");
                return any;
            }
            case "/api/remote":
                return remoteKey(b.optString("key", ""));
            case "/api/text":
                return remoteText(cap(b.optString("text", ""), 500),
                        b.optBoolean("submit", false));
            case "/api/mouse":
                return remoteMouse(clamp(b.optDouble("dx", 0)),
                        clamp(b.optDouble("dy", 0)),
                        b.optBoolean("click", false));
            case "/api/assistant":
                // Website Jarvis control: wake / sleep / ask / auto-on-open.
                switch (b.optString("action", "")) {
                    case "wake": case "ask": wakeAssistant(true); return !guest;
                    case "sleep": case "off": sleepAssistant(true); return true;
                    case "auto_on":
                        assistant.setAutoAssistant(true);
                        status("Jarvis will auto-ask when the launcher opens.");
                        return true;
                    case "auto_off":
                        assistant.setAutoAssistant(false);
                        status("Jarvis auto-ask on open is off.");
                        return true;
                    default: return false;
                }
            case "/api/theme": {
                Theme wt = Theme.match(b.optString("theme", ""));
                if (wt == null) return false;
                applyTheme(wt);
                return true;
            }
            case "/api/app": {
                String app = cap(b.optString("app", ""), 60).trim();
                if (app.isEmpty()) return false;
                handleCommand("open " + app, "text");
                return true;
            }
            default:
                status("Unknown control action: " + path);
                return false;
        }
    }

    /** Guest-safe control-website actions (v2.1 allowlist). */
    private boolean guestControlAllowed(String path, JSONObject b) {
        switch (path) {
            case "/api/guest":
                return b.optBoolean("on", true); // on only, never off
            case "/api/music":
            case "/api/wallpaper/next":
                return true;
            case "/api/screen": {
                String scr = b.optString("screen", "");
                if (scr.equals("Media")) scr = "Media Wall";
                return scr.equals("Home") || scr.equals("Media Wall")
                        || scr.equals("Music") || scr.equals("Cricket")
                        || scr.equals("News") || scr.equals("Guest")
                        || scr.equals("Input") || scr.equals("Account")
                        || scr.equals("Wallpaper") || scr.equals("Display");
            }
            case "/api/remote": {
                // Navigation/volume/media only: no mic, no number
                // keys (could type the household PIN), no menu.
                String k = b.optString("key", "");
                return k.equals("up") || k.equals("down")
                        || k.equals("left") || k.equals("right")
                        || k.equals("ok") || k.equals("back")
                        || k.equals("home") || k.equals("volup")
                        || k.equals("voldown") || k.equals("mute")
                        || k.equals("playpause") || k.equals("next")
                        || k.equals("prev") || k.equals("stop")
                        || k.equals("rewind") || k.equals("ff")
                        || k.equals("wallpaper");
            }
            default:
                return false; // note/command/lights/memory/settings/
                              // text/mouse/assistant/theme/app blocked
        }
    }

    /** Smart-TV remote keys from phone/PC control website.
     *  D-pad/OK/back act inside this launcher; volume + media keys are
     *  system-wide via AudioManager; Home opens the launcher. Keys
     *  inside OTHER apps need an Accessibility service (roadmap) —
     *  Android does not let a launcher inject keys into other apps. */
    private boolean remoteKey(String key) {
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        switch (key) {
            case "up": injectKey(KeyEvent.KEYCODE_DPAD_UP); break;
            case "down": injectKey(KeyEvent.KEYCODE_DPAD_DOWN); break;
            case "left": injectKey(KeyEvent.KEYCODE_DPAD_LEFT); break;
            case "right": injectKey(KeyEvent.KEYCODE_DPAD_RIGHT); break;
            case "ok": injectKey(KeyEvent.KEYCODE_DPAD_CENTER); break;
            case "back":
                if (!onHome()) show("Home"); else injectKey(KeyEvent.KEYCODE_BACK);
                break;
            case "home": show("Home"); break;
            case "menu": show("More"); break;
            case "volup":
                if (am != null) am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI);
                break;
            case "voldown":
                if (am != null) am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                break;
            case "mute":
                if (am != null) am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI);
                break;
            case "playpause": mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); break;
            case "next": mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT); break;
            case "prev": mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS); break;
            case "stop": mediaKey(KeyEvent.KEYCODE_MEDIA_STOP); break;
            case "rewind": mediaKey(KeyEvent.KEYCODE_MEDIA_REWIND); break;
            case "ff": mediaKey(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD); break;
            case "mic":
                if (guest) return false; // remote mic blocked in guest
                startListening(); break;
            case "wallpaper":
                if (wallpaper != null) wallpaper.next();
                break;
            default:
                if (key.startsWith("num") && key.length() == 4
                        && Character.isDigit(key.charAt(3)))
                    injectKey(KeyEvent.KEYCODE_0 + (key.charAt(3) - '0'));
                else { status("Remote key: " + key); return false; }
        }
        return true;
    }
    private void injectKey(int code) {
        long now = SystemClock.uptimeMillis();
        dispatchKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0));
        dispatchKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0));
    }
    private void mediaKey(int code) {
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;
        long now = SystemClock.uptimeMillis();
        am.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0));
        am.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0));
    }
    /** Keyboard from phone/PC: types into the focused field on TV;
     *  if no field is focused, copies to TV clipboard + shows text. */
    private boolean remoteText(String text, boolean submit) {
        View f = getCurrentFocus();
        if (f instanceof EditText) {
            EditText e = (EditText) f;
            int at = Math.max(0, e.getSelectionStart());
            e.getText().insert(at, text);
            if (submit) injectKey(KeyEvent.KEYCODE_ENTER);
            status("Typed from remote.");
            return true;
        }
        // v1.5: never park remote text in the shared clipboard or
        // echo it on screen (could be a password typed on phone).
        status("Tap a text field on TV first, then send text.");
        return false;
    }
    /** Touchpad mouse: move cursor, click = tap at cursor (launcher). */
    private boolean remoteMouse(double dx, double dy, boolean click) {
        if (remoteCursor == null) return false;
        View root = remoteCursor.getParent() instanceof View
                ? (View) remoteCursor.getParent() : null;
        int w = root != null ? root.getWidth() : 1920;
        int h = root != null ? root.getHeight() : 1080;
        if (cursorX < 0) { cursorX = w / 2f; cursorY = h / 2f; }
        cursorX = Math.max(0, Math.min(w - dp(24), cursorX + (float) dx * dp(2)));
        cursorY = Math.max(0, Math.min(h - dp(26), cursorY + (float) dy * dp(2)));
        remoteCursor.setVisibility(View.VISIBLE);
        remoteCursor.setX(cursorX); remoteCursor.setY(cursorY);
        if (click && root != null) {
            long now = SystemClock.uptimeMillis();
            root.dispatchTouchEvent(MotionEvent.obtain(now, now,
                    MotionEvent.ACTION_DOWN, cursorX, cursorY, 0));
            root.dispatchTouchEvent(MotionEvent.obtain(now, now,
                    MotionEvent.ACTION_UP, cursorX, cursorY, 0));
            status("Remote click.");
        }
        return true;
    }

    private void status(String s) { statusLine.setText(s); }

    /** Real MP4 loop if present, else the animated canvas loop. */
    private void setWeatherLoop(String condition) {
        weatherBg.setCondition(condition);
        // v1.5: no media from shared /sdcard (any app could plant it).
        videoBg.stopPlayback();
        videoBg.setVisibility(View.GONE);
        status("Weather loop: " + condition + " (animated)");
    }

    private void loadWeatherCache() {
        android.content.SharedPreferences w = getSharedPreferences("weather", 0);
        if (!w.contains("temp")) return;
        tempText = w.getString("temp", tempText);
        condText = w.getString("cond", condText);
        weatherDetail = w.getString("detail", weatherDetail);
        weatherReal = true; // cached real values, refreshed on open
    }
    private void fetchWeather() {
        new Thread(() -> {
            try {
                String url = "https://api.open-meteo.com/v1/forecast?latitude=14.62&longitude=74.84"
                        + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&daily=sunrise,sunset&timezone=Asia%2FKolkata";
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(8000); c.setReadTimeout(8000);
                BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                StringBuilder sb = new StringBuilder(); String line;
                while ((line = r.readLine()) != null) { sb.append(line); if (sb.length() > 262144) throw new Exception("response too large"); }
                r.close();
                JSONObject cur = new JSONObject(sb.toString()).getJSONObject("current");
                int t = (int) Math.round(cur.getDouble("temperature_2m"));
                int code = cur.getInt("weather_code");
                int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                String cond = code == 0 ? (hour >= 19 || hour < 6 ? "night" : "clear")
                        : code <= 3 ? "cloudy" : code == 45 || code == 48 ? "fog"
                        : code >= 71 && code <= 77 ? "snow" : code >= 95 ? "storm" : "rain";
                runOnUiThread(() -> {
                    tempText = t + "°C";
                    try {
                        weatherDetail = "Feels " + Math.round(cur.getDouble("apparent_temperature"))
                                + "° · humidity " + cur.getInt("relative_humidity_2m")
                                + "% · wind " + Math.round(cur.getDouble("wind_speed_10m")) + " km/h";
                    } catch (Exception ignore) {}
                    condText = cond.substring(0, 1).toUpperCase(Locale.ENGLISH) + cond.substring(1);
                    weatherReal = true;
                    getSharedPreferences("weather", 0).edit()
                            .putString("temp", tempText).putString("cond", condText)
                            .putString("detail", weatherDetail)
                            .putLong("at", System.currentTimeMillis()).apply();
                    setWeatherLoop(cond);
                    updateGreeting();
                    if (onHome()) show("Home"); // Today weather becomes real
                });
            } catch (Exception e) {
                // Network failed: keep cached real values if we have
                // them; only a never-loaded state is labelled offline.
                runOnUiThread(() -> {
                    if (!weatherReal) {
                        condText = "Weather offline";
                        weatherDetail = "No network \u00B7 sample unavailable";
                    }
                    updateGreeting();
                    if (onHome()) show("Home");
                });
            }
        }).start();
    }

    /** Fire-and-forget call to the home server. The server checks the TV key
     *  and decides what is allowed; the TV itself holds no house secrets. */
    private void serverPost(String path, String json) {
        String base = store.serverUrl();
        if (!base.startsWith("https://")) return; // HTTPS only (v1.2)
        if (base.isEmpty()) return;
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(base + path).openConnection();
                c.setRequestMethod("POST");
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(6000); c.setReadTimeout(6000);
                c.setRequestProperty("Content-Type", "application/json");
                if (!store.tvKey().isEmpty())
                    c.setRequestProperty("Authorization", "Bearer " + store.tvKey());
                c.setDoOutput(true);
                OutputStream os = c.getOutputStream();
                os.write(json.getBytes(StandardCharsets.UTF_8));
                os.close();
                c.getResponseCode();
                c.disconnect();
            } catch (Exception ignore) { /* sample/offline: UI already responded */ }
        }).start();
    }

    @Override protected void onPause() {
        super.onPause();
        stopListening();
        if (videoBg != null && videoBg.isPlaying()) videoBg.pause();
    }
    @Override protected void onResume() {
        super.onResume();
        updateGreeting();
        if (videoBg != null && videoBg.getVisibility() == View.VISIBLE) videoBg.start();
    }
}
