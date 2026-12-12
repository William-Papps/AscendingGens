import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 41: a 3D model for every Omnitool upgrade level: 28 tools x 5 tiers for the pickaxe, hoe and rod (420 models, plus a
 * cast model for every rod). Each tool keeps the colours of its old flat skin (same themes as build-pack.ps1) and gets
 * stronger with every tier:
 *   I    the plain tool
 *   II   a metal collar, a wrapped grip, shining edges
 *   III  a set gem, a ridge along the head, a pommel
 *   IV   the theme's own ornaments (coral, crystals, fangs, a trident ...) and spikes
 *   V    bigger, with more ornaments and glowing parts
 * Later tools are bigger and fancier at every tier.
 *
 * The tools are built upright (handle along +y) in the voxel grid from Vox.java; the display transforms turn them to the
 * diagonal a flat tool sprite has (Rz -45 first), so they sit in the hand exactly where the old skins did.
 * Writes abyssal:tool3d/<theme>_<tool>_<tier> (rods also _cast), a list for the legacy overlay, and
 * src/main/resources/tool-looks.yml (which tools.yml models have 3D tiers) for the plugin.
 *
 * Run by resourcepack/build-pack.ps1:  java ToolGen.java <pack work dir> <resourcepack dir> [--preview <dir>] [--only <theme|pickaxe|hoe|rod>]
 */
public class ToolGen extends Kit {

    // ================================================================ themes (same order and colours as build-pack.ps1 / tools.yml)
    record Theme(String id, int a, int b, int c, int h, int d, int o, int g, boolean gem, String motif) {}

    static final List<Theme> THEMES = new ArrayList<>();

    static int hx(String s) { return Integer.parseInt(s, 16); }

    /** Pure black would read as "empty" in the voxel grid: use a near-black instead. */
    static int nz(int c) { return c == 0 ? 0x0B0A10 : c; }

    static void old(String id, String a, String b, String c, String h, String d, String o, String g, String motif) {
        THEMES.add(new Theme(id, nz(hx(a)), nz(hx(b)), nz(hx(c)), nz(hx(h)), nz(hx(d)), nz(hx(o)), nz(hx(g)), false, motif));
    }

    /** Same shades as New-Theme in build-pack.ps1. */
    static void nw(String id, String main, String handle, String accent, boolean gem, String motif) {
        int m = hx(main), hd = hx(handle);
        THEMES.add(new Theme(id, nz(sh(m, 1.45)), nz(m), nz(sh(m, 0.6)), nz(hd), nz(sh(hd, 0.6)), nz(sh(m, 0.15)), nz(hx(accent)), gem, motif));
    }

    static {
        old("driftwood", "C8A97E", "A07D55", "6E5236", "8B6A45", "5C4430", "2B1E14", "A07D55", "rope");
        old("coral", "FFB3C8", "FF6F91", "C2416A", "E8D9C0", "B8A68A", "3A1420", "FF6F91", "coral");
        old("kelp", "9BE37A", "4CAF50", "2E7D32", "6D8B3A", "445A22", "10240E", "9BE37A", "kelp");
        old("prismarine", "A8F0E0", "4FC3B5", "2A8C84", "6D9F98", "3F6B66", "0E2A28", "A8F0E0", "crystal");
        old("pearl", "FFFFFF", "EADCF0", "BFA7C9", "D9C3A5", "A68C6D", "3A2E40", "F8BBD0", "pearl");
        old("glacier", "E8FBFF", "8FD8F5", "4FA3D1", "B0C8D8", "7896AA", "102838", "E8FBFF", "ice");
        old("gilded", "FFF3A0", "FFD54F", "C79A1E", "2E6FA8", "1C4A73", "3A2A08", "4FC3F7", "gold");
        old("amethyst", "E1B5FF", "B388FF", "7C4DFF", "4A3A6B", "2E2447", "1A0F2E", "E1B5FF", "crystal");
        old("magma", "FFD180", "FF6D00", "B33C00", "3B2A2A", "241818", "1A0A05", "FFD180", "lava");
        old("leviathan", "7CFFF5", "00BFA5", "00695C", "263238", "11181C", "000000", "D500F9", "fang");
        nw("sunken_bronze", "B87333", "6D4C41", "FFCC80", false, "rivet");
        nw("barnacle", "9E9D89", "5D6D5B", "E0E0D0", false, "barnacle");
        nw("seafoam", "7FEFD0", "8D9E8C", "FFFFFF", false, "bubble");
        nw("riptide", "26C6DA", "37474F", "B2EBF2", false, "swirl");
        nw("moonlit", "B0B8E0", "3F4A78", "FFF9C4", false, "moon");
        nw("abyssal_iron", "78909C", "263238", "4DD0E1", false, "rune");
        nw("sapphire", "2962FF", "B0BEC5", "82B1FF", true, "gem");
        nw("obsidian", "5E35B1", "1A1026", "EA80FC", true, "shard");
        nw("kraken_bone", "E8E0D8", "4E342E", "FF5252", false, "tentacle");
        nw("siren", "F48FB1", "F5E6D3", "18FFFF", true, "shell");
        nw("stormcaller", "90A4AE", "37474F", "FFEB3B", true, "storm");
        nw("frostbite", "80D8FF", "ECEFF1", "FFFFFF", true, "ice");
        nw("hydrothermal", "FF3D00", "212121", "FFC400", true, "lava");
        nw("bioluminescent", "18FFFF", "102027", "76FF03", true, "glowspots");
        nw("atlantean", "FFD740", "00838F", "00E5FF", true, "trident");
        nw("tidelord", "00E676", "FFD740", "00B0FF", true, "crown");
        nw("void_current", "7C4DFF", "0D0221", "FF4081", true, "swirl");
        nw("eternal_abyss", "D500F9", "000000", "00FFF0", true, "eye");
    }

    static final String[] KINDS = {"pickaxe", "hoe", "rod"};
    static final int TIERS = 5;
    static final int GOLD = 0xFFC83D, GOLD_D = 0xC98A12, BONE = 0xF2EAD8, LINE_C = 0xE6E6E6;

    // ================================================================ the tool being built
    static Theme T;
    static String KIND;
    static int S, RANK;
    static double P;            // 0 (first level) .. 1 (last level of the last tool)
    static boolean CAST;        // rod: the cast model has no line

    // where ornaments go (set by each tool builder)
    static Sh HEAD;                                     // the head (pickaxe arch, hoe neck + blade, rod blank)
    static double[] TOP, FACE, JOINT, GA, GB;          // top of the head, middle of its face, head/handle joint, handle ends
    static double HR, FACE_R;                           // handle radius, emblem radius
    static final List<double[][]> TIPS = new ArrayList<>();   // {point, outward direction}
    static final List<double[]> PATH = new ArrayList<>();     // {x, y, z, radius} along the head's centre line

    // ================================================================ small helpers
    static Sh prism(double[][] poly, double z0, double z1) {
        double x0 = BIG, y0 = BIG, x1 = -BIG, y1 = -BIG;
        for (double[] p : poly) { x0 = Math.min(x0, p[0]); y0 = Math.min(y0, p[1]); x1 = Math.max(x1, p[0]); y1 = Math.max(y1, p[1]); }
        return new Sh(x0, y0, z0, x1, y1, z1) {
            boolean in(double x, double y, double z) { return z >= z0 && z <= z1 && inPoly(poly, x, y); }
        };
    }

    /** A flat plate that gets thinner toward its bottom edge: half depth hzTop at yTop, hzBottom at yBottom. */
    static Sh plate(double[][] poly, double hzTop, double hzBottom, double yTop, double yBottom) {
        double hz = Math.max(hzTop, hzBottom);
        Sh box = prism(poly, -hz, hz);
        return new Sh(box.x0, box.y0, -hz, box.x1, box.y1, hz) {
            boolean in(double x, double y, double z) {
                double t = clamp((y - yBottom) / (yTop - yBottom), 0, 1);
                return Math.abs(z) <= hzBottom + (hzTop - hzBottom) * t && inPoly(poly, x, y);
            }
        };
    }

    static boolean inPoly(double[][] p, double x, double y) {
        boolean in = false;
        for (int i = 0, j = p.length - 1; i < p.length; j = i++) {
            if ((p[i][1] > y) != (p[j][1] > y) && x < (p[j][0] - p[i][0]) * (y - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) in = !in;
        }
        return in;
    }

    static Sh yBand(double y0, double y1) { return B(-BIG, y0, -BIG, BIG, y1, BIG); }

    static double mod(double a, double m) { return ((a % m) + m) % m; }

    /** Diagonal stripes round a handle (a wrapped grip). */
    static Pt wrap(int base, int band, double period, double width) {
        return (x, y, z) -> mod(y + 0.9 * (x + z), period) < width ? band : base;
    }

    /** Dark - mid - light by height above / below a centre line yc(x). */
    static Pt shaded(java.util.function.DoubleUnaryOperator yc, double half) {
        return (x, y, z) -> {
            double t = clamp((y - yc.applyAsDouble(x)) / half * 0.5 + 0.5, 0, 1);
            return t < 0.5 ? mix(T.c(), T.b(), t * 2) : mix(T.b(), T.a(), (t - 0.5) * 2);
        };
    }

    /** z of the surface at (x, y), front (+1) or back (-1); NaN if nothing is there. */
    static double surface(double x, double y, int side) {
        int i = (int) Math.floor(x), j = (int) Math.floor(y);
        if (side > 0) { for (int k = G - 1; k >= -G; k--) if (get(i, j, k) != 0) return k + 1; }
        else { for (int k = -G; k < G; k++) if (get(i, j, k) != 0) return k; }
        return Double.NaN;
    }

    /** A little ball on both faces at (x, y). */
    static void stud(double x, double y, double r, int col) {
        for (int side = -1; side <= 1; side += 2) {
            double z = surface(x, y, side);
            if (!Double.isNaN(z)) fill(ball(v(x, y, z - side * 0.15), r), col);
        }
    }

    /** A pointed spike from p along d. */
    static void spike(double[] p, double[] d, double len, double r, int col) {
        fill(C(p, add(p, mul(norm(d), len)), r, 0.2), col);
    }

    /** A shard: a pointed crystal with a light tip. */
    static void crystal(double[] p, double[] d, double len, double r, int base, int tip) {
        double[] e = add(p, mul(norm(d), len));
        fill(C(p, e, r, 0.15), (x, y, z) -> mix(base, tip, clamp(len(sub(v(x, y, z), p)) / len, 0, 1)));
    }

    static double[] at(double t) {
        double f = clamp(t, 0, 1) * (PATH.size() - 1);
        int i = (int) Math.min(PATH.size() - 2, Math.floor(f));
        double[] a = PATH.get(i), b = PATH.get(i + 1);
        double u = f - i;
        return new double[]{a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u, a[2] + (b[2] - a[2]) * u, a[3] + (b[3] - a[3]) * u};
    }

    static int glowCol(int c) { return sh(c, 1.25); }

    static int dist(int p, int q) { return Math.abs(r(p) - r(q)) + Math.abs(g(p) - g(q)) + Math.abs(b(p) - b(q)); }

    /** The theme's accent, unless it's too close to the head colour to show (then the light or dark shade). */
    static int accent(double f) {
        int c = dist(T.g(), T.b()) > 90 ? T.g() : dist(T.a(), T.b()) > 90 ? T.a() : T.c();
        return sh(c, f);
    }

    /** The set gem's colour: the accent if it stands out from the head, else Atlantis aqua or gold. */
    static int gemCol() {
        if (dist(T.g(), T.b()) > 120) return T.g();
        return dist(0x40E0FF, T.b()) > 150 ? 0x40E0FF : GOLD;
    }

    // ================================================================ shared parts
    static void handle(double[] a, double[] b, double r, boolean rod) {
        GA = a; GB = b; HR = r;
        Pt wood = (x, y, z) -> mix(T.h(), T.d(), clamp(0.15 + (noise(x / 2.2, y / 5, z / 2.2, 5) - 0.5) * 1.1 + (x + z > 0 ? 0 : 0.18), 0, 0.85));
        fill(C(a, b, r), wood);
        double gy0 = a[1] + 0.5, gy1 = a[1] + (b[1] - a[1]) * (rod ? 0.85 : 0.42);
        if (S >= 2) {
            // wrapped grip (sticks out a little)
            int band = S >= 4 ? T.g() : sh(T.d(), 0.75);
            int base = S >= 4 ? sh(T.d(), 0.85) : T.h();
            fill(and(C(a, b, r + 0.5), yBand(gy0 + (S >= 3 ? 1.6 : 0), gy1)), wrap(base, band, 2.6, 1.1));
        }
        if (S >= 3) {
            // pommel
            double pr = r + 0.9 + 0.3 * P;
            double[] pc = add(a, v(0, -0.6, 0));
            fill(E(pc, pr, pr * 0.85, pr), (x, y, z) -> y < pc[1] ? T.c() : T.b());
            if (S >= 5) {
                glow = true;
                fill(ball(add(pc, v(0, -pr * 0.55, 0)), pr * 0.55), glowCol(T.g()));
                glow = false;
            }
        }
    }

    /** A band of metal round the handle at y. */
    static void collar(double[] p, double r, double h, int col) {
        fill(L(1, p[1] - h / 2, p[1] + h / 2, k(r), k(r), k(p[0]), k(p[2])), (x, y, z) -> mod(y, 2) < 1 ? col : sh(col, 0.8));
    }

    /** The set gem on the head's face (both sides): a dark mount and the stone. */
    static void emblem(double[] c, double r, double depth) {
        fill(E(c[0], c[1], c[2], r + 0.9, r + 0.9, depth + 0.4), T.o() == 0 ? 0x111111 : sh(T.c(), 0.55));
        int gem = gemCol();
        if (S >= 5) glow = true;
        fill(E(c[0], c[1], c[2], r, r, depth + 0.9), (x, y, z) -> y > c[1] + r * 0.3 ? sh(gem, 1.35) : gem);
        glow = false;
    }

    // ================================================================ pickaxe
    static void pickaxe() {
        double yh = 9;
        double W = 11 + 3.6 * P + 0.75 * (S - 1);
        double rc = 1.45 + 0.6 * P + 0.13 * (S - 1);
        double droop = 2.6 + 0.5 * S + 1.0 * P;
        double hr = 1.25 + 0.4 * P;
        handle(v(0, -20, 0), v(0, yh + 1, 0), hr, false);
        java.util.function.DoubleUnaryOperator yc = x -> yh + 1.2 - droop * Math.pow(Math.min(1, Math.abs(x) / W), 1.7);
        double[][] inner = {v(0, yc.applyAsDouble(0), 0), v(W * 0.3, yc.applyAsDouble(W * 0.3), 0), v(W * 0.58, yc.applyAsDouble(W * 0.58), 0)};
        double[][] outer = {v(W * 0.58, yc.applyAsDouble(W * 0.58), 0), v(W * 0.82, yc.applyAsDouble(W * 0.82), 0), v(W, yc.applyAsDouble(W), 0)};
        HEAD = M(U(tube(inner, rc, rc * 0.85, 1, 1.35), tube(outer, rc * 0.85, 0.45, 1, 1.35)));
        fill(HEAD, shaded(yc, rc * 1.35));
        // the eye: a block round the top of the handle
        double ey = yc.applyAsDouble(0);
        fill(E(0, ey - 0.3, 0, hr + 1.3, rc * 1.35 + 0.8, rc + 0.35), (x, y, z) -> y > ey + rc ? T.b() : T.c());
        PATH.clear();
        for (int i = 0; i <= 20; i++) {
            double x = -W * 0.9 + 1.8 * W * i / 20;
            double t = Math.abs(x) / W;
            PATH.add(new double[]{x, yc.applyAsDouble(x), 0, t < 0.58 ? rc - (rc * 0.18) * t / 0.58 : rc * 0.82 - (rc * 0.82 - 0.55) * (t - 0.58) / 0.42});
        }
        TOP = v(0, yc.applyAsDouble(0) + rc * 1.35 + 0.3, 0);
        FACE = v(0, yc.applyAsDouble(0), 0);
        FACE_R = rc;
        JOINT = v(0, yh - rc * 1.1, 0);
        TIPS.clear();
        TIPS.add(new double[][]{v(W, yc.applyAsDouble(W), 0), norm(v(1, -0.6, 0))});
        TIPS.add(new double[][]{v(-W, yc.applyAsDouble(W), 0), norm(v(-1, -0.6, 0))});

        if (S >= 2) {
            collar(v(0, JOINT[1] - 0.4, 0), hr + 1.0, 2.2, T.c());
            // bright sharpened points
            paint(and(HEAD, minus(B(-BIG, -BIG, -BIG, BIG, BIG, BIG), B(-(W - 3.2), -BIG, -BIG, W - 3.2, BIG, BIG))), c(sh(T.a(), 1.12)));
        }
        if (S >= 3) {
            // a ridge along the top of the arch
            List<double[]> ridge = new ArrayList<>();
            for (int i = 0; i <= 6; i++) {
                double x = W * 0.78 * i / 6;
                double[] p = at(0.5 + 0.5 * x / (W * 0.9));
                ridge.add(v(x, yc.applyAsDouble(x) + p[3] * 1.35 - 0.3, 0));
            }
            fill(M(tube(ridge.toArray(new double[0][]), 0.8, 0.45)), accent(0.95));
            emblem(FACE, 1.3 + 0.5 * P + (S >= 5 ? 0.35 : 0), rc + 0.35);
        }
        if (T.gem() && S >= 2) for (double f : new double[]{0.42, 0.68}) {
            double x = W * f;
            stud(x, yc.applyAsDouble(x), 0.9, T.g());
            stud(-x, yc.applyAsDouble(x), 0.9, T.g());
        }
        if (S >= 4) {
            spike(TOP, v(0, 1, 0), 2.6 + 1.6 * P + (S - 4) * 1.2, 1.3, T.a());
            if (S >= 5 || P > 0.5) for (int s = -1; s <= 1; s += 2) {
                double x = W * 0.36 * s;
                spike(v(x, yc.applyAsDouble(x) + rc, 0), v(0.35 * s, 1, 0), 1.8 + P, 1.0, T.a());
            }
        }
    }

    // ================================================================ hoe
    static void hoe() {
        double yh = 9.5, hx = -1;
        double L = 12 + 2.5 * P + 0.5 * (S - 1);       // the bar, left of the handle on screen
        double st = 2.4 + 0.4 * P;                      // the stub right of the handle
        double nr = 1.55 + 0.35 * P + 0.08 * (S - 1);  // half height of the bar
        double nz = 1.2 + 0.3 * P + 0.06 * S;           // half depth of the bar
        double bw = 3.6 + 1.2 * P + 0.3 * (S - 1);     // blade width along the bar
        double bd = 3.2 + 1.4 * P + 0.45 * (S - 1);    // how far the blade hangs below the bar
        double fl = 0.8 + 0.25 * S;                     // the edge flares forward
        double hr = 1.25 + 0.4 * P;
        handle(v(hx, -20, 0), v(hx, yh + 0.5, 0), hr, false);
        // like the vanilla hoe: once the tool is turned to the diagonal the bar runs straight left
        // from the top of the handle and the blade hangs down at its end
        double k = Math.sqrt(0.5);
        double[] d = v(-k, -k, 0), n = v(k, -k, 0);    // screen left, screen down
        double[] base = v(hx, yh, 0);
        double[][] barPoly = {pt(base, d, n, -st, -nr + 0.8), pt(base, d, n, -st + 0.8, -nr), pt(base, d, n, L + 0.8, -nr),
                pt(base, d, n, L + 0.8, nr), pt(base, d, n, -st + 0.8, nr), pt(base, d, n, -st, nr - 0.8)};
        Sh bar = plateBy(barPoly, (x, y) -> { double w = across(base, n, x, y) / nr; return nz * Math.sqrt(Math.max(0.3, 1 - 0.55 * w * w)); }, nz);
        double[][] bladePoly = {pt(base, d, n, L - bw, nr - 0.4), pt(base, d, n, L + 0.8, -nr), pt(base, d, n, L + 0.8 + fl, nr + bd),
                pt(base, d, n, L - bw + 0.5, nr + bd - 0.9)};
        double hb = nz * 0.85;
        Sh blade = plateBy(bladePoly, (x, y) -> hb + (0.5 - hb) * clamp((across(base, n, x, y) - nr + 0.4) / (bd + 0.4), 0, 1), hb);
        HEAD = U(bar, blade);
        fill(bar, (x, y, z) -> {
            double t = clamp((across(base, n, x, y) + nr) / (2 * nr), 0, 1);
            return t < 0.5 ? mix(T.a(), T.b(), t * 2) : mix(T.b(), T.c(), (t - 0.5) * 2);
        });
        fill(blade, (x, y, z) -> {
            double t = clamp((across(base, n, x, y) - nr) / bd, 0, 1);
            return t > 0.8 ? sh(T.a(), 1.05) : mix(T.b(), T.c(), t * 0.7);
        });
        // the socket round the top of the handle
        fill(E(base, nr + 0.7, nr + 0.7, nz + 0.5), (x, y, z) -> across(base, n, x, y) < -nr * 0.3 ? T.b() : T.c());
        PATH.clear();
        for (int i = 0; i <= 12; i++) {
            double[] p = pt(base, d, n, -st + (L + st) * i / 12.0, 0);
            PATH.add(new double[]{p[0], p[1], 0, nr});
        }
        TOP = pt(base, d, n, L * 0.5, -nr - 0.2);
        FACE = base;
        FACE_R = nr;
        JOINT = v(hx, yh - 1.41 * nr - 0.6, 0);
        TIPS.clear();
        TIPS.add(new double[][]{pt(base, d, n, L + 0.8 + fl, nr + bd), norm(add(n, mul(d, 0.6)))});
        TIPS.add(new double[][]{pt(base, d, n, L + 0.8, -nr), d});

        if (S >= 2) {
            collar(v(hx, JOINT[1] - 0.4, 0), hr + 1.0, 2.0, T.c());
            // bright cutting edge
            paint(and(blade, side(base, n, nr + bd - 1.3)), c(sh(T.a(), 1.15)));
        }
        if (S >= 3) {
            // a ridge along the top of the bar
            fill(C(pt(base, d, n, 0.5, -nr + 0.25), pt(base, d, n, L - 0.4, -nr + 0.25), 0.75, 0.5), accent(0.95));
            emblem(FACE, 1.1 + 0.4 * P + (S >= 5 ? 0.3 : 0), nz + 0.5);
        }
        if (T.gem() && S >= 2) { double[] q = pt(base, d, n, L - bw * 0.35, nr + bd * 0.4); stud(q[0], q[1], 0.9, T.g()); }
        if (S >= 4) {
            // the edge splits into two teeth
            double um = L - bw * 0.45 + 0.6, ew = nr + bd - 0.45;
            cut(prism(new double[][]{pt(base, d, n, um - 1.0, ew + 2), pt(base, d, n, um + 1.0, ew + 2), pt(base, d, n, um, ew - 1.7)}, -BIG, BIG));
            // a back spur off the stub
            double sl = 3.5 + 1.8 * P + (S - 4) * 1.2;
            double[] tip = pt(base, d, n, -st - sl, -1.6 - 0.5 * S);
            fill(tube(new double[][]{pt(base, d, n, -st + 0.6, -0.2), pt(base, d, n, -st - sl * 0.5, -0.6 - 0.2 * S), tip}, nr * 0.8, 0.35),
                    (x, y, z) -> across(base, d, x, y) < -st - sl * 0.6 ? sh(T.a(), 1.1) : T.b());
            TIPS.add(new double[][]{tip, norm(sub(tip, base))});
        }
        if (S >= 5) spike(TOP, mul(n, -1), 2.0 + 1.5 * P, 1.1, T.a());
    }

    static double[] pt(double[] base, double[] d, double[] n, double u, double w) { return add(base, add(mul(d, u), mul(n, w))); }

    /** How far (x, y) is from base along n. */
    static double across(double[] base, double[] n, double x, double y) { return (x - base[0]) * n[0] + (y - base[1]) * n[1]; }

    /** Everything at least `from` along n from base. */
    static Sh side(double[] base, double[] n, double from) {
        return new Sh(-BIG, -BIG, -BIG, BIG, BIG, BIG) {
            boolean in(double x, double y, double z) { return across(base, n, x, y) >= from; }
        };
    }

    /** A flat plate whose half depth at (x, y) is hz(x, y). */
    static Sh plateBy(double[][] poly, java.util.function.DoubleBinaryOperator hz, double maxHz) {
        Sh box = prism(poly, -maxHz, maxHz);
        return new Sh(box.x0, box.y0, -maxHz, box.x1, box.y1, maxHz) {
            boolean in(double x, double y, double z) { return Math.abs(z) <= hz.applyAsDouble(x, y) && inPoly(poly, x, y); }
        };
    }

    // ================================================================ rod
    static void rod() {
        double[] a = v(-2, -17, 0), b = v(-2, 16, 0);
        double tg = 0.32;
        double gr = 1.5 + 0.35 * P;
        double[] g1 = lerp(a, b, tg);
        handle(a, g1, gr, true);
        double r0 = 1.05 + 0.2 * P + 0.05 * S;
        Sh blank = C(g1, b, r0, 0.5);
        HEAD = blank;
        fill(blank, (x, y, z) -> {
            double t = clamp((y - g1[1]) / (b[1] - g1[1]), 0, 1);
            return mod(y, 7) < 0.9 && S >= 2 ? T.c() : t > 0.82 ? T.a() : mix(T.b(), T.a(), t * 0.6);
        });
        collar(g1, gr + 0.5, 1.8, S >= 3 ? T.g() : T.c());
        PATH.clear();
        for (int i = 0; i <= 12; i++) {
            double[] p = lerp(g1, b, i / 12.0);
            PATH.add(new double[]{p[0], p[1], 0, r0 + (0.5 - r0) * i / 12.0});
        }
        // the reel
        double R = 2.0 + 0.5 * P + 0.25 * (S - 1);
        double[] rc = add(lerp(a, b, 0.22), v(2.4 + R, 0, 0));
        fill(C(lerp(a, b, 0.22), rc, 0.9), T.c());
        double depth = 1.3 + 0.2 * S;
        fill(L(2, -depth, depth, k(R), k(R), k(rc[0]), k(rc[1])), (x, y, z) -> {
            double d = Math.hypot(x - rc[0], y - rc[1]);
            return d > R - 0.9 ? T.c() : S >= 4 && mod(Math.atan2(y - rc[1], x - rc[0]) * 6 / Math.PI, 2) < 0.6 ? T.g() : T.b();
        });
        fill(L(2, -depth - 0.7, depth + 0.7, k(R * 0.38), k(R * 0.38), k(rc[0]), k(rc[1])), S >= 3 ? T.g() : T.a());
        // crank
        double[] kn = add(rc, v(R * 0.55, R * 0.55, depth + 1.1));
        fill(C(add(rc, v(0, 0, depth + 0.8)), kn, 0.5), T.c());
        fill(ball(kn, 0.85), T.d());
        TOP = add(b, v(0, 0.5, 0));
        FACE = rc;
        FACE_R = depth;
        JOINT = g1;
        TIPS.clear();
        TIPS.add(new double[][]{b, norm(sub(b, a))});
        if (S >= 2) for (double t : new double[]{0.5, 0.66, 0.8, 0.92}) {
            double[] p = lerp(g1, b, (t - tg) / (1 - tg));
            fill(ball(add(p, v(1.1, -0.4, 0)), 0.75 + 0.1 * P), S >= 4 ? T.g() : T.c());
        }
        if (S >= 3) {
            // tip ornament
            if (S >= 5) glow = true;
            crystal(b, sub(b, a), 2.2 + 0.8 * P, 1.0, T.g(), sh(T.g(), 1.35));
            glow = false;
            emblem(rc, R * 0.32, depth + 0.6);
        }
        if (!CAST) {
            // the line and its lure hang from the tip (the game draws the cast line itself)
            double[] t0 = v(Math.floor(b[0]) + 0.5, Math.floor(b[1]) + 0.5, -0.5);
            double len = 12;
            double[] t1 = add(t0, v(len, -len, 0));
            fill(C(t0, t1, 0.6), LINE_C);
            double lr = 1.2 + 0.15 * S;
            double[] lp = add(t1, v(0.4, -lr * 0.8, 0));
            if (S >= 4) {
                if (S >= 5) glow = true;
                fill(E(lp, lr * 0.8, lr * 1.2, lr * 0.8), (x, y, z) -> y > lp[1] ? sh(T.g(), 1.25) : T.g());
                glow = false;
            } else {
                fill(ball(lp, lr), (x, y, z) -> y > lp[1] ? 0xF2F2F2 : 0xE53935);
            }
        }
    }

    // ================================================================ theme ornaments (tier IV and V; tier III for the later tools)
    static void ornaments() {
        int lvl = S >= 5 ? 2 : 1;
        boolean gl = S >= 5;
        boolean rod = KIND.equals("rod");
        switch (T.motif()) {
            case "rope" -> {
                fill(and(C(GA, GB, HR + 0.55), yBand(JOINT[1] - 2.6, JOINT[1] + 0.6)), wrap(0xC9A66B, 0x8A6A3A, 1.6, 0.7));
                if (lvl > 1) shell(add(JOINT, v(HR + 1.2, -2.5, 0)), 1.6, 0xF3D9C0, 0xC98B6B);
                for (double[][] t : TIPS) stud(t[0][0] - t[1][0] * 1.2, t[0][1] - t[1][1] * 1.2, 0.6, 0x8A6A3A);
            }
            case "coral" -> {
                int n = 1 + lvl;
                for (int i = 0; i < n; i++) {
                    double dx = (i - (n - 1) / 2.0) * 2.4;
                    double h = 4 + 1.5 * P + lvl;
                    double[] b0 = add(TOP, v(dx * 0.4, -0.5, 0)), b1 = add(TOP, v(dx, h * 0.5, 0)), b2 = add(TOP, v(dx * 1.5, h, 0));
                    fill(tube(new double[][]{b0, b1, b2}, 1.1, 0.55), (x, y, z) -> mix(T.g(), T.a(), clamp((y - TOP[1]) / h, 0, 1)));
                    fill(C(b1, add(b1, v(dx >= 0 ? 2.2 : -2.2, 1.8, 0)), 0.7, 0.45), T.a());
                    if (gl) glow = true;
                    fill(ball(b2, 0.9), gl ? glowCol(T.a()) : sh(T.a(), 1.1));
                    glow = false;
                }
            }
            case "kelp" -> {
                List<double[]> spiral = new ArrayList<>();
                for (int i = 0; i <= 24; i++) {
                    double t = i / 24.0, ang = t * Math.PI * 5;
                    double[] p = lerp(GA, GB, 0.15 + 0.8 * t);
                    spiral.add(v(p[0] + Math.cos(ang) * (HR + 0.6), p[1], Math.sin(ang) * (HR + 0.6)));
                }
                fill(tube(spiral.toArray(new double[0][]), 0.6, 0.6), 0x2E7D32);
                for (double[][] t : TIPS) {
                    double[] p = t[0];
                    fill(ribbon(new double[][]{p, add(p, v(0.8, -3, 0)), add(p, v(-0.4, -6 - lvl, 0))}, 0.9, 0.3, v(1, 0, 0), 1.0), 0x4CAF50);
                }
                if (gl) bubbles(4, 0xB9F6CA);
            }
            case "crystal", "shard" -> {
                boolean dark = T.motif().equals("shard");
                int base = dark ? 0x2A1B47 : T.c(), tip = dark ? T.g() : sh(T.a(), 1.1);
                if (gl) glow = !dark;
                int n = 2 + lvl;
                for (int i = 0; i < n; i++) {
                    double ang = Math.toRadians(-40 + 80.0 * i / (n - 1));
                    crystal(add(TOP, v(Math.sin(ang) * 1.5, -0.6, 0)), v(Math.sin(ang), Math.cos(ang), (i % 2 == 0 ? 0.25 : -0.25)),
                            3.2 + 1.6 * P + (i == n / 2 ? 1.5 : 0), 1.25, base, tip);
                }
                glow = false;
                for (double[][] t : TIPS) {
                    if (gl) glow = !dark;
                    crystal(t[0], t[1], 2.2 + P, 0.9, base, tip);
                    glow = false;
                }
                if (dark) runes(T.g(), gl);
            }
            case "ice" -> {
                for (int i = 0; i < 4 + 2 * lvl; i++) {
                    double[] p = at(0.12 + 0.76 * i / (3.0 + 2 * lvl));
                    if (!rod) {
                        if (gl) glow = true;
                        spike(v(p[0], p[1] - p[3] * 1.1 + 0.4, 0), v(0, -1, 0), 1.8 + (i % 2) * 1.4 + P, 0.9, 0xE8FBFF);
                        glow = false;
                    }
                }
                paint(HEAD, speck(c(0), 0xFFFFFF, 0.08, 11));
                if (rod) for (int i = 0; i < 3; i++) {
                    double[] p = at(0.3 + 0.25 * i);
                    spike(v(p[0], p[1], 0), v(0.7, -1, 0), 1.6, 0.7, 0xE8FBFF);
                }
                if (gl) for (double[][] t : TIPS) { glow = true; crystal(t[0], t[1], 2.4, 1.0, 0xB3E5FC, 0xFFFFFF); glow = false; }
            }
            case "pearl" -> {
                for (int i = 0; i < 3 + 2 * lvl; i++) {
                    double[] p = at(0.1 + 0.8 * i / (2.0 + 2 * lvl));
                    stud(p[0], p[1], 0.85, 0xF6F2FA);
                }
                if (gl) glow = true;
                fill(ball(add(TOP, v(0, 1.2, 0)), 1.7 + 0.3 * P), (x, y, z) -> y > TOP[1] + 1.6 ? 0xFFFFFF : 0xF8E1EC);
                glow = false;
            }
            case "gold" -> {
                fill(and(C(GA, GB, HR + 0.6), yBand(GA[1] + 2, GA[1] + 3.2)), GOLD);
                wings(GOLD, GOLD_D, 3.5 + 1.5 * lvl);
                if (gl) { glow = true; for (double[][] t : TIPS) fill(ball(t[0], 1.0), glowCol(T.g())); glow = false; }
            }
            case "trident" -> {
                double h = 4.5 + 1.5 * P + 1.2 * lvl;
                int tc = dist(GOLD, T.b()) < 140 ? 0x4DD0E1 : GOLD;   // a gold head gets an aqua trident
                fill(C(add(TOP, v(0, -1, 0)), add(TOP, v(0, h, 0)), 1.2, 0.25), tc);
                for (int s = -1; s <= 1; s += 2) {
                    fill(tube(new double[][]{add(TOP, v(0, 0.2, 0)), add(TOP, v(2.6 * s, 1.2, 0)), add(TOP, v(3.0 * s, h * 0.75, 0))}, 0.95, 0.25), tc);
                }
                if (gl) {
                    glow = true;
                    fill(ball(add(TOP, v(0, h, 0)), 0.8), glowCol(T.g()));
                    for (int s = -1; s <= 1; s += 2) fill(ball(add(TOP, v(3.0 * s, h * 0.75, 0)), 0.7), glowCol(T.g()));
                    glow = false;
                }
            }
            case "crown" -> {
                crown(add(TOP, v(0, -0.8, 0)), 0.62 + 0.12 * lvl);
                if (gl) bubbles(3, glowCol(T.g()));
            }
            case "lava" -> {
                if (gl) glow = true;
                paint(HEAD, cracks(gl ? 0xFF8F00 : 0xC43C00, 3.0, 0.55, 23));
                glow = false;
                for (int i = 0; i < 1 + lvl; i++) {
                    double[] p = at(0.25 + 0.5 * i / Math.max(1, lvl));
                    double[] base = v(p[0], p[1] + p[3] * 1.1 - 0.5, 0);
                    fill(C(base, add(base, v(0, 2.2 + P, 0)), 1.1, 0.6), 0x2B1B17);
                    if (gl) { glow = true; fill(ball(add(base, v(0, 2.5 + P, 0)), 0.7), 0xFFAB40); glow = false; }
                }
            }
            case "fang" -> {
                for (int i = 0; i < 3 + 2 * lvl; i++) {
                    double[] p = at(0.15 + 0.7 * i / (2.0 + 2 * lvl));
                    spike(v(p[0], p[1] - p[3] * (rod ? 0.6 : 1.1) + 0.4, 0), v(0, -1, 0), 1.6 + (i % 2) * 0.8 + P, 0.85, BONE);
                }
                if (gl) runes(T.g(), true);
            }
            case "rivet" -> {
                for (int i = 0; i < 4 + 2 * lvl; i++) {
                    double[] p = at(0.08 + 0.84 * i / (3.0 + 2 * lvl));
                    stud(p[0], p[1], 0.65, sh(T.c(), 0.8));
                }
                if (T.id().equals("sunken_bronze")) paint(HEAD, spots(c(0), 0x4DB6AC, 1.8, 0.68, 31));
                if (gl) { glow = true; fill(ball(add(TOP, v(0, 0.4, 0)), 1.0), glowCol(T.g())); glow = false; }
            }
            case "rune" -> {
                runes(T.g(), gl);
                for (int i = 0; i < 2 + 2 * lvl; i++) {
                    double[] p = at(0.1 + 0.8 * i / (1.0 + 2 * lvl));
                    stud(p[0], p[1], 0.6, 0x37474F);
                }
            }
            case "barnacle" -> {
                for (int i = 0; i < 3 + 2 * lvl; i++) {
                    double[] p = at(0.1 + 0.8 * i / (2.0 + 2 * lvl));
                    double side = i % 2 == 0 ? 1 : -1;
                    double z = surface(p[0], p[1], (int) side);
                    if (Double.isNaN(z)) continue;
                    double[] q = v(p[0], p[1] + (i % 3 - 1) * 0.8, z);
                    fill(C(q, add(q, v(0, 0, side * 1.4)), 1.25, 0.75), 0xD8D3C0);
                    fill(ball(add(q, v(0, 0, side * 1.5)), 0.5), gl && i == 0 ? 0xFFFFFF : 0x3A3530);
                }
                fill(and(C(GA, GB, HR + 0.7), yBand(GA[1] + 4, GA[1] + 6)), 0xBDB8A6);
            }
            case "bubble" -> bubbles(3 + 2 * lvl, gl ? 0xB2FFF0 : 0xE0FFF8);
            case "swirl" -> {
                for (double[][] t : TIPS) curl(t[0], t[1], 2.2 + 0.6 * lvl, gl);
                if (!rod) curl(TOP, v(0, 1, 0), 1.8 + 0.5 * lvl, gl);
            }
            case "moon" -> {
                double r = 2.1 + 0.3 * lvl;
                double[] f = FACE;
                if (gl) glow = true;
                fill(minus(E(f[0], f[1], f[2], r, r, FACE_R + 1.0), E(f[0] + r * 0.45, f[1] + r * 0.3, f[2], r * 0.85, r * 0.85, FACE_R + 2)), T.g());
                glow = false;
                paint(HEAD, speck(c(0), 0xFFFDE7, 0.06, 17));
            }
            case "gem" -> {
                for (int i = 0; i < 2 + 2 * lvl; i++) {
                    double[] p = at(0.12 + 0.76 * i / (1.0 + 2 * lvl));
                    if (gl) glow = true;
                    stud(p[0], p[1], 0.95, i % 2 == 0 ? T.g() : T.a());
                    glow = false;
                }
                wings(sh(T.b(), 1.1), T.c(), 2.5 + lvl);
            }
            case "tentacle" -> {
                List<double[]> sp = new ArrayList<>();
                for (int i = 0; i <= 22; i++) {
                    double t = i / 22.0, ang = t * Math.PI * 3.5;
                    double[] p = lerp(GB, GA, 0.05 + 0.75 * t);
                    sp.add(v(p[0] + Math.cos(ang) * (HR + 0.9), p[1], Math.sin(ang) * (HR + 0.9)));
                }
                fill(tube(sp.toArray(new double[0][]), 1.1 + 0.2 * lvl, 0.4), (x, y, z) -> hash((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), 3) < 0.12 ? 0xFFCDD2 : T.g());
                if (gl) for (double[][] t : TIPS) curl(t[0], t[1], 2.4, false);
            }
            case "shell" -> {
                shell(add(FACE, v(0, 0, FACE_R + 0.2)), 2.0 + 0.4 * lvl, T.a(), T.g());
                shell(add(FACE, v(0, 0, -FACE_R - 0.2)), 2.0 + 0.4 * lvl, T.a(), T.g());
                for (double[][] t : TIPS) fill(T(t[0], add(t[0], mul(t[1], 2.5)), add(t[0], v(0, 2.4, 0)), 1.0), T.g());
                if (gl) { glow = true; fill(ball(add(TOP, v(0, 1, 0)), 1.0), glowCol(T.g())); glow = false; }
            }
            case "storm" -> {
                for (int i = 0; i < lvl + 1; i++) {
                    double s = i % 2 == 0 ? 1 : -1;
                    double[] p = add(TOP, v(s * i * 1.2, -0.4, 0));
                    if (gl) glow = true;
                    fill(tube(new double[][]{p, add(p, v(1.6 * s, 2.2, 0)), add(p, v(-0.2 * s, 3.4, 0)), add(p, v(1.4 * s, 5.6 + P, 0))}, 0.75, 0.3), T.g());
                    glow = false;
                }
                paint(HEAD, (x, y, z) -> mod(x * 0.9 + mod(y, 3) * 1.4, 5) < 0.7 ? sh(T.g(), 0.85) : 0);
            }
            case "glowspots" -> {
                if (gl) glow = true;
                paint(HEAD, speck(c(0), T.g(), 0.12, 41));
                paint(C(GA, GB, HR + 1), speck(c(0), T.a(), 0.08, 43));
                glow = false;
                if (gl) bubbles(3, glowCol(T.g()));
            }
            case "eye" -> {
                double r = 1.9 + 0.35 * lvl;
                double[] f = FACE;
                fill(E(f[0], f[1], f[2], r + 0.8, r, FACE_R + 1.1), 0x14001F);
                if (gl) glow = true;
                fill(minus(E(f[0], f[1], f[2], r, r * 0.8, FACE_R + 1.4), E(f[0], f[1], f[2], r * 0.3, r * 0.75, FACE_R + 2)), T.g());
                glow = false;
                if (gl) for (double[][] t : TIPS) { glow = true; fill(ball(t[0], 0.9), glowCol(T.g())); glow = false; }
            }
            default -> { }
        }
    }

    /** Glowing rune lines over the head. */
    static void runes(int col, boolean gl) {
        if (gl) glow = true;
        paint(HEAD, cracks(gl ? glowCol(col) : sh(col, 0.7), 5.0, 0.32, 57));
        glow = false;
    }

    /** Little bubbles stuck round the top of the head. */
    static void bubbles(int n, int col) {
        for (int i = 0; i < n; i++) {
            double ang = Math.toRadians(-70 + 140.0 * i / Math.max(1, n - 1));
            double r = 0.7 + 0.35 * (i % 3);
            double[] p = add(TOP, v(Math.sin(ang) * (2.5 + i % 2), Math.cos(ang) * (1.2 + i % 3), (i % 2 == 0 ? 0.8 : -0.8)));
            if (col == 0xB2FFF0 || S >= 5) glow = true;
            fill(minus(ball(p, r), ball(add(p, v(0.3, 0.3, 0)), r * 0.45)), col);
            glow = false;
        }
    }

    /** A curling wave at p, curling out along d. */
    static void curl(double[] p, double[] d, double size, boolean gl) {
        double[] dn = norm(d), side = v(-dn[1], dn[0], 0);
        List<double[]> pts = new ArrayList<>();
        for (int i = 0; i <= 10; i++) {
            double t = i / 10.0, ang = t * Math.PI * 1.6, rr = size * (1 - 0.55 * t);
            pts.add(add(add(p, mul(dn, size * 0.5 + Math.sin(ang) * rr)), mul(side, (1 - Math.cos(ang)) * rr)));
        }
        if (gl) glow = true;
        fill(tube(pts.toArray(new double[0][]), 0.85, 0.35), gl ? glowCol(T.g()) : T.g());
        glow = false;
    }

    /** A scallop shell facing +z / -z (by where c sits). */
    static void shell(double[] c, double r, int light, int dark) {
        double th = 0.9;
        Sh fanS = and(E(c[0], c[1], c[2], r, r, th), above(c[1] - r * 0.25));
        fill(fanS, (x, y, z) -> mod(Math.atan2(y - c[1] + r * 0.3, x - c[0]) * 7 / Math.PI, 2) < 0.7 ? dark : light);
        fill(B(c[0] - 0.6, c[1] - r * 0.45, c[2] - th, c[0] + 0.6, c[1] - r * 0.15, c[2] + th), dark);
    }

    /** Swept wings at the joint, both sides. */
    static void wings(int col, int edge, double size) {
        double[] j = JOINT;
        for (int s = -1; s <= 1; s += 2) {
            double[] a = add(j, v(s * (HR + 0.4), 0.8, 0));
            double[] b = add(j, v(s * (HR + size), 1.6, 0));
            double[] c = add(j, v(s * (HR + size * 0.7), -size * 0.8, 0));
            fill(T(a, b, c, 1.2), (x, y, z) -> Math.abs(x - j[0]) > HR + size * 0.75 ? edge : col);
        }
    }

    // ================================================================ build one
    static void build(String kind, Theme t, int rank, int stage, boolean cast) {
        T = t; KIND = kind; RANK = rank; S = stage; CAST = cast;
        P = (rank * TIERS + stage - 1) / (double) (THEMES.size() * TIERS - 1);
        clear(kind + " " + t.id() + " " + stage);
        switch (kind) {
            case "pickaxe" -> pickaxe();
            case "hoe" -> hoe();
            default -> rod();
        }
        if (S >= 4 || (S >= 3 && rank >= 10)) ornaments();
        grain(0.06);
    }

    // ================================================================ display
    static double[][] rx(double d) { double a = Math.toRadians(d); return new double[][]{{1, 0, 0}, {0, Math.cos(a), -Math.sin(a)}, {0, Math.sin(a), Math.cos(a)}}; }
    static double[][] ry(double d) { double a = Math.toRadians(d); return new double[][]{{Math.cos(a), 0, Math.sin(a)}, {0, 1, 0}, {-Math.sin(a), 0, Math.cos(a)}}; }
    static double[][] rz(double d) { double a = Math.toRadians(d); return new double[][]{{Math.cos(a), -Math.sin(a), 0}, {Math.sin(a), Math.cos(a), 0}, {0, 0, 1}}; }
    /** Minecraft display rotation [x, y, z]: Rx * Ry * Rz (z applied first). */
    static double[][] rotXYZ(double[] r) { return mm(mm(rx(r[0]), ry(r[1])), rz(r[2])); }

    /** The GUI view: turned to the diagonal (z -45), then a little to the side and tipped forward to show the depth. */
    static final double[] GUI = {12, -24, -45};
    static final double[] FLAT = {0, 0, -45};

    /** Bounds of the filled voxels seen through rotation r, in model units: {minX, minY, minZ, maxX, maxY, maxZ}. */
    static double[] viewBounds(double[] r) {
        double[][] m = rotXYZ(r);
        double[] bb = {BIG, BIG, BIG, -BIG, -BIG, -BIG};
        for (int i = -G; i < G; i++) for (int j = -G; j < G; j++) for (int k = -G; k < G; k++) {
            if (V[at(i, j, k)] == 0) continue;
            // only voxels on the outside matter
            if (get(i + 1, j, k) != 0 && get(i - 1, j, k) != 0 && get(i, j + 1, k) != 0 && get(i, j - 1, k) != 0
                    && get(i, j, k + 1) != 0 && get(i, j, k - 1) != 0) continue;
            for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) for (int c = 0; c < 2; c++) {
                double[] q = ap(m, v((i + a) * 0.5, (j + b) * 0.5, (k + c) * 0.5));
                for (int n = 0; n < 3; n++) { bb[n] = Math.min(bb[n], q[n]); bb[n + 3] = Math.max(bb[n + 3], q[n]); }
            }
        }
        return bb;
    }

    static String tr(String name, double[] rot, double[] t, double s) {
        return "\"" + name + "\":{\"rotation\":[" + f(rot[0]) + "," + f(rot[1]) + "," + f(rot[2]) + "],\"translation\":[" + f(clamp(t[0], -80, 80)) + ","
                + f(clamp(t[1], -80, 80)) + "," + f(clamp(t[2], -80, 80)) + "],\"scale\":[" + f(s) + "," + f(s) + "," + f(s) + "]}";
    }

    /** Fitted so the whole tool shows in its slot (a little smaller at the low tiers, so the tiers grow in the menu too). */
    static String fitted(String name, double[] rot, double fill, double cap) {
        double[] bb = viewBounds(rot);
        double ext = Math.max(bb[3] - bb[0], bb[4] - bb[1]);
        double s = Math.min(cap, 16.0 / ext * fill);
        double[] c = v((bb[0] + bb[3]) / 2, (bb[1] + bb[4]) / 2, (bb[2] + bb[5]) / 2);
        return tr(name, rot, v(-c[0] * s, -c[1] * s, -c[2] * s), s);
    }

    static String display(boolean rod) {
        double fill = 0.84 + 0.04 * (S - 1);
        StringBuilder sb = new StringBuilder();
        sb.append(fitted("gui", GUI, fill, 2.0)).append(',');
        sb.append(fitted("fixed", v(0, 180, -45), 0.92, 1.2)).append(',');
        sb.append(fitted("ground", FLAT, 0.5, 0.6)).append(',');
        sb.append(tr("head", v(0, 180, -45), v(0, 13, 7), 1)).append(',');
        // the vanilla handheld / handheld_rod poses with the -45 turn folded into the z rotation
        double y = rod ? 90 : -90;
        double[] t3 = rod ? v(0, 4, 2.5) : v(0, 4, 0.5), t1 = rod ? v(0, 1.6, 0.8) : v(1.13, 3.2, 1.13);
        sb.append(tr("thirdperson_righthand", v(0, y, 10), t3, 0.85)).append(',');
        sb.append(tr("thirdperson_lefthand", v(0, -y, -10), t3, 0.85)).append(',');
        sb.append(tr("firstperson_righthand", v(0, y, -20), t1, 0.68)).append(',');
        sb.append(tr("firstperson_lefthand", v(0, -y, 20), t1, 0.68));
        return sb.toString();
    }

    static Model writeModel(Path ab, String key, boolean rod) throws Exception {
        Model m = model(0.5, v(0, 0, 0));
        png(ab.resolve("textures/item/" + key + ".png"), m.tex());
        write(ab.resolve("models/item/" + key + ".json"), "{\"textures\":{\"t\":\"abyssal:item/" + key + "\",\"particle\":\"abyssal:item/" + key
                + "\"},\"gui_light\":\"side\",\"display\":{" + display(rod) + "},\"elements\":[" + m.elements() + "]}");
        return m;
    }

    // ================================================================ preview render
    /** What the GUI shows: the grid seen through display rotation r (lit in view space). */
    static BufferedImage render(int size, double[] r, int margin) {
        double[][] m = rotXYZ(r);
        double[] right = m[0], up = m[1], cam = m[2];
        double minX = BIG, maxX = -BIG, minY = BIG, maxY = -BIG;
        for (int i = -G; i < G; i++) for (int j = -G; j < G; j++) for (int k = -G; k < G; k++) {
            if (V[at(i, j, k)] == 0) continue;
            for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) for (int d = 0; d < 2; d++) {
                double[] p = v(i + a, j + b, k + d);
                double sx = dot(p, right), sy = dot(p, up);
                minX = Math.min(minX, sx); maxX = Math.max(maxX, sx); minY = Math.min(minY, sy); maxY = Math.max(maxY, sy);
            }
        }
        double span = Math.max(maxX - minX, maxY - minY);
        double scale = (size - 2.0 * margin) / span;
        double cx = (minX + maxX) / 2, cy = (minY + maxY) / 2;
        int ss = 3;
        int[] col = new int[size * size];
        boolean[] solid = new boolean[size * size];
        for (int py = 0; py < size; py++) for (int px = 0; px < size; px++) {
            double sr = 0, sg = 0, sb = 0;
            int hits = 0;
            for (int a = 0; a < ss; a++) for (int b = 0; b < ss; b++) {
                double sx = cx + (px + (a + 0.5) / ss - size / 2.0) / scale;
                double sy = cy - (py + (b + 0.5) / ss - size / 2.0) / scale;
                double[] o = add(add(mul(right, sx), mul(up, sy)), mul(cam, 200));
                int[] h = cast(o, mul(cam, -1));
                if (h == null) continue;
                int id = at(h[0], h[1], h[2]);
                double[] n = v(0, 0, 0);
                n[h[3]] = h[4];
                double[] nv = ap(m, n);
                double shade = GL[id] ? 1.08 : clamp(0.62 + 0.3 * nv[1] + 0.2 * nv[2] - 0.08 * nv[0], 0.4, 1.0);
                int vc = V[id];
                sr += r(vc) * shade; sg += g(vc) * shade; sb += b(vc) * shade;
                hits++;
            }
            if (hits * 2 >= ss * ss) {
                solid[py * size + px] = true;
                col[py * size + px] = rgb(sr / hits, sg / hits, sb / hits);
            }
        }
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int py = 0; py < size; py++) for (int px = 0; px < size; px++) {
            int id = py * size + px;
            if (solid[id]) img.setRGB(px, py, 0xFF000000 | col[id]);
        }
        return img;
    }

    record Cell(String label, BufferedImage main, BufferedImage alt) {}

    static void sheets(Path dir, String name, List<List<Cell>> rows, int per) throws Exception {
        Files.createDirectories(dir);
        int cw = 150, ch = 128;
        for (int sheet = 0; sheet * per < rows.size(); sheet++) {
            List<List<Cell>> part = rows.subList(sheet * per, Math.min(rows.size(), (sheet + 1) * per));
            int cols = part.stream().mapToInt(List::size).max().orElse(1);
            BufferedImage img = new BufferedImage(cols * cw, part.size() * ch, BufferedImage.TYPE_INT_RGB);
            Graphics2D gr = img.createGraphics();
            gr.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            gr.setColor(new Color(0x2B2D36));
            gr.fillRect(0, 0, img.getWidth(), img.getHeight());
            gr.setFont(new Font("SansSerif", Font.PLAIN, 10));
            for (int r = 0; r < part.size(); r++) for (int c = 0; c < part.get(r).size(); c++) {
                Cell cell = part.get(r).get(c);
                int x = c * cw, y = r * ch;
                gr.setColor(new Color(0x8B8B8B));
                gr.fillRect(x + 3, y + 3, 96, 96);
                gr.drawImage(cell.main(), x + 3, y + 3, 96, 96, null);
                gr.setColor(new Color(0x3A3C48));
                gr.fillRect(x + 101, y + 3, 46, 46);
                gr.drawImage(cell.alt(), x + 101, y + 3, 46, 46, null);
                gr.setColor(Color.WHITE);
                gr.drawString(cell.label(), x + 3, y + 114);
            }
            gr.dispose();
            javax.imageio.ImageIO.write(img, "png", dir.resolve(name + (sheet + 1) + ".png").toFile());
        }
    }

    // ================================================================ main
    public static void main(String[] args) throws Exception {
        Path work = Path.of(args[0]), root = Path.of(args[1]);
        Path project = root.toAbsolutePath().getParent();
        Path preview = null;
        String only = null;
        boolean big = java.util.Arrays.asList(args).contains("--big");
        for (int i = 2; i + 1 < args.length; i++) {
            if (args[i].equals("--preview")) preview = Path.of(args[i + 1]);
            if (args[i].equals("--only")) only = args[i + 1];
        }
        Path ab = work.resolve("assets/abyssal");
        StringBuilder legacy = new StringBuilder();
        int models = 0, boxes = 0, most = 0;
        String mostName = "";
        // --only takes a comma list of themes and/or tools
        java.util.Set<String> picks = only == null ? java.util.Set.of() : java.util.Set.of(only.split(","));
        boolean pickKinds = picks.contains("pickaxe") || picks.contains("hoe") || picks.contains("rod");
        boolean pickThemes = THEMES.stream().anyMatch(t -> picks.contains(t.id()));
        for (String kind : KINDS) {
            if (pickKinds && !picks.contains(kind)) continue;
            boolean rod = kind.equals("rod");
            List<List<Cell>> rows = new ArrayList<>();
            for (int rank = 0; rank < THEMES.size(); rank++) {
                Theme t = THEMES.get(rank);
                if (pickThemes && !picks.contains(t.id())) continue;
                List<Cell> row = new ArrayList<>();
                for (int stage = 1; stage <= TIERS; stage++) {
                    String name = "tool3d/" + t.id() + "_" + kind + "_" + stage;
                    build(kind, t, rank, stage, false);
                    Model m = writeModel(ab, name, rod);
                    models++;
                    boxes += m.boxes();
                    if (m.boxes() > most) { most = m.boxes(); mostName = name; }
                    if (preview != null && big) {
                        png(preview.resolve("big/" + t.id() + "_" + kind + "_" + stage + ".png"), render(256, GUI, 6));
                        png(preview.resolve("big/" + t.id() + "_" + kind + "_" + stage + "_flat.png"), render(256, FLAT, 6));
                    }
                    if (preview != null) row.add(new Cell(t.id() + " " + ToolGenRoman.of(stage) + " (" + m.boxes() + "b " + m.tex().getWidth() + "px)",
                            render(96, GUI, 3), render(46, FLAT, 2)));
                    if (rod) {
                        build(kind, t, rank, stage, true);
                        Model mc = writeModel(ab, name + "_cast", true);
                        models++;
                        boxes += mc.boxes();
                        write(ab.resolve("items/" + name + ".json"), "{\"model\":{\"type\":\"minecraft:condition\",\"property\":\"minecraft:fishing_rod/cast\","
                                + "\"on_true\":{\"type\":\"minecraft:model\",\"model\":\"abyssal:item/" + name + "_cast\"},"
                                + "\"on_false\":{\"type\":\"minecraft:model\",\"model\":\"abyssal:item/" + name + "\"}}}");
                        legacy.append("abyssal:").append(name).append('|').append("abyssal:item/").append(name).append('|').append("abyssal:item/").append(name).append("_cast\n");
                    } else {
                        write(ab.resolve("items/" + name + ".json"), "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"abyssal:item/" + name + "\"}}");
                        legacy.append("abyssal:").append(name).append('|').append("abyssal:item/").append(name).append("|\n");
                    }
                }
                if (!row.isEmpty()) rows.add(row);
            }
            if (preview != null && !rows.isEmpty()) sheets(preview, kind, rows, 7);
        }
        Files.writeString(work.resolve("tool3d-legacy.txt"), legacy.toString());
        if (only == null) {
            StringBuilder looks = new StringBuilder();
            looks.append("# Made by resourcepack/pets/ToolGen.java together with the resource pack - don't edit by hand.\n")
                    .append("# tools.yml models that have a 3D model per tier: abyssal:<theme>_<tool> -> abyssal:tool3d/<theme>_<tool>_<tier 1-5>\n")
                    .append("tiers: ").append(TIERS).append('\n')
                    .append("staged:\n");
            for (String kind : KINDS) for (Theme t : THEMES) looks.append("  - \"abyssal:").append(t.id()).append('_').append(kind).append("\"\n");
            Files.writeString(project.resolve("src/main/resources/tool-looks.yml"), looks.toString());
        }
        System.out.println("Tools 3D: " + models + " models (" + boxes + " boxes, most " + mostName + " " + most + ")");
    }

    static final class ToolGenRoman {
        static String of(int n) { return switch (n) { case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; default -> "V"; }; }
    }
}
