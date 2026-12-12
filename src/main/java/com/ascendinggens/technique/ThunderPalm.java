package com.ascendinggens.technique;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.bukkit.FxKit;
import com.ascendinggens.fx.bukkit.WorldFx;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * THUNDER PALM (pickaxe CHAIN). Sparks crackle on the struck ore, then a bolt leaps from block to block, one hop per
 * chain link, each hop with its own crack of thunder; the last hop ends in a flash and the air keeps sparking.
 * Mastery: blue-white bolts / forked side bolts / gold-cored bolts / divine: violet heavenly lightning with a ring.
 * Particles only (no entities). NOT YET REVIEWED IN A CLIENT.
 */
public final class ThunderPalm implements TechniqueVisual {

    @Override
    public Choreography create(ProcInfo p) {
        int links = (int) Math.max(1, Math.min(12, p.size()));
        int hop = 2;
        Particle.DustOptions bolt = p.mastery() >= 3 ? FxKit.dust(0xB48CFF, 0.9f)
                : p.mastery() >= 2 ? FxKit.dust(0xFFF1B8, 0.9f) : FxKit.dust(0xBFE6FF, 0.8f);
        Particle.DustOptions core = FxKit.dust(0xFFFFFF, 0.6f);
        // the hop path is fixed when the technique fires
        ThreadLocalRandom r = ThreadLocalRandom.current();
        List<Location> nodes = new ArrayList<>();
        Location prev = p.center();
        nodes.add(prev.clone());
        for (int i = 0; i < links; i++) {
            Location next = prev.clone().add(r.nextDouble(-2.5, 2.5), r.nextDouble(-0.8, 0.8), r.nextDouble(-2.5, 2.5));
            nodes.add(next);
            prev = next;
        }
        return Choreography.builder("thunder_palm")
                .stage(Stage.ANTICIPATION, 4)
                .stage(Stage.MANIFESTATION, links * hop)
                .stage(Stage.IMPACT, 3)
                .stage(Stage.AFTERMATH, 10)
                .during(Stage.ANTICIPATION, 0, 3, 1, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    fx.particle(Particle.ELECTRIC_SPARK, nodes.get(0), 4, 0.3, 0.05);
                    if (t == 0) fx.sound(Sound.BLOCK_COPPER_BULB_TURN_ON, nodes.get(0), 0.8f, 1.6f);
                })
                .during(Stage.MANIFESTATION, 0, links * hop - 1, hop, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    int i = t / hop;
                    Location a = nodes.get(i), b = nodes.get(i + 1);
                    FxKit.bolt(fx, a, b, 4, 0.25, Particle.DUST, bolt);
                    if (fx.quality().allows(Quality.REDUCED)) FxKit.bolt(fx, a, b, 4, 0.08, Particle.DUST, core);
                    fx.particle(Particle.ELECTRIC_SPARK, b, 6, 0.2, 0.1);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, b, 0.35f, 1.4f + i * 0.04f);
                    if (p.mastery() >= 1 && fx.quality().allows(Quality.FULL)) {
                        Location fork = b.clone().add(r.nextDouble(-1.2, 1.2), r.nextDouble(0.2, 1.0), r.nextDouble(-1.2, 1.2));
                        FxKit.bolt(fx, b, fork, 2, 0.15, Particle.DUST, bolt);
                    }
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    Location end = nodes.get(nodes.size() - 1);
                    fx.particle(Particle.FLASH, end, 1, 0, 0, Color.fromRGB(0xDDEEFF));
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, end, 0.5f, 1.3f);
                    if (p.mastery() >= 3) FxKit.ring(fx, end, 1.5, 18, Particle.DUST, bolt);
                })
                .during(Stage.AFTERMATH, 0, 9, 3, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    for (int i = 1; i < nodes.size(); i += 2) fx.particle(Particle.ELECTRIC_SPARK, nodes.get(i), 1, 0.2, 0.02);
                })
                .build();
    }
}
