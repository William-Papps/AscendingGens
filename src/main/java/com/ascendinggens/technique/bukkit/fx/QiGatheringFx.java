package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.technique.bukkit.TechniqueCast;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.util.Vector;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Qi Gathering (the frequent small proc). Deliberately quiet because it fires often: a few motes of jade qi leave the
 * struck block and curve into the caster's chest over 10 ticks, then a soft chime. No display entities (cheap).
 */
public final class QiGatheringFx {
    private QiGatheringFx() {}

    public static Choreography create(TechniqueCast cast) {
        Particle.DustOptions jade = dust(0x7DF0C4, 0.8f), deep = dust(0x2FBF8A, 0.6f);
        Location from = cast.target(), to = cast.casterChest();
        Vector side = cast.facing().clone().crossProduct(new Vector(0, 1, 0)).normalize();
        return Choreography.builder("qi_gathering")
                .stage(Stage.ANTICIPATION, 0)
                .stage(Stage.MANIFESTATION, 10)
                .stage(Stage.IMPACT, 1)
                .stage(Stage.AFTERMATH, 3)
                .during(Stage.MANIFESTATION, 0, 9, 1, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int motes = q(ctx, 5, 3, 2);
                    double u = (t + 1) / 10.0, ease = u * u * (3 - 2 * u);
                    for (int i = 0; i < motes; i++) {
                        // each mote bows out sideways and up by its own amount, then converges
                        double bow = Math.sin(Math.PI * ease) * (0.6 + 0.25 * i) * (i % 2 == 0 ? 1 : -1);
                        Location p = from.clone().add(to.toVector().subtract(from.toVector()).multiply(ease))
                                .add(side.clone().multiply(bow)).add(0, Math.sin(Math.PI * ease) * 0.5, 0);
                        fx.particle(Particle.DUST, p, 1, 0, 0, i % 2 == 0 ? jade : deep);
                    }
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, to, 0.5f, 1.6f);
                    ring(fx, to, 0.45, q(ctx, 10, 6, 4), 0, Particle.DUST, jade);
                })
                .build();
    }
}
