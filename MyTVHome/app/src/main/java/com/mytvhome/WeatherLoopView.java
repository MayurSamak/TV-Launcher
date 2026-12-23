package com.mytvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;

import java.util.Random;

/** Animated weather background loop (placeholder until real MP4 loops are
 *  dropped in /sdcard/MyTVHome/weather/<condition>.mp4 — see README).
 *  Conditions: clear, cloudy, rain, storm, snow, fog, night. */
public class WeatherLoopView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random(42);
    private final float[] px = new float[140], py = new float[140], ps = new float[140];
    private String condition = "night";
    private long last;

    public WeatherLoopView(Context c) {
        super(c);
        for (int i = 0; i < px.length; i++) {
            px[i] = rnd.nextFloat(); py[i] = rnd.nextFloat(); ps[i] = 0.4f + rnd.nextFloat();
        }
    }

    public void setCondition(String c) { condition = c == null ? "clear" : c; invalidate(); }
    public String getCondition() { return condition; }

    private int[] sky() {
        switch (condition) {
            case "rain": case "storm": return new int[]{0xFF16202E, 0xFF2C3E50};
            case "snow": return new int[]{0xFF5B7186, 0xFFB9C9D6};
            case "fog":  return new int[]{0xFF4A5560, 0xFF8A97A3};
            case "cloudy": return new int[]{0xFF2E4A62, 0xFF6E93B0};
            case "night": return new int[]{0xFF050914, 0xFF14213D};
            default: return new int[]{0xFF1B4F72, 0xFFF39C4A}; // clear dawn
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        long now = System.currentTimeMillis();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        int[] s = sky();
        paint.setShader(new LinearGradient(0, 0, 0, h, s[0], s[1], Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        boolean rain = condition.equals("rain") || condition.equals("storm");
        boolean snow = condition.equals("snow");
        boolean stars = condition.equals("night") || condition.equals("clear");
        for (int i = 0; i < px.length; i++) {
            if (rain) { py[i] += dt * 0.9f * ps[i]; px[i] += dt * 0.12f; }
            else if (snow) { py[i] += dt * 0.08f * ps[i]; px[i] += (float) Math.sin(now / 900.0 + i) * dt * 0.02f; }
            else { px[i] += dt * 0.008f * ps[i]; }
            if (py[i] > 1f) { py[i] = 0f; px[i] = rnd.nextFloat(); }
            if (px[i] > 1f) px[i] = 0f;
            float x = px[i] * w, y = py[i] * h;
            if (rain) {
                paint.setColor(0xAAAFD8F2); paint.setStrokeWidth(2f);
                canvas.drawLine(x, y, x - 6, y + 26 * ps[i], paint);
            } else if (snow) {
                paint.setColor(0xE6FFFFFF);
                canvas.drawCircle(x, y, 2f + 3f * ps[i], paint);
            } else if (stars) {
                paint.setColor(0xCCFFFFFF);
                canvas.drawCircle(x, y * 0.7f, 1.6f * ps[i], paint);
            } else { // cloud puffs
                paint.setColor(0x33FFFFFF);
                canvas.drawCircle(x, y * 0.45f, 60f * ps[i], paint);
            }
        }
        if (condition.equals("fog")) {
            paint.setColor(0x55FFFFFF);
            for (int i = 0; i < 5; i++) {
                float y = h * (0.35f + i * 0.14f) + (float) Math.sin(now / 2400.0 + i) * 12f;
                canvas.drawRect(0, y, w, y + h * 0.07f, paint);
            }
        }
        if (condition.equals("storm") && (now / 2600) % 3 == 0 && now % 2600 < 130) {
            canvas.drawColor(0x66FFFFFF); // lightning flash
        }
        postInvalidateDelayed(100); // 10fps is plenty, saves low-end GPU
    }
}
