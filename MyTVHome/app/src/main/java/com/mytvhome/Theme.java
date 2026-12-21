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

    private Theme(String n, int a, int a2, int r, int fx, boolean l) {
        name = n; accent = a; accent2 = a2; radius = r; effect = fx; light = l;
    }

    public static final Theme[] ALL = {
        // Aura: violet->cyan soft halo glow, neutral boxes, round shape.
        new Theme("Aura",          0xFFA99BDB, 0xFF7FC7D9, 22, HALO, false),
        // Glass: frosted clear — pale sheen, bright hairline, most transparent.
        new Theme("Glass",         0xFFC7DCE8, 0xFFFFFFFF, 24, FROST, false),
        // Redblood: deep cinematic red accent ONLY + dark vignette corners.
        new Theme("Redblood",      0xFFE05260, 0xFFD98A6B, 18, VIGNETTE, false),
        // Floora: floral mint-green accent + sparse leaf shapes.
        new Theme("Floora",        0xFF8FC7A4, 0xFFD9C48F, 22, PETALS, false),
        // Pinkblossom: soft sakura pink accent + sparse petals.
        new Theme("Pinkblossom",   0xFFE3A7BE, 0xFFE8CBD6, 24, PETALS, false),
        new Theme("Ocean",         0xFF4FD8E8, 0xFF2E9BFF, 22, HALO, false),
        new Theme("Sunset",        0xFFFFB36B, 0xFFFF6E7A, 24, HALO, false),
        new Theme("Graphite",      0xFFC9D1D9, 0xFF8FE3FF, 16, VIGNETTE, false),
        new Theme("Neon",          0xFFB6FF3D, 0xFF33E0FF, 10, NEON, false),
        new Theme("Gold",          0xFFFFD76B, 0xFFFF9A3D, 20, VIGNETTE, false),
        new Theme("Midnight",      0xFF7FA8FF, 0xFF9D7BFF, 22, HALO, false),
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
