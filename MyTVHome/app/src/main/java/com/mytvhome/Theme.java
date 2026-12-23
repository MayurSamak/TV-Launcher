package com.mytvhome;

/** Production theme system (v4 — website-grade, no colour wash, no top bar).
 *
 *  Design rule MAYUR locked 2026-12-20: a theme is NOT a tint poured over
 *  the wallpaper. Every theme shares the same neutral dark glass boxes
 *  (near-black, translucent, white hairline, soft top highlight) so the
 *  wallpaper stays itself and text stays readable. A theme changes only:
 *    - accent + second accent (edges, focus ring, headings, icon glow)
 *    - corner shape (radius)
 *    - a signature effect layer drawn by ThemeFxView:
 *        HALO    soft radial glow orbs        (Aura, Aurora, Midnight…)
 *        FROST   frosted-clear sheen bands    (Glass, Ice)
 *        VIGNETTE cinematic dark corners      (Redblood, Cinematic…)
 *        PETALS  sparse petal/leaf shapes     (Pinkblossom, Floora…)
 *        NEON    sharp neon corner brackets   (Cyberpunk, Neon)
 *  Jarvis is fixed identity: orb default blue, NO border/frame around the
 *  Jarvis section in any theme. Persisted in HomeStore. */
public class Theme {
    public static final int HALO = 0, FROST = 1, VIGNETTE = 2, PETALS = 3, NEON = 4;

    public final String name;
    public final int accent;    // edge / focus / heading colour
    public final int accent2;   // second accent (gradient partner, effect)
    public final int radius;    // box corner radius (dp) — theme shape
    public final int effect;    // HALO / FROST / VIGNETTE / PETALS / NEON
    public final boolean light; // light theme: dark text on pale glass
    // Grading (MAYUR 2026-12-23): 3-stop left->right gradient used
    // ONLY on the selected dock pill, Set-as-default-launcher and
    // panel titles. Panels stay neutral dark glass; no colour
    // wash over the wallpaper in any theme.
    public final int grade1, grade2, grade3;
    public final int gradeInk; // text colour on the grading

    private Theme(String n, int a, int a2, int r, int fx, boolean l) {
        this(n, a, a2, r, fx, l, lighten(a), a, a2, 0xFF10141C);
    }
    private Theme(String n, int a, int a2, int r, int fx, boolean l,
                  int g1, int g2, int g3, int ink) {
        name = n; accent = a; accent2 = a2; radius = r; effect = fx; light = l;
        grade1 = g1; grade2 = g2; grade3 = g3; gradeInk = ink;
    }
    private static int lighten(int c) {
        int r = ((c >> 16) & 0xFF), g = ((c >> 8) & 0xFF), b = (c & 0xFF);
        r += (255 - r) / 2; g += (255 - g) / 2; b += (255 - b) / 2;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static final Theme[] ALL = {
        // Gradient Pink-Orange: MAYUR's approved uploaded grading
        // (2026-12-23) light pink -> coral -> orange, dark text.
        new Theme("Gradient Pink-Orange", 0xFFF26060, 0xFFF78E3B, 22, HALO, false,
                0xFFF58C9D, 0xFFF26060, 0xFFF78E3B, 0xFF2A0E14), // sampled from MAYUR reference 2026-12-23
        // Aura: soft violet -> blue aura gradient.
        new Theme("Aura",          0xFFA99BDB, 0xFF7FC7D9, 22, HALO, false,
                0xFFC9B8FF, 0xFF8E7CF0, 0xFF5FA8E8, 0xFF14102E),
        // Glass: clear glass, white/silver, translucent feel.
        new Theme("Glass",         0xFFC7DCE8, 0xFFFFFFFF, 24, FROST, false,
                0xFFFFFFFF, 0xFFDCE9F2, 0xFFAFC6D6, 0xFF16222C),
        // Redpill: deep red -> crimson, white text.
        new Theme("Redpill",       0xFFFF3B47, 0xFFB3001B, 18, VIGNETTE, false,
                0xFF8F0E1E, 0xFFD90429, 0xFFFF4D5E, 0xFFFFFFFF),
        // Flower Lotus: soft lotus pink -> magenta petal gradient.
        new Theme("Flower Lotus",  0xFFFF8FAB, 0xFFD63384, 24, PETALS, false,
                0xFFFFC2D4, 0xFFFF7BAC, 0xFFD63384, 0xFF330A1E),
        // Redblood: deep cinematic red accent + dark vignette.
        new Theme("Redblood",      0xFFE05260, 0xFFD98A6B, 18, VIGNETTE, false,
                0xFF7A1622, 0xFFC22E3E, 0xFFE05260, 0xFFFFFFFF),
        new Theme("Ocean",         0xFF4FD8E8, 0xFF2E9BFF, 22, HALO, false,
                0xFF7FF0E0, 0xFF2EC5E8, 0xFF1E7FE0, 0xFF06222E),
        new Theme("Sunset",        0xFFFFB36B, 0xFFFF6E7A, 24, HALO, false,
                0xFFFFC46B, 0xFFFF7E5F, 0xFF9D4EDD, 0xFF2E1206),
        new Theme("Mint",          0xFF5FE3B3, 0xFF2EC5A6, 22, PETALS, false,
                0xFFB8F7D4, 0xFF5FE3B3, 0xFF149E8A, 0xFF06302A),
        new Theme("Gold",          0xFFFFD76B, 0xFFFF9A3D, 20, VIGNETTE, false,
                0xFFFFE9A3, 0xFFF5C542, 0xFFD98A1F, 0xFF2E1E04),
        new Theme("Midnight",      0xFF7FA8FF, 0xFF9D7BFF, 22, HALO, false,
                0xFF3A4A7A, 0xFF22335E, 0xFF8FA8D8, 0xFFFFFFFF),
        // Floora: floral mint-green accent + sparse leaf shapes.
        new Theme("Floora",        0xFF8FC7A4, 0xFFD9C48F, 22, PETALS, false),
        // Pinkblossom: soft sakura pink accent + sparse petals.
        new Theme("Pinkblossom",   0xFFE3A7BE, 0xFFE8CBD6, 24, PETALS, false),
        new Theme("Graphite",      0xFFC9D1D9, 0xFF8FE3FF, 16, VIGNETTE, false),
        new Theme("Neon",          0xFFB6FF3D, 0xFF33E0FF, 10, NEON, false),
        new Theme("Aurora",        0xFF6BFFC4, 0xFF5FE3FF, 26, HALO, false),
        new Theme("Sakura",        0xFFFFC4D6, 0xFFFFE29A, 28, PETALS, false),
        // Arc Orange: Iron Man orange grading (MAYUR 2026-12-21) —
        // arc-reactor orange -> gold, pairs with Iron Man wallpaper.
        new Theme("Arc Orange",    0xFFFF7A1A, 0xFFFFC93D, 18, VIGNETTE, false),
        new Theme("Lava",          0xFFFF7A2E, 0xFFFFC93D, 14, VIGNETTE, false),
        new Theme("Ice",           0xFFBDEBFF, 0xFFFFFFFF, 24, FROST, false),
        new Theme("Forest",        0xFF7FD68A, 0xFFFFD76B, 20, PETALS, false),
        new Theme("Royal Purple",  0xFFFFD76B, 0xFFB79CFF, 20, HALO, false),
        // Cyberpunk: magenta/cyan neon, sharp corners, bracket marks.
        new Theme("Cyberpunk",     0xFFD96BC9, 0xFF5FC7D9, 10,  NEON, false),
        new Theme("Minimal White", 0xFF0B6FA8, 0xFFFF8A3D, 20, FROST, true),
        new Theme("Cinematic Black",0xFFFFFFFF,0xFFC9D1D9, 14, VIGNETTE, false),
    };

    public static Theme byName(String name) {
        if (name != null) for (Theme t : ALL)
            if (t.name.equalsIgnoreCase(name.trim())) return t;
        return ALL[0]; // Aura default
    }
    /** Fuzzy voice match: "red blood", "pink blossom", "royal" etc. */
    public static Theme match(String spoken) {
        if (spoken == null) return null;
        String s = spoken.toLowerCase().replaceAll("[^a-z]", "");
        for (Theme t : ALL) {
            String n = t.name.toLowerCase().replaceAll("[^a-z]", "");
            if (s.contains(n) || n.contains(s) && s.length() >= 4) return t;
        }
        return null;
    }
}
