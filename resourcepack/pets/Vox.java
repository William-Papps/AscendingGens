import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleUnaryOperator;

/**
 * 20B: a small voxel modelling kit for PetGen. A model is built in a 56x56x56 grid of voxels (half a model unit each),
 * centred on the item's middle (model 8,8,8). Shapes fill or repaint voxels; the finished grid is greedy-meshed into
 * Minecraft item-model boxes with one texture per model (one pixel per voxel face), and ray-cast into a GUI icon.
 * Models face -Z (the item display entity turns them to face where the entity looks).
 */
public class Vox {

    // ================================================================ grid
    static final int G = 28, N = 2 * G;
    static final int[] V = new int[N * N * N];          // ARGB, 0 = empty
    static final boolean[] GL = new boolean[N * N * N]; // glows in the dark
    static final boolean[] PR = new boolean[N * N * N]; // protected (eyes, mouths): fill / paint skip it
    static boolean glow;                                // fills / paints made while this is true glow
    static String current = "";
    static boolean clipped;

    static int at(int i, int j, int k) { return ((i + G) * N + (j + G)) * N + (k + G); }
    static boolean inside(int i, int j, int k) { return i >= -G && i < G && j >= -G && j < G && k >= -G && k < G; }
    static int get(int i, int j, int k) { return inside(i, j, k) ? V[at(i, j, k)] : 0; }

    static void clear(String name) {
        Arrays.fill(V, 0);
        Arrays.fill(GL, false);
        Arrays.fill(PR, false);
        glow = false;
        clipped = false;
        current = name;
    }

    // ================================================================ vectors
    static double[] v(double x, double y, double z) { return new double[]{x, y, z}; }
    static double[] add(double[] a, double[] b) { return v(a[0] + b[0], a[1] + b[1], a[2] + b[2]); }
    static double[] sub(double[] a, double[] b) { return v(a[0] - b[0], a[1] - b[1], a[2] - b[2]); }
    static double[] mul(double[] a, double s) { return v(a[0] * s, a[1] * s, a[2] * s); }
    static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    static double[] cross(double[] a, double[] b) { return v(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]); }
    static double len(double[] a) { return Math.sqrt(dot(a, a)); }
    static double[] norm(double[] a) { double l = len(a); return l < 1e-9 ? v(0, 1, 0) : mul(a, 1 / l); }
    static double[] lerp(double[] a, double[] b, double t) { return v(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t); }
    static double[] mx(double[] a) { return v(-a[0], a[1], a[2]); }
    static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

    // ================================================================ shapes
    /** A solid: a test for voxel centres plus a bounding box (voxel units). */
    abstract static class Sh {
        final double x0, y0, z0, x1, y1, z1;
        Sh(double x0, double y0, double z0, double x1, double y1, double z1) {
            this.x0 = x0; this.y0 = y0; this.z0 = z0; this.x1 = x1; this.y1 = y1; this.z1 = z1;
        }
        abstract boolean in(double x, double y, double z);
    }

    static final double BIG = 1000;

    /** Ellipsoid. */
    static Sh E(double cx, double cy, double cz, double rx, double ry, double rz) {
        return new Sh(cx - rx, cy - ry, cz - rz, cx + rx, cy + ry, cz + rz) {
            boolean in(double x, double y, double z) {
                double a = (x - cx) / rx, b = (y - cy) / ry, c = (z - cz) / rz;
                return a * a + b * b + c * c <= 1;
            }
        };
    }
    static Sh E(double[] c, double rx, double ry, double rz) { return E(c[0], c[1], c[2], rx, ry, rz); }
    static Sh ball(double[] c, double r) { return E(c[0], c[1], c[2], r, r, r); }

    /** Axis-aligned box (by voxel centres). */
    static Sh B(double x0, double y0, double z0, double x1, double y1, double z1) {
        double ax = Math.min(x0, x1), bx = Math.max(x0, x1), ay = Math.min(y0, y1), by = Math.max(y0, y1), az = Math.min(z0, z1), bz = Math.max(z0, z1);
        return new Sh(ax, ay, az, bx, by, bz) {
            boolean in(double x, double y, double z) { return x >= ax && x <= bx && y >= ay && y <= by && z >= az && z <= bz; }
        };
    }

    /** Tapered capsule from a (radius ra) to b (radius rb); the cross-section is stretched by sx, sy. */
    static Sh C(double[] a, double[] b, double ra, double rb, double sx, double sy) {
        double r = Math.max(ra, rb) * Math.max(1, Math.max(sx, sy));
        double[] ab = sub(b, a);
        double ll = Math.max(1e-9, dot(ab, ab));
        return new Sh(Math.min(a[0], b[0]) - r, Math.min(a[1], b[1]) - r, Math.min(a[2], b[2]) - r,
                Math.max(a[0], b[0]) + r, Math.max(a[1], b[1]) + r, Math.max(a[2], b[2]) + r) {
            boolean in(double x, double y, double z) {
                double t = clamp(((x - a[0]) * ab[0] + (y - a[1]) * ab[1] + (z - a[2]) * ab[2]) / ll, 0, 1);
                double dx = (x - a[0] - ab[0] * t) / sx, dy = (y - a[1] - ab[1] * t) / sy, dz = z - a[2] - ab[2] * t;
                double rr = ra + (rb - ra) * t;
                return dx * dx + dy * dy + dz * dz <= rr * rr;
            }
        };
    }
    static Sh C(double[] a, double[] b, double ra, double rb) { return C(a, b, ra, rb, 1, 1); }
    static Sh C(double[] a, double[] b, double r) { return C(a, b, r, r, 1, 1); }

    /** A smooth tube through the points (Catmull-Rom), radius going r0 -> r1. */
    static Sh tube(double[][] pts, double r0, double r1) { return tube(pts, r0, r1, 1, 1); }
    static Sh tube(double[][] pts, double r0, double r1, double sx, double sy) {
        List<double[]> path = spline(pts, 6);
        List<Sh> parts = new ArrayList<>();
        for (int i = 0; i + 1 < path.size(); i++) {
            double ta = i / (double) (path.size() - 1), tb = (i + 1) / (double) (path.size() - 1);
            parts.add(C(path.get(i), path.get(i + 1), r0 + (r1 - r0) * ta, r0 + (r1 - r0) * tb, sx, sy));
        }
        return U(parts.toArray(new Sh[0]));
    }

    static List<double[]> spline(double[][] p, int steps) {
        List<double[]> out = new ArrayList<>();
        if (p.length < 3) { out.addAll(Arrays.asList(p)); return out; }
        for (int i = 0; i + 1 < p.length; i++) {
            double[] p0 = p[Math.max(0, i - 1)], p1 = p[i], p2 = p[i + 1], p3 = p[Math.min(p.length - 1, i + 2)];
            for (int s = 0; s < steps; s++) {
                double t = s / (double) steps, t2 = t * t, t3 = t2 * t;
                double[] q = new double[3];
                for (int k = 0; k < 3; k++) {
                    q[k] = 0.5 * (2 * p1[k] + (-p0[k] + p2[k]) * t + (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * t2 + (-p0[k] + 3 * p1[k] - 3 * p2[k] + p3[k]) * t3);
                }
                out.add(q);
            }
        }
        out.add(p[p.length - 1]);
        return out;
    }

    /** Points along the same spline a tube uses (for placing things on a body). */
    static double[] along(double[][] pts, double t) {
        List<double[]> path = spline(pts, 6);
        double f = clamp(t, 0, 1) * (path.size() - 1);
        int i = (int) Math.min(path.size() - 2, Math.floor(f));
        return lerp(path.get(i), path.get(i + 1), f - i);
    }

    /** A triangle th thick. */
    static Sh T(double[] a, double[] b, double[] c, double th) {
        double h = th / 2;
        return new Sh(Math.min(a[0], Math.min(b[0], c[0])) - h, Math.min(a[1], Math.min(b[1], c[1])) - h, Math.min(a[2], Math.min(b[2], c[2])) - h,
                Math.max(a[0], Math.max(b[0], c[0])) + h, Math.max(a[1], Math.max(b[1], c[1])) + h, Math.max(a[2], Math.max(b[2], c[2])) + h) {
            boolean in(double x, double y, double z) {
                double[] q = closestOnTri(v(x, y, z), a, b, c);
                double dx = x - q[0], dy = y - q[1], dz = z - q[2];
                return dx * dx + dy * dy + dz * dz <= h * h;
            }
        };
    }
    static Sh T(double[] a, double[] b, double[] c) { return T(a, b, c, 1.4); }
    /** A flat quad (a b c d in order) th thick. */
    static Sh Q(double[] a, double[] b, double[] c, double[] d, double th) { return U(T(a, b, c, th), T(a, c, d, th)); }
    /** A fan of triangles from the first point (a flat polygon). */
    static Sh fan(double th, double[]... p) {
        Sh[] s = new Sh[p.length - 2];
        for (int i = 1; i + 1 < p.length; i++) s[i - 1] = T(p[0], p[i], p[i + 1], th);
        return U(s);
    }

    static double[] closestOnTri(double[] p, double[] a, double[] b, double[] c) {
        double[] ab = sub(b, a), ac = sub(c, a), ap = sub(p, a);
        double d1 = dot(ab, ap), d2 = dot(ac, ap);
        if (d1 <= 0 && d2 <= 0) return a;
        double[] bp = sub(p, b);
        double d3 = dot(ab, bp), d4 = dot(ac, bp);
        if (d3 >= 0 && d4 <= d3) return b;
        double vc = d1 * d4 - d3 * d2;
        if (vc <= 0 && d1 >= 0 && d3 <= 0) return add(a, mul(ab, d1 / (d1 - d3)));
        double[] cp = sub(p, c);
        double d5 = dot(ab, cp), d6 = dot(ac, cp);
        if (d6 >= 0 && d5 <= d6) return c;
        double vb = d5 * d2 - d1 * d6;
        if (vb <= 0 && d2 >= 0 && d6 <= 0) return add(a, mul(ac, d2 / (d2 - d6)));
        double va = d3 * d6 - d5 * d4;
        if (va <= 0 && (d4 - d3) >= 0 && (d5 - d6) >= 0) return add(b, mul(sub(c, b), (d4 - d3) / ((d4 - d3) + (d5 - d6))));
        double den = 1 / (va + vb + vc);
        return add(a, add(mul(ab, vb * den), mul(ac, vc * den)));
    }

    /**
     * A body of revolution-ish along an axis: at each point t (0..1) from s0 to s1 its cross-section is an ellipse with
     * half-widths ra(t), rb(t), shifted by ca(t), cb(t). axis 2 (z): a = x, b = y.  axis 1 (y): a = x, b = z.  axis 0 (x): a = z, b = y.
     */
    static Sh L(int axis, double s0, double s1, DoubleUnaryOperator ra, DoubleUnaryOperator rb, DoubleUnaryOperator ca, DoubleUnaryOperator cb) {
        double maxA = 0, maxB = 0, minCa = 1e9, maxCa = -1e9, minCb = 1e9, maxCb = -1e9;
        for (int i = 0; i <= 64; i++) {
            double t = i / 64.0;
            maxA = Math.max(maxA, ra.applyAsDouble(t)); maxB = Math.max(maxB, rb.applyAsDouble(t));
            minCa = Math.min(minCa, ca.applyAsDouble(t)); maxCa = Math.max(maxCa, ca.applyAsDouble(t));
            minCb = Math.min(minCb, cb.applyAsDouble(t)); maxCb = Math.max(maxCb, cb.applyAsDouble(t));
        }
        double lo = Math.min(s0, s1), hi = Math.max(s0, s1);
        double aLo = minCa - maxA, aHi = maxCa + maxA, bLo = minCb - maxB, bHi = maxCb + maxB;
        double[] bb = switch (axis) {
            case 2 -> new double[]{aLo, bLo, lo, aHi, bHi, hi};
            case 1 -> new double[]{aLo, lo, bLo, aHi, hi, bHi};
            default -> new double[]{lo, bLo, aLo, hi, bHi, aHi};
        };
        return new Sh(bb[0], bb[1], bb[2], bb[3], bb[4], bb[5]) {
            boolean in(double x, double y, double z) {
                double s = axis == 2 ? z : axis == 1 ? y : x;
                double a = axis == 0 ? z : x, b = axis == 1 ? z : y;
                double t = (s - s0) / (s1 - s0);
                if (t < 0 || t > 1) return false;
                double r1 = ra.applyAsDouble(t), r2 = rb.applyAsDouble(t);
                if (r1 <= 0.05 || r2 <= 0.05) return false;
                double p = (a - ca.applyAsDouble(t)) / r1, q = (b - cb.applyAsDouble(t)) / r2;
                return p * p + q * q <= 1;
            }
        };
    }
    static Sh Lz(double z0, double z1, DoubleUnaryOperator rx, DoubleUnaryOperator ry, DoubleUnaryOperator cy) { return L(2, z0, z1, rx, ry, k(0), cy); }
    static Sh Ly(double y0, double y1, DoubleUnaryOperator rx, DoubleUnaryOperator rz, DoubleUnaryOperator cz) { return L(1, y0, y1, rx, rz, k(0), cz); }

    /** Constant profile. */
    static DoubleUnaryOperator k(double v) { return t -> v; }
    /** Smooth profile through evenly spaced values (t = 0, 1/(n-1), ... 1). */
    static DoubleUnaryOperator sp(double... v) {
        return t -> {
            double f = clamp(t, 0, 1) * (v.length - 1);
            int i = (int) Math.min(v.length - 2, Math.floor(f));
            double u = f - i;
            double[] q = {v[Math.max(0, i - 1)], v[i], v[i + 1], v[Math.min(v.length - 1, i + 2)]};
            double u2 = u * u, u3 = u2 * u;
            return 0.5 * (2 * q[1] + (-q[0] + q[2]) * u + (2 * q[0] - 5 * q[1] + 4 * q[2] - q[3]) * u2 + (-q[0] + 3 * q[1] - 3 * q[2] + q[3]) * u3);
        };
    }

    static Sh U(Sh... s) {
        double x0 = BIG, y0 = BIG, z0 = BIG, x1 = -BIG, y1 = -BIG, z1 = -BIG;
        for (Sh a : s) { x0 = Math.min(x0, a.x0); y0 = Math.min(y0, a.y0); z0 = Math.min(z0, a.z0); x1 = Math.max(x1, a.x1); y1 = Math.max(y1, a.y1); z1 = Math.max(z1, a.z1); }
        return new Sh(x0, y0, z0, x1, y1, z1) {
            boolean in(double x, double y, double z) {
                for (Sh a : s) if (x >= a.x0 - 1 && x <= a.x1 + 1 && y >= a.y0 - 1 && y <= a.y1 + 1 && z >= a.z0 - 1 && z <= a.z1 + 1 && a.in(x, y, z)) return true;
                return false;
            }
        };
    }
    static Sh and(Sh a, Sh b) {
        return new Sh(Math.max(a.x0, b.x0), Math.max(a.y0, b.y0), Math.max(a.z0, b.z0), Math.min(a.x1, b.x1), Math.min(a.y1, b.y1), Math.min(a.z1, b.z1)) {
            boolean in(double x, double y, double z) { return a.in(x, y, z) && b.in(x, y, z); }
        };
    }
    static Sh minus(Sh a, Sh b) {
        return new Sh(a.x0, a.y0, a.z0, a.x1, a.y1, a.z1) {
            boolean in(double x, double y, double z) { return a.in(x, y, z) && !b.in(x, y, z); }
        };
    }
    /** Half spaces. */
    static Sh above(double y) { return B(-BIG, y, -BIG, BIG, BIG, BIG); }
    static Sh below(double y) { return B(-BIG, -BIG, -BIG, BIG, y, BIG); }
    static Sh frontOf(double z) { return B(-BIG, -BIG, -BIG, BIG, BIG, z); }
    static Sh behind(double z) { return B(-BIG, -BIG, z, BIG, BIG, BIG); }

    /** The shape plus its mirror image across x = 0. */
    static Sh M(Sh s) {
        double x0 = Math.min(s.x0, -s.x1), x1 = Math.max(s.x1, -s.x0);
        return new Sh(x0, s.y0, s.z0, x1, s.y1, s.z1) {
            boolean in(double x, double y, double z) { return s.in(x, y, z) || s.in(-x, y, z); }
        };
    }

    /** Rotated about a pivot: yaw (about y), then pitch (about x), then roll (about z), in degrees. */
    static Sh R(Sh s, double[] p, double yaw, double pitch, double roll) {
        double[][] m = rot(yaw, pitch, roll);
        double x0 = BIG, y0 = BIG, z0 = BIG, x1 = -BIG, y1 = -BIG, z1 = -BIG;
        for (double x : new double[]{s.x0, s.x1}) for (double y : new double[]{s.y0, s.y1}) for (double z : new double[]{s.z0, s.z1}) {
            double[] q = add(p, ap(m, sub(v(x, y, z), p)));
            x0 = Math.min(x0, q[0]); y0 = Math.min(y0, q[1]); z0 = Math.min(z0, q[2]);
            x1 = Math.max(x1, q[0]); y1 = Math.max(y1, q[1]); z1 = Math.max(z1, q[2]);
        }
        return new Sh(x0, y0, z0, x1, y1, z1) {
            boolean in(double x, double y, double z) {
                double dx = x - p[0], dy = y - p[1], dz = z - p[2];
                // inverse rotation = transpose
                return s.in(p[0] + m[0][0] * dx + m[1][0] * dy + m[2][0] * dz, p[1] + m[0][1] * dx + m[1][1] * dy + m[2][1] * dz,
                        p[2] + m[0][2] * dx + m[1][2] * dy + m[2][2] * dz);
            }
        };
    }

    static double[][] rot(double yaw, double pitch, double roll) {
        double a = Math.toRadians(yaw), b = Math.toRadians(pitch), c = Math.toRadians(roll);
        double[][] ry = {{Math.cos(a), 0, Math.sin(a)}, {0, 1, 0}, {-Math.sin(a), 0, Math.cos(a)}};
        double[][] rx = {{1, 0, 0}, {0, Math.cos(b), -Math.sin(b)}, {0, Math.sin(b), Math.cos(b)}};
        double[][] rz = {{Math.cos(c), -Math.sin(c), 0}, {Math.sin(c), Math.cos(c), 0}, {0, 0, 1}};
        return mm(mm(ry, rx), rz);
    }
    static double[][] mm(double[][] A, double[][] B) {
        double[][] C = new double[3][3];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) for (int k = 0; k < 3; k++) C[i][j] += A[i][k] * B[k][j];
        return C;
    }
    static double[] ap(double[][] m, double[] p) {
        return v(m[0][0] * p[0] + m[0][1] * p[1] + m[0][2] * p[2], m[1][0] * p[0] + m[1][1] * p[1] + m[1][2] * p[2], m[2][0] * p[0] + m[2][1] * p[1] + m[2][2] * p[2]);
    }

    // ================================================================ paint
    interface Pt { int at(double x, double y, double z); }

    static void fill(Sh s, Pt p) { apply(s, p, 0); }
    static void fill(Sh s, int rgb) { apply(s, c(rgb), 0); }
    static void paint(Sh s, Pt p) { apply(s, p, 1); }
    static void paint(Sh s, int rgb) { apply(s, c(rgb), 1); }
    static void cut(Sh s) { apply(s, null, 2); }
    /** Fills only where empty (adds behind / around what is already there). */
    static void under(Sh s, Pt p) { apply(s, p, 3); }
    static void under(Sh s, int rgb) { apply(s, c(rgb), 3); }
    /** Marks what is inside as protected (fill / paint leave it alone). */
    static void protect(Sh s) { apply(s, null, 4); }

    static void apply(Sh s, Pt p, int mode) {
        int i0 = (int) Math.floor(s.x0) - 1, i1 = (int) Math.ceil(s.x1) + 1;
        int j0 = (int) Math.floor(s.y0) - 1, j1 = (int) Math.ceil(s.y1) + 1;
        int k0 = (int) Math.floor(s.z0) - 1, k1 = (int) Math.ceil(s.z1) + 1;
        boolean outside = i0 < -G || j0 < -G || k0 < -G || i1 >= G || j1 >= G || k1 >= G;
        if (outside && (mode == 0 || mode == 3)) {
            i0 = Math.max(i0, -G - 6); j0 = Math.max(j0, -G - 6); k0 = Math.max(k0, -G - 6);
            i1 = Math.min(i1, G + 6); j1 = Math.min(j1, G + 6); k1 = Math.min(k1, G + 6);
        } else {
            i0 = Math.max(i0, -G); j0 = Math.max(j0, -G); k0 = Math.max(k0, -G);
            i1 = Math.min(i1, G - 1); j1 = Math.min(j1, G - 1); k1 = Math.min(k1, G - 1);
        }
        for (int i = i0; i <= i1; i++) for (int j = j0; j <= j1; j++) for (int k = k0; k <= k1; k++) {
            double x = i + 0.5, y = j + 0.5, z = k + 0.5;
            if (!s.in(x, y, z)) continue;
            if (!inside(i, j, k)) {
                if (!clipped) System.out.println("  ! " + current + ": shape outside the grid at " + i + "," + j + "," + k);
                clipped = true;
                continue;
            }
            int id = at(i, j, k);
            if (mode == 2) { V[id] = 0; GL[id] = false; PR[id] = false; continue; }
            if (mode == 4) { if (V[id] != 0) PR[id] = true; continue; }
            if (PR[id]) continue;
            if (mode == 1 && V[id] == 0) continue;
            if (mode == 3 && V[id] != 0) continue;
            int col = p.at(x, y, z);
            if (col == 0) continue;
            V[id] = 0xFF000000 | col;
            GL[id] = glow;
        }
    }

    static Pt c(int rgb) { return (x, y, z) -> rgb; }
    /** Dark back, light belly, blended over a couple of voxels around y0. */
    static Pt cs(int back, int belly, double y0) {
        return (x, y, z) -> mix(belly, back, clamp((y - y0) / 3 + 0.5, 0, 1));
    }
    /** Same but the line between them follows a function of z. */
    static Pt csz(int back, int belly, DoubleUnaryOperator y0OfZ) {
        return (x, y, z) -> mix(belly, back, clamp((y - y0OfZ.applyAsDouble(z)) / 3 + 0.5, 0, 1));
    }
    static Pt gy(int bottom, int top, double y0, double y1) { return (x, y, z) -> mix(bottom, top, clamp((y - y0) / (y1 - y0), 0, 1)); }
    static Pt gz(int front, int back, double z0, double z1) { return (x, y, z) -> mix(front, back, clamp((z - z0) / (z1 - z0), 0, 1)); }
    static Pt gx(int a, int b, double x0, double x1) { return (x, y, z) -> mix(a, b, clamp((Math.abs(x) - x0) / (x1 - x0), 0, 1)); }
    /** Bands across an axis (0 x, 1 y, 2 z): every period voxels, width voxels of band colour. */
    static Pt bands(Pt base, int band, int axis, double start, double period, double width) {
        return (x, y, z) -> {
            double s = (axis == 0 ? Math.abs(x) : axis == 1 ? y : z) - start;
            double m = ((s % period) + period) % period;
            return m < width ? band : base.at(x, y, z);
        };
    }
    /** Blotchy spots from smooth noise. */
    static Pt spots(Pt base, int spot, double scale, double thr, int seed) {
        return (x, y, z) -> noise(x / scale, y / scale, z / scale, seed) > thr ? spot : base.at(x, y, z);
    }
    /** Single-voxel specks. */
    static Pt speck(Pt base, int spot, double chance, int seed) {
        return (x, y, z) -> hash((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), seed) < chance ? spot : base.at(x, y, z);
    }
    /** Smooth noise tint between two colours. */
    static Pt mottle(int a, int b, double scale, int seed) {
        return (x, y, z) -> mix(a, b, clamp((noise(x / scale, y / scale, z / scale, seed) - 0.3) / 0.4, 0, 1));
    }

    // ---------------------------------------------------------------- colour
    static int r(int c) { return (c >> 16) & 255; }
    static int g(int c) { return (c >> 8) & 255; }
    static int b(int c) { return c & 255; }
    static int rgb(double r, double g, double b) {
        return ((int) clamp(Math.round(r), 0, 255) << 16) | ((int) clamp(Math.round(g), 0, 255) << 8) | (int) clamp(Math.round(b), 0, 255);
    }
    static int mix(int a, int b, double t) {
        return rgb(r(a) + (r(b) - r(a)) * t, g(a) + (g(b) - g(a)) * t, b(a) + (b(b) - b(a)) * t);
    }
    /** Darker (f < 1) or lighter (f > 1). */
    static int sh(int c, double f) {
        if (f <= 1) return rgb(r(c) * f, g(c) * f, b(c) * f);
        double t = f - 1;
        return rgb(r(c) + (255 - r(c)) * t, g(c) + (255 - g(c)) * t, b(c) + (255 - b(c)) * t);
    }

    static double hash(int x, int y, int z, int s) {
        long h = x * 374761393L + y * 668265263L + z * 1274126177L + s * 2246822519L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }
    static double noise(double x, double y, double z, int s) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
        double xf = x - xi, yf = y - yi, zf = z - zi;
        double u = xf * xf * (3 - 2 * xf), w = yf * yf * (3 - 2 * yf), q = zf * zf * (3 - 2 * zf);
        double n = 0;
        for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) for (int c = 0; c < 2; c++) {
            n += hash(xi + a, yi + b, zi + c, s) * (a == 1 ? u : 1 - u) * (b == 1 ? w : 1 - w) * (c == 1 ? q : 1 - q);
        }
        return n;
    }

    // ================================================================ surface details
    static final int EYE = 0x16121E, WHITE = 0xFFFFFF;

    /** The first filled voxel walking from p + n*4 back along -n (null if none). */
    static int[] hit(double[] p, double[] n) {
        double[] d = norm(n);
        for (double s = 5; s >= -6; s -= 0.2) {
            int i = (int) Math.floor(p[0] + d[0] * s), j = (int) Math.floor(p[1] + d[1] * s), k = (int) Math.floor(p[2] + d[2] * s);
            if (get(i, j, k) != 0) return new int[]{i, j, k};
        }
        return null;
    }
    /**
     * Repaints a disc of radius r on the surface around the point (found along n), seen from direction n. Marked
     * voxels (eyes, mouths ...) are protected: later fills and paints leave them alone.
     */
    static void mark(double[] p, double[] n, double r, int rgb) {
        int[] h = hit(p, n);
        if (h == null) return;
        double[] d = norm(n), c = v(h[0] + 0.5, h[1] + 0.5, h[2] + 0.5);
        int R = (int) Math.ceil(r) + 3;
        for (int i = h[0] - R; i <= h[0] + R; i++) for (int j = h[1] - R; j <= h[1] + R; j++) for (int k = h[2] - R; k <= h[2] + R; k++) {
            if (get(i, j, k) == 0) continue;
            double[] q = v(i + 0.5 - c[0], j + 0.5 - c[1], k + 0.5 - c[2]);
            double al = dot(q, d);
            if (al < -2.5 || al > 1.5) continue;
            if (len(sub(q, mul(d, al))) > r) continue;
            int id = at(i, j, k);
            V[id] = 0xFF000000 | rgb;
            GL[id] = glow;
            PR[id] = true;
        }
    }
    /** A cartoon eye: a dark disc and a white glint up and toward the front. */
    static void eye(double[] p, double r, double[] n) { eye(p, r, n, EYE, WHITE); }
    static void eye(double[] p, double r, double[] n, int iris, int glint) {
        mark(p, n, r, iris);
        double[] d = norm(n);
        double side = Math.abs(d[2]) > 0.7 ? Math.signum(p[0] == 0 ? 1 : p[0]) * 0.45 * r : 0;
        double fwd = Math.abs(d[2]) > 0.7 ? 0 : -0.45 * r;
        if (r >= 1) mark(v(p[0] + side, p[1] + 0.45 * r, p[2] + fwd), n, 0.5, glint);
    }
    /** Both eyes (p is the one on +x; n is its outward direction). */
    static void eyes(double[] p, double r, double[] n) { eye(p, r, n); eye(mx(p), r, mx(n)); }
    static void eyes(double[] p, double r, double[] n, int iris, int glint) { eye(p, r, n, iris, glint); eye(mx(p), r, mx(n), iris, glint); }
    /** A painted line on the surface (mouths, stripes). */
    static void line(double[] a, double[] b, double[] n, int rgb, double r) {
        double l = len(sub(b, a));
        for (double s = 0; s <= l; s += 0.3) mark(lerp(a, b, l == 0 ? 0 : s / l), n, r, rgb);
    }

    /** A gold crown sitting on p (for Huge pets). size ~ 1. */
    static void crown(double[] p, double s) {
        int gold = 0xFFC83D, dark = 0xC98A12, gem = 0xE53950, gem2 = 0x40C4FF;
        double R = 4.2 * s, h = 2.6 * s;
        boolean g0 = glow;
        glow = false;
        fill(minus(L(1, p[1], p[1] + h, k(R), k(R), k(p[0]), k(p[2])), L(1, p[1] - 1, p[1] + h + 1, k(R - 1.3), k(R - 1.3), k(p[0]), k(p[2]))),
                (x, y, z) -> y < p[1] + 1 ? dark : gold);
        for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(i * 72 + 90);
            double[] base = v(p[0] + Math.cos(a) * (R - 0.6), p[1] + h - 0.5, p[2] + Math.sin(a) * (R - 0.6));
            fill(C(base, add(base, v(0, 2.8 * s, 0)), 1.0 * s, 0.25), gold);
            fill(ball(add(base, v(0, 3.0 * s, 0)), 0.7), gem2);
            fill(ball(v(p[0] + Math.cos(a + Math.PI / 5) * R, p[1] + h * 0.45, p[2] + Math.sin(a + Math.PI / 5) * R), 0.75), gem);
        }
        glow = g0;
    }

    /** Moves everything built so far by whole voxels. */
    static void shift(int di, int dj, int dk) {
        int[] nv = new int[V.length];
        boolean[] ng = new boolean[V.length], np = new boolean[V.length];
        for (int i = -G; i < G; i++) for (int j = -G; j < G; j++) for (int k = -G; k < G; k++) {
            int id = at(i, j, k);
            if (V[id] == 0) continue;
            if (!inside(i + di, j + dj, k + dk)) { System.out.println("  ! " + current + ": shifted outside the grid"); continue; }
            int to = at(i + di, j + dj, k + dk);
            nv[to] = V[id]; ng[to] = GL[id]; np[to] = PR[id];
        }
        System.arraycopy(nv, 0, V, 0, V.length);
        System.arraycopy(ng, 0, GL, 0, V.length);
        System.arraycopy(np, 0, PR, 0, V.length);
    }

    // ================================================================ finishing
    /** Gentle per-voxel colour jitter so big areas don't look flat. */
    static void grain(double amount) {
        for (int i = -G; i < G; i++) for (int j = -G; j < G; j++) for (int k = -G; k < G; k++) {
            int id = at(i, j, k);
            if (V[id] == 0) continue;
            double f = 1 + (hash(i, j, k, 77) - 0.5) * amount;
            V[id] = 0xFF000000 | sh(V[id] & 0xFFFFFF, f);
        }
    }

    /** Voxel-space bounds of everything filled: {i0, j0, k0, i1, j1, k1} (i1 exclusive). */
    static int[] bounds() {
        int[] b = {G, G, G, -G, -G, -G};
        for (int i = -G; i < G; i++) for (int j = -G; j < G; j++) for (int k = -G; k < G; k++) {
            if (V[at(i, j, k)] == 0) continue;
            b[0] = Math.min(b[0], i); b[1] = Math.min(b[1], j); b[2] = Math.min(b[2], k);
            b[3] = Math.max(b[3], i + 1); b[4] = Math.max(b[4], j + 1); b[5] = Math.max(b[5], k + 1);
        }
        return b;
    }
    static int count() {
        int n = 0;
        for (int c : V) if (c != 0) n++;
        return n;
    }

    // ================================================================ meshing
    record Box(int i0, int j0, int k0, int i1, int j1, int k1, boolean glow) {}

    /** Greedy boxes (glowing voxels kept in their own boxes). Tries every axis order and keeps the fewest boxes. */
    static List<Box> mesh() {
        List<Box> best = null;
        int[][] orders = {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}};
        for (int[] o : orders) {
            List<Box> m = mesh(o);
            if (best == null || m.size() < best.size()) best = m;
        }
        return best;
    }

    private static List<Box> mesh(int[] order) {
        boolean[] used = new boolean[V.length];
        List<Box> out = new ArrayList<>();
        int[] lo = new int[3], hi = new int[3], c = new int[3];
        for (int pass = 0; pass < 2; pass++) {
            boolean gl = pass == 1;
            // order[0] is the axis grown first (innermost)
            int a0 = order[0], a1 = order[1], a2 = order[2];
            for (c[a2] = -G; c[a2] < G; c[a2]++) for (c[a1] = -G; c[a1] < G; c[a1]++) for (c[a0] = -G; c[a0] < G; c[a0]++) {
                if (!free(c[0], c[1], c[2], gl, used)) continue;
                lo[0] = c[0]; lo[1] = c[1]; lo[2] = c[2];
                hi[0] = c[0] + 1; hi[1] = c[1] + 1; hi[2] = c[2] + 1;
                while (hi[a0] < G && slab(lo, hi, a0, hi[a0], gl, used)) hi[a0]++;
                while (hi[a1] < G && slab(lo, hi, a1, hi[a1], gl, used)) hi[a1]++;
                while (hi[a2] < G && slab(lo, hi, a2, hi[a2], gl, used)) hi[a2]++;
                for (int i = lo[0]; i < hi[0]; i++) for (int j = lo[1]; j < hi[1]; j++) for (int k = lo[2]; k < hi[2]; k++) used[at(i, j, k)] = true;
                Box b = new Box(lo[0], lo[1], lo[2], hi[0], hi[1], hi[2], gl);
                if (exposed(b)) out.add(b);
            }
        }
        return out;
    }

    private static boolean free(int i, int j, int k, boolean gl, boolean[] used) {
        int id = at(i, j, k);
        return V[id] != 0 && GL[id] == gl && !used[id];
    }

    /** Is the one-voxel-thick slab at position s on axis a (inside lo..hi on the other axes) all free? */
    private static boolean slab(int[] lo, int[] hi, int a, int s, boolean gl, boolean[] used) {
        int[] l = lo.clone(), h = hi.clone();
        l[a] = s; h[a] = s + 1;
        for (int i = l[0]; i < h[0]; i++) for (int j = l[1]; j < h[1]; j++) for (int k = l[2]; k < h[2]; k++) if (!free(i, j, k, gl, used)) return false;
        return true;
    }

    static boolean exposed(Box b) {
        for (int d = 0; d < 6; d++) if (faceExposed(b, d)) return true;
        return false;
    }

    /** Faces: 0 north (-z), 1 south (+z), 2 west (-x), 3 east (+x), 4 up (+y), 5 down (-y). */
    static final String[] FACE = {"north", "south", "west", "east", "up", "down"};

    static int fw(Box b, int d) { return d == 2 || d == 3 ? b.k1 - b.k0 : b.i1 - b.i0; }
    static int fh(Box b, int d) { return d >= 4 ? b.k1 - b.k0 : b.j1 - b.j0; }

    /** The voxel shown at texture column a, row b of face d (Minecraft's default face UV orientation). */
    static int[] cell(Box x, int d, int a, int b) {
        return switch (d) {
            case 0 -> new int[]{x.i1 - 1 - a, x.j1 - 1 - b, x.k0};
            case 1 -> new int[]{x.i0 + a, x.j1 - 1 - b, x.k1 - 1};
            case 2 -> new int[]{x.i0, x.j1 - 1 - b, x.k0 + a};
            case 3 -> new int[]{x.i1 - 1, x.j1 - 1 - b, x.k1 - 1 - a};
            case 4 -> new int[]{x.i0 + a, x.j1 - 1, x.k0 + b};
            default -> new int[]{x.i0 + a, x.j0, x.k1 - 1 - b};
        };
    }
    static final int[][] DIR = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}, {0, -1, 0}};

    static boolean faceExposed(Box b, int d) {
        int w = fw(b, d), h = fh(b, d);
        for (int a = 0; a < w; a++) for (int c = 0; c < h; c++) {
            int[] p = cell(b, d, a, c);
            if (get(p[0] + DIR[d][0], p[1] + DIR[d][1], p[2] + DIR[d][2]) == 0) return true;
        }
        return false;
    }

    static final class Face {
        final Box box; final int dir, w, h; int u, v;
        Face(Box box, int dir) { this.box = box; this.dir = dir; this.w = fw(box, dir); this.h = fh(box, dir); }
    }

    /** A finished model: its elements JSON and texture. */
    record Model(String elements, BufferedImage tex, int boxes, int faces) {}

    /**
     * Meshes the grid into an item model. vs = model units per voxel, texture = the texture reference ("abyssal:item/pet/cod").
     * Voxel (0,0,0)'s corner sits at model (8,8,8) + offset.
     */
    static Model model(double vs, double[] offset) {
        List<Box> boxes = mesh();
        List<Face> faces = new ArrayList<>();
        for (Box b : boxes) for (int d = 0; d < 6; d++) if (faceExposed(b, d)) faces.add(new Face(b, d));
        // shelf-pack the faces (1 px edge padding each side) into the smallest square texture that fits
        List<Face> sorted = new ArrayList<>(faces);
        sorted.sort(Comparator.comparingInt((Face f) -> -f.h).thenComparingInt(f -> -f.w));
        int W = 16;
        while (!pack(sorted, W)) W *= 2;
        BufferedImage tex = new BufferedImage(W, W, BufferedImage.TYPE_INT_ARGB);
        for (Face f : faces) {
            for (int a = -1; a <= f.w; a++) for (int b = -1; b <= f.h; b++) {
                int[] p = cell(f.box, f.dir, (int) clamp(a, 0, f.w - 1), (int) clamp(b, 0, f.h - 1));
                tex.setRGB(f.u + 1 + a, f.v + 1 + b, get(p[0], p[1], p[2]));
            }
        }
        StringBuilder sb = new StringBuilder();
        double px = 16.0 / W;
        for (int n = 0; n < boxes.size(); n++) {
            Box b = boxes.get(n);
            if (n > 0) sb.append(',');
            sb.append("{\"from\":[").append(f(8 + offset[0] + b.i0 * vs)).append(',').append(f(8 + offset[1] + b.j0 * vs)).append(',').append(f(8 + offset[2] + b.k0 * vs))
                    .append("],\"to\":[").append(f(8 + offset[0] + b.i1 * vs)).append(',').append(f(8 + offset[1] + b.j1 * vs)).append(',').append(f(8 + offset[2] + b.k1 * vs)).append(']');
            if (b.glow) sb.append(",\"shade\":false,\"light_emission\":15");
            sb.append(",\"faces\":{");
            boolean first = true;
            for (Face fc : faces) {
                if (fc.box != b) continue;
                if (!first) sb.append(',');
                first = false;
                double u0 = (fc.u + 1) * px, v0 = (fc.v + 1) * px;
                sb.append('"').append(FACE[fc.dir]).append("\":{\"uv\":[").append(f(u0)).append(',').append(f(v0)).append(',')
                        .append(f(u0 + fc.w * px)).append(',').append(f(v0 + fc.h * px)).append("],\"texture\":\"#t\"}");
            }
            sb.append("}}");
        }
        return new Model(sb.toString(), tex, boxes.size(), faces.size());
    }

    private static boolean pack(List<Face> faces, int W) {
        int x = 0, y = 0, rowH = 0;
        for (Face f : faces) {
            int w = f.w + 2, h = f.h + 2;
            if (w > W) return false;
            if (x + w > W) { x = 0; y += rowH; rowH = 0; }
            if (y + h > W) return false;
            f.u = x; f.v = y;
            x += w;
            rowH = Math.max(rowH, h);
        }
        return true;
    }

    static String f(double v) {
        String s = String.format(Locale.ROOT, "%.4f", v);
        s = s.indexOf('.') >= 0 ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
        return s.equals("-0") ? "0" : s;
    }

    // ================================================================ icon render (orthographic ray cast)
    /**
     * Renders the grid to a size x size icon. cam points from the model toward the camera. Pixel-art finish: hard
     * silhouette, flat face shading, a dark outline.
     */
    static BufferedImage icon(int size, double[] cam, int margin) {
        double[] c = norm(cam);
        double[] right = norm(cross(v(0, 1, 0), c));
        double[] up = cross(c, right);
        // fit: project every filled voxel's corners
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
        double scale = (size - 2.0 * margin) / span;   // pixels per voxel
        double cx = (minX + maxX) / 2, cy = (minY + maxY) / 2;
        int ss = 4;
        int[] col = new int[size * size];
        boolean[] solid = new boolean[size * size];
        double[] camH = norm(v(c[0], 0, c[2]));
        for (int py = 0; py < size; py++) for (int px = 0; px < size; px++) {
            double sr = 0, sg = 0, sb = 0;
            int hits = 0;
            for (int a = 0; a < ss; a++) for (int b = 0; b < ss; b++) {
                double sx = cx + (px + (a + 0.5) / ss - size / 2.0) / scale;
                double sy = cy - (py + (b + 0.5) / ss - size / 2.0) / scale;
                double[] o = add(add(mul(right, sx), mul(up, sy)), mul(c, 200));
                int[] h = cast(o, mul(c, -1));
                if (h == null) continue;
                int id = at(h[0], h[1], h[2]);
                double[] n = v(0, 0, 0);
                n[h[3]] = h[4];
                double shade = GL[id] ? 1.06 : clamp(0.66 + 0.34 * n[1] + 0.16 * dot(n, camH), 0.42, 1.0);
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
            if (solid[id]) { img.setRGB(px, py, 0xFF000000 | col[id]); continue; }
            // outline: a dark version of the darkest solid neighbour
            int best = -1, bestL = 999;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int qx = px + d[0], qy = py + d[1];
                if (qx < 0 || qy < 0 || qx >= size || qy >= size || !solid[qy * size + qx]) continue;
                int q = col[qy * size + qx];
                int l = r(q) + g(q) + b(q);
                if (l < bestL) { bestL = l; best = q; }
            }
            if (best >= 0) img.setRGB(px, py, 0xFF000000 | mix(sh(best, 0.25), 0x0A0814, 0.35));
        }
        return img;
    }

    /** Ray through the grid: {i, j, k, normal axis, normal sign} of the first filled voxel, or null. */
    static int[] cast(double[] o, double[] d) {
        double tmin = 0, tmax = 1e9;
        int axis = 0;
        for (int a = 0; a < 3; a++) {
            if (Math.abs(d[a]) < 1e-12) { if (o[a] < -G || o[a] > G) return null; continue; }
            double t1 = (-G - o[a]) / d[a], t2 = (G - o[a]) / d[a];
            double lo = Math.min(t1, t2), hi = Math.max(t1, t2);
            if (lo > tmin) { tmin = lo; axis = a; }
            tmax = Math.min(tmax, hi);
            if (tmin > tmax) return null;
        }
        double[] p = add(o, mul(d, tmin + 1e-7));
        int[] cell = new int[3], step = new int[3];
        double[] tMax = new double[3], tDelta = new double[3];
        for (int a = 0; a < 3; a++) {
            cell[a] = (int) clamp(Math.floor(p[a]), -G, G - 1);
            step[a] = d[a] > 0 ? 1 : -1;
            if (Math.abs(d[a]) < 1e-12) { tMax[a] = 1e18; tDelta[a] = 1e18; continue; }
            double next = d[a] > 0 ? cell[a] + 1 : cell[a];
            tMax[a] = (next - p[a]) / d[a];
            tDelta[a] = Math.abs(1 / d[a]);
        }
        int nAxis = axis;
        while (true) {
            if (V[at(cell[0], cell[1], cell[2])] != 0) return new int[]{cell[0], cell[1], cell[2], nAxis, -step[nAxis]};
            int a = tMax[0] < tMax[1] ? (tMax[0] < tMax[2] ? 0 : 2) : (tMax[1] < tMax[2] ? 1 : 2);
            cell[a] += step[a];
            if (cell[a] < -G || cell[a] >= G) return null;
            tMax[a] += tDelta[a];
            nAxis = a;
        }
    }

    // ================================================================ files
    static void write(Path p, String text) throws IOException {
        Files.createDirectories(p.getParent());
        Files.writeString(p, text, StandardCharsets.UTF_8);
    }
    static void png(Path p, BufferedImage img) throws IOException {
        Files.createDirectories(p.getParent());
        ImageIO.write(img, "png", p.toFile());
    }
}
