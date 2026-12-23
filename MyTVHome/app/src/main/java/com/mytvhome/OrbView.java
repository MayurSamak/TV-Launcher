package com.mytvhome;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Jarvis orb — MAYUR's exact uploaded atom photo
 * (assets/jarvis_orb.png, 2026-12-21), drawn as-is.
 * Animation: gentle breathing scale + slow sway; while listening it
 * pulses faster/brighter and grows with mic level; while sleeping it
 * dims and slows. Fixed Jarvis blue in every theme, NO border/frame.
 */
public class OrbView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float phase;            // 0..360, master animation clock
    private boolean listening;
    private boolean sleeping;
    private float level;            // 0..1 mic level while listening
    private int orbColor = 0xFF5FD4FF, orbDeep = 0xFF0B6FA8;
    private Bitmap orbBitmap;

    public void setThemeColors(int core, int deep) {
        // Fixed Jarvis blue: ignore theme colours on purpose.
        orbColor = 0xFF5FD4FF; orbDeep = 0xFF0B6FA8; invalidate();
    }

    /** Jarvis is listening: orb pulses brighter/faster, grows with voice. */
    public void setListening(boolean on) {
        listening = on;
        if (on) sleeping = false;
        if (!on) level = 0f;
        invalidate();
    }
    public boolean isListening() { return listening; }

    /** Assistant asleep (say "Jarvis" / hold OK / website Wake):
     *  orb dims to a slow, faint breathing glow. */
    public void setSleeping(boolean on) {
        sleeping = on;
        if (on) { listening = false; level = 0f; }
        invalidate();
    }
    public boolean isSleeping() { return sleeping; }

    /** RMS level from SpeechRecognizer, roughly -2..10 dB. */
    public void setLevel(float rmsDb) {
        level = Math.max(0f, Math.min(1f, (rmsDb + 2f) / 12f));
        invalidate();
    }

    // Compatibility with existing MainActivity (repo) which calls these:
    private boolean rain;
    private int hour = -1;
    public void setActive(boolean on) { setListening(on); }
    public void setRain(boolean on) { rain = on; invalidate(); }
    public void setHour(int h) { hour = h; invalidate(); }
    public boolean isRain() { return rain; }
    public int getHour() { return hour; }

    public OrbView(Context c) {
        super(c);
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2; // orb is ~150dp: half-size decode is plenty
            orbBitmap = BitmapFactory.decodeStream(
                    c.getAssets().open("jarvis_orb.png"), null, o);
        } catch (Exception e) {
            orbBitmap = null; // fall back to drawn atom below
        }
        // PERF (2026-12-23): was a 60fps animator forever. Now a
        // ~20fps tick (10fps while sleeping/off), paused when the
        // view is not on screen. Same gentle breathing look.
        post(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            phase = (phase + (sleeping ? 0.4f : listening ? 2.4f : 1.1f)) % 360f;
            if (getVisibility() == VISIBLE && isShown()) invalidate();
            postDelayed(this, sleeping ? 100 : 50);
        }
    };
    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick); super.onDetachedFromWindow();
    }
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow(); removeCallbacks(tick); post(tick);
    }
    // Orbit tilts (degrees) + ellipse squash, matching the reference:
    // one near-horizontal ring, one steep ring, one diagonal ring.
    private static final float[][] ORBITS = {
            {-18f, 0.34f, 1.00f},
            { 68f, 0.30f, 0.96f},
            {118f, 0.38f, 0.92f},
    };

    @Override protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(cx, cy);
        long now = System.currentTimeMillis();
        float speed = sleeping ? 0.25f : listening ? 2.2f : 1f;
        float t = phase * speed;
        float breathe = 1f + 0.05f * (float) Math.sin(now / (sleeping ? 1600.0 : 700.0));
        float pulse = (listening
                ? 1f + 0.10f * (float) Math.sin(now / 140.0) + 0.22f * level
                : breathe);
        int dim = sleeping ? 215 : 255; // OFF but orb icon clearly visible // OFF, but orb icon stays clearly visible

        if (orbBitmap != null) {
            // Exact uploaded photo, animated: breathing scale, slow
            // sway, listening pulse grows with voice, sleep dims.
            float scale = sleeping ? 0.96f + 0.02f * (float) Math.sin(now / 1600.0)
                    : listening ? 1.02f + 0.05f * (float) Math.sin(now / 140.0) + 0.10f * level
                    : 1f + 0.035f * (float) Math.sin(now / 700.0);
            float sway = (float) Math.sin(now / (sleeping ? 3200.0 : listening ? 500.0 : 1800.0))
                    * (listening ? 7f : 4f);
            // soft blue glow behind the photo, pulsing with it
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new RadialGradient(cx, cy, r,
                    new int[]{withAlpha(0xFF7FD8FF, (int) (dim * (listening ? 0.55f : 0.38f))),
                            withAlpha(0xFF3FA9E0, (int) (dim * 0.16f)),
                            0x00000000},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r, paint);
            paint.setShader(null);
            float half = r * scale;
            RectF dst = new RectF(cx - half, cy - half, cx + half, cy + half);
            paint.setAlpha(dim);
            canvas.save();
            canvas.rotate(sway, cx, cy);
            canvas.drawBitmap(orbBitmap, null, dst, paint);
            canvas.restore();
            paint.setAlpha(255);
            if (listening) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(r * 0.035f);
                paint.setColor(0xCC7CFFB2);
                canvas.drawCircle(cx, cy, r * (0.86f + 0.08f * level), paint);
            } else if (isFocused()) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(r * 0.025f);
                paint.setColor(0xB3FFFFFF);
                canvas.drawCircle(cx, cy, r * 0.98f, paint);
            }
            return;
        }

        // ---- particle field: sparse dots twinkling around the atom ----
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        for (int i = 0; i < 42; i++) {
            double ang = i * 2.39996; // golden-angle spread
            float dist = r * (0.35f + 0.62f * ((i * 37 % 100) / 100f));
            float px = cx + (float) Math.cos(ang + t * 0.002) * dist;
            float py = cy + (float) Math.sin(ang + t * 0.002) * dist * 0.92f;
            float tw = 0.35f + 0.65f * (float) Math.abs(
                    Math.sin(now / 900.0 + i * 1.7));
            paint.setColor(withAlpha(0xFF9FE8FF, (int) (dim * 0.55f * tw)));
            canvas.drawCircle(px, py, r * (0.008f + 0.014f * tw), paint);
        }

        // ---- soft glow halo (reference: pale blue cloud) ----
        paint.setShader(new RadialGradient(cx, cy, r,
                new int[]{withAlpha(0xFF7FD8FF, (int) (dim * 0.50f)),
                        withAlpha(0xFF3FA9E0, (int) (dim * 0.20f)),
                        0x00000000},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, paint);
        paint.setShader(null);

        // ---- orbit rings + travelling electrons ----
        paint.setStyle(Paint.Style.STROKE);
        for (int o = 0; o < ORBITS.length; o++) {
            float tilt = ORBITS[o][0], squash = ORBITS[o][1], size = ORBITS[o][2];
            float rx = r * 0.94f * size, ry = rx * squash;
            canvas.save();
            canvas.rotate(tilt, cx, cy);
            paint.setStrokeWidth(Math.max(1f, r * 0.012f));
            paint.setColor(withAlpha(0xFF8FE3FF,
                    (int) (dim * (listening ? 0.95f : 0.75f))));
            canvas.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, paint);
            // electrons on this orbit (2 per ring, opposite phases)
            paint.setStyle(Paint.Style.FILL);
            for (int e = 0; e < 2; e++) {
                double a = Math.toRadians(t * (1.6 + o * 0.45) + o * 70 + e * 180);
                float ex = cx + (float) Math.cos(a) * rx;
                float ey = cy + (float) Math.sin(a) * ry;
                paint.setColor(withAlpha(0xFFE8FBFF, dim));
                canvas.drawCircle(ex, ey, r * (listening ? 0.030f : 0.024f), paint);
                paint.setColor(withAlpha(0xFF5FD4FF, (int) (dim * 0.45f)));
                canvas.drawCircle(ex, ey, r * 0.05f, paint);
            }
            paint.setStyle(Paint.Style.STROKE);
            canvas.restore();
        }

        // ---- bright core (white-hot centre -> cyan -> deep blue) ----
        paint.setStyle(Paint.Style.FILL);
        float coreR = r * 0.30f * pulse;
        paint.setShader(new RadialGradient(cx - coreR * 0.25f, cy - coreR * 0.3f,
                coreR * 1.15f,
                new int[]{withAlpha(0xFFFFFFFF, dim),
                        withAlpha(0xFFBFF1FF, dim),
                        withAlpha(orbColor, dim),
                        withAlpha(orbDeep, (int) (dim * 0.85f))},
                new float[]{0f, 0.35f, 0.7f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, coreR, paint);
        paint.setShader(null);
        // small bright nucleus dot, offset like the reference
        paint.setColor(withAlpha(0xFFFFFFFF, dim));
        canvas.drawCircle(cx - coreR * 0.35f, cy - coreR * 0.1f,
                coreR * 0.28f, paint);

        if (listening) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(r * 0.035f);
            paint.setColor(0xCC7CFFB2);
            canvas.drawCircle(cx, cy, r * (0.86f + 0.08f * level), paint);
        } else if (isFocused()) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(r * 0.025f);
            paint.setColor(0xB3FFFFFF);
            canvas.drawCircle(cx, cy, r * 0.98f, paint);
        }
    }

    private static int withAlpha(int argb, int a) {
        return (argb & 0x00FFFFFF) | (Math.max(0, Math.min(255, a)) << 24);
    }
}
