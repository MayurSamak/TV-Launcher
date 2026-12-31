package com.mytvhome;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * Crisp vector icon pack for EVERY option (v1.8): bottom dock,
 * More/Settings/Jarvis/section buttons, tiles and app fallbacks.
 * Drawn paths (not unicode/font glyphs), so every TV shows the
 * same icons. Any option label is mapped to its icon kind here,
 * so no option is left text-only where an icon belongs.
 */
public class DockIconDrawable extends Drawable {
    private final String screen;
    private final int size;
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int alpha = 255;

    public DockIconDrawable(String screen, int sizePx, int color) {
        this.screen = kindFor(screen);
        this.size = Math.max(1, sizePx);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        fill.setStyle(Paint.Style.FILL);
        setColor(color);
        setBounds(0, 0, size, size);
    }

    /** Map any option label to an icon kind (v1.8 icon pack). */
    public static String kindFor(String label) {
        if (label == null) return "More";
        String l = label.toLowerCase(java.util.Locale.ENGLISH)
                .replaceAll("[^a-z ]", " ").trim();
        if (l.contains("jarvis") || l.contains("mic") || l.contains("speak")
                || l.contains("command") || l.contains("memory dikhao")
                || l.contains("ghar check")) return "Jarvis";
        if (l.contains("light") || l.contains("warm") || l.contains("room")
                || l.contains("bedroom") || l.contains("kitchen")
                || l.contains("backlight")) return "Lights";
        if (l.contains("music") || l.contains("spotify") || l.contains("song")
                || l.contains("play arijit")) return "Music";
        if (l.contains("cricket") || l.contains("score")) return "Cricket";
        if (l.contains("news") || l.contains("headline")) return "News";
        if (l.contains("approval") || l.contains("check")) return "Checks";
        if (l.contains("add")) return "Add";
        if (l.contains("media") || l.contains("youtube") || l.contains("netflix")
                || l.contains("watch") || l.contains("apps")
                || l.contains("open")) return "Media Wall";
        if (l.contains("setting") || l.contains("default launcher")) return "Settings";
        if (l.contains("theme")) return "Themes";
        if (l.contains("wallpaper")) return "Wallpaper";
        if (l.contains("remote") || l.contains("qr") || l.contains("pin")
                || l.contains("disconnect") || l.contains("phone")) return "Remote";
        if (l.contains("memory") || l.contains("delete") || l.contains("zoom")) return "Memory";
        if (l.contains("brief") || l.contains("day") || l.contains("calendar")) return "Brief";
        if (l.contains("check") || l.contains("approval") || l.contains("allow")
                || l.contains("done") || l.contains("save")) return "Checks";
        if (l.contains("build")) return "Build";
        if (l.contains("gesture") || l.contains("hand") || l.contains("palm")
                || l.contains("stop")) return "Gestures";
        if (l.contains("car")) return "Car";
        if (l.contains("energy") || l.contains("battery")) return "Energy";
        if (l.contains("security") || l.contains("lock") || l.contains("guest")
                || l.contains("unlock")) return "Security";
        if (l.contains("prayer")) return "Prayer";
        if (l.contains("try")) return "Try it";
        if (l.contains("account") || l.contains("live here")) return "Account";
        if (l.contains("input") || l.contains("hdmi") || l.contains("source")
                || l.contains("device")) return "Input";
        if (l.contains("monitor") || l.contains("display") || l.contains("tv")) return "Monitor";
        if (l.contains("weather")) return "Weather";
        if (l.contains("language")) return "Language";
        if (l.contains("add")) return "Add";
        if (l.contains("close") || l.equals("x")) return "Close";
        if (l.contains("back") || l.contains("home")) return "Home";
        if (l.contains("play") || l.contains("pause")) return "Play";
        if (l.contains("next")) return "Next";
        if (l.contains("cancel") || l.contains("remove")) return "Close";
        if (l.contains("refresh")) return "Next";
        if (l.contains("simulate")) return "Gestures";
        if (l.contains("simulate")) return "Gestures";
        switch (label.trim()) {
            case "Home": case "Jarvis": case "Lights": case "Media Wall":
            case "Music": case "Cricket": case "News": case "Settings":
            case "Guest": case "More":
                return label.trim();
            default: return "More";
        }
    }

    public void setColor(int color) {
        stroke.setColor(color);
        fill.setColor(color);
        invalidateSelf();
    }

    @Override public void draw(Canvas cv) {
        Rect b = getBounds();
        float cx = b.exactCenterX(), cy = b.exactCenterY();
        float u = Math.min(b.width(), b.height()) / 24f;
        stroke.setStrokeWidth(Math.max(1.8f, 2.3f * u)); // bold, clearly visible on TV
        stroke.setAlpha(alpha);
        fill.setAlpha(alpha);

        switch (screen) {
            case "Home": {
                Path p = new Path();
                p.moveTo(cx - 9 * u, cy + 1 * u);
                p.lineTo(cx, cy - 8 * u);
                p.lineTo(cx + 9 * u, cy + 1 * u);
                cv.drawPath(p, stroke);
                cv.drawRect(cx - 6.5f * u, cy, cx + 6.5f * u, cy + 9 * u, stroke);
                cv.drawCircle(cx, cy + 5 * u, 1.7f * u, fill);
                break;
            }
            case "Jarvis": { // atom / spark
                cv.drawCircle(cx, cy, 2.4f * u, fill);
                for (int i = 0; i < 3; i++) {
                    cv.save();
                    cv.rotate(i * 60f, cx, cy);
                    cv.drawOval(new RectF(cx - 10 * u, cy - 4 * u,
                            cx + 10 * u, cy + 4 * u), stroke);
                    cv.restore();
                }
                break;
            }
            case "Lights": { // bulb
                cv.drawCircle(cx, cy - 2 * u, 6.5f * u, stroke);
                cv.drawLine(cx - 3 * u, cy + 6 * u, cx + 3 * u, cy + 6 * u, stroke);
                cv.drawLine(cx - 2 * u, cy + 9.5f * u, cx + 2 * u, cy + 9.5f * u, stroke);
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI + i * Math.PI / 5d;
                    cv.drawLine(cx + (float) Math.cos(a) * 8.7f * u,
                            cy - 2 * u + (float) Math.sin(a) * 8.7f * u,
                            cx + (float) Math.cos(a) * 10.7f * u,
                            cy - 2 * u + (float) Math.sin(a) * 10.7f * u, stroke);
                }
                break;
            }
            case "Media Wall": { // play in frame
                cv.drawRoundRect(new RectF(cx - 10 * u, cy - 8 * u,
                        cx + 10 * u, cy + 8 * u), 2.5f * u, 2.5f * u, stroke);
                Path p = new Path();
                p.moveTo(cx - 3 * u, cy - 4.5f * u);
                p.lineTo(cx + 5 * u, cy);
                p.lineTo(cx - 3 * u, cy + 4.5f * u);
                p.close();
                cv.drawPath(p, fill);
                break;
            }
            case "Music": {
                cv.drawLine(cx + 5 * u, cy - 9 * u, cx + 5 * u, cy + 6 * u, stroke);
                cv.drawLine(cx - 5 * u, cy - 6 * u, cx - 5 * u, cy + 8 * u, stroke);
                Path p = new Path();
                p.moveTo(cx - 5 * u, cy - 6 * u);
                p.lineTo(cx + 5 * u, cy - 9 * u);
                p.lineTo(cx + 5 * u, cy - 4.5f * u);
                p.lineTo(cx - 5 * u, cy - 1.5f * u);
                p.close();
                cv.drawPath(p, fill);
                cv.drawOval(new RectF(cx - 10 * u, cy + 4.5f * u,
                        cx - 2 * u, cy + 10 * u), fill);
                cv.drawOval(new RectF(cx, cy + 2.5f * u,
                        cx + 8 * u, cy + 8 * u), fill);
                break;
            }
            case "Cricket": {
                cv.drawCircle(cx, cy, 9.5f * u, stroke);
                Path left = new Path();
                left.moveTo(cx - 4.5f * u, cy - 8 * u);
                left.quadTo(cx + 1 * u, cy, cx - 4.5f * u, cy + 8 * u);
                cv.drawPath(left, stroke);
                Path right = new Path();
                right.moveTo(cx + 4.5f * u, cy - 8 * u);
                right.quadTo(cx - 1 * u, cy, cx + 4.5f * u, cy + 8 * u);
                cv.drawPath(right, stroke);
                break;
            }
            case "News": {
                cv.drawRoundRect(new RectF(cx - 10 * u, cy - 8 * u,
                        cx + 7 * u, cy + 9 * u), 2 * u, 2 * u, stroke);
                cv.drawLine(cx - 6 * u, cy - 4 * u, cx + 3 * u, cy - 4 * u, stroke);
                cv.drawLine(cx - 6 * u, cy, cx + 3 * u, cy, stroke);
                cv.drawLine(cx - 6 * u, cy + 4 * u, cx, cy + 4 * u, stroke);
                Path fold = new Path();
                fold.moveTo(cx + 7 * u, cy - 5 * u);
                fold.lineTo(cx + 10.5f * u, cy - 2 * u);
                fold.lineTo(cx + 10.5f * u, cy + 9 * u);
                cv.drawPath(fold, stroke);
                break;
            }
            case "Settings": {
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4d * i;
                    cv.drawLine(cx + (float) Math.cos(a) * 6.8f * u,
                            cy + (float) Math.sin(a) * 6.8f * u,
                            cx + (float) Math.cos(a) * 10.3f * u,
                            cy + (float) Math.sin(a) * 10.3f * u, stroke);
                }
                cv.drawCircle(cx, cy, 6.8f * u, stroke);
                cv.drawCircle(cx, cy, 2.7f * u, stroke);
                break;
            }
            case "Guest": {
                cv.drawCircle(cx, cy - 4.5f * u, 4.2f * u, stroke);
                Path p = new Path();
                p.moveTo(cx - 8.5f * u, cy + 9.5f * u);
                p.quadTo(cx, cy + 1 * u, cx + 8.5f * u, cy + 9.5f * u);
                cv.drawPath(p, stroke);
                break;
            }
            case "Themes": { // palette
                cv.drawCircle(cx, cy, 9.5f * u, stroke);
                cv.drawCircle(cx - 4.5f * u, cy - 4 * u, 1.8f * u, fill);
                cv.drawCircle(cx + 1 * u, cy - 5.5f * u, 1.8f * u, fill);
                cv.drawCircle(cx + 5.5f * u, cy - 1 * u, 1.8f * u, fill);
                cv.drawCircle(cx + 3.5f * u, cy + 4.5f * u, 2.4f * u, stroke);
                break;
            }
            case "Wallpaper": { // image frame + mountain + sun
                cv.drawRoundRect(new RectF(cx - 10 * u, cy - 9 * u,
                        cx + 10 * u, cy + 9 * u), 2.5f * u, 2.5f * u, stroke);
                Path p = new Path();
                p.moveTo(cx - 10 * u, cy + 5 * u);
                p.lineTo(cx - 3.5f * u, cy - 1 * u);
                p.lineTo(cx + 1 * u, cy + 3.5f * u);
                p.lineTo(cx + 4.5f * u, cy);
                p.lineTo(cx + 10 * u, cy + 5 * u);
                cv.drawPath(p, stroke);
                cv.drawCircle(cx + 5 * u, cy - 4.5f * u, 1.8f * u, fill);
                break;
            }
            case "Remote": { // phone + signal
                cv.drawRoundRect(new RectF(cx - 5.5f * u, cy - 10 * u,
                        cx + 5.5f * u, cy + 10 * u), 2.5f * u, 2.5f * u, stroke);
                cv.drawCircle(cx, cy + 6.5f * u, 1.6f * u, fill);
                cv.drawLine(cx - 2.5f * u, cy - 6.5f * u, cx + 2.5f * u, cy - 6.5f * u, stroke);
                break;
            }
            case "Memory": { // database stack
                cv.drawOval(new RectF(cx - 8 * u, cy - 10 * u, cx + 8 * u, cy - 4 * u), stroke);
                cv.drawLine(cx - 8 * u, cy - 7 * u, cx - 8 * u, cy + 7 * u, stroke);
                cv.drawLine(cx + 8 * u, cy - 7 * u, cx + 8 * u, cy + 7 * u, stroke);
                cv.drawArc(new RectF(cx - 8 * u, cy - 3 * u, cx + 8 * u, cy + 3 * u), 0, 180, false, stroke);
                cv.drawArc(new RectF(cx - 8 * u, cy + 4 * u, cx + 8 * u, cy + 10 * u), 0, 180, false, stroke);
                break;
            }
            case "Brief": { // document + lines
                cv.drawRoundRect(new RectF(cx - 7.5f * u, cy - 10 * u,
                        cx + 7.5f * u, cy + 10 * u), 2 * u, 2 * u, stroke);
                cv.drawLine(cx - 4 * u, cy - 4.5f * u, cx + 4 * u, cy - 4.5f * u, stroke);
                cv.drawLine(cx - 4 * u, cy, cx + 4 * u, cy, stroke);
                cv.drawLine(cx - 4 * u, cy + 4.5f * u, cx + 1 * u, cy + 4.5f * u, stroke);
                break;
            }
            case "Checks": { // shield + tick
                Path p = new Path();
                p.moveTo(cx, cy - 10 * u);
                p.lineTo(cx + 8 * u, cy - 6.5f * u);
                p.lineTo(cx + 8 * u, cy + 1 * u);
                p.quadTo(cx + 8 * u, cy + 7.5f * u, cx, cy + 10.5f * u);
                p.quadTo(cx - 8 * u, cy + 7.5f * u, cx - 8 * u, cy + 1 * u);
                p.lineTo(cx - 8 * u, cy - 6.5f * u);
                p.close();
                cv.drawPath(p, stroke);
                Path t = new Path();
                t.moveTo(cx - 4 * u, cy);
                t.lineTo(cx - 1 * u, cy + 3.5f * u);
                t.lineTo(cx + 4.5f * u, cy - 3.5f * u);
                cv.drawPath(t, stroke);
                break;
            }
            case "Build": { // hammer
                cv.drawLine(cx - 2 * u, cy - 2 * u, cx + 7 * u, cy + 9 * u, stroke);
                Path p = new Path();
                p.moveTo(cx - 9 * u, cy - 5 * u);
                p.quadTo(cx - 2 * u, cy - 11 * u, cx + 5 * u, cy - 8 * u);
                p.lineTo(cx + 2 * u, cy - 2 * u);
                p.lineTo(cx - 5 * u, cy - 1 * u);
                p.close();
                cv.drawPath(p, stroke);
                break;
            }
            case "Gestures": { // hand: palm + fingers
                cv.drawRoundRect(new RectF(cx - 6.5f * u, cy - 1 * u,
                        cx + 6.5f * u, cy + 10 * u), 4 * u, 4 * u, stroke);
                for (int i = 0; i < 4; i++) {
                    float x = cx + (-5 + i * 3.4f) * u;
                    cv.drawLine(x, cy - 1 * u, x, cy - (8 - Math.abs(i - 1.5f)) * u, stroke);
                }
                break;
            }
            case "Car": {
                Path p = new Path();
                p.moveTo(cx - 10 * u, cy + 4 * u);
                p.lineTo(cx - 6 * u, cy - 3 * u);
                p.lineTo(cx + 4 * u, cy - 3 * u);
                p.lineTo(cx + 9 * u, cy + 4 * u);
                cv.drawPath(p, stroke);
                cv.drawLine(cx - 10 * u, cy + 4 * u, cx + 10 * u, cy + 4 * u, stroke);
                cv.drawCircle(cx - 5.5f * u, cy + 6.5f * u, 2.4f * u, stroke);
                cv.drawCircle(cx + 5.5f * u, cy + 6.5f * u, 2.4f * u, stroke);
                break;
            }
            case "Energy": { // bolt
                Path p = new Path();
                p.moveTo(cx + 2.5f * u, cy - 10.5f * u);
                p.lineTo(cx - 5 * u, cy + 1.5f * u);
                p.lineTo(cx, cy + 1.5f * u);
                p.lineTo(cx - 2.5f * u, cy + 10.5f * u);
                p.lineTo(cx + 5 * u, cy - 1.5f * u);
                p.lineTo(cx, cy - 1.5f * u);
                p.close();
                cv.drawPath(p, fill);
                break;
            }
            case "Security": { // padlock
                cv.drawRoundRect(new RectF(cx - 7.5f * u, cy - 1 * u,
                        cx + 7.5f * u, cy + 10 * u), 2.5f * u, 2.5f * u, stroke);
                cv.drawArc(new RectF(cx - 4.5f * u, cy - 10 * u,
                        cx + 4.5f * u, cy + 2 * u), 180, 180, false, stroke);
                cv.drawCircle(cx, cy + 4.5f * u, 2 * u, fill);
                break;
            }
            case "Prayer": { // crescent + star
                Path p = new Path();
                p.addArc(new RectF(cx - 9 * u, cy - 9 * u, cx + 7 * u, cy + 9 * u), 60, 240);
                cv.drawPath(p, stroke);
                cv.drawCircle(cx + 6.5f * u, cy - 6 * u, 1.9f * u, fill);
                break;
            }
            case "Try it": { // spark
                Path p = new Path();
                p.moveTo(cx, cy - 10.5f * u);
                p.lineTo(cx + 2.5f * u, cy - 2.5f * u);
                p.lineTo(cx + 10.5f * u, cy);
                p.lineTo(cx + 2.5f * u, cy + 2.5f * u);
                p.lineTo(cx, cy + 10.5f * u);
                p.lineTo(cx - 2.5f * u, cy + 2.5f * u);
                p.lineTo(cx - 10.5f * u, cy);
                p.lineTo(cx - 2.5f * u, cy - 2.5f * u);
                p.close();
                cv.drawPath(p, fill);
                break;
            }
            case "Account": {
                cv.drawCircle(cx, cy - 4.5f * u, 4.2f * u, stroke);
                Path p = new Path();
                p.moveTo(cx - 8.5f * u, cy + 9.5f * u);
                p.quadTo(cx, cy + 1 * u, cx + 8.5f * u, cy + 9.5f * u);
                cv.drawPath(p, stroke);
                break;
            }
            case "Input": { // arrow into bracket
                Path p = new Path();
                p.moveTo(cx + 2 * u, cy - 10 * u);
                p.lineTo(cx + 10 * u, cy - 10 * u);
                p.lineTo(cx + 10 * u, cy + 10 * u);
                p.lineTo(cx + 2 * u, cy + 10 * u);
                cv.drawPath(p, stroke);
                cv.drawLine(cx - 10 * u, cy, cx + 5 * u, cy, stroke);
                Path h = new Path();
                h.moveTo(cx, cy - 5 * u); h.lineTo(cx + 5 * u, cy);
                h.lineTo(cx, cy + 5 * u);
                cv.drawPath(h, stroke);
                break;
            }
            case "Monitor": {
                cv.drawRoundRect(new RectF(cx - 10.5f * u, cy - 8.5f * u,
                        cx + 10.5f * u, cy + 5 * u), 2.5f * u, 2.5f * u, stroke);
                cv.drawLine(cx, cy + 5 * u, cx, cy + 8.5f * u, stroke);
                cv.drawLine(cx - 5.5f * u, cy + 10 * u, cx + 5.5f * u, cy + 10 * u, stroke);
                break;
            }
            case "Weather": { // sun
                cv.drawCircle(cx, cy, 5 * u, stroke);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    cv.drawLine(cx + (float) Math.cos(a) * 7.8f * u,
                            cy + (float) Math.sin(a) * 7.8f * u,
                            cx + (float) Math.cos(a) * 10.3f * u,
                            cy + (float) Math.sin(a) * 10.3f * u, stroke);
                }
                break;
            }
            case "Language": { // globe
                cv.drawCircle(cx, cy, 9.5f * u, stroke);
                cv.drawOval(new RectF(cx - 4.5f * u, cy - 9.5f * u,
                        cx + 4.5f * u, cy + 9.5f * u), stroke);
                cv.drawLine(cx - 9.5f * u, cy, cx + 9.5f * u, cy, stroke);
                break;
            }
            case "Add": {
                cv.drawLine(cx - 8 * u, cy, cx + 8 * u, cy, stroke);
                cv.drawLine(cx, cy - 8 * u, cx, cy + 8 * u, stroke);
                break;
            }
            case "Close": {
                cv.drawLine(cx - 7 * u, cy - 7 * u, cx + 7 * u, cy + 7 * u, stroke);
                cv.drawLine(cx + 7 * u, cy - 7 * u, cx - 7 * u, cy + 7 * u, stroke);
                break;
            }
            case "Play": {
                Path p = new Path();
                p.moveTo(cx - 5 * u, cy - 8.5f * u);
                p.lineTo(cx + 8 * u, cy);
                p.lineTo(cx - 5 * u, cy + 8.5f * u);
                p.close();
                cv.drawPath(p, fill);
                break;
            }
            case "Next": {
                Path p = new Path();
                p.moveTo(cx - 8 * u, cy - 8 * u);
                p.lineTo(cx + 3 * u, cy);
                p.lineTo(cx - 8 * u, cy + 8 * u);
                p.close();
                cv.drawPath(p, fill);
                cv.drawLine(cx + 7 * u, cy - 8 * u, cx + 7 * u, cy + 8 * u, stroke);
                break;
            }
            default: { // More: three clear dots
                cv.drawCircle(cx - 7 * u, cy, 2.1f * u, fill);
                cv.drawCircle(cx, cy, 2.1f * u, fill);
                cv.drawCircle(cx + 7 * u, cy, 2.1f * u, fill);
                break;
            }
        }
    }

    @Override public void setAlpha(int alpha) {
        this.alpha = Math.max(0, Math.min(255, alpha));
        invalidateSelf();
    }

    @Override public void setColorFilter(ColorFilter colorFilter) {
        stroke.setColorFilter(colorFilter);
        fill.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    @Override public int getIntrinsicWidth() { return size; }
    @Override public int getIntrinsicHeight() { return size; }
}
