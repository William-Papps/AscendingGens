package com.ascendinggens.fx.bukkit;

import com.ascendinggens.assets.Assets;
import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxContext;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.technique.bukkit.FxKit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Data-driven choreographies (fx-sequences.yml): the visual workflow changes timing, geometry, models, colours and
 * sounds of an animation without code. A sequence becomes a {@link Choreography} for a cast: positions are offsets
 * in the cast's local frame (x = right of the caster's facing, y = up, z = forward), from the target.
 *
 * <p>Cue types: sound, flash, burst, ring, sphere, line, spiral, model (item display from an asset), block (block
 * display from an asset's placeholder block), move (a group's offset / scale / spin), remove. See the file header.
 */
public final class FxSequences {

    /** Where a cast happens: the target, and the caster's horizontal facing. */
    public record Frame(Location target, Vector forward, int stage) {
        public Frame(Location target, Vector forward) { this(target, forward, 0); }

        Vector right() { return forward.clone().crossProduct(new Vector(0, 1, 0)).normalize(); }

        Location at(List<Double> off) {
            double x = get(off, 0), y = get(off, 1), z = get(off, 2);
            return target.clone().add(right().multiply(x)).add(0, y, 0).add(forward.clone().multiply(z));
        }

        Vector3f local(List<Double> off) {
            Vector v = right().multiply(get(off, 0)).add(new Vector(0, get(off, 1), 0)).add(forward.clone().multiply(get(off, 2)));
            return new Vector3f((float) v.getX(), (float) v.getY(), (float) v.getZ());
        }

        float yaw() { return (float) Math.atan2(-forward.getX(), forward.getZ()); }
    }

    private final Map<String, ConfigurationSection> sequences = new HashMap<>();
    private final Logger log;

    public FxSequences(Logger log) { this.log = log; }

    public void load(YamlConfiguration y) {
        sequences.clear();
        ConfigurationSection s = y.getConfigurationSection("sequences");
        if (s != null) for (String k : s.getKeys(false)) sequences.put(k, s.getConfigurationSection(k));
        log.info("fx-sequences.yml: " + sequences.size() + " data-driven animations.");
    }

    public boolean has(String id) { return sequences.containsKey(id); }

    public java.util.Set<String> ids() { return sequences.keySet(); }

    /** Builds the choreography of a sequence for one cast, or null if there is no such sequence. */
    public Choreography build(String id, Frame frame) {
        ConfigurationSection seq = sequences.get(id);
        if (seq == null) return null;
        Choreography.Builder b = Choreography.builder(id);
        for (Stage st : Stage.values()) b.stage(st, seq.getInt("stages." + st.name().toLowerCase(Locale.ROOT), 0));
        for (Map<?, ?> m : seq.getMapList("cues")) {
            try {
                addCue(b, seq, m, frame);
            } catch (RuntimeException e) {
                log.warning("fx-sequences.yml " + id + ": bad cue " + m + " (" + e.getMessage() + ")");
            }
        }
        try {
            return b.build();
        } catch (IllegalStateException e) {
            log.warning("fx-sequences.yml " + id + ": " + e.getMessage());
            return null;
        }
    }

    private void addCue(Choreography.Builder b, ConfigurationSection seq, Map<?, ?> m, Frame f) {
        Stage stage = Stage.valueOf(str(m, "stage", "impact").toUpperCase(Locale.ROOT));
        int from = num(m, "at", num(m, "from", 0));
        int to = num(m, "to", from), every = num(m, "every", 1);
        Quality min = Quality.parse(str(m, "min-quality", "minimal"), Quality.MINIMAL);
        String type = str(m, "type", "sound");
        b.during(stage, from, to, every, min, (ctx, t) -> run(type, m, f, FxKit.w(ctx), ctx, t));
    }

    @SuppressWarnings("unchecked")
    private void run(String type, Map<?, ?> m, Frame f, WorldFx fx, FxContext ctx, int t) {
        List<Double> off = doubles(m, "offset");
        Location at = f.at(off);
        int points = count(m, ctx);
        switch (type) {
            case "sound" -> {
                Sound s = Registry.SOUNDS.get(NamespacedKey.minecraft(str(m, "sound", "block.note_block.chime")));
                if (s != null) fx.sound(s, at, (float) dbl(m, "volume", 1), (float) dbl(m, "pitch", 1));
            }
            case "flash" -> fx.particle(Particle.FLASH, at, 1, 0, 0, color(m));
            case "burst" -> fx.particle(particle(m), at, points, dbl(m, "spread", 0.5), dbl(m, "speed", 0), data(m));
            case "ring" -> FxKit.ring(fx, at.add(0, dbl(m, "rise", 0) * t, 0), dbl(m, "radius", 1) + dbl(m, "grow", 0) * t, points,
                    dbl(m, "spin", 0) * t, particle(m), data(m));
            case "sphere" -> FxKit.sphere(fx, at, dbl(m, "radius", 1) + dbl(m, "grow", 0) * t, points, particle(m), data(m));
            case "line" -> FxKit.line(fx, at, f.at(doubles(m, "to-offset")), dbl(m, "step", 0.3), particle(m), data(m));
            case "spiral" -> {
                double r = dbl(m, "radius", 1.5) * (1 - t / Math.max(1.0, dbl(m, "length", 20))), h = dbl(m, "rise", 0.05) * t;
                for (int i = 0; i < points; i++) {
                    double a = Math.PI * 2 * i / points + t * dbl(m, "spin", 0.3);
                    fx.particle(particle(m), at.clone().add(Math.cos(a) * r, h, Math.sin(a) * r), 1, 0, 0, data(m));
                }
            }
            case "model" -> {
                ItemDisplay d = FxKit.item(fx, at, str(m, "asset", "ui.common.info"),
                        FxKit.of(new Vector3f(), new Quaternionf().rotateY(-f.yaw()), (float) dbl(m, "scale", 1)),
                        Display.Billboard.valueOf(str(m, "billboard", "fixed").toUpperCase(Locale.ROOT)), f.stage());
                if (d != null) fx.group(str(m, "group", "main")).add(d);
            }
            case "block" -> {
                var d = FxKit.block(fx, at, str(m, "asset", "fx.breakthrough.seal"), FxKit.box((float) dbl(m, "width", 1),
                        (float) dbl(m, "height", 1), (float) dbl(m, "width", 1), new Quaternionf().rotateY(-f.yaw())));
                if (d != null) fx.group(str(m, "group", "main")).add(d);
            }
            case "move" -> {
                Vector3f to = f.local(doubles(m, "offset"));
                for (Entity e : fx.group(str(m, "group", "main"))) {
                    if (!(e instanceof Display d)) continue;
                    Quaternionf rot = new Quaternionf().rotateY(-f.yaw() + (float) Math.toRadians(dbl(m, "spin", 0)));
                    float scale = (float) (dbl(m, "scale", 1) * (1 + dbl(m, "stage-scale", 0.15) * f.stage()));
                    FxKit.move(d, num(m, "ticks", 5), FxKit.of(new Vector3f(to).sub(fromEntity(d, f)), rot, scale));
                }
            }
            case "remove" -> {
                for (Entity e : fx.group(str(m, "group", "main"))) if (e.isValid()) e.remove();
            }
            default -> { }
        }
    }

    /** A display's own position relative to the target (moves are written relative to the target). */
    private static Vector3f fromEntity(Display d, Frame f) {
        Location l = d.getLocation();
        return new Vector3f((float) (l.getX() - f.target().getX()), (float) (l.getY() - f.target().getY()), (float) (l.getZ() - f.target().getZ()));
    }

    private static int count(Map<?, ?> m, FxContext ctx) {
        List<Double> p = doubles(m, "points");
        if (p.isEmpty()) return num(m, "count", 10);
        return switch (ctx.quality()) {
            case FULL -> (int) get(p, 0);
            case REDUCED -> (int) (p.size() > 1 ? get(p, 1) : get(p, 0) / 2);
            default -> (int) (p.size() > 2 ? get(p, 2) : get(p, 0) / 4);
        };
    }

    private static Particle particle(Map<?, ?> m) {
        return Particle.valueOf(str(m, "particle", "DUST").toUpperCase(Locale.ROOT));
    }

    private static Object data(Map<?, ?> m) {
        Particle p = particle(m);
        if (p == Particle.DUST) return new Particle.DustOptions(color(m), (float) dbl(m, "size", 1));
        if (p.getDataType() == Color.class) return color(m);
        return null;
    }

    private static Color color(Map<?, ?> m) {
        String c = str(m, "color", "#FFFFFF").replace("#", "");
        return Color.fromRGB(Integer.parseInt(c, 16) & 0xFFFFFF);
    }

    private static String str(Map<?, ?> m, String k, String d) { return m.get(k) == null ? d : String.valueOf(m.get(k)); }

    private static int num(Map<?, ?> m, String k, int d) { return m.get(k) instanceof Number n ? n.intValue() : d; }

    private static double dbl(Map<?, ?> m, String k, double d) { return m.get(k) instanceof Number n ? n.doubleValue() : d; }

    private static List<Double> doubles(Map<?, ?> m, String k) {
        List<Double> out = new ArrayList<>();
        if (m.get(k) instanceof List<?> l) for (Object o : l) if (o instanceof Number n) out.add(n.doubleValue());
        return out;
    }

    private static double get(List<Double> l, int i) { return i < l.size() ? l.get(i) : 0; }
}
