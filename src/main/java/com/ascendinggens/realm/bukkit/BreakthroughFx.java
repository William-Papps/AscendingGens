package com.ascendinggens.realm.bukkit;

import com.ascendinggens.assets.Assets;
import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxContext;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.realm.Realm;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The breakthrough into a new realm (docs/ASSET_SPECIFICATION.md §4). 90 ticks:
 * <ol>
 *   <li>ANTICIPATION (30): qi motes in the realm's colour spiral in and up around the player; a low resonance.</li>
 *   <li>MANIFESTATION (30): a formation seal rises from the ground and turns; a pillar of light grows to 6 blocks;
 *   the realm's emblem forms above the player.</li>
 *   <li>IMPACT (5): flash, a ring burst of light, the bell.</li>
 *   <li>AFTERMATH (25): the pillar thins, the seal sinks, the emblem rises and fades; petals settle.</li>
 * </ol>
 * Visuals come from the assets fx.breakthrough.pillar, fx.breakthrough.seal and realm.emblem.&lt;key&gt;.
 * The heavier Heavenly Tribulation (Phase 2) builds on this.
 */
public final class BreakthroughFx {
    private BreakthroughFx() {}

    public static Choreography create(Realm realm) {
        Color c = parse(realm.color());
        Particle.DustOptions qi = new Particle.DustOptions(c, 1.1f);
        Particle.DustOptions gold = new Particle.DustOptions(Color.fromRGB(0xF2C14E), 1.3f);
        return Choreography.builder("breakthrough_" + realm.key())
                .stage(Stage.ANTICIPATION, 30)
                .stage(Stage.MANIFESTATION, 30)
                .stage(Stage.IMPACT, 5)
                .stage(Stage.AFTERMATH, 25)
                // ---------------------------------------------------------------- anticipation
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, fx.origin(), 1f, 0.6f);
                    Display seal = modelled("fx.breakthrough.seal")
                            ? fx.spawn(fx.origin().add(0, 0.04, 0), ItemDisplay.class, e -> {
                                e.setItemStack(Assets.get().item("fx.breakthrough.seal"));
                                e.setBrightness(new Display.Brightness(15, 15));
                                e.setTransformation(flat(e, 0.01f, 0));
                            })
                            : fx.spawn(fx.origin().add(0, 0.02, 0), BlockDisplay.class, e -> {
                                e.setBlock(Assets.get().material("fx.breakthrough.seal").createBlockData());
                                e.setBrightness(new Display.Brightness(15, 15));
                                e.setTransformation(flat(e, 0.01f, 0));
                            });
                    if (seal != null) fx.group("seal").add(seal);
                })
                .during(Stage.ANTICIPATION, 0, 29, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int motes = ctx.quality() == Quality.FULL ? 10 : ctx.quality() == Quality.REDUCED ? 6 : 3;
                    double r = 3.2 * (1 - t / 30.0) + 0.5;
                    for (int i = 0; i < motes; i++) {
                        double a = Math.PI * 2 * i / motes + t * 0.22;
                        fx.particle(Particle.DUST, fx.origin().add(Math.cos(a) * r, 0.3 + t * 0.06, Math.sin(a) * r), 1, 0.02, 0, qi);
                    }
                })
                .at(Stage.ANTICIPATION, 15, (ctx, t) -> w(ctx).sound(Sound.BLOCK_BEACON_AMBIENT, w(ctx).origin(), 1.2f, 0.8f))
                // ---------------------------------------------------------------- manifestation
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, fx.origin(), 1f, 0.7f);
                    for (Entity e : fx.group("seal")) move((Display) e, 20, flat(e, 3f, (float) Math.PI));
                    Display pillar = modelled("fx.breakthrough.pillar")
                            ? fx.spawn(fx.origin(), ItemDisplay.class, e -> {
                                e.setItemStack(Assets.get().item("fx.breakthrough.pillar"));
                                e.setBrightness(new Display.Brightness(15, 15));
                                e.setTransformation(column(e, 0.05f, 0.01f));
                            })
                            : fx.spawn(fx.origin(), BlockDisplay.class, e -> {
                                e.setBlock(Assets.get().material("fx.breakthrough.pillar").createBlockData());
                                e.setBrightness(new Display.Brightness(15, 15));
                                e.setTransformation(column(e, 0.05f, 0.01f));
                            });
                    if (pillar != null) fx.group("pillar").add(pillar);
                    ItemDisplay emblem = fx.spawn(fx.origin().add(0, 1.2, 0), ItemDisplay.class, e -> {
                        e.setItemStack(Assets.get().item(realm.emblemAsset()));
                        e.setBillboard(Display.Billboard.CENTER);
                        e.setBrightness(new Display.Brightness(15, 15));
                        e.setTransformation(scale(0.01f, 0));
                    });
                    if (emblem != null) fx.group("emblem").add(emblem);
                })
                .at(Stage.MANIFESTATION, 2, (ctx, t) -> {
                    for (Entity e : w(ctx).group("pillar")) move((Display) e, 18, column(e, 0.6f, 6f));
                    for (Entity e : w(ctx).group("emblem")) move((Display) e, 22, scale(0.9f, 1.5f));
                })
                .during(Stage.MANIFESTATION, 4, 29, 3, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.particle(Particle.END_ROD, fx.origin().add(0, 0.5 + t * 0.15, 0), 3, 0.2, 0.02);
                })
                .during(Stage.MANIFESTATION, 0, 29, 5, Quality.FULL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    for (int i = 0; i < 16; i++) {
                        double a = Math.PI * 2 * i / 16 - t * 0.1;
                        fx.particle(Particle.DUST, fx.origin().add(Math.cos(a) * 1.5, 0.08, Math.sin(a) * 1.5), 1, 0, 0, gold);
                    }
                })
                // ---------------------------------------------------------------- impact
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Location mid = fx.origin().add(0, 1.6, 0);
                    fx.sound(Sound.UI_TOAST_CHALLENGE_COMPLETE, mid, 1f, 0.9f);
                    fx.sound(Sound.BLOCK_BELL_RESONATE, mid, 1f, 1.1f);
                    fx.sound(Sound.ENTITY_PLAYER_LEVELUP, mid, 0.8f, 0.7f);
                    fx.particle(Particle.FLASH, mid, 1, 0, 0, Color.WHITE);
                    for (int i = 0; i < 36; i++) {
                        double a = Math.PI * 2 * i / 36;
                        fx.particle(Particle.DUST, fx.origin().add(Math.cos(a) * 2.6, 0.2, Math.sin(a) * 2.6), 2, 0.05, 0, qi);
                    }
                })
                .at(Stage.IMPACT, 2, Quality.FULL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    for (int i = 0; i < 24; i++) {
                        double a = Math.PI * 2 * i / 24;
                        fx.particle(Particle.DUST, fx.origin().add(Math.cos(a) * 3.6, 1.0, Math.sin(a) * 3.6), 1, 0.05, 0, gold);
                    }
                })
                // ---------------------------------------------------------------- aftermath
                .at(Stage.AFTERMATH, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    for (Entity e : fx.group("pillar")) move((Display) e, 18, column(e, 0.02f, 7f));
                    for (Entity e : fx.group("seal")) move((Display) e, 22, flat(e, 0.01f, (float) Math.PI * 2));
                    for (Entity e : fx.group("emblem")) move((Display) e, 24, scale(0.01f, 3.2f));
                })
                .during(Stage.AFTERMATH, 0, 20, 5, Quality.REDUCED, (ctx, t) ->
                        w(ctx).particle(Particle.CHERRY_LEAVES, w(ctx).origin().add(0, 3, 0), 8, 1.6, 0))
                .build();
    }

    private static WorldFx w(FxContext ctx) { return (WorldFx) ctx; }

    private static Color parse(String hex) {
        try {
            return Color.fromRGB(Integer.parseInt(hex.replace("#", ""), 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return Color.WHITE;
        }
    }

    /** True when the asset has a 3D model in the pack (then it is drawn as an item display, else as a block). */
    private static boolean modelled(String id) {
        var a = Assets.get();
        var item = a == null ? null : a.catalog().item(id);
        return item != null && item.hasModel();
    }

    /** The seal lying flat, width blocks across, turned by yaw (an item model faces +z: tipped onto its back). */
    private static Transformation flat(Entity e, float width, float yaw) {
        if (e instanceof ItemDisplay) {
            Quaternionf rot = new Quaternionf().rotateY(yaw).rotateX((float) (-Math.PI / 2));
            float s = width * 1.08f;
            return new Transformation(new Vector3f(), rot, new Vector3f(s, s, s), new Quaternionf());
        }
        return flat(width, yaw);
    }

    /** The pillar standing on the entity's position (an item model is centred: raised by half its height). */
    private static Transformation column(Entity e, float width, float height) {
        if (e instanceof ItemDisplay)
            return new Transformation(new Vector3f(0, height / 2, 0), new AxisAngle4f(), new Vector3f(width, height, width),
                    new AxisAngle4f());
        return column(width, height);
    }

    /** A thin disc (width x width, 0.05 tall) centred on the entity, turned by yaw radians. */
    private static Transformation flat(float width, float yaw) {
        Quaternionf rot = new Quaternionf().rotateY(yaw);
        Vector3f size = new Vector3f(width, 0.05f, width);
        Vector3f offset = new Vector3f(-width / 2, 0, -width / 2).rotate(rot);
        return new Transformation(offset, rot, size, new Quaternionf());
    }

    /** A column (width x height x width) standing on the entity's position, centred. */
    private static Transformation column(float width, float height) {
        return new Transformation(new Vector3f(-width / 2, 0, -width / 2), new AxisAngle4f(),
                new Vector3f(width, height, width), new AxisAngle4f());
    }

    /** An item scaled uniformly, raised by y. */
    private static Transformation scale(float s, float y) {
        return new Transformation(new Vector3f(0, y, 0), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f());
    }

    private static void move(Display d, int ticks, Transformation to) {
        if (!d.isValid()) return;
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformation(to);
    }
}
