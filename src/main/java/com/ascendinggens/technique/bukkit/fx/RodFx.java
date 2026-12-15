package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.anim.Path3;
import com.ascendinggens.fx.bukkit.Actor;
import com.ascendinggens.fx.bukkit.Serpent;
import com.ascendinggens.fx.bukkit.Vfx;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.technique.bukkit.TechniqueCast;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.util.Vector;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.Random;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * The fishing rod's techniques. Everything happens on the water where the line went in: ripples lie on the surface,
 * things leap out of it and fall back with a splash. The everyday ones are a second long; the Dragon Gate Carp and
 * the Call of the River Dragon are the pond's set pieces.
 */
public final class RodFx {
    private RodFx() {}

    private static final float TAU = 6.2832f;

    private static long seed(TechniqueCast cast) {
        Location t = cast.target();
        return t.getBlockX() * 41L + t.getBlockY() * 7L + t.getBlockZ() * 59L;
    }

    /** The water surface at a point (where the bobber floats), or the ground when there is no water there. */
    static Location surface(Location at) {
        if (at.getWorld() == null || !at.isChunkLoaded()) return at.clone();
        Block b = at.getBlock();
        if (b.getType() != Material.WATER && b.getRelative(0, -1, 0).getType() == Material.WATER) b = b.getRelative(0, -1, 0);
        if (b.getType() != Material.WATER) return Vfx.ground(at);
        int steps = 0;
        while (steps++ < 6 && b.getRelative(0, 1, 0).getType() == Material.WATER) b = b.getRelative(0, 1, 0);
        return new Location(at.getWorld(), at.getX(), b.getY() + 0.92, at.getZ());
    }

    /** A ripple on the water and a few drops: what anything leaving or entering the water makes. */
    private static void plop(WorldFx fx, Location at, float size, float volume, float pitch) {
        Vfx.shockwave(fx, "vfx.ring.soft_water", at.clone().add(0, 0.02, 0), Quality.MINIMAL, size * 0.2f, size, 8);
        fx.particle(Particle.SPLASH, at.clone().add(0, 0.1, 0), 6, size * 0.1, 0.05, size * 0.1, 0.1, null, Quality.MINIMAL);
        if (volume > 0) fx.sound(Sound.ENTITY_FISH_SWIM, at, volume, pitch);
    }

    // ------------------------------------------------------------------------------------------------ Spirit Pearl Greed
    /** Spirit Pearl Greed (5-15 %): three pearls hop out of the water one after another and skip to the angler. 14 ticks. */
    public static Choreography pearlGreed(TechniqueCast cast) {
        final String PEARL = "vfx.mote.orb_pink", PEARL2 = "vfx.mote.orb_white";
        Location w = surface(cast.target()), to = cast.casterChest();
        Particle.DustOptions pink = dust(0xFFB6D8, 0.7f);
        Choreography.Builder b = Choreography.builder("ruby_greed")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 14).stage(Stage.IMPACT, 1).stage(Stage.AFTERMATH, 2);
        for (int i = 0; i < 3; i++) {
            int k = i;
            b.at(Stage.MANIFESTATION, i * 2, k == 0 ? Quality.MINIMAL : Quality.REDUCED, (ctx, t) -> {
                WorldFx fx = w(ctx);
                Location from = w.clone().add((k - 1) * 0.35, 0.1, (k % 2) * 0.3 - 0.15);
                plop(fx, from, 1.4f, k == 0 ? 0.5f : 0, 1.6f);
                fx.sound(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, from, 0.35f, 1.41f + 0.24f * k);
                Vfx.flyTo(fx, k == 1 ? PEARL2 : PEARL, from, to, Quality.MINIMAL, 10, 0.5f, (k - 1) * 0.5f, 1.1f);
            });
        }
        b.at(Stage.IMPACT, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, to, 0.35f, 1.7f);
            ring(fx, to, 0.4, q(ctx, 6, 4, 4), 0, Particle.DUST, pink);
        });
        return b.build();
    }

    // ------------------------------------------------------------------------------------------------ Double Hook
    /** Double Hook (5-10 %): two fish leap at once and cross in the air over the bobber. 14 ticks. */
    public static Choreography doubleHook(TechniqueCast cast) {
        final String FISH = "vfx.water.fish", KOI = "vfx.water.koi";
        Location w = surface(cast.target());
        Vector f = cast.facing(), side = new Vector(-f.getZ(), 0, f.getX());
        Location a = w.clone().add(side.clone().multiply(1.5)).add(f.clone().multiply(0.3)), b2 = w.clone().subtract(side.clone().multiply(1.5)).subtract(f.clone().multiply(0.3));
        return Choreography.builder("double_hook")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 12).stage(Stage.IMPACT, 1).stage(Stage.AFTERMATH, 8)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_GENERIC_SPLASH, w, 0.4f, 1.6f);
                    plop(fx, a, 1.8f, 0.5f, 1.4f);
                    plop(fx, b2, 1.8f, 0, 1);
                    Vfx.leap(fx, FISH, a, b2, Quality.MINIMAL, 1.7f, 1.3f, 12);
                    Vfx.leap(fx, KOI, b2, a, Quality.MINIMAL, 2.1f, 1.3f, 12);
                })
                .at(Stage.MANIFESTATION, 6, (ctx, t) -> w(ctx).sound(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, w, 0.4f, 1.59f))
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_GENERIC_SPLASH, w, 0.35f, 1.8f);
                    plop(fx, a, 2.2f, 0, 1);
                    plop(fx, b2, 2.2f, 0, 1);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Moonlit Ripple
    /**
     * Moonlit Ripple (every 20th catch): a small moon stands over the bobber, a thread of its light comes down, and
     * three slow ripples leave the place where it touches the water. 22 ticks.
     */
    public static Choreography moonlitRipple(TechniqueCast cast) {
        final String MOON = "vfx.sky.moon_silver", RING = "vfx.ring.soft_white", THREAD = "vfx.beam.pillar_white", STAR = "vfx.flash.star_white";
        Location w = surface(cast.target());
        Location moon = w.clone().add(0, 3.0, 0);
        Choreography.Builder b = Choreography.builder("moon_tide")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 14).stage(Stage.IMPACT, 1).stage(Stage.AFTERMATH, 10)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, moon, 0.6f, 0.8f);
                    Curve s = Curve.from(0.2).to(4, 1.9, Ease.OUT_BACK).to(18, 1.9).to(22, 1.2, Ease.IN_QUAD).build();
                    Actor m = fx.sprite(MOON, moon, Quality.MINIMAL, Display.Billboard.CENTER, 22, 1, (age, mm) -> mm.scale(s.f(age)));
                    Vfx.dissolve(m, MOON, 22, 6);
                })
                .at(Stage.MANIFESTATION, 3, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Vfx.pillar(fx, THREAD, w, Quality.REDUCED, 0.22f, 2.3f, 10);
                    Vfx.flash(fx, STAR, w.clone().add(0, 0.15, 0), Quality.REDUCED, 1.0f, 4);
                });
        float[] pitch = {1.59f, 1.41f, 1.19f};
        for (int i = 0; i < 3; i++) {
            int k = i;
            b.at(Stage.MANIFESTATION, 4 + i * 4, (ctx, t) -> {
                WorldFx fx = w(ctx);
                fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, w, 0.45f - 0.1f * k, pitch[k]);
                Vfx.shockwave(fx, RING, w.clone().add(0, 0.03, 0), k == 2 ? Quality.REDUCED : Quality.MINIMAL, 0.4f, 3.0f + 1.4f * k, 12);
            });
        }
        return b.build();
    }

    // ------------------------------------------------------------------------------------------------ Feeding Frenzy
    /**
     * Feeding Frenzy (1-2 %): the water boils: six fish leap one after another round a ring, each over the one
     * before, faster towards the end. 26 ticks.
     */
    public static Choreography feedingFrenzy(TechniqueCast cast) {
        final String FISH = "vfx.water.fish", KOI = "vfx.water.koi", SEAL = "vfx.circle.seal_water";
        Location w = surface(cast.target());
        Random rnd = new Random(seed(cast));
        float a0 = rnd.nextFloat() * TAU, r = 1.9f;
        int[] when = {0, 5, 9, 12, 15, 17};
        Choreography.Builder b = Choreography.builder("feeding_frenzy")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 28).stage(Stage.IMPACT, 1).stage(Stage.AFTERMATH, 6);
        b.at(Stage.MANIFESTATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, w, 0.6f, 1.4f);
            Vfx.disc(fx, SEAL, w.clone().add(0, 0.03, 0), Quality.REDUCED, 30, Curve.from(0.4).to(5, 5.4, Ease.OUT_BACK).build(), -7f, 0);
        });
        b.during(Stage.MANIFESTATION, 0, 22, 2, Quality.MINIMAL, (ctx, t) ->
                w(ctx).particle(Particle.BUBBLE_POP, w.clone().add(0, 0.1, 0), q(ctx, 6, 3, 3), 1.2, 0.05, 1.2, 0.01, null, Quality.MINIMAL));
        for (int i = 0; i < 6; i++) {
            int k = i;
            b.at(Stage.MANIFESTATION, when[i], k % 2 == 0 ? Quality.MINIMAL : Quality.REDUCED, (ctx, t) -> {
                WorldFx fx = w(ctx);
                float a1 = a0 + TAU * k / 6, a2 = a1 + TAU * 0.36f;
                Location from = w.clone().add(Math.cos(a1) * r, 0, Math.sin(a1) * r), to = w.clone().add(Math.cos(a2) * r, 0, Math.sin(a2) * r);
                plop(fx, from, 1.6f, 0.45f, 1.2f + 0.1f * k);
                fx.sound(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, from, 0.4f, 0.94f + 0.19f * k);
                Vfx.leap(fx, k % 3 == 2 ? KOI : FISH, from, to, Quality.MINIMAL, 1.3f + 0.15f * k, 1.15f, 9);
            });
            b.at(Stage.MANIFESTATION, when[i] + 9, Quality.REDUCED, (ctx, t) -> {
                float a2 = a0 + TAU * k / 6 + TAU * 0.36f;
                plop(w(ctx), w.clone().add(Math.cos(a2) * r, 0, Math.sin(a2) * r), 1.8f, 0.3f, 1.6f);
            });
        }
        return b.build();
    }

    // ------------------------------------------------------------------------------------------------ Spirit Catalyst
    /**
     * Spirit Catalyst (0.5-1 %): three spirits of different colours circle on the water, closing in, then climb round
     * one another in a braid and fuse; the pearl they make goes to the angler. 32 ticks.
     */
    public static Choreography spiritCatalyst(TechniqueCast cast) {
        final String SEAL = "vfx.circle.seal_water", STAR = "vfx.flash.star_water", RING = "vfx.ring.shock_water", PEARL = "vfx.mote.orb_white";
        final String[] ORB = {"vfx.mote.orb_water", "vfx.mote.orb_pink", "vfx.mote.orb_gold"};
        Location w = surface(cast.target()).add(0, 0.04, 0), to = cast.casterChest();
        int CIRCLE = 12, BRAID = 10;
        float top = 2.6f;
        Location join = w.clone().add(0, top, 0);
        Particle.DustOptions pale = dust(0x84DCF8, 0.8f);
        return Choreography.builder("credit_pearl")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, CIRCLE + BRAID).stage(Stage.IMPACT, 3).stage(Stage.AFTERMATH, 10)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, w, 0.5f, 1.6f);
                    Vfx.disc(fx, SEAL, w, Quality.MINIMAL, CIRCLE + BRAID + 6, Curve.from(0.3).to(5, 4.0, Ease.OUT_BACK).build(), 8f, 0);
                    for (int i = 0; i < 3; i++) {
                        float ph = TAU * i / 3;
                        fx.sprite(ORB[i], w, Quality.MINIMAL, Display.Billboard.CENTER, CIRCLE + BRAID, 1, (age, m) -> {
                            float ang = ph + 0.02f * age * age + 0.25f * age;
                            float r = age < CIRCLE ? 1.7f - 1.1f * (float) Ease.IN_OUT_SINE.at(age / (float) CIRCLE) : 0.6f * (1 - (age - CIRCLE) / (float) BRAID);
                            float y = age < CIRCLE ? 0.25f : 0.25f + (top - 0.25f) * (float) Ease.IN_OUT_SINE.at((age - CIRCLE) / (float) BRAID);
                            m.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r).scale(0.6f);
                        });
                    }
                })
                .during(Stage.MANIFESTATION, 2, CIRCLE + BRAID - 1, 3, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, w, 0.45f, 0.94f + t * 0.04f);
                    fx.particle(Particle.DUST, w.clone().add(0, t < CIRCLE ? 0.3 : 0.3 + (t - CIRCLE) * 0.23, 0), q(ctx, 3, 2, 3), 0.5, 0.1, 0.5, 0, pale, Quality.MINIMAL);
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_BREAK, join, 0.9f, 1.3f);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, join, 0.7f, 1.89f);
                    Vfx.flash(fx, STAR, join, Quality.REDUCED, 3.0f, 5);
                    Vfx.shockwave(fx, RING, join, Quality.MINIMAL, 0.5f, 5.5f, 8, true);
                    Vfx.shockwave(fx, "vfx.ring.soft_water", w, Quality.REDUCED, 1f, 6.5f, 10);
                    Vfx.flyTo(fx, PEARL, join, to, Quality.MINIMAL, 11, 0.85f, -0.6f, 0.5f);
                })
                .at(Stage.AFTERMATH, 9, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_ITEM_PICKUP, to, 0.4f, 1.5f);
                    ring(fx, to, 0.45, q(ctx, 8, 5, 4), 0, Particle.DUST, pale);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Net Cast
    /**
     * Net Cast (1-2 %): a net of light is thrown: it spins open in the air, falls flat on the water with a slap,
     * lies a moment, then is hauled in towards the angler, closing as it comes, the catch glinting in it. 30 ticks.
     */
    public static Choreography netCast(TechniqueCast cast) {
        final String NET = "vfx.water.net", RING = "vfx.ring.shock_water", ORB = "vfx.mote.orb_water", STAR = "vfx.flash.star_water";
        Location w = surface(cast.target()).add(0, 0.06, 0), to = cast.casterChest();
        Vector pull = to.toVector().subtract(w.toVector());
        float px = (float) pull.getX(), py = (float) pull.getY(), pz = (float) pull.getZ();
        int FALL = 9, LIE = 6, HAUL = 12;
        int life = FALL + LIE + HAUL;
        Random rnd = new Random(seed(cast));
        return Choreography.builder("net_cast")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, FALL).stage(Stage.IMPACT, LIE).stage(Stage.AFTERMATH, HAUL + 3)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_FISHING_BOBBER_THROW, w, 0.9f, 0.6f);
                    fx.sound(Sound.ENTITY_PLAYER_ATTACK_SWEEP, w, 0.5f, 1.5f);
                    Curve y = Curve.from(3.2).to(FALL, 0, Ease.IN_QUAD).to(FALL + LIE, 0).to(life, 0.6, Ease.OUT_QUAD).build();
                    Curve s = Curve.from(0.6).to(FALL, 6.6, Ease.OUT_CUBIC).to(FALL + 2, 7.0, Ease.OUT_QUAD).to(FALL + LIE, 6.6).to(life, 0.7, Ease.IN_BACK).build();
                    Curve spin = Curve.from(-3.6).to(FALL, 0, Ease.OUT_QUAD).build();
                    Curve haul = Curve.from(0).to(FALL + LIE, 0).to(life, 0.82, Ease.IN_QUAD).build();
                    Actor net = fx.sprite(NET, w, Quality.MINIMAL, Display.Billboard.FIXED, life, 1, (age, m) -> {
                        float sz = s.f(age), h = haul.f(age);
                        m.translate(px * h, y.f(age) + py * h, pz * h).rotateY(spin.f(age)).scale(sz, 1, sz);
                    });
                    Vfx.dissolve(net, NET, life, 4);
                    // its underside while it is in the air (a flat sprite is dark from below)
                    fx.sprite(NET, w, Quality.REDUCED, Display.Billboard.FIXED, FALL, 1, (age, m) ->
                            m.translate(0, y.f(age) - 0.02f, 0).rotateY(spin.f(age)).scale(s.f(age), -1, s.f(age)));
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_GENERIC_SPLASH, w, 0.6f, 1.3f);
                    Vfx.shockwave(fx, RING, w.clone().add(0, -0.03, 0), Quality.MINIMAL, 5.5f, 9.5f, 9);
                    fx.particle(Particle.SPLASH, w, q(ctx, 24, 12, 8), 2.4, 0.05, 2.4, 0.1, null, Quality.MINIMAL);
                    // the catch: glints under the mesh
                    int n = q(ctx, 5, 3, 0);
                    for (int i = 0; i < n; i++) {
                        float ang = rnd.nextFloat() * TAU, r = 0.6f + rnd.nextFloat() * 1.8f;
                        Vfx.flash(fx, STAR, w.clone().add(Math.cos(ang) * r, 0.2, Math.sin(ang) * r), Quality.REDUCED, 0.9f, 4 + i);
                    }
                })
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_FISHING_BOBBER_RETRIEVE, w, 0.9f, 0.7f);
                    int n = q(ctx, 4, 2, 1);
                    for (int i = 0; i < n; i++) {
                        float ang = TAU * i / n;
                        Vfx.flyTo(fx, ORB, w.clone().add(Math.cos(ang) * 1.6, 0.2, Math.sin(ang) * 1.6), to, Quality.MINIMAL, HAUL + i, 0.55f, (i % 2 == 0 ? 0.5f : -0.5f), 0.6f);
                    }
                })
                .at(Stage.AFTERMATH, HAUL, (ctx, t) -> w(ctx).sound(Sound.ENTITY_ITEM_PICKUP, to, 0.45f, 1.2f))
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Jade Fortune
    /**
     * Jade Fortune (1-2 %): a coin of jade stands up out of the water, spinning on its edge, slowing until it shows
     * its face; it rings, and breaks into luck. 26 ticks.
     */
    public static Choreography jadeFortune(TechniqueCast cast) {
        final String COIN = "vfx.circle.coin_jade", STAR = "vfx.flash.star_jade", RING = "vfx.ring.shock_jade", SHARD = "vfx.mote.shard_jade", ORB = "vfx.mote.orb_jade";
        Location w = surface(cast.target());
        Location c = w.clone().add(0, 1.5, 0);
        float face = Vfx.yaw(cast.facing());
        int SPIN = 16;
        Random rnd = new Random(seed(cast));
        Particle.DustOptions jade = dust(0x7DF0C4, 0.8f);
        return Choreography.builder("jade_fortune")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, SPIN).stage(Stage.IMPACT, 3).stage(Stage.AFTERMATH, 12)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    plop(fx, w, 2.2f, 0.5f, 1.0f);
                    fx.sound(Sound.BLOCK_AMETHYST_CLUSTER_PLACE, w, 0.8f, 1.2f);
                    Curve up = Curve.from(-0.9).to(7, 1.7, Ease.OUT_BACK).to(SPIN, 1.5, Ease.IN_OUT_SINE).build();
                    Curve turn = Curve.from(TAU * 3.5).to(SPIN, 0, Ease.OUT_CUBIC).build();
                    Curve size = Curve.from(1.0).to(6, 2.3, Ease.OUT_BACK).to(SPIN, 2.3).to(SPIN + 2, 3.0, Ease.OUT_QUAD).build();
                    fx.sprite(COIN, w, Quality.MINIMAL, Display.Billboard.FIXED, SPIN + 2, 1, (age, m) ->
                            m.translate(0, up.f(age), 0).rotateY(face + turn.f(age)).scale(size.f(age)));
                })
                .during(Stage.MANIFESTATION, 1, SPIN - 2, 3, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    // the ring of a spinning coin: quick at first, slowing
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_BELL, c, 0.3f, 1.89f - t * 0.03f);
                    fx.particle(Particle.DUST, c, q(ctx, 2, 1, 2), 0.5, 0.5, 0.5, 0, jade, Quality.MINIMAL);
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_BELL, c, 0.8f, 1.19f);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, c, 0.7f, 1.0f);
                })
                .at(Stage.IMPACT, 2, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_CLUSTER_BREAK, c, 1.0f, 1.0f);
                    fx.sound(Sound.BLOCK_GLASS_BREAK, c, 0.4f, 1.6f);
                    Vfx.flash(fx, STAR, c, Quality.REDUCED, 3.4f, 4);
                    Vfx.shockwave(fx, RING, w.clone().add(0, 0.03, 0), Quality.MINIMAL, 0.8f, 6.5f, 9);
                    Vfx.fountain(fx, SHARD, c, Quality.MINIMAL, q(ctx, 10, 6, 3), 0.20f, 0.22f, 0.7f, 14, rnd);
                    Vfx.fountain(fx, ORB, c, Quality.REDUCED, q(ctx, 6, 3, 0), 0.14f, 0.3f, 0.4f, 14, rnd);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Fox Spirit Charm
    /**
     * Fox Spirit Charm (3-5 %): a fox spirit is sitting on the water, tails swaying; it looks, its charm goes out over
     * the pond in three soft waves and petals, and it is gone. 28 ticks.
     */
    public static Choreography foxCharm(TechniqueCast cast) {
        final String FOX = "vfx.spirit.fox", RING = "vfx.ring.soft_pink", PETAL = "vfx.mote.feather_pink", ORB = "vfx.mote.orb_pink", STAR = "vfx.flash.star_pink";
        Location w = surface(cast.target());
        float size = 2.1f;
        // the sprite is painted head right: turned so that it sits side on to the angler
        float yaw = Vfx.yaw(cast.facing());
        int life = 26;
        Random rnd = new Random(seed(cast));
        Particle.DustOptions pink = dust(0xFFB6D8, 0.8f);
        Choreography.Builder b = Choreography.builder("siren_song")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 12).stage(Stage.IMPACT, 10).stage(Stage.AFTERMATH, 8);
        b.at(Stage.MANIFESTATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.ENTITY_FOX_AMBIENT, w, 0.6f, 1.5f);
            fx.sound(Sound.BLOCK_NOTE_BLOCK_FLUTE, w, 0.5f, 1.19f);
            plop(fx, w, 2.0f, 0, 1);
            Vfx.flash(fx, STAR, w.clone().add(0, size * 0.5, 0), Quality.REDUCED, 1.6f, 3);
            // lands with a little squash, sits, then lifts and thins away
            Curve h = Curve.from(size * 0.5).to(3, size * 1.12, Ease.OUT_QUAD).to(6, size, Ease.IN_OUT_SINE).to(life - 6, size).to(life, size * 1.25, Ease.IN_QUAD).build();
            Curve wd = Curve.from(size * 1.3).to(3, size * 0.92, Ease.OUT_QUAD).to(6, size, Ease.IN_OUT_SINE).to(life - 6, size).to(life, size * 0.7, Ease.IN_QUAD).build();
            Curve lift = Curve.from(0).to(life - 6, 0).to(life, 0.7, Ease.IN_QUAD).build();
            Actor fox = fx.sprite(FOX, w, Quality.MINIMAL, Display.Billboard.FIXED, life, 1, (age, m) ->
                    m.translate(0, h.f(age) * 0.5f + 0.02f + lift.f(age), 0).rotateY(yaw).scale(wd.f(age), h.f(age), wd.f(age)));
            if (fox == null) return;
        });
        for (int i = 0; i < 3; i++) {
            int k = i;
            b.at(Stage.IMPACT, i * 3, k == 1 ? Quality.REDUCED : Quality.MINIMAL, (ctx, t) -> {
                WorldFx fx = w(ctx);
                fx.sound(Sound.BLOCK_NOTE_BLOCK_FLUTE, w, 0.5f, 1.41f + 0.24f * k);
                Vfx.shockwave(fx, RING, w.clone().add(0, 0.03 + 0.4 * k, 0), Quality.MINIMAL, 1.0f, 5.5f + 1.5f * k, 10);
            });
        }
        b.at(Stage.IMPACT, 0, Quality.REDUCED, (ctx, t) -> {
            WorldFx fx = w(ctx);
            int n = q(ctx, 7, 4, 0);
            for (int i = 0; i < n; i++) {
                float ang = TAU * i / n + rnd.nextFloat() * 0.5f, r0 = 0.8f, drift = 0.12f + rnd.nextFloat() * 0.06f, ph = rnd.nextFloat() * 6, up = 0.8f + rnd.nextFloat() * 1.2f;
                Actor a = fx.sprite(PETAL, w, Quality.REDUCED, Display.Billboard.CENTER, 16, 2, (age, m) ->
                        m.translate((float) Math.cos(ang + age * 0.06f) * (r0 + drift * age), 0.6f + up * age / 16f, (float) Math.sin(ang + age * 0.06f) * (r0 + drift * age))
                                .rotateZ(0.6f * (float) Math.sin(ph + age * 0.4f)).scale(0.5f));
                Vfx.dissolve(a, PETAL, 16, 6);
            }
        });
        b.at(Stage.AFTERMATH, 2, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, w, 0.5f, 1.6f);
            Vfx.embers(fx, ORB, w.clone().add(0, 0.8, 0), Quality.REDUCED, q(ctx, 6, 3, 0), 0.8f, 1.8f, 10, rnd);
            fx.particle(Particle.DUST, w.clone().add(0, 1.0, 0), q(ctx, 8, 4, 6), 0.5, 0.6, 0.5, 0, pink, Quality.MINIMAL);
        });
        return b.build();
    }

    // ------------------------------------------------------------------------------------------------ Dragon Gate Carp
    /**
     * Dragon Gate Carp (0.05-0.1 %, rare): the Dragon Gate rises out of the pond. A carp leaps at it, high, and goes
     * through; what comes out of the far side is a golden dragon, which climbs away in a spiral and is gone in a burst
     * of gold. The old story, in five seconds.
     */
    public static Choreography dragonGateCarp(TechniqueCast cast) {
        final String GATE = "vfx.sky.gate", VEIL = "vfx.sky.gate_veil", KOI = "vfx.water.koi", STAR = "vfx.flash.star_gold", SHOCK = "vfx.ring.shock_gold",
                SOFT = "vfx.ring.soft_gold", ORB = "vfx.mote.orb_gold", SEAL = "vfx.circle.seal_gold", PILLAR = "vfx.beam.pillar_water", BURST = "vfx.flash.burst_gold";
        int stage = Math.max(0, Math.min(3, cast.stage()));
        float k = 1 + 0.08f * stage;
        Location w = surface(cast.target());
        Vector fv = cast.facing();
        Vector3d f = new Vector3d(fv.getX(), 0, fv.getZ()), r = new Vector3d(-f.z, 0, f.x), o = new Vector3d(w.getX(), w.getY(), w.getZ());
        float yaw = Vfx.yaw(fv);
        float gate = 7.5f * k;
        Location centre = w.clone().add(0, gate * 0.36, 0);
        // the carp comes in across the angler's view (a card seen end on is a line), from the left and a little nearer
        Location start = w.clone().add(-fv.getZ() * 6.0, 0, fv.getX() * 6.0).subtract(fv.clone().multiply(2.5));
        long seed = seed(cast);
        int RISE = 16, LEAP = 13, FLIGHT = 46, GONE = 30;
        float scale = 1.15f * k;
        int segs = 12;

        // the dragon's way: out of the gate, a rising spiral beyond it, straight up at the end
        Vector3d gc = new Vector3d(o).add(0, gate * 0.36, 0);
        Vector3d axis = new Vector3d(gc).fma(7.5, f);
        Path3.Builder pb = Path3.through(gc.x, gc.y, gc.z).then(new Vector3d(gc).fma(3.5, f).add(0, 0.8, 0));
        double[] radius = {4.5, 5.5, 5.8, 5.5, 4.6, 3.2, 1.6};
        for (int i = 0; i < radius.length; i++) {
            double ang = Math.PI + i * Math.toRadians(62);
            pb.then(new Vector3d(axis).fma(Math.cos(ang) * radius[i], f).fma(Math.sin(ang) * radius[i], r).add(0, 3.0 + i * 1.9, 0));
        }
        Vector3d top = new Vector3d(axis).add(0, 3.0 + radius.length * 1.9 + 3.0, 0);
        pb.then(top);
        Path3 path = pb.build();
        double reach = SpiritDragon.reach(scale), end = path.length(), body = SpiritDragon.body(scale, segs);
        Curve travel = Curve.from(-reach - 0.2).to(8, 6.0, Ease.OUT_CUBIC).to(FLIGHT - 10, end - reach - 2, Ease.IN_OUT_SINE).to(FLIGHT + 4, end + body, Ease.IN_QUAD).build();
        Curve roar = Curve.from(0).to(4, 1, Ease.OUT_QUAD).to(18, 1).to(24, 0, Ease.IN_OUT_SINE).build();
        Location topLoc = new Location(w.getWorld(), top.x, top.y, top.z);
        Particle.DustOptions gold = dust(0xFFD95E, 1.1f);

        return Choreography.builder("pirates_booty")
                .stage(Stage.ANTICIPATION, RISE).stage(Stage.MANIFESTATION, LEAP).stage(Stage.IMPACT, FLIGHT).stage(Stage.AFTERMATH, GONE)
                // ---- the gate rises
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BELL_USE, w, 1.4f, 0.6f);
                    fx.sound(Sound.ENTITY_GENERIC_SPLASH, w, 0.9f, 0.6f);
                    fx.sound(Sound.BLOCK_BEACON_ACTIVATE, w, 0.8f, 0.8f);
                    int life = RISE + LEAP + FLIGHT - 6;
                    Curve up = Curve.from(-gate).to(RISE, 0, Ease.OUT_BACK).to(life - 12, 0).to(life, -gate * 0.3, Ease.IN_QUAD).build();
                    Actor g = fx.sprite(GATE, w, Quality.MINIMAL, Display.Billboard.FIXED, life, 1, (age, m) ->
                            m.translate(0, up.f(age) + gate * 0.5f, 0).rotateY(yaw).scale(gate));
                    Vfx.dissolve(g, GATE, life, 12);
                    Curve vs = Curve.from(0.05).to(RISE - 4, 0.05).to(RISE + 2, 1, Ease.OUT_BACK).to(RISE + LEAP, 1).to(RISE + LEAP + 2, 1.25, Ease.OUT_QUAD)
                            .to(RISE + LEAP + 8, 1, Ease.IN_OUT_SINE).build();
                    Actor v = fx.sprite(VEIL, w, Quality.REDUCED, Display.Billboard.FIXED, life, 2, (age, m) ->
                            m.translate(0, up.f(age) + gate * 0.36f, 0).rotateY(yaw).scale(gate * 0.5f * vs.f(age), gate * 0.6f * vs.f(age), 1));
                    Vfx.dissolve(v, VEIL, life, 12);
                    Vfx.disc(fx, SEAL, w.clone().add(0, 0.03, 0), Quality.REDUCED, life, Curve.from(0.5).to(10, 10 * k, Ease.OUT_BACK).build(), 1.5f, 0);
                    Vfx.shockwave(fx, "vfx.ring.shock_water", w.clone().add(0, 0.04, 0), Quality.MINIMAL, 2f, 14 * k, 12);
                    Vfx.pillar(fx, PILLAR, w.clone().add(-fv.getZ() * gate * 0.28, 0, fv.getX() * gate * 0.28), Quality.REDUCED, 1.4f, 4.5f, 12);
                    Vfx.pillar(fx, PILLAR, w.clone().add(fv.getZ() * gate * 0.28, 0, -fv.getX() * gate * 0.28), Quality.REDUCED, 1.4f, 4.5f, 12);
                    fx.particle(Particle.SPLASH, w, q(ctx, 40, 20, 8), 2.5, 0.2, 2.5, 0.2, null, Quality.MINIMAL);
                })
                .during(Stage.ANTICIPATION, 2, RISE - 1, 3, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, centre, q(ctx, 6, 3, 2), 2.0, 2.0, 2.0, 0, gold, Quality.MINIMAL))
                // ---- the leap
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_GENERIC_SPLASH, start, 1.0f, 1.3f);
                    fx.sound(Sound.ENTITY_DOLPHIN_JUMP, start, 1.0f, 1.0f);
                    plop(fx, start, 3.5f, 0, 1);
                    Vfx.pillar(fx, PILLAR, start, Quality.REDUCED, 0.9f, 2.6f, 8);
                    Vfx.leap(fx, KOI, start, centre, Quality.MINIMAL, 2.6f, 2.6f * k, LEAP);
                })
                .during(Stage.MANIFESTATION, 1, LEAP - 1, 1, Quality.MINIMAL, (ctx, t) -> {
                    float u = t / (float) LEAP;
                    Location p = start.clone().add(centre.toVector().subtract(start.toVector()).multiply(u)).add(0, 2.6 * 4 * u * (1 - u), 0);
                    w(ctx).particle(Particle.SPLASH, p, 2, 0.1, 0.1, 0.1, 0.02, null, Quality.MINIMAL);
                })
                // ---- through the gate
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BELL_RESONATE, centre, 1.6f, 1.2f);
                    fx.sound(Sound.ENTITY_ENDER_DRAGON_GROWL, centre, 0.6f, 1.7f);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, centre, 1.2f, 1.4f);
                    fx.sound(Sound.ENTITY_PLAYER_LEVELUP, centre, 0.7f, 1.3f);
                    Vfx.flash(fx, STAR, centre, Quality.MINIMAL, 8 * k, 5);
                    // a ring standing in the gate, and one on the water
                    Curve rs = Curve.from(1).to(9, gate * 1.3, Ease.OUT_EXPO).build();
                    Actor ring = Vfx.disc(fx, SOFT, centre, Quality.REDUCED, 9, rs, 0, 0, 90, (float) Math.toDegrees(yaw));
                    Vfx.dissolve(ring, SOFT, 9, 5);
                    Vfx.shockwave(fx, SHOCK, w.clone().add(0, 0.05, 0), Quality.MINIMAL, 2f, 18 * k, 12);
                    Serpent s = SpiritDragon.fly(fx, "dragon_gold", w, path, new Vector3d(f).negate(), travel, scale, segs, roar, 2)
                            .backOutward(0.8f).bank(Curve.constant(0))      // the bright back to the watchers, not the belly
                            .onEmerge((part, at) -> fx.particle(Particle.DUST, w.clone().add(at.x, at.y, at.z), 4, 0.4, 0.4, 0.4, 0, gold, Quality.REDUCED));
                    fx.put("carp_dragon", fx.add(s));
                    fx.particle(Particle.WAX_ON, centre, q(ctx, 24, 12, 4), 1.0, 1.0, 1.0, 4, null, Quality.MINIMAL);
                })
                .during(Stage.IMPACT, 2, FLIGHT - 6, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Serpent s = fx.get("carp_dragon");
                    if (s == null) return;
                    Vector3f h = s.headAt(t, new Vector3f());
                    Location at = w.clone().add(h.x, h.y, h.z);
                    fx.particle(Particle.DUST, at, q(ctx, 4, 2, 2), 0.4, 0.4, 0.4, 0, gold, Quality.MINIMAL);
                    // light left where the head has been: the body flies through it, so the whole dragon glows
                    Vfx.billboard(fx, ORB, at, Quality.REDUCED, 14, Curve.from(1.7 * k).to(14, 0.2, Ease.IN_QUAD).build());
                    if (t % 4 == 2) Vfx.flash(fx, STAR, at, Quality.FULL, 2.2f * k, 4);
                    if (t % 12 == 2) fx.sound(Sound.ENTITY_ENDER_DRAGON_FLAP, at, 0.7f, 1.4f);
                })
                // ---- gone in gold
                .at(Stage.IMPACT, FLIGHT - 4, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed);
                    fx.sound(Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, topLoc, 1.6f, 0.8f);
                    fx.sound(Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, topLoc, 1.4f, 1.0f);
                    fx.sound(Sound.BLOCK_BELL_RESONATE, topLoc, 1.2f, 1.6f);
                    Vfx.flash(fx, STAR, topLoc, Quality.MINIMAL, 10 * k, 5);
                    Vfx.shockwave(fx, SHOCK, topLoc, Quality.MINIMAL, 1.5f, 18 * k, 12, true);
                    Actor bu = fx.sprite(BURST, topLoc, Quality.REDUCED, Display.Billboard.FIXED, 8, 1, (age, m) -> {
                        float sz = 2 + 10 * k * (float) Ease.OUT_EXPO.at(age / 8f);
                        m.scale(sz, -1, sz);
                    });
                    Vfx.dissolve(bu, BURST, 8, 4);
                    Vfx.fountain(fx, ORB, topLoc, Quality.MINIMAL, q(ctx, 24, 12, 6), 0.30f, 0.12f, 0.6f, 34, rnd);
                })
                .during(Stage.AFTERMATH, 0, GONE - 10, 4, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.particle(Particle.DUST, w.clone().add(fv.getX() * 6, 6, fv.getZ() * 6), q(ctx, 10, 5, 4), 4.0, 4.0, 4.0, 0, gold, Quality.MINIMAL);
                    if (t % 8 == 0) fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, w, 0.6f, 1.2f + t * 0.02f);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Call of the River Dragon
    /**
     * Call of the River Dragon (the rod's ultimate, on charge). The pond goes still and dark under a great seal; rings
     * close in on its middle and the water bulges. Then it breaks: an azure dragon bursts out on a column of water and
     * climbs in a spiral, water streaming off it; at the top it hangs and roars, and rain begins; it turns over and
     * dives back in, and the pond takes it with a splash as tall as the trees. About 8.5 seconds.
     */
    public static Choreography riverDragon(TechniqueCast cast) {
        final String SEAL = "vfx.circle.seal_water", OUTER = "vfx.circle.tide_outer", SOFT = "vfx.ring.soft_water", SHOCK = "vfx.ring.shock_water",
                SHOCK_W = "vfx.ring.shock_white", SHOCK_A = "vfx.ring.shock_azure", PILLAR = "vfx.beam.pillar_water", ORB = "vfx.mote.orb_water",
                STAR = "vfx.flash.star_white", STREAK = "vfx.streak.ground_water", PEARL = "vfx.mote.orb_white";
        int stage = Math.max(0, Math.min(3, cast.stage()));
        float k = 1 + 0.08f * stage;
        Location w = surface(cast.target()).add(0, 0.04, 0);
        Vector fv = cast.facing();
        Vector3d f = new Vector3d(fv.getX(), 0, fv.getZ()), r = new Vector3d(-f.z, 0, f.x), o = new Vector3d(w.getX(), w.getY(), w.getZ());
        long seed = seed(cast);
        int CALL = 32, RISE = 94, SPLASH = 18, CALM = 44;
        // serpent ticks: starts 2 into RISE, at the top by CLIMB, hangs until HANG, nose back in the water as IMPACT begins
        int START = 2, CLIMB = 56, HANG = 70, LAND = RISE - START;
        float scale = 1.8f * k;
        int segs = 20 + stage;

        // out of the water, a widening spiral up, over the top, down into the water further out
        Vector3d centre = new Vector3d(o).fma(0.5, f);
        Path3.Builder pb = Path3.through(o.x, o.y, o.z).then(new Vector3d(o).add(0, 4.5, 0));
        double[] radius = {3.0, 5.2, 6.8, 7.6, 7.8, 7.6, 6.8, 5.4};
        double[] height = {6.5, 9.0, 11.5, 14.0, 16.2, 18.2, 20.0, 21.5};
        for (int i = 0; i < radius.length; i++) {
            double ang = 0.6 + i * Math.toRadians(56);
            pb.then(new Vector3d(centre).fma(Math.cos(ang) * radius[i], f).fma(Math.sin(ang) * radius[i], r).add(0, height[i] * k, 0));
        }
        Vector3d apex = new Vector3d(centre).fma(3.5, f).add(0, 24.0 * k, 0);
        Vector3d down = new Vector3d(o).fma(11.5, f);
        pb.then(apex).then(new Vector3d(down).fma(-1.5, f).add(0, 13.0 * k, 0)).then(new Vector3d(down).add(0, 5, 0)).then(down);
        Path3 path = pb.build();
        double reach = SpiritDragon.reach(scale), end = path.length(), body = SpiritDragon.body(scale, segs), apexD = path.nearest(apex);
        double diveSpeed = 3 * (end - reach - apexD) / (double) (LAND - HANG);
        int pour = (int) Math.ceil((body + reach) / Math.max(1.2, diveSpeed));
        Curve travel = Curve.from(-reach - 0.3)
                .to(10, 9.0, Ease.OUT_CUBIC)                         // bursts out
                .to(CLIMB, apexD - 4.0, Ease.IN_OUT_SINE)             // the climb
                .to(HANG, apexD, Ease.OUT_QUAD)                       // hangs at the top
                .to(LAND, end - reach, Ease.IN_CUBIC)                 // the dive
                .to(LAND + pour, end + body, Ease.LINEAR)             // the body follows it in
                .build();
        Curve roar = Curve.from(0).to(2, 1, Ease.OUT_QUAD).to(12, 1).to(18, 0, Ease.IN_OUT_SINE).to(CLIMB - 2, 0).to(CLIMB + 2, 1, Ease.OUT_QUAD).to(HANG + 2, 1).to(HANG + 8, 0.5).build();
        Location apexLoc = new Location(w.getWorld(), apex.x, apex.y, apex.z);
        Location downLoc = new Location(w.getWorld(), down.x, down.y, down.z);
        Particle.DustOptions pale = dust(0x84DCF8, 1.2f), deep = dust(0x2090D0, 1.4f);

        return Choreography.builder("leviathans_call")
                .stage(Stage.ANTICIPATION, CALL).stage(Stage.MANIFESTATION, RISE).stage(Stage.IMPACT, SPLASH).stage(Stage.AFTERMATH, CALM)

                // ---------------------------------------------------------------- 1. the call
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.AMBIENT_UNDERWATER_ENTER, w, 1.4f, 0.6f);
                    fx.sound(Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, w, 1.0f, 0.6f);
                    fx.sound(Sound.BLOCK_BELL_RESONATE, w, 1.2f, 0.5f);
                    int life = CALL + RISE + SPLASH + 20;
                    Curve s = Curve.from(0.5).to(14, 19 * k, Ease.OUT_CUBIC).to(CALL + RISE, 19 * k).to(CALL + RISE + 4, 25 * k, Ease.OUT_EXPO).build();
                    Vfx.disc(fx, OUTER, w, Quality.MINIMAL, life, s, -0.8f, 0);
                    Curve s2 = Curve.from(0.3).to(6, 0.3).to(18, 7.5 * k, Ease.OUT_BACK).to(CALL, 7.5 * k).to(CALL + 3, 11 * k, Ease.OUT_EXPO).build();
                    Vfx.disc(fx, SEAL, w.clone().add(0, 0.03, 0), Quality.REDUCED, CALL + 12, s2, 2.4f, 0);
                })
                .during(Stage.ANTICIPATION, 2, CALL - 6, 5, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Curve in = Curve.from(19 * k).to(8, 1.2, Ease.IN_QUAD).build();
                    Actor a = fx.sprite(SOFT, w.clone().add(0, 0.05, 0), Quality.MINIMAL, Display.Billboard.FIXED, 8, 1, (age, m) -> m.scale(in.f(age), 1, in.f(age)));
                    Vfx.dissolve(a, SOFT, 8, 2);
                    fx.sound(Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, w, 0.8f, 0.6f + t * 0.02f);
                    fx.particle(Particle.BUBBLE_POP, w.clone().add(0, 0.1, 0), q(ctx, 14, 7, 3), 1.5 + t * 0.03, 0.05, 1.5 + t * 0.03, 0.01, null, Quality.MINIMAL);
                })
                .at(Stage.ANTICIPATION, CALL - 10, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    // the water bulges
                    fx.sound(Sound.ENTITY_ELDER_GUARDIAN_CURSE, w, 0.5f, 0.6f);
                    Curve h = Curve.from(0.2).to(8, 1.8, Ease.IN_QUAD).to(10, 2.6).build();
                    Actor a = fx.sprite(PILLAR, w, Quality.REDUCED, Display.Billboard.FIXED, 10, 1, (age, m) ->
                            m.translate(0.04f * (float) Math.sin(age * 5f), 0, 0).scale(16f, h.f(age), 16f));
                    if (a == null) return;
                    fx.particle(Particle.SPLASH, w, q(ctx, 30, 15, 6), 1.2, 0.1, 1.2, 0.2, null, Quality.MINIMAL);
                })

                // ---------------------------------------------------------------- 2. it rises
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed);
                    fx.sound(Sound.ENTITY_GENERIC_SPLASH, w, 2.0f, 0.5f);
                    fx.sound(Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, w, 1.6f, 0.6f);
                    fx.sound(Sound.ENTITY_GENERIC_EXPLODE, w, 0.8f, 0.6f);
                    Vfx.flash(fx, STAR, w.clone().add(0, 1.5, 0), Quality.REDUCED, 8 * k, 4);
                    Vfx.pillar(fx, PILLAR, w, Quality.MINIMAL, 6f * k, 14f * k, 18);
                    crown(fx, w, q(ctx, 7, 4, 0), 2.6f * k, 2.2f, 6.5f * k, 14, rnd);
                    Vfx.shockwave(fx, SHOCK, w.clone().add(0, 0.05, 0), Quality.MINIMAL, 2f, 25 * k, 14);
                    Vfx.shockwave(fx, SHOCK_W, w.clone().add(0, 0.08, 0), Quality.REDUCED, 1f, 16 * k, 16);
                    Vfx.streaks(fx, STREAK, w.clone().add(0, 0.04, 0), Quality.REDUCED, q(ctx, 12, 6, 0), 1.5f, 11 * k, 5f, 12, rnd);
                    Vfx.fountain(fx, ORB, w.clone().add(0, 0.5, 0), Quality.MINIMAL, q(ctx, 26, 13, 6), 0.34f, 0.62f, 0.7f, 30, rnd);
                    fx.particle(Particle.SPLASH, w, q(ctx, 80, 40, 12), 2.0, 0.5, 2.0, 0.4, null, Quality.MINIMAL);
                    fx.particle(Particle.DUST, w.clone().add(0, 3, 0), q(ctx, 40, 20, 8), 1.5, 3.0, 1.5, 0, pale, Quality.MINIMAL);
                })
                .at(Stage.MANIFESTATION, START, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_ENDER_DRAGON_GROWL, w, 1.6f, 1.0f);
                    Serpent s = SpiritDragon.fly(fx, "dragon_azure", w, path, new Vector3d(f).negate(), travel, scale, segs, roar, 2)
                            .backOutward(0.7f)                                  // the pale back to the shore, not the dark belly
                            .onEmerge((part, at) -> {
                                fx.particle(Particle.SPLASH, w.clone().add(at.x, at.y + 0.3, at.z), 10, 0.6, 0.3, 0.6, 0.2, null, Quality.REDUCED);
                                if (part % 4 == 0) Vfx.shockwave(fx, SOFT, w.clone().add(0, 0.06, 0), Quality.REDUCED, 2f, 9f * k, 8);
                            })
                            .onSink((part, at) -> {
                                fx.particle(Particle.SPLASH, w.clone().add(at.x, at.y + 0.3, at.z), 14, 0.8, 0.3, 0.8, 0.3, null, Quality.REDUCED);
                                if (part % 3 == 0) {
                                    Location p = w.clone().add(at.x, at.y, at.z);
                                    Vfx.shockwave(fx, SOFT, p.clone().add(0, 0.06, 0), Quality.REDUCED, 2f, 10f * k, 8);
                                    fx.sound(Sound.ENTITY_GENERIC_SPLASH, p, 0.8f, 0.8f);
                                }
                            });
                    fx.put("river_dragon", fx.add(s));
                })
                // water streaming off it as it climbs
                .during(Stage.MANIFESTATION, START + 2, RISE - 1, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Serpent s = fx.get("river_dragon");
                    if (s == null) return;
                    int age = t - START;
                    Vector3f h = s.headAt(age, new Vector3f()), tl = s.tailAt(age, new Vector3f());
                    Location head = w.clone().add(h.x, h.y, h.z);
                    fx.particle(Particle.FALLING_WATER, head, q(ctx, 6, 3, 2), 0.8, 0.5, 0.8, 0, null, Quality.MINIMAL);
                    fx.particle(Particle.DUST, head, q(ctx, 4, 2, 0), 0.7, 0.7, 0.7, 0, pale, Quality.REDUCED);
                    if (tl.y > 0.5f) fx.particle(Particle.FALLING_WATER, w.clone().add(tl.x, tl.y, tl.z), q(ctx, 4, 2, 0), 0.5, 0.4, 0.5, 0, null, Quality.REDUCED);
                    if (t % 6 == 0 && h.y > 2) {
                        // a drop let go: falls back to the pond
                        float fall = h.y;
                        int own = Math.max(6, (int) (Math.sqrt(fall) * 3.2));
                        fx.sprite(ORB, head, Quality.REDUCED, Display.Billboard.CENTER, own, 2, (a2, m) ->
                                m.translate(0, -fall * (a2 / (float) own) * (a2 / (float) own), 0).scale(0.5f));
                    }
                    if (t % 14 == 4) fx.sound(Sound.ENTITY_ENDER_DRAGON_FLAP, head, 1.2f, 0.7f);
                })
                // the roar at the top, and the rain
                .at(Stage.MANIFESTATION, START + CLIMB, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound("vfx.sound.roar", apexLoc, 2.4f, 1.1f);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, apexLoc, 1.2f, 0.8f);
                    fx.sound(Sound.WEATHER_RAIN, w, 1.4f, 0.9f);
                    Vfx.shockwave(fx, SHOCK_A, apexLoc, Quality.MINIMAL, 2f, 26 * k, 14, true);
                    Vfx.shockwave(fx, SHOCK_W, apexLoc.clone().add(0, -0.5, 0), Quality.REDUCED, 1f, 15 * k, 16, true);
                    Vfx.flash(fx, STAR, apexLoc, Quality.REDUCED, 7 * k, 4);
                })
                .during(Stage.MANIFESTATION, START + CLIMB, RISE - 1, 2, Quality.MINIMAL, (ctx, t) -> rain(w(ctx), ctx, w, k, seed + t, pale))
                .at(Stage.MANIFESTATION, START + HANG + 1, (ctx, t) -> w(ctx).sound(Sound.ENTITY_BREEZE_WIND_BURST, apexLoc, 1.6f, 0.5f))

                // ---------------------------------------------------------------- 3. the pond takes it back
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed + 1);
                    fx.sound(Sound.ENTITY_GENERIC_SPLASH, downLoc, 2.4f, 0.4f);
                    fx.sound(Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, downLoc, 2.0f, 0.5f);
                    fx.sound("vfx.sound.impact", downLoc, 1.6f, 0.9f);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, downLoc, 0.8f, 0.6f);
                    Vfx.flash(fx, STAR, downLoc.clone().add(0, 1.5, 0), Quality.REDUCED, 12 * k, 5);
                    fx.flash(downLoc, org.bukkit.Color.fromRGB(0xA8DEFF));
                    Vfx.pillar(fx, PILLAR, downLoc, Quality.MINIMAL, 9f * k, 20f * k, 22);
                    crown(fx, downLoc, q(ctx, 9, 5, 0), 3.8f * k, 3.0f, 10f * k, 18, rnd);
                    Vfx.shockwave(fx, SHOCK, downLoc.clone().add(0, 0.05, 0), Quality.MINIMAL, 3f, 34 * k, 16);
                    Vfx.shockwave(fx, SHOCK_W, downLoc.clone().add(0, 0.08, 0), Quality.MINIMAL, 2f, 24 * k, 18);
                    Vfx.shockwave(fx, SOFT, downLoc.clone().add(0, 0.1, 0), Quality.REDUCED, 1f, 15 * k, 22);
                    Vfx.streaks(fx, STREAK, downLoc.clone().add(0, 0.04, 0), Quality.REDUCED, q(ctx, 16, 8, 0), 2f, 15 * k, 6f, 14, rnd);
                    Vfx.fountain(fx, ORB, downLoc.clone().add(0, 0.5, 0), Quality.MINIMAL, q(ctx, 40, 20, 8), 0.46f, 0.8f, 0.8f, 40, rnd);
                    Vfx.fountain(fx, PEARL, downLoc.clone().add(0, 0.5, 0), Quality.REDUCED, q(ctx, 16, 8, 0), 0.30f, 1.0f, 0.6f, 44, rnd);
                    fx.particle(Particle.SPLASH, downLoc, q(ctx, 120, 60, 16), 3.0, 0.8, 3.0, 0.5, null, Quality.MINIMAL);
                    fx.particle(Particle.DUST, downLoc.clone().add(0, 4, 0), q(ctx, 60, 30, 10), 2.5, 4.0, 2.5, 0, deep, Quality.MINIMAL);
                })
                .during(Stage.IMPACT, 0, SPLASH - 1, 2, Quality.MINIMAL, (ctx, t) -> rain(w(ctx), ctx, w, k, seed + 200 + t, pale))

                // ---------------------------------------------------------------- 4. calm
                .during(Stage.AFTERMATH, 0, CALM - 16, 2, Quality.MINIMAL, (ctx, t) -> rain(w(ctx), ctx, w, k * (1 - t / (float) CALM), seed + 400 + t, pale))
                .during(Stage.AFTERMATH, 0, CALM - 16, 7, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Vfx.shockwave(fx, SOFT, downLoc.clone().add(0, 0.05, 0), Quality.REDUCED, 1.5f, (12 - t * 0.15f) * k, 14);
                })
                .at(Stage.AFTERMATH, 4, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    // what it left: pearls of light coming up through the water
                    Vfx.embers(fx, PEARL, downLoc.clone().add(0, 0.2, 0), Quality.REDUCED, q(ctx, 12, 6, 0), 5f * k, 4, CALM - 8, new Random(seed + 2));
                    Vfx.embers(fx, ORB, w.clone().add(0, 0.2, 0), Quality.REDUCED, q(ctx, 8, 4, 0), 4f * k, 3, CALM - 8, new Random(seed + 3));
                })
                .at(Stage.AFTERMATH, CALM - 14, (ctx, t) -> w(ctx).sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, w, 1.0f, 0.7f))
                .build();
    }

    /** The crown of a splash: a ring of shorter jets leaning nowhere, each its own height, round the main column. */
    private static void crown(WorldFx fx, Location at, int n, float radius, float width, float height, int life, Random rnd) {
        float a0 = rnd.nextFloat() * TAU;
        for (int i = 0; i < n; i++) {
            float ang = a0 + TAU * i / n + (rnd.nextFloat() - 0.5f) * 0.4f, r = radius * (0.8f + rnd.nextFloat() * 0.4f);
            Vfx.pillar(fx, "vfx.beam.pillar_water", at.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r), Quality.REDUCED,
                    width * (0.7f + rnd.nextFloat() * 0.6f), height * (0.55f + rnd.nextFloat() * 0.45f), life + rnd.nextInt(5));
        }
    }

    /** Rain over the pond: streaks of drops falling and rings where they land. */
    private static void rain(WorldFx fx, com.ascendinggens.fx.FxContext ctx, Location w, float k, long seed, Particle.DustOptions pale) {
        final String DROP = "vfx.mote.shard_water", RING = "vfx.ring.soft_water";
        Random rnd = new Random(seed);
        int n = q(ctx, 3, 2, 0);
        for (int i = 0; i < n; i++) {
            float ang = rnd.nextFloat() * TAU, r = (float) Math.sqrt(rnd.nextFloat()) * 12f * Math.max(0.3f, k), fall = 8 + rnd.nextFloat() * 4;
            Location top = w.clone().add(Math.cos(ang) * r, fall, Math.sin(ang) * r);
            int own = 6;
            fx.sprite(DROP, top, Quality.REDUCED, Display.Billboard.FIXED, own, 1, (age, m) ->
                    m.translate(0, -fall * age / own, 0).scale(0.4f, 1.6f, 0.4f));
            if (i == 0) Vfx.shockwave(fx, RING, w.clone().add(Math.cos(ang) * r, 0.03, Math.sin(ang) * r), Quality.FULL, 0.3f, 1.8f, 6);
        }
        fx.particle(Particle.FALLING_WATER, w.clone().add(0, 7, 0), q(ctx, 14, 7, 6), 7.0 * Math.max(0.3f, k), 2.0, 7.0 * Math.max(0.3f, k), 0, null, Quality.MINIMAL);
    }
}
