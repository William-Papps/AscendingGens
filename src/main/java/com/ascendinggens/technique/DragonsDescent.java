package com.ascendinggens.technique;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.bukkit.FxKit;
import com.ascendinggens.fx.bukkit.WorldFx;
import org.bukkit.Color;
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
 * DRAGON'S DESCENT (pickaxe ultimate, CHARGE). Storm clouds gather overhead and thunder rolls; a long-bodied
 * spirit dragon (head with horns, tapering body of segments) spirals down around the cultivator, then dives into the
 * mine; the strike flashes, a shock ring spreads, and the body dissolves from tail to head.
 * Mastery look (the brief's evolution path): serpent (8 jade-glass segments) / jade dragon (12 emerald) /
 * golden celestial dragon (16 gold, horns) / primordial dragon (20 gold and quartz, horns, light trail and halo).
 * Every segment is a display entity moved by client-side teleport interpolation every 2 ticks.
 * NOT YET REVIEWED IN A CLIENT.
 */
public final class DragonsDescent implements TechniqueVisual {

    private static final int DESCENT = 40;
    private static final int STEP = 2;

    @Override
    public Choreography create(ProcInfo p) {
        int m = p.mastery();
        int segments = switch (m) { case 0 -> 8; case 1 -> 12; case 2 -> 16; default -> 20; };
        Material body = switch (m) { case 0 -> Material.LIME_STAINED_GLASS; case 1 -> Material.EMERALD_BLOCK; case 2 -> Material.GOLD_BLOCK; default -> Material.QUARTZ_BLOCK; };
        Material head = m >= 2 ? Material.GOLD_BLOCK : body;
        boolean horns = m >= 2;
        float headSize = m == 0 ? 0.45f : 0.7f;
        Particle.DustOptions aura = m >= 2 ? FxKit.dust(0xE8C15A, 1.2f) : FxKit.dust(0x3FBF8F, 1.2f);
        Location centre = p.center().add(0, 0.5, 0);
        double lag = 0.035; // path progress between segments

        return Choreography.builder("dragons_descent")
                .stage(Stage.ANTICIPATION, 24)
                .stage(Stage.MANIFESTATION, DESCENT)
                .stage(Stage.IMPACT, 6)
                .stage(Stage.AFTERMATH, 24)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    fx.sound(Sound.ITEM_TRIDENT_THUNDER, centre, 0.6f, 0.5f);
                    fx.sound(Sound.ENTITY_ENDER_DRAGON_AMBIENT, centre.clone().add(0, 12, 0), 0.4f, 0.6f);
                })
                .during(Stage.ANTICIPATION, 0, 23, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    // a slowly turning ring of storm cloud overhead
                    for (int i = 0; i < 10; i++) {
                        double a = Math.PI * 2 * i / 10 + t * 0.08;
                        fx.particle(Particle.CAMPFIRE_COSY_SMOKE, centre.clone().add(Math.cos(a) * 5, 13, Math.sin(a) * 5), 1, 0.3, 0.0);
                    }
                    if (t % 8 == 0) fx.particle(Particle.DUST, centre.clone().add(0, 12, 0), 12, 2.5, 0, aura);
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    fx.sound(Sound.ENTITY_ENDER_DRAGON_GROWL, centre.clone().add(0, 10, 0), 0.7f, m >= 3 ? 0.6f : 0.9f);
                    List<Entity> segs = fx.group("segs");
                    for (int i = 0; i < segments; i++) {
                        final int idx = i;
                        double f = i / (double) Math.max(1, segments - 1);
                        float size = i == 0 ? headSize : (float) (0.55 - 0.33 * f) * (m == 0 ? 0.7f : 1f);
                        Material mat = i == 0 ? head : (m >= 3 && i % 3 == 0 ? Material.GOLD_BLOCK : body);
                        Location at = pose(centre, -i * lag);
                        BlockDisplay d = fx.spawn(at, BlockDisplay.class, e -> {
                            e.setBlock(mat.createBlockData());
                            e.setBrightness(new Display.Brightness(15, 15));
                            e.setTransformation(FxKit.centred(size, size * 0.8f, size * (idx == 0 ? 1.4f : 1.6f), new org.joml.Quaternionf()));
                        });
                        if (d != null) segs.add(d);
                    }
                    if (horns && !segs.isEmpty()) {
                        for (int side = -1; side <= 1; side += 2) {
                            float sx = side * headSize * 0.35f;
                            BlockDisplay h = fx.spawn(pose(centre, 0), BlockDisplay.class, e -> {
                                e.setBlock(Material.GOLD_BLOCK.createBlockData());
                                e.setBrightness(new Display.Brightness(15, 15));
                                org.joml.Quaternionf tilt = new org.joml.Quaternionf().rotateX(0.7f).rotateZ(-0.25f * Math.signum(sx));
                                e.setTransformation(FxKit.centredAt(0.08f, 0.08f, headSize * 0.9f, tilt,
                                        new org.joml.Vector3f(sx, headSize * 0.45f, -headSize * 0.35f)));
                            });
                            if (h != null) fx.group("horns").add(h);
                        }
                    }
                })
                .during(Stage.MANIFESTATION, 1, DESCENT - 1, STEP, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    double s = (t + 1) / (double) DESCENT;
                    List<Entity> segs = fx.group("segs");
                    for (int i = 0; i < segs.size(); i++) FxKit.glide((Display) segs.get(i), STEP, pose(centre, s - i * lag));
                    for (Entity h : fx.group("horns")) FxKit.glide((Display) h, STEP, pose(centre, s));
                    if (!segs.isEmpty()) {
                        Location tail = pose(centre, s - (segs.size() - 1) * lag);
                        if (fx.quality().allows(Quality.REDUCED)) fx.particle(Particle.DUST, tail, 2, 0.1, 0, aura);
                        if (m >= 3 && fx.quality().allows(Quality.FULL)) fx.particle(Particle.END_ROD, pose(centre, s - segs.size() * lag * 0.5), 1, 0.1, 0.01);
                    }
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    fx.particle(Particle.FLASH, centre, 1, 0, 0, Color.WHITE);
                    fx.sound(Sound.ENTITY_GENERIC_EXPLODE, centre, 0.8f, 0.7f);
                    fx.sound(Sound.ENTITY_ENDER_DRAGON_GROWL, centre, 0.9f, 0.7f);
                    fx.particle(Particle.EXPLOSION, centre, 1, 0, 0);
                    fx.particle(Particle.DUST, centre, 60, 1.5, 0, aura);
                })
                .during(Stage.IMPACT, 0, 5, 1, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    FxKit.ring(fx, centre.clone().add(0, -0.3, 0), 1 + t * 1.1, 16 + t * 6, Particle.DUST, aura);
                })
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    List<Entity> segs = fx.group("segs");
                    for (int i = segs.size() - 1; i >= 0; i--) {
                        Display d = (Display) segs.get(i);
                        // tail first: later segments start shrinking sooner
                        d.setInterpolationDelay((segs.size() - 1 - i) / 2);
                        d.setInterpolationDuration(6);
                        d.setTransformation(FxKit.centred(0.01f, 0.01f, 0.01f, new org.joml.Quaternionf()));
                    }
                    for (Entity h : fx.group("horns")) FxKit.morph((Display) h, 6, FxKit.centred(0.01f, 0.01f, 0.01f, new org.joml.Quaternionf()));
                })
                .during(Stage.AFTERMATH, 0, 20, 4, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    fx.particle(Particle.DUST, centre.clone().add(0, t * 0.12, 0), 6, 1.2, 0, aura);
                    if (m >= 3) FxKit.ring(fx, centre.clone().add(0, 2.2, 0), 0.7, 12, Particle.END_ROD, null);
                })
                .build();
    }

    /**
     * The dragon's path: progress 0..1 spirals down around the centre (radius 5 -> 2, height 14 -> 1.5), facing along
     * the path. Progress below 0 holds the start pose (segments still "coming out of the clouds").
     */
    static Location pose(Location centre, double s) {
        Location here = point(centre, s);
        Location ahead = point(centre, s + 0.01);
        Vector dir = ahead.toVector().subtract(here.toVector());
        if (dir.lengthSquared() > 1e-9) here.setDirection(dir);
        return here;
    }

    private static Location point(Location centre, double s) {
        double c = Math.max(-0.3, Math.min(1, s));
        double turns = 1.4;
        double a = c * Math.PI * 2 * turns;
        double r = 5 - 3 * Math.max(0, c);
        double y = 14 - 12.5 * Math.max(0, c);
        if (c > 0.85) { // final dive into the centre
            double k = (c - 0.85) / 0.15;
            r *= (1 - k);
            y = 14 - 12.5 * 0.85 - (14 - 12.5 * 0.85 - 0.2) * k;
        }
        return centre.clone().add(Math.cos(a) * r, y, Math.sin(a) * r);
    }
}
