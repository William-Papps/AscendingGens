package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Frames;
import com.ascendinggens.fx.anim.Path3;
import com.ascendinggens.fx.bukkit.Serpent;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.fx.rig.Rig;
import com.ascendinggens.fx.rig.Rigs;
import org.bukkit.Location;
import org.joml.Vector3d;

/**
 * The dragon rig flown along a path: the layout, girth and everyday poses shared by every technique that shows a
 * dragon that is not Dragon's Descent itself (the river dragon, the carp become a dragon). The colour is the rig:
 * {@code dragon} (jade), {@code dragon_azure}, {@code dragon_gold}.
 */
public final class SpiritDragon {
    private SpiritDragon() {}

    static final double HEAD_LENGTH = 2.25, SPACING = 0.75;
    static final float HEAD_SCALE = 1.25f;

    private static double girth(double t) {
        return t < 0.62 ? 0.82 + 0.26 * Math.sin(Math.PI / 2 * Math.min(1, t * 1.6)) : 0.30 + 0.78 * Math.pow(1 - (t - 0.62) / 0.38, 0.9);
    }

    /** Blocks from the head's pivot to the tip of the snout. */
    public static double reach(float scale) {
        return HEAD_LENGTH * HEAD_SCALE * scale;
    }

    /** Blocks from the head's pivot to the end of the tail (with a little to spare). */
    public static double body(float scale, int segments) {
        double body = 0.25 * scale;
        for (int i = 0; i < segments; i++) body += SPACING * scale * girth(i / (double) Math.max(1, segments - 1));
        return body + 2.5 * scale;
    }

    /**
     * @param travel how far the head's pivot is along the path at each tick; start it at {@code -reach} so the dragon
     *               comes out of the path's first point nose first, end it at {@code path.length() + body} so the
     *               whole body leaves through its last
     * @param roar   0..1 over time: how wide the roar clip is open (null: never)
     */
    public static Serpent fly(WorldFx fx, String rigName, Location anchor, Path3 path, Vector3d hint, Curve travel, float scale, int segments, Curve roar, int step) {
        Rig rig = Rigs.get(rigName);
        int fore = Math.max(1, segments / 4), hind = Math.max(fore + 2, segments * 2 / 3);
        Serpent.Layout layout = new Serpent.Layout()
                .head("head", HEAD_SCALE, HEAD_LENGTH)
                .segments(segments, SPACING, i -> i % 2 == 1 ? "seg_b" : i < 5 ? "seg_n" : "seg_a")
                .girth(SpiritDragon::girth)
                .legs("seg_a", fore, hind)
                .tail("tail", 0.62f);
        Frames frames = Frames.along(path, hint, 0.35, 40);
        return new Serpent(fx, rig, layout, anchor, path, frames, travel, scale, step)
                .wave(Curve.constant(0.6), 8.5 * Math.max(0.6, scale / 1.3), 0.34)
                .bank(Curve.constant(3.2))
                .headPose((pose, age) -> {
                    pose.clip("idle", age, 1f);
                    float open = roar == null ? 0 : roar.f(age);
                    if (open > 0) pose.clip("roar", 10 + 8 * (float) Math.abs(Math.sin(age * 0.25f)), open);
                    float flutter = (float) Math.sin(age * 0.33);
                    pose.turn("whisker_l", 0, 40 + 9 * flutter, 6 * flutter);
                    pose.turn("whisker_l2", 0, 24 + 14 * (float) Math.sin(age * 0.33 - 1.1), 0);
                    pose.turn("whisker_r", 0, -(40 + 9 * flutter), -6 * flutter);
                    pose.turn("whisker_r2", 0, -(24 + 14 * (float) Math.sin(age * 0.33 - 1.1)), 0);
                })
                .legPose((pose, pair, side, age) -> {
                    float paddle = (float) Math.sin(age * 0.21 + pair * 2.4 + (side > 0 ? 0 : 0.8));
                    pose.turn(side > 0 ? "leg_l" : "leg_r", 46 + 9 * paddle, 0, side * 8);
                    pose.turn(side > 0 ? "foot_l" : "foot_r", 28 + 12 * paddle, 0, 0);
                });
    }
}
