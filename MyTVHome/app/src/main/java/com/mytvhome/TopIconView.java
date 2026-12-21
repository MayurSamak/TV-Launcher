package com.mytvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Production-grade top-right icons, drawn as crisp vector strokes
 *  (no font glyphs, so Monitor/Input/Wallpaper/Settings all share
 *  one stroke weight, size and optical centre). White icon on dark glass
 *  circle in every theme; focus = white ring. */
public class TopIconView extends View {
    public static final int MONITOR = 0, INPUT = 1, WALLPAPER = 2, SETTINGS = 3;
    private final int type;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint icon = new Paint(Paint.ANTI_ALIAS_FLAG);

    public TopIconView(Context c, int type) {
        super(c);
        this.type = type;
        setFocusable(true);
        setClickable(true);
        setElevation(6f);
        icon.setStyle(Paint.Style.STROKE);
        icon.setStrokeCap(Paint.Cap.ROUND);
        icon.setStrokeJoin(Paint.Join.ROUND);
        icon.setColor(Color.WHITE); // white icon
    }

    @Override protected void onFocusChanged(boolean focused, int dir,
                                            android.graphics.Rect prev) {
        super.onFocusChanged(focused, dir, prev);
        invalidate();
    }

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f, r = Math.min(w, h) / 2f - 2f;
        // soft drop shadow
        fill.setColor(0x40000000);
        cv.drawCircle(cx, cy + r * 0.06f, r, fill);
        // dark glass disc so the icon itself is white (no theme at top)
        fill.setColor(isFocused() ? 0xE61A1E26 : 0xCC11141A);
        cv.drawCircle(cx, cy, r, fill);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1.5f, r * 0.045f));
        stroke.setColor(isFocused() ? Color.WHITE : 0x59FFFFFF);
        cv.drawCircle(cx, cy, r - stroke.getStrokeWidth() / 2f, stroke);
        if (isFocused()) { // second hairline ring, production focus
            stroke.setStrokeWidth(Math.max(1f, r * 0.03f));
            stroke.setColor(0x66FFFFFF);
            cv.drawCircle(cx, cy, r - r * 0.10f, stroke);
        }
        float u = r / 26f; // design unit: icon box ~26dp in 52dp circle
        icon.setStrokeWidth(2.2f * u);
        switch (type) {
            case MONITOR: {
                RectF s = new RectF(cx - 11 * u, cy - 8 * u, cx + 11 * u, cy + 6 * u);
                cv.drawRoundRect(s, 2.5f * u, 2.5f * u, icon);
                cv.drawLine(cx, cy + 6 * u, cx, cy + 10 * u, icon);
                cv.drawLine(cx - 6 * u, cy + 11 * u, cx + 6 * u, cy + 11 * u, icon);
                break;
            }
            case INPUT: { // arrow entering an open bracket (source)
                Path p = new Path();
                p.moveTo(cx + 2 * u, cy - 10 * u);
                p.lineTo(cx + 11 * u, cy - 10 * u);
                p.lineTo(cx + 11 * u, cy + 10 * u);
                p.lineTo(cx + 2 * u, cy + 10 * u);
                cv.drawPath(p, icon);
                cv.drawLine(cx - 11 * u, cy, cx + 5 * u, cy, icon);
                Path head = new Path();
                head.moveTo(cx - 1 * u, cy - 5 * u);
                head.lineTo(cx + 5 * u, cy);
                head.lineTo(cx - 1 * u, cy + 5 * u);
                cv.drawPath(head, icon);
                break;
            }
            case WALLPAPER: { // image: frame + mountain + sun
                RectF s = new RectF(cx - 11 * u, cy - 9 * u, cx + 11 * u, cy + 9 * u);
                cv.drawRoundRect(s, 2.5f * u, 2.5f * u, icon);
                Path m = new Path();
                m.moveTo(cx - 11 * u, cy + 6 * u);
                m.lineTo(cx - 4 * u, cy - 1 * u);
                m.lineTo(cx + 1 * u, cy + 4 * u);
                m.lineTo(cx + 5 * u, cy);
                m.lineTo(cx + 11 * u, cy + 6 * u);
                cv.drawPath(m, icon);
                Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
                dot.setColor(Color.WHITE);
                cv.drawCircle(cx + 5.5f * u, cy - 4.5f * u, 1.8f * u, dot);
                break;
            }
            default: { // SETTINGS gear: 8 teeth + hub
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    float x1 = cx + (float) Math.cos(a) * 7.5f * u;
                    float y1 = cy + (float) Math.sin(a) * 7.5f * u;
                    float x2 = cx + (float) Math.cos(a) * 11f * u;
                    float y2 = cy + (float) Math.sin(a) * 11f * u;
                    cv.drawLine(x1, y1, x2, y2, icon);
                }
                cv.drawCircle(cx, cy, 7.5f * u, icon);
                cv.drawCircle(cx, cy, 3f * u, icon);
                break;
            }
        }
    }
}
