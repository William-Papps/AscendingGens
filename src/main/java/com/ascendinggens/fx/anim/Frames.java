package com.ascendinggens.fx.anim;

import org.joml.Vector3d;

/**
 * Which way is "up" at every point of a {@link Path3}: a frame that is carried along the path without twisting
 * (so a body following it never flips, not even through a vertical dive or a loop) and that gently rights itself
 * towards the world's up wherever the path is not steep. Creatures and weapons that fly a path take their roll from it.
 * Immutable and platform-free.
 */
public final class Frames {

    private static final double STEP = 0.25;

    private final Path3 path;
    private final double from;
    private final Vector3d[] ups;

    private Frames(Path3 path, double from, Vector3d[] ups) {
        this.path = path;
        this.from = from;
        this.ups = ups;
    }

    /**
     * @param hint     the up direction to start with when the path starts out vertical (any vector not along the path)
     * @param righting how quickly the frame turns back upright on level stretches (per block; 0.3 is a calm creature)
     * @param margin   blocks before the start and past the end that are covered too
     */
    public static Frames along(Path3 path, Vector3d hint, double righting, double margin) {
        double from = -margin, to = path.length() + margin;
        int n = (int) Math.ceil((to - from) / STEP) + 1;
        Vector3d[] ups = new Vector3d[n];
        Vector3d t = new Vector3d(), up = new Vector3d(0, 1, 0), target = new Vector3d();
        path.tangent(from, t);
        project(up, t);
        if (up.lengthSquared() < 0.04) {
            up.set(hint);
            project(up, t);
        }
        if (up.lengthSquared() < 1e-9) up.set(t.z, 0, -t.x);
        up.normalize();
        for (int i = 0; i < n; i++) {
            path.tangent(from + i * STEP, t);
            project(up, t);
            if (up.lengthSquared() < 1e-12) up.set(hint);
            up.normalize();
            target.set(0, 1, 0);
            project(target, t);
            double level = target.lengthSquared();          // 1 on a level path, 0 on a vertical one
            if (level > 0.01 && righting > 0) {
                target.normalize();
                up.lerp(target, Math.min(1, righting * level * STEP));
                project(up, t);
                up.normalize();
            }
            ups[i] = new Vector3d(up);
        }
        return new Frames(path, from, ups);
    }

    private static void project(Vector3d v, Vector3d axis) {
        v.fma(-v.dot(axis), axis);
    }

    /** The up direction at distance {@code d} (unit, at right angles to the path's direction of travel). */
    public Vector3d up(double d, Vector3d out) {
        double f = (d - from) / STEP;
        int i = (int) Math.floor(f);
        if (i < 0) return out.set(ups[0]);
        if (i >= ups.length - 1) return out.set(ups[ups.length - 1]);
        out.set(ups[i]).lerp(ups[i + 1], f - i);
        double len = out.length();
        return len < 1e-9 ? out.set(ups[i]) : out.div(len);
    }

    public Path3 path() {
        return path;
    }
}
