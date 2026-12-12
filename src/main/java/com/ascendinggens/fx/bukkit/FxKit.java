package com.ascendinggens.fx.bukkit;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.concurrent.ThreadLocalRandom;

/** Reusable building blocks for technique choreographies (shapes, interpolated moves, particle lines). */
public final class FxKit {

    private FxKit() {}

    public static Particle.DustOptions dust(int rgb, float size) {
        return new Particle.DustOptions(Color.fromRGB(rgb), size);
    }

    /** A box of size (w, h, d) centred on the entity's x/z, standing on its y. */
    public static Transformation box(float w, float h, float d) {
        return new Transformation(new Vector3f(-w / 2, 0, -d / 2), new AxisAngle4f(), new Vector3f(w, h, d), new AxisAngle4f());
    }

    /** A box centred on the entity in all three axes, rotated by {@code rot}. */
    public static Transformation centred(float w, float h, float d, Quaternionf rot) {
        Vector3f half = new Vector3f(-w / 2, -h / 2, -d / 2);
        rot.transform(half);
        return new Transformation(half, rot, new Vector3f(w, h, d), new Quaternionf());
    }

    /** Like {@link #centred} but moved by {@code offset} (in the entity's own rotated space). */
    public static Transformation centredAt(float w, float h, float d, Quaternionf rot, Vector3f offset) {
        Vector3f half = new Vector3f(-w / 2, -h / 2, -d / 2);
        rot.transform(half);
        return new Transformation(half.add(offset), rot, new Vector3f(w, h, d), new Quaternionf());
    }

    /** Smooth client-side change of transformation over {@code ticks}. */
    public static void morph(Display d, int ticks, Transformation to) {
        if (d == null || !d.isValid()) return;
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(Math.max(0, ticks));
        d.setTransformation(to);
    }

    /** Smooth client-side move to {@code to} over {@code ticks} (1-59). */
    public static void glide(Display d, int ticks, Location to) {
        if (d == null || !d.isValid()) return;
        d.setTeleportDuration(Math.max(0, Math.min(59, ticks)));
        d.teleport(to);
    }

    /** A straight particle line from a to b, one particle every {@code step} blocks. */
    public static void line(WorldFx fx, Location a, Location b, double step, Particle p, Object data) {
        Vector d = b.toVector().subtract(a.toVector());
        double len = d.length();
        if (len < 1e-6) return;
        d.multiply(1 / len);
        for (double s = 0; s <= len; s += step) {
            fx.particle(p, a.clone().add(d.clone().multiply(s)), 1, 0, 0, data);
        }
    }

    /** A jagged lightning bolt from a to b: {@code segments} kinks, each offset up to {@code jitter} blocks. */
    public static void bolt(WorldFx fx, Location a, Location b, int segments, double jitter, Particle p, Object data) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Location prev = a.clone();
        for (int i = 1; i <= segments; i++) {
            double f = i / (double) segments;
            Location next = a.clone().add(b.clone().subtract(a).toVector().multiply(f));
            if (i < segments) next.add(r.nextGaussian() * jitter, r.nextGaussian() * jitter, r.nextGaussian() * jitter);
            line(fx, prev, next, 0.18, p, data);
            prev = next;
        }
    }

    /** A flat ring of particles. */
    public static void ring(WorldFx fx, Location c, double radius, int points, Particle p, Object data) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            fx.particle(p, c.clone().add(Math.cos(a) * radius, 0, Math.sin(a) * radius), 1, 0, 0, data);
        }
    }

    /** Yaw (radians) of a horizontal direction, for rotating models to face along it. */
    public static float yaw(Vector dir) {
        return (float) Math.atan2(-dir.getX(), dir.getZ());
    }
}
