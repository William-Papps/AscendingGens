package com.ascendinggens.fx.rig;

import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A rigged model: a tree of bones, each drawn by its own item model (asset ID) and turning about its own pivot, plus
 * named keyframe clips. The art pipeline (art/vfx) writes one JSON per rig from the same Blockbench project the
 * artist edits ({@code src/main/resources/vfx/rigs/<name>.json}); this class only does the maths and is platform-free.
 *
 * <p>Conventions (shared with the exporter): one model unit = 1/16 block; a bone's item model is centred on the bone's
 * pivot; the model faces +Z; rotations are degrees applied X first, then Y, then Z (Blockbench order).
 *
 * <pre>
 * Rig.Pose pose = rig.pose();
 * pose.reset().clip("flap", tick, 1f).turn("head", -20, 0, 0);
 * pose.solve(rootMatrix, world);        // world[i] = where bone i's model goes
 * </pre>
 */
public final class Rig {

    /**
     * @param parent index of the parent bone, or -1; @param pivot in blocks; @param tier lowest quality that shows it;
     * @param lit        the bone's model is flat planes stored squashed in height ({@code WorldFx.STAND}) so that the
     *                   client lights them as floors: the rig stands them up again
     * @param modelScale how much the bone's item model must be scaled up (big bones are stored shrunk, because item
     *                   models can't be larger than three blocks)
     */
    public record Bone(String name, int parent, Vector3f pivot, String asset, Quality tier, float modelScale, boolean lit) {}

    /** One clip: per bone, per channel (rx ry rz tx ty tz s), a keyframed curve in ticks. */
    public record Clip(String name, double length, boolean loop, Map<Integer, Curve[]> tracks) {}

    static final String[] CHANNELS = {"rx", "ry", "rz", "tx", "ty", "tz", "s"};

    private final String name;
    private final List<Bone> bones;
    private final Map<String, Integer> index = new LinkedHashMap<>();
    private final Map<String, Clip> clips;

    public Rig(String name, List<Bone> bones, Map<String, Clip> clips) {
        this.name = name;
        this.bones = List.copyOf(bones);
        this.clips = Map.copyOf(clips);
        for (int i = 0; i < bones.size(); i++) {
            Bone b = bones.get(i);
            if (b.parent() >= i) throw new IllegalArgumentException(name + ": bone '" + b.name() + "' must come after its parent");
            if (index.put(b.name(), i) != null) throw new IllegalArgumentException(name + ": duplicate bone " + b.name());
        }
    }

    public String name() { return name; }

    public List<Bone> bones() { return bones; }

    public int bone(String boneName) {
        Integer i = index.get(boneName);
        if (i == null) throw new IllegalArgumentException(name + ": no bone '" + boneName + "'");
        return i;
    }

    public boolean hasBone(String boneName) { return index.containsKey(boneName); }

    /** The bone and everything hanging from it, parents first (a part that is placed on its own, like one leg). */
    public int[] subtree(int root) {
        boolean[] in = new boolean[bones.size()];
        in[root] = true;
        int n = 1;
        for (int i = root + 1; i < bones.size(); i++) {
            int p = bones.get(i).parent();
            if (p >= 0 && in[p]) {
                in[i] = true;
                n++;
            }
        }
        int[] out = new int[n];
        for (int i = root, k = 0; i < bones.size(); i++) if (in[i]) out[k++] = i;
        return out;
    }

    public Clip clip(String clipName) {
        Clip c = clips.get(clipName);
        if (c == null) throw new IllegalArgumentException(name + ": no clip '" + clipName + "'");
        return c;
    }

    public Map<String, Clip> clips() { return clips; }

    public Pose pose() { return new Pose(); }

    // ------------------------------------------------------------------ loading

    public static Rig parse(Reader json) {
        JsonObject root = JsonParser.parseReader(json).getAsJsonObject();
        String name = root.get("name").getAsString();
        List<Bone> bones = new ArrayList<>();
        Map<String, Integer> idx = new LinkedHashMap<>();
        for (JsonElement e : root.getAsJsonArray("bones")) {
            JsonObject b = e.getAsJsonObject();
            String parent = b.has("parent") && !b.get("parent").isJsonNull() ? b.get("parent").getAsString() : null;
            if (parent != null && !idx.containsKey(parent)) throw new IllegalArgumentException(name + ": bone '" + b.get("name").getAsString() + "' has unknown parent " + parent);
            JsonArray p = b.getAsJsonArray("pivot");
            Vector3f pivot = new Vector3f(p.get(0).getAsFloat(), p.get(1).getAsFloat(), p.get(2).getAsFloat()).div(16f);
            String asset = b.has("asset") && !b.get("asset").isJsonNull() ? b.get("asset").getAsString() : null;
            Quality tier = Quality.parse(b.has("tier") ? b.get("tier").getAsString() : null, Quality.MINIMAL);
            idx.put(b.get("name").getAsString(), bones.size());
            float modelScale = b.has("scale") ? b.get("scale").getAsFloat() : 1f;
            bones.add(new Bone(b.get("name").getAsString(), parent == null ? -1 : idx.get(parent), pivot, asset, tier, modelScale,
                    b.has("lit") && b.get("lit").getAsBoolean()));
        }
        Map<String, Clip> clips = new LinkedHashMap<>();
        if (root.has("clips")) for (var ce : root.getAsJsonObject("clips").entrySet()) {
            JsonObject c = ce.getValue().getAsJsonObject();
            Map<Integer, Curve[]> tracks = new LinkedHashMap<>();
            for (var te : c.getAsJsonObject("tracks").entrySet()) {
                Integer bone = idx.get(te.getKey());
                if (bone == null) throw new IllegalArgumentException(name + "/" + ce.getKey() + ": no bone '" + te.getKey() + "'");
                Curve[] channels = new Curve[CHANNELS.length];
                JsonObject t = te.getValue().getAsJsonObject();
                for (int k = 0; k < CHANNELS.length; k++) {
                    if (!t.has(CHANNELS[k])) continue;
                    channels[k] = curve(t.getAsJsonArray(CHANNELS[k]));
                }
                tracks.put(bone, channels);
            }
            clips.put(ce.getKey(), new Clip(ce.getKey(), c.get("length").getAsDouble(), c.has("loop") && c.get("loop").getAsBoolean(), tracks));
        }
        return new Rig(name, bones, clips);
    }

    /** [[time, value, ease?], ...] */
    private static Curve curve(JsonArray keys) {
        Curve.Builder b = null;
        for (JsonElement e : keys) {
            JsonArray k = e.getAsJsonArray();
            double time = k.get(0).getAsDouble(), value = k.get(1).getAsDouble();
            Ease ease = Ease.parse(k.size() > 2 ? k.get(2).getAsString() : null, Ease.IN_OUT_SINE);
            b = b == null ? Curve.from(time, value) : b.to(time, value, ease);
        }
        if (b == null) throw new IllegalArgumentException("empty track");
        return b.build();
    }

    // ------------------------------------------------------------------ posing

    /** A mutable pose of this rig: per bone a rotation, an offset and a scale on top of the rest pose. */
    public final class Pose {
        private final float[][] v = new float[bones.size()][CHANNELS.length];

        private Pose() { reset(); }

        /** Back to the rest pose. */
        public Pose reset() {
            for (float[] b : v) {
                java.util.Arrays.fill(b, 0f);
                b[6] = 1f;
            }
            return this;
        }

        /** Adds a clip sampled at {@code time} (ticks; wraps when the clip loops), scaled by {@code weight}. */
        public Pose clip(String clipName, double time, float weight) {
            Clip c = Rig.this.clip(clipName);
            double t = c.loop() && c.length() > 0 ? ((time % c.length()) + c.length()) % c.length() : Math.min(time, c.length());
            for (var e : c.tracks().entrySet()) {
                float[] b = v[e.getKey()];
                Curve[] ch = e.getValue();
                for (int k = 0; k < 6; k++) if (ch[k] != null) b[k] += (float) ch[k].at(t) * weight;
                if (ch[6] != null) b[6] *= 1 + ((float) ch[6].at(t) - 1) * weight;
            }
            return this;
        }

        /** Adds a rotation (degrees) to a bone: procedural motion on top of clips (a jaw opening, a tail swaying). */
        public Pose turn(String bone, float rx, float ry, float rz) {
            float[] b = v[bone(bone)];
            b[0] += rx;
            b[1] += ry;
            b[2] += rz;
            return this;
        }

        /** Adds an offset (blocks) to a bone. */
        public Pose shift(String bone, float x, float y, float z) {
            float[] b = v[bone(bone)];
            b[3] += x * 16;
            b[4] += y * 16;
            b[5] += z * 16;
            return this;
        }

        public Pose scale(String bone, float s) {
            v[bone(bone)][6] *= s;
            return this;
        }

        /**
         * Computes every bone's world matrix: {@code out[i] = root x (chain of parents) x bone i}. A bone's matrix places
         * a model whose centre is the bone's pivot.
         */
        public Matrix4f[] solve(Matrix4f root, Matrix4f[] out) {
            if (out == null || out.length != bones.size()) out = new Matrix4f[bones.size()];
            for (int i = 0; i < bones.size(); i++) {
                Bone b = bones.get(i);
                float[] a = v[i];
                Matrix4f m = out[i] == null ? (out[i] = new Matrix4f()) : out[i];
                Vector3f pp = b.parent() < 0 ? ZERO : bones.get(b.parent()).pivot();
                m.set(b.parent() < 0 ? root : out[b.parent()])
                        .translate(b.pivot().x - pp.x + a[3] / 16f, b.pivot().y - pp.y + a[4] / 16f, b.pivot().z - pp.z + a[5] / 16f)
                        .rotateZ((float) Math.toRadians(a[2])).rotateY((float) Math.toRadians(a[1])).rotateX((float) Math.toRadians(a[0]))
                        .scale(a[6]);
            }
            return out;
        }
        /**
         * Solves one part of the rig on its own: {@code place} is where the part's root pivot goes (so the same bone
         * can be placed many times, e.g. a body segment along a path); only the bones of {@code subtree} are written.
         */
        public Matrix4f[] solve(int[] subtree, Matrix4f place, Matrix4f[] out) {
            if (out == null || out.length != bones.size()) out = new Matrix4f[bones.size()];
            int root = subtree[0];
            for (int i : subtree) {
                Bone b = bones.get(i);
                float[] a = v[i];
                Matrix4f m = out[i] == null ? (out[i] = new Matrix4f()) : out[i];
                if (i == root) {
                    m.set(place).translate(a[3] / 16f, a[4] / 16f, a[5] / 16f);
                } else {
                    Vector3f pp = bones.get(b.parent()).pivot();
                    m.set(out[b.parent()]).translate(b.pivot().x - pp.x + a[3] / 16f, b.pivot().y - pp.y + a[4] / 16f, b.pivot().z - pp.z + a[5] / 16f);
                }
                m.rotateZ((float) Math.toRadians(a[2])).rotateY((float) Math.toRadians(a[1])).rotateX((float) Math.toRadians(a[0])).scale(a[6]);
            }
            return out;
        }
    }

    private static final Vector3f ZERO = new Vector3f();
}
