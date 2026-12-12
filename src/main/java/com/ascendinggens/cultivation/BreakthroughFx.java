package com.ascendinggens.cultivation;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxContext;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.bukkit.WorldFx;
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
 * Realm breakthrough (short form of a Heavenly Tribulation; the full tribulation is a Phase 2 feature).
 * Anticipation: Qi spirals inward and the sky rumbles. Manifestation: a ring of eight formation stones in the realm's
 * colour rises around the player and a pillar of light grows overhead. Impact: thunder, flash, a burst of the realm
 * colour and gold. Aftermath: the ring sinks, motes rise. NOT YET REVIEWED IN A CLIENT.
 */
public final class BreakthroughFx {

    private BreakthroughFx() {}

    public static Choreography create(Color realmColor, boolean shortVersion) {
        Particle.DustOptions realm = new Particle.DustOptions(realmColor, 1.4f);
        Particle.DustOptions gold = new Particle.DustOptions(Color.fromRGB(0xE8C15A), 1.1f);
        int build = shortVersion ? 12 : 30;
        return Choreography.builder(shortVersion ? "breakthrough_short" : "breakthrough")
                .stage(Stage.ANTICIPATION, build)
                .stage(Stage.MANIFESTATION, shortVersion ? 12 : 24)
                .stage(Stage.IMPACT, 6)
                .stage(Stage.AFTERMATH, 30)
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ITEM_TRIDENT_THUNDER, fx.origin(), 0.5f, 0.6f);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, fx.origin(), 0.8f, 0.7f);
                })
                .during(Stage.ANTICIPATION, 0, build - 1, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    double k = 1 - t / (double) build;
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * 2 * i / 8 + t * 0.3;
                        double r = 0.6 + 3.2 * k;
                        fx.particle(Particle.DUST, fx.origin().add(Math.cos(a) * r, 0.1 + (1 - k) * 1.8, Math.sin(a) * r), 2, 0.03, 0, realm);
                    }
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, fx.origin(), 1f, 0.6f);
                    List<Entity> stones = fx.group("stones");
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * 2 * i / 8;
                        Location at = fx.origin().add(Math.cos(a) * 2.2, -0.2, Math.sin(a) * 2.2);
                        at.setYaw((float) Math.toDegrees(-a));
                        BlockDisplay d = fx.spawn(at, BlockDisplay.class, e -> {
                            e.setBlock(Material.POLISHED_DIORITE.createBlockData());
                            e.setGlowing(true);
                            e.setGlowColorOverride(realmColor);
                            e.setBrightness(new Display.Brightness(15, 15));
                            e.setTransformation(box(0.4f, 0.01f, 0.25f));
                        });
                        if (d != null) stones.add(d);
                    }
                    BlockDisplay pillar = fx.spawn(fx.origin(), BlockDisplay.class, e -> {
                        e.setBlock(Material.WHITE_STAINED_GLASS.createBlockData());
                        e.setBrightness(new Display.Brightness(15, 15));
                        e.setTransformation(box(0.05f, 0.01f, 0.05f));
                    });
                    if (pillar != null) fx.group("pillar").add(pillar);
                })
                .at(Stage.MANIFESTATION, 1, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int ticks = Math.max(6, fx.choreography().length(Stage.MANIFESTATION) - 2);
                    for (Entity e : fx.group("stones")) move((Display) e, ticks, box(0.4f, 1.4f, 0.25f));
                    for (Entity e : fx.group("pillar")) move((Display) e, ticks, box(0.7f, 24f, 0.7f));
                })
                .during(Stage.MANIFESTATION, 2, 22, 3, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    for (Entity e : fx.group("stones")) {
                        fx.particle(Particle.END_ROD, e.getLocation().add(0, 1.5, 0), 1, 0.05, 0.01);
                    }
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Location c = fx.origin().add(0, 1, 0);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, c, 0.8f, 1.0f);
                    fx.sound(Sound.UI_TOAST_CHALLENGE_COMPLETE, c, 1f, 1.0f);
                    fx.particle(Particle.FLASH, c, 1, 0, 0, Color.WHITE);
                    fx.particle(Particle.DUST, c, 80, 1.5, 0, realm);
                    fx.particle(Particle.DUST, c, 50, 2.2, 0, gold);
                })
                .at(Stage.IMPACT, 1, Quality.FULL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    for (int i = 0; i < 36; i++) {
                        double a = Math.PI * 2 * i / 36;
                        fx.particle(Particle.DUST, fx.origin().add(Math.cos(a) * 3.5, 0.15, Math.sin(a) * 3.5), 1, 0.02, 0, gold);
                    }
                })
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    for (Entity e : fx.group("stones")) move((Display) e, 20, box(0.4f, 0.01f, 0.25f));
                    for (Entity e : fx.group("pillar")) move((Display) e, 12, box(0.02f, 24f, 0.02f));
                })
                .during(Stage.AFTERMATH, 0, 24, 4, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.particle(Particle.DUST, fx.origin().add(0, 0.5 + t * 0.08, 0), 8, 1.2, 0, realm);
                })
                .build();
    }

    private static WorldFx w(FxContext ctx) {
        return (WorldFx) ctx;
    }

    private static Transformation box(float w, float h, float d) {
        return new Transformation(new Vector3f(-w / 2, 0, -d / 2), new AxisAngle4f(), new Vector3f(w, h, d), new AxisAngle4f());
    }

    private static void move(Display d, int ticks, Transformation to) {
        if (!d.isValid()) return;
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformation(to);
    }
}
