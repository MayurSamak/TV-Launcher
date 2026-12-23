package com.mytvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Production-grade vector icons for the TODAY / HOME NOW side panels
 * (MAYUR 2026-12-21). Replaces the old unicode glyphs (sun, grid,
 * hexagon...) which rendered at different sizes/weights per font.
 * Every icon: same 40dp rounded glass tile, same 2dp round-cap stroke,
 * same optical centre, white stroke/fill on a neutral dark tile —
 * crisp at any TV resolution, no font dependence.
 */
public class PanelIconView extends View {
    public static final int WEATHER = 0, CALENDAR = 1, CLOCK = 2,
            CRICKET = 3, APPS = 4, GUEST = 5, NETWORK = 6, TV = 7,
            STORAGE = 8, HOME = 9, HOUSE = 10, ACCOUNT = 11,
            KEY = 12, BOLT = 13;

    private final int kind;
    private final int accent;
    private final Paint tile = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);

    public PanelIconView(Context c, int kind, int accent) {
        super(c);
        this.kind = kind;
        this.accent = accent;
        tile.setColor(0x800B0E14); // darker tile so white icon stands out
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        stroke.setColor(0xFFFFFFFF);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(0xFFFFFFFF); // white icon
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Map the old infoRow glyphs to vector kinds. */
    public static int kindFor(String glyph) {
        if (glyph == null) return APPS;
        switch (glyph) {
            case "☀": return WEATHER;
            case "CAL": return CALENDAR;
            case "◷": return CLOCK;
            case "★": return CRICKET;
            case "○": return GUEST;
            case "⬢": return NETWORK;
            case "▣": return TV;
            case "⚡": return STORAGE;
            case "⌂": return HOME;
            case "◉": return ACCOUNT;
            case "⌂ ": return HOUSE;
            case "⚿": return KEY;
            default: return APPS; // ▦ and anything else
        }
    }

    @Override protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        float d = getResources().getDisplayMetrics().density;
        // Glass tile: neutral dark, white hairline + white corner dot.
        RectF box = new RectF(0.75f * d, 0.75f * d, w - 0.75f * d, h - 0.75f * d);
        cv.drawRoundRect(box, 11 * d, 11 * d, tile);
        stroke.setStrokeWidth(1f * d);
        stroke.setColor(0x66FFFFFF); // white edge
        cv.drawRoundRect(box, 11 * d, 11 * d, stroke);
        cv.drawCircle(w - 7.5f * d, 7.5f * d, 2.2f * d, fill);

        float cx = w / 2f, cy = h / 2f, u = Math.min(w, h) / 44f; // unit (44dp tile)
        stroke.setStrokeWidth(2.7f * u); // bold white icon, clearly visible
        stroke.setColor(0xFFFFFFFF);
        fill.setColor(0xFFFFFFFF); // white icon
        switch (kind) {
            case WEATHER: { // sun + rays
                cv.drawCircle(cx, cy, 5.5f * u, stroke);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    cv.drawLine(cx + (float) Math.cos(a) * 8.5f * u,
                            cy + (float) Math.sin(a) * 8.5f * u,
                            cx + (float) Math.cos(a) * 11f * u,
                            cy + (float) Math.sin(a) * 11f * u, stroke);
                }
                break;
            }
            case CALENDAR: {
                RectF r = new RectF(cx - 9 * u, cy - 8 * u, cx + 9 * u, cy + 9 * u);
                cv.drawRoundRect(r, 2.5f * u, 2.5f * u, stroke);
                cv.drawLine(cx - 9 * u, cy - 3 * u, cx + 9 * u, cy - 3 * u, stroke);
                cv.drawLine(cx - 5 * u, cy - 11 * u, cx - 5 * u, cy - 6 * u, stroke);
                cv.drawLine(cx + 5 * u, cy - 11 * u, cx + 5 * u, cy - 6 * u, stroke);
                cv.drawCircle(cx, cy + 3.5f * u, 2f * u, fill);
                break;
            }
            case CLOCK: {
                cv.drawCircle(cx, cy, 10 * u, stroke);
                cv.drawLine(cx, cy, cx, cy - 6 * u, stroke);
                cv.drawLine(cx, cy, cx + 4.5f * u, cy + 2.5f * u, stroke);
                break;
            }
            case CRICKET: { // ball with seam
                cv.drawCircle(cx, cy, 10 * u, stroke);
                Path p = new Path();
                p.moveTo(cx - 5 * u, cy - 8.5f * u);
                p.quadTo(cx + 1 * u, cy, cx - 5 * u, cy + 8.5f * u);
                cv.drawPath(p, stroke);
                Path q = new Path();
                q.moveTo(cx + 5 * u, cy - 8.5f * u);
                q.quadTo(cx - 1 * u, cy, cx + 5 * u, cy + 8.5f * u);
                cv.drawPath(q, stroke);
                break;
            }
            case GUEST: { // person outline
                cv.drawCircle(cx, cy - 5 * u, 4.5f * u, stroke);
                Path p = new Path();
                p.moveTo(cx - 8.5f * u, cy + 10 * u);
                p.quadTo(cx, cy + 1 * u, cx + 8.5f * u, cy + 10 * u);
                cv.drawPath(p, stroke);
                break;
            }
            case NETWORK: { // wifi arcs + dot
                for (int i = 0; i < 3; i++) {
                    float r = (5 + i * 4.5f) * u;
                    RectF arc = new RectF(cx - r, cy + 6 * u - r, cx + r, cy + 6 * u + r);
                    cv.drawArc(arc, 225, 90, false, stroke);
                }
                cv.drawCircle(cx, cy + 7 * u, 2.2f * u, fill);
                break;
            }
            case TV: {
                RectF r = new RectF(cx - 11 * u, cy - 8 * u, cx + 11 * u, cy + 6 * u);
                cv.drawRoundRect(r, 2.5f * u, 2.5f * u, stroke);
                cv.drawLine(cx - 5 * u, cy + 10.5f * u, cx + 5 * u, cy + 10.5f * u, stroke);
                cv.drawLine(cx, cy + 6 * u, cx, cy + 10.5f * u, stroke);
                break;
            }
            case STORAGE: { // gauge / bolt in ring
                cv.drawCircle(cx, cy, 10.5f * u, stroke);
                Path p = new Path();
                p.moveTo(cx + 2.5f * u, cy - 7 * u);
                p.lineTo(cx - 3.5f * u, cy + 1 * u);
                p.lineTo(cx, cy + 1 * u);
                p.lineTo(cx - 2.5f * u, cy + 7 * u);
                p.lineTo(cx + 3.5f * u, cy - 1 * u);
                p.lineTo(cx, cy - 1 * u);
                p.close();
                cv.drawPath(p, fill);
                break;
            }
            case HOME: case HOUSE: {
                Path p = new Path();
                p.moveTo(cx - 10 * u, cy + 1 * u);
                p.lineTo(cx, cy - 9 * u);
                p.lineTo(cx + 10 * u, cy + 1 * u);
                cv.drawPath(p, stroke);
                RectF r = new RectF(cx - 7 * u, cy, cx + 7 * u, cy + 10 * u);
                cv.drawRect(r, stroke);
                cv.drawCircle(cx, cy + 5.5f * u, 2f * u, fill);
                break;
            }
            case ACCOUNT: {
                cv.drawCircle(cx, cy, 10.5f * u, stroke);
                cv.drawCircle(cx, cy - 3.5f * u, 3.5f * u, stroke);
                Path p = new Path();
                p.moveTo(cx - 6 * u, cy + 8 * u);
                p.quadTo(cx, cy + 1.5f * u, cx + 6 * u, cy + 8 * u);
                cv.drawPath(p, stroke);
                break;
            }
            case KEY: {
                cv.drawCircle(cx - 4 * u, cy - 4 * u, 5.5f * u, stroke);
                cv.drawLine(cx, cy, cx + 9 * u, cy + 9 * u, stroke);
                cv.drawLine(cx + 5.5f * u, cy + 5.5f * u, cx + 9 * u, cy + 2 * u, stroke);
                break;
            }
            default: { // APPS: 2x2 rounded tiles, white
                float s = 7.5f * u, g = 3 * u;
                RectF a = new RectF(cx - s - g / 2, cy - s - g / 2, cx - g / 2, cy - g / 2);
                RectF b = new RectF(cx + g / 2, cy - s - g / 2, cx + s + g / 2, cy - g / 2);
                RectF c2 = new RectF(cx - s - g / 2, cy + g / 2, cx - g / 2, cy + s + g / 2);
                RectF e = new RectF(cx + g / 2, cy + g / 2, cx + s + g / 2, cy + s + g / 2);
                cv.drawRoundRect(a, 2 * u, 2 * u, stroke);
                cv.drawRoundRect(b, 2 * u, 2 * u, stroke);
                cv.drawRoundRect(c2, 2 * u, 2 * u, stroke);
                cv.drawRoundRect(e, 2 * u, 2 * u, fill);
                break;
            }
        }
    }
}
