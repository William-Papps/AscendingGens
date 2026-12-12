package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.technique.bukkit.TechniqueCast;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Thunder Palm (EXPLOSION: a sphere of blocks pays). A spirit palm (asset technique.thunder_palm.palm) charges
 * above the block while sparks converge on it, slams down, and the strike releases a crackling sphere the size of the
 * blast with lightning arcs running out to its shell. 26 ticks.
 *
 * Model attachment: the palm's origin is its centre; it is shown flat, palm facing down.
 */
public final class ThunderPalmFx {
    private ThunderPalmFx() {}

    public static Choreography create(TechniqueCast cast, double radius) {
        Particle.DustOptions gold = dust(0xF2C14E, 1.0f), white = dust(0xFFF6D8, 0.8f);
        Location c = cast.target();
        double r = Math.max(1.5, Math.min(4.5, radius));
        Quaternionf flat = new Quaternionf().rotateX((float) Math.toRadians(90));
        return Choreography.builder("thunder_palm")
                .stage(Stage.ANTICIPATION, 8)
                .stage(Stage.MANIFESTATION, 4)
                .stage(Stage.IMPACT, 4)
                .stage(Stage.AFTERMATH, 10)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, c, 0.6f, 1.6f);
                    ItemDisplay palm = item(fx, c.clone().add(0, 2.6, 0), "technique.thunder_palm.palm",
                            of(new Vector3f(), flat, 0.01f), Display.Billboard.FIXED);
                    if (palm != null) {
                        fx.group("palm").add(palm);
                        move(palm, 6, of(new Vector3f(), flat, 1.4f));
                    }
                })
                .during(Stage.ANTICIPATION, 0, 7, 1, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int n = q(ctx, 8, 5, 3);
                    double rr = 2.2 * (1 - t / 8.0) + 0.2;
                    for (int i = 0; i < n; i++) {
                        double a = Math.PI * 2 * i / n + t * 0.5;
                        fx.particle(Particle.ELECTRIC_SPARK, c.clone().add(Math.cos(a) * rr, 2.6, Math.sin(a) * rr), 1, 0, 0);
                    }
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    // the slam: the palm drops onto the block in 4 ticks
                    for (var e : w(ctx).group("palm")) move((Display) e, 4, of(new Vector3f(0, -2.4f, 0), flat, 1.8f));
                    w(ctx).sound(Sound.ENTITY_BREEZE_WIND_BURST, c, 0.6f, 0.7f);
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, c, 0.8f, 1.2f);
                    fx.sound(Sound.ENTITY_GENERIC_EXPLODE, c, 0.5f, 1.4f);
                    fx.particle(Particle.FLASH, c, 1, 0, 0, Color.WHITE);
                    sphere(fx, c, r, q(ctx, 90, 50, 24), Particle.ELECTRIC_SPARK, null);
                    int arcs = q(ctx, 6, 4, 2);
                    for (int i = 0; i < arcs; i++) {
                        double a = Math.PI * 2 * i / arcs, up = (i % 2 == 0 ? 0.6 : -0.3);
                        Location end = c.clone().add(Math.cos(a) * r, up * r, Math.sin(a) * r);
                        bolt(fx, c, end, 5, 0.7, i * 31L + ctx.tick(), Particle.DUST, i % 2 == 0 ? gold : white);
                    }
                })
                .at(Stage.IMPACT, 2, Quality.REDUCED, (ctx, t) -> sphere(w(ctx), c, r * 1.15, q(ctx, 60, 30, 0), Particle.DUST, gold))
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    for (var e : w(ctx).group("palm")) move((Display) e, 8, of(new Vector3f(0, -2.4f, 0), flat, 0.01f));
                })
                .during(Stage.AFTERMATH, 0, 9, 3, Quality.REDUCED, (ctx, t) ->
                        w(ctx).particle(Particle.ELECTRIC_SPARK, c, 6, r * 0.5, 0.02))
                .build();
    }
}
