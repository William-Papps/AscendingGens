package com.ascendinggens.fx.bukkit;

import com.ascendinggens.assets.Assets;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The effect vocabulary every choreography is built from: formations, shockwaves, flashes, pillars, ground streaks,
 * flying debris, rising motes. Each call spawns sprites from the VFX library (asset IDs {@code vfx.*}, see
 * art/vfx/sprites.py) and gives them a motion with proper timing: effects pop on fast and settle slowly, expansion is
 * eased out, and everything dissolves through its dissolve frames instead of vanishing.
 *
 * <p>Sizes are in blocks. All flat sprites lie on the XZ plane of their location; {@code tier} is the lowest quality
 * that shows the piece. Anything a viewer's quality or the budget refuses is skipped (calls return null).
 */
public final class Vfx {
    private Vfx() {}

    private static final float RAD = (float) (Math.PI / 180);

    /** Makes a sprite dissolve over its last {@code ticks} ticks (three frames). */
    public static Actor dissolve(Actor a, String asset, int life, int ticks) {
        if (a == null) return null;
        int each = Math.max(1, ticks / 3);
        Assets assets = Assets.get();
        for (int i = 1; i <= 3; i++) a.frame(Math.max(0, life - each * (4 - i)), assets.variant(asset, "_f" + i));
        return a;
    }

    /**
     * A flat sprite on the ground or in the sky that spins and changes size along a curve (formations, seals,
     * vortices, decals). {@code size} is its diameter in blocks over time (ticks); it dissolves over its last 8 ticks.
     */
    public static Actor disc(WorldFx fx, String asset, Location at, Quality tier, int life, Curve size, float spinDegPerTick, float angle0) {
        Actor a = fx.sprite(asset, at, tier, Display.Billboard.FIXED, life, 2, (age, m) -> {
            float s = Math.max(0.001f, size.f(age));
            m.rotateY((angle0 + spinDegPerTick * age) * RAD).scale(s, 1, s);
        });
        return dissolve(a, asset, life, 8);
    }

    /**
     * A disc overhead, for people looking up at it. The client lights a display's faces from above whatever its
     * brightness, so the underside of a flat sprite is drawn at 40 %; mirroring it in Y turns its shading over and the
     * side seen from below is the bright one.
     */
    public static Actor sky(WorldFx fx, String asset, Location at, Quality tier, int life, Curve size, float spinDegPerTick, float angle0) {
        Actor a = fx.sprite(asset, at, tier, Display.Billboard.FIXED, life, 2, (age, m) -> {
            float s = Math.max(0.001f, size.f(age));
            m.rotateY((angle0 + spinDegPerTick * age) * RAD).scale(s, -1, s);
        });
        return dissolve(a, asset, life, 8);
    }

    /**
     * One bone of a rig used as a prop (a sword, a feather, a rock): the motion works in blocks, the bone's own model
     * scale is applied here. One model unit of the rig is 1/16 block at scale 1.
     */
    public static Actor prop(WorldFx fx, com.ascendinggens.fx.rig.Rig rig, String bone, Location anchor, Quality tier, int life, int step, Actor.Motion motion) {
        com.ascendinggens.fx.rig.Rig.Bone b = rig.bones().get(rig.bone(bone));
        float ms = b.modelScale();
        return fx.model(b.asset(), anchor, tier, life, step, (age, m) -> {
            motion.at(age, m);
            m.scale(ms);
        });
    }

    /** As {@link #disc} but tilted: {@code pitch} and {@code roll} in degrees (formations standing in the air). */
    public static Actor disc(WorldFx fx, String asset, Location at, Quality tier, int life, Curve size, float spinDegPerTick, float angle0, float pitch, float yaw) {
        Actor a = fx.sprite(asset, at, tier, Display.Billboard.FIXED, life, 2, (age, m) -> {
            float s = Math.max(0.001f, size.f(age));
            m.rotateY(yaw * RAD).rotateX(pitch * RAD).rotateY((angle0 + spinDegPerTick * age) * RAD).scale(s, 1, s);
        });
        return dissolve(a, asset, life, 8);
    }

    /**
     * A shockwave ring racing outwards along the ground: most of the distance in the first third of its life, then it
     * slows and breaks up.
     */
    public static Actor shockwave(WorldFx fx, String asset, Location at, Quality tier, float from, float to, int life) {
        return shockwave(fx, asset, at, tier, from, to, life, false);
    }

    /** As {@link #shockwave}; {@code sky}: the ring is overhead and seen from below (see {@link #sky}). */
    public static Actor shockwave(WorldFx fx, String asset, Location at, Quality tier, float from, float to, int life, boolean sky) {
        Curve size = Curve.from(from).to(life, to, Ease.OUT_EXPO).build();
        Actor a = fx.sprite(asset, at, tier, Display.Billboard.FIXED, life, 1, (age, m) -> {
            float s = size.f(age);
            m.scale(s, sky ? -1 : 1, s);
        });
        return dissolve(a, asset, life, Math.max(3, life / 2));
    }

    /**
     * An impact flash facing the camera: full size within a tick, gone within {@code life} (keep it under 6 ticks).
     * Viewers with reduced flashes don't get it.
     */
    public static Actor flash(WorldFx fx, String asset, Location at, Quality tier, float size, int life) {
        Curve c = Curve.from(size * 0.3).to(1, size, Ease.OUT_QUAD).to(life, size * 0.15, Ease.IN_QUAD).build();
        Actor a = fx.sprite(asset, at, tier, true, Display.Billboard.CENTER, life, 1, (age, m) -> m.scale(c.f(age)));
        return dissolve(a, asset, life, Math.max(2, life / 2));
    }

    /** A sprite that always faces the camera, with its size over time (orbs, puffs, glints). */
    public static Actor billboard(WorldFx fx, String asset, Location at, Quality tier, int life, Curve size) {
        Actor a = fx.sprite(asset, at, tier, Display.Billboard.CENTER, life, 2, (age, m) -> m.scale(Math.max(0.001f, size.f(age))));
        return dissolve(a, asset, life, Math.min(6, life / 2));
    }

    /**
     * A pillar of light from the ground: it shoots up to {@code height} within 3 ticks at full {@code width}, then
     * thins away over the rest of its life.
     */
    public static Actor pillar(WorldFx fx, String asset, Location at, Quality tier, float width, float height, int life) {
        Curve h = Curve.from(height * 0.1).to(3, height, Ease.OUT_EXPO).build();
        Curve w = Curve.from(width * 0.4).to(2, width, Ease.OUT_QUAD).to(life, width * 0.05, Ease.IN_QUAD).build();
        Actor a = fx.sprite(asset, at, tier, Display.Billboard.FIXED, life, 1, (age, m) -> {
            float ww = w.f(age) * 4;                 // the pillar sprite is a quarter block wide
            m.scale(ww, h.f(age), ww);
        });
        return dissolve(a, asset, life, Math.max(3, life / 3));
    }

    /**
     * Lines of energy racing outwards along the ground from a point, evenly spread (with a little jitter).
     */
    public static void streaks(WorldFx fx, String asset, Location at, Quality tier, int count, float from, float to, float length, int life, Random rnd) {
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * (i + rnd.nextFloat() * 0.6f) / count);
            float reach = to * (0.75f + rnd.nextFloat() * 0.25f);
            Curve dist = Curve.from(from).to(life, reach, Ease.OUT_CUBIC).build();
            Curve len = Curve.from(length * 0.3).to(life * 0.4, length, Ease.OUT_QUAD).to(life, length * 0.5, Ease.IN_QUAD).build();
            Actor a = fx.sprite(asset, at, tier, Display.Billboard.FIXED, life, 1, (age, m) -> {
                // the streak sprite is 1/4 x 1 block, pointing to -Z
                m.rotateY(ang).translate(0, 0, -dist.f(age)).scale(len.f(age) * 0.9f, 1, len.f(age));
            });
            dissolve(a, asset, life, Math.max(3, life / 2));
        }
    }

    /**
     * Motes rising in a spiral from a ring on the ground to a point above (energy being drawn up into a formation).
     */
    public static void risingMotes(WorldFx fx, String asset, Location from, Quality tier, int count, float radius, float height, int life, int stagger, Random rnd) {
        for (int i = 0; i < count; i++) {
            float ang0 = (float) (Math.PI * 2 * i / count) + rnd.nextFloat();
            float turns = 0.6f + rnd.nextFloat() * 0.5f;
            float size = 0.35f + rnd.nextFloat() * 0.3f;
            int delay = stagger <= 0 ? 0 : rnd.nextInt(stagger);
            int own = life - delay;
            if (own < 6) continue;
            Actor a = fx.sprite(asset, from, tier, Display.Billboard.CENTER, life, 2, (age, m) -> {
                float t = Math.max(0, age - delay) / own;
                float e = (float) Ease.IN_QUAD.at(Math.min(1, t));
                float r = radius * (1 - e);
                float ang = ang0 + turns * 6.2832f * e;
                float s = age < delay ? 0.001f : size * (float) Math.sin(Math.PI * Math.min(1, t * 1.1f + 0.08f));
                m.translate((float) Math.cos(ang) * r, height * e, (float) Math.sin(ang) * r).scale(Math.max(0.001f, s));
            });
            if (a == null) return;
        }
    }

    /**
     * Embers drifting up from around a point and dying out (the aftermath of an impact).
     */
    public static void embers(WorldFx fx, String asset, Location at, Quality tier, int count, float radius, float rise, int life, Random rnd) {
        for (int i = 0; i < count; i++) {
            float ang = rnd.nextFloat() * 6.2832f, r = radius * (float) Math.sqrt(rnd.nextFloat());
            float x = (float) Math.cos(ang) * r, z = (float) Math.sin(ang) * r;
            float up = rise * (0.5f + rnd.nextFloat() * 0.5f), sway = 0.3f + rnd.nextFloat() * 0.5f, ph = rnd.nextFloat() * 6f;
            float size = 0.25f + rnd.nextFloat() * 0.3f;
            int own = (int) (life * (0.6f + rnd.nextFloat() * 0.4f));
            Actor a = fx.sprite(asset, at, tier, Display.Billboard.CENTER, own, 2, (age, m) -> {
                float t = age / own;
                m.translate(x + (float) Math.sin(ph + age * 0.15f) * sway, up * (float) Ease.OUT_QUAD.at(t), z + (float) Math.cos(ph + age * 0.12f) * sway)
                        .scale(Math.max(0.001f, size * (1 - t * t)));
            });
            if (a == null) return;
        }
    }

    /** The blocks around a point that debris may be made of (never air; falls back to stone and deepslate). */
    public static List<BlockData> debrisPalette(Location at, int radius) {
        List<BlockData> out = new ArrayList<>();
        Block centre = at.getBlock();
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) for (int dy = -2; dy <= 0; dy++) {
            if (!at.getWorld().isChunkLoaded((centre.getX() + dx) >> 4, (centre.getZ() + dz) >> 4)) continue;
            Block b = centre.getRelative(dx, dy, dz);
            Material type = b.getType();
            if (type.isAir() || !type.isOccluding()) continue;
            out.add(b.getBlockData());
            if (out.size() >= 12) return out;
        }
        if (out.isEmpty()) {
            out.add(Material.STONE.createBlockData());
            out.add(Material.DEEPSLATE.createBlockData());
            out.add(Material.COBBLESTONE.createBlockData());
        }
        return out;
    }

    /**
     * Chunks of the ground thrown up and outwards: tumbling block displays on ballistic arcs that shrink away as they
     * come down. Purely visual: no block in the world is touched.
     *
     * @param power how hard they are thrown (blocks a tick; 0.5 is a solid hit)
     */
    public static void debris(WorldFx fx, Location at, Quality tier, List<BlockData> palette, int count, float radius, float power, int life, Random rnd) {
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * (i + rnd.nextFloat()) / count);
            float r0 = radius * (0.2f + rnd.nextFloat() * 0.8f);
            float out = power * (0.35f + rnd.nextFloat() * 0.65f), upv = power * (0.9f + rnd.nextFloat() * 1.3f);
            float size = 0.28f + rnd.nextFloat() * rnd.nextFloat() * 0.75f;
            float wx = (rnd.nextFloat() - 0.5f) * 0.5f, wy = (rnd.nextFloat() - 0.5f) * 0.5f, wz = (rnd.nextFloat() - 0.5f) * 0.5f;
            float cos = (float) Math.cos(ang), sin = (float) Math.sin(ang);
            int own = (int) (life * (0.7f + rnd.nextFloat() * 0.3f));
            BlockData data = palette.get(rnd.nextInt(palette.size()));
            Actor a = fx.block(data, at, tier, own, 2, (age, m) -> {
                float t = age / own;
                float d = r0 + out * age;
                float y = upv * age - 0.045f * age * age;
                float s = size * (t < 0.12f ? t / 0.12f : t > 0.7f ? Math.max(0.001f, (1 - t) / 0.3f) : 1);
                m.translate(cos * d, y, sin * d).rotateXYZ(wx * age, wy * age, wz * age).scale(Math.max(0.001f, s)).translate(-0.5f, -0.5f, -0.5f);
            });
            if (a == null) return;
        }
    }

    /**
     * Where an effect aimed at {@code at} stands: on top of what people can see there.
     * <ul>
     *   <li>on water (a bobber, a spot over a lake): the water's surface, never the lake floor;</li>
     *   <li>in a field: the tops of the crops, so nothing that lies flat is buried under the leaves;</li>
     *   <li>anywhere else: the top of the highest solid block near the struck one.</li>
     * </ul>
     */
    public static Location ground(Location at) {
        Location l = at.clone();
        if (l.getWorld() == null || !l.isChunkLoaded()) return l;
        Block b = l.getBlock();
        int steps = 0;
        if (floor(b)) {
            while (steps++ < 4 && b.getRelative(0, 1, 0).getType().isOccluding()) b = b.getRelative(0, 1, 0);
        } else {
            while (steps++ < 8 && !floor(b) && !water(b) && b.getY() > l.getWorld().getMinHeight()) b = b.getRelative(0, -1, 0);
            if (water(b)) return surface(l, b);
            if (!floor(b)) return l;
        }
        return new Location(l.getWorld(), b.getX() + 0.5, b.getY() + 1.0 + cover(b), b.getZ() + 0.5);
    }

    /** The surface of the water column that {@code b} is part of, straight above or below {@code at}. */
    private static Location surface(Location at, Block b) {
        int steps = 0;
        while (steps++ < 24 && water(b.getRelative(0, 1, 0))) b = b.getRelative(0, 1, 0);
        return new Location(at.getWorld(), at.getX(), b.getY() + 0.92, at.getZ());
    }

    private static boolean water(Block b) {
        return switch (b.getType()) {
            case WATER, BUBBLE_COLUMN, KELP, KELP_PLANT, SEAGRASS, TALL_SEAGRASS -> true;
            default -> false;
        };
    }

    /** A block an effect can stand on. Farmland and paths are a little lower than a block, so they don't "occlude". */
    private static boolean floor(Block b) {
        Material m = b.getType();
        return m.isOccluding() || m == Material.FARMLAND || m == Material.DIRT_PATH;
    }

    /**
     * How many blocks of plants stand on a floor block (0 to 2). The neighbours count too: the crop that was just cut
     * or a path through the field doesn't let an effect sink between the rows around it.
     */
    private static int cover(Block floor) {
        int plants = 0, tall = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (!floor.getWorld().isChunkLoaded((floor.getX() + dx) >> 4, (floor.getZ() + dz) >> 4)) continue;
            if (!plant(floor.getRelative(dx, 1, dz))) continue;
            plants++;
            if (plant(floor.getRelative(dx, 2, dz))) tall++;
        }
        return plants < 3 ? 0 : tall < 3 ? 1 : 2;
    }

    /**
     * True when something standing at {@code angle} around {@code centre}, or moving out from radius {@code from} to
     * {@code to} along it, would come within {@code margin} blocks of the caster: upright pieces leave that place out,
     * or they fill the caster's view.
     */
    public static boolean crosses(org.bukkit.entity.Player caster, Location centre, float angle, float from, float to, float margin) {
        Location p = caster.getLocation();
        if (p.getWorld() != centre.getWorld()) return false;
        double px = p.getX() - centre.getX(), pz = p.getZ() - centre.getZ(), dx = Math.cos(angle), dz = Math.sin(angle);
        double along = Math.max(Math.min(from, to), Math.min(Math.max(from, to), px * dx + pz * dz));
        return Math.hypot(px - dx * along, pz - dz * along) < margin;
    }

    private static boolean plant(Block b) {
        Material m = b.getType();
        return !m.isAir() && m != Material.LIGHT && m != Material.STRUCTURE_VOID && !b.isLiquid() && b.isPassable();
    }

    /**
     * A flat sprite that leans back like a dish on its near edge, its face to somebody standing towards +Z of
     * {@code yaw} (the caster, for {@code yaw(cast.facing())}). Flat on the ground a ring is nearly edge-on for a person
     * standing in a field; leant by 35 to 45 degrees it reads as a circle and stays clear of the crops at any size.
     */
    public static Actor dish(WorldFx fx, String asset, Location at, Quality tier, int life, int step, Curve size, float spinDegPerTick, float angle0,
                             float leanDeg, float yaw, int dissolve) {
        float lift = 0.5f * (float) Math.sin(leanDeg * RAD);
        Actor a = fx.sprite(asset, at, tier, Display.Billboard.FIXED, life, step, (age, m) -> {
            float s = Math.max(0.001f, size.f(age));
            m.translate(0, s * lift, 0).rotateY(yaw).rotateX(leanDeg * RAD).rotateY((angle0 + spinDegPerTick * age) * RAD).scale(s, 1, s);
        });
        return dissolve(a, asset, life, dissolve);
    }

    /** Builds a matrix writer for one-off motions: translate to (x, y, z), then scale. */
    public static Actor.Motion still(float x, float y, float z, float size) {
        return (age, m) -> m.translate(x, y, z).scale(size);
    }

    /** The {@code rotateY} angle (radians) that turns a flat sprite's forward (-Z) onto a horizontal direction. */
    public static float yaw(org.bukkit.util.Vector dir) {
        return (float) Math.atan2(-dir.getX(), -dir.getZ());
    }

    /**
     * A mote that leaves {@code from}, hangs a beat and is then drawn into {@code to} faster and faster on a bowed arc,
     * shrinking as it arrives (rewards flying to the cultivator). {@code bow}: sideways bulge in blocks (sign = side),
     * {@code lift}: upward bulge.
     */
    public static Actor flyTo(WorldFx fx, String asset, Location from, Location to, Quality tier, int life, float size, float bow, float lift) {
        float dx = (float) (to.getX() - from.getX()), dy = (float) (to.getY() - from.getY()), dz = (float) (to.getZ() - from.getZ());
        float hl = (float) Math.hypot(dx, dz);
        float sx = hl < 1e-4f ? 1 : -dz / hl, sz = hl < 1e-4f ? 0 : dx / hl;
        Curve travel = Curve.from(0).to(life * 0.28, 0.16, Ease.OUT_QUAD).to(life, 1, Ease.IN_CUBIC).build();
        return fx.sprite(asset, from, tier, Display.Billboard.CENTER, life, 1, (age, m) -> {
            float u = travel.f(age), arc = (float) Math.sin(Math.PI * u);
            m.translate(dx * u + sx * bow * arc, dy * u + lift * arc, dz * u + sz * bow * arc).scale(Math.max(0.001f, size * (1 - 0.55f * u * u)));
        });
    }

    /** Something that springs up to its size, holds and dissolves, facing the camera (icons, glints, puffs). */
    public static Actor pop(WorldFx fx, String asset, Location at, Quality tier, float size, int life) {
        Curve c = Curve.from(size * 0.15).to(Math.min(4, life * 0.4), size, Ease.OUT_BACK).build();
        Actor a = fx.sprite(asset, at, tier, Display.Billboard.CENTER, life, 1, (age, m) -> m.scale(Math.max(0.001f, c.f(age))));
        return dissolve(a, asset, life, Math.max(3, life / 3));
    }

    /**
     * A ribbon of energy stretched from one point to another (chains, tethers, arcs between things). Ribbon sprites
     * are one block long along X and a quarter block high. Keep the slope under ~45 degrees.
     */
    public static Actor link(WorldFx fx, String asset, Location a, Location b, Quality tier, float width, int life) {
        float dx = (float) (b.getX() - a.getX()), dy = (float) (b.getY() - a.getY()), dz = (float) (b.getZ() - a.getZ());
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-3f) return null;
        float yaw = (float) Math.atan2(-dz, dx), pitch = (float) Math.asin(dy / len);
        Curve grow = Curve.from(0.05).to(2, 1, Ease.OUT_QUAD).build();
        Actor r = fx.sprite(asset, a, tier, Display.Billboard.FIXED, life, 1, (age, m) -> {
            float g = grow.f(age);
            // grows out of a towards b
            m.rotateY(yaw).rotateZ(pitch).translate(len * g / 2, 0, 0).scale(len * g, width * 4, width * 4);
        });
        return dissolve(r, asset, life, Math.max(2, life / 2));
    }

    /**
     * A fountain of motes thrown up and outwards from a point, falling back under gravity and shrinking away (grain,
     * pearls, sparks, spray). {@code out} / {@code up}: speeds in blocks a tick (0.25 / 0.5 is a lively burst).
     */
    public static void fountain(WorldFx fx, String asset, Location at, Quality tier, int count, float out, float up, float size, int life, Random rnd) {
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * (i + rnd.nextFloat()) / count);
            float vo = out * (0.25f + rnd.nextFloat() * 0.75f), vu = up * (0.6f + rnd.nextFloat() * 0.6f);
            float cos = (float) Math.cos(ang), sin = (float) Math.sin(ang), sz = size * (0.6f + rnd.nextFloat() * 0.6f);
            int own = (int) (life * (0.7f + rnd.nextFloat() * 0.3f));
            Actor a = fx.sprite(asset, at, tier, Display.Billboard.CENTER, own, 2, (age, m) -> {
                float t = age / own;
                m.translate(cos * vo * age, vu * age - 0.04f * age * age, sin * vo * age).scale(Math.max(0.001f, sz * (1 - t * t)));
            });
            if (a == null) return;
        }
    }

    /**
     * A sprite thrown from one point to another on a ballistic arc, nose along its path (leaping fish, tossed things).
     * The sprite's own "forward" is +X (card sprites painted facing right); its tilt is kept under 40 degrees so it
     * keeps its light.
     */
    public static Actor leap(WorldFx fx, String asset, Location from, Location to, Quality tier, float height, float size, int life) {
        float dx = (float) (to.getX() - from.getX()), dy = (float) (to.getY() - from.getY()), dz = (float) (to.getZ() - from.getZ());
        float hl = Math.max(1e-3f, (float) Math.hypot(dx, dz));
        float yaw = (float) Math.atan2(-dz, dx);
        Actor a = fx.sprite(asset, from, tier, Display.Billboard.FIXED, life, 1, (age, m) -> {
            float u = Math.min(1, age / (float) life);
            float y = dy * u + height * 4 * u * (1 - u);
            float slope = (dy + height * 4 * (1 - 2 * u)) / hl;
            float tilt = Math.max(-0.7f, Math.min(0.7f, (float) Math.atan(slope)));
            float s = size * Math.min(1, Math.min(age / 2f, (life - age) / 2f + 0.3f));
            m.translate(dx * u, y, dz * u).rotateY(yaw).rotateZ(tilt).scale(Math.max(0.001f, s));
        });
        return a;
    }

    static Matrix4f id() { return new Matrix4f(); }
}
