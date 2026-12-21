package com.mytvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/** Signature effect layer for a theme — drawn OVER the wallpaper and the
 *  neutral readability scrim, UNDER all boxes/text. This is what makes a
 *  theme feel like Aura / Glass / Redblood instead of a colour wash:
 *  soft halos, frosted sheen, cinematic vignette, sparse petals/leaves,
 *  or neon corner brackets. All alphas are low; the wallpaper stays
 *  itself. Pure Canvas, no allocation in onDraw beyond gradients. */
public class ThemeFxView extends View {
    private final Theme theme;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ThemeFxView(Context c, Theme t) {
        super(c); theme = t; setClickable(false); setFocusable(false);
    }
    private static int withAlpha(int argb, int a) {
        return (argb & 0x00FFFFFF) | (a << 24);
    }
    private void halo(Canvas cv, float cx, float cy, float r, int argb, int peak) {
        p.setShader(new RadialGradient(cx, cy, r,
                new int[]{withAlpha(argb, peak), withAlpha(argb, 0)},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, r, p); p.setShader(null);
    }
    private void petal(Canvas cv, float cx, float cy, float len, float ang, int argb, int a) {
        cv.save(); cv.translate(cx, cy); cv.rotate(ang);
        p.setColor(withAlpha(argb, a));
        Path path = new Path();
        path.moveTo(0, -len);
        path.quadTo(len * 0.55f, -len * 0.25f, 0, len);
        path.quadTo(-len * 0.55f, -len * 0.25f, 0, -len);
        cv.drawPath(path, p); cv.restore();
    }
    @Override protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        switch (theme.effect) {
            case Theme.HALO: // Aura: violet glow top-left, cyan bottom-right
                halo(cv, w * 0.10f, h * 0.06f, w * 0.42f, theme.accent, 52);
                halo(cv, w * 0.94f, h * 0.98f, w * 0.40f, theme.accent2, 44);
                halo(cv, w * 0.52f, h * 0.44f, w * 0.30f, theme.accent, 16);
                break;
            case Theme.FROST: // Glass: frosted-clear diagonal sheen bands
                p.setColor(0x14FFFFFF);
                Path sheen = new Path();
                sheen.moveTo(w * 0.55f, 0); sheen.lineTo(w * 0.78f, 0);
                sheen.lineTo(w * 0.42f, h); sheen.lineTo(w * 0.20f, h);
                sheen.close(); cv.drawPath(sheen, p);
                p.setColor(0x0DFFFFFF);
                Path sheen2 = new Path();
                sheen2.moveTo(w * 0.84f, 0); sheen2.lineTo(w * 0.92f, 0);
                sheen2.lineTo(w * 0.56f, h); sheen2.lineTo(w * 0.49f, h);
                sheen2.close(); cv.drawPath(sheen2, p);
                halo(cv, w * 0.5f, -h * 0.25f, w * 0.55f, 0xFFFFFFFF, 26);
                break;
            case Theme.VIGNETTE: // Redblood: cinematic dark corners, accent ember
                halo(cv, 0, 0, w * 0.62f, 0xFF000000, 110);
                halo(cv, w, 0, w * 0.62f, 0xFF000000, 110);
                halo(cv, 0, h, w * 0.62f, 0xFF000000, 130);
                halo(cv, w, h, w * 0.62f, 0xFF000000, 130);
                halo(cv, w * 0.5f, h * 1.12f, w * 0.46f, theme.accent, 34);
                break;
            case Theme.PETALS: // Pinkblossom / Floora: sparse petals, corners
                float s = Math.min(w, h);
                petal(cv, w * 0.06f, h * 0.14f, s * 0.045f, -32, theme.accent, 64);
                petal(cv, w * 0.13f, h * 0.30f, s * 0.030f, 24, theme.accent2, 52);
                petal(cv, w * 0.04f, h * 0.52f, s * 0.026f, -58, theme.accent, 44);
                petal(cv, w * 0.95f, h * 0.18f, s * 0.040f, 38, theme.accent, 60);
                petal(cv, w * 0.89f, h * 0.38f, s * 0.027f, -20, theme.accent2, 48);
                petal(cv, w * 0.96f, h * 0.72f, s * 0.034f, 55, theme.accent, 50);
                petal(cv, w * 0.10f, h * 0.88f, s * 0.032f, 18, theme.accent2, 42);
                halo(cv, w * 0.08f, h * 0.10f, w * 0.30f, theme.accent, 26);
                halo(cv, w * 0.94f, h * 0.90f, w * 0.30f, theme.accent2, 22);
                break;
            case Theme.NEON: // Cyberpunk: sharp neon corner brackets
                float m = Math.min(w, h) * 0.035f, L = Math.min(w, h) * 0.11f;
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(2f, h * 0.0035f));
                p.setColor(withAlpha(theme.accent, 170));
                cv.drawLine(m, m + L, m, m, p); cv.drawLine(m, m, m + L, m, p);
                cv.drawLine(w - m - L, h - m, w - m, h - m, p);
                cv.drawLine(w - m, h - m - L, w - m, h - m, p);
                p.setColor(withAlpha(theme.accent2, 170));
                cv.drawLine(w - m - L, m, w - m, m, p); cv.drawLine(w - m, m, w - m, m + L, p);
                cv.drawLine(m, h - m - L, m, h - m, p); cv.drawLine(m, h - m, m + L, h - m, p);
                p.setStyle(Paint.Style.FILL);
                halo(cv, w * 0.06f, h * 0.04f, w * 0.30f, theme.accent, 30);
                halo(cv, w * 0.96f, h * 0.96f, w * 0.30f, theme.accent2, 30);
                break;
        }
    }
}
