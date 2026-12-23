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
 * Crisp vector icons for the combined Home/Jarvis dock.
 * Drawn paths (not unicode/font glyphs), so every TV shows the
 * same Home/Jarvis/Lights/Media/Music/Cricket/News/Settings icons.
 */
public class DockIconDrawable extends Drawable {
    private final String screen;
    private final int size;
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int alpha = 255;

    public DockIconDrawable(String screen, int sizePx, int color) {
        this.screen = screen == null ? "" : screen;
        this.size = Math.max(1, sizePx);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        fill.setStyle(Paint.Style.FILL);
        setColor(color);
        setBounds(0, 0, size, size);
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
