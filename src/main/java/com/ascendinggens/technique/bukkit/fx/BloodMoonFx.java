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
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;

import java.util.List;
import java.util.Random;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Blood Moon (the hoe's charge): the moon rises red behind the field.
 *
 * <ol>
 *   <li><b>ANTICIPATION (20)</b> a crimson seal spreads under the crops, red mist lifts, a low bell.</li>
 *   <li><b>MANIFESTATION (46)</b> the moon climbs out of the ground behind the field, growing, a wheel of rays
 *   turning slowly behind it; motes are drawn up off the field towards it.</li>
 *   <li><b>IMPACT (14)</b> at its height the moon swells once and a crimson wave crosses the field; blood-red flames
 *   stand up along the seal.</li>
 *   <li><b>AFTERMATH (40)</b> the moon hangs, then thins away; embers.</li>
 * </ol>
 */
public final class BloodMoonFx {
    private BloodMoonFx() {}

    static final int ANTICIPATION = 20, MANIFESTATION = 46, IMPACT = 14, AFTERMATH = 40;

    private static final String MOON = "vfx.sky.moon_blood", SEAL = "vfx.circle.seal_blood", RAYS_LONG = "vfx.sky.rays_blood_long", RAYS_SHORT = "vfx.sky.rays_blood_short", SHOCK = "vfx.ring.shock_blood",
            SOFT = "vfx.ring.soft_blood", STAR = "vfx.flash.star_blood", ORB = "vfx.mote.orb_blood", FLAME = "vfx.flame.spirit_blood",
            STREAK = "vfx.streak.ground_blood";

    public static Choreography create(TechniqueCast cast) {
        int stage = Math.max(0, Math.min(3, cast.stage()));
        float k = 1 + 0.08f * stage;
        Location g = Vfx.ground(cast.target());
        long seed = cast.target().getBlockX() * 29L + cast.target().getBlockZ() * 43L + stage;
        // the moon stands behind the field as the farmer sees it
        double fxx = cast.facing().getX(), fzz = cast.facing().getZ(), fl = Math.max(1e-6, Math.hypot(fxx, fzz));
        Location base = g.clone().add(fxx / fl * 8, 0, fzz / fl * 8);
        float yaw = (float) Math.toDegrees(Math.atan2(-fxx, -fzz));
        float apex = 13.5f * k, size = 10.5f * k;
        int life = MANIFESTATION + IMPACT + AFTERMATH - 2;
        Curve rise = Curve.from(-size * 0.45).to(MANIFESTATION, apex, Ease.OUT_CUBIC).to(life, apex + 1.2).build();
        Curve grow = Curve.from(size * 0.55).to(MANIFESTATION, size, Ease.OUT_QUAD).to(MANIFESTATION + 4, size * 1.22, Ease.OUT_BACK)
                .to(MANIFESTATION + IMPACT, size * 1.05, Ease.IN_OUT_SINE).to(life - 14, size).to(life, size * 0.6, Ease.IN_QUAD).build();
        Particle.DustOptions red = dust(0xCC1A30, 1.3f), pale = dust(0xFF7068, 1.0f);

        return Choreography.builder("harvest_moon")
                .stage(Stage.ANTICIPATION, ANTICIPATION)
                .stage(Stage.MANIFESTATION, MANIFESTATION)
                .stage(Stage.IMPACT, IMPACT)
                .stage(Stage.AFTERMATH, AFTERMATH)

                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BELL_USE, g, 1.4f, 0.5f);
                    fx.sound(Sound.BLOCK_BELL_RESONATE, g, 1.2f, 0.6f);
                    fx.sound(Sound.AMBIENT_CAVE, g, 0.8f, 0.6f);
                    int own = ANTICIPATION + MANIFESTATION + IMPACT + 12;
                    Curve s = Curve.from(0.4).to(12, 6 * k, Ease.OUT_BACK).to(ANTICIPATION + MANIFESTATION, 6 * k)
                            .to(ANTICIPATION + MANIFESTATION + 4, 7 * k, Ease.OUT_EXPO).build();
                    Vfx.disc(fx, SEAL, g.clone().add(0, 0.04, 0), Quality.MINIMAL, own, s, 0.9f, 0);
                })
                .during(Stage.ANTICIPATION, 2, ANTICIPATION - 1, 3, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, g.clone().add(0, 0.5, 0), q(ctx, 10, 5, 2), 3.5, 0.4, 3.5, 0, red, Quality.MINIMAL))

                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BEACON_AMBIENT, base, 1.6f, 0.5f);
                    fx.sound(Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, base, 1.0f, 0.5f);
                    // the glory behind it: two layers of rays swaying against each other (billboards: the sway is in the
                    // viewer's plane; kept small, an upright sprite turned far on its side loses its light)
                    Location behind = base.clone().add(fxx / fl * 0.6, 0, fzz / fl * 0.6);
                    Actor rl = fx.sprite(RAYS_LONG, behind, Quality.REDUCED, Display.Billboard.CENTER, life, 2, (age, m) ->
                            m.translate(0, rise.f(age), 0).rotateZ(0.22f * (float) Math.sin(age * 0.045f)).scale(grow.f(age) * 2.5f));
                    Vfx.dissolve(rl, RAYS_LONG, life, 14);
                    Actor rs = fx.sprite(RAYS_SHORT, behind, Quality.REDUCED, Display.Billboard.CENTER, life, 2, (age, m) ->
                            m.translate(0, rise.f(age), 0).rotateZ(-0.22f * (float) Math.sin(age * 0.045f)).scale(grow.f(age) * 2.5f));
                    Vfx.dissolve(rs, RAYS_SHORT, life, 14);
                    Actor moon = fx.sprite(MOON, base, Quality.MINIMAL, Display.Billboard.CENTER, life, 2, (age, m) ->
                            m.translate(0, rise.f(age), 0).scale(grow.f(age)));
                    Vfx.dissolve(moon, MOON, life, 14);
                    Vfx.risingMotes(fx, ORB, g.clone().add(0, 0.2, 0), Quality.REDUCED, q(ctx, 18, 9, 0), 8f * k, 7f, MANIFESTATION, 24, new Random(seed));
                })
                .during(Stage.MANIFESTATION, 0, MANIFESTATION - 1, 4, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.particle(Particle.DUST, g.clone().add(0, 2.5, 0), q(ctx, 10, 5, 2), 4.5, 2.0, 4.5, 0, t % 8 == 0 ? pale : red, Quality.MINIMAL);
                    fx.particle(Particle.CRIMSON_SPORE, g.clone().add(0, 1.5, 0), q(ctx, 8, 4, 0), 4.0, 1.5, 4.0, 0, null, Quality.REDUCED);
                })
                .during(Stage.MANIFESTATION, 6, MANIFESTATION - 1, 12, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).sound(Sound.BLOCK_NOTE_BLOCK_BASEDRUM, g, 1.2f, 0.5f + t * 0.004f))

                .at(Stage.IMPACT, 0, (ctx, t) -> w(ctx).sound(Sound.BLOCK_BELL_RESONATE, g, 1.8f, 0.5f))
                .at(Stage.IMPACT, 2, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed + 1);
                    Location moon = base.clone().add(0, apex, 0);
                    fx.sound(Sound.ENTITY_RAVAGER_ROAR, g, 0.6f, 0.5f);
                    fx.sound(Sound.BLOCK_BEACON_ACTIVATE, g, 1.4f, 0.6f);
                    fx.sound(Sound.ENTITY_GENERIC_EXPLODE, g, 0.7f, 0.6f);
                    Vfx.flash(fx, STAR, moon, Quality.REDUCED, 14 * k, 5);
                    Vfx.shockwave(fx, SHOCK, g.clone().add(0, -0.35, 0), Quality.MINIMAL, 2f, 27 * k, 14);   // between the rows: the farmer's eyes are just above the crops
                    Vfx.shockwave(fx, SOFT, g.clone().add(0, -0.38, 0), Quality.REDUCED, 1f, 17 * k, 18);
                    Vfx.streaks(fx, STREAK, g.clone().add(0, -0.4, 0), Quality.REDUCED, q(ctx, 12, 6, 0), 1.5f, 12f * k, 5f, 12, rnd);
                    int flames = q(ctx, 12, 7, 0);
                    for (int i = 0; i < flames; i++) {
                        float ang = (float) (Math.PI * 2 * i / flames), r = 5.4f * k, s = 1.6f + rnd.nextFloat() * 1.2f;
                        int own = 26 + rnd.nextInt(10), delay = i % 3;
                        if (Vfx.crosses(cast.caster(), g, ang, r, r, 2.6f)) continue;
                        Curve c = Curve.from(0.05).to(delay, 0.05).to(delay + 4, s, Ease.OUT_BACK).to(own * 0.7, s).to(own, 0.05, Ease.IN_QUAD).build();
                        fx.sprite(FLAME, g, Quality.REDUCED, Display.Billboard.FIXED, own, 3, (age, m) ->
                                m.translate((float) Math.cos(ang) * r, 0.05f, (float) Math.sin(ang) * r).scale(c.f(age)).translate(0, 0.5f, 0));
                    }
                    fx.particle(Particle.DUST, g.clone().add(0, 0.8, 0), q(ctx, 60, 30, 10), 5.0, 0.6, 5.0, 0, red, Quality.MINIMAL);
                })

                .at(Stage.AFTERMATH, 0, (ctx, t) ->
                        Vfx.embers(w(ctx), ORB, g.clone().add(0, 0.3, 0), Quality.REDUCED, q(ctx, 14, 7, 0), 7f * k, 6, AFTERMATH - 4, new Random(seed + 2)))
                .during(Stage.AFTERMATH, 0, AFTERMATH - 12, 5, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, g.clone().add(0, 1.5, 0), q(ctx, 8, 4, 2), 4.5, 1.2, 4.5, 0, red, Quality.MINIMAL))
                .at(Stage.AFTERMATH, AFTERMATH - 14, (ctx, t) -> w(ctx).sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, g, 1.2f, 0.5f))
                .build();
    }
}
