package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.bukkit.Actor;
import com.ascendinggens.fx.bukkit.Vfx;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.technique.bukkit.TechniqueCast;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.util.Vector;

import java.util.Random;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * The pickaxe's everyday and uncommon techniques: short, readable, out of the miner's way. Each is one idea with its
 * own shape and sound; the big set pieces have their own classes.
 */
public final class PickaxeFx {
    private PickaxeFx() {}

    private static final float TAU = 6.2832f;

    private static long seed(TechniqueCast cast) {
        Location t = cast.target();
        return t.getBlockX() * 31L + t.getBlockY() * 17L + t.getBlockZ() * 13L;
    }

    // ------------------------------------------------------------------------------------------------ Prospector
    /**
     * Prospector (2-8 %): three soul shards jump out of the block, hang turning for a moment, then dart into the
     * miner's armour one after another. 15 ticks.
     */
    public static Choreography prospector(TechniqueCast cast) {
        final String SHARD = "vfx.mote.shard_azure", GLINT = "vfx.flash.star_azure";
        Location from = cast.target(), to = cast.casterChest();
        Particle.DustOptions blue = dust(0x7CC4FF, 0.7f);
        Random rnd = new Random(seed(cast));
        float a0 = rnd.nextFloat() * TAU;
        return Choreography.builder("wisdom_sprout")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 15).stage(Stage.IMPACT, 1).stage(Stage.AFTERMATH, 3)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_CLUSTER_BREAK, from, 0.5f, 1.5f);
                    Vfx.flash(fx, GLINT, from, Quality.REDUCED, 1.0f, 3);
                    int n = q(ctx, 3, 2, 0);
                    for (int i = 0; i < n; i++) {
                        float ang = a0 + TAU * i / 3, hx = (float) Math.cos(ang) * 0.75f, hz = (float) Math.sin(ang) * 0.75f, hy = 0.75f + 0.2f * i;
                        int leave = 7 + i * 2;                                  // they go one after another
                        float tx = (float) (to.getX() - from.getX()), ty = (float) (to.getY() - from.getY()), tz = (float) (to.getZ() - from.getZ());
                        Curve out = Curve.from(0).to(4, 1, Ease.OUT_BACK).build();
                        Curve in = Curve.from(0).to(leave, 0).to(15, 1, Ease.IN_CUBIC).build();
                        fx.sprite(SHARD, from, Quality.REDUCED, Display.Billboard.FIXED, 15, 1, (age, m) -> {
                            float o = out.f(age), u = in.f(age), s = 1 - 0.5f * u;
                            m.translate(hx * o * (1 - u) + tx * u, hy * o * (1 - u) + ty * u, hz * o * (1 - u) + tz * u)
                                    .rotateY(age * 0.9f).scale(0.6f * s, 1.0f * s, 0.6f * s);
                        });
                    }
                })
                .during(Stage.MANIFESTATION, 1, 6, 2, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, from.clone().add(0, 0.6, 0), q(ctx, 2, 2, 3), 0.4, 0.3, 0.4, 0, blue, Quality.MINIMAL))
                .at(Stage.MANIFESTATION, 9, (ctx, t) -> w(ctx).sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, to, 0.4f, 1.5f))
                .at(Stage.MANIFESTATION, 12, (ctx, t) -> w(ctx).sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, to, 0.4f, 1.8f))
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, to, 0.45f, 2.0f);
                    ring(fx, to, 0.45, q(ctx, 8, 5, 4), 0, Particle.DUST, blue);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Key Finder
    /**
     * Key Finder (0.1-0.5 %): a ring of gold opens on the block, a key rises out of it turning, glints at the top of
     * its rise, then flies to the miner. 30 ticks.
     */
    public static Choreography keyFinder(TechniqueCast cast) {
        final String KEY = "vfx.icon.key", RING = "vfx.ring.soft_gold", SEAL = "vfx.circle.seal_gold", GLINT = "vfx.flash.star_gold";
        Location from = cast.target().clone().add(0, 0.55, 0), to = cast.casterChest();
        Particle.DustOptions gold = dust(0xFFD95E, 0.8f);
        int RISE = 14, HANG = 6, FLY = 9;
        float tx = (float) (to.getX() - from.getX()), ty = (float) (to.getY() - from.getY()), tz = (float) (to.getZ() - from.getZ());
        return Choreography.builder("pickaxe_common_keys")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, RISE + HANG).stage(Stage.IMPACT, FLY).stage(Stage.AFTERMATH, 4)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_CHAIN_BREAK, from, 0.8f, 1.4f);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, from, 0.6f, 1.19f);
                    Vfx.disc(fx, SEAL, from.clone().add(0, 0.02, 0), Quality.MINIMAL, RISE + HANG + 4,
                            Curve.from(0.3).to(5, 2.4, Ease.OUT_BACK).build(), 6f, 0);
                    Vfx.shockwave(fx, RING, from.clone().add(0, 0.04, 0), Quality.REDUCED, 0.5f, 3.4f, 8);
                    int life = RISE + HANG + FLY;
                    Curve up = Curve.from(-0.3).to(RISE, 1.35, Ease.OUT_BACK).build();
                    Curve grow = Curve.from(0.2).to(6, 1.25, Ease.OUT_BACK).to(RISE + HANG, 1.25).to(life, 0.35, Ease.IN_QUAD).build();
                    Curve go = Curve.from(0).to(RISE + HANG, 0).to(life, 1, Ease.IN_CUBIC).build();
                    // the turning slows as it reaches the top: two turns, ending face on to the miner
                    Curve turn = Curve.from(TAU * 2).to(RISE + 2, 0, Ease.OUT_CUBIC).build();
                    float face = Vfx.yaw(cast.facing());
                    fx.sprite(KEY, from, Quality.MINIMAL, Display.Billboard.FIXED, life, 1, (age, m) -> {
                        float u = go.f(age);
                        m.translate(tx * u, up.f(age) * (1 - u) + ty * u + 0.25f * (float) Math.sin(Math.PI * u), tz * u)
                                .rotateY(face + turn.f(age) + u * TAU).scale(grow.f(age));
                    });
                })
                .during(Stage.MANIFESTATION, 1, RISE, 2, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, from.clone().add(0, 0.3 + t * 0.07, 0), 2, 0.25, 0.2, 0.25, 0, gold, Quality.MINIMAL))
                .at(Stage.MANIFESTATION, 5, (ctx, t) -> w(ctx).sound(Sound.BLOCK_NOTE_BLOCK_CHIME, from, 0.6f, 1.41f))
                .at(Stage.MANIFESTATION, 10, (ctx, t) -> w(ctx).sound(Sound.BLOCK_NOTE_BLOCK_CHIME, from, 0.6f, 1.59f))
                .at(Stage.MANIFESTATION, RISE, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, from, 0.7f, 1.89f);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, from, 0.6f, 1.6f);
                    Vfx.flash(fx, GLINT, from.clone().add(0, 1.75, 0), Quality.REDUCED, 2.2f, 5);
                })
                .at(Stage.IMPACT, FLY - 1, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_ITEM_PICKUP, to, 0.5f, 1.3f);
                    ring(fx, to, 0.5, q(ctx, 10, 6, 4), 0, Particle.DUST, gold);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Echo
    /**
     * Echo (repeats another technique's reward): the same note three times, each fainter, each with a wider, thinner
     * ripple standing in the air where the block was. 14 ticks.
     */
    public static Choreography echo(TechniqueCast cast) {
        final String RING = "vfx.ring.soft_white", RING2 = "vfx.ring.soft_azure";
        Location c = cast.target();
        Location g = Vfx.ground(c).add(0, 0.04, 0);
        Particle.DustOptions pale = dust(0xD8E4F6, 0.7f);
        float[] vol = {0.5f, 0.3f, 0.16f}, size = {2.4f, 3.8f, 5.2f};
        Choreography.Builder b = Choreography.builder("echo")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 12).stage(Stage.IMPACT, 1).stage(Stage.AFTERMATH, 6);
        for (int i = 0; i < 3; i++) {
            int k = i;
            b.at(Stage.MANIFESTATION, i * 4, (ctx, t) -> {
                WorldFx fx = w(ctx);
                fx.sound(Sound.BLOCK_NOTE_BLOCK_BELL, c, vol[k], 1.19f);
                // each echo: a ripple on the ground and its ghost a little higher, wider and thinner than the last
                String asset = k == 0 ? RING : RING2;
                Actor a = Vfx.shockwave(fx, asset, g.clone().add(0, 0.5 * k, 0), k == 2 ? Quality.REDUCED : Quality.MINIMAL, 0.4f, size[k], 9);
                if (a != null && k > 0) a.frame(0, com.ascendinggens.assets.Assets.get().variant(asset, "_f" + k));
                fx.particle(Particle.DUST, c, Math.max(1, q(ctx, 4, 2, 2) - k), 0.3 + 0.3 * k, 0.3 + 0.3 * k, 0.3 + 0.3 * k, 0, pale, Quality.MINIMAL);
            });
        }
        return b.build();
    }

    // ------------------------------------------------------------------------------------------------ Phantom Step
    /**
     * Phantom Step (while moving): two streaks of afterimage race back along the step at ground level and a ripple
     * opens where the foot left the ground. Behind the miner, never in view. 8 ticks.
     */
    public static Choreography phantomStep(TechniqueCast cast) {
        final String RING = "vfx.ring.soft_violet", STREAK = "vfx.streak.ground_violet";
        Location feet = cast.caster().getLocation().add(0, 0.08, 0);
        float yaw = Vfx.yaw(cast.facing());
        Particle.DustOptions violet = dust(0xB070F8, 0.7f);
        return Choreography.builder("phantom_step")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 8).stage(Stage.IMPACT, 1).stage(Stage.AFTERMATH, 2)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_PHANTOM_FLAP, feet, 0.3f, 1.8f);
                    Vfx.shockwave(fx, RING, feet, Quality.REDUCED, 0.4f, 2.4f, 7);
                    for (int side = -1; side <= 1; side += 2) {
                        float off = side * 0.5f;
                        // streaks racing backwards along the ground from under the feet (the sprite points to -Z: turned round)
                        Curve back = Curve.from(-1.6).to(7, 3.0, Ease.OUT_CUBIC).build();   // from just ahead of the feet: the miner sees them leave
                        Curve len = Curve.from(0.6).to(3, 2.6, Ease.OUT_QUAD).to(7, 0.8, Ease.IN_QUAD).build();
                        Actor a = fx.sprite(STREAK, feet, Quality.MINIMAL, Display.Billboard.FIXED, 7, 1, (age, m) ->
                                m.rotateY(yaw + 3.14159f).translate(off, 0, -back.f(age)).scale(0.9f, 1, len.f(age)));
                        Vfx.dissolve(a, STREAK, 7, 4);
                    }
                    fx.particle(Particle.DUST, feet, q(ctx, 4, 2, 3), 0.25, 0.05, 0.25, 0, violet, Quality.MINIMAL);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Overcharge
    /**
     * Overcharge (0.2-0.4 %): a seal snaps open under the miner, lightning climbs round them in flickering turns
     * while motes wind up the same way, and it lets go overhead with a crack. 24 ticks.
     */
    public static Choreography overcharge(TechniqueCast cast) {
        final String SEAL = "vfx.circle.seal_azure", BOLT = "vfx.beam.bolt_azure", ORB = "vfx.mote.orb_azure", STAR = "vfx.flash.star_azure",
                SHOCK = "vfx.ring.shock_azure", SOFT = "vfx.ring.soft_azure";
        Location feet = cast.caster().getLocation().add(0, 0.06, 0);
        Location top = feet.clone().add(0, 3.3, 0);
        Random rnd = new Random(seed(cast));
        float a0 = rnd.nextFloat() * TAU;
        Particle.DustOptions blue = dust(0x7CC4FF, 0.8f);
        int CLIMB = 16;
        return Choreography.builder("overcharge")
                .stage(Stage.ANTICIPATION, 3).stage(Stage.MANIFESTATION, CLIMB).stage(Stage.IMPACT, 5).stage(Stage.AFTERMATH, 8)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, feet, 0.7f, 1.8f);
                    fx.sound(Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, feet, 0.5f, 1.6f);
                    Vfx.disc(fx, SEAL, feet, Quality.MINIMAL, 3 + CLIMB + 8, Curve.from(0.4).to(4, 3.8, Ease.OUT_BACK).build(), 9f, 0);
                })
                .during(Stage.MANIFESTATION, 0, CLIMB - 1, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    // a bolt standing on the seal, a different place each flicker, climbing round the miner
                    float ang = a0 + t * 0.85f, r = 1.7f;
                    float h = 1.4f + 2.0f * t / CLIMB;
                    Location at = feet.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                    Actor bolt = fx.sprite(BOLT, at, Quality.MINIMAL, Display.Billboard.FIXED, 3, 1, (age, m) ->
                            m.rotateY(-ang).scale(1.3f, h, 1.3f));
                    Vfx.dissolve(bolt, BOLT, 3, 2);
                    fx.sound(Sound.ENTITY_BEE_STING, at, 0.25f, 1.6f + t * 0.02f);
                    fx.particle(Particle.ELECTRIC_SPARK, at.clone().add(0, h * 0.5, 0), q(ctx, 4, 2, 1), 0.15, h * 0.3, 0.15, 0.02, null, Quality.MINIMAL);
                })
                .at(Stage.MANIFESTATION, 0, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int n = q(ctx, 6, 3, 0);
                    for (int i = 0; i < n; i++) {
                        float ph = a0 + TAU * i / n;
                        int delay = i * 2;
                        fx.sprite(ORB, feet, Quality.REDUCED, Display.Billboard.CENTER, CLIMB + 3, 2, (age, m) -> {
                            float u = Math.max(0, Math.min(1, (age - delay) / (float) (CLIMB + 3 - delay)));
                            float ang = ph + u * TAU * 1.5f, r = 1.5f * (1 - 0.75f * u * u);
                            m.translate((float) Math.cos(ang) * r, 3.3f * u * u + 0.1f, (float) Math.sin(ang) * r).scale(age < delay ? 0.001f : 0.4f);
                        });
                    }
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, top, 0.6f, 1.7f);
                    fx.sound(Sound.BLOCK_BEACON_ACTIVATE, top, 0.6f, 2.0f);
                    Vfx.flash(fx, STAR, top, Quality.REDUCED, 3.2f, 4);
                    Vfx.shockwave(fx, SHOCK, top, Quality.MINIMAL, 0.6f, 5.5f, 7, true);
                    Vfx.shockwave(fx, SOFT, feet.clone().add(0, 0.03, 0), Quality.REDUCED, 1.0f, 6.5f, 9);
                    fx.particle(Particle.ELECTRIC_SPARK, top, q(ctx, 24, 12, 6), 0.3, 0.3, 0.3, 0.25, null, Quality.MINIMAL);
                })
                .during(Stage.AFTERMATH, 0, 6, 2, Quality.REDUCED, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, feet.clone().add(0, 1.2, 0), 3, 0.8, 0.8, 0.8, 0, blue, Quality.REDUCED))
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Chain Reaction
    /**
     * Chain Reaction (0.5-1 %): the blast does not stop: it jumps to the next block, and the next, each jump quicker
     * and each pop a note higher, a ribbon of fire tying one to the next. Five jumps in 18 ticks.
     */
    public static Choreography chainReaction(TechniqueCast cast) {
        final String RIBBON = "vfx.streak.ribbon_fire", STAR = "vfx.flash.star_fire", SHOCK = "vfx.ring.shock_fire", BURST = "vfx.flash.burst_fire",
                PUFF = "vfx.cloud.puff_smoke", ORB = "vfx.mote.orb_fire";
        Random rnd = new Random(seed(cast));
        int HOPS = 5;
        int[] when = {0, 5, 9, 12, 14, 16};
        Location[] p = new Location[HOPS + 1];
        p[0] = cast.target().clone();
        float heading = rnd.nextFloat() * TAU;
        for (int i = 1; i <= HOPS; i++) {
            heading += (rnd.nextFloat() - 0.5f) * 2.4f;
            double d = 2.2 + rnd.nextFloat() * 1.3;
            p[i] = p[i - 1].clone().add(Math.cos(heading) * d, 0, Math.sin(heading) * d);
        }
        Particle.DustOptions ember = dust(0xFF8A2A, 1.0f);
        Choreography.Builder b = Choreography.builder("chain_reaction")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 18).stage(Stage.IMPACT, 2).stage(Stage.AFTERMATH, 12);
        for (int i = 0; i <= HOPS; i++) {
            int k = i;
            b.at(Stage.MANIFESTATION, when[i], (ctx, t) -> {
                WorldFx fx = w(ctx);
                float big = 1 + 0.12f * k;
                fx.sound(Sound.ENTITY_GENERIC_EXPLODE, p[k], 0.35f, 1.3f + 0.12f * k);
                fx.sound(Sound.BLOCK_NOTE_BLOCK_BASEDRUM, p[k], 0.7f, 0.8f + 0.2f * k);
                Vfx.flash(fx, STAR, p[k], Quality.REDUCED, 2.2f * big, 4);
                Vfx.shockwave(fx, SHOCK, p[k].clone().add(0, -0.42, 0), Quality.MINIMAL, 0.5f, 3.6f * big, 7);
                Vfx.billboard(fx, PUFF, p[k].clone().add(0, 0.3, 0), Quality.REDUCED, 10,
                        Curve.from(0.5).to(3, 1.5 * big, Ease.OUT_QUAD).to(10, 2.0 * big).build());
                fx.particle(Particle.DUST, p[k], q(ctx, 8, 4, 3), 0.4, 0.4, 0.4, 0, ember, Quality.MINIMAL);
                if (k < HOPS) {
                    Vfx.link(fx, RIBBON, p[k], p[k + 1], Quality.MINIMAL, 0.5f, when[k + 1] - when[k] + 3);
                    Vfx.flyTo(fx, ORB, p[k], p[k + 1], Quality.REDUCED, when[k + 1] - when[k], 0.7f, 0, 0.9f);
                }
            });
        }
        b.at(Stage.IMPACT, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, p[HOPS], 0.7f, 1.2f);
            Actor bu = fx.sprite(BURST, p[HOPS].clone().add(0, -0.4, 0), Quality.REDUCED, Display.Billboard.FIXED, 8, 1, (age, m) -> {
                float s = 1.5f + 5.5f * (float) Ease.OUT_EXPO.at(age / 8f);
                m.scale(s, 1, s);
            });
            Vfx.dissolve(bu, BURST, 8, 4);
            Vfx.embers(fx, ORB, p[HOPS], Quality.REDUCED, q(ctx, 8, 4, 0), 1.6f, 2.5f, 12, new Random(seed(cast) + 5));
        });
        return b.build();
    }

    // ------------------------------------------------------------------------------------------------ Heavenly Tribulation
    /**
     * Heavenly Tribulation (every few seconds): a knot of storm cloud snaps together over the block, one bolt comes
     * down through it, the cloud is blown open into a ring. Small and quick: it is always there. 19 ticks.
     */
    public static Choreography tribulation(TechniqueCast cast) {
        final String CLOUD = "vfx.cloud.puff_smoke", BOLT = "vfx.beam.bolt_violet", STAR = "vfx.flash.star_violet", SOFT = "vfx.ring.soft_violet",
                CRACK = "vfx.decal.crack_violet";
        Location g = Vfx.ground(cast.target());
        float h = 4.2f;
        Location sky = g.clone().add(0, h, 0);
        Random rnd = new Random(seed(cast));
        return Choreography.builder("heavenly_storm")
                .stage(Stage.ANTICIPATION, 5).stage(Stage.MANIFESTATION, 3).stage(Stage.IMPACT, 3).stage(Stage.AFTERMATH, 8)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_BREEZE_INHALE, sky, 0.5f, 0.7f);
                    // three puffs rush together into one knot, and are blown apart when the bolt has passed
                    int n = q(ctx, 3, 2, 1);
                    for (int i = 0; i < n; i++) {
                        float ang = TAU * i / 3 + rnd.nextFloat(), r0 = 1.6f;
                        Curve in = Curve.from(r0).to(5, 0.25, Ease.OUT_CUBIC).to(8, 0.25).to(11, 1.5, Ease.OUT_EXPO).build();
                        Curve size = Curve.from(0.6).to(5, 1.9, Ease.OUT_QUAD).to(8, 2.1).to(11, 1.2, Ease.OUT_QUAD).build();
                        Actor a = fx.sprite(CLOUD, sky, Quality.MINIMAL, Display.Billboard.CENTER, 11, 1, (age, m) ->
                                m.translate((float) Math.cos(ang) * in.f(age), 0.15f * (float) Math.sin(ang * 3), (float) Math.sin(ang) * in.f(age)).scale(size.f(age)));
                        Vfx.dissolve(a, CLOUD, 11, 3);
                    }
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, g, 0.5f, 1.5f);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, g, 0.25f, 1.9f);
                    float turn = rnd.nextFloat() * TAU;
                    // the bolt is there at once and flickers out
                    Curve wd = Curve.from(1.5).to(1, 1.0).to(2, 1.6).to(5, 0.3, Ease.IN_QUAD).build();
                    Actor bolt = fx.sprite(BOLT, g, Quality.MINIMAL, Display.Billboard.FIXED, 5, 1, (age, m) ->
                            m.rotateY(turn).scale(wd.f(age), h, wd.f(age)));
                    Vfx.dissolve(bolt, BOLT, 5, 3);
                    Vfx.flash(fx, STAR, g.clone().add(0, 0.4, 0), Quality.REDUCED, 2.4f, 3);
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Vfx.shockwave(fx, SOFT, g.clone().add(0, 0.05, 0), Quality.MINIMAL, 0.6f, 4.4f, 8);
                    Vfx.shockwave(fx, SOFT, sky, Quality.REDUCED, 0.8f, 4.5f, 6, true);
                    Vfx.disc(fx, CRACK, g.clone().add(0, 0.03, 0), Quality.REDUCED, 11, Curve.from(0.8).to(3, 2.8, Ease.OUT_EXPO).build(), 0, rnd.nextInt(360));
                    fx.particle(Particle.ELECTRIC_SPARK, g.clone().add(0, 0.3, 0), q(ctx, 10, 5, 3), 0.3, 0.2, 0.3, 0.12, null, Quality.MINIMAL);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Creation and Destruction
    /**
     * Creation and Destruction: a taiji opens on the ground and turns faster and faster; a white orb and a dark orb
     * chase each other round it, wind inwards and upwards, meet, and for one beat nothing; then two waves leave, the
     * white one along the ground, the dark one in the air. 36 ticks.
     */
    public static Choreography creationDestruction(TechniqueCast cast) {
        final String TAIJI = "vfx.circle.taiji", YANG = "vfx.mote.orb_white", YIN = "vfx.mote.orb_void", STAR = "vfx.flash.star_white",
                SHOCK_W = "vfx.ring.shock_white", SHOCK_V = "vfx.ring.shock_violet", BURST = "vfx.flash.burst_void";
        Location g = Vfx.ground(cast.target()).add(0, 0.05, 0);
        int CHASE = 20;
        float meetY = 1.7f;
        Location meet = g.clone().add(0, meetY, 0);
        Particle.DustOptions white = dust(0xF4FCFF, 0.8f), dark = dust(0x3A1470, 1.0f);
        return Choreography.builder("creation_destruction")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, CHASE).stage(Stage.IMPACT, 6).stage(Stage.AFTERMATH, 10)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, g, 0.6f, 0.8f);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, g, 0.6f, 0.94f);
                    // the taiji: springs open, spins up, is drawn into the point as they meet
                    Curve size = Curve.from(0.3).to(5, 4.4, Ease.OUT_BACK).to(CHASE - 3, 4.4).to(CHASE + 2, 0.2, Ease.IN_CUBIC).build();
                    fx.sprite(TAIJI, g, Quality.MINIMAL, Display.Billboard.FIXED, CHASE + 2, 1, (age, m) -> {
                        float s = size.f(age);
                        m.rotateY(-0.012f * age * age).scale(s, 1, s);
                    });
                    for (int i = 0; i < 2; i++) {
                        float ph = i * 3.14159f;
                        fx.sprite(i == 0 ? YANG : YIN, g, Quality.MINIMAL, Display.Billboard.CENTER, CHASE + 1, 1, (age, m) -> {
                            float u = Math.min(1, age / (float) CHASE);
                            float ang = ph + 0.012f * age * age * 1.6f + 1.2f, r = 1.9f * (1 - u * u * u);
                            m.translate((float) Math.cos(ang) * r, 0.25f + (meetY - 0.25f) * u * u, (float) Math.sin(ang) * r).scale(0.75f + 0.35f * u);
                        });
                    }
                })
                .during(Stage.MANIFESTATION, 2, CHASE - 2, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    float u = t / (float) CHASE, ang = 0.012f * t * t * 1.6f + 1.2f, r = 1.9f * (1 - u * u * u);
                    double y = 0.25 + (meetY - 0.25) * u * u;
                    fx.particle(Particle.DUST, g.clone().add(Math.cos(ang) * r, y, Math.sin(ang) * r), 1, 0, 0, 0, 0, white, Quality.MINIMAL);
                    fx.particle(Particle.DUST, g.clone().add(-Math.cos(ang) * r, y, -Math.sin(ang) * r), 1, 0, 0, 0, 0, dark, Quality.MINIMAL);
                    if (t % 6 == 2) fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, g, 0.5f, 0.94f + t * 0.045f);
                })
                // one beat of nothing, then both at once
                .at(Stage.IMPACT, 2, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BEACON_ACTIVATE, meet, 0.7f, 1.6f);
                    fx.sound(Sound.ENTITY_WARDEN_SONIC_BOOM, meet, 0.35f, 1.6f);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_BREAK, meet, 0.9f, 0.6f);
                    Vfx.flash(fx, STAR, meet, Quality.REDUCED, 4.5f, 4);
                    Vfx.shockwave(fx, SHOCK_W, g.clone().add(0, 0.04, 0), Quality.MINIMAL, 0.8f, 10f, 10);
                    Vfx.shockwave(fx, SHOCK_V, meet, Quality.MINIMAL, 0.8f, 8f, 9, true);
                    Actor bu = fx.sprite(BURST, meet, Quality.REDUCED, Display.Billboard.FIXED, 7, 1, (age, m) -> {
                        float s = 1.2f + 5.5f * (float) Ease.OUT_EXPO.at(age / 7f);
                        m.scale(s, -1, s);
                    });
                    Vfx.dissolve(bu, BURST, 7, 4);
                    fx.particle(Particle.END_ROD, meet, q(ctx, 14, 7, 3), 0.1, 0.1, 0.1, 0.12, null, Quality.MINIMAL);
                    fx.particle(Particle.DUST, meet, q(ctx, 14, 7, 3), 0.8, 0.5, 0.8, 0, dark, Quality.MINIMAL);
                })
                .at(Stage.AFTERMATH, 0, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed(cast));
                    Vfx.embers(fx, YANG, g, Quality.REDUCED, q(ctx, 5, 3, 0), 2.2f, 2.5f, 10, rnd);
                    Vfx.embers(fx, YIN, g, Quality.REDUCED, q(ctx, 5, 3, 0), 2.2f, 2.5f, 10, rnd);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Thunder Palm
    /**
     * Thunder Palm (1-3 %, the blast enchant): a palm of force as wide as the blast drops out of the air and stamps
     * the rock: its print burns on the ground, lightning stands up at the fingertips, a ring runs to the edge of
     * the blast. {@code radius}: the blast radius in blocks. 21 ticks.
     */
    public static Choreography thunderPalm(TechniqueCast cast, double radius) {
        final String PALM = "vfx.decal.palm", BOLT = "vfx.beam.bolt_violet", STAR = "vfx.flash.star_violet", SHOCK = "vfx.ring.shock_violet",
                PUFF = "vfx.cloud.puff_dust", STREAK = "vfx.streak.ground_violet";
        float r = (float) Math.max(1.5, Math.min(4.5, radius));
        Location g = Vfx.ground(cast.target()).add(0, 0.05, 0);
        float yawDeg = (float) Math.toDegrees(Vfx.yaw(cast.facing()));
        float span = 2 * r + 1.2f;
        int FALL = 5;
        Particle.DustOptions violet = dust(0xB070F8, 0.9f);
        return Choreography.builder("thunder_palm")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, FALL).stage(Stage.IMPACT, 4).stage(Stage.AFTERMATH, 12)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_BREEZE_WIND_BURST, g, 0.5f, 0.6f);
                    // the palm in the air: its upper face for those above, its mirrored twin for those below (see Vfx.sky)
                    Curve y = Curve.from(4.2).to(1, 4.0).to(FALL, 0.1, Ease.IN_CUBIC).build();
                    Curve s = Curve.from(span * 0.5).to(FALL, span, Ease.OUT_QUAD).build();
                    fx.sprite(PALM, g, Quality.MINIMAL, Display.Billboard.FIXED, FALL, 1, (age, m) -> {
                        float sz = s.f(age);
                        m.translate(0, y.f(age), 0).rotateY(yawDeg * 0.01745f).scale(sz, 1, sz);
                    });
                    fx.sprite(PALM, g, Quality.REDUCED, Display.Billboard.FIXED, FALL, 1, (age, m) -> {
                        float sz = s.f(age);
                        m.translate(0, y.f(age) - 0.03f, 0).rotateY(yawDeg * 0.01745f).scale(sz, -1, sz);
                    });
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed(cast));
                    fx.sound(Sound.ENTITY_GENERIC_EXPLODE, g, 0.6f, 0.8f);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, g, 0.5f, 1.2f);
                    fx.sound(Sound.BLOCK_ANVIL_LAND, g, 0.25f, 0.5f);
                    // the print: lands a little too big and settles (the squash of the hit), then burns away
                    Vfx.disc(fx, PALM, g, Quality.MINIMAL, 16, Curve.from(span * 1.18).to(3, span, Ease.OUT_QUAD).build(), 0, yawDeg);
                    Vfx.flash(fx, STAR, g.clone().add(0, 0.5, 0), Quality.REDUCED, span * 0.9f, 4);
                    Vfx.shockwave(fx, SHOCK, g.clone().add(0, 0.03, 0), Quality.MINIMAL, 1f, 2 * r + 3.5f, 9);
                    Vfx.streaks(fx, STREAK, g.clone().add(0, 0.02, 0), Quality.REDUCED, q(ctx, 6, 3, 0), r * 0.5f, r + 2f, 2.2f, 8, rnd);
                    Vfx.debris(fx, g, Quality.REDUCED, Vfx.debrisPalette(g, 2), q(ctx, 7, 3, 0), r * 0.7f, 0.34f, 16, rnd);
                    // lightning at the fingertips
                    float yaw = yawDeg * 0.01745f;
                    float[][] tips = {{-0.52f, 0.52f}, {-0.20f, 0.82f}, {0.05f, 0.90f}, {0.30f, 0.78f}, {0.80f, 0.14f}};
                    int n = q(ctx, 5, 3, 0);
                    for (int i = 0; i < n; i++) {
                        // sprite space (x right, y forward) -> world: forward is -Z turned by yaw
                        float lx = tips[i][0] * span / 2, lz = -tips[i][1] * span / 2;
                        double wx = lx * Math.cos(yaw) + lz * Math.sin(yaw), wz = -lx * Math.sin(yaw) + lz * Math.cos(yaw);
                        float h = 2.2f + rnd.nextFloat() * 1.4f, turn = rnd.nextFloat() * TAU;
                        int delay = i % 3;
                        Actor bolt = fx.sprite(BOLT, g.clone().add(wx, 0, wz), Quality.REDUCED, Display.Billboard.FIXED, 5 + delay, 1, (age, m) ->
                                m.rotateY(turn).scale(age < delay ? 0.001f : 0.9f, h, age < delay ? 0.001f : 0.9f));
                        Vfx.dissolve(bolt, BOLT, 5 + delay, 3);
                    }
                    int puffs = q(ctx, 5, 3, 0);
                    for (int i = 0; i < puffs; i++) {
                        float ang = TAU * i / puffs + rnd.nextFloat();
                        Vfx.billboard(fx, PUFF, g.clone().add(Math.cos(ang) * r, 0.4, Math.sin(ang) * r), Quality.REDUCED, 12,
                                Curve.from(0.6).to(4, 1.7, Ease.OUT_QUAD).to(12, 2.1).build());
                    }
                    fx.particle(Particle.DUST, g.clone().add(0, 0.4, 0), q(ctx, 16, 8, 6), r * 0.5, 0.3, r * 0.5, 0, violet, Quality.MINIMAL);
                    fx.particle(Particle.ELECTRIC_SPARK, g.clone().add(0, 0.4, 0), q(ctx, 12, 6, 4), r * 0.4, 0.3, r * 0.4, 0.1, null, Quality.MINIMAL);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Wind Slash
    /** How far behind the block the blade forms, how far past it it flies, and the half width of the layer it cuts. */
    static final float BACK = 2, FORWARD = 10, HALF_WIDTH = 4.5f;

    /**
     * Wind Slash (a whole layer pays): air is drawn in to a point behind the block, a crescent of wind as wide as the
     * layer leaps from it and crosses the layer, hard edge first, with a second, paler one a beat behind; streaks
     * race under it and dust lifts where it passed. 24 ticks.
     */
    public static Choreography windSlash(TechniqueCast cast) {
        final String SLASH = "vfx.flash.slash_white", SLASH2 = "vfx.flash.slash_jade", STREAK = "vfx.streak.ground_white", SOFT = "vfx.ring.soft_white",
                PUFF = "vfx.cloud.puff_dust";
        Vector f = cast.facing();
        Location g = Vfx.ground(cast.target());
        Location start = g.clone().subtract(f.clone().multiply(BACK)).add(0, 0.5, 0);
        float yaw = Vfx.yaw(f);
        float dist = BACK + FORWARD;
        int GATHER = 5, FLIGHT = 9;
        Particle.DustOptions mist = dust(0xE6F4EE, 1.0f);
        return Choreography.builder("wind_slash")
                .stage(Stage.ANTICIPATION, GATHER).stage(Stage.MANIFESTATION, FLIGHT).stage(Stage.IMPACT, 2).stage(Stage.AFTERMATH, 8)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_BREEZE_CHARGE, start, 0.7f, 1.3f);
                    // air drawn in: a ring closing on the point the blade will leap from
                    Curve in = Curve.from(5.5).to(GATHER, 0.4, Ease.IN_QUAD).build();
                    fx.sprite(SOFT, start, Quality.MINIMAL, Display.Billboard.FIXED, GATHER, 1, (age, m) -> m.scale(in.f(age), 1, in.f(age)));
                    fx.particle(Particle.CLOUD, start, q(ctx, 6, 3, 2), 1.2, 0.3, 1.2, 0.01, null, Quality.MINIMAL);
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_PLAYER_ATTACK_SWEEP, start, 1f, 0.6f);
                    fx.sound(Sound.ENTITY_BREEZE_SHOOT, start, 0.8f, 1.1f);
                    for (int i = 0; i < 2; i++) {
                        int delay = i * 2;
                        String asset = i == 0 ? SLASH : SLASH2;
                        float wide = (2 * HALF_WIDTH + 1.5f) * (i == 0 ? 1 : 0.8f);
                        // fast out of the gate, easing as it reaches the far side; it opens to full width as it goes
                        Curve go = Curve.from(0).to(delay, 0).to(delay + FLIGHT, dist, Ease.OUT_QUAD).build();
                        Curve open = Curve.from(1.0).to(delay, 1.0).to(delay + 4, wide, Ease.OUT_BACK).build();
                        Actor a = fx.sprite(asset, start, i == 0 ? Quality.MINIMAL : Quality.REDUCED, Display.Billboard.FIXED, delay + FLIGHT + 2, 1, (age, m) -> {
                            float s = age < delay ? 0.001f : open.f(age);
                            // leaning back, so those behind it see the face of the crescent and not its edge
                            m.rotateY(yaw).translate(0, 0.35f - 0.05f * delay, -go.f(age)).rotateX(0.5f).scale(s, 1, s * 0.8f);
                        });
                        Vfx.dissolve(a, asset, delay + FLIGHT + 2, 4);
                    }
                    // streaks along the ground under it, fanned across the layer
                    int n = q(ctx, 7, 4, 0);
                    for (int i = 0; i < n; i++) {
                        float off = HALF_WIDTH * (-1 + 2f * i / Math.max(1, n - 1));
                        Curve go = Curve.from(0).to(FLIGHT, dist - Math.abs(off) * 0.5f, Ease.OUT_QUAD).build();
                        Actor a = fx.sprite(STREAK, start.clone().add(0, -0.42, 0), Quality.REDUCED, Display.Billboard.FIXED, FLIGHT + 3, 1, (age, m) ->
                                m.rotateY(yaw).translate(off, 0, -go.f(age) + 1.5f).scale(1.0f, 1, 3.4f));
                        Vfx.dissolve(a, STREAK, FLIGHT + 3, 5);
                    }
                })
                .during(Stage.MANIFESTATION, 1, FLIGHT - 1, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    float u = (float) Ease.OUT_QUAD.at((t + 1) / (double) FLIGHT);
                    Location mid = start.clone().add(f.clone().multiply(dist * u));
                    Vector side = new Vector(-f.getZ(), 0, f.getX());
                    for (int sgn = -1; sgn <= 1; sgn += 2) {
                        Location p = mid.clone().add(side.clone().multiply(sgn * HALF_WIDTH * 0.75)).add(0, -0.2, 0);
                        Vfx.billboard(fx, PUFF, p, Quality.REDUCED, 9, Curve.from(0.4).to(3, 1.2, Ease.OUT_QUAD).to(9, 1.6).build());
                        fx.particle(Particle.DUST, p, q(ctx, 3, 2, 2), 0.5, 0.2, 0.5, 0, mist, Quality.MINIMAL);
                    }
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Location end = start.clone().add(f.clone().multiply(dist));
                    fx.sound(Sound.ENTITY_BREEZE_WIND_BURST, end, 0.9f, 0.9f);
                    Vfx.shockwave(fx, SOFT, end.clone().add(0, -0.4, 0), Quality.REDUCED, 1f, 7f, 8);
                    fx.particle(Particle.CLOUD, end, q(ctx, 10, 5, 3), HALF_WIDTH * 0.5, 0.3, HALF_WIDTH * 0.5, 0.03, null, Quality.MINIMAL);
                })
                .build();
    }
}
