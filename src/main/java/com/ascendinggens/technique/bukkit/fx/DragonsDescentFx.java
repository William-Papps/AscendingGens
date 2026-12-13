package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxContext;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.technique.DragonFlightPath;
import com.ascendinggens.technique.bukkit.TechniqueCast;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Dragon's Descent (the pickaxe's CHARGE ultimate). 130 ticks:
 * <ol>
 *   <li>ANTICIPATION (30): thunder rolls, a cloud vortex gathers 16 blocks above, jade qi rises from the target.</li>
 *   <li>MANIFESTATION (60): the spirit dragon emerges from the vortex and spirals down around the target
 *   ({@link DragonFlightPath}), its body segments following the head's path, a trail of qi behind it.</li>
 *   <li>IMPACT (6): it dives onto the target: flash, roar, blast and an expanding shockwave ring.</li>
 *   <li>AFTERMATH (34): it bursts back up into the sky and fades out; embers and qi settle.</li>
 * </ol>
 * The dragon is a head (asset technique.dragons_descent.head), body segments (…body) and a tail (…tail), each an item
 * display oriented along the path tangent and moved with client-side teleport interpolation every 2 ticks. Segment
 * count by quality: 14 / 9 / 5. Head attachment: model origin at the skull centre, snout towards +Z.
 */
public final class DragonsDescentFx {
    private DragonsDescentFx() {}

    /** Ticks of path flight: manifestation + impact + aftermath (the head reaches the target at IMPACT). */
    static final int FLIGHT = 60 + 6 + 34;
    static final int STEP = 2;

    public static Choreography create(TechniqueCast cast) {
        // evolution: spirit serpent (0) -> jade dragon (1) -> golden celestial dragon (2) -> primordial dragon (3)
        int stage = Math.max(0, Math.min(3, cast.stage()));
        int[] trailColor = {0x3FCB8E, 0x7DF0C4, 0xF2C14E, 0xB48CF5};     // jade, pale jade, gold, celestial violet
        Particle.DustOptions jade = dust(trailColor[stage], 1.4f + 0.2f * stage), light = dust(0x9FEBC6, 1.0f), gold = dust(0xF2C14E, 1.2f);
        Location t0 = cast.target();
        double startAngle = Math.atan2(-cast.facing().getZ(), -cast.facing().getX()); // starts behind the target, as seen by the caster
        DragonFlightPath path = DragonFlightPath.standard(startAngle);
        // the flight maps ticks 0..FLIGHT onto path time so that the dive lands exactly on the IMPACT stage
        return Choreography.builder("dragons_descent")
                .stage(Stage.ANTICIPATION, 30)
                .stage(Stage.MANIFESTATION, 60)
                .stage(Stage.IMPACT, 6)
                .stage(Stage.AFTERMATH, 34)
                // ---------------------------------------------------------------- anticipation
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, t0, 0.7f, 0.6f);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, t0, 1f, 0.5f);
                })
                .during(Stage.ANTICIPATION, 0, 29, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    double[] s = path.at(0);
                    Location vortex = t0.clone().add(s[0], s[1], s[2]);
                    ring(fx, vortex, 2.4 - t * 0.04, q(ctx, 18, 10, 6), t * 0.35, Particle.CLOUD, null);
                    ring(fx, vortex.clone().add(0, -0.4, 0), 1.6, q(ctx, 10, 6, 0), -t * 0.5, Particle.DUST, light);
                    fx.particle(Particle.DUST, t0.clone().add(0, t * 0.1, 0), q(ctx, 3, 2, 1), 0.6, 0, jade);
                })
                .at(Stage.ANTICIPATION, 18, (ctx, t) -> w(ctx).sound(Sound.ENTITY_ENDER_DRAGON_GROWL, t0, 0.5f, 1.4f))
                // ---------------------------------------------------------------- the flight (manifestation .. aftermath)
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> spawnDragon(ctx, cast, path, t0, stage))
                .during(Stage.MANIFESTATION, 0, 59, STEP, Quality.MINIMAL, (ctx, t) -> fly(ctx, path, t0, t, jade))
                .during(Stage.IMPACT, 0, 5, STEP, Quality.MINIMAL, (ctx, t) -> fly(ctx, path, t0, 60 + t, jade))
                .during(Stage.AFTERMATH, 0, 33, STEP, Quality.MINIMAL, (ctx, t) -> fly(ctx, path, t0, 66 + t, jade))
                .at(Stage.MANIFESTATION, 20, (ctx, t) -> w(ctx).sound(Sound.ENTITY_ENDER_DRAGON_FLAP, t0, 1f, 0.8f))
                .at(Stage.MANIFESTATION, 40, (ctx, t) -> w(ctx).sound(Sound.ENTITY_ENDER_DRAGON_FLAP, t0, 1f, 0.9f))
                // ---------------------------------------------------------------- impact
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_ENDER_DRAGON_GROWL, t0, 1f, 0.8f);
                    fx.sound(Sound.ENTITY_GENERIC_EXPLODE, t0, 1f, 0.7f);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, t0, 1f, 0.6f);
                    fx.particle(Particle.FLASH, t0, 1, 0, 0, Color.WHITE);
                    // a jade-and-gold strike (no vanilla explosion puffs, whose grey sprites clash with the style):
                    // radial qi sparks, earth thrown up from the ground, a low ring of mist
                    fx.particle(Particle.END_ROD, t0.clone().add(0, 0.4, 0), q(ctx, 36, 18, 8), 0.3, 0.32);
                    fx.particle(Particle.BLOCK, t0.clone().add(0, 0.2, 0), q(ctx, 60, 30, 12), 1.2, 0.2,
                            t0.clone().add(0, -1, 0).getBlock().getBlockData());
                    fx.particle(Particle.CLOUD, t0.clone().add(0, 0.2, 0), q(ctx, 18, 10, 4), 1.4, 0.04);
                    sphere(fx, t0, 2.5, q(ctx, 80, 40, 16), Particle.DUST, gold);
                })
                .during(Stage.IMPACT, 0, 5, 1, Quality.MINIMAL, (ctx, t) ->
                        ring(w(ctx), t0.clone().add(0, 0.1, 0), 1 + t * 1.3, q(ctx, 40, 24, 12), 0, Particle.DUST, jade))
                // ---------------------------------------------------------------- aftermath
                .during(Stage.AFTERMATH, 6, 33, 4, Quality.REDUCED, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, t0.clone().add(0, 1.5, 0), q(ctx, 8, 4, 0), 2.5, 0, light))
                .build();
    }

    private static int segments(FxContext ctx, int stage) { return q(ctx, 14, 9, 5) + stage * q(ctx, 2, 1, 0); }

    /** Path-time gap between neighbouring segments (the body spans about 0.075 of the flight). */
    private static double gap(int segments) { return 0.075 / Math.max(1, segments - 1); }

    private static void spawnDragon(FxContext ctx, TechniqueCast cast, DragonFlightPath path, Location t0, int stage) {
        WorldFx fx = w(ctx);
        int n = segments(ctx, stage);
        fx.put("dragonScale", 1 + 0.2 * stage);
        List<Entity> body = fx.group("dragon");
        double[] s = path.at(0);
        Location start = t0.clone().add(s[0], s[1], s[2]);
        for (int k = 0; k < n; k++) {
            // fore and hind legs on two body segments (a quarter and two thirds along), when the body is long enough
            boolean limb = n >= 6 && (k == Math.max(2, n / 4) || k == (2 * n) / 3);
            String asset = k == 0 ? "technique.dragons_descent.head" : k == n - 1 ? "technique.dragons_descent.tail"
                    : limb ? "technique.dragons_descent.limb" : "technique.dragons_descent.body";
            float size = k == 0 ? 1.6f : (float) (1.25 - 0.75 * k / (double) (n - 1));
            ItemDisplay seg = item(fx, start, asset, scaled(size), Display.Billboard.FIXED, stage);
            if (seg != null) body.add(seg);
            else body.add(null);                                      // keep indices aligned if the budget refused one
        }
        fx.put("dragonSizes", n);
    }

    /** Moves every segment along the path; tick = flight tick (0 at the start of manifestation). */
    private static void fly(FxContext ctx, DragonFlightPath path, Location t0, int tick, Particle.DustOptions trail) {
        WorldFx fx = w(ctx);
        List<Entity> body = fx.group("dragon");
        int n = body.size();
        // manifestation (60 ticks) covers path time 0 .. IMPACT so the strike lands on the IMPACT stage;
        // impact + aftermath (40 ticks) cover IMPACT .. 1
        double head = tick <= 60 ? tick / 60.0 * DragonFlightPath.IMPACT
                : DragonFlightPath.IMPACT + (tick - 60) / (double) (FLIGHT - 60) * (1 - DragonFlightPath.IMPACT);
        double g = gap(n);
        double fade = head > 0.9 ? Math.max(0.01, (1 - head) / 0.1) : 1;   // shrinks away at the very end
        Object sc = fx.get("dragonScale");
        fade *= sc instanceof Double dsc ? dsc : 1;
        for (int k = 0; k < n; k++) {
            Entity e = body.get(k);
            if (!(e instanceof ItemDisplay d) || !d.isValid()) continue;
            double tk = Math.max(0, head - k * g);
            double[] p = path.at(tk), dir = path.tangent(tk);
            Location to = t0.clone().add(p[0], p[1], p[2]);
            to.setYaw(0);
            to.setPitch(0);
            glide(d, to, STEP);
            float size = (k == 0 ? 1.6f : (float) (1.25 - 0.75 * k / (double) Math.max(1, n - 1))) * (float) fade;
            Quaternionf rot = facing(dir[0], dir[1], dir[2]);
            move(d, STEP, of(new Vector3f(), rot, size));
        }
        // a trail of qi from the tail, and breath sparks at the head during the dive
        if (n > 0 && body.get(n - 1) != null && at(ctx, Quality.REDUCED)) {
            double[] tp = path.at(Math.max(0, head - (n - 1) * g));
            fx.particle(Particle.DUST, t0.clone().add(tp[0], tp[1], tp[2]), q(ctx, 3, 1, 0), 0.2, 0, trail);
        }
        if (head > DragonFlightPath.DIVE_START && head < DragonFlightPath.IMPACT) {
            double[] hp = path.at(head);
            fx.particle(Particle.ELECTRIC_SPARK, t0.clone().add(hp[0], hp[1] - 0.6, hp[2]), q(ctx, 6, 3, 1), 0.3, 0.05);
        }
    }
}
