package com.ascendinggens.fx.bukkit;

import com.ascendinggens.assets.Assets;
import com.ascendinggens.fx.rig.Rig;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.joml.Matrix4f;

/**
 * One part of a {@link Rig} in the world: an item display per bone (of the bone's subtree), all standing at one anchor
 * and placed by their transformation only, so the whole part moves with client-side interpolation and no teleports.
 * Pose the part ({@link #pose()}), then {@link #apply} a placement; the displays glide there.
 *
 * <p>A part starts invisible (scale 0): the first {@code apply} shows it. Displays belong to the effect and are
 * removed with it; bones above a viewer's quality are simply not sent to that viewer.
 */
public final class RigInstance {

    private final WorldFx fx;
    private final Rig rig;
    private final int[] bones;
    private final ItemDisplay[] displays;
    private final Rig.Pose pose;
    private final Matrix4f[] world;
    private final Matrix4f tmp = new Matrix4f();
    private String variant = "";
    private boolean hidden = true;

    private RigInstance(WorldFx fx, Rig rig, int[] bones, ItemDisplay[] displays) {
        this.fx = fx;
        this.rig = rig;
        this.bones = bones;
        this.displays = displays;
        this.pose = rig.pose();
        this.world = new Matrix4f[rig.bones().size()];
    }

    /** Spawns the bone {@code root} and its children at {@code anchor} (keep placements within ~60 blocks of it). */
    public static RigInstance spawn(WorldFx fx, Rig rig, String root, Location anchor) {
        int[] bones = rig.subtree(rig.bone(root));
        ItemDisplay[] displays = new ItemDisplay[bones.length];
        Location at = WorldFx.flat(anchor);
        for (int k = 0; k < bones.length; k++) {
            Rig.Bone b = rig.bones().get(bones[k]);
            if (b.asset() == null) continue;
            displays[k] = fx.spawn(at, ItemDisplay.class, b.tier(), false, e -> {
                e.setItemStack(Assets.get().item(b.asset()));
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformation(Actor.decompose(new Matrix4f().scale(0f)));
                e.setViewRange(4.0f);
                e.setShadowRadius(0);
            });
        }
        return new RigInstance(fx, rig, bones, displays);
    }

    public Rig rig() { return rig; }

    /** The part's pose: reset it and add clips / turns before each {@link #apply}. */
    public Rig.Pose pose() { return pose; }

    public boolean hidden() { return hidden; }

    /**
     * Glides every bone to the current pose with the root pivot placed by {@code place} (relative to the anchor), over
     * {@code ticks} client ticks.
     */
    public void apply(Matrix4f place, int ticks) {
        pose.solve(bones, place, world);
        for (int k = 0; k < bones.length; k++) {
            ItemDisplay d = displays[k];
            if (d == null || !d.isValid()) continue;
            Rig.Bone b = rig.bones().get(bones[k]);
            tmp.set(world[bones[k]]).scale(b.modelScale());
            if (b.lit()) tmp.scale(1, WorldFx.STAND, 1);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(ticks);
            d.setTransformation(Actor.decompose(tmp));
        }
        hidden = false;
    }

    /** Shrinks the part to nothing where it is over {@code ticks} (entering a gate, sinking into the ground). */
    public void hide(int ticks) {
        if (hidden) return;
        for (int k = 0; k < bones.length; k++) {
            ItemDisplay d = displays[k];
            if (d == null || !d.isValid()) continue;
            tmp.set(world[bones[k]]).scale(0.001f);
            if (rig.bones().get(bones[k]).lit()) tmp.scale(1, WorldFx.STAND, 1);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(ticks);
            d.setTransformation(Actor.decompose(tmp));
        }
        hidden = true;
    }

    /** Marks the part as gone after an {@link #apply} that shrank it away (it is not updated any more). */
    void hideAfter() {
        hidden = true;
    }

    /** Swaps every bone to a variant of its model ("_f1".."_f3" dissolve frames; "" = the normal model). */
    public void variant(String suffix) {
        if (suffix.equals(variant)) return;
        variant = suffix;
        for (int k = 0; k < bones.length; k++) {
            ItemDisplay d = displays[k];
            if (d == null || !d.isValid()) continue;
            String asset = rig.bones().get(bones[k]).asset();
            d.setItemStack(suffix.isEmpty() ? Assets.get().item(asset) : Assets.get().variant(asset, suffix));
        }
    }

    /** The current world matrix (relative to the anchor) of a bone of this part, after the last {@link #apply}. */
    public Matrix4f bone(String name) {
        return world[rig.bone(name)];
    }

    public void remove() {
        for (int k = 0; k < displays.length; k++) {
            if (displays[k] != null) fx.despawn(displays[k]);
            displays[k] = null;
        }
        hidden = true;
    }
}
