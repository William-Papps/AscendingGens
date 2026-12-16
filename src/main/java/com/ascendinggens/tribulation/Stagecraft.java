package com.ascendinggens.tribulation;

import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.bukkit.Actor;
import com.ascendinggens.fx.bukkit.Light;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.fx.rig.Rig;
import com.ascendinggens.fx.rig.Rigs;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;
import java.util.function.Supplier;

/**
 * The pieces every realm's ceremony is made of: rings and shockwaves, columns, mist, gathering qi, lightning and its
 * arcs, the storm, heaven's handwriting, things that fly into the cultivator, their aura. Sizes are blocks, times are
 * ticks, colours 0xRRGGBB. Colour, timing and place are the sequence's choice: no two realms should use them alike.
 */
public final class Stagecraft {
    private Stagecraft() {}

    public static final int GOLD = 0xFFC24A, WARM = 0xFFE9B0, VIOLET = 0xB07CFF, WHITE = 0xFFFFFF;
    private static final float TAU = (float) (Math.PI * 2);

    /** Comes up over {@code in} ticks, holds, goes over the last {@code out}. */
    public static Curve fade(double peak, int in, int life, int out) {
        return Curve.from(0).to(Math.max(1, in), peak, Ease.OUT_QUAD).hold(Math.max(in + 1, life - out)).to(life, 0, Ease.IN_QUAD).build();
    }

    /** At full strength at once, then dying away. */
    public static Curve decay(double peak, int hold, int life) {
        return Curve.from(peak).hold(Math.max(1, hold)).to(life, 0, Ease.OUT_QUAD).build();
    }

    // ------------------------------------------------------------------ ground

    /** A ring of light racing out over the ground. */
    public static void pulse(WorldFx fx, Location at, int rgb, double from, double to, int life, Quality tier) {
        Light.of(fx, "vfx.trib.ring").at(at.clone().add(0, 0.12, 0)).flat().tier(tier).color(rgb).life(life).step(1)
                .size(Curve.from(from).to(life, to, Ease.OUT_CUBIC).build()).alpha(decay(1, life / 4, life)).show();
    }

    /** Rings on still water. */
    public static void ripple(WorldFx fx, Location at, int rgb, double to, int life, double strength) {
        Light.of(fx, "vfx.trib.ripple").at(at.clone().add(0, 0.09, 0)).flat().tier(Quality.REDUCED).color(rgb).life(life).step(2)
                .size(Curve.from(0.6).to(life, to, Ease.OUT_QUAD).build()).alpha(fade(strength, 4, life, life * 2 / 3)).show();
    }

    /** A shockwave: a wall of light running outwards, high at first, sinking as it goes. */
    public static void wave(WorldFx fx, Location at, int rgb, double diameter, double height, int life, Quality tier) {
        Curve d = Curve.from(1).to(life, diameter, Ease.OUT_CUBIC).build(), h = Curve.from(height * 0.4).to(life * 0.25, height, Ease.OUT_QUAD).to(life, height * 0.15, Ease.IN_QUAD).build();
        Light.of(fx, "vfx.trib.wall").at(at.clone().add(0, 0.02, 0)).tier(tier).color(rgb).life(life).step(1).alpha(decay(0.8, life / 3, life))
                .motion((age, m) -> m.rotateY(age * 0.012f).scale(d.f(age), h.f(age), d.f(age))).show();
    }

    // ------------------------------------------------------------------ light

    /** A soft flash of light at a point that swells and dies. */
    public static void burst(WorldFx fx, Location at, int rgb, double size, int life) {
        Light.of(fx, "vfx.trib.glow").at(at).flash().color(rgb).life(life).step(1)
                .size(Curve.from(size * 0.35).to(2, size, Ease.OUT_QUAD).to(life, size * 1.25, Ease.OUT_QUAD).build()).alpha(decay(1, 2, life)).show();
    }

    public static Actor glow(WorldFx fx, Location at, int rgb, Curve size, Curve alpha, int life) {
        return Light.of(fx, "vfx.trib.glow").at(at).color(rgb).size(size).alpha(alpha).life(life).show();
    }

    /** Light shafts turning slowly behind something bright. */
    public static void rays(WorldFx fx, Location at, int rgb, Curve size, Curve alpha, int life, float spin) {
        Light.of(fx, "vfx.trib.rays").at(at).tier(Quality.REDUCED).color(rgb).size(size).alpha(alpha).spin(spin, 0).life(life).show();
        Light.of(fx, "vfx.trib.rays").at(at).tier(Quality.FULL).color(rgb).size(size).alpha(alpha).spin(-spin * 0.7f, 40).life(life).show();
    }

    /** A column of light standing on {@code at}: it shoots up (or down), holds, and thins away. */
    public static void column(WorldFx fx, Location at, int rgb, double width, double height, int life, boolean fromSky) {
        Curve w = Curve.from(width * 0.25).to(3, width, Ease.OUT_QUAD).hold(life * 0.45).to(life, width * 0.08, Ease.IN_QUAD).build();
        Curve h = fromSky ? Curve.constant(height) : Curve.from(height * 0.05).to(5, height, Ease.OUT_EXPO).build();
        Light.of(fx, "vfx.trib.beam").at(at).upright().color(rgb).size(w, h).alpha(decay(1, life / 2, life)).life(life).step(1).show();
        Curve wide = Curve.from(width).to(4, width * 2.6, Ease.OUT_QUAD).to(life, width * 1.4, Ease.IN_QUAD).build();
        Light.of(fx, "vfx.trib.beam").at(at).upright().tier(Quality.REDUCED).color(rgb).size(wide, h).alpha(decay(0.4, life / 3, life)).life(life).step(2).show();
    }

    /** Glints and motes drifting up from an area and going out. */
    public static void motes(WorldFx fx, Location at, int rgb, int count, double radius, double rise, int life, Quality tier, Random rnd) {
        for (int i = 0; i < count; i++) {
            float a = rnd.nextFloat() * TAU, r = (float) (radius * Math.sqrt(rnd.nextFloat())), ph = rnd.nextFloat() * 6;
            float up = (float) (rise * (0.5 + rnd.nextFloat() * 0.5)), y0 = rnd.nextFloat() * 0.8f;
            int own = Math.max(8, (int) (life * (0.6 + rnd.nextFloat() * 0.4)));
            double size = 0.18 + rnd.nextFloat() * 0.26;
            Light.of(fx, rnd.nextInt(3) == 0 ? "vfx.trib.glint" : "vfx.trib.orb").at(at).tier(tier).color(rgb).life(own).step(3)
                    .size(Curve.from(0.02).to(own * 0.2, size, Ease.OUT_QUAD).hold(own * 0.6).to(own, 0.02, Ease.IN_QUAD).build())
                    .move((age, v) -> v.set((float) Math.cos(a) * r + (float) Math.sin(ph + age * 0.07f) * 0.5f, y0 + up * age / own,
                            (float) Math.sin(a) * r + (float) Math.cos(ph + age * 0.06f) * 0.5f)).show();
        }
    }

    // ------------------------------------------------------------------ cloud

    /** Banks of cloud drifting slowly around a place, in a ring from {@code rIn} to {@code rOut}. */
    public static void mist(WorldFx fx, Location at, int rgb, double alpha, int count, double rIn, double rOut, double y, double size, int life, Quality tier, Random rnd) {
        for (int i = 0; i < count; i++) {
            float a = TAU * (i + rnd.nextFloat() * 0.7f) / count, turn = (rnd.nextFloat() * 0.5f + 0.35f) * (rnd.nextBoolean() ? 0.006f : -0.006f);
            float r = (float) (rIn + (rOut - rIn) * rnd.nextFloat()), dy = (float) (y + rnd.nextFloat() * size * 0.18);
            double s = size * (0.7 + rnd.nextFloat() * 0.6);
            int in = 14 + rnd.nextInt(14);
            Light.of(fx, "vfx.trib.puff_" + rnd.nextInt(3)).at(at).tier(tier).color(rgb).life(life).step(5)
                    .size(Curve.from(s * 0.6).to(life, s * 1.25, Ease.OUT_QUAD).build(), Curve.from(s * 0.35).to(life, s * 0.62, Ease.OUT_QUAD).build())
                    .alpha(fade(alpha * (0.7 + rnd.nextFloat() * 0.3), in, life, life / 3))
                    .move((age, v) -> v.set((float) Math.cos(a + turn * age) * r, dy, (float) Math.sin(a + turn * age) * r)).show();
        }
    }

    /** Dust thrown outwards along the ground by an impact. */
    public static void dust(WorldFx fx, Location at, int rgb, int count, double from, double to, double size, int life, Quality tier, Random rnd) {
        for (int i = 0; i < count; i++) {
            float a = TAU * (i + rnd.nextFloat() * 0.8f) / count;
            Curve r = Curve.from(from).to(life, from + (to - from) * (0.7 + rnd.nextFloat() * 0.3), Ease.OUT_CUBIC).build();
            double s = size * (0.7 + rnd.nextFloat() * 0.6);
            Light.of(fx, "vfx.trib.puff_" + rnd.nextInt(3)).at(at).tier(tier).color(rgb).life(life).step(2)
                    .size(Curve.from(s * 0.4).to(life, s * 1.5, Ease.OUT_QUAD).build()).alpha(decay(0.75, life / 5, life))
                    .move((age, v) -> v.set((float) Math.cos(a) * r.f(age), (float) (s * 0.3 + age * 0.02), (float) Math.sin(a) * r.f(age))).show();
        }
    }

    /** The storm over a tribulation: it winds itself together, hangs, and is torn open at the end. */
    public static void storm(WorldFx fx, Scene s, Location at, double diameter, int life, int gather, Random rnd) {
        Curve size = Curve.from(diameter * 0.35).to(gather, diameter, Ease.OUT_CUBIC).hold(life - 26).to(life, diameter * 1.5, Ease.IN_QUAD).build();
        Curve a = Curve.from(0).to(gather, 1, Ease.IN_OUT_SINE).hold(life - 26).to(life, 0, Ease.IN_QUAD).build();
        Light.of(fx, "vfx.trib.canopy").at(at).flat().size(size).alpha(a).spin(0.22f, 0).life(life).step(4).show();
        Light.of(fx, "vfx.trib.canopy").at(at.clone().add(0, 2.2, 0)).flat().tier(Quality.REDUCED).size(size).alpha(a).spin(0.13f, 130).life(life).step(4).show();
        // banks of cloud roll in around the edge, low over the land
        int n = s.n(13);
        for (int i = 0; i < n; i++) {
            float a0 = TAU * (i + rnd.nextFloat() * 0.6f) / n, r = (float) (diameter * (0.45 + rnd.nextFloat() * 0.12)), dy = -3 - rnd.nextFloat() * 7;
            double size2 = diameter * (0.24 + rnd.nextFloat() * 0.12);
            int in = 20 + rnd.nextInt(Math.max(1, gather));
            Light.of(fx, "vfx.trib.smoke_" + rnd.nextInt(3)).at(at).tier(i % 3 == 0 ? Quality.REDUCED : Quality.FULL).life(life).step(5)
                    .size(Curve.from(size2 * 0.7).to(life, size2 * 1.2, Ease.OUT_QUAD).build(), Curve.from(size2 * 0.36).to(life, size2 * 0.56, Ease.OUT_QUAD).build())
                    .alpha(fade(0.95, in, life, 26)).move((age, v) -> {
                        float b = a0 + age * 0.0022f;
                        v.set((float) Math.cos(b) * r, dy, (float) Math.sin(b) * r);
                    }).show();
        }
    }

    /** Lightning running through the storm: it lights up from inside for a moment. */
    public static void stormLight(WorldFx fx, Location at, int rgb, double diameter, int age, double strength) {
        Light.of(fx, "vfx.trib.canopy_lit").at(at.clone().add(0, -0.25, 0)).flat().flash().color(rgb).size(diameter).spin(0.22f, 0.22f * age)
                .alpha(Curve.from(strength).hold(2).to(5, strength * 0.35, Ease.OUT_QUAD).to(11, 0, Ease.OUT_QUAD).build()).life(11).step(4).show();
    }

    // ------------------------------------------------------------------ lightning

    /** A bolt from the sky onto a point, with the light and ring of its strike. One flash that dies away: it never strobes. */
    public static void bolt(WorldFx fx, Location hit, int rgb, double height, double power, Random rnd) {
        Light.of(fx, "vfx.trib.bolt_" + rnd.nextInt(4)).at(hit).upright().color(rgb).size(Curve.constant(height / 3 * power), Curve.constant(height))
                .alpha(Curve.from(1).hold(3).to(6, 0.6, Ease.OUT_QUAD).to(11, 0, Ease.OUT_QUAD).build()).life(11).step(11).show();
        burst(fx, hit.clone().add(0, 0.8, 0), rgb, 4.5 * power, 8);
        pulse(fx, hit, rgb, 0.8, 5 * power, 10, Quality.REDUCED);
        for (int i = 0; i < 4; i++) {
            float a = rnd.nextFloat() * TAU;
            Location to = hit.clone().add(Math.cos(a) * 2.2 * power, rnd.nextFloat() * 0.8, Math.sin(a) * 2.2 * power);
            arc(fx, hit.clone().add(0, 0.2, 0), to, hit.clone().add(0, 3, 0), rgb, 0.5, 5 + rnd.nextInt(4), Quality.FULL, rnd);
        }
    }

    /** An electric arc between two points, its flat side to {@code eye}. */
    public static void arc(WorldFx fx, Location a, Location b, Location eye, int rgb, double width, int life, Quality tier, Random rnd) {
        thread(fx, "vfx.trib.arc_" + rnd.nextInt(3), a, b, eye, rgb, width * 4, decay(1, life / 3, life), life, tier);
    }

    /** A picture that runs along X (arc, chain), stretched between two points. */
    public static Actor thread(WorldFx fx, String asset, Location a, Location b, Location eye, int rgb, double width, Curve alpha, int life, Quality tier) {
        Vector3f d = b.toVector().subtract(a.toVector()).toVector3f();
        float len = d.length();
        if (len < 0.05f) return null;
        Location mid = a.clone().add(b).multiply(0.5);
        Quaternionf q = Light.along(d, eye.toVector().subtract(mid.toVector()).toVector3f());
        return Light.of(fx, asset).at(mid).turned(q).tier(tier).color(rgb).size(Curve.constant(len), Curve.constant(width)).alpha(alpha).life(life).step(Math.max(2, life)).show();
    }

    // ------------------------------------------------------------------ gathering

    /**
     * Threads of energy streaming in to a point on spirals, faster the closer they get.
     *
     * @param tilt 0 = they come in flat over the ground, 1 = from all around
     */
    public static void inflow(WorldFx fx, Scene s, Location to, int rgb, int count, double radius, double tilt, double length, int life, int stagger, Quality tier, Random rnd) {
        Vector3f eye = s.eyes.toVector().subtract(to.toVector()).toVector3f();
        for (int i = 0; i < count; i++) {
            float a0 = TAU * (i + rnd.nextFloat()) / count, turns = 0.35f + rnd.nextFloat() * 0.45f, r0 = (float) (radius * (0.75 + rnd.nextFloat() * 0.35));
            float el = (float) ((rnd.nextFloat() - 0.35) * Math.PI * 0.5 * tilt), w = (float) (0.16 + rnd.nextFloat() * 0.16);
            int delay = stagger <= 0 ? 0 : rnd.nextInt(stagger), own = life + delay;
            Light.Move path = (age, v) -> {
                float u = Math.max(0, Math.min(1, (age - delay) / life)), e = u * u * (0.35f + 0.65f * u), r = r0 * (1 - e), a = a0 + turns * TAU * e;
                float c = (float) Math.cos(el * (1 - e));
                v.set((float) Math.cos(a) * r * c, (float) Math.sin(el) * r + (1 - e) * 0.6f, (float) Math.sin(a) * r * c);
            };
            Curve alpha = Curve.from(0).hold(Math.max(1, delay)).to(delay + life * 0.3, 0.9, Ease.OUT_QUAD).hold(delay + life * 0.85).to(own, 0, Ease.IN_QUAD).build();
            Light.of(fx, "vfx.trib.streak").at(to).tier(tier).color(rgb).life(own).step(2).alpha(alpha).motion((age, m) -> {
                Vector3f p = new Vector3f(), q = new Vector3f();
                path.at(age, p);
                path.at(age + 1.2f, q);
                float speed = q.sub(p).length();
                float len = (float) (length * (0.35 + Math.min(1.3, speed * 1.6)));
                m.translate(p).rotate(Light.along(q, new Vector3f(eye).sub(p))).scale(Math.max(0.01f, len), w, 1);
            }).show();
        }
    }

    /** Lights that leave a place and sink into the cultivator, wherever they have walked to. */
    public static void intoOwner(WorldFx fx, Scene s, Location from, String asset, int rgb, int count, double spread, double size, int life, int stagger, Quality tier, Random rnd) {
        Vector3f d0 = from.toVector().subtract(s.chest().toVector()).toVector3f();
        for (int i = 0; i < count; i++) {
            Vector3f start = new Vector3f(d0).add((rnd.nextFloat() - 0.5f) * 2 * (float) spread, (rnd.nextFloat() - 0.3f) * (float) spread, (rnd.nextFloat() - 0.5f) * 2 * (float) spread);
            float bow = (rnd.nextFloat() - 0.5f) * 5, lift = 0.6f + rnd.nextFloat() * 2.2f;
            Vector3f side = new Vector3f(-start.z, 0, start.x + 1e-3f).normalize(bow);
            int delay = stagger <= 0 ? 0 : rnd.nextInt(stagger), own = life + delay;
            double sz = size * (0.6 + rnd.nextFloat() * 0.8);
            Light.of(fx, asset).follow(s::chest).tier(tier).color(rgb).life(own).step(1)
                    .size(Curve.from(sz).hold(delay + life * 0.6).to(own, sz * 0.25, Ease.IN_QUAD).build())
                    .alpha(Curve.from(0).to(Math.max(2, delay * 0.5 + 2), 1, Ease.OUT_QUAD).hold(own - 3).to(own, 0.2, Ease.IN_QUAD).build())
                    .move((age, v) -> {
                        float u = Math.max(0, (age - delay) / life), e = u * u * (3 * u > 1 ? u : 1 / 3f), arc = (float) Math.sin(Math.PI * Math.min(1, e));
                        v.set(start).mul(1 - Math.min(1, e)).add(side.x * arc, lift * arc, side.z * arc);
                    }).show();
        }
    }

    // ------------------------------------------------------------------ heaven's handwriting

    /**
     * When a character begun at {@code start} reaches the cultivator. That is the moment to reveal the realm: until then
     * the character has the middle of the screen, and the title would cover it.
     */
    public static int glyphLands(int start, int each, int hold) { return start + 12 * each + hold + 16; }

    /**
     * Heaven writes the realm's character, stroke by stroke, then it folds up and flies into the cultivator: the one
     * moment every realm shares.
     *
     * @param each ticks per frame of writing (12 frames)
     * @param hold ticks the finished character hangs there
     */
    public static void glyph(WorldFx fx, Scene s, Location at, int rgb, double size, int each, int hold) {
        int write = 12 * each, life = write + hold;
        String asset = "vfx.trib.glyph_" + s.glyph;
        // ink spreads in the air first, so the light reads against any sky; every layer a little further away
        Vector3f away = at.toVector().subtract(s.eyes.toVector()).toVector3f().normalize();
        Location back = at.clone().add(away.x * 1.4, away.y * 1.4, away.z * 1.4), mid = at.clone().add(away.x * 0.7, away.y * 0.7, away.z * 0.7);
        Light.of(fx, "vfx.trib.ink").at(back).life(life + 12).step(2).size(Curve.from(size * 0.5).to(9, size * 1.75, Ease.OUT_CUBIC).to(life + 12, size * 2.05).build())
                .alpha(Curve.from(0).to(5, 0.95, Ease.OUT_QUAD).hold(life - 2).to(life + 12, 0, Ease.IN_QUAD).build()).show();
        Curve grow = Curve.from(size * 0.94).to(life, size * 1.04, Ease.OUT_QUAD).build();
        Light.of(fx, asset).at(at).color(rgb).frames(12, each).size(grow).life(life).step(4).show();
        // light behind it, coming up as it is written
        glow(fx, mid, rgb, Curve.from(size * 0.8).to(write, size * 1.6, Ease.OUT_QUAD).build(), fade(0.4, write, life, 6), life);
        rays(fx, back.clone().add(away.x, away.y, away.z), rgb, Curve.from(size).to(write, size * 2.9, Ease.OUT_CUBIC).build(), fade(0.6, write, life, 8), life, 0.5f);
        fx.add(new WorldFx.Ticker() {
            int t;

            @Override public boolean tick() {
                if (++t < life) return false;
                // it lets go: the character itself dives into the cultivator
                Vector3f d0 = at.toVector().subtract(s.chest().toVector()).toVector3f();
                Curve u = Curve.from(0).to(16, 1, Ease.IN_CUBIC).build();
                Light.of(fx, asset).follow(s::chest).color(rgb).life(16).step(1).size(Curve.from(size * 1.04).to(16, 0.5, Ease.IN_QUAD).build())
                        .alpha(Curve.from(1).hold(11).to(16, 0.1, Ease.IN_QUAD).build()).move((age, v) -> v.set(d0).mul(1 - u.f(age))).show();
                fx.sound(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, at, 1.2f, 1.3f);
                return true;
            }
        });
    }

    // ------------------------------------------------------------------ the cultivator

    /** A ring of low flames around the cultivator that goes where they go. Below the eyes: it never hides the view. */
    public static void aura(WorldFx fx, Scene s, int rgb, double height, int life) {
        Supplier<Location> feet = () -> s.body().add(0, 0.02, 0);
        Curve h = Curve.from(height * 0.2).to(6, height * 1.25, Ease.OUT_QUAD).to(16, height, Ease.IN_OUT_SINE).hold(life - 14).to(life, height * 0.2, Ease.IN_QUAD).build();
        Light.of(fx, "vfx.trib.flames").follow(feet).color(rgb).life(life).step(2).alpha(fade(0.85, 4, life, 14))
                .motion((age, m) -> m.rotateY(age * 0.05f).scale(2.1f, h.f(age), 2.1f)).show();
        Light.of(fx, "vfx.trib.ring").follow(() -> s.body().add(0, 0.08, 0)).flat().color(rgb).life(life).step(2).spin(1.2f, 0)
                .size(Curve.from(1).to(8, 2.9, Ease.OUT_BACK).hold(life - 10).to(life, 4.5, Ease.OUT_QUAD).build()).alpha(fade(0.8, 4, life, 10)).show();
    }

    /** A disc of light that stands behind the cultivator's head and turns with them: others see it, they don't. */
    public static void haloBehind(WorldFx fx, Scene s, String asset, int rgb, double size, int life) {
        Supplier<Location> behind = () -> {
            Location l = s.body();
            double a = Math.toRadians(l.getYaw());
            return l.add(Math.sin(a) * 0.55, 1.75, -Math.cos(a) * 0.55);
        };
        Curve sz = Curve.from(0.1).to(10, size, Ease.OUT_BACK).hold(life - 12).to(life, size * 1.5, Ease.OUT_QUAD).build();
        Light.of(fx, asset).follow(behind).color(rgb).life(life).step(2).alpha(fade(1, 4, life, 12))
                .motion((age, m) -> m.rotateY((float) Math.toRadians(-s.body().getYaw())).rotateZ(age * 0.03f).scale(sz.f(age), sz.f(age), 1)).show();
    }

    // ------------------------------------------------------------------ models

    /** One bone of a solid prop: the motion works on the whole prop, in blocks, around its foot. */
    public static Actor solid(WorldFx fx, String rigName, String bone, Location at, Quality tier, int life, int step, Actor.Motion motion) {
        Rig rig = Rigs.get(rigName);
        Rig.Bone b = rig.bones().get(rig.bone(bone));
        Vector3f pivot = b.pivot();
        float ms = b.modelScale();
        return fx.model(b.asset(), at, tier, life, step, (age, m) -> {
            motion.at(age, m);
            m.translate(pivot).scale(ms);
        });
    }
}
