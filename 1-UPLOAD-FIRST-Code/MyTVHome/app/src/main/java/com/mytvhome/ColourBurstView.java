package com.mytvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

/** Opening colour-burst: rays of colour thrown to the corners, then fades.
 *  Designed so Hue-style edge lighting has something to follow. Skippable. */
public class ColourBurstView extends View {
    private static final int[] COLOURS = {
            0xFF00E5FF, 0xFF7C4DFF, 0xFFFF4081, 0xFFFF9100, 0xFF00E676, 0xFF2979FF
    };
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final long start = System.currentTimeMillis();
    private boolean done;

    public ColourBurstView(Context c) { super(c); setClickable(true); }

    @Override protected void onDraw(Canvas canvas) {
        float t = (System.currentTimeMillis() - start) / 1800f;
        if (t >= 1f) { done = true; setVisibility(GONE); return; }
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float maxR = (float) Math.hypot(cx, cy);
        canvas.drawColor(Color.argb((int) (255 * (1f - t)), 4, 6, 18));
        for (int i = 0; i < COLOURS.length; i++) {
            double a = (Math.PI * 2 * i / COLOURS.length) + t * 0.9;
            float r = maxR * t;
            paint.setColor(COLOURS[i]);
            paint.setAlpha((int) (230 * (1f - t)));
            canvas.drawCircle(cx + (float) Math.cos(a) * r,
                    cy + (float) Math.sin(a) * r, maxR * 0.34f * (0.4f + t), paint);
        }
        paint.setColor(Color.WHITE);
        paint.setAlpha((int) (255 * Math.max(0f, 1f - t * 1.6f)));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(getHeight() * 0.07f);
        canvas.drawText("My TV Home", cx, cy, paint);
        postInvalidateOnAnimation();
    }

    public boolean isDone() { return done; }
    public void skip() { done = true; setVisibility(GONE); }
}
