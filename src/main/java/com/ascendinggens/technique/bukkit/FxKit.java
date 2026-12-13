package com.ascendinggens.technique.bukkit;

import com.ascendinggens.assets.Assets;
import com.ascendinggens.fx.FxContext;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.bukkit.WorldFx;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Shared building blocks for technique choreographies: display entities built from asset IDs, interpolated moves,
 * orientation from a direction, and particle geometry (lines, arcs, rings, spheres). Every particle call goes through
 * WorldFx, so counts follow the effect's quality and the server's particle budget.
 */
public final class FxKit {
    private FxKit() {}

    public static WorldFx w(FxContext ctx) { return (WorldFx) ctx; }

    /** How many of something to draw: full / reduced / minimal. */
    public static int q(FxContext ctx, int full, int reduced, int minimal) {
        return switch (ctx.quality()) {
            case FULL -> full;
            case REDUCED -> reduced;
            default -> minimal;
        };
    }

    public static Particle.DustOptions dust(int rgb, float size) {
        return new Particle.DustOptions(Color.fromRGB(rgb & 0xFFFFFF), size);
    }

    // ------------------------------------------------------------------ display entities from assets

    /** An item display showing the asset, full-bright, starting at the given transformation. */
    public static ItemDisplay item(WorldFx fx, Location at, String assetId, Transformation start, Display.Billboard billboard) {
        return fx.spawn(at, ItemDisplay.class, e -> {
            e.setItemStack(Assets.get().item(assetId));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setBillboard(billboard);
            // 3D props face +z; an item display turns its item half a circle, which the FIXED transform of the
            // asset models turns back, so a prop faces the way its rotation points (a summoned wolf runs forwards).
            // Billboarded displays keep the default: they already show the model's front to the camera.
            if (billboard == Display.Billboard.FIXED) e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTransformation(start);
            e.setViewRange(2.0f);
        });
    }

    /** As {@link #item}, using the asset's evolution-stage variant when one is registered. */
    public static ItemDisplay item(WorldFx fx, Location at, String assetId, Transformation start, Display.Billboard billboard, int stage) {
        ItemDisplay d = item(fx, at, assetId, start, billboard);
        if (d != null && stage > 0) d.setItemStack(Assets.get().staged(assetId, stage));
        return d;
    }

    /** A block display of the asset's placeholder block, full-bright. */
    public static BlockDisplay block(WorldFx fx, Location at, String assetId, Transformation start) {
        return fx.spawn(at, BlockDisplay.class, e -> {
            e.setBlock(Assets.get().material(assetId).createBlockData());
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(start);
            e.setViewRange(2.0f);
        });
    }

    /** Client-side smooth change to a new transformation over {@code ticks}. */
    public static void move(Display d, int ticks, Transformation to) {
        if (d == null || !d.isValid()) return;
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformation(to);
    }

    /** Smoothly teleports a display (client interpolates over {@code ticks}, 0-59). */
    public static void glide(Display d, Location to, int ticks) {
        if (d == null || !d.isValid()) return;
        d.setTeleportDuration(Math.max(0, Math.min(59, ticks)));
        d.teleport(to);
    }

    // ------------------------------------------------------------------ transformations

    public static Transformation scaled(float s) {
        return new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(s, s, s), new Quaternionf());
    }

    /** Uniform scale with a rotation and an offset. */
    public static Transformation of(Vector3f offset, Quaternionf rotation, float s) {
        return new Transformation(offset, rotation, new Vector3f(s, s, s), new Quaternionf());
    }

    /** A block display box (w x h x d), centred on x/z, standing on the entity position, turned by rot about its centre. */
    public static Transformation box(float w, float h, float d, Quaternionf rot) {
        Vector3f size = new Vector3f(w, h, d);
        Vector3f offset = new Vector3f(-w / 2, 0, -d / 2).rotate(rot);
        return new Transformation(offset, rot, size, new Quaternionf());
    }

    /** The rotation that turns +Z (a model's front) to face direction (x, y, z). */
    public static Quaternionf facing(double x, double y, double z) {
        Vector3f dir = new Vector3f((float) x, (float) y, (float) z);
        if (dir.lengthSquared() < 1e-9) return new Quaternionf();
        dir.normalize();
        return new Quaternionf().rotationTo(new Vector3f(0, 0, 1), dir);
    }

    // ------------------------------------------------------------------ particle geometry

    public static void line(WorldFx fx, Location a, Location b, double step, Particle p, Object data) {
        Vector d = b.toVector().subtract(a.toVector());
        int n = (int) Math.max(1, Math.ceil(d.length() / step));
        for (int i = 0; i <= n; i++) {
            Location at = a.clone().add(d.clone().multiply(i / (double) n));
            fx.particle(p, at, 1, 0, 0, data);
        }
    }

    /** A horizontal ring of {@code n} points. */
    public static void ring(WorldFx fx, Location c, double r, int n, double phase, Particle p, Object data) {
        for (int i = 0; i < n; i++) {
            double a = phase + Math.PI * 2 * i / n;
            fx.particle(p, c.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1, 0, 0, data);
        }
    }

    /** {@code n} points evenly spread on a sphere (Fibonacci lattice). */
    public static void sphere(WorldFx fx, Location c, double r, int n, Particle p, Object data) {
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < n; i++) {
            double y = 1 - 2 * (i + 0.5) / n, rr = Math.sqrt(1 - y * y), a = golden * i;
            fx.particle(p, c.clone().add(Math.cos(a) * rr * r, y * r, Math.sin(a) * rr * r), 1, 0, 0, data);
        }
    }

    /** A jagged lightning bolt from a to b, deterministic per seed. */
    public static void bolt(WorldFx fx, Location a, Location b, int segments, double jitter, long seed, Particle p, Object data) {
        java.util.Random r = new java.util.Random(seed);
        Location prev = a.clone();
        for (int i = 1; i <= segments; i++) {
            Location next = a.clone().add(b.toVector().subtract(a.toVector()).multiply(i / (double) segments));
            if (i < segments) next.add((r.nextDouble() - 0.5) * jitter, (r.nextDouble() - 0.5) * jitter, (r.nextDouble() - 0.5) * jitter);
            line(fx, prev, next, 0.25, p, data);
            prev = next;
        }
    }

    /** Particles of quality-dependent count: skipped below {@code min}. */
    public static boolean at(FxContext ctx, Quality min) {
        return ctx.quality().ordinal() >= min.ordinal();
    }
}
