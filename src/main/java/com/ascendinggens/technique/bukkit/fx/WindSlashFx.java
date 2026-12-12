package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.technique.bukkit.TechniqueCast;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Wind Slash (LAYER: a whole layer pays). Air gathers into a crescent blade (asset technique.wind_slash.blade) that
 * sweeps horizontally along the caster's facing, across the layer, cutting a curved trail of wind; a gust follows.
 * 22 ticks. The blade travels 12 blocks (from 2 behind the block to 10 past it), lying flat, its edge forward.
 *
 * Model attachment: the blade's origin is its centre; its cutting edge faces +Z (forward), its flat side up.
 */
public final class WindSlashFx {
    private WindSlashFx() {}

    static final double BACK = 2, FORWARD = 10, HALF_WIDTH = 4.5;

    public static Choreography create(TechniqueCast cast) {
        Particle.DustOptions mist = dust(0xE6F4EE, 1.1f), jade = dust(0x9FEBC6, 0.9f);
        Location c = cast.target();
        Vector f = cast.facing(), side = f.clone().crossProduct(new Vector(0, 1, 0)).normalize();
        Location start = c.clone().subtract(f.clone().multiply(BACK)), end = c.clone().add(f.clone().multiply(FORWARD));
        Quaternionf heading = facing(f.getX(), 0, f.getZ());
        return Choreography.builder("wind_slash")
                .stage(Stage.ANTICIPATION, 5)
                .stage(Stage.MANIFESTATION, 7)
                .stage(Stage.IMPACT, 2)
                .stage(Stage.AFTERMATH, 8)
                .during(Stage.ANTICIPATION, 0, 4, 1, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int n = q(ctx, 10, 6, 3);
                    for (int i = 0; i < n; i++) {
                        double a = Math.PI * 2 * i / n + t * 0.8, rr = 1.6 - t * 0.3;
                        fx.particle(Particle.DUST, start.clone().add(Math.cos(a) * rr, 0.4 + Math.sin(a) * rr * 0.4, Math.sin(a) * rr), 1, 0, 0, mist);
                    }
                    if (t == 0) fx.sound(Sound.ENTITY_BREEZE_CHARGE, start, 0.7f, 1.3f);
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_PLAYER_ATTACK_SWEEP, start, 1f, 0.6f);
                    fx.sound(Sound.ENTITY_BREEZE_SHOOT, start, 0.8f, 1.1f);
                    // the blade lies flat (rotated about its forward axis) and heads along the facing
                    Quaternionf rot = new Quaternionf(heading).rotateZ((float) Math.toRadians(90));
                    ItemDisplay blade = item(fx, start.clone().add(0, 0.5, 0), "technique.wind_slash.blade",
                            of(new org.joml.Vector3f(), rot, 3.2f), Display.Billboard.FIXED);
                    if (blade != null) {
                        fx.group("blade").add(blade);
                        // one smooth client-side glide across the whole layer
                        glide(blade, end.clone().add(0, 0.5, 0), 7);
                    }
                })
                .during(Stage.MANIFESTATION, 0, 6, 1, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    // the crescent trail: an arc across the layer at the blade's current position
                    double u = (t + 1) / 7.0;
                    Location mid = start.clone().add(end.toVector().subtract(start.toVector()).multiply(u)).add(0, 0.5, 0);
                    int n = q(ctx, 13, 8, 4);
                    for (int i = 0; i < n; i++) {
                        double s = -1 + 2 * i / (double) (n - 1);
                        Location p = mid.clone().add(side.clone().multiply(s * HALF_WIDTH)).subtract(f.clone().multiply(1.4 * s * s));
                        fx.particle(Particle.DUST, p, 1, 0, 0, i % 3 == 0 ? jade : mist);
                    }
                    if (at(ctx, Quality.REDUCED) && t % 2 == 0) fx.particle(Particle.SWEEP_ATTACK, mid, 1, 0, 0);
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_BREEZE_WIND_BURST, end, 1f, 0.9f);
                    line(fx, c.clone().add(side.clone().multiply(-HALF_WIDTH)), c.clone().add(side.clone().multiply(HALF_WIDTH)),
                            0.35, Particle.CLOUD, null);
                })
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    for (var e : w(ctx).group("blade")) move((Display) e, 6, scaled(0.01f));
                })
                .during(Stage.AFTERMATH, 0, 6, 3, Quality.REDUCED, (ctx, t) ->
                        w(ctx).particle(Particle.CHERRY_LEAVES, c.clone().add(f.clone().multiply(3)).add(0, 1.2, 0), 5, 2.2, 0))
                .build();
    }
}
