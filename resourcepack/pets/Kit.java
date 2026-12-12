import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/** 20B: creature building blocks for the pet models (fish, whales, crabs, birds, little people ...). Models face -z. */
public class Kit extends Vox {

    /** Camera directions for the icons (from the model toward the camera). */
    static final double[] SIDE = {-0.84, 0.42, -0.40}, FRONT = {-0.45, 0.30, -0.85}, HIGH = {-0.7, 0.62, -0.45};

    static DoubleUnaryOperator sc(DoubleUnaryOperator f, double s) { return t -> f.applyAsDouble(t) * s; }

    /** A point turned about a pivot (same rotation as R()). */
    static double[] rp(double[] p, double[] pivot, double yaw, double pitch, double roll) { return add(pivot, ap(rot(yaw, pitch, roll), sub(p, pivot))); }

    /** A flat oval (flipper, ear) at c on +x and its mirror: a long (x), b deep (z), th thick, swept back and drooped (degrees). */
    static Sh flap(double[] c, double a, double b, double th, double sweep, double droop) { return M(flap1(c, a, b, th, sweep, droop)); }
    static Sh flap1(double[] c, double a, double b, double th, double sweep, double droop) { return R(E(c, a, th, b), c, -sweep, 0, -droop); }

    /** A flat ribbon along a path, half-width w0 -> w1 across the side direction. */
    static Sh ribbon(double[][] pts, double w0, double w1, double[] side, double th) {
        List<double[]> p = spline(pts, 4);
        double[] sd = norm(side);
        List<Sh> q = new ArrayList<>();
        for (int i = 0; i + 1 < p.size(); i++) {
            double wa = w0 + (w1 - w0) * i / (p.size() - 1.0), wb = w0 + (w1 - w0) * (i + 1) / (p.size() - 1.0);
            q.add(Q(sub(p.get(i), mul(sd, wa)), add(p.get(i), mul(sd, wa)), add(p.get(i + 1), mul(sd, wb)), sub(p.get(i + 1), mul(sd, wb)), th));
        }
        return U(q.toArray(new Sh[0]));
    }

    static void line2(double[] a, double[] b, int rgb) {
        line(a, b, v(1, 0, 0), rgb, 0.5);
        line(mx(a), mx(b), v(-1, 0, 0), rgb, 0.5);
    }

    /** A black eye ball (protected) with a glint. */
    static void eyeBall(double[] c, double r, double[] look) {
        fill(ball(c, r), EYE);
        protect(ball(c, r + 0.01));
        double[] d = norm(look);
        mark(add(c, add(mul(d, r * 0.5), v(0, r * 0.45, 0))), d, 0.5, WHITE);
    }

    // ---------------------------------------------------------------- patterns
    /** Voronoi cells (scales, shell plates): border where cells meet, each cell tinted a little. */
    static Pt cells(Pt base, int border, double size, double w, int seed, double tint) {
        return (x, y, z) -> {
            double fx = x / size, fy = y / size, fz = z / size;
            int xi = (int) Math.floor(fx), yi = (int) Math.floor(fy), zi = (int) Math.floor(fz);
            double d1 = 99, d2 = 99, best = 0;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) for (int c = -1; c <= 1; c++) {
                int cx = xi + a, cy = yi + b, cz = zi + c;
                double px = cx + hash(cx, cy, cz, seed), py = cy + hash(cx, cy, cz, seed + 1), pz = cz + hash(cx, cy, cz, seed + 2);
                double d = Math.sqrt((px - fx) * (px - fx) + (py - fy) * (py - fy) + (pz - fz) * (pz - fz));
                if (d < d1) { d2 = d1; d1 = d; best = hash(cx, cy, cz, seed + 3); }
                else if (d < d2) d2 = d;
            }
            if ((d2 - d1) * size < w) return border;
            int col = base.at(x, y, z);
            return col == 0 ? 0 : sh(col, 1 + (best - 0.5) * tint);
        };
    }
    /** Only the cell borders (for paint: cracks, veins). */
    static Pt cracks(int border, double size, double w, int seed) {
        Pt p = cells((a, b, e) -> 1, -1, size, w, seed, 0);
        return (x, y, z) -> p.at(x, y, z) == -1 ? border : 0;
    }
    /** Only above y0 (else left alone). */
    static Pt over(Pt p, double y0) { return (x, y, z) -> y > y0 ? p.at(x, y, z) : 0; }
    /** Logarithmic spiral bands seen from the side (snail shells), centred at (cy, cz). */
    static Pt spiral(double cy, double cz, int a, int b, double k, double width) {
        return (x, y, z) -> {
            double ang = Math.atan2(y - cy, z - cz), rr = Math.max(0.4, Math.hypot(y - cy, z - cz));
            double s = ang / (2 * Math.PI) + Math.log(rr) / Math.log(k);
            s -= Math.floor(s);
            return s < width ? b : a;
        };
    }

    // ---------------------------------------------------------------- paths
    static double[] nearest(List<double[]> path, double x, double y, double z) {
        double best = 1e18;
        int bi = 0;
        for (int i = 0; i < path.size(); i++) {
            double[] p = path.get(i);
            double d = (p[0] - x) * (p[0] - x) + (p[1] - y) * (p[1] - y) + (p[2] - z) * (p[2] - z);
            if (d < best) { best = d; bi = i; }
        }
        double[] p = path.get(bi);
        return new double[]{bi / (double) (path.size() - 1), p[0], p[1], p[2]};
    }
    /** Countershading for a curved body: belly colour under the local centre line. */
    static Pt pathCs(double[][] pts, int back, int belly) {
        List<double[]> path = spline(pts, 24);
        return (x, y, z) -> {
            double[] n = nearest(path, x, y, z);
            return mix(belly, back, clamp((y - n[2]) / 2.0 + 0.7, 0, 1));
        };
    }
    /** Rings around a curved body. */
    static Pt pathBands(double[][] pts, Pt base, int band, double count, double width) {
        List<double[]> path = spline(pts, 24);
        return (x, y, z) -> {
            double[] n = nearest(path, x, y, z);
            double m = (n[0] * count) % 1;
            return m < width ? band : base.at(x, y, z);
        };
    }
    static double[] tangent(double[][] pts, double t) {
        return norm(sub(along(pts, Math.min(1, t + 0.02)), along(pts, Math.max(0, t - 0.02))));
    }
    /** Cone spikes along the top of a tube body. */
    static void spikes(double[][] pts, double t0, double t1, int n, double h, double r0, double r1, int col) {
        for (int i = 0; i < n; i++) {
            double t = t0 + (t1 - t0) * i / Math.max(1, n - 1);
            double[] p = along(pts, t), tan = tangent(pts, t);
            double r = r0 + (r1 - r0) * t, hh = h * (1 - 0.55 * t);
            double[] base = add(p, v(0, r * 0.6, 0));
            fill(C(base, add(add(base, v(0, hh + r * 0.4, 0)), mul(tan, hh * 0.7)), Math.max(0.85, r * 0.3), 0.3), col);
        }
    }
    /** A fin running along the top of a tube body. */
    static void ridge(double[][] pts, double t0, double t1, double h, double r0, double r1, Pt col) {
        int n = 30;
        for (int i = 0; i < n; i++) {
            double ta = t0 + (t1 - t0) * i / n, tb = t0 + (t1 - t0) * (i + 1) / n;
            double[] a = along(pts, ta), b = along(pts, tb);
            double ra = r0 + (r1 - r0) * ta, rb = r0 + (r1 - r0) * tb;
            double ha = h * Math.sin(Math.PI * (i + 0.0) / n) + 0.6, hb = h * Math.sin(Math.PI * (i + 1.0) / n) + 0.6;
            under(Q(add(a, v(0, ra * 0.5, 0)), add(b, v(0, rb * 0.5, 0)), add(b, v(0, rb + hb, 0)), add(a, v(0, ra + ha, 0)), 1.4), col);
        }
    }

    // ================================================================ fish
    /** A fish (nose at -L/2, tail tip at +L/2). tail: 0 forked, 1 rounded, 2 tall crescent, 3 fan. Returns the head top. */
    static double[] fish(double L, double H, double W, int back, int belly, int fin, int tail, boolean dorsal) {
        double z0 = -L / 2, z1 = L * 0.27, zt = L / 2;
        fill(Lz(z0, z1, sc(sp(0.34, 0.8, 1.0, 0.92, 0.62, 0.26), W / 2), sc(sp(0.45, 0.86, 1.0, 0.9, 0.58, 0.28), H / 2), k(0)), cs(back, belly, -H * 0.1));
        Pt fp = gz(fin, sh(fin, 0.8), z1 - 2, zt);
        double r = z1 - 1.5;
        switch (tail) {
            case 0 -> {
                under(T(v(0, 0, r), v(0, H * 0.62, zt), v(0, H * 0.06, zt - L * 0.08)), fp);
                under(T(v(0, 0, r), v(0, -H * 0.62, zt), v(0, -H * 0.06, zt - L * 0.08)), fp);
            }
            case 1 -> under(E(0, 0, (r + zt) / 2, 1.0, H * 0.44, (zt - r) / 2), fp);
            case 2 -> {
                under(T(v(0, 0, r), v(0, H * 0.85, zt), v(0, H * 0.25, zt - L * 0.04)), fp);
                under(T(v(0, 0, r), v(0, -H * 0.85, zt), v(0, -H * 0.25, zt - L * 0.04)), fp);
            }
            default -> under(fan(1.4, v(0, 0, r), v(0, H * 0.55, zt - 1.5), v(0, H * 0.25, zt), v(0, -H * 0.25, zt), v(0, -H * 0.55, zt - 1.5)), fp);
        }
        if (dorsal) under(fan(1.4, v(0, H * 0.3, z0 + L * 0.3), v(0, H * 0.8, z0 + L * 0.42), v(0, H * 0.68, z0 + L * 0.6), v(0, H * 0.3, z0 + L * 0.68)), fp);
        under(T(v(0, -H * 0.3, z0 + L * 0.56), v(0, -H * 0.66, z0 + L * 0.64), v(0, -H * 0.22, z0 + L * 0.72)), fp);
        fill(M(T(v(W * 0.36, -H * 0.14, z0 + L * 0.3), v(W * 0.72, -H * 0.4, z0 + L * 0.47), v(W * 0.4, -H * 0.04, z0 + L * 0.45))), fp);
        eyes(v(W * 0.3, H * 0.1, z0 + L * 0.14), Math.max(1.3, H * 0.1), v(1, 0.15, -0.3));
        line(v(-W * 0.14, -H * 0.12, z0), v(W * 0.14, -H * 0.12, z0), v(0, -0.2, -1), sh(belly, 0.45), 0.5);
        return v(0, H * 0.45, z0 + L * 0.22);
    }

    /** A shark: pointed snout, tall dorsal, crescent tail with the bigger top lobe. */
    static double[] shark(double L, double H, double W, int back, int belly, int fin) {
        double z0 = -L / 2, z1 = L * 0.3, zt = L / 2;
        fill(Lz(z0, z1, sc(sp(0.2, 0.62, 0.92, 1.0, 0.85, 0.55, 0.26), W / 2), sc(sp(0.24, 0.66, 0.95, 1.0, 0.85, 0.55, 0.28), H / 2),
                sc(sp(-0.05, 0, 0, 0, 0.02, 0.06, 0.1), H / 2)), cs(back, belly, -H * 0.14));
        under(fan(1.4, v(0, H * 0.36, z0 + L * 0.34), v(0, H * 1.05, z0 + L * 0.5), v(0, H * 0.4, z0 + L * 0.56)), c(fin));
        under(T(v(0, H * 0.1, z1 - 2.5), v(0, H * 0.98, zt), v(0, H * 0.22, zt - L * 0.07)), c(fin));
        under(T(v(0, -H * 0.05, z1 - 2.5), v(0, -H * 0.58, zt - L * 0.05), v(0, -H * 0.08, zt - L * 0.09)), c(fin));
        under(T(v(0, H * 0.26, z0 + L * 0.68), v(0, H * 0.52, z0 + L * 0.74), v(0, H * 0.22, z0 + L * 0.76)), c(fin));
        under(T(v(0, -H * 0.24, z0 + L * 0.66), v(0, -H * 0.5, z0 + L * 0.72), v(0, -H * 0.2, z0 + L * 0.75)), c(fin));
        fill(M(T(v(W * 0.32, -H * 0.2, z0 + L * 0.3), v(W * 0.98, -H * 0.62, z0 + L * 0.47), v(W * 0.36, -H * 0.12, z0 + L * 0.43))), c(fin));
        for (int i = 0; i < 3; i++) {
            double z = z0 + L * (0.22 + i * 0.03);
            line2(v(W * 0.45, H * 0.16, z), v(W * 0.45, -H * 0.14, z + 0.6), sh(back, 0.65));
        }
        eyes(v(W * 0.3, H * 0.1, z0 + L * 0.12), 1.3, v(1, 0.25, -0.4));
        line(v(-W * 0.22, -H * 0.28, z0 + L * 0.09), v(W * 0.22, -H * 0.28, z0 + L * 0.09), v(0, -1, -0.5), sh(belly, 0.35), 0.5);
        return v(0, H * 0.5, z0 + L * 0.24);
    }

    /** Whale / dolphin / manatee. fluke: true = whale flukes, false = round paddle. Returns the head top. */
    static double[] whale(double L, double H, double W, int back, int belly, double bellyY, boolean fluke, double dorsal) {
        double z0 = -L / 2, z1 = L * 0.33, zt = L / 2;
        fill(Lz(z0, z1, sc(sp(0.55, 0.9, 1.0, 0.92, 0.66, 0.36, 0.2), W / 2), sc(sp(0.62, 0.94, 1.0, 0.9, 0.62, 0.34, 0.2), H / 2),
                sc(sp(-0.05, 0, 0.02, 0.04, 0.08, 0.12, 0.14), H / 2)), cs(back, belly, bellyY));
        double yt = H * 0.07;
        if (fluke) fill(M(T(v(0, yt, z1 - 3), v(W * 0.82, yt + 0.6, zt), v(W * 0.12, yt, zt - 1.5), 1.6)), c(back));
        else fill(E(0, yt, (z1 + zt) / 2, W * 0.42, 1.2, (zt - z1) / 2 + 1.5), c(back));
        fill(flap(v(W * 0.55, -H * 0.22, z0 + L * 0.26), W * 0.32, L * 0.08, 0.9, 30, 30), c(sh(back, 0.9)));
        if (dorsal > 0) under(T(v(0, H * 0.35, z0 + L * 0.5), v(0, H * 0.35 + dorsal, z0 + L * 0.6), v(0, H * 0.3, z0 + L * 0.66)), c(back));
        eyes(v(W * 0.4, -H * 0.02, z0 + L * 0.15), Math.max(1.3, H * 0.08), v(1, 0, -0.25));
        return v(0, H * 0.5, z0 + L * 0.25);
    }

    /** A ray (manta: head fins). Flat, wide, long thin tail. */
    static double[] ray(double span, double len, int top, int bottom, boolean manta) {
        double hz = len / 2;
        Pt p = cs(top, bottom, 0.2);
        fill(E(0, 0.4, 0, span * 0.16, 2.8, hz * 0.85), p);
        fill(M(R(T(v(2, 0, -hz * 0.78), v(span / 2, 0, hz * 0.06), v(2, 0, hz * 0.7), 2.2), v(2, 0, 0), 0, 0, 9)), p);
        fill(M(R(T(v(2, 0.3, -hz * 0.6), v(span * 0.34, 0.3, hz * 0.0), v(2, 0.3, hz * 0.5), 3.4), v(2, 0, 0), 0, 0, 5)), p);
        if (manta) fill(M(C(v(3.8, 0, -hz * 0.78), v(4.2, -1.4, -hz * 1.02), 1.3, 0.8)), c(top));
        fill(C(v(0, 0.3, hz * 0.7), v(0, 1.6, hz + 7.5), 0.9, 0.62), c(top));
        eyes(v(span * 0.13, 1.4, -hz * 0.62), 1.2, v(1, 0.5, -0.4));
        line(v(-2.4, -1.4, -hz * 0.84), v(2.4, -1.4, -hz * 0.84), v(0, -0.4, -1), sh(bottom, 0.45), 0.5);
        return v(0, 3.2, -hz * 0.3);
    }

    /** Eel / serpent body through pts (head end first), coloured with countershading. */
    static void serpent(double[][] pts, double r0, double r1, Pt skin) { fill(tube(pts, r0, r1), skin); }

    /** A dragon / eel head centred at p, looking along -z. */
    static void dragonHead(double[] p, double s, int skin, int belly, int horn, int eyeC, boolean horns, boolean glowEyes) {
        fill(E(p, 3.5 * s, 3.1 * s, 4.1 * s), cs(skin, belly, p[1] - 1.2 * s));
        fill(E(add(p, v(0, -0.5 * s, -4.3 * s)), 2.5 * s, 2.0 * s, 3.4 * s), cs(skin, belly, p[1] - 1.4 * s));
        fill(E(add(p, v(0, -2.1 * s, -3.0 * s)), 2.2 * s, 1.0 * s, 3.6 * s), belly);
        if (horns) fill(M(tube(new double[][]{add(p, v(1.8 * s, 2.2 * s, 1.0 * s)), add(p, v(2.7 * s, 4.2 * s, 3.4 * s)), add(p, v(3.0 * s, 5.0 * s, 6.6 * s))}, 0.95 * s, 0.3)), horn);
        boolean g0 = glow;
        glow = glowEyes;
        eyes(add(p, v(2.4 * s, 1.0 * s, -1.8 * s)), Math.max(1.3, 1.25 * s), v(1, 0.45, -0.5), eyeC, WHITE);
        glow = g0;
        mark(add(p, v(1.1 * s, 0.9 * s, -7.4 * s)), v(0.2, 0.5, -1), 0.5, sh(skin, 0.4));
        mark(add(p, v(-1.1 * s, 0.9 * s, -7.4 * s)), v(-0.2, 0.5, -1), 0.5, sh(skin, 0.4));
        line2(add(p, v(2.0 * s, -1.4 * s, -6.8 * s)), add(p, v(2.7 * s, -1.2 * s, -1.6 * s)), sh(skin, 0.35));
    }

    /** A simple eel head (no horns). */
    static void eelHead(double[] p, double s, int skin, int belly, int eyeC, boolean glowEyes) {
        fill(E(p, 3.2 * s, 3.0 * s, 4.6 * s), cs(skin, belly, p[1] - 0.8 * s));
        fill(E(add(p, v(0, -1.6 * s, -0.8 * s)), 2.8 * s, 1.6 * s, 4.2 * s), belly);
        boolean g0 = glow;
        glow = glowEyes;
        eyes(add(p, v(2.1 * s, 1.1 * s, -2.2 * s)), 1.3, v(1, 0.4, -0.6), eyeC, WHITE);
        glow = g0;
        line2(add(p, v(1.6 * s, -0.8 * s, -4.4 * s)), add(p, v(2.6 * s, -0.7 * s, -0.8 * s)), sh(skin, 0.35));
    }

    // ================================================================ crustaceans, molluscs
    /** A crab, feet on y = 0. bigClaw 1: the right claw is huge. Returns the shell top. */
    static double[] crab(double w, int shell, int under, int claw, int bigClaw) {
        double h = w * 0.36, cy = h * 0.5 + 3.2;
        fill(E(0, cy, 0, w / 2, h / 2, w * 0.36), cs(shell, under, cy - h * 0.15));
        int legC = sh(shell, 0.85);
        for (int i = 0; i < 3; i++) {
            double z = -w * 0.08 + i * w * 0.13;
            fill(M(tube(new double[][]{v(w * 0.38, cy - 0.5, z), v(w * 0.6, cy + 1.8, z + 0.6 + i), v(w * 0.72, 0.6, z + 1.5 + i * 1.4)}, 1.2, 0.75)), legC);
        }
        for (int s = -1; s <= 1; s += 2) {
            double big = bigClaw == 1 && s == 1 ? 1.7 : 1.0;
            double[] sh0 = v(s * w * 0.3, cy, -w * 0.22), elbow = v(s * w * 0.46, cy + 0.5, -w * 0.38), cl = v(s * w * 0.42, cy + 1.2 * big, -w * 0.5 - 1.2 * big);
            fill(tube(new double[][]{sh0, elbow, cl}, 1.3 * big, 1.4 * big), claw);
            fill(E(cl, 2.3 * big, 2.0 * big, 2.6 * big), claw);
            double[] tip = add(cl, v(0, 0, -3.2 * big));
            fill(C(add(cl, v(0, 0.9 * big, -1.6 * big)), add(tip, v(0, 1.2 * big, -0.6 * big)), 1.0 * big, 0.55), claw);
            fill(C(add(cl, v(0, -0.9 * big, -1.6 * big)), add(tip, v(0, -0.8 * big, 0)), 0.9 * big, 0.5), sh(claw, 0.9));
        }
        for (int s = -1; s <= 1; s += 2) {
            fill(C(v(s * 2.2, cy + h * 0.3, -w * 0.25), v(s * 2.6, cy + h * 0.5 + 3, -w * 0.29), 0.7), sh(shell, 0.8));
            eyeBall(v(s * 2.6, cy + h * 0.5 + 3.6, -w * 0.29), 1.4, v(0.2 * s, 0.2, -1));
        }
        line(v(-1.6, cy - 0.6, -w * 0.36), v(1.6, cy - 0.6, -w * 0.36), v(0, 0, -1), sh(under, 0.5), 0.5);
        return v(0, cy + h / 2, 0);
    }

    /** A curled shrimp floating around y = 0. */
    static double[] shrimp(double s, int body, int band, int legC) {
        double[][] p = {v(0, 2.5 * s, -9 * s), v(0, 4 * s, -4.5 * s), v(0, 4 * s, 0), v(0, 2.2 * s, 5 * s), v(0, -1 * s, 8 * s), v(0, -4.5 * s, 7.5 * s)};
        fill(tube(p, 3.8 * s, 1.6 * s, 0.82, 1), pathBands(p, cs(body, sh(body, 1.15), 1.5 * s), band, 6, 0.16));
        fill(E(0, 3.4 * s, -9 * s, 3.4 * s, 3.4 * s, 4.4 * s), cs(body, sh(body, 1.15), 2 * s));
        fill(C(v(0, 5 * s, -12 * s), v(0, 6.4 * s, -16.5 * s), 0.9 * s, 0.62), sh(body, 0.85));
        double[] e = p[p.length - 1];
        fill(fan(1.4, e, add(e, v(-3.4 * s, -2.2 * s, -0.8 * s)), add(e, v(0, -3.6 * s, -1.6 * s)), add(e, v(3.4 * s, -2.2 * s, -0.8 * s))), sh(body, 0.9));
        for (int i = 0; i < 5; i++) {
            double[] q = along(p, 0.08 + i * 0.09);
            fill(M(tube(new double[][]{add(q, v(1.4 * s, -2.4 * s, 0)), add(q, v(2.6 * s, -5.2 * s, -0.4 * s)), add(q, v(2.4 * s, -6.6 * s, -1.2 * s))}, 0.7, 0.62)), legC);
        }
        fill(M(tube(new double[][]{v(1 * s, 4.4 * s, -12 * s), v(3 * s, 8.4 * s, -15 * s), v(5.4 * s, 10.6 * s, -10 * s), v(6.4 * s, 9.6 * s, -2 * s)}, 0.65, 0.62)), legC);
        fill(M(C(v(1.4 * s, 4.6 * s, -11.4 * s), v(2.6 * s, 5.6 * s, -12.4 * s), 0.7)), body);
        eyeBall(v(2.9 * s, 5.9 * s, -12.6 * s), Math.max(1.1, 1.2 * s), v(0.4, 0.2, -1));
        eyeBall(v(-2.9 * s, 5.9 * s, -12.6 * s), Math.max(1.1, 1.2 * s), v(-0.4, 0.2, -1));
        return v(0, 7.4 * s, -8 * s);
    }

    /** An octopus: big round head over 8 curling arms, floats around y = 0. */
    static double[] octo(double R, int skin, int dark, int sucker, double armLen, boolean glowSuckers) {
        fill(R(E(0, R * 0.75, R * 0.25, R * 0.86, R * 1.05, R * 0.92), v(0, 0, 0), 0, -14, 0), spots(cs(skin, sh(skin, 1.15), R * 0.2), dark, R * 0.3, 0.68, 7));
        fill(E(0, 0, 0, R * 0.82, R * 0.55, R * 0.82), skin);
        for (int a = 0; a < 8; a++) {
            double t = Math.toRadians(a * 45 + 22.5), dx = Math.sin(t), dz = -Math.cos(t);
            double L = armLen;
            double[][] p = {v(dx * R * 0.5, -R * 0.2, dz * R * 0.5), v(dx * R * 0.95, -R * 0.55, dz * R * 0.95), v(dx * R * (0.95 + 0.35 * L), -R * (0.6 + 0.35 * L), dz * R * (0.95 + 0.35 * L)),
                    v(dx * R * (1.05 + 0.6 * L), -R * (0.45 + 0.3 * L), dz * R * (1.05 + 0.6 * L)), v(dx * R * (0.95 + 0.62 * L), -R * (0.2 + 0.25 * L), dz * R * (0.95 + 0.62 * L))};
            fill(tube(p, R * 0.3, R * 0.08), skin);
            boolean g0 = glow;
            glow = glowSuckers;
            for (double s = 0.2; s < 0.85; s += 0.16) mark(along(p, s), v(0, -1, 0), 0.6, sucker);
            glow = g0;
        }
        eyes(v(R * 0.42, R * 0.32, -R * 0.68), Math.max(1.5, R * 0.18), v(0.5, 0.1, -1));
        line(v(-R * 0.18, -R * 0.02, -R * 0.8), v(R * 0.18, -R * 0.02, -R * 0.8), v(0, 0, -1), sh(skin, 0.5), 0.5);
        return v(0, R * 1.8, R * 0.15);
    }

    /** An upright squid: pointed mantle with fins on top, big eyes, arms hanging. */
    static double[] squid(double s, int skin, int finC, int armC) {
        fill(Ly(-1 * s, 15 * s, sc(sp(0.92, 1.0, 0.92, 0.7, 0.38, 0.08), 4.8 * s), sc(sp(0.92, 1.0, 0.92, 0.7, 0.38, 0.08), 4.6 * s), k(0)), gy(skin, sh(skin, 1.12), 0, 15 * s));
        fill(M(fan(1.4, v(1.5 * s, 14.5 * s, 0.3), v(7.2 * s, 11 * s, 0.6), v(6.4 * s, 9.2 * s, 0.6), v(2.2 * s, 7 * s, 0.3))), finC);
        fill(E(0, -2.2 * s, 0, 4.4 * s, 3.4 * s, 4.4 * s), skin);
        for (int a = 0; a < 8; a++) {
            double t = Math.toRadians(a * 45 + 22.5), dx = Math.sin(t), dz = -Math.cos(t);
            double L = a % 2 == 0 ? 1 : 0.85;
            fill(tube(new double[][]{v(dx * 2.4 * s, -4 * s, dz * 2.4 * s), v(dx * 3.2 * s, -8 * s * L, dz * 3.2 * s), v(dx * 3.0 * s, -11.5 * s * L, dz * 3.0 * s),
                    v(dx * 3.8 * s, -13.5 * s * L, dz * 3.8 * s)}, 1.25 * s, 0.62), armC);
        }
        for (int sd = -1; sd <= 1; sd += 2) {
            fill(tube(new double[][]{v(sd * 1.2 * s, -4 * s, -1.5 * s), v(sd * 1.6 * s, -10 * s, -2 * s), v(sd * 1.2 * s, -15 * s, -2.5 * s)}, 0.8 * s, 0.65), armC);
            fill(E(sd * 1.2 * s, -16.2 * s, -2.5 * s, 1.3 * s, 1.9 * s, 1.3 * s), sh(armC, 0.9));
        }
        eyes(v(3.0 * s, -1.6 * s, -3.0 * s), Math.max(1.5, 1.8 * s), v(0.7, 0, -1));
        return v(0, 15 * s, 0);
    }

    /** A sea turtle (flippers, floats) or land turtle (legs, feet on y = 0). */
    static double[] turtle(int shellC, int plate, int skin, int bellyC, boolean sea) {
        double y = sea ? 0 : 4.5;
        fill(and(E(0, y + 1.2, 0, 9.8, 7.2, 12), above(y - 0.4)), cells(gy(sh(shellC, 0.85), sh(shellC, 1.1), y, y + 7), plate, 4.2, 0.9, 11, 0.12));
        fill(E(0, y + 0.1, 0, 10.4, 1.6, 12.8), c(sh(shellC, 0.75)));
        fill(E(0, y - 0.8, 0, 8.6, 2, 11), bellyC);
        fill(C(v(0, y + 0.6, -9), v(0, y + 1.6, -12.5), 2.8, 2.6), skin);
        fill(E(0, y + 2.2, -15, 3.6, 3.2, 4.2), spots(c(skin), sh(skin, 0.8), 1.6, 0.64, 9));
        if (sea) {
            fill(flap(v(10.5, y - 0.6, -6.5), 7, 2.8, 1.0, 38, 22), skin);
            fill(flap(v(7.5, y - 0.6, 9.5), 3.8, 2.0, 0.9, -30, 12), skin);
        } else {
            for (double z : new double[]{-7, 7}) fill(M(C(v(7, y, z), v(7.6, 0.8, z), 2.1, 2.3)), skin);
        }
        fill(C(v(0, y, 11.5), v(0, y - 0.5, 14), 1.2, 0.62), skin);
        eyes(v(2.6, y + 3.2, -16.6), 1.3, v(1, 0.2, -0.6));
        line(v(-1.6, y + 1.2, -19), v(1.6, y + 1.2, -19), v(0, 0, -1), sh(skin, 0.45), 0.5);
        return v(0, y + 8.2, -1);
    }

    /** A frog sitting (feet on y = 0). Returns the head top. */
    static double[] frog(int skin, int bellyC, int spot) {
        fill(R(E(0, 5.8, 1.8, 6.8, 5.6, 7.6), v(0, 5.8, 1.8), 0, 24, 0), cs(skin, bellyC, 4.5));
        fill(E(0, 9.2, -4.2, 7.2, 4.6, 5.6), cs(skin, bellyC, 8.2));
        fill(M(E(6.0, 3.6, 4.2, 2.8, 3.2, 5.2)), skin);
        fill(M(E(6.6, 0.8, -0.8, 2.3, 0.9, 4.2)), sh(skin, 0.9));
        fill(M(C(v(4.2, 5.5, -5.5), v(4.6, 0.9, -6.6), 1.3, 1.2)), skin);
        fill(M(E(4.8, 0.7, -7.6, 1.8, 0.7, 1.8)), sh(skin, 0.9));
        paint(and(behind(-1), above(5)), spots(c(0), spot, 2.4, 0.67, 13));
        for (int s = -1; s <= 1; s += 2) {
            fill(ball(v(s * 3.9, 13.0, -5.0), 2.6), skin);
            mark(v(s * 4.2, 13.6, -7.5), v(0.25 * s, 0.25, -1), 1.6, EYE);
            mark(v(s * 3.6, 14.6, -7.2), v(0, 0.4, -1), 0.5, WHITE);
        }
        line(v(-4.5, 8.1, -9.6), v(4.5, 8.1, -9.6), v(0, 0, -1), sh(skin, 0.4), 0.5);
        mark(v(-5.2, 8.6, -9.0), v(-0.4, 0, -1), 0.5, sh(skin, 0.4));
        mark(v(5.2, 8.6, -9.0), v(0.4, 0, -1), 0.5, sh(skin, 0.4));
        return v(0, 15.5, -4);
    }

    /** A snail (foot on y = 0). shell: 0 round spiral, 1 spiky conch. */
    static double[] snail(int bodyC, int sole, int shell, Pt shellPaint, int lip) {
        fill(Lz(-12, 10, sc(sp(0.7, 0.9, 1.0, 0.95, 0.7, 0.35), 3.8), sc(sp(0.8, 1.0, 1.0, 0.9, 0.6, 0.3), 2.6), k(2.6)), cs(bodyC, sole, 1.4));
        fill(C(v(0, 3, -9), v(0, 6.2, -11.2), 2.7, 2.4), bodyC);
        fill(M(C(v(1.2, 7.6, -11.2), v(2.6, 12.4, -12.6), 0.7, 0.65)), bodyC);
        eyeBall(v(2.7, 12.9, -12.7), 1.3, v(0.3, 0.2, -1));
        eyeBall(v(-2.7, 12.9, -12.7), 1.3, v(-0.3, 0.2, -1));
        fill(M(C(v(1.0, 4.8, -12.6), v(2.0, 3.6, -15), 0.65, 0.62)), bodyC);
        line(v(-1, 4.6, -14), v(1, 4.6, -14), v(0, 0, -1), sh(bodyC, 0.5), 0.5);
        if (shell == 0) {
            fill(E(0, 10.5, 2.5, 5.4, 7.6, 7.6), shellPaint);
            paint(and(E(0, 10.5, 2.5, 5.6, 7.8, 7.8), and(frontOf(-2), below(7))), lip);
            return v(0, 18, 2.5);
        }
        fill(R(E(0, 9.5, 1.5, 6.2, 6.0, 8.4), v(0, 9.5, 1.5), 0, -15, 0), shellPaint);
        fill(tube(new double[][]{v(0, 11, 5), v(0, 14, 9.5), v(0, 15.6, 13.6)}, 4.6, 0.65), shellPaint);
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(200 + i * 28);
            double[] b = v(Math.cos(a) * 5.4, 13.6, 2 + Math.sin(a) * 7.0);
            fill(C(b, add(b, v(Math.cos(a) * 1.4, 2.8, Math.sin(a) * 1.4)), 1.0, 0.3), shellPaint);
        }
        paint(and(E(0, 9.5, 1.5, 6.4, 6.2, 8.6), and(frontOf(-3), below(9))), lip);
        return v(0, 16, 4);
    }

    /** A clam with its lid open by open degrees. Returns the top of the lid. */
    static double[] clam(double w, Pt shellP, int innerC, int mantleC, double open) {
        double hz = w * 0.4, ly = 4.5;
        double[] hinge = v(0, ly, hz - 0.5);
        fill(and(E(0, ly, 0, w / 2, 5, hz), below(ly + 0.01)), shellP);
        Sh lid = and(E(0, ly, 0, w / 2, 4.2, hz), above(ly));
        fill(R(lid, hinge, 0, open, 0), shellP);
        paint(R(and(E(0, ly, 0, w / 2 - 0.4, 4.4, hz - 0.4), B(-BIG, ly, -BIG, BIG, ly + 0.9, BIG)), hinge, 0, open, 0), innerC);
        fill(and(E(0, ly + 0.4, 0, w / 2 - 1.2, 1.8, hz - 1.2), above(ly)), mantleC);
        return rp(v(0, ly + 4.2, 0), hinge, 0, open, 0);
    }

    // ================================================================ birds and beasts
    /**
     * A bird. fly: wings spread, legs tucked (floats); else standing on y = 0. beak: 0 pointed, 1 duck bill, 2 hooked, 3 pelican.
     * Returns the head top.
     */
    static double[] bird(double s, int body, int bellyC, int wingC, int tipC, int beakC, int legC, boolean fly, int beak) {
        double y = fly ? 0 : 6.2 * s;
        fill(R(E(0, y, 1.5 * s, 4.6 * s, 4.4 * s, 6.6 * s), v(0, y, 1.5 * s), 0, fly ? 0 : -18, 0), cs(body, bellyC, y - 1.4 * s));
        double[] h = fly ? v(0, y + 2.6 * s, -7.2 * s) : v(0, y + 5.6 * s, -4.2 * s);
        fill(C(v(0, y + 1 * s, -2 * s), h, 3.0 * s, 2.8 * s), cs(body, bellyC, h[1] - 2.5 * s));
        fill(ball(h, 3.5 * s), cs(body, bellyC, h[1] - 1.6 * s));
        switch (beak) {
            case 1 -> fill(E(add(h, v(0, -0.9 * s, -3.9 * s)), 2.0 * s, 0.9 * s, 2.5 * s), beakC);
            case 2 -> {
                fill(tube(new double[][]{add(h, v(0, 0.4 * s, -2.6 * s)), add(h, v(0, 0.3 * s, -4.6 * s)), add(h, v(0, -1.3 * s, -5.6 * s)), add(h, v(0, -2.6 * s, -4.8 * s))}, 1.7 * s, 0.65), beakC);
                fill(E(add(h, v(0, -1.6 * s, -3.4 * s)), 1.2 * s, 0.9 * s, 1.2 * s), sh(beakC, 0.6));
            }
            case 3 -> {
                fill(C(add(h, v(0, -0.2 * s, -2.8 * s)), add(h, v(0, -0.9 * s, -11.5 * s)), 1.2 * s, 0.8 * s, 1.25, 0.7), beakC);
                fill(E(add(h, v(0, -2.2 * s, -7 * s)), 1.3 * s, 1.7 * s, 4.2 * s), sh(beakC, 1.15));
            }
            default -> fill(C(add(h, v(0, -0.4 * s, -2.8 * s)), add(h, v(0, -1.0 * s, -6.6 * s)), 1.3 * s, 0.65, 1.1, 0.8), beakC);
        }
        eyes(add(h, v(2.2 * s, 0.9 * s, -1.4 * s)), Math.max(1.3, 0.95 * s), v(1, 0.2, -0.6));
        if (fly) {
            under(fan(1.4, v(0, y + 0.5 * s, 5.5 * s), v(3.2 * s, y + 0.8 * s, 11 * s), v(0, y + 0.8 * s, 12 * s), v(-3.2 * s, y + 0.8 * s, 11 * s)), c(wingC));
            Pt wp = (px, py, pz) -> mix(wingC, tipC, clamp((Math.abs(px) - 10 * s) / (5 * s), 0, 1));
            fill(M(fan(1.6, v(3 * s, y + 1.2 * s, -3.4 * s), v(9 * s, y + 3.6 * s, -3.6 * s), v(16 * s, y + 4.6 * s, -1.2 * s), v(17 * s, y + 4.2 * s, 2.4 * s), v(9 * s, y + 2.6 * s, 3.6 * s), v(3 * s, y + 1 * s, 4.6 * s))), wp);
        } else {
            under(fan(1.4, v(0, y + 0.6 * s, 6 * s), v(2.6 * s, y + 2 * s, 10.5 * s), v(-2.6 * s, y + 2 * s, 10.5 * s)), c(tipC));
            fill(M(R(E(4.3 * s, y + 0.8 * s, 2.6 * s, 1.3 * s, 3.4 * s, 5.8 * s), v(4.3 * s, y + 0.8 * s, 2.6 * s), 0, -18, 0)), gz(wingC, tipC, 3 * s, 9 * s));
            fill(M(C(v(1.6 * s, y - 3 * s, 2 * s), v(1.8 * s, 0.8, 1.6 * s), 0.75 * s, 0.7)), legC);
            fill(M(fan(1.4, v(1.8 * s, 0.6, 1.6 * s), v(3.2 * s, 0.6, -1.6 * s), v(0.4 * s, 0.6, -1.6 * s))), legC);
        }
        return add(h, v(0, 3.4 * s, 0));
    }

    /** A small cartoon person standing on y = 0 (big head). Returns the head top. legs false: no legs (robes, tails). */
    static double[] chibi(int skin, int shirt, int pants, int shoe, int hair, boolean legs) {
        if (legs) {
            fill(M(C(v(1.7, 1.2, 0), v(1.7, 5.2, 0), 1.6)), pants);
            fill(M(E(1.8, 1.0, -0.5, 1.7, 1.1, 2.2)), shoe);
        }
        fill(Ly(4.5, 12, sp(3.6, 4.0, 4.2, 3.8), sp(2.6, 2.9, 3.0, 2.7), k(0)), shirt);
        fill(M(C(v(4.0, 10.8, 0), v(5.4, 6.8, -0.8), 1.3, 1.2)), shirt);
        fill(M(ball(v(5.5, 6.2, -1.0), 1.4)), skin);
        fill(E(0, 16.6, 0, 5.7, 5.3, 5.1), skin);
        if (hair != 0) fill(and(E(0, 17.2, 0.6, 6.0, 5.6, 5.5), U(above(18.8), behind(1.2))), hair);
        eyes(v(2.1, 16.4, -4.6), 1.3, v(0.25, 0, -1));
        line(v(-0.9, 13.8, -5), v(0.9, 13.8, -5), v(0, 0, -1), sh(skin, 0.55), 0.5);
        return v(0, 21.9, 0);
    }

    /** A fish tail for merfolk (from the waist down), floating. */
    static void merTail(Pt scales, int fin) {
        fill(tube(new double[][]{v(0, 5.5, 0), v(0, 1.5, 1), v(0, -2.5, 3), v(0, -4.5, 7), v(0, -4, 11)}, 3.7, 1.2), scales);
        fill(M(fan(1.4, v(0, -4, 10.5), v(5.2, -3.2, 14.5), v(2.6, -4, 15.5), v(0, -4, 13))), fin);
    }

    /** A horse-fish: horse head, neck and front legs, curling fish tail. */
    static double[] hippo(int skin, int bellyC, int mane, int fin, int hoof) {
        fill(E(0, 2, -4, 4.6, 5, 5.6), cs(skin, bellyC, 0.5));
        fill(C(v(0, 5, -6), v(0, 10, -9), 3.3, 2.6), skin);
        fill(R(E(0, 11.8, -12, 2.8, 3.0, 4.6), v(0, 11.8, -12), 0, 28, 0), skin);
        fill(E(0, 10.2, -15.4, 2.3, 2.3, 2.6), sh(skin, 1.08));
        fill(M(C(v(1.4, 14.2, -10.2), v(1.6, 16.4, -9.6), 0.85, 0.4)), skin);
        fill(fan(1.4, v(0, 14.4, -10.6), v(0, 11, -5.4), v(0, 7, -2.8), v(0, 6, 0.5), v(0, 10.5, -4.2), v(0, 15.6, -8.8)), mane);
        for (int s = -1; s <= 1; s += 2) {
            fill(tube(new double[][]{v(s * 2.6, -1, -6.5), v(s * 3.1, -5, -8.2), v(s * 2.8, -8, -7.2)}, 1.45, 1.1), skin);
            fill(fan(1.4, v(s * 2.8, -7.4, -7.0), v(s * 4.6, -10.4, -9.2), v(s * 1.2, -10.4, -9.6)), fin);
            fill(ball(v(s * 2.8, -8.2, -7.4), 1.3), hoof);
        }
        double[][] tail = {v(0, 1, 0), v(0, -0.5, 5), v(0, 1.6, 10), v(0, 5, 13), v(0, 8, 12)};
        fill(tube(tail, 4.0, 1.2), cs(skin, bellyC, -1));
        fill(fan(1.4, v(0, 8, 12), v(0, 12.5, 10.5), v(0, 11, 15.5), v(0, 7.5, 14.5)), fin);
        fill(fan(1.4, v(0, 3, 3), v(0, 6.5, 6.5), v(0, 4, 8)), fin);
        eyes(v(2.3, 12.6, -12.4), 1.3, v(1, 0.2, -0.3));
        mark(v(1.0, 10.8, -17.8), v(0.2, 0, -1), 0.5, sh(skin, 0.4));
        mark(v(-1.0, 10.8, -17.8), v(-0.2, 0, -1), 0.5, sh(skin, 0.4));
        return v(0, 15, -12);
    }
}
