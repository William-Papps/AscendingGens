package com.ascendinggens.fx.bukkit;

import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Frames;
import com.ascendinggens.fx.anim.Path3;
import com.ascendinggens.fx.rig.Rig;
import org.bukkit.Location;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * A long segmented creature flying a path: dragons, river serpents, spirit eels. The head follows the path; every body
 * segment reads the same path a fixed distance behind it, so the body traces the head's route through every coil and
 * dive. On top of that the body undulates (a wave travelling from head to tail), banks into turns and keeps a frame
 * that never flips ({@link Frames}).
 *
 * <p>The path has two ends that swallow the creature: before distance 0 a part is not there yet (it emerges from a
 * gate), past the end it is gone (it pours into the ground). {@link #onEmerge} / {@link #onSink} report each part as it
 * crosses, so the choreography can ripple the gate and burst the ground in step with the body.
 *
 * <p>Rig contract: a head bone (with any children: jaw, whiskers), segment bones, optional leg bones named
 * {@code leg_l} / {@code leg_r} (children allowed) laid out against the segment bone {@code legSegment}, and a tail
 * bone. Everything faces +Z. The serpent is a {@link WorldFx.Ticker}: add it to the effect and it flies itself.
 */
public final class Serpent implements WorldFx.Ticker {

    /** Poses the head part for a moment in time (clips, jaw, whiskers). */
    @FunctionalInterface
    public interface HeadPose {
        void pose(Rig.Pose pose, float age);
    }

    /** Poses a leg part: {@code pair} 0 = fore legs, 1 = hind legs; {@code side} +1 left, -1 right. */
    @FunctionalInterface
    public interface LegPose {
        void pose(Rig.Pose pose, int pair, int side, float age);
    }

    @FunctionalInterface
    public interface Crossing {
        /** @param part 0 = head, then the body parts from front to back; @param at where (relative to the anchor) */
        void crossed(int part, Vector3f at);
    }

    /** How the creature is put together. Distances in blocks at scale 1. */
    public static final class Layout {
        String head = "head", tail = "tail", legSegment = "seg_a";
        IntFunction<String> segment = i -> i % 2 == 0 ? "seg_a" : "seg_b";
        int segments = 18;
        double spacing = 0.75, headLength = 2.2, neck = 0.25;
        float headScale = 1.2f, tailScale = 0.62f;
        java.util.function.DoubleUnaryOperator girth = t -> 1;
        int[] legs = {};

        public Layout head(String bone, float scale, double length) { head = bone; headScale = scale; headLength = length; return this; }
        public Layout tail(String bone, float scale) { tail = bone; tailScale = scale; return this; }
        public Layout segments(int count, double spacing, IntFunction<String> bone) { segments = count; this.spacing = spacing; segment = bone; return this; }
        /** Body thickness along the body: 0 = behind the head, 1 = at the tail. */
        public Layout girth(java.util.function.DoubleUnaryOperator girth) { this.girth = girth; return this; }
        /** Segment indices that carry a pair of legs; the leg bones are laid out against {@code layoutSegment}. */
        public Layout legs(String layoutSegment, int... segments) { legSegment = layoutSegment; legs = segments; return this; }
    }

    private static final class Part {
        RigInstance inst;
        double behind;      // blocks behind the head's pivot, along the path
        double reach;       // how far the part extends ahead of its pivot (it has sunk when that touches the end)
        float scale;
        int kind;           // 0 head, 1 segment, 2 leg, 3 tail
        int carrier = -1;   // legs: index of the part they hang from
        int pair, side;
        Vector3f hip;
        int state;          // 0 not emerged, 1 flying, 2 sunk
        final Matrix4f place = new Matrix4f();
    }

    private final WorldFx fx;
    private final Rig rig;
    private final Vector3d anchor;
    private final Path3 path;
    private final Frames frames;
    private final Curve travel;
    private final float scale;
    private final int step, life;
    private final List<Part> parts = new ArrayList<>();
    private Curve wave = Curve.constant(0.6), bank = Curve.constant(3.0);
    private float backOutward;
    private final Vector3d away = new Vector3d();
    private double wavelength = 9, waveSpeed = 0.32;
    private HeadPose headPose = (p, a) -> {};
    private LegPose legPose = (p, pair, side, a) -> {};
    private Crossing onEmerge = (i, at) -> {}, onSink = (i, at) -> {};
    private int age;
    private boolean started, done;
    private double length;

    private record Pending(int age, int part, boolean sink, Vector3f at) {}

    private final List<Pending> pending = new ArrayList<>();

    // scratch
    private final Vector3d p = new Vector3d(), a = new Vector3d(), b = new Vector3d(), up = new Vector3d(), side = new Vector3d(),
            fwd = new Vector3d(), tan = new Vector3d(), curv = new Vector3d();
    private final Matrix4f m = new Matrix4f();

    /**
     * @param travel how far the head's pivot is along the path at each tick (its last key is when the creature is over)
     * @param scale  overall size (1 = the rig's own size)
     * @param step   ticks between pose updates (the client interpolates in between)
     */
    public Serpent(WorldFx fx, Rig rig, Layout layout, Location anchor, Path3 path, Frames frames, Curve travel, float scale, int step) {
        this.fx = fx;
        this.rig = rig;
        this.anchor = new Vector3d(anchor.getX(), anchor.getY(), anchor.getZ());
        this.path = path;
        this.frames = frames;
        this.travel = travel;
        this.scale = scale;
        this.step = Math.max(1, step);
        this.life = (int) Math.ceil(travel.end());
        build(layout, anchor);
    }

    private void build(Layout l, Location at) {
        Part head = new Part();
        head.inst = RigInstance.spawn(fx, rig, l.head, at);
        head.scale = l.headScale * scale;
        head.reach = l.headLength * head.scale;
        parts.add(head);
        double d = l.neck * scale;
        double lastHalf = 0;
        Vector3f legRoot = rig.bones().get(rig.bone(l.legSegment)).pivot();
        for (int i = 0; i < l.segments; i++) {
            double t = l.segments <= 1 ? 0 : i / (double) (l.segments - 1);
            float g = (float) l.girth.applyAsDouble(t) * scale;
            d += l.spacing * g * (i == 0 ? 0.6 : 1);
            Part seg = new Part();
            seg.kind = 1;
            seg.inst = RigInstance.spawn(fx, rig, l.segment.apply(i), at);
            seg.behind = d;
            seg.scale = g;
            seg.reach = l.spacing * g * 0.5;
            lastHalf = seg.reach;
            parts.add(seg);
            int carrier = parts.size() - 1;
            for (int k = 0; k < l.legs.length; k++) {
                if (l.legs[k] != i) continue;
                for (int s = 1; s >= -1; s -= 2) {
                    String bone = s > 0 ? "leg_l" : "leg_r";
                    if (!rig.hasBone(bone)) continue;
                    Part leg = new Part();
                    leg.kind = 2;
                    leg.inst = RigInstance.spawn(fx, rig, bone, at);
                    leg.carrier = carrier;
                    leg.pair = k;
                    leg.side = s;
                    leg.hip = new Vector3f(rig.bones().get(rig.bone(bone)).pivot()).sub(legRoot);
                    leg.behind = d;
                    leg.scale = g;
                    leg.reach = seg.reach;
                    parts.add(leg);
                }
            }
        }
        if (rig.hasBone(l.tail)) {
            Part tail = new Part();
            tail.kind = 3;
            tail.inst = RigInstance.spawn(fx, rig, l.tail, at);
            tail.scale = l.tailScale * scale;
            tail.behind = d + lastHalf * 0.7;          // the tail's pivot is its front end: tuck it into the last segment
            tail.reach = 0.2;
            parts.add(tail);
            length = tail.behind + 2.5 * tail.scale;
        } else {
            length = d;
        }
    }

    /** Blocks from the head's pivot to the end of the tail. */
    public double length() { return length; }

    /** Blocks from the head's pivot to the tip of the nose. */
    public double headReach() { return parts.get(0).reach; }

    /** The undulation: amplitude in blocks over time, the wave's length along the body and its speed (radians a tick). */
    public Serpent wave(Curve amplitude, double wavelength, double speed) {
        this.wave = amplitude;
        this.wavelength = wavelength;
        this.waveSpeed = speed;
        return this;
    }

    /** How hard it leans into turns over time (radians of roll per unit of curvature; 3 is a strong lean). */
    /**
     * Turns the creature's back away from the centre of its turns (0 none, 1 fully), fading in with how tight the
     * turn is. The client lights every face by its modelled direction (back 100 %, flanks 50-74 %, belly 40 %)
     * however the model is turned, so a creature that coils overhead shows its dark belly unless it rolls: this is
     * how a dragon winding round a pillar looks bright from outside the coil.
     */
    public Serpent backOutward(float amount) {
        this.backOutward = amount;
        return this;
    }

    public Serpent bank(Curve gain) {
        this.bank = gain;
        return this;
    }

    public Serpent headPose(HeadPose pose) { this.headPose = pose; return this; }

    public Serpent legPose(LegPose pose) { this.legPose = pose; return this; }

    public Serpent onEmerge(Crossing c) { this.onEmerge = c; return this; }

    public Serpent onSink(Crossing c) { this.onSink = c; return this; }

    /** Swaps the whole body to a model variant (dissolve frames). */
    public void variant(String suffix) {
        for (Part part : parts) part.inst.variant(suffix);
    }

    public RigInstance head() { return parts.get(0).inst; }

    /** Where the head's pivot is at {@code age}, relative to the anchor. */
    public Vector3f headAt(float age, Vector3f out) {
        point(travel.at(age), travel.at(age), age, p);
        return out.set((float) (p.x - anchor.x), (float) (p.y - anchor.y), (float) (p.z - anchor.z));
    }

    /** The tail's position at {@code age}, relative to the anchor (for trails). */
    public Vector3f tailAt(float age, Vector3f out) {
        double head = travel.at(age);
        point(head - length, head, age, p);
        return out.set((float) (p.x - anchor.x), (float) (p.y - anchor.y), (float) (p.z - anchor.z));
    }

    public boolean done() { return done; }

    // ------------------------------------------------------------------ the body's shape

    /** The body's centre line at path distance {@code d} when the head is at {@code head}: the path plus the wave. */
    private void point(double d, double head, float age, Vector3d out) {
        path.at(d, out);
        double amp = wave.at(age);
        if (amp <= 1e-4) return;
        double s = head - d;                                   // blocks behind the head
        double env = smooth(s / 5.0) * (0.75 + 0.25 * Math.min(1, s / Math.max(1, length)));
        // the wave dies out where the body leaves the gate and where it meets the ground, so both stay a point
        env *= smooth(d / 3.0) * smooth((path.length() - d) / 3.0);
        if (env <= 1e-4) return;
        path.tangent(d, tan);
        frames.up(d, up);
        tan.cross(up, side);                                    // not normalised on purpose: up is unit and at right angles
        double ph = s / wavelength * Math.PI * 2 - age * waveSpeed;
        out.fma(amp * env * Math.sin(ph), side).fma(amp * env * 0.4 * Math.sin(ph * 0.6 + 1.3), up);
    }

    private Vector3f rel(Vector3d world) {
        return new Vector3f((float) (world.x - anchor.x), (float) (world.y - anchor.y), (float) (world.z - anchor.z));
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** Writes the placement (relative to the anchor) of something riding the body at path distance {@code d}. */
    private void frame(double d, double head, float age, float size, Matrix4f out) {
        double h = 0.4;
        point(d - h, head, age, a);
        point(d + h, head, age, b);
        fwd.set(b).sub(a);
        if (fwd.lengthSquared() < 1e-12) path.tangent(d, fwd);
        fwd.normalize();
        point(d, head, age, p);
        frames.up(d, up);
        up.cross(fwd, side);                                    // +X of the part: up x forward
        if (side.lengthSquared() < 1e-9) side.set(1, 0, 0);
        side.normalize();
        fwd.cross(side, up);
        path.curvature(d, curv);
        if (backOutward > 0) {
            double weight = backOutward * smooth(curv.length() / 0.1);
            away.set(curv).negate();
            away.fma(-away.dot(fwd), fwd);                      // perpendicular to the body
            if (weight > 1e-3 && away.lengthSquared() > 1e-9) {
                up.lerp(away.normalize(), weight);
                if (up.lengthSquared() > 1e-6) {
                    up.normalize().cross(fwd, side);
                    side.normalize();
                    fwd.cross(side, up);
                }
            }
        }
        float roll = (float) Math.max(-0.7, Math.min(0.7, -bank.at(age) * curv.dot(side)));
        out.set((float) side.x, (float) side.y, (float) side.z, 0,
                (float) up.x, (float) up.y, (float) up.z, 0,
                (float) fwd.x, (float) fwd.y, (float) fwd.z, 0,
                (float) (p.x - anchor.x), (float) (p.y - anchor.y), (float) (p.z - anchor.z), 1);
        out.rotateZ(roll).scale(size);
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public boolean tick() {
        if (done) return true;
        if (!started) {          // the spawn tick: let the clients have the displays first
            started = true;
            return false;
        }
        if (age >= life) {
            for (Part part : parts) part.inst.remove();
            done = true;
            return true;
        }
        if (age % step == 0) pose(age + step, Math.min(step, life - age));
        for (int k = 0; k < pending.size(); k++) {
            Pending e = pending.get(k);
            if (e.age > age) continue;
            pending.remove(k--);
            (e.sink ? onSink : onEmerge).crossed(e.part, e.at);
        }
        age++;
        return false;
    }

    private void pose(float at, int ticks) {
        double head = travel.at(at);
        double end = path.length();
        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            if (part.state == 2) continue;
            double d = head - part.behind;
            if (d + part.reach < 0) continue;                     // still behind the gate
            if (part.kind == 2) {
                Part carrier = parts.get(part.carrier);
                if (carrier.state != 1) {
                    if (part.state == 1) part.inst.hide(ticks);
                    part.state = carrier.state;
                    continue;
                }
                m.set(carrier.place).translate(part.hip);
                part.inst.pose().reset();
                legPose.pose(part.inst.pose(), part.pair, part.side, at);
                part.inst.apply(m, part.state == 0 ? 0 : ticks);
                part.state = 1;
                continue;
            }
            if (d + part.reach >= end) {
                // reaching the end within this step: it runs into the ground point, shrinking as it goes in
                if (part.state == 1) {
                    frame(end - part.reach * 0.3, Math.max(head, end), at, part.scale * 0.04f, part.place);
                    part.inst.pose().reset();
                    if (part.kind == 0) headPose.pose(part.inst.pose(), at);
                    part.inst.apply(part.place, ticks);
                    part.inst.hideAfter();
                }
                part.state = 2;
                path.at(end, p);
                pending.add(new Pending(age + ticks, i, true, rel(p)));
                continue;
            }
            part.inst.pose().reset();
            if (part.kind == 0) headPose.pose(part.inst.pose(), at);
            if (part.state == 0) {
                // emerging: put it at the gate as a point first (no glide: it must not fly in from the anchor), it
                // grows to its size with the next update
                frame(Math.max(d, 0), head, at, part.scale * 0.02f, part.place);
                part.inst.apply(part.place, 0);
                part.state = 1;
                path.at(0, p);
                pending.add(new Pending(age, i, false, rel(p)));
                continue;
            }
            frame(d, head, at, part.scale, part.place);
            part.inst.apply(part.place, ticks);
        }
    }
}
