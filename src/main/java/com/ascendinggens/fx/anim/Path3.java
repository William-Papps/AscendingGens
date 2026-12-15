package com.ascendinggens.fx.anim;

import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * A smooth curve through control points (centripetal Catmull-Rom), parametrised by distance: {@code at(d)} is the point
 * {@code d} blocks along it. Flight paths of creatures, weapons and meteors are built from a handful of points; a
 * creature's body segments read the same path a fixed distance behind its head, so the body traces the head's route.
 * Immutable and platform-free.
 */
public final class Path3 {

    private static final int SAMPLES_PER_SPAN = 24;

    private final Vector3d[] pts;      // dense samples
    private final double[] dist;       // cumulative distance at each sample
    private final double length;

    private Path3(Vector3d[] pts) {
        this.pts = pts;
        this.dist = new double[pts.length];
        double d = 0;
        for (int i = 1; i < pts.length; i++) {
            d += pts[i].distance(pts[i - 1]);
            dist[i] = d;
        }
        this.length = d;
    }

    public static Builder through(double x, double y, double z) {
        return new Builder().then(x, y, z);
    }

    public double length() {
        return length;
    }

    /** The point {@code d} blocks along the path. Before the start / past the end it continues straight on. */
    public Vector3d at(double d, Vector3d out) {
        int n = pts.length;
        if (d <= 0) {
            Vector3d dir = new Vector3d(pts[1]).sub(pts[0]).normalize();
            return out.set(pts[0]).fma(d, dir);
        }
        if (d >= length) {
            Vector3d dir = new Vector3d(pts[n - 1]).sub(pts[n - 2]).normalize();
            return out.set(pts[n - 1]).fma(d - length, dir);
        }
        int lo = 0, hi = n - 1;
        while (hi - lo > 1) {
            int mid = (lo + hi) >>> 1;
            if (dist[mid] <= d) lo = mid; else hi = mid;
        }
        double span = dist[hi] - dist[lo];
        double t = span <= 1e-12 ? 0 : (d - dist[lo]) / span;
        return out.set(pts[lo]).lerp(pts[hi], t);
    }

    public Vector3d at(double d) {
        return at(d, new Vector3d());
    }

    /** Unit direction of travel at distance {@code d}. */
    public Vector3d tangent(double d, Vector3d out) {
        double h = 0.15;
        Vector3d a = at(d - h, new Vector3d()), b = at(d + h, new Vector3d());
        out.set(b).sub(a);
        double len = out.length();
        return len < 1e-9 ? out.set(0, -1, 0) : out.div(len);
    }

    public Vector3d tangent(double d) {
        return tangent(d, new Vector3d());
    }

    /**
     * How sharply the path turns at {@code d}, as a vector pointing to the inside of the turn (length = 1 / radius).
     * Flying things bank into it.
     */
    public Vector3d curvature(double d, Vector3d out) {
        double h = 0.6;
        Vector3d a = tangent(d - h, new Vector3d()), b = tangent(d + h, new Vector3d());
        return out.set(b).sub(a).div(2 * h);
    }

    /** The distance along the path of the point closest to {@code p} (to time something to "when it passes here"). */
    public double nearest(Vector3d p) {
        int best = 0;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < pts.length; i++) {
            double d = pts[i].distanceSquared(p);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return dist[best];
    }

    public static final class Builder {
        private final List<Vector3d> control = new ArrayList<>();

        public Builder then(double x, double y, double z) {
            Vector3d p = new Vector3d(x, y, z);
            if (!control.isEmpty() && control.get(control.size() - 1).distanceSquared(p) < 1e-8) return this;
            control.add(p);
            return this;
        }

        public Builder then(Vector3d p) {
            return then(p.x, p.y, p.z);
        }

        public Path3 build() {
            if (control.size() < 2) throw new IllegalStateException("a path needs two points");
            int n = control.size();
            List<Vector3d> out = new ArrayList<>();
            for (int i = 0; i < n - 1; i++) {
                Vector3d p1 = control.get(i), p2 = control.get(i + 1);
                // phantom end points continue the first / last span
                Vector3d p0 = i > 0 ? control.get(i - 1) : new Vector3d(p1).mul(2).sub(p2);
                Vector3d p3 = i < n - 2 ? control.get(i + 2) : new Vector3d(p2).mul(2).sub(p1);
                for (int s = 0; s < SAMPLES_PER_SPAN; s++) out.add(centripetal(p0, p1, p2, p3, s / (double) SAMPLES_PER_SPAN));
            }
            out.add(new Vector3d(control.get(n - 1)));
            return new Path3(out.toArray(new Vector3d[0]));
        }

        /** Centripetal Catmull-Rom (alpha 0.5): no loops or overshoot between unevenly spaced points. */
        private static Vector3d centripetal(Vector3d p0, Vector3d p1, Vector3d p2, Vector3d p3, double u) {
            double t0 = 0, t1 = t0 + knot(p0, p1), t2 = t1 + knot(p1, p2), t3 = t2 + knot(p2, p3);
            double t = t1 + (t2 - t1) * u;
            Vector3d a1 = mix(p0, p1, t0, t1, t), a2 = mix(p1, p2, t1, t2, t), a3 = mix(p2, p3, t2, t3, t);
            Vector3d b1 = mix(a1, a2, t0, t2, t), b2 = mix(a2, a3, t1, t3, t);
            return mix(b1, b2, t1, t2, t);
        }

        private static double knot(Vector3d a, Vector3d b) {
            return Math.max(1e-4, Math.sqrt(a.distance(b)));
        }

        private static Vector3d mix(Vector3d a, Vector3d b, double ta, double tb, double t) {
            double w = (t - ta) / (tb - ta);
            return new Vector3d(a).lerp(b, w);
        }
    }
}
