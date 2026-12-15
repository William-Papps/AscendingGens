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
 * Void Devourer: a hole opens in the air and eats.
 *
 * <ol>
 *   <li><b>ANTICIPATION (26)</b> the light is pulled the wrong way: rings close in on a point above the mine, a seal
 *   darkens the ground, a speck of black trembles there. A heartbeat.</li>
 *   <li><b>MANIFESTATION (50)</b> the speck opens into a singularity inside a tilted disc of light that winds into it.
 *   Blocks of the mine lift off and spiral in, shrinking; slivers of light follow them. The heartbeat quickens.</li>
 *   <li><b>IMPACT (12)</b> everything collapses into the point in four ticks. Two ticks of nothing. Then it gives
 *   back: a violet shockwave on the ground, a ring in the air, debris thrown out.</li>
 *   <li><b>AFTERMATH (26)</b> violet embers, a cracked seal cooling.</li>
 * </ol>
 *
 * The blocks are display entities made from the blocks' own look; nothing in the world is touched.
 */
public final class VoidDevourerFx {
    private VoidDevourerFx() {}

    static final int ANTICIPATION = 26, MANIFESTATION = 50, IMPACT = 12, AFTERMATH = 26;
    private static final int COLLAPSE = 4, RELEASE = 6;

    private static final String HOLE = "vfx.void.hole", DISC = "vfx.void.accretion", SEAL = "vfx.circle.seal_void", SOFT = "vfx.ring.soft_violet",
            SHOCK = "vfx.ring.shock_violet", SHOCK_WHITE = "vfx.ring.shock_white", STAR = "vfx.flash.star_violet", BURST = "vfx.flash.burst_violet",
            SHARD = "vfx.mote.shard_violet", ORB = "vfx.mote.orb_violet", CRACK = "vfx.decal.crack_violet", STREAK = "vfx.streak.ground_violet";

    public static Choreography create(TechniqueCast cast) {
        int stage = Math.max(0, Math.min(3, cast.stage()));
        float k = 1 + 0.08f * stage;
        Location g = Vfx.ground(cast.target());
        float h = 5.5f * k;
        Location c = g.clone().add(0, h, 0);
        long seed = cast.target().getBlockX() * 23L + cast.target().getBlockZ() * 61L + stage;
        int open = MANIFESTATION + COLLAPSE;                 // how long the singularity stays open
        Particle.DustOptions violet = dust(0x9440F4, 1.2f), dark = dust(0x1A0838, 1.6f);

        return Choreography.builder("void_devourer")
                .stage(Stage.ANTICIPATION, ANTICIPATION)
                .stage(Stage.MANIFESTATION, MANIFESTATION)
                .stage(Stage.IMPACT, IMPACT)
                .stage(Stage.AFTERMATH, AFTERMATH)

                // ---------------------------------------------------------------- 1. the light goes the wrong way
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_PORTAL_AMBIENT, c, 1.2f, 0.5f);
                    fx.sound(Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, c, 1.0f, 0.5f);
                    int life = ANTICIPATION + open + 2;
                    Curve s = Curve.from(0.5).to(10, 7.5 * k, Ease.OUT_CUBIC).to(ANTICIPATION + MANIFESTATION, 7.5 * k)
                            .to(life, 0.3, Ease.IN_EXPO).build();
                    Vfx.disc(fx, SEAL, g.clone().add(0, 0.04, 0), Quality.MINIMAL, life, s, -2.6f, 0);
                    // the speck
                    Curve speck = Curve.from(0.05).to(ANTICIPATION, 0.9, Ease.IN_QUAD).build();
                    Actor a = fx.sprite(HOLE, c, Quality.MINIMAL, Display.Billboard.CENTER, ANTICIPATION, 1, (age, m) ->
                            m.scale(speck.f(age) * (1 + 0.25f * (float) Math.sin(age * 2.9f))));
                    if (a == null) return;
                })
                .during(Stage.ANTICIPATION, 0, ANTICIPATION - 8, 6, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    // a ring closing in on the point, in the air and on the ground
                    Curve in = Curve.from(13 * k).to(9, 0.6, Ease.IN_QUAD).build();
                    Actor a = fx.sprite(SOFT, c, Quality.MINIMAL, Display.Billboard.FIXED, 9, 1, (age, m) -> m.scale(in.f(age), -1, in.f(age)));
                    Vfx.dissolve(a, SOFT, 9, 2);
                    Actor b = fx.sprite(SOFT, g.clone().add(0, 0.06, 0), Quality.REDUCED, Display.Billboard.FIXED, 9, 1, (age, m) -> m.scale(in.f(age), 1, in.f(age)));
                    Vfx.dissolve(b, SOFT, 9, 2);
                    fx.sound(Sound.ENTITY_WARDEN_HEARTBEAT, c, 1.6f, 0.7f + t * 0.02f);
                    fx.particle(Particle.REVERSE_PORTAL, c, q(ctx, 20, 10, 4), 2.5, 2.5, 2.5, 0.02, null, Quality.MINIMAL);
                })

                // ---------------------------------------------------------------- 2. it opens and eats
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_END_PORTAL_FRAME_FILL, c, 1.4f, 0.5f);
                    fx.sound(Sound.ENTITY_ENDERMAN_TELEPORT, c, 1.0f, 0.5f);
                    fx.sound(Sound.BLOCK_BEACON_AMBIENT, c, 1.6f, 0.5f);
                    Curve hole = Curve.from(0.9).to(9, 4.0 * k, Ease.OUT_BACK).to(MANIFESTATION, 4.4 * k).to(open, 0.05, Ease.IN_EXPO).build();
                    fx.sprite(HOLE, c, Quality.MINIMAL, Display.Billboard.CENTER, open, 1, (age, m) ->
                            m.scale(hole.f(age) * (1 + 0.035f * (float) Math.sin(age * 1.7f))));
                    Curve disc = Curve.from(1).to(12, 13.5 * k, Ease.OUT_CUBIC).to(MANIFESTATION, 14.5 * k).to(open, 0.2, Ease.IN_EXPO).build();
                    // seen from above and from below: two discs back to back, tilted towards the caster
                    float yaw = (float) Math.toDegrees(Math.atan2(-cast.facing().getX(), -cast.facing().getZ()));
                    Actor top = fx.sprite(DISC, c, Quality.MINIMAL, Display.Billboard.FIXED, open, 1, (age, m) -> {
                        float s = disc.f(age);
                        m.rotateY((float) Math.toRadians(yaw)).rotateX((float) Math.toRadians(24)).rotateY(age * 0.19f).scale(s, 1, s);
                    });
                    Actor under = fx.sprite(DISC, c, Quality.REDUCED, Display.Billboard.FIXED, open, 1, (age, m) -> {
                        float s = disc.f(age);
                        m.rotateY((float) Math.toRadians(yaw)).rotateX((float) Math.toRadians(24)).rotateY(age * 0.19f).translate(0, -0.02f, 0).scale(s, -1, s);
                    });
                    if (top == null || under == null) return;
                    Vfx.flash(fx, STAR, c, Quality.REDUCED, 5, 4);
                })
                .during(Stage.MANIFESTATION, 2, MANIFESTATION - 12, 3, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed + t);
                    List<BlockData> palette = Vfx.debrisPalette(g, 3);
                    int left = MANIFESTATION + COLLAPSE - (2 + t);
                    for (int i = 0; i < q(ctx, 3, 1, 0); i++) swallow(fx, g, h, palette.get(rnd.nextInt(palette.size())), Math.min(left, 20 + rnd.nextInt(10)), k, rnd);
                    for (int i = 0; i < q(ctx, 2, 1, 0); i++) sliver(fx, c, Math.min(left, 12 + rnd.nextInt(6)), k, rnd);
                    fx.particle(Particle.REVERSE_PORTAL, c, q(ctx, 16, 8, 0), 3.0, 2.0, 3.0, 0.03, null, Quality.REDUCED);
                    fx.particle(Particle.DUST, g.clone().add(0, 0.6, 0), q(ctx, 5, 2, 0), 3.5, 0.3, 3.5, 0, dark, Quality.REDUCED);
                })
                .during(Stage.MANIFESTATION, 4, MANIFESTATION - 10, 9, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Curve in = Curve.from(17 * k).to(10, 2.0, Ease.IN_QUAD).build();
                    Actor b = fx.sprite(SOFT, g.clone().add(0, 0.06, 0), Quality.REDUCED, Display.Billboard.FIXED, 10, 1, (age, m) -> m.scale(in.f(age), 1, in.f(age)));
                    Vfx.dissolve(b, SOFT, 10, 2);
                })
                // the heartbeat quickens
                .at(Stage.MANIFESTATION, 6, (ctx, t) -> w(ctx).sound(Sound.ENTITY_WARDEN_HEARTBEAT, c, 2.0f, 0.8f))
                .at(Stage.MANIFESTATION, 16, (ctx, t) -> w(ctx).sound(Sound.ENTITY_WARDEN_HEARTBEAT, c, 2.0f, 0.9f))
                .at(Stage.MANIFESTATION, 24, (ctx, t) -> w(ctx).sound(Sound.ENTITY_WARDEN_HEARTBEAT, c, 2.0f, 1.0f))
                .at(Stage.MANIFESTATION, 31, (ctx, t) -> w(ctx).sound(Sound.ENTITY_WARDEN_HEARTBEAT, c, 2.0f, 1.1f))
                .at(Stage.MANIFESTATION, 37, (ctx, t) -> w(ctx).sound(Sound.ENTITY_WARDEN_HEARTBEAT, c, 2.0f, 1.25f))
                .at(Stage.MANIFESTATION, 42, (ctx, t) -> w(ctx).sound(Sound.ENTITY_WARDEN_HEARTBEAT, c, 2.0f, 1.4f))
                .at(Stage.MANIFESTATION, 46, (ctx, t) -> w(ctx).sound(Sound.ENTITY_WARDEN_HEARTBEAT, c, 2.0f, 1.6f))

                // ---------------------------------------------------------------- 3. collapse, silence, release
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BEACON_DEACTIVATE, c, 1.6f, 1.8f);
                    fx.sound(Sound.ENTITY_ENDERMAN_TELEPORT, c, 1.2f, 1.6f);
                    Curve in = Curve.from(16 * k).to(COLLAPSE, 0.4, Ease.IN_QUAD).build();
                    Actor a = fx.sprite(SHOCK, c, Quality.MINIMAL, Display.Billboard.FIXED, COLLAPSE, 1, (age, m) -> m.scale(in.f(age), -1, in.f(age)));
                    if (a == null) return;
                })
                .at(Stage.IMPACT, RELEASE, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Random rnd = new Random(seed + 99);
                    fx.sound(Sound.ENTITY_WARDEN_SONIC_BOOM, c, 1.6f, 0.7f);
                    fx.sound(Sound.ENTITY_GENERIC_EXPLODE, g, 1.2f, 0.5f);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_BREAK, c, 1.6f, 0.5f);
                    Vfx.flash(fx, STAR, c, Quality.MINIMAL, 15 * k, 5);
                    fx.flash(c, Color.fromRGB(0xD8A0FF));
                    Vfx.shockwave(fx, SHOCK, c, Quality.MINIMAL, 1.5f, 24 * k, 12, true);
                    Vfx.shockwave(fx, SHOCK_WHITE, g.clone().add(0, 0.12, 0), Quality.MINIMAL, 2f, 22 * k, 13);
                    Vfx.shockwave(fx, SHOCK, g.clone().add(0, 0.09, 0), Quality.REDUCED, 1.5f, 15 * k, 16);
                    Curve burst = Curve.from(2).to(8, 14 * k, Ease.OUT_EXPO).build();
                    Actor bu = fx.sprite(BURST, c, Quality.REDUCED, Display.Billboard.FIXED, 8, 1, (age, m) -> m.scale(burst.f(age), -1, burst.f(age)));
                    Vfx.dissolve(bu, BURST, 8, 4);
                    Vfx.pillar(fx, "vfx.beam.pillar_violet", g, Quality.REDUCED, 1.6f, h + 3, 12);
                    Vfx.disc(fx, CRACK, g.clone().add(0, 0.03, 0), Quality.REDUCED, IMPACT - RELEASE + AFTERMATH - 2,
                            Curve.from(3).to(5, 10 * k, Ease.OUT_EXPO).build(), 0, rnd.nextInt(360));
                    Vfx.streaks(fx, STREAK, g.clone().add(0, 0.07, 0), Quality.REDUCED, q(ctx, 10, 5, 0), 1.2f, 10f * k, 5f, 11, rnd);
                    Vfx.debris(fx, c, Quality.REDUCED, Vfx.debrisPalette(g, 3), q(ctx, 16, 8, 0), 0.6f, 0.55f, 26, rnd);
                    fx.particle(Particle.REVERSE_PORTAL, c, q(ctx, 80, 40, 12), 0.2, 0.2, 0.2, 1.4, null, Quality.MINIMAL);
                    fx.particle(Particle.DUST, c, q(ctx, 40, 20, 8), 2.5, 2.0, 2.5, 0, violet, Quality.MINIMAL);
                })

                // ---------------------------------------------------------------- 4. cooling
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Vfx.embers(fx, ORB, g.clone().add(0, 0.3, 0), Quality.REDUCED, q(ctx, 16, 8, 0), 6f * k, 6, AFTERMATH - 3, new Random(seed + 7));
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, c, 1.4f, 0.5f);
                })
                .during(Stage.AFTERMATH, 0, AFTERMATH - 8, 4, Quality.MINIMAL, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, c, q(ctx, 8, 4, 2), 2.0, 1.5, 2.0, 0, violet, Quality.MINIMAL))
                .build();
    }

    /** A block of the mine lifting off the ground and spiralling into the hole, shrinking as it goes. */
    private static void swallow(WorldFx fx, Location g, float h, BlockData data, int life, float k, Random rnd) {
        if (life < 8) return;
        float a0 = rnd.nextFloat() * 6.2832f, r0 = (3.5f + rnd.nextFloat() * 5f) * k, turns = 1.2f + rnd.nextFloat() * 0.8f;
        float size = 0.35f + rnd.nextFloat() * 0.45f, wx = rnd.nextFloat() - 0.5f, wz = rnd.nextFloat() - 0.5f;
        fx.block(data, g, Quality.REDUCED, life, 2, (age, m) -> {
            float t = Math.min(1, age / life), e = t * t;
            float r = r0 * (1 - e), ang = a0 + turns * 6.2832f * e;
            float y = h * (float) Ease.IN_OUT_SINE.at(Math.min(1, t * 1.15f));
            float s = size * Math.min(1, age / 3f) * (1 - 0.9f * e);
            m.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r).rotateXYZ(wx * age * 0.5f, age * 0.3f, wz * age * 0.5f)
                    .scale(Math.max(0.001f, s)).translate(-0.5f, -0.5f, -0.5f);
        });
    }

    /** A mote of light pulled into the hole along a spiral, shrinking. */
    private static void sliver(WorldFx fx, Location c, int life, float k, Random rnd) {
        if (life < 6) return;
        float a0 = rnd.nextFloat() * 6.2832f, r0 = (5f + rnd.nextFloat() * 5f) * k, y0 = (rnd.nextFloat() - 0.5f) * 6f, size = 0.45f + rnd.nextFloat() * 0.4f;
        fx.sprite(rnd.nextInt(3) == 0 ? SHARD : ORB, c, Quality.FULL, Display.Billboard.CENTER, life, 2, (age, m) -> {
            float t = Math.min(1, age / life), e = t * t;
            float r = r0 * (1 - e), ang = a0 + 5.5f * e;
            m.translate((float) Math.cos(ang) * r, y0 * (1 - e), (float) Math.sin(ang) * r).scale(size * (1 - 0.75f * e));
        });
    }
}
