package com.mytvhome;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Jarvis orb: default blue always, themes never recolour it. */
public class OrbView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float phase;
    private boolean listening;
    private float level;
    private int orbColor = 0xFF5FD4FF, orbDeep = 0xFF0B6FA8;
    public void setThemeColors(int core, int deep) {
        // Fixed Jarvis blue: ignore theme colours on purpose.
        orbColor = 0xFF5FD4FF; orbDeep = 0xFF0B6FA8; invalidate();
    } // 0..1 mic level while listening

    /** Jarvis is listening: orb pulses brighter/faster and grows with voice. */
    public void setListening(boolean on) {
        listening = on;
        if (!on) level = 0f;
        invalidate();
    }
    public boolean isListening() { return listening; }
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
        ValueAnimator a = ValueAnimator.ofFloat(0f, 360f);
        a.setDuration(14000);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setInterpolator(new LinearInterpolator());
        a.addUpdateListener(v -> { phase = (Float) v.getAnimatedValue(); invalidate(); });
        a.start();
    }

    @Override protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(cx, cy);
        float pulse = listening
                ? 1f + 0.10f * (float) Math.sin(System.currentTimeMillis() / 140.0)
                        + 0.22f * level
                : 1f;
        // outer glow
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(cx, cy, r,
                new int[]{(orbColor & 0x00FFFFFF) | 0x66000000, (orbColor & 0x00FFFFFF) | 0x22000000, 0x00000000},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, paint);
        paint.setShader(null);
        // rings
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(r * 0.03f);
        paint.setColor((orbColor & 0x00FFFFFF) | 0x88000000);
        canvas.drawArc(cx - r * 0.92f, cy - r * 0.92f, cx + r * 0.92f, cy + r * 0.92f,
                phase, 110, false, paint);
        paint.setColor((orbColor & 0x00FFFFFF) | 0x55000000);
        canvas.drawArc(cx - r * 0.78f, cy - r * 0.78f, cx + r * 0.78f, cy + r * 0.78f,
                -phase * 1.4f, 150, false, paint);
        // core sphere
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(cx - r * 0.18f, cy - r * 0.2f, r * 0.62f,
                new int[]{0xFFE8FBFF, orbColor, orbDeep},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r * 0.58f * pulse, paint);
        paint.setShader(null);
        // network dots
        paint.setColor(0xCCFFFFFF);
        for (int i = 0; i < 7; i++) {
            double ang = Math.toRadians(phase + i * 51.4);
            float dx = cx + (float) Math.cos(ang) * r * 0.34f;
            float dy = cy + (float) Math.sin(ang) * r * 0.3f;
            canvas.drawCircle(dx, dy, r * 0.035f, paint);
        }
        if (listening) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(r * 0.045f);
            paint.setColor(0xFF7CFFB2);
            canvas.drawCircle(cx, cy, r * (0.82f + 0.10f * level), paint);
        } else if (isFocused()) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(r * 0.035f);
            paint.setColor(0xFFFFFFFF);
            canvas.drawCircle(cx, cy, r * 0.97f, paint);
        }
    }
}
