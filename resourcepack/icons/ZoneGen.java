import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Phase 43: an Atlantis icon for every zone (tier) in the Ore / Crop / Fish selectors, in 3 looks:
 * locked, open (unlocked) and selected.
 *
 * Each icon is a composite item model of 3 layers:
 *  1. bg_<mode>_<id>: a 32x32 water tile painted here. The water gets deeper and darker tier by tier, ores sit
 *     on rock, crops on sand with seagrass, and every fishing zone has its own scene (kelp, coral, a wreck...).
 *  2. the zone's own item, drawn by the player's game from its vanilla model (nothing of Minecraft's art is
 *     copied into the pack): a small model per vanilla model that only shrinks it to fit the tile.
 *  3. frame_<state>: open = a teal rim, selected = an animated gold rim and a check badge,
 *     locked = a dark veil with a padlock.
 * Every layer is lit from the front (gui_light front) and blocks show their front face, so the tiles look the
 * same in every menu.
 *
 * The vanilla item definitions are read from the local Minecraft 1.21.11 client jar and cached in
 * zone-vanilla.txt (next to this file), so the pack builds without the jar too.
 *
 * Usage: java ZoneGen.java <pack work dir> <Gens project dir> [--preview <dir>] [--jar <client jar>]
 * Writes assets/abyssal/{textures/item,models/item,items}/zone/..., and src/main/resources/zone-icons.yml
 * (which tiers have icons, with the icon material they were made for) for the plugin.
 */
public class ZoneGen {

    /** within: the place inside its fishing zone (0 = the zone's first fish). */
    record Tier(String mode, String id, String name, String icon, String zone, int index, int count, int within) {}

    static final String[] MODES = {"ore", "crop", "fish"};
    static final String[] STATES = {"locked", "open", "selected"};
    static final int S = 32;

    static Path work, ab;

    // ================================================================ main
    public static void main(String[] a) throws Exception {
        work = Path.of(a[0]);
        Path gens = Path.of(a[1]);
        Path preview = null, jarPath = null;
        for (int i = 2; i + 1 < a.length; i++) {
            if (a[i].equals("--preview")) preview = Path.of(a[i + 1]);
            if (a[i].equals("--jar")) jarPath = Path.of(a[i + 1]);
        }
        ab = work.resolve("assets/abyssal");
        List<Tier> tiers = readTiers(gens.resolve("src/main/resources/selectors.yml"));

        // ---- the vanilla side: item definitions + the gui pose of special models (cached)
        Path cacheFile = gens.resolve("resourcepack/icons/zone-vanilla.txt");
        Vanilla vanilla = new Vanilla(jarPath == null ? findJar() : jarPath, cacheFile);
        Set<String> icons = new LinkedHashSet<>();
        for (Tier t : tiers) icons.add(t.icon().toLowerCase(Locale.ROOT));
        vanilla.load(icons);

        // ---- frames
        for (String state : STATES) writeFrame(state);

        // ---- per tier: bg tile, composite items for the 3 states
        Map<String, String> overrides = new TreeMap<>(); // override model id -> json
        StringBuilder yml = new StringBuilder();
        yml.append("# Made by resourcepack/icons/ZoneGen.java together with the resource pack - don't edit by hand.\n")
                .append("# Selector tiers with an Atlantis zone icon in the pack (abyssal:zone/<mode>/<id>_<locked|open|selected>),\n")
                .append("# with the icon material each was made for (a tier whose icon was changed keeps the plain look).\n");
        String lastMode = "";
        int made = 0;
        for (Tier t : tiers) {
            if (!t.mode().equals(lastMode)) { yml.append(t.mode()).append(":\n"); lastMode = t.mode(); }
            String bg = "zone/bg_" + t.mode() + "_" + t.id();
            png(ab.resolve("textures/item/" + bg + ".png"), tile(t));
            write(ab.resolve("models/item/" + bg + ".json"), flatModel(bg, 0));
            String item = vanilla.itemLayer(t.icon().toLowerCase(Locale.ROOT), overrides);
            for (String state : STATES) {
                write(ab.resolve("items/zone/" + t.mode() + "/" + t.id() + "_" + state + ".json"),
                        "{\"model\":{\"type\":\"minecraft:composite\",\"models\":["
                                + "{\"type\":\"minecraft:model\",\"model\":\"abyssal:item/" + bg + "\"},"
                                + item + ","
                                + "{\"type\":\"minecraft:model\",\"model\":\"abyssal:item/zone/frame_" + state + "\"}]}}");
            }
            yml.append("  ").append(t.id()).append(": ").append(t.icon()).append('\n');
            made++;
        }
        for (Map.Entry<String, String> e : overrides.entrySet()) {
            write(ab.resolve("models/item/" + e.getKey().substring("abyssal:item/".length()) + ".json"), e.getValue());
        }
        Files.writeString(gens.resolve("src/main/resources/zone-icons.yml"), yml.toString(), StandardCharsets.UTF_8);
        System.out.println("Zone icons: " + made + " tiers x 3 looks (abyssal:zone/<mode>/<id>_<state>), "
                + overrides.size() + " item poses" + (vanilla.fromJar ? "" : " (from the cache, no client jar)"));

        if (preview != null) preview(preview, tiers, vanilla);
        vanilla.save();
    }

    // ================================================================ selectors.yml
    static final Pattern ENTRY = Pattern.compile("^  ([a-z0-9_]+):\\s*\\{(.*)}\\s*$");

    static List<Tier> readTiers(Path yml) throws IOException {
        Map<String, List<String[]>> raw = new LinkedHashMap<>();
        String mode = null;
        for (String line : Files.readAllLines(yml, StandardCharsets.UTF_8)) {
            if (line.startsWith("#") || line.isBlank()) continue;
            if (!line.startsWith(" ")) {
                String key = line.replace(":", "").trim();
                mode = List.of(MODES).contains(key) ? key : null;
                if (mode != null) raw.put(mode, new ArrayList<>());
                continue;
            }
            if (mode == null) continue;
            Matcher m = ENTRY.matcher(line);
            if (!m.matches()) continue;
            String body = m.group(2);
            raw.get(mode).add(new String[]{m.group(1), field(body, "name"), field(body, "icon"), field(body, "zone")});
        }
        List<Tier> out = new ArrayList<>();
        for (Map.Entry<String, List<String[]>> e : raw.entrySet()) {
            List<String[]> list = e.getValue();
            Map<String, Integer> seen = new LinkedHashMap<>();
            for (int i = 0; i < list.size(); i++) {
                String[] r = list.get(i);
                int within = r[3] == null ? 0 : seen.merge(r[3], 1, Integer::sum) - 1;
                out.add(new Tier(e.getKey(), r[0], r[1] == null ? r[0] : r[1], r[2] == null ? "STONE" : r[2], r[3], i, list.size(), within));
            }
        }
        return out;
    }

    static String field(String body, String key) {
        Matcher m = Pattern.compile("(?:^|[{,\\s])" + key + ":\\s*(\"([^\"]*)\"|([A-Za-z0-9_]+))").matcher(body);
        if (!m.find()) return null;
        return m.group(2) != null ? m.group(2) : m.group(3);
    }

    // ================================================================ vanilla models
    static Path findJar() {
        String appdata = System.getenv("APPDATA");
        if (appdata == null) return null;
        Path p = Path.of(appdata, ".minecraft", "versions", "1.21.11", "1.21.11.jar");
        return Files.exists(p) ? p : null;
    }

    /** Item definitions and gui poses from the client jar, with a cache file for machines without it. */
    static final class Vanilla {
        final Path jar, cache;
        final Map<String, String> items = new TreeMap<>();   // icon id -> items json
        final Map<String, String> poses = new TreeMap<>();   // model ref -> "rx,ry,rz|scale" (special bases)
        final Map<String, String> textures = new TreeMap<>(); // model ref -> texture ref (preview only, not cached)
        boolean fromJar;
        ZipFile zip;

        Vanilla(Path jar, Path cache) { this.jar = jar; this.cache = cache; }

        void load(Set<String> icons) throws IOException {
            if (Files.exists(cache)) {
                for (String line : Files.readAllLines(cache, StandardCharsets.UTF_8)) {
                    String[] p = line.split("\\|", 3);
                    if (p.length < 3) continue;
                    if (p[0].equals("item")) items.put(p[1], p[2]);
                    if (p[0].equals("pose")) poses.put(p[1], p[2]);
                }
            }
            if (jar != null && Files.exists(jar)) {
                zip = new ZipFile(jar.toFile());
                fromJar = true;
                for (String id : icons) {
                    String s = read("assets/minecraft/items/" + id + ".json");
                    if (s != null) items.put(id, Json.write(Json.parse(s)));
                }
            }
            for (String id : icons) {
                if (!items.containsKey(id)) {
                    System.out.println("  ! no vanilla item definition for " + id + " (guessing minecraft:item/" + id + ")");
                    items.put(id, "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"minecraft:item/" + id + "\"}}");
                }
            }
        }

        void save() throws IOException {
            StringBuilder sb = new StringBuilder("# Vanilla item definitions and poses ZoneGen.java needs (refreshed from the client jar when it's there).\n");
            for (var e : items.entrySet()) sb.append("item|").append(e.getKey()).append('|').append(e.getValue()).append('\n');
            for (var e : poses.entrySet()) sb.append("pose|").append(e.getKey()).append('|').append(e.getValue()).append('\n');
            Files.writeString(cache, sb.toString(), StandardCharsets.UTF_8);
            if (zip != null) zip.close();
        }

        String read(String name) throws IOException {
            if (zip == null) return null;
            ZipEntry e = zip.getEntry(name);
            if (e == null) return null;
            try (InputStream in = zip.getInputStream(e)) { return new String(in.readAllBytes(), StandardCharsets.UTF_8); }
        }

        BufferedImage image(String name) throws IOException {
            if (zip == null) return null;
            ZipEntry e = zip.getEntry(name);
            if (e == null) return null;
            try (InputStream in = zip.getInputStream(e)) { return ImageIO.read(in); }
        }

        /** The vanilla model json for a ref like minecraft:block/coal_ore (null without the jar). */
        @SuppressWarnings("unchecked")
        Map<String, Object> model(String ref) throws IOException {
            String s = read("assets/minecraft/models/" + path(ref) + ".json");
            return s == null ? null : (Map<String, Object>) Json.parse(s);
        }

        /** The gui pose of a special model's base, from its parents (rotation and scale). */
        @SuppressWarnings("unchecked")
        String pose(String ref) throws IOException {
            if (poses.containsKey(ref)) return poses.get(ref);
            String r = ref;
            for (int depth = 0; depth < 10 && r != null && zip != null; depth++) {
                Map<String, Object> m = model(r);
                if (m == null) break;
                Object d = m.get("display");
                if (d instanceof Map<?, ?> dm && dm.get("gui") instanceof Map<?, ?> gui) {
                    List<Object> rot = (List<Object>) gui.get("rotation");
                    List<Object> sc = (List<Object>) gui.get("scale");
                    String pose = num(rot, 0) + "," + num(rot, 1) + "," + num(rot, 2) + "|" + num(sc, 0);
                    poses.put(ref, pose);
                    return pose;
                }
                r = m.get("parent") instanceof String p ? (p.contains(":") ? p : "minecraft:" + p) : null;
            }
            String pose = "30,45,0|0.625";
            poses.put(ref, pose);
            return pose;
        }

        static String num(List<Object> l, int i) {
            if (l == null || l.size() <= i) return i == 0 && l == null ? "1" : "0";
            return Json.write(l.get(i));
        }

        /** The item's own model tree for the middle layer, pointed at shrunk copies of its models. */
        @SuppressWarnings("unchecked")
        String itemLayer(String icon, Map<String, String> overrides) throws IOException {
            Map<String, Object> def = (Map<String, Object>) Json.parse(items.get(icon));
            Object node = rewrite(def.get("model"), overrides);
            return Json.write(node);
        }

        @SuppressWarnings("unchecked")
        Object rewrite(Object node, Map<String, String> overrides) throws IOException {
            if (!(node instanceof Map<?, ?>)) return node;
            Map<String, Object> m = new LinkedHashMap<>((Map<String, Object>) node);
            String type = String.valueOf(m.get("type")).replace("minecraft:", "");
            switch (type) {
                case "model" -> {
                    String ref = full((String) m.get("model"));
                    m.put("model", override(ref, false, overrides));
                    return m;
                }
                case "special" -> {
                    String ref = full((String) m.get("base"));
                    m.put("base", override(ref, true, overrides));
                    return m;
                }
                case "select" -> {
                    // the case the inventory uses, else the fallback (a chest is a chest outside Christmas)
                    List<Object> cases = (List<Object>) m.get("cases");
                    if (cases != null) for (Object c : cases) {
                        Map<String, Object> cm = (Map<String, Object>) c;
                        Object when = cm.get("when");
                        boolean gui = when instanceof String w ? w.equals("gui") : when instanceof List<?> l && l.contains("gui");
                        if (gui) return rewrite(cm.get("model"), overrides);
                    }
                    if (m.get("fallback") != null) return rewrite(m.get("fallback"), overrides);
                    return cases == null || cases.isEmpty() ? m : rewrite(((Map<String, Object>) cases.get(0)).get("model"), overrides);
                }
                case "condition" -> { return rewrite(m.get("on_false"), overrides); }
                case "range_dispatch" -> {
                    List<Object> entries = (List<Object>) m.get("entries");
                    if (entries != null && !entries.isEmpty()) return rewrite(((Map<String, Object>) entries.get(0)).get("model"), overrides);
                    return m.get("fallback") != null ? rewrite(m.get("fallback"), overrides) : m;
                }
                case "composite" -> {
                    List<Object> out = new ArrayList<>();
                    for (Object o : (List<Object>) m.get("models")) out.add(rewrite(o, overrides));
                    m.put("models", out);
                    return m;
                }
                default -> { return m; }
            }
        }

        /** abyssal:item/zone/v/<path>: the vanilla model, shrunk onto the tile and lit from the front. */
        String override(String ref, boolean special, Map<String, String> overrides) throws IOException {
            String id = "abyssal:item/zone/v/" + path(ref);
            if (overrides.containsKey(id)) return id;
            String rot, scale;
            if (special) {
                // special renderers (chest, conduit) keep their own 3D pose, just smaller
                String[] p = pose(ref).split("\\|");
                rot = p[0];
                scale = f(Double.parseDouble(p[1]) * 0.62);
            } else {
                // blocks show their front face (flat, like the item sprites)
                rot = "0,0,0";
                scale = path(ref).startsWith("block/") ? "0.6" : "0.72";
            }
            overrides.put(id, "{\"parent\":\"" + ref + "\",\"gui_light\":\"front\",\"display\":{\"gui\":{\"rotation\":[" + rot
                    + "],\"translation\":[0,0,0],\"scale\":[" + scale + "," + scale + "," + scale + "]}}}");
            textures.putIfAbsent(id, ref);
            return id;
        }

        static String full(String ref) { return ref.contains(":") ? ref : "minecraft:" + ref; }
        static String path(String ref) { return ref.substring(ref.indexOf(':') + 1); }

        /** Preview only: a texture that stands for the model (first frame). */
        @SuppressWarnings("unchecked")
        BufferedImage sprite(String icon) throws IOException {
            if (zip == null) return null;
            Map<String, Object> def = (Map<String, Object>) Json.parse(items.get(icon));
            String ref = firstRef(def.get("model"));
            Map<String, String> tex = new LinkedHashMap<>();
            String r = ref;
            for (int depth = 0; depth < 10 && r != null; depth++) {
                Map<String, Object> m = model(r);
                if (m == null) break;
                if (m.get("textures") instanceof Map<?, ?> t) for (var e : t.entrySet()) tex.putIfAbsent((String) e.getKey(), (String) e.getValue());
                r = m.get("parent") instanceof String p ? full(p) : null;
            }
            String key = null;
            for (String k : new String[]{"layer0", "all", "side", "front", "cross", "plant", "texture", "particle"}) if (tex.containsKey(k)) { key = k; break; }
            String v = key == null ? null : tex.get(key);
            for (int i = 0; i < 5 && v != null && v.startsWith("#"); i++) v = tex.get(v.substring(1));
            if (v == null) return null;
            BufferedImage img = image("assets/minecraft/textures/" + path(full(v)) + ".png");
            if (img == null) return null;
            if (img.getHeight() > img.getWidth()) img = img.getSubimage(0, 0, img.getWidth(), img.getWidth());
            BufferedImage out = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
            out.getGraphics().drawImage(img, 0, 0, null);
            return out;
        }

        @SuppressWarnings("unchecked")
        String firstRef(Object node) {
            if (!(node instanceof Map<?, ?>)) return null;
            Map<String, Object> m = (Map<String, Object>) node;
            String type = String.valueOf(m.get("type")).replace("minecraft:", "");
            return switch (type) {
                case "model" -> full((String) m.get("model"));
                case "special" -> full((String) m.get("base"));
                case "select" -> {
                    List<Object> cases = (List<Object>) m.get("cases");
                    if (cases != null) for (Object c : cases) {
                        Object when = ((Map<String, Object>) c).get("when");
                        if (when instanceof String w ? w.equals("gui") : when instanceof List<?> l && l.contains("gui"))
                            yield firstRef(((Map<String, Object>) c).get("model"));
                    }
                    yield m.get("fallback") != null ? firstRef(m.get("fallback")) : null;
                }
                case "condition" -> firstRef(m.get("on_false"));
                case "range_dispatch" -> {
                    List<Object> e = (List<Object>) m.get("entries");
                    yield e != null && !e.isEmpty() ? firstRef(((Map<String, Object>) e.get(0)).get("model")) : null;
                }
                default -> null;
            };
        }
    }

    // ================================================================ models
    /** A flat 16x16 plane at depth z (0 = the back, 16 = the front), lit from the front. */
    static String flatModel(String tex, int z) {
        String t = "abyssal:item/" + tex;
        return "{\"textures\":{\"t\":\"" + t + "\",\"particle\":\"" + t + "\"},\"gui_light\":\"front\","
                + "\"elements\":[{\"from\":[0,0," + z + "],\"to\":[16,16," + z + "],\"shade\":false,"
                + "\"faces\":{\"south\":{\"uv\":[0,0,16,16],\"texture\":\"#t\"},\"north\":{\"uv\":[16,0,0,16],\"texture\":\"#t\"}}}],"
                + "\"display\":{\"gui\":{\"rotation\":[0,0,0],\"translation\":[0,0,0],\"scale\":[1,1,1]},"
                + "\"fixed\":{\"rotation\":[0,0,0],\"translation\":[0,0,0],\"scale\":[1,1,1]}}}";
    }

    // ================================================================ colours
    static int rgb(int r, int g, int b) { return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b); }
    static int clamp(int v) { return Math.max(0, Math.min(255, v)); }
    static int r(int c) { return (c >> 16) & 255; }
    static int g(int c) { return (c >> 8) & 255; }
    static int b(int c) { return c & 255; }
    static int a(int c) { return (c >>> 24) & 255; }
    static int mix(int p, int q, double t) {
        t = Math.max(0, Math.min(1, t));
        return rgb((int) Math.round(r(p) + (r(q) - r(p)) * t), (int) Math.round(g(p) + (g(q) - g(p)) * t), (int) Math.round(b(p) + (b(q) - b(p)) * t));
    }
    static int sh(int c, double f) { return rgb((int) Math.round(r(c) * f), (int) Math.round(g(c) * f), (int) Math.round(b(c) * f)); }
    static int lighten(int c, double t) { return mix(c, 0xFFFFFFFF, t); }
    static int alpha(int c, int al) { return (clamp(al) << 24) | (c & 0xFFFFFF); }
    static int hex(int h) { return 0xFF000000 | h; }

    /** Draws c over the pixel (alpha blended). */
    static void blend(int[] px, int x, int y, int c) {
        if (x < 0 || y < 0 || x >= S || y >= S) return;
        int i = y * S + x;
        int dst = px[i];
        double al = a(c) / 255.0;
        if (a(dst) == 0) { px[i] = c; return; }
        int out = mix(dst, c | 0xFF000000, al);
        px[i] = alpha(out, Math.max(a(dst), a(c)));
    }

    static void put(int[] px, int x, int y, int c) { if (x >= 0 && y >= 0 && x < S && y < S) px[y * S + x] = c; }

    // ================================================================ the tile shape
    static final double RADIUS = 5;

    /** Inside the rounded square (by pixel centre). */
    static boolean inTile(int x, int y) {
        double cx = x + 0.5, cy = y + 0.5;
        double qx = Math.max(Math.max(RADIUS - cx, cx - (S - RADIUS)), 0);
        double qy = Math.max(Math.max(RADIUS - cy, cy - (S - RADIUS)), 0);
        return qx * qx + qy * qy <= RADIUS * RADIUS;
    }

    /** On the tile's outermost ring of pixels. */
    static boolean edge(int x, int y) {
        if (!inTile(x, y)) return false;
        return !inTile(x - 1, y) || !inTile(x + 1, y) || !inTile(x, y - 1) || !inTile(x, y + 1) || x == 0 || y == 0 || x == S - 1 || y == S - 1;
    }

    /** Distance (in rings) from the tile edge: 0 = outline, 1 = just inside... */
    static int ring(int x, int y) {
        if (!inTile(x, y)) return -1;
        for (int d = 0; d < 6; d++) {
            if (!inTile(x - d - 1, y) || !inTile(x + d + 1, y) || !inTile(x, y - d - 1) || !inTile(x, y + d + 1)
                    || x - d - 1 < 0 || y - d - 1 < 0 || x + d + 1 >= S || y + d + 1 >= S) return d;
        }
        return 6;
    }

    // ================================================================ water palettes
    /** Open water by depth t (0 = shallow, 1 = the abyss): {top, bottom}. */
    static int[] depth(double t) {
        int[][] stops = {
                {hex(0x5FDCEB), hex(0x1D86AC)},
                {hex(0x2A9CC4), hex(0x0E5A86)},
                {hex(0x1A5C93), hex(0x0B2D5E)},
                {hex(0x1A2C6E), hex(0x0A1236)},
                {hex(0x2C1656), hex(0x0B0619)}};
        double f = Math.max(0, Math.min(1, t)) * (stops.length - 1);
        int i = (int) Math.min(stops.length - 2, Math.floor(f));
        double u = f - i;
        return new int[]{mix(stops[i][0], stops[i + 1][0], u), mix(stops[i][1], stops[i + 1][1], u)};
    }

    record Zone(String name, int top, int bottom, double depth) {}

    static final Map<String, Zone> ZONES = new LinkedHashMap<>();
    static {
        ZONES.put("Shallows", new Zone("Shallows", hex(0x86EBF2), hex(0x2BA7C7), 0.0));
        ZONES.put("Kelp Forest", new Zone("Kelp Forest", hex(0x47BFA6), hex(0x175C49), 0.15));
        ZONES.put("Coral Reef", new Zone("Coral Reef", hex(0x55C8EC), hex(0x1A6FA2), 0.2));
        ZONES.put("Lagoon", new Zone("Lagoon", hex(0x95F2E2), hex(0x2BB3A4), 0.05));
        ZONES.put("Shipwreck", new Zone("Shipwreck", hex(0x2F7EA0), hex(0x123C58), 0.45));
        ZONES.put("Open Ocean", new Zone("Open Ocean", hex(0x2073D2), hex(0x0A3780), 0.5));
        ZONES.put("Twilight Zone", new Zone("Twilight Zone", hex(0x2A3E95), hex(0x0E1646), 0.7));
        ZONES.put("Midnight Zone", new Zone("Midnight Zone", hex(0x121A3A), hex(0x04060F), 0.88));
        ZONES.put("The Abyss", new Zone("The Abyss", hex(0x2E1050), hex(0x090312), 1.0));
    }

    // ================================================================ the background tile
    static BufferedImage tile(Tier t) {
        int[] px = new int[S * S];
        Random rnd = new Random((t.mode() + ":" + t.id()).hashCode() * 7919L);
        double d = t.count() > 1 ? t.index() / (t.count() - 1.0) : 0;
        Zone zone = t.mode().equals("fish") && t.zone() != null ? ZONES.get(t.zone()) : null;
        int top, bottom;
        double depth;
        if (zone != null) {
            // a little darker for each fish deeper in the same zone
            int within = Math.min(6, t.within());
            top = sh(zone.top(), 1 - 0.035 * within);
            bottom = sh(zone.bottom(), 1 - 0.035 * within);
            depth = zone.depth();
        } else {
            int[] w = depth(d);
            top = w[0];
            bottom = w[1];
            if (t.mode().equals("crop")) { top = mix(top, hex(0x3FBF8A), 0.16); bottom = mix(bottom, hex(0x14563E), 0.18); }
            depth = d;
        }

        // water: top to bottom, a little darker at the sides
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            if (!inTile(x, y)) continue;
            int c = mix(top, bottom, y / (S - 1.0));
            double side = Math.abs(x - 15.5) / 15.5;
            c = sh(c, 1 - 0.10 * side * side);
            put(px, x, y, c);
        }
        // sun rays in shallow water
        double rays = Math.max(0, 0.30 - depth * 0.45);
        if (rays > 0.01) {
            double[] at = {4 + rnd.nextInt(5), 13 + rnd.nextInt(5), 22 + rnd.nextInt(5)};
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                if (!inTile(x, y)) continue;
                for (double c : at) {
                    double u = x - y * 0.45 - c;
                    if (Math.abs(u) < 1.6) blend(px, x, y, alpha(0xFFFFFF, (int) (255 * rays * (1 - y / 34.0) * (1 - Math.abs(u) / 1.6))));
                }
            }
        }

        // the floor / scene
        switch (t.mode()) {
            case "ore" -> rock(px, rnd, bottom, depth);
            case "crop" -> garden(px, rnd, bottom, depth);
            default -> scene(px, rnd, zone == null ? "Open Ocean" : zone.name(), bottom, depth);
        }

        // glowing specks in deep water
        int glows = (int) Math.round(Math.max(0, depth - 0.45) * 12);
        for (int i = 0; i < glows; i++) {
            int x = side(rnd), y = 4 + rnd.nextInt(20);
            int c = rnd.nextBoolean() ? hex(0x6FFFE9) : hex(0xC77DFF);
            put(px, x, y, c);
            for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) blend(px, x + o[0], y + o[1], alpha(c, 70));
        }
        // bubbles round the sides (the middle is for the item)
        int bubbles = 3 + rnd.nextInt(3);
        for (int i = 0; i < bubbles; i++) {
            int x = side(rnd), y = 3 + rnd.nextInt(22);
            boolean big = rnd.nextInt(3) == 0;
            int c = alpha(0xE6FFFF, depth > 0.7 ? 120 : 170);
            if (big) {
                for (int[] o : new int[][]{{0, -1}, {1, 0}, {0, 1}, {-1, 0}}) blend(px, x + o[0], y + o[1], c);
                blend(px, x - 1, y - 1, alpha(0xFFFFFF, 60));
            } else {
                blend(px, x, y, c);
            }
        }

        // glassy rim: a dark outline and a light line along the top
        int outline = sh(mix(bottom, hex(0x02060C), 0.4), 0.7);
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int rg = ring(x, y);
            if (rg == 0) put(px, x, y, outline);
            else if (rg == 1 && y <= 2) blend(px, x, y, alpha(0xFFFFFF, 70));
            else if (rg == 1 && y >= S - 3) blend(px, x, y, alpha(0x000000, 60));
        }
        return image(px);
    }


    /** A random x near the left or right side. */
    static int side(Random rnd) { return rnd.nextBoolean() ? 2 + rnd.nextInt(5) : S - 3 - rnd.nextInt(5); }

    /** Ores: a rocky floor with glinting specks. */
    static void rock(int[] px, Random rnd, int water, double depth) {
        int stone = mix(hex(0x5A6470), hex(0x1C1A2A), depth);
        int dark = sh(stone, 0.65);
        double ph = rnd.nextDouble() * 6;
        for (int x = 0; x < S; x++) {
            int h = (int) Math.round(26 + 1.6 * Math.sin(x * 0.55 + ph) + 1.1 * Math.sin(x * 1.3 + ph * 2));
            for (int y = h; y < S; y++) {
                if (!inTile(x, y)) continue;
                put(px, x, y, y == h ? lighten(stone, 0.18) : ((x * 7 + y * 3) % 5 == 0 ? dark : stone));
            }
        }
        // a couple of boulders on the sides
        for (int s = 0; s < 2; s++) {
            int cx = s == 0 ? 3 + rnd.nextInt(3) : S - 4 - rnd.nextInt(3), cy = 24 + rnd.nextInt(2);
            for (int y = cy - 2; y <= cy + 3; y++) for (int x = cx - 3; x <= cx + 3; x++) {
                double q = ((x - cx) * (x - cx)) / 9.0 + ((y - cy) * (y - cy)) / 6.0;
                if (q <= 1 && inTile(x, y)) put(px, x, y, y < cy - 1 ? lighten(stone, 0.12) : stone);
            }
        }
        int[] glints = {hex(0xFFD54F), hex(0x4DE1D2), hex(0xFF8FB1)};
        for (int i = 0; i < 4; i++) {
            int x = 2 + rnd.nextInt(S - 4), y = 28 + rnd.nextInt(3);
            if (inTile(x, y)) put(px, x, y, glints[rnd.nextInt(glints.length)]);
        }
    }

    /** Crops: a sandy bed with seagrass, glowing at depth. */
    static void garden(int[] px, Random rnd, int water, double depth) {
        int sand = mix(hex(0xE3CC8E), hex(0x3B3550), depth * 0.85);
        double ph = rnd.nextDouble() * 6;
        for (int x = 0; x < S; x++) {
            int h = (int) Math.round(27.5 + 1.2 * Math.sin(x * 0.35 + ph));
            for (int y = h; y < S; y++) {
                if (!inTile(x, y)) continue;
                put(px, x, y, y == h ? lighten(sand, 0.2) : ((x + y * 2) % 7 == 0 ? sh(sand, 0.85) : sand));
            }
        }
        int grass = mix(hex(0x3FAE4F), hex(0x1F6A5A), depth);
        int tip = depth > 0.55 ? hex(0x7CFFB2) : lighten(grass, 0.35);
        for (int s = 0; s < 4; s++) {
            int x0 = s < 2 ? 2 + s * 3 + rnd.nextInt(2) : S - 3 - (s - 2) * 3 - rnd.nextInt(2);
            int len = 5 + rnd.nextInt(5);
            double sway = (rnd.nextDouble() - 0.5) * 0.5;
            for (int i = 0; i < len; i++) {
                int y = 27 - i;
                int x = x0 + (int) Math.round(Math.sin(i * 0.6) * 0.8 + sway * i);
                if (inTile(x, y)) put(px, x, y, i >= len - 2 ? tip : grass);
            }
        }
    }

    /** Fishing zones: each has its own look. */
    static void scene(int[] px, Random rnd, String zone, int water, double depth) {
        switch (zone) {
            case "Shallows" -> {
                sandFloor(px, rnd, hex(0xF0DCA2), 27.5);
                // shimmering light on the surface
                for (int x = 3; x < S - 3; x++) if ((x + rnd.nextInt(2)) % 4 == 0) blend(px, x, 2 + (x % 3 == 0 ? 1 : 0), alpha(0xFFFFFF, 120));
            }
            case "Kelp Forest" -> {
                sandFloor(px, rnd, hex(0x8C7A52), 28.5);
                for (int s = 0; s < 4; s++) {
                    int x0 = s < 2 ? 2 + s * 3 : S - 3 - (s - 2) * 3;
                    int c = s % 2 == 0 ? hex(0x2F8F46) : hex(0x23703A);
                    double ph = rnd.nextDouble() * 6;
                    for (int y = 28; y > 3 + rnd.nextInt(4); y--) {
                        int x = x0 + (int) Math.round(Math.sin(y * 0.4 + ph));
                        if (inTile(x, y)) put(px, x, y, c);
                        if (y % 5 == 0 && inTile(x + 1, y)) put(px, x + 1, y, lighten(c, 0.25));
                    }
                }
            }
            case "Coral Reef" -> {
                sandFloor(px, rnd, hex(0xE8CF96), 28);
                int[] cols = {hex(0xFF6F91), hex(0xFF9F45), hex(0xB66DFF), hex(0xFFD34E)};
                int[] xs = {3, 8, 23, 28};
                for (int i = 0; i < xs.length; i++) {
                    int c = cols[(i + rnd.nextInt(2)) % cols.length];
                    int cx = xs[i], cy = 26, r = 2 + rnd.nextInt(2);
                    for (int y = cy - r; y <= cy + 2; y++) for (int x = cx - r; x <= cx + r; x++) {
                        if ((x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r + 1 && inTile(x, y)) put(px, x, y, y < cy - r / 2 ? lighten(c, 0.2) : c);
                    }
                    // a branch on top
                    for (int k = 0; k < 3; k++) if (inTile(cx + (k % 2), cy - r - k)) put(px, cx + (k % 2), cy - r - k, c);
                }
            }
            case "Lagoon" -> {
                sandFloor(px, rnd, hex(0xF2E2B0), 28);
                // lily pads on the surface
                for (int s = 0; s < 2; s++) {
                    int cx = s == 0 ? 6 + rnd.nextInt(3) : 23 + rnd.nextInt(3), cy = 3;
                    for (int y = cy - 1; y <= cy + 1; y++) for (int x = cx - 3; x <= cx + 3; x++) {
                        double q = ((x - cx) * (x - cx)) / 9.0 + (y - cy) * (y - cy) / 2.0;
                        if (q <= 1 && !(x == cx && y == cy - 1) && inTile(x, y)) put(px, x, y, y == cy - 1 ? hex(0x7BD86A) : hex(0x4CAF50));
                    }
                }
            }
            case "Shipwreck" -> {
                sandFloor(px, rnd, hex(0x7A6A4C), 28.5);
                int wood = hex(0x6D4C2F), woodL = hex(0x8A6440);
                // a broken plank across the bottom left and a leaning mast on the right
                for (int i = 0; i < 12; i++) {
                    int x = 1 + i, y = 25 + i / 4;
                    if (inTile(x, y)) put(px, x, y, i % 3 == 0 ? woodL : wood);
                    if (inTile(x, y + 1)) put(px, x, y + 1, sh(wood, 0.8));
                }
                for (int y = 6; y < 28; y++) {
                    int x = 27 - (28 - y) / 7;
                    if (inTile(x, y)) put(px, x, y, wood);
                    if (y == 11) for (int k = -3; k <= 2; k++) if (inTile(x + k, y)) put(px, x + k, y, woodL);
                }
                for (int i = 0; i < 3; i++) { int x = 16 + rnd.nextInt(8), y = 29 + rnd.nextInt(2); if (inTile(x, y)) put(px, x, y, hex(0xFFD54F)); }
            }
            case "Open Ocean" -> {
                // a small school of fish far off
                int cx = 22 + rnd.nextInt(4), cy = 5 + rnd.nextInt(3);
                for (int i = 0; i < 5; i++) blend(px, cx + (i % 3) * 2, cy + i / 3 * 2 + (i % 2), alpha(0x06203F, 170));
            }
            case "Twilight Zone" -> {
                // a faint jellyfish
                int cx = 5 + rnd.nextInt(2), cy = 6;
                int c = alpha(0xB8A6FF, 150);
                for (int x = cx - 2; x <= cx + 2; x++) blend(px, x, cy, c);
                for (int x = cx - 1; x <= cx + 1; x++) blend(px, x, cy - 1, c);
                for (int k = 0; k < 4; k++) { blend(px, cx - 2 + k + (k / 2), cy + 1 + (k % 2), alpha(0xB8A6FF, 100)); }
            }
            case "Midnight Zone" -> {
                // an angler's lure on its stalk in the top corner
                int c = hex(0x2A2F45);
                for (int i = 0; i < 6; i++) put(px, 3 + i / 2, 9 - i, c);
                int lx = 6, ly = 3;
                put(px, lx, ly, hex(0xFFF3A0));
                for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) blend(px, lx + o[0], ly + o[1], alpha(0xFFE57F, 170));
                for (int[] o : new int[][]{{1, 1}, {-1, -1}, {1, -1}, {-1, 1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) blend(px, lx + o[0], ly + o[1], alpha(0xFFE57F, 60));
            }
            case "The Abyss" -> {
                // glowing cracks along the bottom and two eyes in the dark
                int rockC = hex(0x120A1E);
                for (int x = 0; x < S; x++) for (int y = 27 + (x * 5 % 3); y < S; y++) if (inTile(x, y)) put(px, x, y, rockC);
                int x = 3, y = 29;
                for (int i = 0; i < 26; i++) {
                    x++;
                    y += rnd.nextInt(3) - 1;
                    y = Math.max(27, Math.min(30, y));
                    if (inTile(x, y)) put(px, x, y, i % 4 == 0 ? hex(0xFF4D6D) : hex(0xB84DFF));
                }
                int ex = 22 + rnd.nextInt(4), ey = 5 + rnd.nextInt(3);
                put(px, ex, ey, hex(0xFF3355));
                put(px, ex + 3, ey, hex(0xFF3355));
                blend(px, ex, ey + 1, alpha(0xFF3355, 80));
                blend(px, ex + 3, ey + 1, alpha(0xFF3355, 80));
            }
            default -> { }
        }
    }

    static void sandFloor(int[] px, Random rnd, int sand, double base) {
        double ph = rnd.nextDouble() * 6;
        for (int x = 0; x < S; x++) {
            int h = (int) Math.round(base + 1.1 * Math.sin(x * 0.4 + ph));
            for (int y = h; y < S; y++) {
                if (!inTile(x, y)) continue;
                put(px, x, y, y == h ? lighten(sand, 0.18) : ((x * 3 + y) % 6 == 0 ? sh(sand, 0.88) : sand));
            }
        }
    }

    // ================================================================ frames
    static final int FRAMES = 12;

    static void writeFrame(String state) throws IOException {
        String name = "zone/frame_" + state;
        BufferedImage img;
        if (state.equals("selected")) {
            img = new BufferedImage(S, S * FRAMES, BufferedImage.TYPE_INT_ARGB);
            for (int f = 0; f < FRAMES; f++) {
                int[] px = selected(f);
                for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) img.setRGB(x, f * S + y, px[y * S + x]);
            }
            write(ab.resolve("textures/item/" + name + ".png.mcmeta"), "{\"animation\":{\"frametime\":2}}");
        } else {
            img = image(state.equals("locked") ? locked() : open());
        }
        png(ab.resolve("textures/item/" + name + ".png"), img);
        write(ab.resolve("models/item/" + name + ".json"), flatModel(name, 16));
    }

    /** Unlocked: a teal rim with pearls in the corners. */
    static int[] open() {
        int[] px = new int[S * S];
        int teal = hex(0x3FE0D0), deep = hex(0x0E7C86);
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int rg = ring(x, y);
            if (rg == 0) put(px, x, y, deep);
            else if (rg == 1) put(px, x, y, teal);
        }
        for (int[] c : corners(3)) { put(px, c[0], c[1], hex(0xF5FBFF)); blend(px, c[0] + 1, c[1] + 1, alpha(0x9FEFFF, 140)); }
        return px;
    }

    /** Selected: a thick gold rim with a shine running round it, and a green check badge. */
    static int[] selected(int frame) {
        int[] px = new int[S * S];
        int goldD = hex(0xB97A00), gold = hex(0xFFB300), goldL = hex(0xFFE082);
        double glint = frame / (double) FRAMES; // 0..1 round the rim
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int rg = ring(x, y);
            if (rg < 0 || rg > 2) continue;
            int c = rg == 0 ? goldD : rg == 1 ? gold : goldL;
            double p = perimeter(x, y);
            double dist = Math.min(Math.abs(p - glint), 1 - Math.abs(p - glint));
            for (double second : new double[]{0, 0.5}) {
                double d2 = Math.min(Math.abs(p - (glint + second) % 1), 1 - Math.abs(p - (glint + second) % 1));
                dist = Math.min(dist, d2);
            }
            if (dist < 0.045) c = mix(c, hex(0xFFFFFF), 1 - dist / 0.045);
            if (rg == 2) put(px, x, y, alpha(c, 170)); else put(px, x, y, c);
        }
        // the check badge, top right
        double bx = 25.5, by = 6.5, br = 5.2;
        for (int y = 0; y < 14; y++) for (int x = 18; x < S; x++) {
            double dd = Math.hypot(x + 0.5 - bx, y + 0.5 - by);
            if (dd <= br) put(px, x, y, dd > br - 1.1 ? hex(0x0E5A2E) : (y < by - 1 ? hex(0x4BE08A) : hex(0x2ECC71)));
        }
        int[][] check = {{23, 6}, {24, 7}, {25, 8}, {26, 7}, {27, 6}, {28, 5}};
        for (int[] c : check) { put(px, c[0], c[1], hex(0xFFFFFF)); put(px, c[0], c[1] + 1, hex(0xE8FFF0)); }
        // sparkles in the other corners (they twinkle)
        int[][] sp = {{4, 4}, {4, 27}, {27, 27}};
        for (int i = 0; i < sp.length; i++) {
            if ((frame + i * 4) % FRAMES < 6) {
                int[] c = sp[i];
                put(px, c[0], c[1], hex(0xFFFFFF));
                for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) blend(px, c[0] + o[0], c[1] + o[1], alpha(0xFFF3C4, 170));
            }
        }
        return px;
    }

    /** Locked: a dark veil over the tile (the item still shows through), a grey rim and a padlock. */
    static int[] locked() {
        int[] px = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int rg = ring(x, y);
            if (rg < 0) continue;
            if (rg == 0) put(px, x, y, hex(0x2A2F38));
            else if (rg == 1) put(px, x, y, hex(0x6B7280));
            else put(px, x, y, alpha(0x050A14, 150));
        }
        // padlock, bottom right
        int bx0 = 19, by0 = 20, bx1 = 28, by1 = 28;
        int body = hex(0xC9CED6), bodyL = hex(0xE6E9EE), bodyD = hex(0x8A919C), line = hex(0x1C2027);
        // shackle
        double cx = (bx0 + bx1 + 1) / 2.0, cy = by0;
        for (int y = by0 - 6; y <= by0; y++) for (int x = bx0; x <= bx1; x++) {
            double dd = Math.hypot(x + 0.5 - cx, y + 0.5 - cy);
            if (y + 0.5 <= cy && dd <= 4.4 && dd >= 2.4) put(px, x, y, dd > 3.6 || dd < 2.9 ? line : hex(0xA7AEB8));
        }
        for (int y = by0; y <= by1; y++) for (int x = bx0; x <= bx1; x++) {
            boolean border = x == bx0 || x == bx1 || y == by0 || y == by1;
            put(px, x, y, border ? line : y == by0 + 1 ? bodyL : y >= by1 - 1 ? bodyD : body);
        }
        int kx = (bx0 + bx1) / 2;
        put(px, kx, by0 + 3, line); put(px, kx + 1, by0 + 3, line);
        put(px, kx, by0 + 4, line); put(px, kx + 1, by0 + 4, line);
        put(px, kx, by0 + 5, line);
        return px;
    }

    /** Where (x, y) is round the rim, 0..1 clockwise from the top middle. */
    static double perimeter(int x, int y) {
        double a = Math.atan2(x + 0.5 - S / 2.0, -(y + 0.5 - S / 2.0));
        return (a / (2 * Math.PI) + 1) % 1;
    }

    static int[][] corners(int in) { return new int[][]{{in, in}, {S - 1 - in, in}, {in, S - 1 - in}, {S - 1 - in, S - 1 - in}}; }

    // ================================================================ files
    static BufferedImage image(int[] px) {
        BufferedImage img = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, S, S, px, 0, S);
        return img;
    }

    static void png(Path p, BufferedImage img) throws IOException {
        Files.createDirectories(p.getParent());
        ImageIO.write(img, "png", p.toFile());
    }

    static void write(Path p, String s) throws IOException {
        Files.createDirectories(p.getParent());
        Files.writeString(p, s, StandardCharsets.UTF_8);
    }

    static String f(double v) {
        String s = String.format(Locale.ROOT, "%.4f", v);
        s = s.replaceAll("0+$", "");
        return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
    }

    // ================================================================ preview (local only: uses the jar's textures)
    static void preview(Path dir, List<Tier> tiers, Vanilla vanilla) throws IOException {
        Files.createDirectories(dir);
        int cell = 72, scale = 2;
        BufferedImage[] frames = {image(locked()), image(open()), image(selected(0))};
        for (String mode : MODES) {
            List<Tier> list = tiers.stream().filter(t -> t.mode().equals(mode)).toList();
            int cols = 9, rows = (list.size() + cols - 1) / cols;
            BufferedImage sheet = new BufferedImage(cols * cell, rows * (cell + 12), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = sheet.createGraphics();
            g.setColor(new Color(0x2B2D3A));
            g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
            g.setFont(new Font("SansSerif", Font.PLAIN, 9));
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            for (int i = 0; i < list.size(); i++) {
                Tier t = list.get(i);
                // first row locked, last selected, the rest open: shows all 3 looks on every sheet
                int state = i < cols ? 0 : i == list.size() - 1 ? 2 : 1;
                BufferedImage icon = compose(tile(t), vanilla.sprite(t.icon().toLowerCase(Locale.ROOT)), frames[state], t.icon());
                int x = (i % cols) * cell + 4, y = (i / cols) * (cell + 12) + 2;
                g.drawImage(icon, x, y, S * scale, S * scale, null);
                g.setColor(Color.WHITE);
                String label = t.name().length() > 13 ? t.name().substring(0, 13) : t.name();
                g.drawString(label, x, y + S * scale + 10);
            }
            g.dispose();
            ImageIO.write(sheet, "png", dir.resolve("zones_" + mode + ".png").toFile());
        }
    }

    static BufferedImage compose(BufferedImage bg, BufferedImage sprite, BufferedImage frame, String icon) {
        BufferedImage out = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(bg, 0, 0, null);
        if (sprite != null) {
            boolean block = sprite.getWidth() == 16 && isBlockish(icon);
            int size = (int) Math.round(S * (block ? 0.6 : 0.72));
            int o = (S - size) / 2;
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(sprite, o, o, size, size, null);
        }
        g.drawImage(frame, 0, 0, null);
        g.dispose();
        return out;
    }

    static boolean isBlockish(String icon) {
        String i = icon.toUpperCase(Locale.ROOT);
        return i.endsWith("_ORE") || i.endsWith("_BLOCK") || i.equals("ANCIENT_DEBRIS") || i.contains("PRISMARINE") && !i.endsWith("SHARD") && !i.endsWith("CRYSTALS")
                || i.equals("OBSIDIAN") || i.equals("CRYING_OBSIDIAN") || i.equals("SEA_LANTERN") || i.equals("SCULK") || i.equals("REINFORCED_DEEPSLATE")
                || i.equals("BUDDING_AMETHYST") || i.equals("SPONGE");
    }

    // ================================================================ a tiny JSON reader / writer
    static final class Json {
        record Num(String raw) {}

        static Object parse(String s) { int[] at = {0}; Object v = value(s, at); return v; }

        static Object value(String s, int[] at) {
            ws(s, at);
            char c = s.charAt(at[0]);
            if (c == '{') {
                Map<String, Object> m = new LinkedHashMap<>();
                at[0]++;
                ws(s, at);
                if (s.charAt(at[0]) == '}') { at[0]++; return m; }
                while (true) {
                    ws(s, at);
                    String k = string(s, at);
                    ws(s, at);
                    at[0]++; // :
                    m.put(k, value(s, at));
                    ws(s, at);
                    char n = s.charAt(at[0]++);
                    if (n == '}') return m;
                }
            }
            if (c == '[') {
                List<Object> l = new ArrayList<>();
                at[0]++;
                ws(s, at);
                if (s.charAt(at[0]) == ']') { at[0]++; return l; }
                while (true) {
                    l.add(value(s, at));
                    ws(s, at);
                    char n = s.charAt(at[0]++);
                    if (n == ']') return l;
                }
            }
            if (c == '"') return string(s, at);
            if (s.startsWith("true", at[0])) { at[0] += 4; return Boolean.TRUE; }
            if (s.startsWith("false", at[0])) { at[0] += 5; return Boolean.FALSE; }
            if (s.startsWith("null", at[0])) { at[0] += 4; return null; }
            int st = at[0];
            while (at[0] < s.length() && "+-0123456789.eE".indexOf(s.charAt(at[0])) >= 0) at[0]++;
            return new Num(s.substring(st, at[0]));
        }

        static void ws(String s, int[] at) { while (at[0] < s.length() && Character.isWhitespace(s.charAt(at[0]))) at[0]++; }

        static String string(String s, int[] at) {
            StringBuilder sb = new StringBuilder();
            at[0]++; // "
            while (true) {
                char c = s.charAt(at[0]++);
                if (c == '"') return sb.toString();
                if (c == '\\') {
                    char e = s.charAt(at[0]++);
                    switch (e) {
                        case 'n' -> sb.append('\n');
                        case 't' -> sb.append('\t');
                        case 'u' -> { sb.append((char) Integer.parseInt(s.substring(at[0], at[0] + 4), 16)); at[0] += 4; }
                        default -> sb.append(e);
                    }
                } else sb.append(c);
            }
        }

        static String write(Object v) {
            if (v == null) return "null";
            if (v instanceof Num n) return n.raw();
            if (v instanceof Boolean b) return b.toString();
            if (v instanceof String s) return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
            if (v instanceof Map<?, ?> m) {
                StringBuilder sb = new StringBuilder("{");
                boolean first = true;
                for (var e : m.entrySet()) {
                    if (!first) sb.append(',');
                    first = false;
                    sb.append(write(String.valueOf(e.getKey()))).append(':').append(write(e.getValue()));
                }
                return sb.append('}').toString();
            }
            if (v instanceof List<?> l) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < l.size(); i++) { if (i > 0) sb.append(','); sb.append(write(l.get(i))); }
                return sb.append(']').toString();
            }
            return String.valueOf(v);
        }
    }
}
