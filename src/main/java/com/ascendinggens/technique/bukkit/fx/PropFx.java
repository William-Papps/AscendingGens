package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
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
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.util.Vector;

import java.util.Random;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Techniques built round a modelled prop or creature: the Golden Lotus, the Celestial Jade crystal, the two spirit
 * caches and the spirit wolf. The rigs are art/vfx/props.py.
 */
public final class PropFx {
    private PropFx() {}

    private static final float TAU = 6.2832f;

    private static long seed(TechniqueCast cast) {
        Location t = cast.target();
        return t.getBlockX() * 43L + t.getBlockY() * 11L + t.getBlockZ() * 61L;
    }

    // ------------------------------------------------------------------------------------------------ Golden Lotus
    /**
     * Golden Lotus (0.02-0.05 %, the pickaxe's jackpot: 1,500 x the block). A bud of gold comes up out of the stone,
     * turning. Its outer petals fall open on the ground, the middle whorl unfolds, then the inner one; light is drawn
     * into the open heart, faster and faster, the flower trembling; it holds one beat, and gives it all back as a
     * golden wave. The petals let go and drift up. About 5.5 seconds.
     */
    public static Choreography goldenLotus(TechniqueCast cast) {
        final String SEAL = "vfx.circle.seal_gold", WHORL = "vfx.plant.lotus_gold_outer", ORB = "vfx.mote.orb_gold", STAR = "vfx.flash.star_gold",
                SHOCK = "vfx.ring.shock_gold", SOFT = "vfx.ring.soft_gold", PILLAR = "vfx.beam.pillar_gold", PETAL = "vfx.mote.feather_gold",
                BURST = "vfx.flash.burst_gold", STREAK = "vfx.streak.ground_gold", WHITE = "vfx.flash.star_white", SHOCK_W = "vfx.ring.shock_white";
        int stage = Math.max(0, Math.min(3, cast.stage()));
        float k = 1 + 0.1f * stage;
        Location g = Vfx.ground(cast.target());
        long seed = seed(cast);
        int BUD = 22, BLOOM = 44, RELEASE = 12, DRIFT = 34;
        int life = BUD + BLOOM + RELEASE + 14;
        float size = 3.6f * k;                       // the flower's scale: a middle petal is 0.7 x this tall
        float base = 0.5f;
        Location heart = g.clone().add(0, base + 0.25 * size, 0);
        Particle.DustOptions gold = dust(0xFFD95E, 1.1f), pale = dust(0xFFF6CC, 0.9f);

        // petal angles (degrees from upright; the petals are lit as long as they stay within ~50 of it)
        Curve mid = Curve.from(-11).to(BUD, -11).to(BUD + 4, -15, Ease.IN_OUT_SINE).to(BUD + 16, 46, Ease.OUT_BACK)
                .to(BUD + BLOOM - 3, 44).to(BUD + BLOOM, 36, Ease.IN_QUAD).to(BUD + BLOOM + 4, 49, Ease.OUT_EXPO).build();
        Curve in = Curve.from(-9).to(BUD + 10, -9).to(BUD + 14, -12, Ease.IN_OUT_SINE).to(BUD + 26, 25, Ease.OUT_BACK)
                .to(BUD + BLOOM - 3, 23).to(BUD + BLOOM, 14, Ease.IN_QUAD).to(BUD + BLOOM + 4, 36, Ease.OUT_EXPO).build();
        Curve grow = Curve.from(0.05).to(BUD - 4, size * 0.62, Ease.OUT_BACK).to(BUD + 16, size, Ease.OUT_CUBIC).to(BUD + BLOOM - 3, size)
                .to(BUD + BLOOM, size * 0.93, Ease.IN_QUAD).to(BUD + BLOOM + 4, size * 1.12, Ease.OUT_EXPO).to(life, size * 1.05).build();
        Curve up = Curve.from(-0.6).to(BUD - 4, base, Ease.OUT_BACK).to(life - 14, base).to(life, base + 0.8, Ease.IN_QUAD).build();
        Curve spin = Curve.from(0).to(BUD, 5.2, Ease.OUT_CUBIC).to(BUD + BLOOM, 6.4).to(life, 7.4).build();

        Choreography.Builder b = Choreography.builder("golden_lotus")
                .stage(Stage.ANTICIPATION, BUD).stage(Stage.MANIFESTATION, BLOOM).stage(Stage.IMPACT, RELEASE).stage(Stage.AFTERMATH, DRIFT);

        // ---------------------------------------------------------------- 1. the bud
        b.at(Stage.ANTICIPATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, g, 1.2f, 0.6f);
            fx.sound(Sound.BLOCK_BEACON_ACTIVATE, g, 0.6f, 1.4f);
            fx.sound(Sound.BLOCK_BIG_DRIPLEAF_TILT_UP, g, 1.0f, 0.6f);
            Curve s = Curve.from(0.4).to(12, 7.5 * k, Ease.OUT_BACK).to(BUD + BLOOM, 7.5 * k).to(BUD + BLOOM + 4, 11 * k, Ease.OUT_EXPO).build();
            Vfx.disc(fx, SEAL, g.clone().add(0, 0.04, 0), Quality.MINIMAL, BUD + BLOOM + RELEASE, s, 1.6f, 0);
            Puppet lotus = new Puppet(fx, Rigs.get("lotus"), "core", g, life, 1, (age, pose, place) -> {
                float tremble = age > BUD + 26 && age < BUD + BLOOM ? (age - BUD - 26) / (float) (BLOOM - 26) : 0;
                float shake = tremble * 1.6f * (float) Math.sin(age * 2.9f);
                float m = mid.f(age), i = in.f(age);
                for (int p = 0; p < 8; p++) pose.turn("mid_" + p, m + shake * (p % 2 == 0 ? 1 : -1), 45 * p, 0);
                for (int p = 0; p < 6; p++) pose.turn("in_" + p, i - shake * (p % 2 == 0 ? 1 : -1), 60 * p + 30, 0);
                place.translate(0, up.f(age), 0).rotateY(spin.f(age)).scale(grow.f(age));
            }).dissolve(12);
            fx.put("lotus", fx.add(lotus));
        });
        b.during(Stage.ANTICIPATION, 2, BUD - 1, 3, Quality.MINIMAL, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.particle(Particle.DUST, g.clone().add(0, 0.6, 0), q(ctx, 5, 3, 2), 0.5, 0.4, 0.5, 0, gold, Quality.MINIMAL);
            if (t % 6 == 2) Vfx.shockwave(fx, SOFT, g.clone().add(0, 0.06, 0), Quality.REDUCED, 0.6f, 4.5f * k, 10);
        });

        // ---------------------------------------------------------------- 2. it opens
        b.at(Stage.MANIFESTATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_AMETHYST_CLUSTER_BREAK, g, 0.8f, 0.7f);
            fx.sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 0.9f, 0.63f);
            // the outer whorl falls open on the ground
            int own = BLOOM + RELEASE + 8;
            Curve s = Curve.from(0.6).to(12, 2.5f * size, Ease.OUT_BACK).to(BLOOM, 2.5f * size).to(BLOOM + 4, 3.0f * size, Ease.OUT_EXPO).build();
            Actor whorl = fx.sprite(WHORL, g, Quality.MINIMAL, Display.Billboard.FIXED, own, 1, (age, m) ->
                    m.translate(0, base + 0.06f, 0).rotateY(-spin.f(age + BUD)).scale(s.f(age), 1, s.f(age)));
            Vfx.dissolve(whorl, WHORL, own, 10);
            Vfx.shockwave(fx, SOFT, g.clone().add(0, 0.08, 0), Quality.MINIMAL, 1f, 9f * k, 10);
        });
        float[] harp = {0.63f, 0.79f, 0.94f, 1.26f};
        for (int i = 0; i < 4; i++) {
            int n = i;
            b.at(Stage.MANIFESTATION, 4 + i * 5, (ctx, t) -> w(ctx).sound(Sound.BLOCK_NOTE_BLOCK_HARP, g, 0.8f, harp[n]));
        }
        b.at(Stage.MANIFESTATION, 14, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, g, 1.0f, 0.9f);
            // the heart shows
            Curve c = Curve.from(0.3).to(6, 1.3 * k, Ease.OUT_BACK).to(BLOOM - 17, 2.6 * k, Ease.IN_QUAD).to(BLOOM - 14, 0.9 * k, Ease.IN_QUAD).build();
            Vfx.billboard(fx, ORB, heart, Quality.MINIMAL, BLOOM - 14, c);
        });
        // light is drawn in, faster and faster
        b.during(Stage.MANIFESTATION, 16, BLOOM - 6, 1, Quality.MINIMAL, (ctx, t) -> {
            WorldFx fx = w(ctx);
            float u = (t - 16) / (float) (BLOOM - 22);
            int every = u < 0.4f ? 3 : u < 0.75f ? 2 : 1;
            if (t % every != 0) return;
            Random rnd = new Random(seed + t * 17L);
            int n = q(ctx, 2, 1, 1);
            for (int i = 0; i < n; i++) {
                float ang = rnd.nextFloat() * TAU, r = (5.5f + rnd.nextFloat() * 3f) * k, h = 0.4f + rnd.nextFloat() * 4f;
                Location from = g.clone().add(Math.cos(ang) * r, h, Math.sin(ang) * r);
                Vfx.flyTo(fx, ORB, from, heart, Quality.MINIMAL, 9 - (int) (u * 3), 0.5f, rnd.nextBoolean() ? 1.4f : -1.4f, 0.3f);
            }
            if (t % 4 == 0) fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, g, 0.5f, 0.7f + u * 1.2f);
            if (t % 8 == 0) {
                Curve inw = Curve.from(8 * k).to(7, 1.0, Ease.IN_QUAD).build();
                Actor a = fx.sprite(SOFT, g.clone().add(0, 0.07, 0), Quality.REDUCED, Display.Billboard.FIXED, 7, 1, (age, m) -> m.scale(inw.f(age), 1, inw.f(age)));
                Vfx.dissolve(a, SOFT, 7, 2);
            }
        });
        // the held beat
        b.at(Stage.MANIFESTATION, BLOOM - 4, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_BEACON_DEACTIVATE, g, 0.8f, 1.8f);
            Vfx.flash(fx, WHITE, heart, Quality.REDUCED, 1.6f * k, 4);
        });

        // ---------------------------------------------------------------- 3. the golden wave
        b.at(Stage.IMPACT, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Random rnd = new Random(seed);
            fx.sound(Sound.BLOCK_BELL_RESONATE, g, 2.0f, 1.0f);
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_BREAK, g, 1.6f, 0.6f);
            fx.sound(Sound.ENTITY_PLAYER_LEVELUP, g, 0.9f, 0.8f);
            fx.sound(Sound.ENTITY_GENERIC_EXPLODE, g, 0.5f, 1.5f);
            fx.flash(heart, org.bukkit.Color.fromRGB(0xFFE9A8));
            Vfx.flash(fx, STAR, heart, Quality.MINIMAL, 9 * k, 5);
            Vfx.pillar(fx, PILLAR, g, Quality.MINIMAL, 2.6f * k, 13f * k, 16);
            Vfx.shockwave(fx, SHOCK, g.clone().add(0, 0.10, 0), Quality.MINIMAL, 2f, 22 * k, 13);
            Vfx.shockwave(fx, SHOCK_W, g.clone().add(0, 0.14, 0), Quality.REDUCED, 1f, 13 * k, 15);
            Vfx.shockwave(fx, SHOCK, heart, Quality.REDUCED, 1f, 12 * k, 10, true);
            Actor burst = fx.sprite(BURST, g.clone().add(0, 0.12, 0), Quality.REDUCED, Display.Billboard.FIXED, 9, 1, (age, m) -> {
                float s = 3 + 12 * k * (float) Ease.OUT_EXPO.at(age / 9f);
                m.scale(s, 1, s);
            });
            Vfx.dissolve(burst, BURST, 9, 4);
            Vfx.streaks(fx, STREAK, g.clone().add(0, 0.05, 0), Quality.REDUCED, q(ctx, 14, 7, 0), 2f, 11 * k, 5f, 12, rnd);
            Vfx.fountain(fx, ORB, heart, Quality.MINIMAL, q(ctx, 26, 13, 6), 0.34f, 0.5f, 0.6f, 30, rnd);
            fx.particle(Particle.DUST, heart, q(ctx, 50, 25, 10), 2.0, 1.2, 2.0, 0, gold, Quality.MINIMAL);
            fx.particle(Particle.WAX_ON, heart, q(ctx, 30, 15, 6), 1.5, 1.0, 1.5, 6, null, Quality.MINIMAL);
        });
        b.at(Stage.IMPACT, 4, Quality.REDUCED, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Vfx.shockwave(fx, SOFT, g.clone().add(0, 0.09, 0), Quality.REDUCED, 3f, 17 * k, 14);
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, g, 1.2f, 0.6f);
        });

        // ---------------------------------------------------------------- 4. the petals let go
        b.at(Stage.IMPACT, RELEASE - 2, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Random rnd = new Random(seed + 5);
            int n = q(ctx, 16, 8, 4);
            for (int i = 0; i < n; i++) {
                float ang = TAU * i / n + rnd.nextFloat() * 0.4f, r0 = (0.8f + rnd.nextFloat() * 1.2f) * k, drift = 0.05f + rnd.nextFloat() * 0.07f;
                float rise = 2.5f + rnd.nextFloat() * 4f, ph = rnd.nextFloat() * 6, sz = 0.7f + rnd.nextFloat() * 0.5f;
                int own = DRIFT - 4 + rnd.nextInt(6);
                Actor a = fx.sprite(PETAL, heart, i % 2 == 0 ? Quality.MINIMAL : Quality.REDUCED, Display.Billboard.CENTER, own, 2, (age, m) -> {
                    float u = age / own;
                    m.translate((float) Math.cos(ang + age * 0.04f) * (r0 + drift * age) + 0.3f * (float) Math.sin(ph + age * 0.21f),
                                    rise * (float) Ease.OUT_QUAD.at(u), (float) Math.sin(ang + age * 0.04f) * (r0 + drift * age))
                            .rotateZ(0.5f * (float) Math.sin(ph + age * 0.3f)).scale(sz);
                });
                Vfx.dissolve(a, PETAL, own, 10);
            }
        });
        b.during(Stage.AFTERMATH, 0, DRIFT - 12, 4, Quality.MINIMAL, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.particle(Particle.DUST, heart.clone().add(0, 1.5, 0), q(ctx, 8, 4, 3), 2.5, 1.5, 2.5, 0, t % 8 == 0 ? pale : gold, Quality.MINIMAL);
            if (t % 8 == 0) fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, g, 0.6f, 1.2f + t * 0.02f);
        });
        b.at(Stage.AFTERMATH, 2, Quality.REDUCED, (ctx, t) ->
                Vfx.embers(w(ctx), ORB, g.clone().add(0, 0.3, 0), Quality.REDUCED, q(ctx, 12, 6, 0), 4.5f * k, 3.5f, DRIFT - 6, new Random(seed + 9)));
        return b.build();
    }

    // ------------------------------------------------------------------------------------------------ Jade Finder
    /**
     * Jade Finder (to 0.01 %, rare: Celestial Jade itself). The ground splits with jade light; a crystal is driven up
     * out of it on a column of that light, spinning fast, slowing as it rises until it hangs and shows itself; it
     * rings once, and breaks into the jade it is made of, which goes to the miner. About 3.2 seconds.
     */
    public static Choreography jadeFinder(TechniqueCast cast) {
        final String CRACK = "vfx.decal.crack_jade", PILLAR = "vfx.beam.pillar_jade", STAR = "vfx.flash.star_jade", SHOCK = "vfx.ring.shock_jade",
                SOFT = "vfx.ring.soft_jade", SHARD = "vfx.mote.shard_jade", ORB = "vfx.mote.orb_jade", SEAL = "vfx.circle.seal_jade", WHITE = "vfx.flash.star_white";
        Location g = Vfx.ground(cast.target()), to = cast.casterChest();
        long seed = seed(cast);
        int CRACKS = 12, RISE = 30, BREAK = 6, GONE = 16;
        float size = 2.3f, top = 2.5f;
        Location hang = g.clone().add(0, top, 0);
        Particle.DustOptions jade = dust(0x7DF0C4, 1.0f);
        Curve up = Curve.from(-1.2).to(7, top + 0.5, Ease.OUT_CUBIC).to(13, top, Ease.IN_OUT_SINE).to(RISE, top + 0.15, Ease.IN_OUT_SINE).build();
        Curve turn = Curve.from(0).to(RISE, TAU * 3.25, Ease.OUT_CUBIC).build();
        Curve grow = Curve.from(0.4).to(6, size, Ease.OUT_BACK).to(RISE - 3, size).to(RISE, size * 0.9, Ease.IN_QUAD).to(RISE + 2, size * 1.25, Ease.OUT_EXPO).build();
        return Choreography.builder("credit_finder")
                .stage(Stage.ANTICIPATION, CRACKS).stage(Stage.MANIFESTATION, RISE).stage(Stage.IMPACT, BREAK).stage(Stage.AFTERMATH, GONE)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, g, 1.0f, 0.8f);
                    fx.sound(Sound.BLOCK_DEEPSLATE_BREAK, g, 0.8f, 0.6f);
                    int own = CRACKS + RISE + BREAK;
                    Curve s = Curve.from(0.6).to(CRACKS, 4.2, Ease.OUT_CUBIC).to(own, 4.6).build();
                    Actor crack = fx.sprite(CRACK, g.clone().add(0, 0.03, 0), Quality.MINIMAL, Display.Billboard.FIXED, own, 2, (age, m) -> m.scale(s.f(age), 1, s.f(age)));
                    Vfx.dissolve(crack, CRACK, own, 8);
                    Vfx.disc(fx, SEAL, g.clone().add(0, 0.05, 0), Quality.REDUCED, own, Curve.from(0.4).to(CRACKS, 5.2, Ease.OUT_BACK).build(), -2.2f, 0);
                })
                .during(Stage.ANTICIPATION, 2, CRACKS - 1, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.particle(Particle.DUST, g.clone().add(0, 0.2, 0), q(ctx, 5, 3, 2), 0.7, 0.1, 0.7, 0, jade, Quality.MINIMAL);
                    if (t % 4 == 2) fx.sound(Sound.BLOCK_AMETHYST_BLOCK_STEP, g, 0.7f, 0.6f + t * 0.05f);
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed);
                    fx.sound(Sound.BLOCK_AMETHYST_CLUSTER_BREAK, g, 1.2f, 0.6f);
                    fx.sound(Sound.ENTITY_GENERIC_EXPLODE, g, 0.4f, 1.6f);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, g, 0.8f, 1.5f);
                    Vfx.pillar(fx, PILLAR, g, Quality.MINIMAL, 1.3f, 7.5f, 14);
                    Vfx.shockwave(fx, SHOCK, g.clone().add(0, 0.07, 0), Quality.MINIMAL, 1f, 8f, 9);
                    Vfx.debris(fx, g, Quality.REDUCED, Vfx.debrisPalette(g, 1), q(ctx, 8, 4, 0), 0.8f, 0.34f, 20, rnd);
                    int own = RISE + 3;
                    Puppet crystal = new Puppet(fx, Rigs.get("crystal"), "crystal", g, own, 1, (age, pose, place) ->
                            place.translate(0, up.f(age), 0).rotateY(turn.f(age)).rotateZ(0.12f * (float) Math.sin(age * 0.2f)).scale(grow.f(age)));
                    fx.add(crystal);
                    // its light: a slow halo behind it, and two shards in orbit
                    Vfx.billboard(fx, ORB, hang, Quality.REDUCED, own, Curve.from(0.5).to(8, 3.4, Ease.OUT_QUAD).to(own - 3, 3.8).to(own, 6, Ease.OUT_EXPO).build());
                    for (int i = 0; i < 3; i++) {
                        float ph = TAU * i / 3;
                        fx.sprite(SHARD, g, Quality.REDUCED, Display.Billboard.CENTER, own, 1, (age, m) -> {
                            float a = ph + age * 0.34f, r = 1.5f + 0.2f * (float) Math.sin(age * 0.2f + ph);
                            m.translate((float) Math.cos(a) * r, up.f(age) + 0.5f * (float) Math.sin(a * 0.5f), (float) Math.sin(a) * r).scale(0.55f);
                        });
                    }
                })
                .during(Stage.MANIFESTATION, 3, RISE - 1, 3, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.particle(Particle.DUST, g.clone().add(0, up.f(t), 0), q(ctx, 4, 2, 2), 0.5, 0.8, 0.5, 0, jade, Quality.MINIMAL);
                    if (t % 6 == 3) fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, hang, 0.7f, 1.9f - t * 0.03f);
                })
                // it rings once
                .at(Stage.MANIFESTATION, RISE - 5, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BELL_USE, hang, 1.0f, 1.9f);
                    Vfx.flash(fx, WHITE, hang, Quality.REDUCED, 2.0f, 4);
                    Vfx.shockwave(fx, SOFT, hang, Quality.REDUCED, 0.6f, 5f, 8, true);
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed + 3);
                    fx.sound(Sound.BLOCK_AMETHYST_CLUSTER_BREAK, hang, 1.4f, 1.0f);
                    fx.sound(Sound.BLOCK_GLASS_BREAK, hang, 0.7f, 1.3f);
                    fx.sound(Sound.ENTITY_PLAYER_LEVELUP, hang, 0.6f, 1.6f);
                    Vfx.flash(fx, STAR, hang, Quality.MINIMAL, 6.5f, 5);
                    Vfx.shockwave(fx, SHOCK, hang, Quality.MINIMAL, 0.8f, 9f, 9, true);
                    Vfx.shockwave(fx, SHOCK, g.clone().add(0, 0.07, 0), Quality.REDUCED, 1f, 10f, 11);
                    Vfx.fountain(fx, SHARD, hang, Quality.MINIMAL, q(ctx, 14, 7, 4), 0.26f, 0.24f, 0.75f, 18, rnd);
                    fx.particle(Particle.DUST, hang, q(ctx, 30, 15, 8), 0.8, 0.8, 0.8, 0, jade, Quality.MINIMAL);
                })
                // the jade goes to the miner
                .at(Stage.IMPACT, 2, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int n = q(ctx, 6, 4, 2);
                    for (int i = 0; i < n; i++) {
                        float a = TAU * i / n;
                        Location from = hang.clone().add(Math.cos(a) * 1.2, Math.sin(a * 2) * 0.6, Math.sin(a) * 1.2);
                        Vfx.flyTo(fx, ORB, from, to, Quality.MINIMAL, 12 + i, 0.6f, (i % 2 == 0 ? 1.2f : -1.2f), 0.8f);
                    }
                })
                .at(Stage.AFTERMATH, 10, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, to, 0.8f, 1.6f);
                    fx.sound(Sound.ENTITY_EXPERIENCE_ORB_PICKUP, to, 0.5f, 1.2f);
                    ring(fx, to, 0.5, q(ctx, 10, 6, 4), 0, Particle.DUST, jade);
                })
                .build();
    }

    // ------------------------------------------------------------------------------------------------ the caches
    /**
     * Treasure Hunter (1-2 %): the pick strikes something that is not stone. A lacquered cache bursts out of the
     * ground, lands with a thump, and its lid flies open: pearls fountain out of it and go to the miner. 36 ticks.
     */
    public static Choreography treasureHunter(TechniqueCast cast) {
        Location g = Vfx.ground(cast.target());
        return cache("treasure_hunter", cast, g, "cache", false, "vfx.mote.orb_pink", "vfx.mote.orb_white", "vfx.beam.pillar_gold", "vfx.flash.star_gold",
                "vfx.ring.shock_gold", 0xFFD95E);
    }

    /**
     * Riverbed Cache (1-2 %): the line drags a chest up from the river bed. It breaks the surface streaming water,
     * rocks, and its lid falls open on a hoard of Qi. 36 ticks.
     */
    public static Choreography riverbedCache(TechniqueCast cast) {
        Location w = RodFx.surface(cast.target());
        return cache("sunken_chest", cast, w, "cache_river", true, "vfx.mote.orb_jade", "vfx.mote.shard_jade", "vfx.beam.pillar_jade", "vfx.flash.star_jade",
                "vfx.ring.shock_jade", 0x7DF0C4);
    }

    private static Choreography cache(String id, TechniqueCast cast, Location g, String rig, boolean water, String loot, String loot2, String pillar,
                                      String star, String shock, int rgb) {
        Location to = cast.casterChest();
        long seed = seed(cast);
        int OUT = 12, OPEN = 12, GONE = 12;
        int life = OUT + OPEN + GONE - 2;
        float size = 1.5f;
        // the front of the cache faces the caster
        Vector f = cast.facing();
        float yaw = (float) Math.atan2(-f.getX(), -f.getZ());
        float rest = water ? -0.12f : 0;                       // floats a little low in the water
        Curve y = water
                ? Curve.from(-1.4).to(6, 0.45, Ease.OUT_CUBIC).to(OUT, rest, Ease.IN_OUT_SINE).to(life - 8, rest).to(life, -1.5, Ease.IN_QUAD).build()
                : Curve.from(-0.9).to(5, 1.5, Ease.OUT_QUAD).to(10, 0, Ease.IN_QUAD).to(life - 6, 0).to(life, 0.25, Ease.OUT_QUAD).build();
        // squash on landing, a jolt as the lid goes
        Curve sy = Curve.from(0.6).to(4, 1.12, Ease.OUT_QUAD).to(9, 1.0).to(10, water ? 0.94 : 0.72, Ease.OUT_QUAD).to(OUT + 2, 1.06, Ease.OUT_BACK).to(OUT + 5, 1).build();
        Curve lid = Curve.from(0).to(OUT, 0).to(OUT + 1, 6, Ease.OUT_QUAD).to(OUT + 6, -112, Ease.OUT_BACK).to(life, -104).build();
        Curve grow = Curve.from(0.4).to(4, size, Ease.OUT_BACK).to(life - 5, size).to(life, water ? size : size * 0.2, Ease.IN_QUAD).build();
        Location mouth = g.clone().add(0, 0.75 * size * 0.6, 0);
        Particle.DustOptions tint = dust(rgb, 0.9f);
        Choreography.Builder b = Choreography.builder(id)
                .stage(Stage.ANTICIPATION, 0).stage(Stage.MANIFESTATION, OUT).stage(Stage.IMPACT, OPEN).stage(Stage.AFTERMATH, GONE);
        b.at(Stage.MANIFESTATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Random rnd = new Random(seed);
            if (water) {
                fx.sound(Sound.ENTITY_GENERIC_SPLASH, g, 0.8f, 0.9f);
                fx.sound(Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, g, 0.7f, 1.2f);
                Vfx.shockwave(fx, "vfx.ring.shock_water", g.clone().add(0, 0.03, 0), Quality.MINIMAL, 0.8f, 6.5f, 10);
                Vfx.pillar(fx, "vfx.beam.pillar_water", g, Quality.REDUCED, 1.6f, 3.2f, 9);
                fx.particle(Particle.SPLASH, g, q(ctx, 30, 15, 6), 0.8, 0.2, 0.8, 0.2, null, Quality.MINIMAL);
            } else {
                fx.sound(Sound.BLOCK_ROOTED_DIRT_BREAK, g, 1.0f, 0.7f);
                fx.sound(Sound.ENTITY_ITEM_FRAME_REMOVE_ITEM, g, 0.8f, 0.6f);
                Vfx.shockwave(fx, "vfx.ring.dust", g.clone().add(0, 0.05, 0), Quality.MINIMAL, 0.8f, 5.5f, 10);
                Vfx.debris(fx, g, Quality.REDUCED, Vfx.debrisPalette(g, 1), q(ctx, 7, 4, 0), 0.7f, 0.30f, 18, rnd);
                fx.particle(Particle.CLOUD, g.clone().add(0, 0.2, 0), q(ctx, 8, 4, 3), 0.5, 0.1, 0.5, 0.03, null, Quality.MINIMAL);
            }
            Puppet p = new Puppet(fx, Rigs.get(rig), "base", g, life, 1, (age, pose, place) -> {
                pose.turn("lid", lid.f(age), 0, 0);
                float rock = water ? 0.14f * (float) Math.sin(age * 0.5f) * Math.max(0, 1 - age / (float) (OUT + 6)) : 0;
                float s = grow.f(age);
                place.translate(0, y.f(age), 0).rotateY(yaw).rotateZ(rock).scale(s, s * sy.f(age), s);
            }).dissolve(6);
            fx.add(p);
        });
        if (water) {
            b.during(Stage.MANIFESTATION, 2, OUT - 1, 2, Quality.MINIMAL, (ctx, t) ->
                    w(ctx).particle(Particle.FALLING_WATER, g.clone().add(0, 0.6, 0), q(ctx, 6, 3, 2), 0.45, 0.2, 0.35, 0, null, Quality.MINIMAL));
        } else {
            b.at(Stage.MANIFESTATION, 10, (ctx, t) -> {
                WorldFx fx = w(ctx);
                fx.sound(Sound.BLOCK_WOOD_PLACE, g, 1.0f, 0.6f);
                Vfx.shockwave(fx, "vfx.ring.dust", g.clone().add(0, 0.05, 0), Quality.REDUCED, 1.2f, 4.5f, 8);
            });
        }
        b.at(Stage.IMPACT, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_CHEST_OPEN, g, 1.0f, 1.2f);
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, g, 0.8f, 1.3f);
        });
        b.at(Stage.IMPACT, 3, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Random rnd = new Random(seed + 1);
            fx.sound(Sound.ENTITY_PLAYER_LEVELUP, g, 0.5f, 1.7f);
            Vfx.flash(fx, star, mouth.clone().add(0, 0.5, 0), Quality.REDUCED, 3.4f, 4);
            Vfx.pillar(fx, pillar, mouth, Quality.MINIMAL, 1.1f, 5.5f, 12);
            Vfx.shockwave(fx, shock, g.clone().add(0, 0.06, 0), Quality.MINIMAL, 1f, 7.5f, 9);
            Vfx.fountain(fx, loot, mouth, Quality.MINIMAL, q(ctx, 10, 5, 3), 0.15f, 0.42f, 0.5f, 16, rnd);
            Vfx.fountain(fx, loot2, mouth, Quality.REDUCED, q(ctx, 6, 3, 0), 0.11f, 0.5f, 0.45f, 16, rnd);
            fx.particle(Particle.DUST, mouth.clone().add(0, 0.8, 0), q(ctx, 14, 7, 4), 0.4, 0.6, 0.4, 0, tint, Quality.MINIMAL);
        });
        b.at(Stage.IMPACT, 6, (ctx, t) -> {
            WorldFx fx = w(ctx);
            int n = q(ctx, 4, 3, 1);
            for (int i = 0; i < n; i++)
                Vfx.flyTo(fx, loot, mouth.clone().add(0, 1.2, 0), to, Quality.MINIMAL, 10 + i * 2, 0.55f, (i % 2 == 0 ? 0.9f : -0.9f), 1.0f);
        });
        b.at(Stage.AFTERMATH, 6, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.ENTITY_ITEM_PICKUP, to, 0.5f, 1.3f);
            if (water) {
                fx.sound(Sound.ENTITY_FISH_SWIM, g, 0.6f, 0.8f);
                Vfx.shockwave(fx, "vfx.ring.soft_water", g.clone().add(0, 0.03, 0), Quality.REDUCED, 0.6f, 4.5f, 8);
            } else {
                fx.sound(Sound.BLOCK_CHEST_CLOSE, g, 0.6f, 1.4f);
            }
        });
        return b.build();
    }

    // ------------------------------------------------------------------------------------------------ Spirit Wolves
    /**
     * Spirit Wolves (0.2-0.4 %): a wolf of pale spirit stuff steps out of a flash at the miner's side, throws its
     * head back and howls; then it runs: once round the rock face, low and fast, and goes into the stone where the
     * pick struck. (It hunts with the miner for the next twenty blocks; this is its arrival.) 56 ticks.
     */
    public static Choreography spiritWolves(TechniqueCast cast) {
        final String STAR = "vfx.flash.star_azure", RING = "vfx.ring.soft_azure", SHOCK = "vfx.ring.shock_azure", ORB = "vfx.mote.orb_azure",
                STREAK = "vfx.streak.ribbon_azure", FLAME = "vfx.flame.spirit_azure", SLASH = "vfx.flash.slash_azure";
        Location g = Vfx.ground(cast.target());
        long seed = seed(cast);
        int HOWL = 16, RUN = 30, STRIKE = 4, GONE = 10;
        float size = 1.55f, radius = 3.4f;
        // it appears on the caster's side of the circle
        Vector f = cast.facing();
        float a0 = (float) Math.atan2(-f.getZ(), -f.getX());
        float sweep = TAU * 1.2f;
        Curve ang = Curve.from(a0).to(HOWL, a0).to(HOWL + RUN - 6, a0 + sweep, Ease.IN_OUT_SINE).build();
        // the last strides cut in to the middle
        Curve rad = Curve.from(radius).to(HOWL + RUN - 9, radius).to(HOWL + RUN, 0.2, Ease.IN_QUAD).build();
        Curve grow = Curve.from(0.05).to(5, size, Ease.OUT_BACK).to(HOWL + RUN - 2, size).to(HOWL + RUN + 2, size * 0.5, Ease.IN_QUAD).build();
        Curve howl = Curve.from(0).to(4, 0).to(8, 1, Ease.OUT_BACK).to(HOWL - 3, 1).to(HOWL, 0, Ease.IN_OUT_SINE).build();
        Curve speed = Curve.from(0).to(HOWL - 1, 0).to(HOWL + 4, 1, Ease.OUT_QUAD).build();
        Location start = g.clone().add(Math.cos(a0) * radius, 0, Math.sin(a0) * radius);
        Particle.DustOptions pale = dust(0xA8DEFF, 0.9f);
        int life = HOWL + RUN + 2;

        return Choreography.builder("spirit_wolves")
                .stage(Stage.ANTICIPATION, HOWL).stage(Stage.MANIFESTATION, RUN).stage(Stage.IMPACT, STRIKE).stage(Stage.AFTERMATH, GONE)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, start, 0.7f, 1.7f);
                    fx.sound(Sound.ENTITY_WOLF_SHAKE, start, 0.8f, 0.8f);
                    Vfx.flash(fx, STAR, start.clone().add(0, 0.8, 0), Quality.REDUCED, 3.0f, 4);
                    Vfx.shockwave(fx, RING, start.clone().add(0, 0.05, 0), Quality.MINIMAL, 0.5f, 4.5f, 9);
                    Puppet wolf = new Puppet(fx, Rigs.get("wolf"), "body", g, life, 1, (age, pose, place) -> {
                        float a = ang.f(age), r = rad.f(age), v = speed.f(age), h = howl.f(age);
                        float ph = age * 1.15f;
                        float stride = (float) Math.sin(ph), stride2 = (float) Math.sin(ph + 2.4f);
                        // gallop: the fore pair and the hind pair each swing together, a beat apart; the back arches with them
                        pose.turn("leg_fl", -48 * stride * v, 0, 0).turn("leg_fr", -48 * (float) Math.sin(ph + 0.5f) * v, 0, 0);
                        pose.turn("leg_bl", 52 * stride2 * v, 0, 0).turn("leg_br", 52 * (float) Math.sin(ph + 2.9f) * v, 0, 0);
                        pose.turn("head", -58 * h + (8 + 6 * stride2) * v, 0, 0);
                        pose.turn("jaw", 26 * h + 10 * v, 0, 0);
                        pose.turn("tail", (age < HOWL ? 22 + 14 * (float) Math.sin(age * 0.9f) : -14 + 10 * stride2), 12 * (float) Math.sin(age * 0.7f), 0);
                        // heading: along the circle (and in to the middle at the end); when it howls it faces the middle
                        float tx = (float) -Math.sin(a), tz = (float) Math.cos(a);
                        float inx = (float) -Math.cos(a), inz = (float) -Math.sin(a);
                        float cut = age > HOWL + RUN - 9 ? Math.min(1, (age - (HOWL + RUN - 9)) / 5f) : 0;
                        float face = age < HOWL ? 1 - v : cut;
                        float dx = tx * (1 - face) + inx * face, dz = tz * (1 - face) + inz * face;
                        float heading = (float) Math.atan2(dx, dz);
                        float bob = 0.16f * Math.abs(stride) * v;
                        float s = grow.f(age);
                        // the rig's root is the spine, 9 model units above the paws
                        place.translate((float) Math.cos(a) * r, 0.02f + bob + 9 / 16f * s, (float) Math.sin(a) * r)
                                .rotateY(heading).rotateZ(0.20f * v * (1 - cut)).rotateX(-0.10f * stride * v - 0.18f * h).scale(s);
                    }).dissolve(4);
                    fx.put("wolf", fx.add(wolf));
                })
                .at(Stage.ANTICIPATION, 5, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_WOLF_WHINE, start, 1.0f, 0.5f);   // stands in for a howl (this version has no howl event)
                    // the howl: rings of sound going up from its muzzle
                    for (int i = 0; i < 3; i++) {
                        int d = i * 3;
                        Curve s = Curve.from(0.05).to(d, 0.05).to(d + 8, 2.2f + i * 0.8f, Ease.OUT_QUAD).build();
                        float h = 1.7f + i * 0.55f;
                        Actor a = fx.sprite(RING, start, Quality.REDUCED, Display.Billboard.FIXED, d + 8, 1, (age, m) -> m.translate(0, h + age * 0.04f, 0).scale(s.f(age), -1, s.f(age)));
                        Vfx.dissolve(a, RING, d + 8, 4);
                    }
                })
                .during(Stage.ANTICIPATION, 2, HOWL - 1, 3, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, start.clone().add(0, 0.9, 0), q(ctx, 4, 2, 2), 0.4, 0.5, 0.4, 0, pale, Quality.MINIMAL))
                // ---- the run
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_WOLF_GROWL, start, 0.9f, 1.2f);
                    fx.sound(Sound.ENTITY_BREEZE_WIND_BURST, start, 0.5f, 1.6f);
                    Vfx.shockwave(fx, RING, start.clone().add(0, 0.05, 0), Quality.REDUCED, 0.5f, 3.5f, 6);
                })
                .during(Stage.MANIFESTATION, 1, RUN - 1, 1, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int age = HOWL + t;
                    float a = ang.f(age), r = rad.f(age);
                    Location at = g.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    // spirit fire left in its tracks, and the wind of it
                    if (t % 2 == 0) {
                        // (the flame sprites loop and have no dissolve frames: they shrink away instead)
                        fx.sprite(FLAME, at, Quality.REDUCED, Display.Billboard.FIXED, 9, 2, (ag, m) ->
                                m.scale(0.9f * (1 - ag / 10f), 1.1f * (1 - ag / 10f), 0.9f * (1 - ag / 10f)).translate(0, 0.5f, 0));
                    }
                    fx.particle(Particle.DUST, at.clone().add(0, 0.7, 0), q(ctx, 3, 2, 1), 0.3, 0.3, 0.3, 0, pale, Quality.MINIMAL);
                    if (t % 5 == 1) fx.sound(Sound.ENTITY_WOLF_STEP, at, 1.0f, 1.3f);
                    if (t % 9 == 4) fx.sound(Sound.ENTITY_WOLF_PANT, at, 0.6f, 1.2f);
                })
                // ---- into the stone
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed);
                    Location hit = g.clone().add(0, 0.7, 0);
                    fx.sound(Sound.ENTITY_WOLF_GROWL, g, 1.0f, 1.5f);
                    fx.sound(Sound.ENTITY_PLAYER_ATTACK_CRIT, g, 0.9f, 0.8f);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_BREAK, g, 0.7f, 1.3f);
                    Vfx.flash(fx, STAR, hit, Quality.REDUCED, 4.2f, 4);
                    Vfx.shockwave(fx, SHOCK, g.clone().add(0, 0.06, 0), Quality.MINIMAL, 0.8f, 8.5f, 9);
                    // three claw marks
                    for (int i = -1; i <= 1; i++) {
                        float off = i * 0.55f;
                        float yawS = (float) Math.atan2(-f.getX(), -f.getZ()) + 0.5f;
                        Actor s = fx.sprite(SLASH, g.clone().add(0, 0.08, 0), Quality.MINIMAL, Display.Billboard.FIXED, 8, 1, (age, m) ->
                                m.rotateY(yawS).translate(off, 0, 0.6f - age * 0.12f).scale(1.1f, 1, 3.6f));
                        Vfx.dissolve(s, SLASH, 8, 4);
                    }
                    Vfx.fountain(fx, ORB, hit, Quality.MINIMAL, q(ctx, 10, 5, 3), 0.20f, 0.26f, 0.5f, 14, rnd);
                    fx.particle(Particle.DUST, hit, q(ctx, 20, 10, 6), 0.7, 0.6, 0.7, 0, pale, Quality.MINIMAL);
                })
                .at(Stage.AFTERMATH, 1, Quality.REDUCED, (ctx, t) ->
                        Vfx.embers(w(ctx), ORB, g.clone().add(0, 0.3, 0), Quality.REDUCED, q(ctx, 6, 3, 0), 1.6f, 2.0f, GONE - 2, new Random(seed + 2)))
                .build();
    }
}
