package com.ascendinggens.technique;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.bukkit.FxKit;
import com.ascendinggens.fx.bukkit.WorldFx;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;

import java.util.List;

/**
 * WIND SLASH (pickaxe LAYER). Air gathers at the cultivator's hand, then a crescent blade of wind is released and
 * cuts across the mine in the direction they face, leaving a wake of air; it thins out and vanishes.
 * Mastery: white blade / wider blade / blue-white double blade / divine: triple blade with a jade edge.
 * NOT YET REVIEWED IN A CLIENT.
 */
public final class WindSlash implements TechniqueVisual {

    private static final Particle.DustOptions WIND = FxKit.dust(0xE6F4F1, 0.8f);

    @Override
    public Choreography create(ProcInfo p) {
        double distance = 9;
        int travel = 8;
        int blades = switch (p.mastery()) { case 0, 1 -> 1; case 2 -> 2; default -> 3; };
        double width = p.mastery() >= 1 ? 2.2 : 1.6;
        Vector fwd = p.facing().clone().setY(0);
        if (fwd.lengthSquared() < 1e-6) fwd = new Vector(0, 0, 1);
        fwd.normalize();
        Vector right = new Vector(-fwd.getZ(), 0, fwd.getX());
        final Vector f = fwd;
        final Location origin = start(p, fwd);
        return Choreography.builder("wind_slash")
                .stage(Stage.ANTICIPATION, 4)
                .stage(Stage.MANIFESTATION, travel)
                .stage(Stage.IMPACT, 2)
                .stage(Stage.AFTERMATH, 8)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    Location hand = origin.clone();
                    fx.sound(Sound.ENTITY_BREEZE_CHARGE, hand, 0.7f, 1.4f);
                    fx.particle(Particle.SWEEP_ATTACK, hand, 1, 0, 0);
                })
                .during(Stage.ANTICIPATION, 0, 3, 1, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    Location hand = origin.clone();
                    for (int i = 0; i < 4; i++) {
                        double a = t * 0.9 + i * Math.PI / 2;
                        fx.particle(Particle.DUST, hand.clone().add(right.clone().multiply(Math.cos(a) * 0.5)).add(0, Math.sin(a) * 0.5, 0), 1, 0, 0, WIND);
                    }
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    Location s0 = origin.clone();
                    fx.sound(Sound.ENTITY_PLAYER_ATTACK_SWEEP, s0, 1f, 0.7f);
                    fx.sound(Sound.ENTITY_BREEZE_WIND_BURST, s0, 0.6f, 1.2f);
                    List<Entity> segs = fx.group("blade");
                    for (int b = 0; b < blades; b++) {
                        double lag = b * 0.45;
                        Material m = b == 0 ? Material.WHITE_STAINED_GLASS
                                : (p.mastery() >= 3 && b == blades - 1 ? Material.LIME_STAINED_GLASS : Material.LIGHT_BLUE_STAINED_GLASS);
                        // crescent: 7 short segments on an arc bowed forward, in the horizontal plane
                        for (int k = -3; k <= 3; k++) {
                            double phi = Math.toRadians(k * 18);
                            Vector off = right.clone().multiply(Math.sin(phi) * width)
                                    .add(f.clone().multiply((Math.cos(phi) - 1) * width * 0.6 - lag));
                            Location at = s0.clone().add(off);
                            Vector tangent = right.clone().multiply(Math.cos(phi)).add(f.clone().multiply(-Math.sin(phi) * 0.6));
                            at.setDirection(tangent);
                            at.setPitch(0);
                            float thick = (float) (0.10 * Math.cos(phi) + 0.03);
                            BlockDisplay d = fx.spawn(at, BlockDisplay.class, e -> {
                                e.setBlock(m.createBlockData());
                                e.setBrightness(new Display.Brightness(15, 15));
                                e.setTransformation(FxKit.box(thick, 0.06f, (float) (width * 0.36)));
                            });
                            if (d != null) segs.add(d);
                        }
                    }
                })
                .at(Stage.MANIFESTATION, 1, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    Vector move = f.clone().multiply(distance);
                    for (Entity e : fx.group("blade")) {
                        Location to = e.getLocation().add(move);
                        FxKit.glide((Display) e, travel - 1, to);
                    }
                })
                .during(Stage.MANIFESTATION, 1, travel - 1, 1, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    Location at = origin.clone().add(f.clone().multiply(distance * (t + 1) / travel));
                    fx.particle(Particle.CLOUD, at, 2, 0.15, 0.01);
                    fx.particle(Particle.DUST, at.clone().add(right.clone().multiply(width * 0.8)), 1, 0.05, 0, WIND);
                    fx.particle(Particle.DUST, at.clone().add(right.clone().multiply(-width * 0.8)), 1, 0.05, 0, WIND);
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    Location end = origin.clone().add(f.clone().multiply(distance));
                    fx.sound(Sound.ENTITY_BREEZE_WIND_BURST, end, 0.8f, 0.9f);
                    fx.particle(Particle.GUST, end, 1, 0, 0);
                })
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    for (Entity e : fx.group("blade")) FxKit.morph((Display) e, 6, FxKit.box(0.01f, 0.01f, 0.01f));
                })
                .during(Stage.AFTERMATH, 0, 6, 3, Quality.FULL, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    FxKit.line(fx, origin.clone(), origin.clone().add(f.clone().multiply(distance)), 0.6, Particle.WHITE_ASH, null);
                })
                .build();
    }

    /** Where the blade starts: a little in front of the player at chest height, or above the struck block. */
    private static Location start(ProcInfo p, Vector fwd) {
        Location eye = p.player() != null && p.player().isOnline() ? p.player().getLocation().add(0, 1.1, 0) : p.center().add(0, 0.6, 0);
        return eye.add(fwd.clone().multiply(1.2));
    }
}
