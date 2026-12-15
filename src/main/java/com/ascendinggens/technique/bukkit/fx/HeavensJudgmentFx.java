package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxContext;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.bukkit.Actor;
import com.ascendinggens.fx.bukkit.Vfx;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.technique.bukkit.TechniqueCast;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;

import java.util.Random;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Heaven's Judgment: three wheels open one above the other, each wider and higher, each to a bell; heaven takes aim,
 * marks the ground with six lesser verdicts, and the sentence falls through all three wheels as one beam.
 *
 * <ol>
 *   <li><b>ANTICIPATION (34)</b> a mark burns onto the ground and a thread of light ties it to the sky. The sun wheel
 *   opens low, the middle wheel above it, the crown wheel highest, turning against each other. Three bell strokes,
 *   each lower.</li>
 *   <li><b>MANIFESTATION (16)</b> a star swells in the crown. Six bolts stab the rim of the mark, quickening; the
 *   wheels draw in. Then light drops from wheel to wheel.</li>
 *   <li><b>IMPACT (18)</b> the beam: a white core in a gold sheath from the crown to the ground, held, shaking, rings
 *   of light running down it. The wheels flare; shockwaves, cracks and debris leave the mark.</li>
 *   <li><b>AFTERMATH (32)</b> the beam thins to a thread and lets go. The wheels close from the lowest up, gold dust
 *   falls, the cracks cool.</li>
 * </ol>
 *
 * Presentation only: the cast is immutable and nothing here changes the world or pays anything.
 */
public final class HeavensJudgmentFx {
    private HeavensJudgmentFx() {}

    static final int ANTICIPATION = 34, MANIFESTATION = 16, IMPACT = 18, AFTERMATH = 32;
    private static final int STRIKE = ANTICIPATION + MANIFESTATION;
    /** When each wheel opens (ticks from the start) and how long after the strike it closes. */
    private static final int[] OPEN = {4, 13, 22}, CLOSE = {IMPACT + 4, IMPACT + 9, IMPACT + 14};

    private static final String SUN = "vfx.circle.judgment_sun", WHEEL = "vfx.circle.judgment_wheel", CROWN = "vfx.circle.judgment_crown",
            MARK = "vfx.circle.seal_gold", BEAM = "vfx.beam.pillar_gold", CORE = "vfx.beam.pillar_white", BOLT = "vfx.beam.bolt_gold",
            SHOCK = "vfx.ring.shock_gold", SHOCK_WHITE = "vfx.ring.shock_white", SOFT = "vfx.ring.soft_gold", STAR = "vfx.flash.star_gold",
            STAR_WHITE = "vfx.flash.star_white", BURST = "vfx.flash.burst_gold", ORB = "vfx.mote.orb_gold", ORB_WHITE = "vfx.mote.orb_white",
            STREAK = "vfx.streak.ground_gold", CRACK = "vfx.decal.crack_gold", DUST_RING = "vfx.ring.dust", PUFF = "vfx.cloud.puff_dust";
    private static final String[] WHEELS = {SUN, WHEEL, CROWN};

    public static Choreography create(TechniqueCast cast) {
        int stage = Math.max(0, Math.min(3, cast.stage()));
        float k = 1 + 0.08f * stage;
        Location g = Vfx.ground(cast.target());
        long seed = cast.target().getBlockX() * 17L + cast.target().getBlockZ() * 59L + stage;
        float[] height = {6.0f * k, 10.5f * k, 16.0f * k}, size = {6.5f * k, 11f * k, 17f * k};
        float top = height[2];
        Particle.DustOptions gold = dust(0xFFD95E, 1.2f), white = dust(0xFFF8E0, 1.0f);

        Choreography.Builder b = Choreography.builder("heavens_judgment")
                .stage(Stage.ANTICIPATION, ANTICIPATION)
                .stage(Stage.MANIFESTATION, MANIFESTATION)
                .stage(Stage.IMPACT, IMPACT)
                .stage(Stage.AFTERMATH, AFTERMATH);

        // ---------------------------------------------------------------- 1. the mark and the three wheels
        b.at(Stage.ANTICIPATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_BELL_USE, g, 1.6f, 0.75f);
            fx.sound(Sound.BLOCK_BEACON_AMBIENT, g, 1.4f, 0.6f);
            int life = STRIKE + IMPACT + 6;
            Curve mark = Curve.from(0.4).to(8, 9.0 * k, Ease.OUT_BACK).to(STRIKE - 5, 9.0 * k).to(STRIKE - 1, 7.0 * k, Ease.IN_OUT_SINE)
                    .to(STRIKE + 3, 12.5 * k, Ease.OUT_EXPO).build();
            Vfx.disc(fx, MARK, g.clone().add(0, 0.04, 0), Quality.MINIMAL, life, mark, 1.4f, 0);
            // the thread heaven takes aim along
            Curve len = Curve.from(0.2).to(10, top, Ease.OUT_CUBIC).build();
            Actor thread = fx.sprite(CORE, g, Quality.MINIMAL, Display.Billboard.FIXED, STRIKE, 2, (age, m) -> {
                float l = len.f(age), wd = 0.42f + 0.12f * (float) Math.sin(age * 1.3f);
                m.translate(0, top - l, 0).scale(wd, l, wd);
            });
            Vfx.dissolve(thread, CORE, STRIKE, 3);
            Vfx.risingMotes(fx, ORB, g.clone().add(0, 0.2, 0), Quality.REDUCED, q(ctx, 16, 8, 0), 6.5f * k, height[0], ANTICIPATION, 16, new Random(seed));
        });
        for (int i = 0; i < 3; i++) {
            int n = i;
            b.at(Stage.ANTICIPATION, OPEN[n], (ctx, t) -> {
                WorldFx fx = w(ctx);
                Location at = g.clone().add(0, height[n], 0);
                int strike = STRIKE - OPEN[n], life = strike + CLOSE[n] + 8;
                float s = size[n];
                Curve c = Curve.from(0.3).to(7, s, Ease.OUT_BACK).to(strike - 7, s).to(strike - 1, s * 0.8, Ease.IN_OUT_SINE)
                        .to(strike + 3, s * 1.2, Ease.OUT_EXPO).to(strike + IMPACT, s * 1.05, Ease.IN_OUT_SINE)
                        .to(life, s * 0.5, Ease.IN_QUAD).build();
                Vfx.sky(fx, WHEELS[n], at, Quality.MINIMAL, life, c, (n % 2 == 0 ? 1 : -1) * (2.4f - 0.5f * n), n * 20);
                Vfx.shockwave(fx, SHOCK, at.clone().add(0, -0.05, 0), Quality.REDUCED, s * 0.3f, s * 1.35f, 9, true);
                Vfx.flash(fx, STAR, at, Quality.REDUCED, 3 + 1.5f * n, 5);
                // three strokes of the bell, each lower
                fx.sound(Sound.BLOCK_BELL_USE, g, 1.8f, 0.95f - 0.2f * n);
                fx.sound(Sound.BLOCK_BELL_RESONATE, g, 1.0f, 1.2f - 0.25f * n);
                fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, at, 1.0f, 1.5f - 0.3f * n);
                if (n == 2) fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, at, 0.5f, 0.6f);
                fx.particle(Particle.END_ROD, at, q(ctx, 14, 7, 3), s * 0.22, 0.05, s * 0.22, 0.03, null, Quality.MINIMAL);
            });
        }
        b.during(Stage.ANTICIPATION, 6, ANTICIPATION - 1, 3, Quality.REDUCED, (ctx, t) ->
                w(ctx).particle(Particle.DUST, g.clone().add(0, top * 0.5, 0), q(ctx, 4, 2, 0), 0.15, top * 0.3, 0.15, 0, gold, Quality.REDUCED));

        // ---------------------------------------------------------------- 2. the charge and the six verdicts
        b.at(Stage.MANIFESTATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Location crown = g.clone().add(0, top, 0);
            fx.sound(Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, g, 1.4f, 0.6f);
            fx.sound(Sound.BLOCK_BEACON_ACTIVATE, crown, 1.4f, 1.3f);
            Curve c = Curve.from(0.4).to(MANIFESTATION - 3, 5.5 * k, Ease.IN_QUAD).to(MANIFESTATION, 2.0, Ease.IN_QUAD).build();
            Vfx.billboard(fx, ORB_WHITE, crown.clone().add(0, -0.4, 0), Quality.MINIMAL, MANIFESTATION, c);
        });
        int[] verdict = {0, 3, 6, 8, 10, 12};            // quickening
        for (int i = 0; i < verdict.length; i++) {
            int n = i;
            b.at(Stage.MANIFESTATION, verdict[n], Quality.REDUCED, (ctx, t) -> {
                WorldFx fx = w(ctx);
                double ang = Math.PI * 2 * ((n * 5) % 6) / 6.0 + 0.3;          // a star's order, not round the clock
                float r = 4.2f * k;
                Location foot = g.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                float h = height[0];
                Actor bolt = fx.sprite(BOLT, foot, Quality.REDUCED, Display.Billboard.FIXED, 5, 1, (age, m) -> {
                    float wd = age < 2 ? 2.6f : 2.6f * (1 - (age - 2) / 3f);
                    m.rotateY(n * 1.3f).scale(Math.max(0.05f, wd), h, Math.max(0.05f, wd));
                });
                Vfx.dissolve(bolt, BOLT, 5, 3);
                Vfx.flash(fx, STAR, foot.clone().add(0, 0.4, 0), Quality.FULL, 2.4f, 4);
                Vfx.shockwave(fx, SOFT, foot.clone().add(0, 0.06, 0), Quality.REDUCED, 0.4f, 3.2f, 7);
                fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, foot, 0.5f, 1.5f + 0.08f * n);
                fx.sound(Sound.BLOCK_AMETHYST_BLOCK_HIT, foot, 1.0f, 0.7f + 0.1f * n);
                fx.particle(Particle.ELECTRIC_SPARK, foot.clone().add(0, 0.3, 0), q(ctx, 8, 4, 0), 0.2, 0.2, 0.2, 0.3, null, Quality.REDUCED);
            });
        }
        // the light drops from wheel to wheel
        for (int i = 2; i >= 0; i--) {
            int n = i;
            b.at(Stage.MANIFESTATION, MANIFESTATION - 1 - 2 * n, (ctx, t) -> {
                WorldFx fx = w(ctx);
                Location at = g.clone().add(0, height[n] - 0.1, 0);
                Vfx.shockwave(fx, SHOCK_WHITE, at, Quality.MINIMAL, size[n] * 0.25f, size[n] * 1.5f, 8, true);
                fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, at, 1.2f, 0.8f + 0.5f * (2 - n));
            });
        }

        // ---------------------------------------------------------------- 3. the sentence
        b.at(Stage.IMPACT, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Random rnd = new Random(seed + 1);
            fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, g, 2.0f, 0.75f);
            fx.sound(Sound.ITEM_TRIDENT_THUNDER, g, 1.4f, 0.7f);
            fx.sound(Sound.ENTITY_GENERIC_EXPLODE, g, 1.3f, 0.6f);
            fx.sound(Sound.BLOCK_BELL_RESONATE, g, 1.6f, 0.5f);
            beam(fx, BEAM, g, top + 2.5f, 8.0f * k, IMPACT + 10, 0.9f);
            beam(fx, CORE, g, top + 2.5f, 4.2f * k, IMPACT + 12, 2.3f);
            Vfx.flash(fx, STAR_WHITE, g.clone().add(0, 1.6, 0), Quality.MINIMAL, 15 * k, 5);
            fx.flash(g.clone().add(0, 1.2, 0), Color.fromRGB(0xFFF4C8));
            Vfx.shockwave(fx, SHOCK_WHITE, g.clone().add(0, 0.14, 0), Quality.MINIMAL, 2f, 27 * k, 12);
            Curve burst = Curve.from(3).to(8, 17 * k, Ease.OUT_EXPO).build();
            Actor bu = fx.sprite(BURST, g.clone().add(0, 0.3, 0), Quality.REDUCED, Display.Billboard.FIXED, 8, 1, (age, m) -> {
                float s = burst.f(age);
                m.scale(s, 1, s);
            });
            Vfx.dissolve(bu, BURST, 8, 4);
            Vfx.disc(fx, CRACK, g.clone().add(0, 0.03, 0), Quality.REDUCED, IMPACT + AFTERMATH - 2,
                    Curve.from(4).to(5, 13 * k, Ease.OUT_EXPO).build(), 0, rnd.nextInt(360));
            Vfx.streaks(fx, STREAK, g.clone().add(0, 0.08, 0), Quality.REDUCED, q(ctx, 12, 6, 0), 1.5f, 12f * k, 5.5f, 11, rnd);
            Vfx.debris(fx, g, Quality.REDUCED, Vfx.debrisPalette(g, 2), q(ctx, 12, 6, 0), 4.5f, 0.6f, 24, rnd);
            for (int i = 0; i < q(ctx, 7, 4, 0); i++) {
                double ang = Math.PI * 2 * i / 7.0 + rnd.nextDouble();
                float r = 2.5f + rnd.nextFloat() * 2.5f, s = 1.8f + rnd.nextFloat() * 1.4f;
                Curve c = Curve.from(0.4).to(6, s, Ease.OUT_QUAD).to(22, s * 1.4).build();
                Location at = g.clone().add(Math.cos(ang) * r, 0.7, Math.sin(ang) * r);
                Actor p = fx.sprite(PUFF, at, Quality.REDUCED, Display.Billboard.CENTER, 22, 2, (age, m) ->
                        m.translate((float) Math.cos(ang) * age * 0.08f, age * 0.035f, (float) Math.sin(ang) * age * 0.08f).scale(c.f(age)));
                Vfx.dissolve(p, PUFF, 22, 10);
            }
            fx.particle(Particle.END_ROD, g.clone().add(0, 1.0, 0), q(ctx, 60, 30, 10), 0.6, 0.6, 0.6, 0.45, null, Quality.MINIMAL);
            fx.particle(Particle.FIREWORK, g.clone().add(0, 0.6, 0), q(ctx, 40, 20, 0), 0.5, 0.3, 0.5, 0.3, null, Quality.REDUCED);
            fx.particle(Particle.DUST, g.clone().add(0, top * 0.5, 0), q(ctx, 40, 20, 8), 1.0, top * 0.3, 1.0, 0, white, Quality.MINIMAL);
        });
        b.at(Stage.IMPACT, 2, (ctx, t) -> Vfx.shockwave(w(ctx), SHOCK, g.clone().add(0, 0.1, 0), Quality.MINIMAL, 2f, 20 * k, 14));
        b.at(Stage.IMPACT, 3, (ctx, t) -> Vfx.shockwave(w(ctx), DUST_RING, g.clone().add(0, 0.2, 0), Quality.REDUCED, 3f, 17 * k, 20));
        // rings of light running down the beam while it holds
        b.during(Stage.IMPACT, 1, IMPACT - 3, 2, Quality.REDUCED, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Curve y = Curve.from(top).to(7, 0.3, Ease.IN_QUAD).build();
            Curve s = Curve.from(6.5 * k).to(7, 11 * k).build();
            Actor r = fx.sprite(SOFT, g, Quality.REDUCED, Display.Billboard.FIXED, 7, 1, (age, m) ->
                    m.translate(0, y.f(age), 0).scale(s.f(age), -1, s.f(age)));
            Vfx.dissolve(r, SOFT, 7, 3);
            fx.particle(Particle.ELECTRIC_SPARK, g.clone().add(0, 1.0, 0), q(ctx, 10, 5, 0), 1.6, 0.6, 1.6, 0.4, null, Quality.REDUCED);
            fx.particle(Particle.DUST, g.clone().add(0, top * 0.5, 0), q(ctx, 10, 5, 0), 1.2, top * 0.3, 1.2, 0, gold, Quality.REDUCED);
        });
        b.during(Stage.IMPACT, 3, IMPACT - 1, 4, Quality.MINIMAL, (ctx, t) ->
                w(ctx).sound(Sound.BLOCK_BEACON_AMBIENT, g, 1.6f, 1.6f + 0.02f * t));

        // ---------------------------------------------------------------- 4. heaven lets go
        b.at(Stage.AFTERMATH, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_BEACON_DEACTIVATE, g, 1.4f, 0.8f);
            fx.sound(Sound.BLOCK_BELL_RESONATE, g, 1.2f, 0.8f);
            Vfx.embers(fx, ORB, g.clone().add(0, 0.3, 0), Quality.REDUCED, q(ctx, 16, 8, 0), 6f * k, 7, AFTERMATH - 3, new Random(seed + 2));
        });
        for (int i = 0; i < 3; i++) {
            int n = i;
            b.at(Stage.AFTERMATH, CLOSE[n] - IMPACT + 1, (ctx, t) -> {
                WorldFx fx = w(ctx);
                Location at = g.clone().add(0, height[n], 0);
                fx.particle(Particle.DUST, at, q(ctx, 24, 12, 4), size[n] * 0.3, 0.1, size[n] * 0.3, 0, gold, Quality.MINIMAL);
                fx.particle(Particle.END_ROD, at, q(ctx, 10, 5, 0), size[n] * 0.25, 0.1, size[n] * 0.25, 0.01, null, Quality.REDUCED);
                fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, at, 1.4f, 0.6f + 0.2f * n);
            });
        }
        b.during(Stage.AFTERMATH, 2, AFTERMATH - 8, 3, Quality.REDUCED, (ctx, t) ->
                w(ctx).particle(Particle.DUST, g.clone().add(0, top * 0.4, 0), q(ctx, 6, 3, 0), 3.0, top * 0.3, 3.0, 0, gold, Quality.REDUCED));
        return b.build();
    }

    /**
     * The beam: it falls from the sky to the ground in two ticks, holds at full width, shaking, through the impact,
     * then thins to nothing.
     */
    private static void beam(WorldFx fx, String asset, Location g, float top, float width, int life, float shake) {
        Curve len = Curve.from(top * 0.15).to(2, top, Ease.OUT_QUAD).build();
        Curve wd = Curve.from(width * 0.5).to(2, width * 1.25, Ease.OUT_QUAD).to(5, width).to(IMPACT - 2, width * 0.9)
                .to(life, 0.05, Ease.IN_QUAD).build();
        Actor a = fx.sprite(asset, g, Quality.MINIMAL, Display.Billboard.FIXED, life, 1, (age, m) -> {
            float l = len.f(age), w = wd.f(age) * 4 * (1 + 0.07f * (float) Math.sin(age * shake * 2.1f));
            m.translate(0, top - l, 0).rotateY(age * 0.12f * shake).scale(w, l, w);
        });
        Vfx.dissolve(a, asset, life, 6);
    }
}
