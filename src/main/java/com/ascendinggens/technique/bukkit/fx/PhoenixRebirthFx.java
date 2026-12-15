package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxContext;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.bukkit.Actor;
import com.ascendinggens.fx.bukkit.Puppet;
import com.ascendinggens.fx.bukkit.Vfx;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.fx.rig.Rigs;
import com.ascendinggens.technique.bukkit.TechniqueCast;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Phoenix Rebirth: a farming effect that has just ended is born again, and so is the bird.
 *
 * <ol>
 *   <li><b>ANTICIPATION (20)</b> ashes: smoke lifts off a seal on the field, embers are drawn in across the ground
 *   to a core of light that swells and throbs.</li>
 *   <li><b>MANIFESTATION (38)</b> the core erupts in a column of fire and the phoenix climbs out of it, wings folded,
 *   turning once as it rises. It hangs, draws its wings in tighter, then throws them open with a cry: a ring of fire
 *   rolls out at its height and loose feathers scatter.</li>
 *   <li><b>IMPACT (16)</b> the blessing: one great downstroke drives a wave of golden fire across the field, flames
 *   spring up along it, the seal turns gold. This is the effect being reborn.</li>
 *   <li><b>AFTERMATH (28)</b> the phoenix beats upwards faster and faster, trailing fire, and dissolves into embers
 *   high above; its feathers drift down and go out.</li>
 * </ol>
 *
 * Presentation only: the cast is immutable and nothing here changes the world or pays anything.
 */
public final class PhoenixRebirthFx {
    private PhoenixRebirthFx() {}

    static final int ANTICIPATION = 20, MANIFESTATION = 38, IMPACT = 16, AFTERMATH = 28;
    /** Puppet ages: the wings open, the downstroke starts. */
    private static final int SPREAD = 22, STROKE = MANIFESTATION;

    private static final String SEAL = "vfx.circle.seal_fire", SEAL_GOLD = "vfx.circle.seal_gold", SHOCK = "vfx.ring.shock_fire",
            SHOCK_GOLD = "vfx.ring.shock_gold", STAR = "vfx.flash.star_gold", BURST = "vfx.flash.burst_fire", ORB = "vfx.mote.orb_fire",
            ORB_GOLD = "vfx.mote.orb_gold", FLAME = "vfx.flame.spirit_fire", FLAME_GOLD = "vfx.flame.spirit_gold", PILLAR = "vfx.beam.pillar_fire",
            PILLAR_GOLD = "vfx.beam.pillar_gold", STREAK = "vfx.streak.ground_fire", SMOKE = "vfx.cloud.puff_smoke", FEATHER = "vfx.mote.feather_fire",
            FEATHER_GOLD = "vfx.mote.feather_gold";

    public static Choreography create(TechniqueCast cast) {
        int stage = Math.max(0, Math.min(3, cast.stage()));
        Location g = Vfx.ground(cast.target());
        long seed = cast.target().getBlockX() * 41L + cast.target().getBlockZ() * 13L + stage;
        float size = 3.0f + 0.25f * stage;
        // the bird faces the caster
        float yaw = (float) Math.atan2(-cast.facing().getX(), -cast.facing().getZ());
        int life = MANIFESTATION + IMPACT + AFTERMATH - 2;
        float hover = 7.6f + 0.4f * stage;
        Curve height = Curve.from(0.4).to(18, hover, Ease.OUT_CUBIC).to(SPREAD - 2, hover - 0.25, Ease.IN_OUT_SINE)
                .to(SPREAD + 4, hover + 0.5, Ease.OUT_BACK).to(STROKE, hover + 0.3)
                .to(STROKE + 6, hover + 1.3, Ease.OUT_QUAD)                // the downstroke lifts it
                .to(STROKE + IMPACT, hover + 0.9)
                .to(life, hover + 15, Ease.IN_CUBIC).build();
        Particle.DustOptions ember = dust(0xFF8A2A, 1.3f), gold = dust(0xFFD95E, 1.1f);

        return Choreography.builder("phoenix_rebirth")
                .stage(Stage.ANTICIPATION, ANTICIPATION)
                .stage(Stage.MANIFESTATION, MANIFESTATION)
                .stage(Stage.IMPACT, IMPACT)
                .stage(Stage.AFTERMATH, AFTERMATH)

                // ---------------------------------------------------------------- 1. ashes
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed);
                    fx.sound(Sound.BLOCK_FIRE_EXTINGUISH, g, 0.6f, 0.6f);
                    fx.sound(Sound.BLOCK_FIRE_AMBIENT, g, 1.4f, 0.8f);
                    int sealLife = ANTICIPATION + MANIFESTATION + 4;
                    Vfx.disc(fx, SEAL, g.clone().add(0, 0.04, 0), Quality.MINIMAL, sealLife,
                            Curve.from(0.4).to(10, 6, Ease.OUT_BACK).build(), 1.8f, 0);
                    for (int i = 0; i < q(ctx, 4, 2, 0); i++) {
                        float x = (rnd.nextFloat() - 0.5f) * 3, z = (rnd.nextFloat() - 0.5f) * 3, s = 1.4f + rnd.nextFloat();
                        int own = 22 + rnd.nextInt(10), delay = i * 4;
                        Curve sz = Curve.from(0.001).to(delay, 0.001).to(delay + 6, s, Ease.OUT_QUAD).to(own, s * 1.3).build();
                        Actor a = fx.sprite(SMOKE, g, Quality.REDUCED, Display.Billboard.CENTER, own, 2, (age, m) ->
                                m.translate(x, 0.5f + Math.max(0, age - delay) * 0.09f, z).scale(sz.f(age)));
                        Vfx.dissolve(a, SMOKE, own, 9);
                    }
                    Vfx.risingMotes(fx, ORB, g.clone().add(0, 0.25, 0), Quality.REDUCED, q(ctx, 14, 7, 0), 5.0f, 0.5f, ANTICIPATION + 2, 12, rnd);
                })
                .at(Stage.ANTICIPATION, 5, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    // the core: it swells in three throbs, each bigger
                    int own = ANTICIPATION - 5 + 3;
                    Curve c = Curve.from(0.2).to(4, 1.3, Ease.OUT_QUAD).to(6, 0.9).to(10, 1.9, Ease.OUT_QUAD).to(12, 1.4)
                            .to(15, 2.8, Ease.OUT_QUAD).to(own, 0.6, Ease.IN_QUAD).build();
                    Vfx.billboard(fx, ORB_GOLD, g.clone().add(0, 0.8, 0), Quality.MINIMAL, own, c);
                    fx.sound(Sound.ENTITY_BLAZE_AMBIENT, g, 0.6f, 0.6f);
                })
                .during(Stage.ANTICIPATION, 5, ANTICIPATION - 1, 5, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).sound(Sound.BLOCK_NOTE_BLOCK_BASEDRUM, g, 0.9f, 0.6f + t * 0.02f))
                .during(Stage.ANTICIPATION, 2, ANTICIPATION - 1, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.particle(Particle.FLAME, g.clone().add(0, 0.4, 0), q(ctx, 4, 2, 1), 1.6, 0.1, 1.6, 0.01, null, Quality.MINIMAL);
                    fx.particle(Particle.SMOKE, g.clone().add(0, 0.6, 0), q(ctx, 3, 1, 0), 1.0, 0.3, 1.0, 0.02, null, Quality.REDUCED);
                })

                // ---------------------------------------------------------------- 2. it rises and spreads its wings
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.put("bird", fx.add(phoenix(fx, g, yaw, size, life, height)));
                    fx.sound(Sound.ENTITY_BLAZE_SHOOT, g, 1.3f, 0.7f);
                    fx.sound(Sound.ITEM_FIRECHARGE_USE, g, 1.1f, 0.8f);
                    fx.sound(Sound.ENTITY_GENERIC_EXPLODE, g, 0.6f, 1.5f);
                    Vfx.pillar(fx, PILLAR, g, Quality.MINIMAL, 3.4f, hover + 5, 16);
                    Vfx.shockwave(fx, SHOCK, g.clone().add(0, -0.35, 0), Quality.MINIMAL, 1.2f, 13, 10);
                    Vfx.flash(fx, STAR, g.clone().add(0, 1.2, 0), Quality.MINIMAL, 6, 5);
                    ringOfFire(fx, cast.caster(), g, FLAME, q(ctx, 9, 5, 0), 1.2f, 3.6f, 18, new Random(seed + 1));
                    fx.particle(Particle.FLAME, g.clone().add(0, 0.6, 0), q(ctx, 50, 24, 8), 0.4, 0.5, 0.4, 0.16, null, Quality.MINIMAL);
                    fx.particle(Particle.LAVA, g.clone().add(0, 0.5, 0), q(ctx, 12, 6, 0), 0.6, 0.2, 0.6, 0, null, Quality.REDUCED);
                })
                // fire falls from it as it climbs
                .during(Stage.MANIFESTATION, 2, MANIFESTATION - 1, 3, Quality.REDUCED, (ctx, t) -> wake(ctx, g, height.f(2 + t), size, ember))
                .at(Stage.MANIFESTATION, 10, (ctx, t) -> w(ctx).sound(Sound.ENTITY_PHANTOM_FLAP, g, 1.2f, 0.6f))
                .at(Stage.MANIFESTATION, SPREAD - 5, (ctx, t) -> w(ctx).sound(Sound.ENTITY_PHANTOM_FLAP, g, 1.0f, 0.5f))
                .at(Stage.MANIFESTATION, SPREAD, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed + 2);
                    Location at = g.clone().add(0, height.f(SPREAD + 2), 0);
                    fx.sound(Sound.ENTITY_ENDER_DRAGON_FLAP, at, 1.5f, 0.8f);
                    fx.sound(Sound.ENTITY_BLAZE_SHOOT, at, 1.0f, 1.4f);
                    fx.sound(Sound.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, at, 1.6f, 0.5f);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, at, 0.8f, 1.5f);
                    Vfx.shockwave(fx, SHOCK, at, Quality.MINIMAL, 3f, 21, 11, true);
                    Vfx.flash(fx, STAR, at.clone().add(0, 0.5, 0), Quality.REDUCED, 8, 5);
                    feathers(fx, at, q(ctx, 18, 9, 0), size, rnd);
                    fx.particle(Particle.FLAME, at, q(ctx, 40, 20, 6), 1.5, 0.8, 1.5, 0.12, null, Quality.MINIMAL);
                })
                // flames streaming off the wing tips while it hangs there
                .during(Stage.MANIFESTATION, SPREAD + 2, MANIFESTATION - 1, 3, Quality.FULL, (ctx, t) -> tips(ctx, g))

                // ---------------------------------------------------------------- 3. the blessing
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_ENDER_DRAGON_FLAP, g, 1.8f, 0.6f);
                    fx.sound(Sound.ITEM_FIRECHARGE_USE, g, 0.8f, 0.6f);
                })
                .at(Stage.IMPACT, 3, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed + 3);
                    fx.sound(Sound.ITEM_TOTEM_USE, g, 0.7f, 1.2f);
                    fx.sound(Sound.BLOCK_BEACON_ACTIVATE, g, 0.9f, 1.4f);
                    fx.sound(Sound.ENTITY_GENERIC_EXPLODE, g, 0.8f, 1.2f);
                    Vfx.flash(fx, STAR, g.clone().add(0, 1.2, 0), Quality.MINIMAL, 7, 5);
                    fx.flash(g.clone().add(0, 1.0, 0), Color.fromRGB(0xFFE9A8));
                    Vfx.shockwave(fx, SHOCK_GOLD, g.clone().add(0, -0.35, 0), Quality.MINIMAL, 1.5f, 23, 12);
                    Vfx.pillar(fx, PILLAR_GOLD, g, Quality.REDUCED, 1.3f, height.f(STROKE + 3) - 1, 10);
                    Vfx.disc(fx, SEAL_GOLD, g.clone().add(0, 0.05, 0), Quality.MINIMAL, IMPACT + 12,
                            Curve.from(3).to(6, 6.5, Ease.OUT_EXPO).build(), -2.2f, 0);
                    Curve burst = Curve.from(2.5).to(8, 16, Ease.OUT_EXPO).build();
                    Actor b = fx.sprite(BURST, g.clone().add(0, -0.3, 0), Quality.REDUCED, Display.Billboard.FIXED, 8, 1, (age, m) -> {
                        float s = burst.f(age);
                        m.scale(s, 1, s);
                    });
                    Vfx.dissolve(b, BURST, 8, 4);
                    Vfx.streaks(fx, STREAK, g.clone().add(0, -0.4, 0), Quality.REDUCED, q(ctx, 11, 6, 0), 1.2f, 11.5f, 5, 11, rnd);
                    ringOfFire(fx, cast.caster(), g, FLAME_GOLD, q(ctx, 14, 8, 0), 2.5f, 9.5f, 24, rnd);
                    fx.particle(Particle.TOTEM_OF_UNDYING, g.clone().add(0, 1.0, 0), q(ctx, 50, 24, 8), 0.5, 0.5, 0.5, 0.55, null, Quality.MINIMAL);
                    fx.particle(Particle.DUST, g.clone().add(0, 0.8, 0), q(ctx, 40, 20, 8), 3.2, 0.5, 3.2, 0, gold, Quality.MINIMAL);
                    fx.particle(Particle.HAPPY_VILLAGER, g.clone().add(0, 0.6, 0), q(ctx, 24, 12, 0), 3.5, 0.3, 3.5, 0, null, Quality.REDUCED);
                })
                .at(Stage.IMPACT, 5, (ctx, t) -> Vfx.shockwave(w(ctx), SHOCK, g.clone().add(0, -0.38, 0), Quality.REDUCED, 1.2f, 16, 13))
                .during(Stage.IMPACT, 0, IMPACT - 1, 3, Quality.FULL, (ctx, t) -> tips(ctx, g))

                // ---------------------------------------------------------------- 4. it leaves
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_PHANTOM_FLAP, g, 1.4f, 0.8f);
                    fx.sound(Sound.ITEM_FIRECHARGE_USE, g, 0.9f, 1.2f);
                    Vfx.embers(fx, ORB, g.clone().add(0, 0.3, 0), Quality.REDUCED, q(ctx, 12, 6, 0), 5.5f, 6, AFTERMATH - 3, new Random(seed + 4));
                })
                .during(Stage.AFTERMATH, 0, AFTERMATH - 8, 2, Quality.REDUCED, (ctx, t) ->
                        wake(ctx, g, height.f(STROKE + IMPACT + t), size, ember))
                .during(Stage.AFTERMATH, 0, AFTERMATH - 10, 5, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).sound(Sound.ENTITY_PHANTOM_FLAP, g.clone().add(0, height.f(STROKE + IMPACT + t), 0), 1.0f, 0.9f + t * 0.03f))
                .at(Stage.AFTERMATH, AFTERMATH - 10, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Location top = g.clone().add(0, height.f(life - 8), 0);
                    Vfx.flash(fx, STAR, top, Quality.REDUCED, 6, 6);
                    fx.particle(Particle.FLAME, top, q(ctx, 40, 20, 6), 1.2, 1.2, 1.2, 0.1, null, Quality.MINIMAL);
                    fx.particle(Particle.DUST, top, q(ctx, 30, 14, 4), 1.8, 1.6, 1.8, 0, gold, Quality.MINIMAL);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, g, 1.2f, 0.8f);
                    fx.sound(Sound.BLOCK_FIRE_EXTINGUISH, top, 0.4f, 1.4f);
                })
                .build();
    }

    // ------------------------------------------------------------------ the bird

    private static Puppet phoenix(WorldFx fx, Location g, float yaw, float size, int life, Curve height) {
        Curve grow = Curve.from(0.08).to(12, size, Ease.OUT_BACK).to(life - 12, size).to(life, size * 0.55, Ease.IN_QUAD).build();
        // it turns once on the way up and ends facing the caster
        Curve turn = Curve.from(-6.2832).to(18, 0, Ease.OUT_CUBIC).build();
        // 0 = wings folded down along the body, 1 = thrown open; it draws them in tighter just before
        Curve open = Curve.from(0).to(SPREAD - 5, 0).to(SPREAD - 1, -0.18, Ease.IN_OUT_SINE).to(SPREAD + 5, 1, Ease.OUT_BACK).build();
        // the downstroke: up, hard down, back
        Curve stroke = Curve.from(0).to(STROKE - 4, 0).to(STROKE, 30, Ease.IN_OUT_SINE).to(STROKE + 5, -58, Ease.OUT_EXPO)
                .to(STROKE + IMPACT, 0, Ease.IN_OUT_SINE).build();
        Curve cry = Curve.from(0).to(SPREAD - 1, 0).to(SPREAD + 2, 1, Ease.OUT_QUAD).to(SPREAD + 10, 1).to(SPREAD + 14, 0)
                .to(STROKE + 1, 0).to(STROKE + 4, 1, Ease.OUT_QUAD).to(STROKE + 10, 0).build();
        // it beats faster and faster as it leaves
        Curve beat = Curve.from(0).to(STROKE + IMPACT, (STROKE + IMPACT - SPREAD) * 0.30).to(life, (STROKE + IMPACT - SPREAD) * 0.30 + 16, Ease.IN_QUAD).build();
        int leaving = STROKE + IMPACT;
        return new Puppet(fx, Rigs.get("phoenix"), "body", g, life, 2, (age, pose, place) -> {
            float o = open.f(age), ph = beat.f(age), fold = 1 - o;
            float away = age <= leaving ? 0 : Math.min(1, (age - leaving) / 6f);
            float flap = o * (float) Math.sin(ph) * (14 + 14 * away), flap2 = o * (float) Math.sin(ph - 0.9) * (12 + 8 * away);
            float s = stroke.f(age);
            // Feather planes are lit by their bone's up axis (Rig.Bone#lit): they stay bright while the wing is within
            // ~50 degrees of level. So the wings fold by sweeping back, as a bird's do, not by hanging down, and the
            // beat is held inside that range.
            float w1 = clamp(-30 * fold + 16 * o + flap + s, -46, 46);
            float w2 = clamp(w1 - 8 * fold + 10 * o + flap2 + s * 0.4f, -54, 54) - w1;
            float sweep1 = 66 * fold - 12 * o, sweep2 = 58 * fold - 10 * o;
            pose.turn("wing_l1", 0, sweep1, w1).turn("wing_l2", 0, sweep2, w2);
            pose.turn("wing_r1", 0, -sweep1, -w1).turn("wing_r2", 0, -sweep2, -w2);
            // the tail closes like a fan when the wings are folded, sways behind every beat, streams back as it climbs
            float shut = 1 - Math.max(0, Math.min(1, o)), sway = (float) Math.sin(age * 0.19f), sway2 = (float) Math.sin(age * 0.19f - 0.8f);
            float back = -8 - 26 * away - 0.25f * s;
            pose.turn("tail_c", back, 0, 5 * sway);
            float fan = 1 - shut;
            pose.turn("tail_l", back * 0.9f, 0, 5 + 17 * fan + 6 * sway2).turn("tail_r", back * 0.9f, 0, -5 - 17 * fan + 6 * sway2);
            pose.turn("tail_l2", back * 0.8f, 0, 9 + 36 * fan + 8 * sway).turn("tail_r2", back * 0.8f, 0, -9 - 36 * fan + 8 * sway);
            float c = cry.f(age);
            pose.turn("neck", -8 * c + 6 * (float) Math.sin(age * 0.11f), 14 * (float) Math.sin(age * 0.07f), 0);
            pose.turn("head", 12 - 12 * c, 34 * (float) Math.sin(age * 0.09f + 0.6f), 0).scale("head", 1.4f);
            pose.turn("beak_low", 30 * c, 0, 0);
            place.translate(0, height.f(age), 0).rotateY(yaw + turn.f(age)).rotateX(-0.20f * o + 0.012f * s).scale(grow.f(age));
        }).dissolve(12);
    }

    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }

    // ------------------------------------------------------------------ beats

    /** Fire dropping from under the bird. */
    private static void wake(FxContext ctx, Location g, float y, float size, Particle.DustOptions ember) {
        WorldFx fx = w(ctx);
        Curve c = Curve.from(size * 0.9).to(12, 0.1, Ease.IN_QUAD).build();
        float base = y - 1.3f * size;
        fx.sprite(FLAME, g, Quality.REDUCED, Display.Billboard.FIXED, 12, 3, (age, m) -> m.translate(0, base - 0.08f * age, 0).scale(c.f(age)));
        fx.particle(Particle.FLAME, g.clone().add(0, base, 0), q(ctx, 4, 2, 0), 0.4, 0.5, 0.4, 0.02, null, Quality.REDUCED);
        fx.particle(Particle.DUST, g.clone().add(0, base - 0.5, 0), q(ctx, 3, 1, 0), 0.6, 0.8, 0.6, 0, ember, Quality.FULL);
    }

    /** A flame left at each wing tip. */
    private static void tips(FxContext ctx, Location g) {
        WorldFx fx = w(ctx);
        Puppet bird = fx.get("bird");
        if (bird == null || bird.done()) return;
        for (int side = -1; side <= 1; side += 2) {
            Matrix4f bone = bird.bone(side > 0 ? "wing_l2" : "wing_r2");
            if (bone == null) continue;
            Vector3f tip = bone.transformPosition(new Vector3f(side * 1.0f, -0.2f, 0));
            Curve c = Curve.from(1.9).to(9, 0.1, Ease.IN_QUAD).build();
            fx.sprite(FLAME, g, Quality.FULL, Display.Billboard.FIXED, 9, 3, (age, m) -> m.translate(tip.x, tip.y - 0.06f * age, tip.z).scale(c.f(age)));
        }
    }

    /** A ring of flames that springs up, spreads from {@code from} to {@code to} blocks and burns out. */
    private static void ringOfFire(WorldFx fx, org.bukkit.entity.Player caster, Location g, String asset, int count, float from, float to, int life, Random rnd) {
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * (i + rnd.nextFloat() * 0.5f) / count), size = 1.6f + rnd.nextFloat() * 1.4f;
            int own = life - rnd.nextInt(6);
            if (Vfx.crosses(caster, g, ang, from, to, 2.2f)) continue;      // the fire parts round the caster
            Curve r = Curve.from(from).to(own * 0.5, to * (0.8 + rnd.nextFloat() * 0.2), Ease.OUT_CUBIC).build();
            Curve s = Curve.from(0.2).to(4, size, Ease.OUT_BACK).to(own * 0.6, size).to(own, 0.05, Ease.IN_QUAD).build();
            fx.sprite(asset, g, Quality.REDUCED, Display.Billboard.FIXED, own, 3, (age, m) ->
                    m.translate((float) Math.cos(ang) * r.f(age), 0.05f, (float) Math.sin(ang) * r.f(age)).scale(s.f(age)).translate(0, 0.5f, 0));
        }
    }

    /** Loose feathers thrown out when the wings open: out fast, then drifting down, rocking. */
    private static void feathers(WorldFx fx, Location at, int count, float size, Random rnd) {
        for (int i = 0; i < count; i++) {
            float ang = (float) (Math.PI * 2 * (i + rnd.nextFloat()) / count), far = 5f + rnd.nextFloat() * 6.5f;
            float up = rnd.nextFloat() * 2.2f, sway = 0.4f + rnd.nextFloat() * 0.5f, ph = rnd.nextFloat() * 6f, sz = 1.0f + rnd.nextFloat() * 0.8f;
            int own = 34 + rnd.nextInt(14);
            Curve out = Curve.from(size).to(9, far, Ease.OUT_EXPO).build();
            String asset = rnd.nextInt(3) == 0 ? FEATHER_GOLD : FEATHER;
            Actor a = fx.sprite(asset, at, Quality.REDUCED, Display.Billboard.VERTICAL, own, 2, (age, m) -> {
                float d = out.f(age), fall = age < 8 ? up * age / 8f : up - 0.004f * (age - 8) * (age - 8) - 0.05f * (age - 8);
                m.translate((float) Math.cos(ang) * d + (float) Math.sin(ph + age * 0.21f) * sway * Math.min(1, age / 10f), fall,
                                (float) Math.sin(ang) * d + (float) Math.cos(ph + age * 0.17f) * sway * Math.min(1, age / 10f))
                        .rotateZ(0.7f * (float) Math.sin(ph + age * 0.21f)).scale(sz);
            });
            Vfx.dissolve(a, asset, own, 9);
        }
    }
}
