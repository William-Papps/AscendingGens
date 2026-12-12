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
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Golden Lotus (JACKPOT: rare, huge). Golden qi rises in a spiral over the block; eight petals (asset
 * technique.golden_lotus.petal, block display) emerge closed, standing upright, then open outward around a radiant core
 * (asset technique.golden_lotus.core); at the jackpot the core flares and gold bursts; then the petals close and sink
 * while gold drifts down. 70 ticks.
 *
 * Petal geometry: each petal is a plate 0.55 wide x 1.3 long x 0.06 thick, hinged at its base on a 0.35 ring,
 * tilted from 8 degrees (closed) to 62 degrees (open) from vertical.
 */
public final class GoldenLotusFx {
    private GoldenLotusFx() {}

    static final int PETALS = 8;
    static final float W = 0.55f, L = 1.3f, T = 0.06f, HINGE = 0.35f;

    public static Choreography create(TechniqueCast cast) {
        Particle.DustOptions gold = dust(0xF2C14E, 1.2f), pale = dust(0xFFE7A0, 0.9f);
        Location c = cast.target().clone().add(0, 0.6, 0);
        return Choreography.builder("golden_lotus")
                .stage(Stage.ANTICIPATION, 16)
                .stage(Stage.MANIFESTATION, 22)
                .stage(Stage.IMPACT, 4)
                .stage(Stage.AFTERMATH, 28)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> w(ctx).sound(Sound.BLOCK_BEACON_POWER_SELECT, c, 0.8f, 1.4f))
                .during(Stage.ANTICIPATION, 0, 15, 1, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int n = q(ctx, 4, 3, 2);
                    for (int i = 0; i < n; i++) {
                        double a = Math.PI * 2 * i / n + t * 0.4, rr = 1.6 - t * 0.06;
                        fx.particle(Particle.DUST, c.clone().add(Math.cos(a) * rr, t * 0.09, Math.sin(a) * rr), 1, 0, 0, gold);
                    }
                    if (t % 4 == 0) ring(fx, c.clone().add(0, -0.55, 0), 1.9, q(ctx, 20, 12, 6), t * 0.1, Particle.DUST, pale);
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, c, 1f, 0.9f);
                    List<Entity> petals = fx.group("petals");
                    for (int i = 0; i < PETALS; i++) {
                        BlockDisplay p = block(fx, c, "technique.golden_lotus.petal", petal(i, 0.01f, 8));
                        if (p != null) petals.add(p);
                    }
                    ItemDisplay core = item(fx, c.clone().add(0, 0.5, 0), "technique.golden_lotus.core", scaled(0.01f), Display.Billboard.CENTER);
                    if (core != null) fx.group("core").add(core);
                })
                .at(Stage.MANIFESTATION, 1, (ctx, t) -> {
                    List<Entity> petals = w(ctx).group("petals");
                    for (int i = 0; i < petals.size(); i++) move((Display) petals.get(i), 8, petal(i, 1f, 8));
                    for (var e : w(ctx).group("core")) move((Display) e, 14, of(new Vector3f(0, 0.2f, 0), new Quaternionf(), 0.8f));
                })
                .at(Stage.MANIFESTATION, 10, (ctx, t) -> {
                    // bloom: every petal opens outward
                    List<Entity> petals = w(ctx).group("petals");
                    for (int i = 0; i < petals.size(); i++) move((Display) petals.get(i), 11, petal(i, 1f, 62));
                    w(ctx).sound(Sound.BLOCK_CHERRY_LEAVES_PLACE, c, 1f, 0.6f);
                })
                .during(Stage.MANIFESTATION, 10, 21, 2, Quality.REDUCED, (ctx, t) ->
                        w(ctx).particle(Particle.END_ROD, c.clone().add(0, 0.9, 0), q(ctx, 4, 2, 0), 0.25, 0.03))
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.UI_TOAST_CHALLENGE_COMPLETE, c, 1f, 1.2f);
                    fx.sound(Sound.BLOCK_BELL_USE, c, 1f, 1.6f);
                    fx.particle(Particle.FLASH, c.clone().add(0, 0.8, 0), 1, 0, 0, Color.fromRGB(0xFFE7A0));
                    sphere(fx, c.clone().add(0, 0.8, 0), 2.2, q(ctx, 70, 40, 18), Particle.DUST, gold);
                    for (var e : fx.group("core")) move((Display) e, 3, of(new Vector3f(0, 0.4f, 0), new Quaternionf(), 1.5f));
                })
                .at(Stage.IMPACT, 3, (ctx, t) -> {
                    for (var e : w(ctx).group("core")) move((Display) e, 10, of(new Vector3f(0, 0.3f, 0), new Quaternionf(), 0.9f));
                })
                .at(Stage.AFTERMATH, 8, (ctx, t) -> {
                    List<Entity> petals = w(ctx).group("petals");
                    for (int i = 0; i < petals.size(); i++) move((Display) petals.get(i), 16, petal(i, 0.01f, 0));
                    for (var e : w(ctx).group("core")) move((Display) e, 14, scaled(0.01f));
                })
                .during(Stage.AFTERMATH, 0, 27, 3, Quality.REDUCED, (ctx, t) ->
                        w(ctx).particle(Particle.DUST, c.clone().add(0, 2.4, 0), q(ctx, 6, 3, 0), 1.4, 0, pale))
                .build();
    }

    /** Petal i: hinged on the ring, rotated to face outwards (yaw), tilted {@code tiltDeg} from vertical, scaled s. */
    static Transformation petal(int i, float s, double tiltDeg) {
        float yaw = (float) (Math.PI * 2 * i / PETALS);
        // build: the plate stands up from its hinge (local x centred, z = thickness), then tilts outwards about x
        Quaternionf rot = new Quaternionf().rotateY(-yaw).rotateX((float) Math.toRadians(tiltDeg));  // leans outward
        Vector3f size = new Vector3f(W * s, L * s, T * s);
        Vector3f hingeOut = new Vector3f(0, 0, HINGE * Math.max(s, 0.2f)).rotate(new Quaternionf().rotateY(-yaw));
        Vector3f centreFix = new Vector3f(-W * s / 2, 0, -T * s / 2).rotate(rot);
        return new Transformation(hingeOut.add(centreFix), rot, size, new Quaternionf());
    }
}
