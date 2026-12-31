package com.mytvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Production-grade top-right icons, drawn as crisp vector strokes
 *  (no font glyphs, so Monitor/Input/Wallpaper/Theme/Settings all
 *  share one stroke weight, size and optical centre). White icon on
 *  dark glass circle in every theme; focus = white ring. */
public class TopIconView extends View {
    public static final int MONITOR = 0, INPUT = 1, WALLPAPER = 2,
            SETTINGS = 3, THEME = 4;
    private final int type;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint icon = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int grade1 = 0xFFF58C9D, grade2 = 0xFFF26060,
            grade3 = 0xFFF78E3B, gradeInk = 0xFF2A0E14;
    /** Applied theme gradient for the focused disc (v1.8). */
    public void setThemeGradient(int g1, int g2, int g3, int ink) {
        grade1 = g1; grade2 = g2; grade3 = g3; gradeInk = ink;
        invalidate();
    }

    public TopIconView(Context c, int type) {
        super(c);
        this.type = type;
        setFocusable(true);
        setClickable(true);
        setElevation(0f); // shadow drawn in onDraw, no elevation pass
        icon.setStyle(Paint.Style.STROKE);
        icon.setStrokeCap(Paint.Cap.ROUND);
        icon.setStrokeJoin(Paint.Join.ROUND);
        icon.setColor(Color.WHITE); // white icon
    }

    /** Always square, so all 5 circles are the same size and the
     *  glyph centre is the circle centre (MAYUR 2026-12-23). */
    @Override protected void onMeasure(int wSpec, int hSpec) {
        int s = Math.min(MeasureSpec.getSize(wSpec),
                MeasureSpec.getSize(hSpec));
        setMeasuredDimension(s, s);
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
        if (isFocused()) {
            // Soft glow around the disc, tinted by theme grade2.
            int glow = (grade2 & 0x00FFFFFF) | 0x38000000;
            fill.setShader(new android.graphics.RadialGradient(cx, cy, r * 1.35f,
                    new int[]{0x00000000, glow, 0x00000000},
                    new float[]{0.72f, 0.88f, 1f},
                    android.graphics.Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, r * 1.35f, fill);
            fill.setShader(null);
        }
        // soft drop shadow
        fill.setColor(0x40000000);
        cv.drawCircle(cx, cy + r * 0.06f, r, fill);
        // v1.8: focused = APPLIED THEME gradient disc (exact
        // circle shape), unfocused dark glass.
        if (isFocused()) {
            fill.setShader(new android.graphics.LinearGradient(
                    cx - r, cy, cx + r, cy,
                    new int[]{grade1, grade2, grade3}, null,
                    android.graphics.Shader.TileMode.CLAMP));
        } else fill.setColor(0x9911141A);
        cv.drawCircle(cx, cy, r, fill);
        fill.setShader(null);
        stroke.setStyle(Paint.Style.STROKE);
        // selected = clean white ring around the dark disc
        stroke.setStrokeWidth(isFocused() ? Math.max(2.5f, r * 0.07f)
                : Math.max(1.5f, r * 0.045f));
        stroke.setColor(isFocused() ? Color.WHITE : 0x59FFFFFF);
        cv.drawCircle(cx, cy, r - stroke.getStrokeWidth() / 2f, stroke);
        // One shared optical box for all 5 glyphs (MAYUR 2026-12-23):
        // every icon spans cx-11u..cx+11u and cy-11u..cy+11u, so all
        // five are the same size and perfectly centred in the circle.
        float u = r / 21f;
        icon.setStrokeWidth(2.7f * u); // bold glyph, clearly visible
        icon.setColor(isFocused() ? gradeInk : Color.WHITE);
        switch (type) {
            case MONITOR: { // screen + stand, bounds -11u..+11u both axes
                RectF s = new RectF(cx - 11 * u, cy - 11 * u, cx + 11 * u, cy + 4 * u);
                cv.drawRoundRect(s, 2.5f * u, 2.5f * u, icon);
                cv.drawLine(cx, cy + 4 * u, cx, cy + 8 * u, icon);
                cv.drawLine(cx - 6 * u, cy + 10.5f * u, cx + 6 * u, cy + 10.5f * u, icon);
                break;
            }
            case INPUT: { // arrow entering an open bracket (source)
                Path p = new Path();
                p.moveTo(cx + 2 * u, cy - 11 * u);
                p.lineTo(cx + 11 * u, cy - 11 * u);
                p.lineTo(cx + 11 * u, cy + 11 * u);
                p.lineTo(cx + 2 * u, cy + 11 * u);
                cv.drawPath(p, icon);
                cv.drawLine(cx - 11 * u, cy, cx + 6 * u, cy, icon);
                Path head = new Path();
                head.moveTo(cx, cy - 5.5f * u);
                head.lineTo(cx + 6 * u, cy);
                head.lineTo(cx, cy + 5.5f * u);
                cv.drawPath(head, icon);
                break;
            }
            case WALLPAPER: { // image: frame + mountain + sun
                RectF s = new RectF(cx - 11 * u, cy - 11 * u, cx + 11 * u, cy + 11 * u);
                cv.drawRoundRect(s, 2.5f * u, 2.5f * u, icon);
                Path m = new Path();
                m.moveTo(cx - 11 * u, cy + 6.5f * u);
                m.lineTo(cx - 4 * u, cy - 1 * u);
                m.lineTo(cx + 1 * u, cy + 4 * u);
                m.lineTo(cx + 5 * u, cy);
                m.lineTo(cx + 11 * u, cy + 6.5f * u);
                cv.drawPath(m, icon);
                Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
                dot.setColor(icon.getColor());
                cv.drawCircle(cx + 5.5f * u, cy - 5f * u, 1.8f * u, dot);
                break;
            }
            case THEME: { // artist palette: ring + paint dots + thumb hole
                cv.drawCircle(cx, cy, 11f * u, icon);
                Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
                dot.setColor(icon.getColor());
                cv.drawCircle(cx - 5f * u, cy - 5f * u, 1.9f * u, dot);
                cv.drawCircle(cx, cy - 6.5f * u, 1.9f * u, dot);
                cv.drawCircle(cx + 5f * u, cy - 5f * u, 1.9f * u, dot);
                cv.drawCircle(cx + 4f * u, cy + 4.5f * u, 2.6f * u, icon);
                break;
            }
            default: { // SETTINGS gear: 8 teeth + hub
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    float x1 = cx + (float) Math.cos(a) * 8f * u;
                    float y1 = cy + (float) Math.sin(a) * 8f * u;
                    float x2 = cx + (float) Math.cos(a) * 11f * u;
                    float y2 = cy + (float) Math.sin(a) * 11f * u;
                    cv.drawLine(x1, y1, x2, y2, icon);
                }
                cv.drawCircle(cx, cy, 8f * u, icon);
                cv.drawCircle(cx, cy, 3.2f * u, icon);
                break;
            }
        }
    }
}
