package com.ascendinggens.fx.bukkit;

import com.ascendinggens.fx.rig.Rig;
import org.bukkit.Location;
import org.joml.Matrix4f;

/**
 * A whole rig animated by one function of time: every {@code step} ticks the driver poses the bones and places the
 * root for the moment one step ahead, and the displays glide there (the same look-ahead as {@link Actor}). Creatures
 * that are not serpents (birds, beasts, flowers, anything with a skeleton) are puppets.
 */
public final class Puppet implements WorldFx.Ticker {

    /** Poses the rig and places its root (relative to the anchor, in blocks) at an age in ticks. */
    @FunctionalInterface
    public interface Driver {
        void drive(float age, Rig.Pose pose, Matrix4f place);
    }

    private final RigInstance inst;
    private final int life, step;
    private final Driver driver;
    private final Matrix4f place = new Matrix4f();
    private int age, dissolve;
    private boolean started, done;

    public Puppet(WorldFx fx, Rig rig, String root, Location anchor, int life, int step, Driver driver) {
        this.inst = RigInstance.spawn(fx, rig, root, anchor);
        this.life = life;
        this.step = Math.max(1, step);
        this.driver = driver;
    }

    /** Dissolves over its last {@code ticks} ticks (three texture frames). */
    public Puppet dissolve(int ticks) {
        this.dissolve = ticks;
        return this;
    }

    public RigInstance rig() { return inst; }

    /** A bone's matrix relative to the anchor after the last update (to hang effects on wing tips, mouths, hands). */
    public Matrix4f bone(String name) { return inst.bone(name); }

    public int age() { return age; }

    public boolean done() { return done; }

    @Override
    public boolean tick() {
        if (done) return true;
        if (!started) {                 // the spawn tick: let the clients have the displays first
            started = true;
            inst.pose().reset();
            driver.drive(0, inst.pose(), place.identity());
            inst.apply(place, 0);
            return false;
        }
        if (age >= life) {
            inst.remove();
            done = true;
            return true;
        }
        if (dissolve > 0) {
            int left = life - age, each = Math.max(1, dissolve / 3);
            if (left <= each) inst.variant("_f3");
            else if (left <= each * 2) inst.variant("_f2");
            else if (left <= each * 3) inst.variant("_f1");
        }
        if (age % step == 0) {
            inst.pose().reset();
            driver.drive(Math.min(life, age + step), inst.pose(), place.identity());
            inst.apply(place, Math.min(step, life - age));
        }
        age++;
        return false;
    }
}
