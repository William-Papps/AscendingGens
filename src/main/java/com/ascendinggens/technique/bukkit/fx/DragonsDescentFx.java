package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxContext;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.anim.Frames;
import com.ascendinggens.fx.anim.Path3;
import com.ascendinggens.fx.bukkit.Actor;
import com.ascendinggens.fx.bukkit.Serpent;
import com.ascendinggens.fx.bukkit.Vfx;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.fx.rig.Rig;
import com.ascendinggens.fx.rig.Rigs;
import com.ascendinggens.technique.bukkit.TechniqueCast;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.List;
import java.util.Random;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Dragon's Descent, the pickaxe's ultimate. A celestial jade dragon, about twenty blocks long, comes out of a gate in
 * the sky, coils down around the strike point, rears over it and dives head first into the ground.
 *
 * <ol>
 *   <li><b>ANTICIPATION (36)</b> heavenly summoning: a seal marks the strike point, a cloud vortex and a two-wheeled
 *   formation open high above, qi is drawn up from the ground into the gate.</li>
 *   <li><b>MANIFESTATION (84)</b> the dragon pushes out of the gate roaring, coils once around the strike point
 *   (its body following its head through every turn, undulating and banking), slows as it rears over the target, then
 *   dives, accelerating, while rings of light close in on the seal below.</li>
 *   <li><b>IMPACT (12)</b> its head hits the seal: a two-tick flash, a white shockwave and a jade one behind it,
 *   a pillar of light, a burst of shards, cracks opening in the ground, thrown rubble, a rolling wreath of dust.
 *   The body pours into the ground behind the head, each segment kicking up its own burst.</li>
 *   <li><b>AFTERMATH (44)</b> the cracks glow and dissolve, spirit flames burn out on them, embers rise, the gate
 *   closes.</li>
 * </ol>
 *
 * Everything here is presentation: the cast is an immutable record, nothing in this class changes the world or pays
 * anything. The rig is {@code vfx/rigs/dragon.json} (art/vfx/dragon.py); the sprites are the shared VFX library.
 */
public final class DragonsDescentFx {
    private DragonsDescentFx() {}

    static final int ANTICIPATION = 36, MANIFESTATION = 84, IMPACT = 12, AFTERMATH = 44;
    /** Serpent age at which the nose reaches the ground: the serpent starts one tick into MANIFESTATION. */
    static final int LAND = MANIFESTATION - 1;
    static final int STEP = 2;

    private static final String OUTER = "vfx.circle.heaven_outer", INNER = "vfx.circle.heaven_inner", SEAL = "vfx.circle.seal_jade",
            VORTEX = "vfx.circle.vortex", SHOCK_W = "vfx.ring.shock_white", SHOCK_J = "vfx.ring.shock_jade", SOFT = "vfx.ring.soft_jade",
            DUST = "vfx.ring.dust", FLASH = "vfx.flash.star_white", BURST = "vfx.flash.burst_jade", ORB = "vfx.mote.orb_jade",
            ORB_GOLD = "vfx.mote.orb_gold", SHARD = "vfx.mote.shard_jade", PILLAR = "vfx.beam.pillar_jade",
            STREAK = "vfx.streak.ground_jade", CRACK = "vfx.decal.crack_jade", FLAME = "vfx.flame.spirit_jade",
            CLOUD = "vfx.cloud.bank_storm", PUFF = "vfx.cloud.puff_dust";

    /** Everything one cast needs, worked out once: where things are and how the dragon flies. */
    private record Plan(Location ground, Location gate, Path3 path, Frames frames, double apex, float scale, int stage, long seed) {}

    public static Choreography create(TechniqueCast cast) {
        int stage = Math.max(0, Math.min(3, cast.stage()));
        Plan plan = plan(cast, stage);
        Location g = plan.ground, gate = plan.gate;
        Particle.DustOptions jade = dust(0x3FCB8E, 1.5f), pale = dust(0xA8F4D2, 1.1f), gold = dust(0xF2C14E, 1.2f);
        int total = ANTICIPATION + MANIFESTATION + IMPACT + AFTERMATH;

        return Choreography.builder("dragons_descent")
                .stage(Stage.ANTICIPATION, ANTICIPATION)
                .stage(Stage.MANIFESTATION, MANIFESTATION)
                .stage(Stage.IMPACT, IMPACT)
                .stage(Stage.AFTERMATH, AFTERMATH)

                // ---------------------------------------------------------------- 1. heavenly summoning
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(plan.seed);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, g, 0.7f, 0.5f);
                    fx.sound(Sound.BLOCK_BEACON_ACTIVATE, g, 1.0f, 0.6f);
                    // the seal that marks where it will land: it stays until the dragon hits it
                    int sealLife = ANTICIPATION + MANIFESTATION + 1;
                    Vfx.disc(fx, SEAL, g.clone().add(0, 0.04, 0), Quality.MINIMAL, sealLife,
                            Curve.from(0.4).to(9, 5.2, Ease.OUT_BACK).to(ANTICIPATION + 60, 5.2).to(sealLife, 3.2, Ease.IN_CUBIC).build(), 2.2f, 0);
                    // the gate: a vortex of cloud with the formation turning below it
                    int gateLife = total - 14;
                    Vfx.sky(fx, VORTEX, gate.clone().add(0, 0.5, 0), Quality.MINIMAL, gateLife,
                            Curve.from(1).to(22, 21, Ease.OUT_CUBIC).to(gateLife - 16, 21).to(gateLife, 5, Ease.IN_CUBIC).build(), 4.5f, 0);
                    Vfx.risingMotes(fx, ORB, g.clone().add(0, 0.3, 0), Quality.REDUCED, q(ctx, 14, 7, 0), 5.5f,
                            (float) (gate.getY() - g.getY()) - 1, ANTICIPATION + 6, 18, rnd);
                })
                .at(Stage.ANTICIPATION, 8, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int life = total - 8 - 20;
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, g, 1.0f, 0.7f);
                    Vfx.sky(fx, OUTER, gate.clone().add(0, -0.4, 0), Quality.MINIMAL, life,
                            Curve.from(0.5).to(13, 13.5, Ease.OUT_BACK).to(life - 12, 13.5).to(life, 2, Ease.IN_BACK).build(), -1.4f, 0);
                    Vfx.sky(fx, INNER, gate.clone().add(0, -1.1, 0), Quality.REDUCED, life,
                            Curve.from(0.3).to(4, 0.3).to(17, 7, Ease.OUT_BACK).to(life - 12, 7).to(life, 1, Ease.IN_BACK).build(), 3.2f, 20);
                })
                .at(Stage.ANTICIPATION, 14, Quality.FULL, (ctx, t) -> {
                    // storm clouds gathering around the gate
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(plan.seed + 3);
                    int life = total - 14 - 26;
                    for (int i = 0; i < 6; i++) {
                        float ang = (float) (Math.PI * 2 * i / 6) + rnd.nextFloat() * 0.5f, r = 9.5f + rnd.nextFloat() * 2.5f;
                        float y = -0.5f + rnd.nextFloat() * 2.5f, size = 4.5f + rnd.nextFloat() * 2.5f, drift = (rnd.nextFloat() - 0.5f) * 0.012f;
                        Curve grow = Curve.from(0.2).to(16, size, Ease.OUT_CUBIC).to(life - 10, size).to(life, 0.5, Ease.IN_QUAD).build();
                        Actor a = fx.sprite(CLOUD, gate, Quality.FULL, Display.Billboard.CENTER, life, 4, (age, m) -> {
                            float an = ang + drift * age;
                            m.translate((float) Math.cos(an) * r, y, (float) Math.sin(an) * r).scale(grow.f(age));
                        });
                        Vfx.dissolve(a, CLOUD, life, 9);
                    }
                })
                .during(Stage.ANTICIPATION, 4, ANTICIPATION - 1, 3, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    // qi lifting off the ground around the seal, lightning stirring in the vortex
                    fx.particle(Particle.DUST, g.clone().add(0, 0.6 + t * 0.12, 0), q(ctx, 6, 3, 1), 2.2, 0.4, 2.2, 0, jade, Quality.MINIMAL);
                    fx.particle(Particle.ELECTRIC_SPARK, gate.clone().add(0, -0.5, 0), q(ctx, 5, 2, 0), 3.0, 0.3, 3.0, 0.02, null, Quality.REDUCED);
                })
                .at(Stage.ANTICIPATION, 24, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, gate, 1.2f, 0.75f);
                    fx.sound(Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, g, 0.8f, 0.6f);
                })

                // ---------------------------------------------------------------- 2. manifestation and descent
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.put("dragon", fx.add(dragon(fx, plan)));
                    fx.sound(Sound.ENTITY_ENDER_DRAGON_GROWL, gate, 2.0f, 0.65f);
                    fx.sound(Sound.ENTITY_RAVAGER_ROAR, gate, 1.6f, 0.55f);
                    Vfx.shockwave(fx, SHOCK_J, gate.clone().add(0, -1.6, 0), Quality.REDUCED, 3, 17, 12);
                    fx.particle(Particle.CLOUD, gate.clone().add(0, -1, 0), q(ctx, 30, 14, 5), 2.0, 0.3, 2.0, 0.08, null, Quality.MINIMAL);
                })
                // a wake of spirit fire behind the tail, wind off the body
                .during(Stage.MANIFESTATION, 14, MANIFESTATION - 1, 3, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Serpent s = fx.get("dragon");
                    if (s == null || s.done()) return;
                    Vector3f at = s.tailAt(14 + t, new Vector3f());
                    Curve size = Curve.from(1.5).to(12, 0.1, Ease.IN_QUAD).build();
                    fx.sprite(FLAME, g, Quality.REDUCED, Display.Billboard.FIXED, 12, 3, (age, m) -> m.translate(at.x, at.y - 0.4f, at.z).scale(size.f(age)));
                    fx.particle(Particle.DUST, g.clone().add(at.x, at.y, at.z), q(ctx, 4, 2, 0), 0.5, 0.5, 0.5, 0, pale, Quality.REDUCED);
                })
                .at(Stage.MANIFESTATION, 20, (ctx, t) -> w(ctx).sound(Sound.ENTITY_ENDER_DRAGON_FLAP, g, 1.4f, 0.6f))
                .at(Stage.MANIFESTATION, 34, (ctx, t) -> w(ctx).sound(Sound.ENTITY_ENDER_DRAGON_FLAP, g, 1.4f, 0.7f))
                .at(Stage.MANIFESTATION, 46, (ctx, t) -> w(ctx).sound(Sound.ENTITY_PHANTOM_SWOOP, g, 1.4f, 0.5f))
                // it rears over the target and roars
                .at(Stage.MANIFESTATION, 56, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_ENDER_DRAGON_GROWL, g, 2.0f, 0.85f);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, g, 0.8f, 1.4f);
                })
                // the dive: rings of light close in on the seal, speed lines fall behind the head
                .during(Stage.MANIFESTATION, 62, 76, 6, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Curve size = Curve.from(11).to(9, 1.6, Ease.IN_QUAD).build();
                    Actor a = fx.sprite(SOFT, g.clone().add(0, 0.06, 0), Quality.MINIMAL, Display.Billboard.FIXED, 9, 1, (age, m) -> {
                        float s = size.f(age);
                        m.scale(s, 1, s);
                    });
                    Vfx.dissolve(a, SOFT, 9, 3);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, g, 0.7f, 0.6f + t * 0.03f);
                })
                .at(Stage.MANIFESTATION, 66, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ITEM_TRIDENT_RIPTIDE_3, g, 1.3f, 0.55f);
                    fx.sound(Sound.ENTITY_WITHER_SHOOT, g, 0.5f, 0.5f);
                })
                .during(Stage.MANIFESTATION, 66, MANIFESTATION - 1, 1, Quality.FULL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Serpent s = fx.get("dragon");
                    if (s == null || s.done()) return;
                    Random rnd = new Random(plan.seed + 100 + t);
                    Vector3f h = s.headAt(66 + t + 1, new Vector3f());
                    for (int i = 0; i < 2; i++) {
                        float ang = rnd.nextFloat() * 6.2832f, r = 1.4f + rnd.nextFloat() * 1.6f, len = 3 + rnd.nextFloat() * 3;
                        float x = h.x + (float) Math.cos(ang) * r, z = h.z + (float) Math.sin(ang) * r, y = h.y + 1 + rnd.nextFloat() * 2;
                        Curve w = Curve.from(0.9).to(6, 0.05, Ease.IN_QUAD).build();
                        fx.sprite(SHARD, g, Quality.FULL, Display.Billboard.FIXED, 6, 2, (age, m) -> m.translate(x, y, z).scale(w.f(age), len, w.f(age)));
                    }
                })

                // ---------------------------------------------------------------- 3. impact (the nose lands on tick 0)
                .at(Stage.IMPACT, 0, (ctx, t) -> impact(ctx, plan, jade, gold))
                .at(Stage.IMPACT, 2, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Vfx.shockwave(fx, SHOCK_J, g.clone().add(0, 0.10, 0), Quality.MINIMAL, 1.5f, 17, 13);
                    fx.sound(Sound.ENTITY_WARDEN_SONIC_BOOM, g, 0.8f, 0.6f);
                })
                .at(Stage.IMPACT, 3, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Curve size = Curve.from(3).to(22, 15, Ease.OUT_CUBIC).build();
                    Actor a = fx.sprite(DUST, g.clone().add(0, 0.25, 0), Quality.REDUCED, Display.Billboard.FIXED, 22, 1, (age, m) -> {
                        float s = size.f(age);
                        m.rotateY(age * 0.012f).scale(s, 1, s);
                    });
                    Vfx.dissolve(a, DUST, 22, 12);
                })

                // ---------------------------------------------------------------- 4. aftermath
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(plan.seed + 7);
                    // spirit fire burning out along the cracks, embers lifting off
                    int flames = q(ctx, 9, 5, 0);
                    for (int i = 0; i < flames; i++) {
                        float ang = (float) (Math.PI * 2 * (i + rnd.nextFloat() * 0.7f) / flames), r = 1.2f + rnd.nextFloat() * 4.2f;
                        float x = (float) Math.cos(ang) * r, z = (float) Math.sin(ang) * r, size = 0.9f + rnd.nextFloat() * 1.1f;
                        int life = 22 + rnd.nextInt(18);
                        Curve c = Curve.from(0.2).to(4, size, Ease.OUT_BACK).to(life, 0.05, Ease.IN_QUAD).build();
                        fx.sprite(FLAME, g, Quality.REDUCED, Display.Billboard.FIXED, life, 3, (age, m) -> m.translate(x, 0.5f * c.f(age), z).scale(c.f(age)));
                    }
                    Vfx.embers(fx, ORB, g.clone().add(0, 0.3, 0), Quality.REDUCED, q(ctx, 12, 6, 0), 5.5f, 7, AFTERMATH - 4, rnd);
                    Vfx.embers(fx, ORB_GOLD, g.clone().add(0, 0.3, 0), Quality.FULL, 6, 4.5f, 9, AFTERMATH - 4, rnd);
                    fx.sound(Sound.BLOCK_BEACON_DEACTIVATE, g, 0.9f, 0.7f);
                })
                .during(Stage.AFTERMATH, 0, AFTERMATH - 12, 4, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, g.clone().add(0, 0.8, 0), q(ctx, 8, 4, 2), 3.0, 0.6, 3.0, 0, t % 8 == 0 ? gold : pale, Quality.MINIMAL))
                .at(Stage.AFTERMATH, 12, (ctx, t) -> w(ctx).sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, g, 1.2f, 0.6f))
                .build();
    }

    // ------------------------------------------------------------------ the flight plan

    private static Plan plan(TechniqueCast cast, int stage) {
        Location g = Vfx.ground(cast.target());
        Vector3d f = new Vector3d(cast.facing().getX(), 0, cast.facing().getZ());
        Vector3d r = new Vector3d(-f.z, 0, f.x);
        Vector3d o = new Vector3d(g.getX(), g.getY(), g.getZ());
        double h = 20 + stage;
        // the gate hangs over the far side of the strike point, as the caster sees it
        Vector3d gate = new Vector3d(o).fma(5, f).add(0, h, 0);
        Vector3d axis = new Vector3d(o).fma(1.5, f);
        // out of the gate, once around the strike point on a widening, sinking coil, up over the target, straight down
        Path3.Builder b = Path3.through(gate.x, gate.y, gate.z).then(new Vector3d(gate).fma(-0.6, f).add(0, -4, 0));
        double[] radius = {4.5, 6.5, 7.6, 7.8, 7.8, 7.4, 6.4};
        double[] height = {h - 7.5, h - 9.5, h - 11, h - 12.2, h - 13, h - 13.2, h - 12.4};
        double turn = Math.toRadians(58);
        double ang = 0;
        for (int i = 0; i < radius.length; i++) {
            ang = i * turn;
            b.then(new Vector3d(axis).fma(Math.cos(ang) * radius[i], f).fma(Math.sin(ang) * radius[i], r).add(0, height[i], 0));
        }
        ang += turn * 0.9;
        Vector3d apex = new Vector3d(o).fma(Math.cos(ang) * 2.6, f).fma(Math.sin(ang) * 2.6, r).add(0, h - 5.5, 0);
        b.then(new Vector3d(axis).fma(Math.cos(ang - turn * 0.35) * 5.0, f).fma(Math.sin(ang - turn * 0.35) * 5.0, r).add(0, h - 8.6, 0));
        b.then(apex);
        b.then(new Vector3d(o).fma(-Math.cos(ang) * 0.5, f).fma(-Math.sin(ang) * 0.5, r).add(0, h - 9.5, 0));
        b.then(new Vector3d(o).add(0, 5, 0));
        b.then(o);
        Path3 path = b.build();
        Frames frames = Frames.along(path, new Vector3d(f).negate(), 0.35, 40);
        Location gateLoc = new Location(g.getWorld(), gate.x, gate.y, gate.z);
        return new Plan(g, gateLoc, path, frames, path.nearest(apex), 1.22f + 0.07f * stage, stage, cast.target().getBlockX() * 31L + cast.target().getBlockZ() * 17L + stage);
    }

    private static Serpent dragon(WorldFx fx, Plan plan) {
        Rig rig = Rigs.get("dragon");
        Serpent.Layout layout = new Serpent.Layout()
                .head("head", 1.25f, 2.25)
                .segments(18 + plan.stage, 0.75, i -> i % 2 == 1 ? "seg_b" : i < 5 ? "seg_n" : "seg_a")
                .girth(t -> t < 0.62 ? 0.82 + 0.26 * Math.sin(Math.PI / 2 * Math.min(1, t * 1.6)) : 0.30 + 0.78 * Math.pow(1 - (t - 0.62) / 0.38, 0.9))
                .legs("seg_a", 4, 12)
                .tail("tail", 0.62f);
        // a throwaway instance to measure the body, then the real travel curve
        double reach = 2.25 * 1.25 * plan.scale;
        double end = plan.path.length();
        double body = 0.25 * plan.scale;
        for (int i = 0; i < 18 + plan.stage; i++) {
            double t = i / (double) (17 + plan.stage);
            body += 0.75 * plan.scale * (t < 0.62 ? 0.82 + 0.26 * Math.sin(Math.PI / 2 * Math.min(1, t * 1.6)) : 0.30 + 0.78 * Math.pow(1 - (t - 0.62) / 0.38, 0.9));
        }
        body += 4;
        double diveSpeed = 3 * (end - reach - plan.apex - 1.0) / (LAND - 64.0);   // the speed an IN_CUBIC dive ends with
        int pour = (int) Math.ceil((body + reach) / Math.max(1.2, diveSpeed));
        Curve travel = Curve.from(-reach - 0.4)
                .to(12, 4.0, Ease.OUT_CUBIC)                       // pushes its head out of the gate
                .to(55, plan.apex - 3.5, Ease.IN_OUT_SINE)          // the coil
                .to(64, plan.apex + 1.0, Ease.OUT_QUAD)             // rears over the target, almost still
                .to(LAND, end - reach, Ease.IN_CUBIC)               // the dive
                .to(LAND + pour, end + body, Ease.LINEAR)           // the body pours in after the head
                .build();
        Curve roar1 = Curve.from(0).to(3, 0).to(6, 1, Ease.OUT_QUAD).to(30, 1).to(36, 0, Ease.IN_OUT_SINE).build();
        Curve roar2 = Curve.from(0).to(53, 0).to(56, 1, Ease.OUT_QUAD).to(64, 1).to(68, 0, Ease.IN_OUT_SINE).build();
        Curve diveJaw = Curve.from(0).to(64, 0).to(72, 30, Ease.OUT_BACK).to(LAND - 3, 34).to(LAND, 2, Ease.IN_CUBIC).build();
        Curve sweep = Curve.from(0).to(60, 0).to(72, 1, Ease.IN_OUT_SINE).build();
        Curve rear = Curve.from(0).to(50, 0).to(58, 1, Ease.OUT_BACK).to(66, 1).to(74, 0, Ease.IN_QUAD).build();
        Location g = plan.ground;
        Random rnd = new Random(plan.seed + 11);
        Particle.DustOptions pale = dust(0xA8F4D2, 1.3f);
        return new Serpent(fx, rig, layout, g, plan.path, plan.frames, travel, plan.scale, STEP)
                .wave(Curve.from(0.2).to(14, 0.75, Ease.OUT_QUAD).to(58, 0.75).to(66, 0.5).to(LAND, 0.28, Ease.IN_QUAD).build(), 8.5, 0.34)
                .bank(Curve.constant(3.2))
                .headPose((pose, age) -> {
                    pose.clip("idle", age, 1f);
                    float r1 = roar1.f(age), r2 = roar2.f(age);
                    if (r1 > 0) pose.clip("roar", Math.min(22, Math.max(0, age - 3) * 0.9f + 4), r1);
                    if (r2 > 0) pose.clip("roar", Math.min(22, Math.max(0, age - 53) * 1.4f + 4), r2);
                    pose.turn("jaw", diveJaw.f(age), 0, 0);
                    float sw = sweep.f(age), flutter = (float) Math.sin(age * 0.33);
                    pose.turn("whisker_l", 0, 34 + 26 * sw + 9 * flutter, 6 * flutter);
                    pose.turn("whisker_l2", 0, 20 + 14 * sw + 14 * (float) Math.sin(age * 0.33 - 1.1), 0);
                    pose.turn("whisker_r", 0, -(34 + 26 * sw + 9 * flutter), -6 * flutter);
                    pose.turn("whisker_r2", 0, -(20 + 14 * sw + 14 * (float) Math.sin(age * 0.33 - 1.1)), 0);
                })
                .legPose((pose, pair, side, age) -> {
                    String leg = side > 0 ? "leg_l" : "leg_r", foot = side > 0 ? "foot_l" : "foot_r";
                    float paddle = (float) Math.sin(age * 0.21 + pair * 2.4 + (side > 0 ? 0 : 0.8));
                    float up = rear.f(age), dive = sweep.f(age);
                    // tucked back in flight, reaching forward with open claws as it rears, flat along the body in the dive
                    pose.turn(leg, 46 + 9 * paddle - 62 * up + 22 * dive, 0, side * (8 + 22 * up));
                    pose.turn(foot, 28 + 12 * paddle - 40 * up + 18 * dive, 0, 0);
                })
                .onEmerge((part, at) -> {
                    // each part breaks the surface of the gate
                    fx.particle(Particle.DUST, g.clone().add(at.x, at.y - 0.8, at.z), 6, 0.9, 0.2, 0.9, 0, pale, Quality.REDUCED);
                })
                .onSink((part, at) -> {
                    if (part == 0) return;                             // the head's hit is the IMPACT stage itself
                    Location l = g.clone().add(at.x, at.y + 0.3, at.z);
                    fx.particle(Particle.DUST, l, 10, 1.1, 0.5, 1.1, 0, pale, Quality.MINIMAL);
                    fx.particle(Particle.CLOUD, l, 4, 1.0, 0.2, 1.0, 0.05, null, Quality.REDUCED);
                    if (part % 3 == 1) {
                        Vfx.shockwave(fx, SOFT, g.clone().add(0, 0.08 + 0.01 * (part % 5), 0), Quality.REDUCED, 2, 8.5f + rnd.nextFloat() * 3, 8);
                        fx.sound(Sound.ENTITY_GENERIC_EXPLODE, g, 0.35f, 1.1f + rnd.nextFloat() * 0.3f);
                    }
                });
    }

    // ------------------------------------------------------------------ the hit

    private static void impact(FxContext ctx, Plan plan, Particle.DustOptions jade, Particle.DustOptions gold) {
        WorldFx fx = w(ctx);
        Location g = plan.ground;
        Random rnd = new Random(plan.seed + 5);
        // sound: a low blast, a crack of thunder on top, the roar cut short
        fx.sound(Sound.ENTITY_GENERIC_EXPLODE, g, 2.0f, 0.55f);
        fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, g, 1.6f, 0.5f);
        fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, g, 1.2f, 0.9f);
        fx.sound(Sound.ITEM_TOTEM_USE, g, 0.45f, 1.3f);
        // light: the flash lasts two ticks and nothing else is this bright
        Vfx.flash(fx, FLASH, g.clone().add(0, 1.6, 0), Quality.MINIMAL, 11, 5);
        fx.flash(g.clone().add(0, 1.0, 0), Color.fromRGB(0xD8FFF0));
        Vfx.pillar(fx, PILLAR, g, Quality.MINIMAL, 3.4f, (float) (plan.gate.getY() - g.getY()) + 2, 18);
        // the release: a white front, shards flying, lines of energy tearing along the ground
        Vfx.shockwave(fx, SHOCK_W, g.clone().add(0, 0.14, 0), Quality.MINIMAL, 2.5f, 24, 10);
        Curve burst = Curve.from(3).to(8, 15, Ease.OUT_EXPO).build();
        Actor b = fx.sprite(BURST, g.clone().add(0, 0.5, 0), Quality.REDUCED, Display.Billboard.FIXED, 8, 1, (age, m) -> {
            float s = burst.f(age);
            m.scale(s, 1, s);
        });
        Vfx.dissolve(b, BURST, 8, 4);
        Vfx.streaks(fx, STREAK, g.clone().add(0, 0.07, 0), Quality.REDUCED, q(ctx, 11, 6, 0), 1.5f, 10.5f, 6, 11, rnd);
        // the ground: cracks that stay, rubble thrown up (display blocks only: the world is not touched)
        int crackLife = IMPACT + AFTERMATH - 6;
        Vfx.disc(fx, CRACK, g.clone().add(0, 0.03, 0), Quality.MINIMAL, crackLife,
                Curve.from(2).to(3, 12.5, Ease.OUT_EXPO).build(), 0, rnd.nextFloat() * 360);
        List<BlockData> palette = Vfx.debrisPalette(g.clone().add(0, -0.5, 0), 2);
        Vfx.debris(fx, g.clone().add(0, 0.2, 0), Quality.MINIMAL, palette, q(ctx, 26, 13, 5), 2.2f, 0.40f, 34, rnd);
        fx.particle(Particle.BLOCK, g.clone().add(0, 0.3, 0), q(ctx, 90, 40, 14), 2.2, 0.3, 2.2, 0.3, palette.get(0), Quality.MINIMAL);
        fx.particle(Particle.END_ROD, g.clone().add(0, 0.6, 0), q(ctx, 46, 22, 8), 0.4, 0.4, 0.4, 0.42, null, Quality.MINIMAL);
        fx.particle(Particle.DUST, g.clone().add(0, 1.2, 0), q(ctx, 60, 30, 10), 2.6, 1.2, 2.6, 0, jade, Quality.MINIMAL);
        fx.particle(Particle.DUST, g.clone().add(0, 0.8, 0), q(ctx, 24, 12, 0), 2.0, 0.8, 2.0, 0, gold, Quality.REDUCED);
        // puffs of dust thrown off the hit
        int puffs = q(ctx, 7, 4, 0);
        for (int i = 0; i < puffs; i++) {
            float ang = (float) (Math.PI * 2 * (i + rnd.nextFloat() * 0.6f) / puffs), far = 4 + rnd.nextFloat() * 4, size = 2.2f + rnd.nextFloat() * 1.8f;
            int life = 18 + rnd.nextInt(8);
            Curve d = Curve.from(1).to(life, far, Ease.OUT_CUBIC).build(), s = Curve.from(0.6).to(5, size, Ease.OUT_QUAD).to(life, size * 0.7).build();
            Actor a = fx.sprite(PUFF, g, Quality.REDUCED, Display.Billboard.CENTER, life, 2, (age, m) ->
                    m.translate((float) Math.cos(ang) * d.f(age), 0.8f + 0.06f * age, (float) Math.sin(ang) * d.f(age)).scale(s.f(age)));
            Vfx.dissolve(a, PUFF, life, 9);
        }
    }
}
