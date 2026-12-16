package com.ascendinggens.fx.bukkit;

import com.abyssalgens.util.CustomModels;
import com.ascendinggens.assets.Assets;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.anim.Curve;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * A piece of pure light in the world: a glow, a beam, a bolt, a formation. Its art is painted as light texels
 * (art/vfx/light.py): the pack's shader draws them unshaded, at their own opacity, in the colour and strength this class
 * puts on the item. So unlike ordinary sprites a light can take any colour and really fade.
 *
 * <pre>
 * Light.of(fx, "vfx.trib.ring").at(feet).flat().size(Curve...).color(0x7DF0C4).alpha(Curve...).spin(0.5f).life(40).show();
 * </pre>
 * Every light model is one block big, so sizes are blocks. Calls that are refused (quality tier, entity budget) show
 * nothing and return null from {@link #show()}.
 */
public final class Light {

    /** Where the light is at an age, relative to its anchor. */
    @FunctionalInterface
    public interface Move {
        void at(float age, Vector3f out);
    }

    private static final int WHITE = 0xFFFFFF;
    private static final Map<String, ItemStack> ITEMS = new HashMap<>();

    private final WorldFx fx;
    private final String asset;
    private Location at;
    private Supplier<Location> follow;
    private Quality tier = Quality.MINIMAL;
    private boolean flash;
    private Display.Billboard face = Display.Billboard.CENTER;
    private Quaternionf turn = new Quaternionf();
    private Move move;
    private Curve width = Curve.constant(1), height, alpha = Curve.constant(1);
    private float spin, spin0;
    private int color = WHITE, life = 20, step = 2;
    private int frameCount, frameTicks;
    private Actor.Motion motion;

    private Light(WorldFx fx, String asset) {
        this.fx = fx;
        this.asset = asset;
    }

    public static Light of(WorldFx fx, String asset) { return new Light(fx, asset); }

    public Light at(Location at) { this.at = at; return this; }

    /** Stays with something that moves (an aura on its cultivator): asked for its place every step. */
    public Light follow(Supplier<Location> place) { this.follow = place; return this; }

    public Light tier(Quality tier) { this.tier = tier; return this; }

    /** A bright full-view flash: viewers with reduced flashes don't get it. */
    public Light flash() { this.flash = true; return this; }

    /** Always turned to the viewer (the default). */
    public Light facing() { this.face = Display.Billboard.CENTER; return this; }

    /** Stands upright and turns to the viewer around its own axis (beams, bolts). */
    public Light upright() { this.face = Display.Billboard.VERTICAL; return this; }

    /** Lies on the ground (or overhead), seen from both sides. */
    public Light flat() { return turned(new Quaternionf().rotationX((float) (-Math.PI / 2))); }

    /** A fixed direction: the light's picture faces +Z before {@code turn}. */
    public Light turned(Quaternionf turn) {
        this.face = Display.Billboard.FIXED;
        this.turn = turn;
        return this;
    }

    public Light size(Curve both) { this.width = both; this.height = null; return this; }

    public Light size(double both) { return size(Curve.constant(both)); }

    public Light size(Curve width, Curve height) { this.width = width; this.height = height; return this; }

    public Light alpha(Curve alpha) { this.alpha = alpha; return this; }

    public Light alpha(double alpha) { return alpha(Curve.constant(alpha)); }

    /** 0xRRGGBB; only neutral art takes a colour, painted art should stay white. */
    public Light color(int rgb) { this.color = rgb; return this; }

    /** Turns in its own plane, degrees a tick, from {@code start} degrees. */
    public Light spin(float perTick, float start) { this.spin = perTick; this.spin0 = start; return this; }

    public Light move(Move move) { this.move = move; return this; }

    /** Writes the whole transformation itself (size and spin are then ignored). */
    public Light motion(Actor.Motion motion) {
        this.motion = motion;
        this.face = Display.Billboard.FIXED;
        return this;
    }

    public Light life(int ticks) { this.life = ticks; return this; }

    public Light step(int ticks) { this.step = ticks; return this; }

    /** A flipbook of {@code count} frames ({@code _0.._n}), {@code ticksEach} each; the last one stays. */
    public Light frames(int count, int ticksEach) { this.frameCount = count; this.frameTicks = Math.max(1, ticksEach); return this; }

    public Actor show() {
        Curve h = height == null ? width : height;
        Actor.Motion m = motion != null ? motion : (age, out) -> {
            if (move != null) {
                Vector3f v = new Vector3f();
                move.at(age, v);
                out.translate(v);
            }
            out.rotate(turn);
            if (spin != 0 || spin0 != 0) out.rotateZ((float) Math.toRadians(spin0 + spin * age));
            out.scale(Math.max(0.002f, width.f(age)), Math.max(0.002f, h.f(age)), 1);
        };
        boolean carried = face != Display.Billboard.FIXED || follow != null;
        Location anchor = WorldFx.flat(follow != null ? follow.get() : at);
        Matrix4f m0 = new Matrix4f();
        m.at(0, m0);
        Location start = anchor;
        if (carried) {
            Vector3f t = m0.getTranslation(new Vector3f());
            m0.setTranslation(0, 0, 0);
            start = anchor.clone().add(t.x, t.y, t.z);
        }
        IntFunction<ItemStack> look = age -> item(frameCount <= 0 ? asset : asset + "_" + Math.min(frameCount - 1, age / frameTicks), color, alpha.f(age));
        ItemDisplay d = fx.spawn(start, ItemDisplay.class, tier, flash, e -> {
            e.setItemStack(look.apply(0));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setBillboard(face);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTransformation(Actor.decompose(m0));
            e.setViewRange(5.0f);
            e.setShadowRadius(0);
        });
        Actor a = fx.actor(d, life, step, m);
        if (a == null) return null;
        if (follow != null) a.carry(() -> WorldFx.flat(follow.get()));
        else if (carried) a.carry(anchor);
        return a.look(look);
    }

    /**
     * The asset's item at a colour and strength (0..1). Strength is rounded to sixteenths: what the eye can tell apart,
     * and few enough for the items to be shared between lights.
     */
    public static ItemStack item(String asset, int rgb, float strength) {
        int s = Math.max(0, Math.min(16, Math.round(strength * 16)));
        if (ITEMS.size() > 4096) ITEMS.clear();
        return ITEMS.computeIfAbsent(asset + '|' + rgb + '|' + s, k -> {
            Assets assets = Assets.get();
            int f = asset.lastIndexOf('_');
            boolean frame = f > 0 && asset.substring(f + 1).chars().allMatch(Character::isDigit) && !assets.catalog().itemIds().contains(asset);
            ItemStack item = (frame ? assets.variant(asset.substring(0, f), asset.substring(f)) : assets.item(asset)).clone();
            int max = Math.max(1, Math.max(rgb >> 16 & 255, Math.max(rgb >> 8 & 255, rgb & 255)));
            float g = s / 16f * 255 / max;
            Color c = Color.fromRGB(channel(rgb >> 16 & 255, g), channel(rgb >> 8 & 255, g), channel(rgb & 255, g));
            CustomModelData old = item.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
            CustomModelData.Builder b = CustomModelData.customModelData();
            if (old != null) b.addFloats(old.floats());
            item.setData(DataComponentTypes.CUSTOM_MODEL_DATA, b.addColor(c).build());
            return item;
        });
    }

    private static int channel(int v, float gain) { return Math.max(0, Math.min(255, Math.round(v * gain))); }

    /** Forget prepared items (after the assets were reloaded). */
    public static void clearCache() { ITEMS.clear(); }

    /**
     * The turn that lays a picture's +X along {@code dir} with its face as far as possible towards {@code toEye}
     * (threads, arcs and chains drawn between two points).
     */
    public static Quaternionf along(Vector3f dir, Vector3f toEye) {
        Vector3f x = new Vector3f(dir);
        if (x.lengthSquared() < 1e-9f) x.set(1, 0, 0);
        x.normalize();
        Vector3f z = new Vector3f(toEye).sub(new Vector3f(x).mul(toEye.dot(x)));
        if (z.lengthSquared() < 1e-6f) z.set(0, 1, 0).sub(new Vector3f(x).mul(x.y));
        if (z.lengthSquared() < 1e-6f) z.set(0, 0, 1);
        z.normalize();
        Vector3f y = new Vector3f(z).cross(x);
        return new Quaternionf().setFromNormalized(new org.joml.Matrix3f(x, y, z));
    }
}
