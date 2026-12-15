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

import java.util.Random;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * The hoe's techniques: growth, harvest and festival. The everyday ones are a second long; Golden Harvest and the
 * Harvest Festival are the field's set pieces.
 * <p>
 * A field is a block deep in leaves and the farmer looks across it, so everything here stands on the crop tops
 * ({@link Vfx#ground}) and what would lie flat leans towards the farmer ({@link Vfx#dish}). The crop tops are only half
 * a block below the farmer's eyes: flat waves of the everyday techniques stay within WAVE so they end before they
 * reach the farmer's feet and fill the view.
 */
public final class HoeFx {
    private HoeFx() {}

    private static final float TAU = 6.2832f;
    /** Widest flat wave (diameter in blocks) of an everyday technique. */
    private static final float WAVE = 4.6f;

    private static long seed(TechniqueCast cast) {
        Location t = cast.target();
        return t.getBlockX() * 37L + t.getBlockY() * 11L + t.getBlockZ() * 53L;
    }

    /** A sprout springing out of the ground at a point: overshoots, settles, sways, shrinks back. */
    private static void sprout(WorldFx fx, Location at, Quality tier, float size, int delay, int life, float phase) {
        final String SPROUT = "vfx.plant.sprout";
        Curve s = Curve.from(0.02).to(delay, 0.02).to(delay + 4, size, Ease.OUT_BACK).to(life - 4, size).to(life, 0.02, Ease.IN_QUAD).build();
        fx.sprite(SPROUT, at, tier, Display.Billboard.FIXED, life, 1, (age, m) -> {
            float sz = s.f(age);
            // squash and stretch as it springs: taller than wide on the way up
            float stretch = age > delay && age < delay + 4 ? 1.25f : 1;
            m.rotateY(phase).rotateZ(0.12f * (float) Math.sin(age * 0.5f + phase)).scale(sz / stretch, sz * stretch, sz / stretch).translate(0, 0.5f, 0);
        });
    }

    // ------------------------------------------------------------------------------------------------ Qi Seedling
    /** Qi Seedling (5-12 %): a sprout springs from the crop and lets two motes of qi go to the farmer. 13 ticks. */
    public static Choreography qiSeedling(TechniqueCast cast) {
        final String ORB = "vfx.mote.orb_leaf";
        Location g = Vfx.ground(cast.target()), to = cast.casterChest();
        Particle.DustOptions leaf = dust(0xBAF270, 0.7f);
        float ph = new Random(seed(cast)).nextFloat() * TAU;
        return Choreography.builder("token_seedling")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 13).stage(Stage.IMPACT, 1).stage(Stage.AFTERMATH, 2)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AZALEA_LEAVES_BREAK, g, 0.5f, 1.5f);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_FLUTE, g, 0.35f, 1.41f);
                    sprout(fx, g.clone().add(0, -0.15, 0), Quality.MINIMAL, 1.35f, 0, 13, ph);      // the sprout is the feedback: Minimal keeps it, without the motes
                    fx.particle(Particle.DUST, g.clone().add(0, 0.4, 0), q(ctx, 3, 2, 4), 0.2, 0.25, 0.2, 0, leaf, Quality.MINIMAL);
                })
                .at(Stage.MANIFESTATION, 4, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Location tip = g.clone().add(0, 1.1, 0);
                    for (int i = 0; i < q(ctx, 2, 1, 0); i++) Vfx.flyTo(fx, ORB, tip, to, Quality.REDUCED, 9, 0.5f, i == 0 ? 0.5f : -0.5f, 0.5f);
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, to, 0.35f, 1.4f);
                    ring(fx, to, 0.4, q(ctx, 6, 4, 4), 0, Particle.DUST, leaf);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Sweep
    /**
     * Sweep (2-4 %): one stroke of a scythe of leaf-light: the crescent swings through a third of a circle in front
     * of the farmer, fast then easing, and cut leaves fly off its edge. 10 ticks.
     */
    public static Choreography sweep(TechniqueCast cast) {
        final String SLASH = "vfx.flash.slash_leaf", LEAFLET = "vfx.mote.feather_leaf";
        Location g = Vfx.ground(cast.target()).add(0, 0.3, 0);
        float yaw = Vfx.yaw(cast.facing());
        Random rnd = new Random(seed(cast));
        return Choreography.builder("sweep")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 7).stage(Stage.IMPACT, 1).stage(Stage.AFTERMATH, 8)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_PLAYER_ATTACK_SWEEP, g, 0.7f, 1.3f);
                    fx.sound(Sound.BLOCK_GRASS_BREAK, g, 0.7f, 1.2f);
                    Curve swing = Curve.from(-1.15).to(7, 1.15, Ease.OUT_CUBIC).build();
                    Curve size = Curve.from(2.5).to(3, 5.6, Ease.OUT_QUAD).to(7, 6.2).build();
                    Actor a = fx.sprite(SLASH, g, Quality.MINIMAL, Display.Billboard.FIXED, 8, 1, (age, m) -> {
                        float s = size.f(age);
                        // pivots about the cut crop; leans back a little so the farmer sees its face
                        m.rotateY(yaw + swing.f(age)).rotateX(0.42f).translate(0, 0, -0.6f).scale(s, 1, s * 0.75f);
                    });
                    Vfx.dissolve(a, SLASH, 8, 4);
                    // cut leaves thrown off along the stroke
                    int n = q(ctx, 6, 3, 0);
                    for (int i = 0; i < n; i++) {
                        float ang = yaw + (-1.0f + 2.0f * i / Math.max(1, n - 1)), r = 2.2f + rnd.nextFloat();
                        Location from = g.clone().add(-Math.sin(ang) * r, 0, -Math.cos(ang) * r);
                        float vx = (float) -Math.sin(ang) * 0.12f, vz = (float) -Math.cos(ang) * 0.12f, up = 0.16f + rnd.nextFloat() * 0.1f, ph = rnd.nextFloat() * 6;
                        int delay = i;
                        fx.sprite(LEAFLET, from, Quality.REDUCED, Display.Billboard.CENTER, 14, 2, (age, m) -> {
                            float e = Math.max(0, age - delay);
                            m.translate(vx * e, up * e - 0.012f * e * e, vz * e).rotateZ(0.5f * (float) Math.sin(ph + e * 0.5f))
                                    .scale(age < delay ? 0.001f : 0.55f * (1 - e / 16f));
                        });
                    }
                    fx.particle(Particle.COMPOSTER, g, q(ctx, 6, 3, 4), 1.6, 0.2, 1.6, 0, null, Quality.MINIMAL);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Spirit Touch
    /**
     * Spirit Touch (every 25th harvest): the perfect one: a clean ring closes on the crop, a single star lights over
     * it and one petal drifts up. A clear high note. 16 ticks.
     */
    public static Choreography spiritTouch(TechniqueCast cast) {
        final String RING = "vfx.ring.soft_pink", STAR = "vfx.flash.star_pink", PETAL = "vfx.mote.feather_pink";
        Location g = Vfx.ground(cast.target()).add(0, 0.06, 0);
        float yaw = Vfx.yaw(cast.facing());
        Particle.DustOptions pink = dust(0xFFB6D8, 0.7f);
        return Choreography.builder("spirit_touch")
                .stage(Stage.ANTICIPATION, 4).stage(Stage.MANIFESTATION, 2).stage(Stage.IMPACT, 2).stage(Stage.AFTERMATH, 14)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    // the ring closes in: the touch finds its mark
                    Curve in = Curve.from(3.2).to(4, 1.3, Ease.OUT_CUBIC).to(9, 1.6).build();
                    Vfx.dish(fx, RING, g, Quality.MINIMAL, 9, 1, in, 0, 0, 50, yaw, 3);
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, g, 0.6f, 1.89f);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, g, 0.5f, 1.9f);
                    Vfx.flash(fx, STAR, g.clone().add(0, 0.6, 0), Quality.REDUCED, 1.8f, 5);
                    fx.particle(Particle.DUST, g.clone().add(0, 0.6, 0), q(ctx, 4, 2, 4), 0.25, 0.25, 0.25, 0, pink, Quality.MINIMAL);
                })
                .at(Stage.IMPACT, 0, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Curve up = Curve.from(0.6).to(14, 2.6, Ease.OUT_QUAD).build();
                    Actor p = fx.sprite(PETAL, g, Quality.REDUCED, Display.Billboard.CENTER, 14, 2, (age, m) ->
                            m.translate(0.35f * (float) Math.sin(age * 0.45f), up.f(age), 0.35f * (float) Math.cos(age * 0.38f))
                                    .rotateZ(0.5f * (float) Math.sin(age * 0.45f)).scale(0.7f));
                    Vfx.dissolve(p, PETAL, 14, 6);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Spirit Bond
    /**
     * Spirit Bond (0.25-0.5 %): two spirits, one of leaf and one of gold, rise from the crop winding round each other,
     * closer with every turn, and join; what they make flies to the farmer. 30 ticks.
     */
    public static Choreography spiritBond(TechniqueCast cast) {
        final String A = "vfx.mote.orb_leaf", B = "vfx.mote.orb_gold", STAR = "vfx.flash.star_gold", RING = "vfx.ring.soft_gold", SEAL = "vfx.circle.seal_leaf";
        Location g = Vfx.ground(cast.target()).add(0, 0.06, 0), to = cast.casterChest();
        int RISE = 18;
        float top = 2.6f;
        Location join = g.clone().add(0, top, 0);
        float yaw = Vfx.yaw(cast.facing());
        Particle.DustOptions leaf = dust(0xBAF270, 0.7f), gold = dust(0xFFD95E, 0.7f);
        return Choreography.builder("hoe_common_keys")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, RISE).stage(Stage.IMPACT, 3).stage(Stage.AFTERMATH, 10)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 0.6f, 0.94f);
                    Vfx.dish(fx, SEAL, g, Quality.REDUCED, RISE + 6, 2, Curve.from(0.3).to(5, 2.4, Ease.OUT_BACK).build(), 5f, 0, 28, yaw, 8);
                    for (int i = 0; i < 2; i++) {
                        float ph = i * 3.14159f;
                        fx.sprite(i == 0 ? A : B, g, Quality.MINIMAL, Display.Billboard.CENTER, RISE, 1, (age, m) -> {
                            float u = age / (float) RISE, ang = ph + u * TAU * 2.2f, r = 0.9f * (1 - u * u);
                            m.translate((float) Math.cos(ang) * r, top * (float) Ease.IN_OUT_SINE.at(u), (float) Math.sin(ang) * r).scale(0.6f);
                        });
                    }
                })
                .during(Stage.MANIFESTATION, 1, RISE - 1, 1, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    float u = t / (float) RISE, ang = u * TAU * 2.2f, r = 0.9f * (1 - u * u);
                    double y = top * Ease.IN_OUT_SINE.at(u);
                    fx.particle(Particle.DUST, g.clone().add(Math.cos(ang) * r, y, Math.sin(ang) * r), 1, 0, 0, 0, 0, leaf, Quality.MINIMAL);
                    fx.particle(Particle.DUST, g.clone().add(-Math.cos(ang) * r, y, -Math.sin(ang) * r), 1, 0, 0, 0, 0, gold, Quality.MINIMAL);
                    if (t % 5 == 1) fx.sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 0.5f, 0.94f + t * 0.05f);
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, join, 0.7f, 1.89f);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, join, 0.6f, 1.3f);
                    Vfx.flash(fx, STAR, join, Quality.REDUCED, 2.6f, 5);
                    Vfx.shockwave(fx, RING, join, Quality.MINIMAL, 0.4f, 3.6f, 8, true);
                    Vfx.flyTo(fx, B, join, to, Quality.MINIMAL, 11, 0.8f, 0.6f, 0.6f);
                })
                .at(Stage.AFTERMATH, 9, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_ITEM_PICKUP, to, 0.4f, 1.4f);
                    ring(fx, to, 0.45, q(ctx, 8, 5, 4), 0, Particle.DUST, gold);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Fertilizer
    /**
     * Fertilizer (0.3-0.6 %): the ground answers: sprouts spring up in three widening rings, one ring after another,
     * a green ripple running ahead of them. 26 ticks.
     */
    public static Choreography fertilizer(TechniqueCast cast) {
        final String RING = "vfx.ring.soft_leaf", SHOCK = "vfx.ring.shock_leaf";
        Location g = Vfx.ground(cast.target()).add(0, 0.12, 0);
        Random rnd = new Random(seed(cast));
        float[] radius = {1.3f, 2.6f, 3.9f};
        int[] count = {5, 8, 11};
        Particle.DustOptions leaf = dust(0x58BC3A, 0.9f);
        Choreography.Builder b = Choreography.builder("fertilizer")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 12).stage(Stage.IMPACT, 2).stage(Stage.AFTERMATH, 14);
        b.at(Stage.MANIFESTATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.ITEM_BONE_MEAL_USE, g, 0.9f, 0.9f);
            Vfx.shockwave(fx, SHOCK, g, Quality.MINIMAL, 0.6f, WAVE, 11);
            // the first shoot stands where the crop was cut, on every quality
            sprout(fx, g.clone().add(0, -0.25, 0), Quality.MINIMAL, 2.0f, 0, 24, rnd.nextFloat() * TAU);
            fx.particle(Particle.HAPPY_VILLAGER, g.clone().add(0, 0.6, 0), q(ctx, 8, 4, 6), 1.5, 0.4, 1.5, 0, null, Quality.MINIMAL);
        });
        for (int ring = 0; ring < 3; ring++) {
            int k = ring;
            b.at(Stage.MANIFESTATION, ring * 4, Quality.REDUCED, (ctx, t) -> {
                WorldFx fx = w(ctx);
                fx.sound(Sound.BLOCK_AZALEA_LEAVES_PLACE, g, 0.6f, 1.1f + 0.2f * k);
                fx.sound(Sound.BLOCK_NOTE_BLOCK_FLUTE, g, 0.35f, 0.94f + 0.25f * k);
                int n = count[k] * q(ctx, 2, 1, 0) / 2;
                float a0 = rnd.nextFloat() * TAU;
                for (int i = 0; i < n; i++) {
                    float ang = a0 + TAU * i / n;
                    if (Vfx.crosses(cast.caster(), g, ang, radius[k], radius[k], 2.3f)) continue;     // none in the farmer's face
                    Location at = g.clone().add(Math.cos(ang) * radius[k], 0, Math.sin(ang) * radius[k]);
                    sprout(fx, at.add(0, -0.25, 0), Quality.REDUCED, 1.15f + rnd.nextFloat() * 0.6f, rnd.nextInt(3), 18 + rnd.nextInt(4), rnd.nextFloat() * TAU);
                }
                fx.particle(Particle.DUST, g.clone().add(0, 0.3, 0), q(ctx, 6, 3, 0), radius[k] * 0.6, 0.2, radius[k] * 0.6, 0, leaf, Quality.REDUCED);
            });
        }
        return b.build();
    }

    // ------------------------------------------------------------------------------------------------ Verdant Pulse
    /**
     * Verdant Pulse (1-2 %): the field has a heartbeat: a leaf seal leaning over the crops beats three times, lub-dub:
     * the strong beats run out over the crop tops, the soft ones swell round the seal; motes lift off it on the last.
     * 24 ticks.
     */
    public static Choreography verdantPulse(TechniqueCast cast) {
        final String SEAL = "vfx.circle.seal_leaf", RING = "vfx.ring.soft_leaf", ORB = "vfx.mote.orb_leaf";
        Location g = Vfx.ground(cast.target()).add(0, 0.08, 0);
        float yaw = Vfx.yaw(cast.facing()), lean = 42;
        int[] beats = {2, 5, 11, 14, 20};
        Curve.Builder cb = Curve.from(0.3).to(2, 2.2, Ease.OUT_BACK);
        for (int beat : beats) cb = cb.to(beat, 2.2).to(beat + 1, 2.9, Ease.OUT_QUAD).to(beat + 3, 2.2, Ease.IN_OUT_SINE);
        Curve size = cb.build();
        Choreography.Builder b = Choreography.builder("credit_seed")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, 24).stage(Stage.IMPACT, 1).stage(Stage.AFTERMATH, 8);
        b.at(Stage.MANIFESTATION, 0, (ctx, t) ->
                Vfx.dish(w(ctx), SEAL, g, Quality.MINIMAL, 30, 1, size, 1.5f, 0, lean, yaw, 8));
        for (int i = 0; i < beats.length; i++) {
            int k = i;
            b.at(Stage.MANIFESTATION, beats[i], (ctx, t) -> {
                WorldFx fx = w(ctx);
                boolean lub = k % 2 == 0 || k == 4;
                fx.sound(Sound.BLOCK_NOTE_BLOCK_BASEDRUM, g, lub ? 0.9f : 0.6f, lub ? 0.7f : 0.9f);
                if (lub) Vfx.shockwave(fx, RING, g.clone().add(0, 0.1, 0), Quality.MINIMAL, 2.0f, WAVE, 8);
                else Vfx.dish(fx, RING, g, Quality.REDUCED, 7, 1, Curve.from(2.2).to(7, 3.8, Ease.OUT_CUBIC).build(), 0, 0, lean, yaw, 4);
            });
        }
        b.at(Stage.MANIFESTATION, 20, Quality.REDUCED, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, g, 0.5f, 1.41f);
            Vfx.embers(fx, ORB, g.clone().add(0, 0.7, 0), Quality.REDUCED, q(ctx, 7, 4, 0), 1.3f, 2.2f, 12, new Random(seed(cast)));
        });
        return b.build();
    }

    // ------------------------------------------------------------------------------------------------ Seed Pouch
    /**
     * Seed Pouch (1-2 %): a seed of light swells over the crop, trembles and splits: slivers of it shoot up and
     * outwards like seeds from a pod. 15 ticks.
     */
    public static Choreography seedPouch(TechniqueCast cast) {
        final String SEED = "vfx.mote.orb_leaf", SHARD = "vfx.mote.shard_leaf", STAR = "vfx.flash.star_leaf", RING = "vfx.ring.soft_leaf";
        Location g = Vfx.ground(cast.target());
        Location c = g.clone().add(0, 0.9, 0);
        Random rnd = new Random(seed(cast));
        return Choreography.builder("seed_pouch")
                .stage(Stage.ANTICIPATION, 6).stage(Stage.MANIFESTATION, 1).stage(Stage.IMPACT, 2).stage(Stage.AFTERMATH, 10)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, c, 0.7f, 0.8f);
                    Curve s = Curve.from(0.2).to(4, 1.2, Ease.OUT_BACK).to(6, 1.45, Ease.IN_QUAD).build();
                    fx.sprite(SEED, c, Quality.MINIMAL, Display.Billboard.CENTER, 6, 1, (age, m) ->
                            m.translate(age >= 3 ? 0.06f * (float) Math.sin(age * 4.4f) : 0, 0, 0).scale(s.f(age)));
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BAMBOO_BREAK, c, 0.8f, 1.5f);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, c, 0.5f, 1.59f);
                    Vfx.flash(fx, STAR, c, Quality.REDUCED, 1.8f, 3);
                    Vfx.shockwave(fx, RING, g.clone().add(0, 0.05, 0), Quality.REDUCED, 0.4f, 3.4f, 7);
                    int n = q(ctx, 6, 4, 2);
                    for (int i = 0; i < n; i++) {
                        float ang = TAU * i / n + rnd.nextFloat() * 0.5f, out = 0.10f + rnd.nextFloat() * 0.06f, up = 0.28f + rnd.nextFloat() * 0.1f;
                        float cos = (float) Math.cos(ang), sin = (float) Math.sin(ang);
                        Actor a = fx.sprite(SHARD, c, Quality.MINIMAL, Display.Billboard.FIXED, 12, 1, (age, m) ->
                                m.translate(cos * out * age, up * age - 0.018f * age * age, sin * out * age).rotateY(age * 0.7f)
                                        .scale(0.45f, 0.7f * (1 - age / 14f), 0.45f));
                        Vfx.dissolve(a, SHARD, 12, 5);
                    }
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Eternal Blossom
    /**
     * Eternal Blossom (0.3-0.5 %): a flower of light opens over the crops and turns its face to the farmer, as a flower
     * does to the sun: the outer petals unfold first, the inner
     * ones turn the other way inside them, the heart lights; then it lets its petals go on the air. 40 ticks.
     */
    public static Choreography eternalBlossom(TechniqueCast cast) {
        final String OUTER = "vfx.plant.blossom_outer", INNER = "vfx.plant.blossom_inner", PETAL = "vfx.mote.feather_pink", RING = "vfx.ring.soft_pink",
                STAR = "vfx.flash.star_pink";
        Location g = Vfx.ground(cast.target()).add(0, 0.05, 0);
        Random rnd = new Random(seed(cast));
        float yaw = Vfx.yaw(cast.facing()), full = 3.8f;
        Location heart = g.clone().add(0, 1.2, 0);               // where the open flower's middle is
        int OPEN = 14, HOLD = 10;
        int life = OPEN + HOLD + 12;
        Particle.DustOptions pink = dust(0xFFB6D8, 0.8f);
        return Choreography.builder("eternal_blossom")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, OPEN).stage(Stage.IMPACT, HOLD).stage(Stage.AFTERMATH, 16)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_CHERRY_LEAVES_PLACE, g, 0.9f, 0.8f);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 0.5f, 1.19f);
                    // outer petals: unfold with a turn; inner: a beat later, turning against them
                    Curve so = Curve.from(0.4).to(OPEN, full, Ease.OUT_BACK).to(OPEN + HOLD, full * 1.05).build();
                    // it lies low as a bud and lifts its face as it opens
                    Curve lean = Curve.from(0.15).to(OPEN, 0.72, Ease.OUT_CUBIC).build();
                    Curve ro = Curve.from(-1.2).to(OPEN, 0, Ease.OUT_CUBIC).build();
                    Actor outer = fx.sprite(OUTER, g, Quality.MINIMAL, Display.Billboard.FIXED, life, 1, (age, m) -> {
                        float s = so.f(age);
                        float le = lean.f(age);
                        m.translate(0, 0.5f * s * (float) Math.sin(le), 0).rotateY(yaw).rotateX(le).rotateY(ro.f(age)).scale(s, 1, s);
                    });
                    Vfx.dissolve(outer, OUTER, life, 10);
                    Curve si = Curve.from(0.2).to(4, 0.2).to(OPEN + 2, full * 0.74, Ease.OUT_BACK).build();
                    Curve ri = Curve.from(1.4).to(OPEN + 2, 0, Ease.OUT_CUBIC).build();
                    Actor inner = fx.sprite(INNER, g, Quality.MINIMAL, Display.Billboard.FIXED, life, 1, (age, m) -> {
                        float s = si.f(age), le = lean.f(age);
                        m.translate(0, 0.5f * so.f(age) * (float) Math.sin(le), 0).rotateY(yaw).rotateX(le).translate(0, 0.12f, 0).rotateY(ri.f(age)).scale(s, 1, s);
                    });
                    Vfx.dissolve(inner, INNER, life, 10);
                })
                .during(Stage.MANIFESTATION, 2, OPEN - 1, 3, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, heart, q(ctx, 4, 2, 3), 1.0, 0.5, 1.0, 0, pink, Quality.MINIMAL))
                .at(Stage.MANIFESTATION, 7, (ctx, t) -> w(ctx).sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 0.5f, 1.41f))
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 0.6f, 1.89f);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, g, 0.6f, 1.2f);
                    Vfx.flash(fx, STAR, heart, Quality.REDUCED, 2.4f, 5);
                    Vfx.shockwave(fx, RING, g.clone().add(0, 0.12, 0), Quality.MINIMAL, 1.5f, WAVE, 10);
                    // the petals it lets go: lifted off in a ring, turning as they drift
                    int n = q(ctx, 9, 5, 0);
                    for (int i = 0; i < n; i++) {
                        float ang = TAU * i / n + rnd.nextFloat() * 0.4f, r0 = 1.2f + rnd.nextFloat() * 0.8f, drift = 0.05f + rnd.nextFloat() * 0.05f;
                        float up = 1.6f + rnd.nextFloat() * 1.8f, ph = rnd.nextFloat() * 6;
                        int own = 20 + rnd.nextInt(6);
                        Actor a = fx.sprite(PETAL, heart, Quality.REDUCED, Display.Billboard.CENTER, own, 2, (age, m) -> {
                            float u = age / (float) own, r = r0 + drift * age;
                            m.translate((float) Math.cos(ang + age * 0.03f) * r, 0.2f + up * (float) Ease.OUT_QUAD.at(u), (float) Math.sin(ang + age * 0.03f) * r)
                                    .rotateZ(0.6f * (float) Math.sin(ph + age * 0.35f)).scale(0.6f * (1 - u * u * 0.6f));
                        });
                        Vfx.dissolve(a, PETAL, own, 8);
                    }
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Combine Harvester
    /**
     * Combine Harvester (0.2-0.4 %): a wheel of three blades of light spins up on the spot and rolls out across the
     * field, wider with every turn, chaff flying from its rim. 22 ticks.
     */
    public static Choreography combineHarvester(TechniqueCast cast) {
        final String BLADE = "vfx.flash.slash_gold", BLADE2 = "vfx.flash.slash_leaf", RING = "vfx.ring.soft_gold", LEAFLET = "vfx.mote.feather_leaf",
                GRAIN = "vfx.mote.orb_gold";
        Location g = Vfx.ground(cast.target()).add(0, 0.45, 0);
        Random rnd = new Random(seed(cast));
        float yaw = Vfx.yaw(cast.facing());
        int SPIN = 16;
        return Choreography.builder("combine_harvester")
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, SPIN).stage(Stage.IMPACT, 2).stage(Stage.AFTERMATH, 10)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_PLAYER_ATTACK_SWEEP, g, 0.8f, 0.8f);
                    fx.sound(Sound.BLOCK_GRINDSTONE_USE, g, 0.5f, 1.4f);
                    Curve reach = Curve.from(0.3).to(SPIN, 2.5, Ease.OUT_QUAD).build();
                    Curve size = Curve.from(1.4).to(5, 3.4, Ease.OUT_BACK).to(SPIN, 4.2).build();
                    for (int i = 0; i < 3; i++) {
                        float ph = TAU * i / 3;
                        String asset = i == 1 ? BLADE2 : BLADE;
                        Actor a = fx.sprite(asset, g, i == 0 ? Quality.MINIMAL : Quality.REDUCED, Display.Billboard.FIXED, SPIN + 2, 1, (age, m) -> {
                            float s = size.f(age);
                            // each blade rides the rim of the wheel, edge outwards; the wheel turns faster as it grows
                            m.translate(0, 0.28f * reach.f(age), 0).rotateY(yaw).rotateX(0.36f).rotateY(ph - 0.55f * age - 0.01f * age * age).translate(0, 0, -reach.f(age)).scale(s, 1, s * 0.7f);
                        });
                        Vfx.dissolve(a, asset, SPIN + 2, 5);
                    }
                })
                .during(Stage.MANIFESTATION, 2, SPIN - 1, 4, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_PLAYER_ATTACK_SWEEP, g, 0.5f, 1.0f + t * 0.04f);
                    float r = 0.3f + 2.2f * (float) Ease.OUT_QUAD.at(t / (double) SPIN) + 1.5f;
                    Vfx.shockwave(fx, RING, g.clone().add(0, -0.3, 0), Quality.REDUCED, Math.min(WAVE, r * 1.2f), Math.min(WAVE, r * 2f), 6);
                    fx.particle(Particle.COMPOSTER, g, q(ctx, 8, 4, 5), r * 0.6, 0.2, r * 0.6, 0, null, Quality.MINIMAL);
                })
                .at(Stage.IMPACT, 0, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_GRASS_BREAK, g, 1.0f, 0.8f);
                    Vfx.fountain(fx, LEAFLET, g, Quality.REDUCED, q(ctx, 10, 5, 0), 0.34f, 0.3f, 0.6f, 16, rnd);
                    Vfx.fountain(fx, GRAIN, g, Quality.REDUCED, q(ctx, 8, 4, 0), 0.28f, 0.36f, 0.35f, 14, rnd);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Golden Harvest
    /**
     * Golden Harvest (0.02-0.05 %, rare): a seal of gold opens in the field and a single ear of grain grows out of
     * it, as tall as a tree, swaying, drinking light from the field around it; when it is full it bursts, and grain
     * rains down over the whole field. About 4 seconds.
     */
    public static Choreography goldenHarvest(TechniqueCast cast) {
        final String EAR = "vfx.plant.golden_ear", SEAL = "vfx.circle.seal_gold", ORB = "vfx.mote.orb_gold", STAR = "vfx.flash.star_gold",
                SHOCK = "vfx.ring.shock_gold", SOFT = "vfx.ring.soft_gold", PILLAR = "vfx.beam.pillar_gold", BURST = "vfx.flash.burst_gold",
                STREAK = "vfx.streak.ground_gold", SHARD = "vfx.mote.shard_gold";
        int stage = Math.max(0, Math.min(3, cast.stage()));
        float k = 1 + 0.08f * stage;
        Location g = Vfx.ground(cast.target()).add(0, 0.12, 0);
        long seed = seed(cast);
        float tall = 9.5f * k;
        int SEALING = 10, GROW = 18, FILL = 16, BURSTING = 8, RAIN = 34;
        Location head = g.clone().add(0, tall * 0.78, 0);
        Particle.DustOptions gold = dust(0xFFD95E, 1.1f);
        return Choreography.builder("golden_harvest")
                .stage(Stage.ANTICIPATION, SEALING).stage(Stage.MANIFESTATION, GROW + FILL).stage(Stage.IMPACT, BURSTING).stage(Stage.AFTERMATH, RAIN)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, g, 0.9f, 1.2f);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 0.8f, 0.94f);
                    int life = SEALING + GROW + FILL + BURSTING + 10;
                    Curve s = Curve.from(0.4).to(8, 5.5 * k, Ease.OUT_BACK).to(SEALING + GROW + FILL, 5.5 * k).to(SEALING + GROW + FILL + 3, 7 * k, Ease.OUT_EXPO).build();
                    Vfx.disc(fx, SEAL, g, Quality.MINIMAL, life, s, 2.2f, 0);
                    Vfx.shockwave(fx, SOFT, g.clone().add(0, -0.35, 0), Quality.REDUCED, 1f, 10f * k, 10);
                })
                .during(Stage.ANTICIPATION, 2, SEALING - 1, 2, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, g.clone().add(0, 0.3, 0), q(ctx, 6, 3, 3), 2.0, 0.2, 2.0, 0, gold, Quality.MINIMAL))

                // it grows: in three pushes, each a little further, like something alive
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BAMBOO_PLACE, g, 1.0f, 0.6f);
                    fx.sound(Sound.BLOCK_BEACON_AMBIENT, g, 1.2f, 1.4f);
                    int life = GROW + FILL + 3;
                    Curve h = Curve.from(0.1).to(6, tall * 0.4, Ease.OUT_BACK).to(12, tall * 0.75, Ease.OUT_BACK).to(GROW, tall, Ease.OUT_BACK)
                            .to(GROW + FILL, tall * 1.04).to(life, tall * 1.25, Ease.IN_QUAD).build();
                    Curve wd = Curve.from(0.6).to(GROW, tall, Ease.OUT_QUAD).to(GROW + FILL, tall * 1.12).to(life, tall * 1.7, Ease.IN_QUAD).build();
                    Actor ear = fx.sprite(EAR, g, Quality.MINIMAL, Display.Billboard.FIXED, life, 1, (age, m) -> {
                        float hh = h.f(age), ww = wd.f(age);
                        float sway = 0.05f * (float) Math.sin(age * 0.22f) + (age > GROW + FILL - 6 ? 0.03f * (float) Math.sin(age * 3.1f) : 0);
                        m.rotateZ(sway).scale(ww, hh, ww).translate(0, 0.5f, 0);
                    });
                    if (ear == null) return;
                })
                .at(Stage.MANIFESTATION, 6, (ctx, t) -> w(ctx).sound(Sound.BLOCK_BAMBOO_PLACE, g, 1.0f, 0.8f))
                .at(Stage.MANIFESTATION, 12, (ctx, t) -> w(ctx).sound(Sound.BLOCK_BAMBOO_PLACE, g, 1.0f, 1.0f))
                .at(Stage.MANIFESTATION, GROW, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 0.9f, 1.41f);
                    fx.sound(Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, g, 0.8f, 1.2f);
                    // it drinks: light drawn up off the field into the head
                    Vfx.risingMotes(fx, ORB, g.clone().add(0, 0.2, 0), Quality.REDUCED, q(ctx, 16, 8, 0), 6f * k, tall * 0.78f, FILL, 8, new Random(seed));
                    Curve glow = Curve.from(0.5).to(FILL, 4.5 * k, Ease.IN_QUAD).build();
                    Actor halo = fx.sprite(STAR, head, Quality.REDUCED, Display.Billboard.CENTER, FILL, 1, (age, m) ->
                            m.rotateZ(0.2f * (float) Math.sin(age * 0.3f)).scale(glow.f(age)));
                    if (halo == null) return;
                })
                .during(Stage.MANIFESTATION, GROW, GROW + FILL - 1, 4, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 0.7f, 1.0f + (t - GROW) * 0.05f);
                    fx.particle(Particle.DUST, head, q(ctx, 8, 4, 3), 1.0, 1.4, 1.0, 0, gold, Quality.MINIMAL);
                })

                // it bursts
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed + 1);
                    fx.sound(Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, head, 1.4f, 0.7f);
                    fx.sound(Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, head, 1.2f, 0.9f);
                    fx.sound(Sound.ENTITY_PLAYER_LEVELUP, g, 0.8f, 0.8f);
                    fx.sound(Sound.BLOCK_BELL_RESONATE, g, 1.0f, 1.4f);
                    Vfx.flash(fx, STAR, head, Quality.MINIMAL, 11 * k, 5);
                    Vfx.shockwave(fx, SHOCK, head, Quality.MINIMAL, 1.5f, 17 * k, 11, true);
                    Vfx.shockwave(fx, SHOCK, g.clone().add(0, -0.35, 0), Quality.MINIMAL, 2f, 22 * k, 14);
                    Vfx.pillar(fx, PILLAR, g, Quality.REDUCED, 2.2f, tall + 4, 12);
                    Actor bu = fx.sprite(BURST, head, Quality.REDUCED, Display.Billboard.FIXED, 8, 1, (age, m) -> {
                        float s = 2 + 10 * k * (float) Ease.OUT_EXPO.at(age / 8f);
                        m.scale(s, -1, s);
                    });
                    Vfx.dissolve(bu, BURST, 8, 4);
                    Vfx.streaks(fx, STREAK, g.clone().add(0, -0.4, 0), Quality.REDUCED, q(ctx, 10, 5, 0), 1.5f, 10 * k, 4.5f, 12, rnd);
                    // the grain: thrown high and wide from the head
                    Vfx.fountain(fx, ORB, head, Quality.MINIMAL, q(ctx, 26, 13, 6), 0.30f, 0.34f, 0.6f, 36, rnd);
                    Vfx.fountain(fx, SHARD, head, Quality.REDUCED, q(ctx, 14, 7, 0), 0.42f, 0.22f, 0.7f, 28, rnd);
                    fx.particle(Particle.DUST, head, q(ctx, 50, 25, 10), 2.0, 2.0, 2.0, 0, gold, Quality.MINIMAL);
                    fx.particle(Particle.WAX_ON, head, q(ctx, 30, 15, 5), 2.5, 2.0, 2.5, 6, null, Quality.MINIMAL);
                })

                // grain raining on the field
                .during(Stage.AFTERMATH, 0, RAIN - 12, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed + 50 + t);
                    int n = q(ctx, 3, 2, 0);
                    for (int i = 0; i < n; i++) {
                        float ang = rnd.nextFloat() * TAU, r = (float) Math.sqrt(rnd.nextFloat()) * 8f * k;
                        float fall = 5.5f + rnd.nextFloat() * 3;
                        Location top = g.clone().add(Math.cos(ang) * r, fall, Math.sin(ang) * r);
                        int own = 9 + rnd.nextInt(4);
                        fx.sprite(ORB, top, Quality.REDUCED, Display.Billboard.CENTER, own, 2, (age, m) ->
                                m.translate(0, -fall * (age / (float) own) * (age / (float) own), 0).scale(0.36f));
                    }
                    fx.particle(Particle.DUST, g.clone().add(0, 2.5, 0), q(ctx, 8, 4, 4), 5.0 * k, 2.0, 5.0 * k, 0, gold, Quality.MINIMAL);
                    if (t % 6 == 0) fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, g, 0.6f, 1.2f + rnd.nextFloat() * 0.6f);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ Harvest Festival
    /**
     * Harvest Festival (the hoe's ultimate, on charge): the whole field celebrates. A great seal turns under it; sky
     * lanterns lift off all around in a wide ring and climb, swaying; rockets go up between them and break overhead in
     * four colours, the last one the biggest; then gold drifts down. About 9 seconds.
     */
    public static Choreography harvestFestival(TechniqueCast cast) {
        final String SEAL = "vfx.circle.heaven_outer", INNER = "vfx.circle.seal_gold", LANTERN = "vfx.sky.lantern", SHOCK = "vfx.ring.shock_gold",
                SOFT = "vfx.ring.soft_gold", ORB = "vfx.mote.orb_gold";
        final String[] FAM = {"gold", "pink", "leaf", "fire", "azure"};
        int stage = Math.max(0, Math.min(3, cast.stage()));
        float k = 1 + 0.08f * stage;
        Location g = Vfx.ground(cast.target()).add(0, 0.12, 0);
        long seed = seed(cast);
        int OPEN = 16, SHOW = 100, FINALE = 14, DRIFT = 50;
        // rockets: when (within SHOW), where (angle, radius), how high, which colour
        int[] when = {14, 26, 36, 46, 54, 62, 70, 76, 82};
        Particle.DustOptions gold = dust(0xFFD95E, 1.1f), warm = dust(0xFFB23A, 1.0f);

        Choreography.Builder b = Choreography.builder("demeters_gift")
                .stage(Stage.ANTICIPATION, OPEN).stage(Stage.MANIFESTATION, SHOW).stage(Stage.IMPACT, FINALE).stage(Stage.AFTERMATH, DRIFT);
        b.at(Stage.ANTICIPATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_BELL_USE, g, 1.6f, 0.8f);
            fx.sound(Sound.BLOCK_BELL_RESONATE, g, 1.2f, 1.0f);
            fx.sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 1.0f, 0.94f);
            int life = OPEN + SHOW + FINALE + 20;
            Curve s = Curve.from(0.5).to(14, 20 * k, Ease.OUT_BACK).to(OPEN + SHOW, 20 * k).to(OPEN + SHOW + 4, 25 * k, Ease.OUT_EXPO).build();
            Vfx.disc(fx, SEAL, g.clone().add(0, -0.55, 0), Quality.MINIMAL, life, s, 0.5f, 0);
            Curve s2 = Curve.from(0.3).to(4, 0.3).to(16, 5 * k, Ease.OUT_BACK).build();
            Vfx.disc(fx, INNER, g.clone().add(0, 0.03, 0), Quality.REDUCED, life, s2, -1.4f, 0);
            Vfx.shockwave(fx, SOFT, g.clone().add(0, -0.35, 0), Quality.REDUCED, 2f, 26 * k, 14);
        });
        // the lanterns: lit in the field, let go one after another round the ring
        b.at(Stage.MANIFESTATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Random rnd = new Random(seed);
            int n = q(ctx, 18, 10, 5);
            int life = SHOW + FINALE + DRIFT - 6;
            for (int i = 0; i < n; i++) {
                float ang = TAU * i / n + rnd.nextFloat() * 0.25f, r = (6.5f + rnd.nextFloat() * 4.5f) * k;
                float size = 1.3f + rnd.nextFloat() * 0.7f, climb = 11 + rnd.nextFloat() * 8, sway = 0.5f + rnd.nextFloat() * 0.6f, ph = rnd.nextFloat() * 6;
                int delay = (int) (i * 46f / n) + rnd.nextInt(4);
                float x = (float) Math.cos(ang) * r, z = (float) Math.sin(ang) * r;
                Curve up = Curve.from(0.6).to(delay, 0.6).to(delay + 12, 1.6, Ease.IN_OUT_SINE).to(life, climb, Ease.IN_OUT_SINE).build();
                Curve grow = Curve.from(0.02).to(Math.max(1, delay - 6), 0.02).to(delay, size, Ease.OUT_BACK).build();
                Actor a = fx.sprite(LANTERN, g, i % 3 == 0 ? Quality.MINIMAL : Quality.REDUCED, Display.Billboard.VERTICAL, life, 3, (age, m) ->
                        m.translate(x + sway * (float) Math.sin(ph + age * 0.05f), up.f(age), z + sway * (float) Math.cos(ph + age * 0.043f))
                                .scale(Math.max(0.001f, grow.f(age))));
                Vfx.dissolve(a, LANTERN, life, 16);
            }
        });
        b.during(Stage.MANIFESTATION, 0, SHOW - 1, 10, Quality.MINIMAL, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 0.9f, new float[]{0.94f, 1.19f, 1.41f, 1.59f, 1.89f, 1.59f, 1.41f, 1.19f, 1.41f, 1.89f}[(t / 10) % 10]);
            fx.particle(Particle.DUST, g.clone().add(0, 3, 0), q(ctx, 10, 5, 4), 7.0 * k, 3.0, 7.0 * k, 0, t % 20 == 0 ? gold : warm, Quality.MINIMAL);
        });
        Random plan = new Random(seed + 9);
        for (int i = 0; i < when.length; i++) {
            float ang = plan.nextFloat() * TAU, r = (2f + plan.nextFloat() * 6f) * k, high = 15 + plan.nextFloat() * 6;
            String fam = FAM[i % FAM.length];
            Location pad = g.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
            int idx = i;
            b.at(Stage.MANIFESTATION, when[i], idx % 2 == 0 ? Quality.MINIMAL : Quality.REDUCED, (ctx, t) -> rocket(w(ctx), ctx, pad, high, fam, 8f * k, seed + idx));
            b.at(Stage.MANIFESTATION, when[i] + 9, idx % 2 == 0 ? Quality.MINIMAL : Quality.REDUCED, (ctx, t) -> {
                Location top = pad.clone().add(0, high, 0);
                w(ctx).sound(idx % 3 == 0 ? Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST : Sound.ENTITY_FIREWORK_ROCKET_BLAST, top, 1.6f, 0.9f + idx * 0.03f);
                if (idx % 2 == 0) w(ctx).sound(Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, top, 1.2f, 1.0f);
            });
        }
        // the finale: three at once, the middle one huge
        b.at(Stage.IMPACT, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            rocket(fx, ctx, g.clone().add(5 * k, 0, 2 * k), 17, "pink", 9f * k, seed + 31);
            rocket(fx, ctx, g.clone().add(-5 * k, 0, -2 * k), 17, "leaf", 9f * k, seed + 32);
            rocket(fx, ctx, g.clone(), 21, "gold", 16f * k, seed + 33);
            Vfx.shockwave(fx, SHOCK, g.clone().add(0, -0.35, 0), Quality.MINIMAL, 3f, 30 * k, 16);
            fx.sound(Sound.BLOCK_BELL_RESONATE, g, 1.6f, 0.7f);
            fx.sound(Sound.ENTITY_PLAYER_LEVELUP, g, 1.0f, 0.7f);
        });
        b.at(Stage.IMPACT, 9, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Location top = g.clone().add(0, 21, 0);
            fx.sound(Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, top, 2.4f, 0.7f);
            fx.sound(Sound.ENTITY_FIREWORK_ROCKET_BLAST, top, 2.0f, 1.0f);
            fx.sound(Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, top, 2.0f, 0.8f);
        });
        b.during(Stage.AFTERMATH, 4, DRIFT - 14, 3, Quality.MINIMAL, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Random rnd = new Random(seed + 70 + t);
            for (int i = 0; i < q(ctx, 2, 1, 0); i++) {
                float ang = rnd.nextFloat() * TAU, r = (float) Math.sqrt(rnd.nextFloat()) * 10f * k, fall = 7 + rnd.nextFloat() * 5;
                int own = 16 + rnd.nextInt(8);
                fx.sprite(ORB, g.clone().add(Math.cos(ang) * r, fall, Math.sin(ang) * r), Quality.REDUCED, Display.Billboard.CENTER, own, 3, (age, m) ->
                        m.translate(0.3f * (float) Math.sin(age * 0.3f), -fall * age / own, 0).scale(0.32f * (1 - age / (float) own * 0.5f)));
            }
            fx.particle(Particle.DUST, g.clone().add(0, 4, 0), q(ctx, 8, 4, 4), 7.0 * k, 3.0, 7.0 * k, 0, gold, Quality.MINIMAL);
        });
        return b.build();
    }

    /**
     * One firework: a streak climbs from {@code pad} in 9 ticks and breaks {@code high} blocks up into a star, a ring
     * and a sphere of falling sparks in one colour family.
     */
    private static void rocket(WorldFx fx, com.ascendinggens.fx.FxContext ctx, Location pad, float high, String fam, float size, long seed) {
        final String SHARD = "vfx.mote.shard_" + fam, STAR = "vfx.flash.star_" + fam, RING = "vfx.ring.shock_" + fam, ORB = "vfx.mote.orb_" + fam,
                BURST = "vfx.flash.burst_" + fam;
        int CLIMB = 9;
        Random rnd = new Random(seed);
        fx.sound(Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, pad, 1.2f, 0.9f + rnd.nextFloat() * 0.3f);
        Curve up = Curve.from(0.5).to(CLIMB, high, Ease.OUT_QUAD).build();
        float lean = (rnd.nextFloat() - 0.5f) * 0.12f;
        Actor streak = fx.sprite(SHARD, pad, Quality.MINIMAL, Display.Billboard.FIXED, CLIMB, 1, (age, m) ->
                m.translate(lean * up.f(age), up.f(age), 0).rotateY(age * 0.8f).scale(0.8f, 3.0f * (1 - age / (float) (CLIMB + 3)), 0.8f));
        if (streak == null) return;
        Location top = pad.clone().add(lean * high, high, 0);
        // the break is scheduled as actors that start small and invisible until the streak arrives
        Curve star = Curve.from(0.001).to(CLIMB, 0.001).to(CLIMB + 1, size * 1.1, Ease.OUT_QUAD).to(CLIMB + 6, size * 0.2, Ease.IN_QUAD).build();
        Actor st = fx.sprite(STAR, top, Quality.MINIMAL, true, Display.Billboard.CENTER, CLIMB + 6, 1, (age, m) -> m.scale(star.f(age)));
        Vfx.dissolve(st, STAR, CLIMB + 6, 3);
        Curve ring = Curve.from(0.001).to(CLIMB, 0.001).to(CLIMB + 11, size * 2.0, Ease.OUT_EXPO).build();
        Actor rg = fx.sprite(RING, top, Quality.REDUCED, Display.Billboard.FIXED, CLIMB + 11, 1, (age, m) -> m.scale(ring.f(age), -1, ring.f(age)));
        Vfx.dissolve(rg, RING, CLIMB + 11, 6);
        Actor bu = fx.sprite(BURST, top, Quality.REDUCED, Display.Billboard.FIXED, CLIMB + 9, 1, (age, m) -> {
            float s = age < CLIMB ? 0.001f : size * (0.3f + 1.2f * (float) Ease.OUT_EXPO.at((age - CLIMB) / 9f));
            m.scale(s, -1, s);
        });
        Vfx.dissolve(bu, BURST, CLIMB + 9, 5);
        // a sphere of sparks: out fast, slowing, then sinking
        int n = q(ctx, 14, 8, 4);
        for (int i = 0; i < n; i++) {
            float th = (float) Math.acos(1 - 2 * (i + 0.5f) / n), ph = i * 2.39996f;
            float dx = (float) (Math.sin(th) * Math.cos(ph)), dy = (float) Math.cos(th), dz = (float) (Math.sin(th) * Math.sin(ph));
            float reach = size * (0.42f + rnd.nextFloat() * 0.12f);
            int own = CLIMB + 20 + rnd.nextInt(8);
            fx.sprite(ORB, top, i % 2 == 0 ? Quality.MINIMAL : Quality.REDUCED, Display.Billboard.CENTER, own, 2, (age, m) -> {
                if (age < CLIMB) { m.scale(0.001f); return; }
                float e = age - CLIMB, u = e / (own - CLIMB), d = reach * (float) Ease.OUT_CUBIC.at(Math.min(1, e / 9f));
                m.translate(dx * d, dy * d - 0.012f * e * e, dz * d).scale(Math.max(0.001f, 0.6f * (1 - u * u)));
            });
        }
        // the report of the break is a cue of its own in the choreography (sounds cannot be delayed from here)
    }
}
