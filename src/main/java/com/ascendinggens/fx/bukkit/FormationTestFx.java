package com.ascendinggens.fx.bukkit;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxContext;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.List;

/**
 * FRAMEWORK TEST, NOT A TECHNIQUE. A small jade formation that exercises every part of the framework: the four
 * stages, quality-gated cues, display entities moved by client-side interpolation, viewer-only particles and
 * sounds, and guaranteed cleanup. Played with {@code /fx test}. It has had no in-client visual review yet.
 */
public final class FormationTestFx {

    private FormationTestFx() {}

    private static final int PILLARS = 8;
    private static final double RADIUS = 2.5;
    private static final Particle.DustOptions JADE = new Particle.DustOptions(Color.fromRGB(0x3FBF8F), 1.2f);
    private static final Particle.DustOptions GOLD = new Particle.DustOptions(Color.fromRGB(0xE8C15A), 1.0f);

    public static Choreography create() {
        return Choreography.builder("framework_test_formation")
                .stage(Stage.ANTICIPATION, 20)
                .stage(Stage.MANIFESTATION, 20)
                .stage(Stage.IMPACT, 6)
                .stage(Stage.AFTERMATH, 24)
                // Anticipation: a low hum, and jade motes spiral in towards the centre.
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> w(ctx).sound(Sound.BLOCK_BEACON_AMBIENT, w(ctx).origin(), 1f, 0.6f))
                .during(Stage.ANTICIPATION, 0, 19, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    double r = RADIUS * (1 - t / 20.0) + 0.3;
                    for (int i = 0; i < 6; i++) {
                        double a = (Math.PI * 2 * i / 6) + t * 0.25;
                        fx.particle(Particle.DUST, fx.origin().add(Math.cos(a) * r, 0.2 + t * 0.03, Math.sin(a) * r), 2, 0.02, 0, JADE);
                    }
                })
                // Manifestation: jade pillars rise out of the ground in a ring (one interpolated move each).
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, fx.origin(), 1f, 0.8f);
                    List<Entity> pillars = fx.group("pillars");
                    for (int i = 0; i < PILLARS; i++) {
                        double a = Math.PI * 2 * i / PILLARS;
                        Location at = fx.origin().add(Math.cos(a) * RADIUS, 0, Math.sin(a) * RADIUS);
                        BlockDisplay d = fx.spawn(at, BlockDisplay.class, e -> {
                            e.setBlock(Material.EMERALD_BLOCK.createBlockData());
                            e.setBrightness(new Display.Brightness(15, 15));
                            e.setTransformation(scale(0.35f, 0.01f));
                        });
                        if (d != null) pillars.add(d);
                    }
                })
                .at(Stage.MANIFESTATION, 2, (ctx, t) -> {
                    for (Entity e : w(ctx).group("pillars")) move((Display) e, 14, scale(0.35f, 1.6f));
                })
                .during(Stage.MANIFESTATION, 4, 19, 4, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    for (Entity e : fx.group("pillars")) {
                        fx.particle(Particle.END_ROD, e.getLocation().add(0, 1.7, 0), 1, 0.05, 0.01);
                    }
                })
                // Impact: a bright burst at the centre.
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Location c = fx.origin().add(0, 1, 0);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, c, 0.6f, 1.6f);
                    fx.sound(Sound.BLOCK_BELL_RESONATE, c, 1f, 1.2f);
                    fx.particle(Particle.FLASH, c, 1, 0, 0, Color.WHITE);
                    fx.particle(Particle.DUST, c, 60, 1.2, 0, GOLD);
                })
                .at(Stage.IMPACT, 1, Quality.FULL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    for (int i = 0; i < 24; i++) {
                        double a = Math.PI * 2 * i / 24;
                        fx.particle(Particle.DUST, fx.origin().add(Math.cos(a) * RADIUS, 0.1, Math.sin(a) * RADIUS), 2, 0.05, 0, GOLD);
                    }
                })
                // Aftermath: the pillars sink back and fade; petals drift.
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    for (Entity e : w(ctx).group("pillars")) move((Display) e, 18, scale(0.05f, 0.01f));
                })
                .during(Stage.AFTERMATH, 0, 20, 5, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.particle(Particle.CHERRY_LEAVES, fx.origin().add(0, 2, 0), 6, 1.5, 0);
                })
                .build();
    }

    private static WorldFx w(FxContext ctx) {
        return (WorldFx) ctx;
    }

    /** A column centred on the entity's block, {@code width} wide and {@code height} tall. */
    private static Transformation scale(float width, float height) {
        return new Transformation(new Vector3f(-width / 2, 0, -width / 2), new AxisAngle4f(),
                new Vector3f(width, height, width), new AxisAngle4f());
    }

    /** Client-side smooth move to a new transformation over {@code ticks} (no per-tick server packets). */
    private static void move(Display d, int ticks, Transformation to) {
        if (!d.isValid()) return;
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformation(to);
    }
}
