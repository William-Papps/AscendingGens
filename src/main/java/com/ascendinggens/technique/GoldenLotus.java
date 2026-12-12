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
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * GOLDEN LOTUS (pickaxe EXPLOSION). A lotus bud rises from the struck ore, its petals open, the golden seed pod
 * flares and releases a ring of light over the blast radius; the petals fold away and drift up.
 * Mastery: 8 petals / +outer ring / gold-tipped outer ring / divine: three rings and a lingering halo.
 * NOT YET REVIEWED IN A CLIENT.
 */
public final class GoldenLotus implements TechniqueVisual {

    private static final Particle.DustOptions GOLD = FxKit.dust(0xE8C15A, 1.1f);
    private static final Particle.DustOptions IVORY = FxKit.dust(0xF5F0E1, 0.9f);

    @Override
    public Choreography create(ProcInfo p) {
        int rings = switch (p.mastery()) { case 0 -> 1; case 1, 2 -> 2; default -> 3; };
        double radius = Math.max(1.5, Math.min(5, p.size()));
        return Choreography.builder("golden_lotus")
                .stage(Stage.ANTICIPATION, 6)
                .stage(Stage.MANIFESTATION, 12)
                .stage(Stage.IMPACT, 4)
                .stage(Stage.AFTERMATH, 14)
                .during(Stage.ANTICIPATION, 0, 5, 1, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    Location c = base(fx);
                    double r = 1.6 * (1 - t / 6.0) + 0.2;
                    for (int i = 0; i < 5; i++) {
                        double a = Math.PI * 2 * i / 5 + t * 0.5;
                        fx.particle(Particle.DUST, c.clone().add(Math.cos(a) * r, 0.2, Math.sin(a) * r), 1, 0, 0, GOLD);
                    }
                    if (t == 0) fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, c, 0.9f, 1.4f);
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    Location c = base(fx);
                    fx.sound(Sound.BLOCK_CHERRY_LEAVES_PLACE, c, 1f, 1.2f);
                    List<Entity> petals = fx.group("petals");
                    for (int ring = 0; ring < rings; ring++) {
                        int n = 8;
                        Material m = ring == 0 ? Material.PINK_STAINED_GLASS
                                : (p.mastery() >= 2 && ring == rings - 1 ? Material.YELLOW_STAINED_GLASS : Material.WHITE_STAINED_GLASS);
                        float len = 0.55f + ring * 0.2f;
                        for (int i = 0; i < n; i++) {
                            double a = Math.PI * 2 * (i + ring * 0.5) / n;
                            final int rr = ring;
                            BlockDisplay d = fx.spawn(c, BlockDisplay.class, e -> {
                                e.setBlock(m.createBlockData());
                                e.setBrightness(new Display.Brightness(15, 15));
                                e.setTransformation(petal(a, 0.05, 0.12f + rr * 0.04f, len, 0.12f));
                            });
                            if (d != null) {
                                petals.add(d);
                                fx.put("a" + d.getEntityId(), a);
                                fx.put("ring" + d.getEntityId(), rr);
                            }
                        }
                    }
                    BlockDisplay pod = fx.spawn(c, BlockDisplay.class, e -> {
                        e.setBlock(Material.GOLD_BLOCK.createBlockData());
                        e.setBrightness(new Display.Brightness(15, 15));
                        e.setTransformation(FxKit.box(0.01f, 0.01f, 0.01f));
                    });
                    if (pod != null) fx.group("pod").add(pod);
                })
                .at(Stage.MANIFESTATION, 1, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    // bud: petals grow to full length, nearly upright
                    for (Entity e : fx.group("petals")) {
                        double a = fx.get("a" + e.getEntityId());
                        int ring = fx.get("ring" + e.getEntityId());
                        FxKit.morph((Display) e, 5, petal(a, 0.25 + ring * 0.12, 0.12f + ring * 0.04f, 0.55f + ring * 0.2f, 0.12f));
                    }
                    for (Entity e : fx.group("pod")) FxKit.morph((Display) e, 5, FxKit.box(0.22f, 0.18f, 0.22f));
                })
                .at(Stage.MANIFESTATION, 6, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    // bloom: petals fall open, outer rings open wider
                    for (Entity e : fx.group("petals")) {
                        double a = fx.get("a" + e.getEntityId());
                        int ring = fx.get("ring" + e.getEntityId());
                        FxKit.morph((Display) e, 6, petal(a, 0.9 + ring * 0.25, 0.16f + ring * 0.05f, 0.6f + ring * 0.22f, 0.14f));
                    }
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, base(fx), 0.8f, 1.6f);
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    Location c = base(fx).add(0, 0.3, 0);
                    fx.sound(Sound.BLOCK_BELL_USE, c, 0.9f, 1.5f);
                    fx.sound(Sound.ENTITY_PLAYER_LEVELUP, c, 0.5f, 1.8f);
                    fx.particle(Particle.FLASH, c, 1, 0, 0, Color.fromRGB(0xFFF1B8));
                    fx.particle(Particle.DUST, c, 24, 0.3, 0, GOLD);
                    FxKit.ring(fx, base(fx).add(0, 0.1, 0), radius, (int) (radius * 10), Particle.DUST, GOLD);
                })
                .at(Stage.IMPACT, 2, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    FxKit.ring(fx, base(fx).add(0, 0.15, 0), radius * 0.6, (int) (radius * 6), Particle.DUST, IVORY);
                })
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    for (Entity e : fx.group("petals")) {
                        double a = fx.get("a" + e.getEntityId());
                        FxKit.morph((Display) e, 10, petal(a, 0.2, 0.01f, 0.01f, 0.01f));
                    }
                    for (Entity e : fx.group("pod")) FxKit.morph((Display) e, 10, FxKit.box(0.01f, 0.01f, 0.01f));
                })
                .during(Stage.AFTERMATH, 0, 12, 3, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = (WorldFx) ctx;
                    fx.particle(Particle.CHERRY_LEAVES, base(fx).add(0, 0.6 + t * 0.05, 0), 3, 0.6, 0);
                    if (p.mastery() >= 3) FxKit.ring(fx, base(fx).add(0, 1.4, 0), 0.5, 10, Particle.DUST, GOLD);
                })
                .build();
    }

    private static Location base(WorldFx fx) {
        return fx.origin().add(0, 0.55, 0);
    }

    /**
     * One petal: a thin slab of width {@code w}, length {@code len}, thickness {@code d}, its base at the lotus centre,
     * turned to angle {@code a} and tilted outward by {@code tilt} radians (0 = upright).
     */
    static Transformation petal(double a, double tilt, float w, float len, float d) {
        Quaternionf rot = new Quaternionf().rotateY((float) a).rotateX((float) tilt);
        Vector3f baseCentre = new Vector3f(w / 2, 0, d / 2);
        rot.transform(baseCentre);
        Vector3f radial = new Vector3f((float) Math.sin(a), 0, (float) Math.cos(a)).mul(0.08f);
        return new Transformation(radial.sub(baseCentre), rot, new Vector3f(w, len, d), new Quaternionf());
    }
}
