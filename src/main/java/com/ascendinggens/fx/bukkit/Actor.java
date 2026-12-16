package com.ascendinggens.fx.bukkit;

import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * One display entity animated by a function of time: {@link Motion} says where it is at any age, the actor samples it
 * every {@code step} ticks one step ahead and lets the client glide there, so eased and curved motion stays smooth at
 * a fraction of the packets of a per-tick update. When its life is over the entity is removed (and its budget slot
 * freed) without waiting for the effect to end.
 *
 * <p>Item frames ({@link #frames}) swap the displayed item at set ages: flipbook animation, and the dissolve at the end
 * of a sprite's life (item displays have no opacity, so a fade is a few pre-made frames).
 */
public final class Actor implements WorldFx.Ticker {

    /** Writes the transformation at {@code age} ticks (may be fractional) into {@code out} (translate, rotate, scale). */
    @FunctionalInterface
    public interface Motion {
        void at(float age, Matrix4f out);
    }

    private record Swap(int age, ItemStack item) {}

    private final WorldFx fx;
    private final Display display;
    private final int life, step;
    private final Motion motion;
    private final List<Swap> swaps = new ArrayList<>();
    private final Matrix4f m = new Matrix4f();
    private int age;
    private boolean started, done;
    private Runnable onEnd;
    private java.util.function.Supplier<org.bukkit.Location> carry;
    private java.util.function.IntFunction<ItemStack> look;
    private ItemStack shown;
    private final Vector3f offset = new Vector3f();

    Actor(WorldFx fx, Display display, int life, int step, Motion motion) {
        this.fx = fx;
        this.display = display;
        this.life = Math.max(1, life);
        this.step = Math.max(1, step);
        this.motion = motion;
    }

    public Display display() { return display; }

    public int age() { return age; }

    public boolean done() { return done; }

    /** Shows {@code item} from {@code atAge} on. */
    public Actor frame(int atAge, ItemStack item) {
        swaps.add(new Swap(atAge, item));
        return this;
    }

    /** A flipbook: {@code items} in turn, {@code ticksEach} ticks each, starting at {@code fromAge}. */
    public Actor frames(int fromAge, int ticksEach, List<ItemStack> items) {
        for (int i = 0; i < items.size(); i++) swaps.add(new Swap(fromAge + i * ticksEach, items.get(i)));
        return this;
    }

    /**
     * Moves the entity itself instead of translating its model: the motion's translation is taken from {@code anchor}
     * and the display is teleported there with client-side interpolation. Billboards need this: a billboard turns its
     * whole transformation to the camera, translation included, so a translated billboard moves in the viewer's axes
     * (each viewer would see it fly a different way).
     */
    Actor carry(org.bukkit.Location anchor) {
        org.bukkit.Location fixed = anchor.clone();
        return carry(() -> fixed);
    }

    /** As above, with an anchor that moves (a light that stays with a player). */
    Actor carry(java.util.function.Supplier<org.bukkit.Location> anchor) {
        this.carry = anchor;
        return this;
    }

    /**
     * The item shown at each age, asked every tick and only sent when it is another one than before (compared by
     * identity, so hand out shared items): flipbooks and fades of {@link Light}.
     */
    Actor look(java.util.function.IntFunction<ItemStack> look) {
        this.look = look;
        return this;
    }

    /** Runs when the actor's life ends (not when the whole effect is cancelled). */
    public Actor onEnd(Runnable r) {
        this.onEnd = r;
        return this;
    }

    /** Ends the actor now. */
    public void remove() {
        if (done) return;
        done = true;
        fx.despawn(display);
    }

    /** One server tick. Returns true when the actor is finished. */
    @Override
    public boolean tick() {
        if (done) return true;
        if (!display.isValid()) {
            done = true;
            return true;
        }
        if (!started) {
            // The spawn tick: the client receives the entity with its first pose. A transformation set in the same
            // tick would replace that pose instead of being interpolated to, so motion starts on the next tick.
            started = true;
            return false;
        }
        if (age >= life) {
            remove();
            if (onEnd != null) onEnd.run();
            return true;
        }
        if (!swaps.isEmpty() && display instanceof ItemDisplay id) {
            for (Swap s : swaps) if (s.age == age) id.setItemStack(s.item);
        }
        if (look != null && display instanceof ItemDisplay id) {
            ItemStack now = look.apply(age);
            if (now != shown) {
                id.setItemStack(now);
                shown = now;
            }
        }
        if (age % step == 0) {
            int span = Math.min(step, life - age);
            motion.at(age + span, m.identity());
            if (carry != null) {
                m.getTranslation(offset);
                m.setTranslation(0, 0, 0);
                display.setTeleportDuration(span);
                display.teleport(carry.get().clone().add(offset.x, offset.y, offset.z));
            }
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(span);
            display.setTransformation(decompose(m));
        }
        age++;
        return false;
    }

    /**
     * translate x rotate x scale matrices only (what Motion builds); avoids the general (and slower) SVD path. A mirrored
     * matrix (negative determinant, see {@link WorldFx#sprite}) keeps its sign on the Y scale.
     */
    static Transformation decompose(Matrix4f m) {
        Vector3f t = m.getTranslation(new Vector3f());
        Vector3f s = m.getScale(new Vector3f());
        if (s.x < 1e-6f || s.y < 1e-6f || s.z < 1e-6f) return new Transformation(t, new Quaternionf(), s, new Quaternionf());
        if (m.determinant3x3() < 0) {
            Quaternionf r = new Matrix4f(m).scale(1, -1, 1).getUnnormalizedRotation(new Quaternionf());
            return new Transformation(t, r, s.mul(1, -1, 1), new Quaternionf());
        }
        return new Transformation(t, m.getUnnormalizedRotation(new Quaternionf()), s, new Quaternionf());
    }
}
