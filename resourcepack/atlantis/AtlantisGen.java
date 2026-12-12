import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;

/**
 * 18L: the Atlantic armor sets. build-pack.ps1 runs this (java AtlantisGen.java <pack dir> <resourcepack dir>).
 *
 * 30 themes x 4 tiers = 120 sets. Every set gets:
 *  - a detailed 3D hat (worn in the head slot like a carved pumpkin, so it can be any shape), built from lots of
 *    small model elements that share one 128x128 palette texture (abyssal:item/atl_palette, 8x8 cells);
 *  - its own chestplate / leggings / boots look (an equipment asset with painted 64x32 armor layers);
 *  - inventory icons for the three armor pieces.
 * Tier I-IV change the trim (theme colour / silver / gold / glowing prismarine) and add pearls (II),
 * a jewelled medallion (III) and a floating halo or orbiting crystals (IV).
 *
 * Minecraft only lets an element turn round one axis by -45/-22.5/0/22.5/45, so every angle here is a multiple of
 * 22.5 (bigger turns are stored as swapped boxes). Coordinates stay inside -16..32. The worn hat uses the model's
 * "head" view: model 1.6..14.4 is the player's head (front = north = low z).
 *
 * --preview <dir> also renders contact sheets (players wearing every set, hats close up, icons).
 */
public class AtlantisGen {

    static final int X = 0, Y = 1, Z = 2;

    // ================================================================ palette
    record Cell(String name, int rgb, String style) { boolean glow() { return style.equals("glow"); } }

    static final List<Cell> CELLS = new ArrayList<>();
    static final Map<String, Integer> IDX = new HashMap<>();

    static void cell(String name, String hex, String style) {
        if (IDX.containsKey(name)) throw new IllegalStateException("duplicate cell " + name);
        IDX.put(name, CELLS.size());
        CELLS.add(new Cell(name, Integer.parseInt(hex, 16), style));
    }

    static void cells() {
        // shared
        cell("gold", "E8B730", "metal"); cell("gold_dark", "A87A12", "metal"); cell("gold_light", "FFE680", "gloss");
        cell("silver", "C9D1D9", "metal"); cell("silver_dark", "7D8790", "metal");
        cell("prism", "5FFFE6", "glow"); cell("prism_dark", "1FA89A", "metal");
        cell("pearl", "F4EFE8", "pearl"); cell("white", "FFFFFF", "flat"); cell("black", "161616", "gloss");
        cell("eye", "101010", "gloss"); cell("eye_white", "F5F5F5", "gloss"); cell("blush", "F8A5C2", "flat");
        cell("water", "1E88E5", "wave"); cell("water_dark", "0D47A1", "wave"); cell("water_light", "64C8FF", "wave");
        cell("foam", "F0FAFF", "sparkle"); cell("bubble", "CFF4FF", "gloss"); cell("leather", "6A4226", "stitch");
        cell("iron", "2B2B2B", "metal"); cell("barnacle", "D7D2C4", "speckle"); cell("fang", "EEF4F2", "gloss");
        cell("gem_aqua", "00E5FF", "glow"); cell("gem_emerald", "00E676", "glow"); cell("gem_ruby", "FF1744", "glow");
        cell("gem_amethyst", "B388FF", "glow"); cell("gem_sapphire", "2979FF", "glow"); cell("gem_topaz", "FFB300", "glow");
        cell("gem_rose", "FF4FA3", "glow"); cell("gem_void", "9C4DFF", "glow"); cell("gem_pearl", "FFF4F8", "glow");
        // themes
        cell("straw", "E3C27A", "straw"); cell("straw_dark", "B08E4A", "straw"); cell("rope", "D8C08A", "rope");
        cell("feather", "F2F2F2", "feather"); cell("feather_tip", "5A5A5A", "feather"); cell("patch", "3F6FB5", "canvas");
        cell("shell_small", "F7D6C4", "ridge");
        cell("shell_peach", "FFD3A8", "ridge"); cell("shell_coral", "FF8A80", "ridge"); cell("shell_cream", "FFF1DC", "pearl");
        cell("shell_dark", "D49A6A", "flat");
        cell("canvas_sand", "E9D3A1", "canvas"); cell("canvas_sand_dark", "BFA56E", "canvas"); cell("starfish", "FF7A3D", "bumpy");
        cell("starfish_dot", "FFD0A8", "flat"); cell("sand_dollar", "EADCC0", "speckle"); cell("rope_blue", "2F80ED", "rope");
        cell("kelp", "4E8A2A", "vein"); cell("kelp_dark", "2E5A18", "vein"); cell("kelp_light", "8BC34A", "vein");
        cell("kelp_bulb", "C2B53A", "gloss"); cell("clown", "FF7F27", "gloss"); cell("olive_gold", "C6B33D", "metal");
        cell("crab", "D84315", "bumpy"); cell("crab_dark", "8E2A0C", "gloss"); cell("crab_light", "FF9E80", "gloss");
        cell("cap_white", "F4F6F8", "canvas"); cell("cap_shadow", "D5DBE3", "canvas"); cell("navy", "1F3A68", "satin");
        cell("stitch", "3D5A99", "flat");
        cell("coral_pink", "FF6F8E", "pores"); cell("coral_orange", "FF9E58", "pores"); cell("coral_purple", "B66DFF", "pores");
        cell("coral_tip", "FFE0E6", "gloss"); cell("anemone", "FFD54F", "gloss"); cell("brain_coral", "E0A96D", "ridge");
        cell("puffer", "F2C94C", "spots"); cell("puffer_belly", "FFF8DC", "flat"); cell("puffer_spine", "E8E0C8", "flat");
        cell("puffer_lips", "F4A261", "gloss"); cell("puffer_brown", "6D4C2F", "flat");
        cell("turtle_shell", "6B7F3A", "hex"); cell("turtle_scute", "8D7A3F", "ridge"); cell("turtle_rim", "4B5B2A", "flat");
        cell("turtle_skin", "9CC27A", "spots");
        cell("slicker", "F4C20D", "gloss"); cell("slicker_dark", "C69500", "gloss"); cell("cloud", "AEB6C2", "fluffy");
        cell("cloud_dark", "6B7480", "fluffy"); cell("rain", "8FD3FF", "gloss"); cell("bolt", "FFF176", "glow"); cell("slate", "455A64", "flat");
        cell("jelly", "D9B8F0", "gloss"); cell("jelly_dark", "A879C9", "gloss"); cell("jelly_pink", "F48FB1", "gloss");
        cell("jelly_glow", "E1F5FE", "glow");
        cell("clam", "ECE6E0", "ridge"); cell("clam_dark", "B9AFA6", "ridge"); cell("nacre", "E8F0FF", "nacre"); cell("mantle", "3F51B5", "spots");
        cell("shark", "7D8F9B", "flat"); cell("shark_dark", "54646E", "flat"); cell("shark_white", "EEF1F3", "flat");
        cell("gum", "C62828", "gloss");
        cell("lh_red", "D32F2F", "gloss"); cell("lh_white", "F5F5F5", "gloss"); cell("glass", "A7E3F5", "gloss");
        cell("lamp", "FFF59D", "glow"); cell("beam", "FFF9C4", "glow"); cell("rock", "77726B", "speckle"); cell("rock_dark", "4A4743", "speckle");
        cell("beak", "FFB300", "flat"); cell("gull_grey", "9AA3AD", "feather");
        cell("brass", "C9912E", "metal"); cell("brass_dark", "8A5E18", "metal"); cell("copper", "B87333", "metal");
        cell("patina", "4DB6AC", "speckle"); cell("glass_dark", "1B3A4B", "gloss"); cell("rubber", "2E2E2E", "flat");
        cell("seahorse", "F5872A", "ridge"); cell("seahorse_dark", "B85A12", "ridge"); cell("seahorse_fin", "FFD180", "fin");
        cell("teal_band", "1F9E8E", "metal");
        cell("felt", "33313D", "felt"); cell("bone", "EDE6D3", "flat"); cell("coin", "FFC83D", "metal"); cell("plume", "D32F2F", "feather");
        cell("whale", "3D6A8C", "speckle"); cell("whale_dark", "254660", "flat"); cell("whale_belly", "D8E3EC", "groove");
        cell("prismarine", "5BA89A", "brick"); cell("prismarine_dark", "2F6F66", "brick"); cell("crystal", "9FFFF0", "glow");
        cell("crystal_dark", "52D6C3", "crystal"); cell("lantern", "E8FFFB", "glow");
        cell("naut_cream", "F3E3C3", "pearl"); cell("naut_stripe", "9A5A2B", "flat"); cell("naut_tentacle", "E8B07A", "ridge");
        cell("naut_hood", "8D5524", "bumpy");
        cell("narwhal", "A6B6C2", "spots"); cell("narwhal_dark", "66798A", "flat"); cell("ivory", "F6EED8", "ridge"); cell("ivory_dark", "D8CBA6", "ridge");
        cell("navy_felt", "1A237E", "felt"); cell("navy_dark", "0D1442", "felt"); cell("gold_braid", "FFC107", "braid");
        cell("plume_white", "F5F5F5", "feather"); cell("plume_blue", "64B5F6", "feather"); cell("cloud_storm", "4A4F63", "fluffy");
        cell("cockade", "1565C0", "ridge");
        cell("fin_teal", "1DB9A6", "fin"); cell("fin_pink", "F06292", "fin"); cell("shell_pink", "FFCDD2", "ridge"); cell("siren_gold", "F5C542", "metal");
        cell("angler", "30324A", "bumpy"); cell("angler_dark", "1A1B2B", "flat"); cell("lure", "9CFFFF", "glow"); cell("lure_core", "FFFFFF", "glow");
        cell("bio", "3DE7FF", "glow");
        cell("void", "22103A", "dark_sparkle"); cell("void_spike", "140A24", "gloss"); cell("void_glow", "B26BFF", "glow"); cell("void_eye", "FF4FD8", "glow");
        cell("kraken", "B0285A", "spots"); cell("kraken_dark", "6E1238", "flat"); cell("kraken_sucker", "FFC1D3", "flat"); cell("kraken_eye", "FFD54F", "gloss");
        cell("serpent", "1E8C55", "scale"); cell("serpent_dark", "0E4F30", "scale"); cell("serpent_belly", "E8D27A", "ridge");
        cell("serpent_eye", "FF3D00", "glow"); cell("serpent_fin", "47D18B", "fin");
        cell("velvet", "0D47A1", "velvet"); cell("enamel", "1E88E5", "gloss"); cell("aquamarine", "5CF2FF", "glow"); cell("lapis", "0277BD", "metal");
        cell("marble", "EEF1F4", "marble"); cell("marble_dark", "C3CBD3", "marble"); cell("orichalcum", "FF7A45", "glow");
        cell("dome_gold", "F2C14E", "metal"); cell("canal", "2EC4F0", "wave"); cell("window", "7CFFFF", "glow");
    }

    static int shade(int rgb, double f) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        if (f >= 0) { r += (int) ((255 - r) * f); g += (int) ((255 - g) * f); b += (int) ((255 - b) * f); }
        else { r = (int) (r * (1 + f)); g = (int) (g * (1 + f)); b = (int) (b * (1 + f)); }
        return (Math.max(0, Math.min(255, r)) << 16) | (Math.max(0, Math.min(255, g)) << 8) | Math.max(0, Math.min(255, b));
    }

    static int mix(int a, int b, double f) {
        f = Math.max(0, Math.min(1, f));
        int r = (int) Math.round(((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = (int) Math.round((a & 255) * (1 - f) + (b & 255) * f);
        return (r << 16) | (g << 8) | bl;
    }

    static double hash(int x, int y, int seed) {
        long h = x * 374761393L + y * 668265263L + seed * 2147483647L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    static BufferedImage paletteImage() {
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(1858);
        for (int i = 0; i < CELLS.size(); i++) {
            Cell c = CELLS.get(i);
            int ox = (i % 16) * 8, oy = (i / 16) * 8;
            for (int py = 0; py < 8; py++) {
                for (int px = 0; px < 8; px++) {
                    double n = r.nextDouble() * 2 - 1;
                    double f;
                    int base = c.rgb();
                    switch (c.style()) {
                        case "gloss" -> { f = 0.2 - py * 0.05 + n * 0.03; if (px + py <= 2) f += 0.3; }
                        case "glow" -> { double d = Math.hypot(px - 3.5, py - 3.5); f = 0.32 - d * 0.07 + n * 0.02; }
                        case "metal" -> { int s = px + py; f = (s == 4 || s == 5) ? 0.45 : (s == 3 || s == 6) ? 0.2 : -0.05 - py * 0.02; f += n * 0.03; }
                        case "straw" -> { boolean a = ((px / 2 + py / 2) % 2 == 0); f = (a ? 0.08 : -0.1) + n * 0.05; if (px % 2 == 0 && a) f += 0.07; }
                        case "rope" -> f = (((px + py) % 4) < 2 ? 0.1 : -0.12) + n * 0.03;
                        case "canvas" -> f = n * 0.04 + (((px % 2 == 0) ^ (py % 2 == 0)) ? 0.03 : -0.03);
                        case "feather" -> { f = 0.05 + n * 0.04; if (Math.floorMod(px - py, 3) == 0) f -= 0.12; if (px == 3 || px == 4) f += 0.15; }
                        case "ridge" -> f = n * 0.05 + (px % 3 == 0 ? -0.18 : px % 3 == 1 ? 0.12 : 0);
                        case "pores" -> { f = n * 0.06; if (px % 3 == 1 && py % 3 == 1) f = -0.3; }
                        case "spots" -> { f = n * 0.05; if (r.nextDouble() < 0.14) f = -0.28; }
                        case "hex" -> { f = n * 0.04; if (py % 4 == 0 || Math.floorMod(px + (py / 4 % 2) * 2, 4) == 0) f = -0.25; else if (py % 4 == 1) f += 0.1; }
                        case "bumpy" -> { f = n * 0.1; if (r.nextDouble() < 0.12) f += 0.25; }
                        case "vein" -> { f = n * 0.05; if (px == 3 || px == 4) f += 0.18; if (py % 3 == 0 && (px == 2 || px == 5)) f += 0.08; }
                        case "sparkle" -> { f = n * 0.02; double q = r.nextDouble(); if (q < 0.08) f = 0.9; else if (q < 0.2) f = -0.07; }
                        case "dark_sparkle" -> { f = n * 0.06; if (r.nextDouble() < 0.07) { base = 0xB26BFF; f = 0.2; } }
                        case "speckle" -> { f = n * 0.05; if (r.nextDouble() < 0.18) f = -0.25; }
                        case "wave" -> { f = 0.22 * Math.sin(px * 0.9 + py * 0.6) + n * 0.03; if ((px + py * 2) % 7 == 0) f = 0.45; }
                        case "pearl" -> { double d = Math.hypot(px - 2.5, py - 2.5); f = 0.28 - d * 0.07 + n * 0.02; if ((px + py) % 5 == 0) base = mix(base, 0xF8D7E8, 0.5); }
                        case "nacre" -> { int[] tints = {0xF8D7E8, 0xD0F4FF, 0xE6DCFF, 0xFFF4D6}; base = mix(base, tints[Math.floorMod(px + py * 2, 4)], 0.45); f = 0.1 + n * 0.04; }
                        case "scale" -> { int row = py / 2; int cx = Math.floorMod(px + (row % 2) * 2, 4); f = n * 0.03; if (py % 2 == 1 && cx == 0) f = -0.25; else if (cx == 2 && py % 2 == 0) f = 0.15; }
                        case "brick" -> { f = n * 0.06; if (py % 4 == 3 || Math.floorMod(px + (py / 4 % 2) * 4, 8) == 0) f = -0.22; }
                        case "crystal" -> { f = 0.08 + n * 0.03; if ((px + py) % 5 == 0) f += 0.25; if (Math.floorMod(px - py, 6) == 0) f -= 0.15; }
                        case "felt" -> f = n * 0.07;
                        case "braid" -> f = ((px + (py % 2)) % 2 == 0 ? 0.18 : -0.12) + n * 0.03;
                        case "fin" -> f = n * 0.03 + (px % 2 == 0 ? 0.15 : -0.05);
                        case "marble" -> { double v = Math.sin(px * 0.8 + py * 1.3 + 2 * Math.sin(py * 0.7)); f = n * 0.02 + (v > 0.85 ? -0.2 : 0.05); }
                        case "velvet" -> f = n * 0.06 - py * 0.02;
                        case "groove" -> f = n * 0.03 + (py % 2 == 0 ? -0.18 : 0.05);
                        case "fluffy" -> { double d = Math.hypot(px - 3, py - 2.5); f = 0.25 - d * 0.07 + n * 0.06; }
                        case "stitch" -> { f = n * 0.05; if (py == 3 && px % 2 == 0) f = 0.35; if (py == 4 && px % 2 == 1) f = -0.2; }
                        case "satin" -> f = 0.18 - Math.abs(py - 2.5) * 0.08 + n * 0.02;
                        default -> f = n * 0.03;
                    }
                    img.setRGB(ox + px, oy + py, 0xFF000000 | shade(base, Math.max(-0.9, Math.min(1.0, f))));
                }
            }
        }
        return img;
    }

    // ================================================================ model elements
    static final class El {
        double x0, y0, z0, x1, y1, z1, ang, ox, oy, oz;
        int axis;
        String cell;

        El copy() {
            El e = new El();
            e.x0 = x0; e.y0 = y0; e.z0 = z0; e.x1 = x1; e.y1 = y1; e.z1 = z1;
            e.ang = ang; e.ox = ox; e.oy = oy; e.oz = oz; e.axis = axis; e.cell = cell;
            return e;
        }
    }

    static List<El> P = new ArrayList<>();
    static int TIER = 1;
    static String TRIM = "gold", TRIM_DARK = "gold_dark", GEM = "gem_aqua";

    static String res(String cell) {
        return switch (cell) {
            case "trim" -> TRIM;
            case "trim_dark" -> TRIM_DARK;
            case "gem" -> GEM;
            default -> cell;
        };
    }

    /** rotate (x,y,z) +90 degrees round an axis, the way Minecraft turns elements */
    static double[] rot90(int axis, double x, double y, double z) {
        return switch (axis) {
            case Y -> new double[]{z, y, -x};
            case X -> new double[]{x, -z, y};
            default -> new double[]{-y, x, z};
        };
    }

    /** a box centred at c, size s, turned by ang (any multiple of 22.5) round axis through o */
    static void addO(double cx, double cy, double cz, double sx, double sy, double sz, String cell, int axis, double ang,
                     double ox, double oy, double oz) {
        if (sx < 0.02 || sy < 0.02 || sz < 0.02) return;
        cell = res(cell);
        if (!IDX.containsKey(cell)) throw new IllegalArgumentException("unknown cell " + cell);
        ang = Math.round(ang / 22.5) * 22.5;
        long k = Math.round(ang / 90.0);
        double rem = ang - 90 * k;
        int kk = (int) Math.floorMod(k, 4L);
        for (int i = 0; i < kk; i++) {
            double[] c = rot90(axis, cx - ox, cy - oy, cz - oz);
            cx = c[0] + ox; cy = c[1] + oy; cz = c[2] + oz;
        }
        if (kk % 2 == 1) {
            double t;
            switch (axis) {
                case Y -> { t = sx; sx = sz; sz = t; }
                case X -> { t = sy; sy = sz; sz = t; }
                default -> { t = sx; sx = sy; sy = t; }
            }
        }
        El e = new El();
        e.x0 = cx - sx / 2; e.y0 = cy - sy / 2; e.z0 = cz - sz / 2;
        e.x1 = cx + sx / 2; e.y1 = cy + sy / 2; e.z1 = cz + sz / 2;
        e.axis = axis; e.ang = rem; e.cell = cell;
        if (rem == 0) { e.ox = cx; e.oy = cy; e.oz = cz; } else { e.ox = ox; e.oy = oy; e.oz = oz; }
        P.add(e);
    }

    static void add(double cx, double cy, double cz, double sx, double sy, double sz, String cell, int axis, double ang) {
        addO(cx, cy, cz, sx, sy, sz, cell, axis, ang, cx, cy, cz);
    }

    static void box(double cx, double cy, double cz, double sx, double sy, double sz, String cell) {
        add(cx, cy, cz, sx, sy, sz, cell, Y, 0);
    }

    static void rbox(double cx, double cy, double cz, double sx, double sy, double sz, String cell, double r) {
        box(cx, cy, cz, sx, sy - 2 * r, sz - 2 * r, cell);
        box(cx, cy, cz, sx - 2 * r, sy, sz - 2 * r, cell);
        box(cx, cy, cz, sx - 2 * r, sy - 2 * r, sz, cell);
    }

    static double deg(double a) { return Math.toDegrees(a); }

    /** bar in the plane z = const, from (x1,y1) to (x2,y2): w across it, d deep (z) */
    static void segXY(double x1, double y1, double x2, double y2, double z, double w, double d, String cell) {
        double len = Math.hypot(x2 - x1, y2 - y1);
        add((x1 + x2) / 2, (y1 + y2) / 2, z, len, w, d, cell, Z, deg(Math.atan2(y2 - y1, x2 - x1)));
    }

    /** bar in the plane x = const, from (z1,y1) to (z2,y2): w across it, d deep (x) */
    static void segZY(double z1, double y1, double z2, double y2, double x, double w, double d, String cell) {
        double len = Math.hypot(z2 - z1, y2 - y1);
        add(x, (y1 + y2) / 2, (z1 + z2) / 2, d, w, len, cell, X, deg(Math.atan2(-(y2 - y1), z2 - z1)));
    }

    /** flat bar in the plane y = const, from (x1,z1) to (x2,z2): w across it, h tall */
    static void segXZ(double x1, double z1, double x2, double z2, double y, double w, double h, String cell) {
        double len = Math.hypot(x2 - x1, z2 - z1);
        add((x1 + x2) / 2, y, (z1 + z2) / 2, len, h, w, cell, Y, deg(Math.atan2(-(z2 - z1), x2 - x1)));
    }

    static double[] dims(int axis, double a, double b, double t) {
        return switch (axis) {
            case Y -> new double[]{a, t, b};
            case X -> new double[]{t, a, b};
            default -> new double[]{a, b, t};
        };
    }

    /** a round disc D across, h thick, its axis along `axis` */
    static void disc(int axis, double cx, double cy, double cz, double D, double h, String cell) {
        if (D < 1.4) {
            double[] s = dims(axis, D, D, h);
            box(cx, cy, cz, s[0], s[1], s[2], cell);
            return;
        }
        double[] a = dims(axis, D, 0.45 * D, h);
        double[] b = dims(axis, 0.45 * D, D, h - 0.04);
        double[] c = dims(axis, 0.74 * D, 0.74 * D, h - 0.08);
        box(cx, cy, cz, a[0], a[1], a[2], cell);
        box(cx, cy, cz, b[0], b[1], b[2], cell);
        box(cx, cy, cz, c[0], c[1], c[2], cell);
        if (D >= 6) {
            double[] e = dims(axis, D, 0.45 * D, h - 0.02);
            add(cx, cy, cz, e[0], e[1], e[2], cell, axis, 45);
            double[] f = dims(axis, D, 0.45 * D, h - 0.06);
            add(cx, cy, cz, f[0], f[1], f[2], cell, axis, -45);
        }
    }

    /** an elliptic disc facing front (axis z): W wide, H tall */
    static void ediscZ(double cx, double cy, double cz, double W, double H, double t, String cell) {
        box(cx, cy, cz, W, 0.45 * H, t, cell);
        box(cx, cy, cz, 0.45 * W, H, t - 0.03, cell);
        box(cx, cy, cz, 0.74 * W, 0.74 * H, t - 0.06, cell);
    }

    /** the top half of a disc, standing up; axis Z (faces front) or X (faces the side) */
    static void halfDisc(int axis, double cx, double cy, double cz, double R, double d, String cell) {
        double[][] r = {{2 * R, 0.45 * R}, {0.9 * R, R}, {1.48 * R, 0.74 * R}};
        int i = 0;
        for (double[] q : r) {
            double dd = d - 0.03 * i++;
            if (axis == Z) box(cx, cy + q[1] / 2, cz, q[0], q[1], dd, cell);
            else box(cx, cy + q[1] / 2, cz, dd, q[1], q[0], cell);
        }
    }

    /** a flat ring lying down: n segments at radius R, h tall, t thick */
    static void ring(double cx, double cy, double cz, double R, double h, double t, String cell, int n) {
        double half = Math.PI / n;
        double L = 2 * R * Math.tan(half) + t * 0.5;
        for (int k = 0; k < n; k++) {
            double a = 2 * Math.PI * k / n;
            double px = cx + R * Math.cos(a), pz = cz + R * Math.sin(a);
            double tx = -Math.sin(a), tz = Math.cos(a);
            segXZ(px - tx * L / 2, pz - tz * L / 2, px + tx * L / 2, pz + tz * L / 2, cy, t, h, cell);
        }
    }

    static void ring(double cx, double cy, double cz, double R, double h, double t, String cell) {
        ring(cx, cy, cz, R, h, t, cell, 16);
    }

    /** a standing ring: axis Z (in the x-y plane, facing front) or X (in the z-y plane) */
    static void ringV(int axis, double cx, double cy, double cz, double R, double w, double d, String cell, int n) {
        double L = 2 * R * Math.tan(Math.PI / n) + w * 0.5;
        for (int k = 0; k < n; k++) {
            double a = 2 * Math.PI * k / n;
            double ta = -Math.sin(a), tb = Math.cos(a);
            if (axis == Z) {
                double px = cx + R * Math.cos(a), py = cy + R * Math.sin(a);
                segXY(px - ta * L / 2, py - tb * L / 2, px + ta * L / 2, py + tb * L / 2, cz, w, d, cell);
            } else {
                double pz = cz + R * Math.cos(a), py = cy + R * Math.sin(a);
                segZY(pz - ta * L / 2, py - tb * L / 2, pz + ta * L / 2, py + tb * L / 2, cx, w, d, cell);
            }
        }
    }

    /** half an ellipsoid sitting on y0 */
    static void dome(double cx, double y0, double cz, double D, double H, String cell) {
        int n = (int) Math.max(3, Math.min(8, Math.round(H / 0.8)));
        for (int i = 0; i < n; i++) {
            double t = (i + 0.5) / n;
            disc(Y, cx, y0 + H * t, cz, D * Math.sqrt(1 - t * t) * 1.03, H / n, cell);
        }
    }

    static void ellip(double cx, double cy, double cz, double D, double H, String cell) {
        int n = (int) Math.max(3, Math.min(9, Math.round(H / 1.1)));
        for (int i = 0; i < n; i++) {
            double t = -1 + (2 * i + 1.0) / n;
            disc(Y, cx, cy + t * H / 2, cz, D * Math.sqrt(1 - t * t) * 1.05, H / n, cell);
        }
    }

    static void cone(double cx, double y0, double cz, double D0, double D1, double H, String cell, int n) {
        for (int i = 0; i < n; i++) {
            double f = (i + 0.5) / n;
            disc(Y, cx, y0 + H * f, cz, D0 + (D1 - D0) * f, H / n, cell);
        }
    }

    /** a square band hugging the head (centre 8,8), y0..y0+h */
    static void band(double y0, double h, double half, double t, String cell) {
        double cy = y0 + h / 2;
        box(8, cy, 8 - half, 2 * half + t, h, t, cell);
        box(8, cy, 8 + half, 2 * half + t, h, t, cell);
        box(8 - half, cy, 8, t, h, 2 * half - t, cell);
        box(8 + half, cy, 8, t, h, 2 * half - t, cell);
    }

    static void pearl(double x, double y, double z, double d) {
        rbox(x, y, z, d, d, d, "pearl", d * 0.2);
    }

    /** a gem facing front (a diamond in a setting) */
    static void gemFront(double x, double y, double z, double d) {
        disc(Z, x, y, z + 0.1, d * 1.5, 0.3, "trim");
        add(x, y, z - 0.15, d * 0.8, d * 0.8, 0.45, "gem", Z, 45);
    }

    /** beads (cubes) along a path of {x,y,z,size}; cells swap every `stripe` beads when c2 is set */
    static void chain(List<double[]> pts, String c1, String c2, int stripe) {
        int bead = 0;
        for (int i = 0; i + 1 < pts.size(); i++) {
            double[] a = pts.get(i), b = pts.get(i + 1);
            double len = Math.sqrt(sq(b[0] - a[0]) + sq(b[1] - a[1]) + sq(b[2] - a[2]));
            double step = Math.max(0.2, Math.min(a[3], b[3]) * 0.55);
            int n = Math.max(1, (int) Math.ceil(len / step));
            double hz = Math.hypot(b[0] - a[0], b[2] - a[2]);
            double yaw = hz > 0.35 * len ? deg(Math.atan2(-(b[2] - a[2]), b[0] - a[0])) : 0;
            for (int k = 0; k < n; k++) {
                double f = k / (double) n;
                double s = a[3] + (b[3] - a[3]) * f;
                String c = (c2 != null && (bead / stripe) % 2 == 1) ? c2 : c1;
                add(a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f, s, s, s, c, Y, yaw);
                bead++;
            }
        }
        double[] e = pts.get(pts.size() - 1);
        add(e[0], e[1], e[2], e[3], e[3], e[3], (c2 != null && (bead / stripe) % 2 == 1) ? c2 : c1, Y, 0);
    }

    static double sq(double v) { return v * v; }

    /** cubic bezier through 4 control points {x,y,z}, sizes s0 -> s1 */
    static List<double[]> bez(double[] p0, double[] p1, double[] p2, double[] p3, int n, double s0, double s1) {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, u = 1 - t;
            double[] p = new double[4];
            for (int j = 0; j < 3; j++) p[j] = u * u * u * p0[j] + 3 * u * u * t * p1[j] + 3 * u * t * t * p2[j] + t * t * t * p3[j];
            p[3] = s0 + (s1 - s0) * t;
            out.add(p);
        }
        return out;
    }

    static double[] v(double x, double y, double z) { return new double[]{x, y, z}; }

    /** thin bars through points {x,y,z} (each bar lies in an x- or z- plane) */
    static void poly(List<double[]> pts, double w, String c1, String c2) {
        for (int i = 0; i + 1 < pts.size(); i++) {
            double[] a = pts.get(i), b = pts.get(i + 1);
            String c = (c2 != null && i % 2 == 1) ? c2 : c1;
            double dx = b[0] - a[0], dz = b[2] - a[2], dy = b[1] - a[1];
            double ext = w * 0.35;
            if (Math.abs(dx) >= Math.abs(dz)) {
                double len = Math.hypot(dx, dy);
                double ux = dx / len, uy = dy / len;
                segXY(a[0] - ux * ext, a[1] - uy * ext, b[0] + ux * ext, b[1] + uy * ext, (a[2] + b[2]) / 2, w, w, c);
            } else {
                double len = Math.hypot(dz, dy);
                double uz = dz / len, uy = dy / len;
                segZY(a[2] - uz * ext, a[1] - uy * ext, b[2] + uz * ext, b[1] + uy * ext, (a[0] + b[0]) / 2, w, w, c);
            }
        }
    }

    /** a five-armed starfish; axis Z faces front (out = -1), Y faces up (out = +1), X faces out (out = -1 left / +1 right) */
    static void star(int axis, double cx, double cy, double cz, double R, double th, double out, String cell, String dot) {
        double[] f = {0, 0.42, 0.78, 1.0};
        double[] w = {0.5, 0.34, 0.2};
        for (int k = 0; k < 5; k++) {
            double a = Math.toRadians(90 + 72 * k);
            double ca = Math.cos(a), sa = Math.sin(a);
            for (int j = 0; j < 3; j++) {
                double t2 = th * (1 - 0.2 * j);
                if (axis == Z) segXY(cx + ca * R * f[j], cy + sa * R * f[j], cx + ca * R * f[j + 1], cy + sa * R * f[j + 1], cz, R * w[j], t2, cell);
                else if (axis == Y) segXZ(cx + ca * R * f[j], cz + sa * R * f[j], cx + ca * R * f[j + 1], cz + sa * R * f[j + 1], cy, R * w[j], t2, cell);
                else segZY(cz + ca * R * f[j], cy + sa * R * f[j], cz + ca * R * f[j + 1], cy + sa * R * f[j + 1], cx, R * w[j], t2, cell);
            }
            if (dot != null) {
                double ds = Math.max(0.25, R * 0.13);
                for (double fr : new double[]{0.35, 0.62}) {
                    double p = ca * R * fr, q = sa * R * fr;
                    if (axis == Z) box(cx + p, cy + q, cz + out * th / 2, ds, ds, 0.12, dot);
                    else if (axis == Y) box(cx + p, cy + out * th / 2, cz + q, ds, 0.12, ds, dot);
                    else box(cx + out * th / 2, cy + q, cz + p, 0.12, ds, ds, dot);
                }
            }
        }
        disc(axis, cx, cy, cz, R * 0.55, th * 1.15, cell);
    }

    /** a scallop fan standing up (axis Z faces front), hinge at (cx,cy) */
    static void scallop(double cx, double cy, double cz, double R, String web, String rib1, String rib2) {
        halfDisc(Z, cx, cy, cz + 0.35, R * 0.97, 0.5, web);
        for (int k = 1; k <= 7; k++) {
            double a = Math.toRadians(22.5 * k);
            segXY(cx, cy, cx + R * Math.cos(a), cy + R * Math.sin(a), cz, Math.max(0.35, R * 0.17), 0.6, k % 2 == 0 ? rib1 : rib2);
        }
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(11.25 + 22.5 * k);
            double s = Math.max(0.3, R * 0.12);
            box(cx + R * 0.97 * Math.cos(a), cy + R * 0.97 * Math.sin(a), cz + 0.1, s, s, 0.55, web);
        }
        box(cx - R * 0.3, cy + R * 0.08, cz, R * 0.32, R * 0.2, 0.7, rib2);
        box(cx + R * 0.3, cy + R * 0.08, cz, R * 0.32, R * 0.2, 0.7, rib2);
    }

    /** copies every element added since `from`, mirrored left-right round x = 8 */
    static void mirror(int from) {
        int n = P.size();
        for (int i = from; i < n; i++) {
            El e = P.get(i).copy();
            double x0 = 16 - e.x1, x1 = 16 - e.x0;
            e.x0 = x0; e.x1 = x1; e.ox = 16 - e.ox;
            if (e.axis != X) e.ang = -e.ang;
            P.add(e);
        }
    }

    // ================================================================ themes
    /** where the tier extras go: pearls round ringY at ringR (square or round), the medallion at (8, frontY, frontZ), the halo above top */
    record Anchor(double ringY, double ringR, boolean square, double frontY, double frontZ, double top) {}

    record Theme(String key, String name, String chat, int base, int dark, int light, int accent, String pattern,
                 int trimRgb, String trimCell, String trimDark, String gem, Function<Random, Anchor> hat, int seed) {}

    static final List<Theme> THEMES = new ArrayList<>();

    static void theme(String key, String name, String chat, String base, String dark, String light, String accent, String pattern,
                      String trimHex, String trimCell, String trimDark, String gem, Function<Random, Anchor> hat) {
        THEMES.add(new Theme(key, name, chat, hex(base), hex(dark), hex(light), hex(accent), pattern, hex(trimHex), trimCell, trimDark,
                gem, hat, key.hashCode()));
    }

    static int hex(String s) { return Integer.parseInt(s, 16); }

    static final String[] ROMAN = {"I", "II", "III", "IV"};
    static final int[] TIER_TRIM = {0, 0xC9D1D9, 0xE8B730, 0x5FFFE6};

    static void themes() {
        theme("castaway", "Castaway", "#C8A97E", "9C7B5B", "6B5038", "C8A97E", "3FA9F5", "grain", "D8C08A", "rope", "straw_dark", "gem_emerald", AtlantisGen::hatCastaway);
        theme("seashell", "Seashell", "#FFCBA4", "FFD9B0", "D49A6A", "FFF5E6", "FF8A80", "ridges", "FF8A80", "shell_coral", "shell_dark", "gem_rose", AtlantisGen::hatSeashell);
        theme("beachcomber", "Beachcomber", "#E6C88A", "E6C88A", "B89A5E", "F5E6BF", "2F80ED", "speckle", "2F80ED", "rope_blue", "navy", "gem_topaz", AtlantisGen::hatBeachcomber);
        theme("kelpwood", "Kelpwood", "#7CB342", "4E7D2A", "2F5218", "8BC34A", "C6B33D", "kelp", "C6B33D", "olive_gold", "kelp_dark", "gem_emerald", AtlantisGen::hatKelp);
        theme("crabclaw", "Crabclaw", "#FF7043", "D84315", "8E2A0C", "FF8A65", "FFE0B2", "plates", "FF9E80", "crab_light", "crab_dark", "gem_ruby", AtlantisGen::hatCrab);
        theme("sea_captain", "Sea Captain", "#7FA7FF", "EEF1F5", "1F3A68", "FFFFFF", "D32F2F", "sailor", "1F3A68", "navy", "stitch", "gem_sapphire", AtlantisGen::hatCaptain);
        theme("coral_crown", "Coral Crown", "#FF7F7F", "FF6F8E", "C2185B", "FFC1B8", "FFB74D", "pores", "FFB74D", "coral_orange", "brain_coral", "gem_rose", AtlantisGen::hatCoral);
        theme("pufferfish", "Pufferfish", "#F2C94C", "F2C94C", "B8860B", "FFF3B0", "6D4C2F", "spots", "6D4C2F", "puffer_brown", "puffer_lips", "gem_topaz", AtlantisGen::hatPuffer);
        theme("sea_turtle", "Sea Turtle", "#6DBE45", "5B8C3A", "3B5B26", "A5C882", "8D6E3F", "hex", "8D6E3F", "turtle_scute", "turtle_rim", "gem_emerald", AtlantisGen::hatTurtle);
        theme("squall", "Squall", "#FFD54F", "F4C20D", "B88A00", "FFE873", "455A64", "slicker", "455A64", "slate", "cloud_dark", "gem_topaz", AtlantisGen::hatSquall);
        theme("moonjelly", "Moonjelly", "#D7A8E8", "CE93D8", "8E5BA8", "F3E5F5", "80DEEA", "rings", "80DEEA", "jelly_glow", "jelly_dark", "gem_amethyst", AtlantisGen::hatJelly);
        theme("pearl_clam", "Pearl Clam", "#F8E1EC", "F2EEEA", "B0A69E", "FFFFFF", "F8BBD0", "ridges", "F8BBD0", "shell_pink", "clam_dark", "gem_pearl", AtlantisGen::hatClam);
        theme("riptide", "Riptide", "#29B6F6", "0288D1", "01579B", "81D4FA", "FFFFFF", "waves", "E0F7FA", "foam", "water_dark", "gem_sapphire", AtlantisGen::hatRiptide);
        theme("sharkbite", "Sharkbite", "#90A4AE", "78909C", "455A64", "ECEFF1", "B71C1C", "belly", "37474F", "shark_dark", "eye", "gem_ruby", AtlantisGen::hatShark);
        theme("lighthouse", "Lighthouse", "#EF5350", "D32F2F", "8E1B1B", "F5F5F5", "FFD54F", "bands", "2B2B2B", "iron", "rock_dark", "gem_topaz", AtlantisGen::hatLighthouse);
        theme("deep_diver", "Deep Diver", "#D4A04C", "B87333", "7A4A1E", "F2B46B", "4DB6AC", "rivets", "8A5E18", "brass_dark", "copper", "gem_aqua", AtlantisGen::hatDiver);
        theme("seahorse", "Seahorse", "#FF9800", "F57C00", "A84300", "FFB74D", "26A69A", "scales", "26A69A", "teal_band", "seahorse_dark", "gem_aqua", AtlantisGen::hatSeahorse);
        theme("sunken_gold", "Sunken Gold", "#FFCA28", "2B2B2B", "121212", "5A5A5A", "FFCA28", "coat", "FFC83D", "coin", "gold_dark", "gem_ruby", AtlantisGen::hatPirate);
        theme("whalesong", "Whalesong", "#6FA0CC", "37607F", "1E3A52", "B0C4D4", "81D4FA", "speckle", "1E3A52", "whale_dark", "water_dark", "gem_sapphire", AtlantisGen::hatWhale);
        theme("prismarine", "Prismarine", "#4DD0B8", "4DB6AC", "2E7D72", "A7FFEB", "80FFEA", "facets", "2E7D72", "prismarine_dark", "prismarine", "gem_aqua", AtlantisGen::hatPrismarine);
        theme("nautilus", "Nautilus", "#E8C48A", "F3E3C3", "8D5524", "FFF8E7", "C97B3D", "spiral", "C97B3D", "naut_tentacle", "naut_stripe", "gem_pearl", AtlantisGen::hatNautilus);
        theme("narwhal", "Narwhal", "#B3C7D6", "9FB3C2", "5C7385", "E6EEF3", "FFFDE7", "spots", "5C7385", "narwhal_dark", "ivory_dark", "gem_sapphire", AtlantisGen::hatNarwhal);
        theme("stormcaller", "Stormcaller", "#8C9EFF", "1A237E", "0D1442", "3949AB", "FFD600", "coat", "FFC107", "gold_braid", "gold_dark", "gem_topaz", AtlantisGen::hatStorm);
        theme("siren", "Siren", "#F06EA9", "00897B", "004D40", "80CBC4", "EC407A", "scales", "F5C542", "siren_gold", "gold_dark", "gem_rose", AtlantisGen::hatSiren);
        theme("anglerfish", "Anglerfish", "#7CFFFF", "2B2D42", "141526", "4A4E69", "7CFFFF", "runes", "4A4E69", "angler_dark", "angler", "gem_aqua", AtlantisGen::hatAngler);
        theme("abyssal", "Abyssal", "#A97BFF", "2A0E45", "12051F", "6A3FA0", "B388FF", "runes", "6A3FA0", "void_spike", "void", "gem_void", AtlantisGen::hatAbyssal);
        theme("kraken", "Kraken", "#E0457B", "A0204A", "5E0F2B", "E05A87", "FFD180", "suckers", "5E0F2B", "kraken_dark", "kraken", "gem_ruby", AtlantisGen::hatKraken);
        theme("leviathan", "Leviathan", "#2ECC71", "1B7F4D", "0B4A2B", "5FD39A", "FFD600", "scales", "E8B730", "gold", "gold_dark", "gem_emerald", AtlantisGen::hatLeviathan);
        theme("poseidon", "Poseidon", "#00E5FF", "E8B730", "A87A12", "FFE680", "00E5FF", "gilded", "0277BD", "lapis", "velvet", "gem_aqua", AtlantisGen::hatPoseidon);
        theme("atlantis", "Atlantis", "#00E5FF", "ECEFF1", "B0BEC5", "FFFFFF", "00E5FF", "marble", "E8B730", "gold", "gold_dark", "gem_aqua", AtlantisGen::hatAtlantis);
    }

    // ================================================================ tier extras
    static void ornaments(Anchor a) {
        if (TIER >= 2) {
            for (int k = 0; k < 8; k++) {
                double ang = Math.toRadians(22.5 + 45 * k);
                double c = Math.cos(ang), s = Math.sin(ang);
                double r = a.square() ? (a.ringR() + 0.15) / Math.max(Math.abs(c), Math.abs(s)) : a.ringR() + 0.25;
                pearl(8 + r * c, a.ringY(), 8 + r * s, 0.95);
            }
        }
        if (TIER >= 3 && !Double.isNaN(a.frontZ())) {
            double z = a.frontZ(), y = a.frontY();
            disc(Z, 8, y, z, 3.0, 0.35, "trim");
            disc(Z, 8, y, z - 0.2, 2.2, 0.3, "trim_dark");
            add(8, y, z - 0.45, 1.35, 1.35, 0.5, "gem", Z, 45);
            for (int k = 0; k < 4; k++) {
                double ang = Math.toRadians(45 + 90 * k);
                add(8 + 1.75 * Math.cos(ang), y + 1.75 * Math.sin(ang), z - 0.05, 0.55, 0.55, 0.3, "trim", Z, 45);
            }
        }
        if (TIER >= 4) {
            if (a.top() + 2.0 <= 31.2) {
                double hy = a.top() + 1.6;
                ring(8, hy, 8, 4.2, 0.3, 0.5, "trim");
                for (int k = 0; k < 4; k++) {
                    double ang = Math.toRadians(45 + 90 * k);
                    add(8 + 4.2 * Math.cos(ang), hy, 8 + 4.2 * Math.sin(ang), 0.9, 0.9, 0.9, "gem", Y, 45);
                }
                add(8, hy + 0.9, 8 - 4.2, 0.7, 0.7, 0.7, "gem", Z, 45);
            } else {
                for (int k = 0; k < 6; k++) {
                    double ang = Math.toRadians(30 + 60 * k);
                    double r = a.ringR() + (a.square() ? 3.6 : 2.8);
                    double y = a.ringY() + 3.2 + (k % 2) * 1.4;
                    add(8 + r * Math.cos(ang), y, 8 + r * Math.sin(ang), 0.95, 0.95, 0.95, "gem", Y, 45);
                    box(8 + r * Math.cos(ang), y + 1.0, 8 + r * Math.sin(ang), 0.3, 0.3, 0.3, "trim");
                }
            }
        }
    }

    static double ringR(double D) { return 0.53 * D + 0.3; }

    // ================================================================ the hats
    // Head: 1.6..14.4 in every direction. Front is low z. Top of the head is y 14.4.

    // 1. a frayed castaway straw hat with a rope band, a bow, a gull feather, a patch and a little shell
    static Anchor hatCastaway(Random r) {
        disc(Y, 8, 14.3, 8, 24, 0.6, "straw");
        ring(8, 14.95, 8, 11.6, 0.7, 1.0, "straw_dark");
        ring(8, 14.63, 8, 9.6, 0.06, 0.35, "straw_dark");
        ring(8, 14.63, 8, 7.9, 0.06, 0.35, "straw_dark");
        for (int k = 0; k < 32; k++) {
            double a = Math.toRadians(k * 11.25 + r.nextDouble() * 4);
            double R0 = 11.9, L = 0.6 + r.nextDouble() * 1.5;
            segXZ(8 + R0 * Math.cos(a), 8 + R0 * Math.sin(a), 8 + (R0 + L) * Math.cos(a), 8 + (R0 + L) * Math.sin(a),
                    14.6 + r.nextDouble() * 0.5 - 0.25, 0.22, 0.18, k % 2 == 0 ? "straw" : "straw_dark");
        }
        disc(Y, 8, 17.0, 8, 13, 5.0, "straw");
        disc(Y, 8, 19.75, 8, 11.8, 0.5, "straw");
        disc(Y, 8, 20.15, 8, 9.4, 0.4, "straw_dark");
        box(6.0, 20.1, 3.6, 1.0, 0.5, 2.2, "straw_dark");
        box(10.0, 20.1, 3.6, 1.0, 0.5, 2.2, "straw_dark");
        ring(8, 15.4, 8, ringR(13), 1.5, 0.6, "trim");
        // bow on the right
        double bx = 8 + ringR(13) + 0.3;
        add(bx, 15.7, 9.4, 0.6, 1.4, 2.2, "trim", X, 22.5);
        add(bx, 15.7, 6.6, 0.6, 1.4, 2.2, "trim", X, -22.5);
        box(bx + 0.1, 15.5, 8, 0.8, 1.0, 1.0, "trim_dark");
        segXZ(bx, 8.4, bx + 3.2, 10.6, 14.75, 0.9, 0.15, "trim");
        segXZ(bx, 7.6, bx + 3.4, 6.0, 14.75, 0.9, 0.15, "trim");
        // gull feather on the left
        segXY(0.9, 16.4, -2.3, 24.0, 9.6, 1.8, 0.25, "feather");
        segXY(-1.9, 23.4, -2.8, 25.6, 9.6, 1.3, 0.24, "feather_tip");
        segXY(1.2, 15.0, -2.6, 25.0, 9.6, 0.3, 0.4, "straw_dark");
        for (int i = 0; i < 4; i++) segXY(0.2 - i * 0.7, 18.0 + i * 1.6, -0.6 - i * 0.7, 18.6 + i * 1.6, 9.45, 0.15, 0.3, "feather_tip");
        // a blue patch sewn on the crown
        box(5.2, 17.4, 1.45, 2.2, 2.0, 0.2, "patch");
        for (double[] s : new double[][]{{4.2, 16.5}, {6.2, 16.5}, {4.2, 18.3}, {6.2, 18.3}, {5.2, 16.4}, {5.2, 18.4}})
            box(s[0], s[1], 1.32, 0.3, 0.3, 0.1, "straw_dark");
        // a little shell tucked in the band
        scallop(10.6, 14.9, 0.9, 1.5, "shell_small", "shell_small", "shell_coral");
        return new Anchor(15.4, ringR(13), false, 17.6, 1.1, 20.4);
    }

    // 2. a peach shell bonnet with a big scallop crest, little spire shells and a starfish
    static Anchor hatSeashell(Random r) {
        band(12.8, 1.8, 6.75, 0.5, "shell_dark");
        dome(8, 14.2, 8, 14.6, 4.6, "shell_peach");
        scallop(8, 17.4, 6.2, 9.0, "shell_cream", "shell_peach", "shell_coral");
        halfDisc(Z, 8, 17.4, 7.15, 8.7, 0.4, "shell_dark");
        double[][] spires = {{3.0, 15.6, 6.0}, {13.0, 15.4, 9.6}, {5.0, 16.4, 12.6}, {11.2, 16.6, 3.4}, {12.0, 15.8, 12.8}};
        for (int i = 0; i < spires.length; i++) {
            double[] s = spires[i];
            String c = i % 2 == 0 ? "shell_coral" : "shell_small";
            cone(s[0], s[1], s[2], 2.0, 0.3, 2.8, c, 4);
            ring(s[0], s[1] + 0.9, s[2], 0.75, 0.2, 0.25, "shell_dark", 8);
        }
        star(X, 1.0, 13.7, 9.5, 1.6, 0.4, -1, "starfish", "starfish_dot");
        pearl(8, 14.0, 0.9, 1.0);
        return new Anchor(13.7, 7.0, true, 13.7, 0.7, 27.2);
    }

    // 3. a canvas bucket hat with stitching, grommets, a starfish pin and a sand dollar
    static Anchor hatBeachcomber(Random r) {
        disc(Y, 8, 13.75, 8, 21, 0.5, "canvas_sand_dark");
        disc(Y, 8, 14.2, 8, 17.6, 0.5, "canvas_sand");
        ring(8, 14.47, 8, 8.2, 0.06, 0.3, "canvas_sand_dark");
        ring(8, 14.02, 8, 9.9, 0.06, 0.3, "canvas_sand");
        disc(Y, 8, 17.1, 8, 14, 5.0, "canvas_sand");
        disc(Y, 8, 19.85, 8, 13, 0.5, "canvas_sand");
        ring(8, 19.62, 8, 7.35, 0.1, 0.3, "canvas_sand_dark");
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(45 + 90 * k);
            ringV(Z, 8 + 7.45 * Math.cos(a), 18.2, 8 + 7.45 * Math.sin(a), 0.45, 0.25, 0.25, "silver", 8);
        }
        ring(8, 15.2, 8, ringR(14), 1.2, 0.6, "trim");
        star(Z, 8, 17.4, 8 - ringR(14) + 0.1, 2.3, 0.6, -1, "starfish", "starfish_dot");
        disc(X, 8 + 7.35, 17.2, 9.5, 2.6, 0.35, "sand_dollar");
        for (int k = 0; k < 5; k++) {
            double a = Math.toRadians(90 + 72 * k);
            box(8 + 7.55, 17.2 + 0.7 * Math.sin(a), 9.5 + 0.7 * Math.cos(a), 0.1, 0.35, 0.35, "canvas_sand_dark");
        }
        // sunglasses pushed up on top of the crown
        disc(Z, 6.3, 21.0, 3.2, 2.0, 0.3, "black");
        disc(Z, 9.7, 21.0, 3.2, 2.0, 0.3, "black");
        box(8, 21.2, 3.2, 1.6, 0.3, 0.3, "silver");
        box(4.9, 20.3, 4.9, 0.25, 0.3, 3.6, "black");
        box(11.1, 20.3, 4.9, 0.25, 0.3, 3.6, "black");
        box(5.9, 21.5, 3.0, 0.4, 0.4, 0.1, "white");
        box(9.3, 21.5, 3.0, 0.4, 0.4, 0.1, "white");
        return new Anchor(15.2, ringR(14), false, 15.2, 8 - ringR(14) - 0.2, 20.1);
    }

    // 4. a woven kelp wreath with swaying fronds, air bladders, bubbles and a clownfish
    static Anchor hatKelp(Random r) {
        band(13.2, 1.0, 6.8, 0.6, "kelp_dark");
        band(14.2, 1.0, 6.9, 0.6, "kelp");
        for (int side = 0; side < 4; side++) {
            for (int i = 0; i < 9; i++) {
                double t = -6.4 + i * 1.6;
                double off = (i % 2 == 0) ? 0.35 : -0.05;
                String c = i % 2 == 0 ? "kelp_light" : "kelp_dark";
                double y = 14.2 + (i % 2) * 0.4;
                switch (side) {
                    case 0 -> box(8 + t, y, 8 - 6.85 - off, 1.0, 0.8, 0.4, c);
                    case 1 -> box(8 + t, y, 8 + 6.85 + off, 1.0, 0.8, 0.4, c);
                    case 2 -> box(8 - 6.85 - off, y, 8 + t, 0.4, 0.8, 1.0, c);
                    default -> box(8 + 6.85 + off, y, 8 + t, 0.4, 0.8, 1.0, c);
                }
            }
        }
        for (int i = 0; i < 14; i++) {
            double p = (i + 0.3 * r.nextDouble()) / 14.0;
            int side = (int) (p * 4);
            double t = (p * 4 - side) * 13.6 - 6.8;
            double bx, bz, nx, nz;
            switch (side) {
                case 0 -> { bx = 8 + t; bz = 8 - 6.9; nx = 0; nz = -1; }
                case 1 -> { bx = 8 + 6.9; bz = 8 + t; nx = 1; nz = 0; }
                case 2 -> { bx = 8 - t; bz = 8 + 6.9; nx = 0; nz = 1; }
                default -> { bx = 8 - 6.9; bz = 8 - t; nx = -1; nz = 0; }
            }
            double H = 6 + r.nextDouble() * 7;
            if (side == 0) H *= 0.55;
            double lat = (r.nextDouble() - 0.5) * 3;
            List<double[]> pts = bez(v(bx, 14.8, bz), v(bx + nx * 0.9 - nz * lat, 14.8 + H * 0.35, bz + nz * 0.9 + nx * lat),
                    v(bx - nx * 0.5 + nz * lat, 14.8 + H * 0.7, bz - nz * 0.5 - nx * lat), v(bx + nx * 1.2, 14.8 + H, bz + nz * 1.2), 7, 0.95, 0.45);
            chain(pts, "kelp", "kelp_dark", 2);
            for (int j = 2; j < pts.size() - 1; j += 2) {
                double[] q = pts.get(j);
                double dir = (j / 2) % 2 == 0 ? 1 : -1;
                if (nz != 0) segXY(q[0], q[1], q[0] + dir * 2.1, q[1] + 1.0, q[2], 0.75, 0.15, "kelp_light");
                else segZY(q[2], q[1], q[2] + dir * 2.1, q[1] + 1.0, q[0], 0.75, 0.15, "kelp_light");
            }
            double[] top = pts.get(pts.size() - 1);
            if (i % 2 == 0) rbox(top[0], top[1] + 0.6, top[2], 1.1, 1.3, 1.1, "kelp_bulb", 0.2);
        }
        // a clownfish weaving through
        rbox(12.6, 21.6, 1.8, 2.8, 1.6, 1.0, "clown", 0.25);
        box(12.0, 21.6, 1.8, 0.3, 1.5, 1.05, "white");
        box(13.3, 21.6, 1.8, 0.3, 1.3, 1.05, "white");
        segXY(14.0, 21.6, 15.0, 22.3, 1.8, 0.6, 0.3, "clown");
        segXY(14.0, 21.6, 15.0, 20.9, 1.8, 0.6, 0.3, "clown");
        box(11.5, 21.9, 1.25, 0.3, 0.3, 0.1, "eye");
        for (int i = 0; i < 6; i++) box(3.0 + i * 0.4, 18 + i * 1.6, 0.8 + (i % 2) * 0.6, 0.45 + (i % 3) * 0.15, 0.45 + (i % 3) * 0.15, 0.45, "bubble");
        return new Anchor(14.2, 7.25, true, 13.8, 0.75, 27.5);
    }

    // 5. a crab sitting on your head: carapace, eye stalks, big raised claws and legs gripping the sides
    static Anchor hatCrab(Random r) {
        disc(Y, 8, 14.6, 8, 15, 0.8, "crab_dark");
        dome(8, 15.0, 8, 14, 4.2, "crab");
        for (int i = 0; i < 9; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * 5;
            double yy = 15 + 4.2 * Math.sqrt(Math.max(0, 1 - sq(d / 7.2)));
            box(8 + d * Math.cos(a), yy, 8 + d * Math.sin(a), 0.9, 0.18, 0.9, "crab_light");
        }
        for (int i = 0; i < 7; i++) add(2.6 + i * 1.8, 15.0, 0.9 + Math.abs(i - 3) * 0.35, 0.6, 0.6, 0.6, "crab_dark", Y, 45);
        box(8, 15.3, 1.1, 3.0, 0.8, 0.4, "crab_dark");
        box(8, 15.0, 0.9, 1.6, 0.5, 0.3, "crab_light");
        int from = P.size();
        box(6.0, 17.6, 2.8, 0.7, 3.0, 0.7, "crab");
        rbox(6.0, 19.4, 2.8, 1.7, 1.7, 1.7, "eye_white", 0.3);
        box(6.0, 19.5, 1.9, 0.8, 0.9, 0.2, "eye");
        box(5.75, 19.8, 1.78, 0.25, 0.25, 0.1, "white");
        segXY(2.4, 16.0, 0.0, 18.0, 4.5, 1.3, 1.3, "crab");
        segXY(0.0, 18.0, -0.6, 21.0, 4.5, 1.4, 1.4, "crab");
        box(0.0, 18.0, 4.5, 1.5, 1.5, 1.5, "crab_dark");
        add(-0.8, 22.6, 4.5, 2.6, 3.2, 2.2, "crab", Z, 22.5);
        segXY(-1.3, 23.9, -2.6, 26.6, 4.5, 1.0, 1.7, "crab_dark");
        segXY(0.2, 24.0, 0.7, 26.2, 4.5, 0.8, 1.4, "crab_dark");
        box(-2.6, 26.7, 4.5, 0.6, 0.6, 1.0, "crab_light");
        box(0.7, 26.3, 4.5, 0.5, 0.5, 0.9, "crab_light");
        for (int i = 0; i < 4; i++) box(-0.9 + i * 0.35, 22.2 + i * 0.5, 3.35, 0.35, 0.35, 0.1, "crab_light");
        for (double z : new double[]{7.0, 9.6, 12.2}) {
            segXY(2.6, 15.4, 0.9, 16.4, z, 0.7, 0.8, "crab");
            box(0.9, 16.4, z, 0.95, 0.95, 0.95, "crab_dark");
            segXY(0.9, 16.4, 1.0, 12.2, z, 0.7, 0.8, "crab");
            box(1.05, 11.7, z, 0.5, 1.0, 0.6, "crab_dark");
        }
        mirror(from);
        return new Anchor(14.6, 7.6, false, 14.6, 0.2, 26.8);
    }

    // 6. a sea captain's peaked cap: navy band, wide white top, glossy visor, gold chin cord and an anchor badge with laurels
    static Anchor hatCaptain(Random r) {
        disc(Y, 8, 15.6, 8, 13.6, 2.8, "navy");
        ring(8, 15.0, 8, 7.15, 0.5, 0.35, "trim", 16);
        disc(Y, 8, 17.35, 8.4, 15.0, 0.7, "cap_shadow");
        disc(Y, 8, 18.05, 8.6, 16.6, 0.7, "cap_white");
        disc(Y, 8, 18.5, 8.6, 15.2, 0.2, "cap_white");
        ring(8, 18.42, 8.6, 7.2, 0.08, 0.3, "cap_shadow");
        disc(Y, 8, 18.65, 8.6, 1.2, 0.2, "cap_shadow");
        // the visor, tipped down over the eyes
        double oy = 14.5, oz = 1.6;
        addO(8, oy, oz - 1.8, 11.0, 0.45, 3.6, "black", X, -22.5, 8, oy, oz);
        addO(8, oy - 0.02, oz - 2.3, 8.4, 0.45, 4.6, "black", X, -22.5, 8, oy, oz);
        addO(8, oy - 0.04, oz - 2.7, 5.0, 0.45, 5.4, "black", X, -22.5, 8, oy, oz);
        addO(8, oy + 0.24, oz - 2.0, 10.4, 0.08, 3.8, "trim_dark", X, -22.5, 8, oy, oz);
        // gold chin cord and buttons
        box(8, 15.0, 1.05, 6.2, 0.35, 0.25, "gold_braid");
        disc(Z, 4.8, 15.0, 1.4, 0.8, 0.4, "gold");
        disc(Z, 11.2, 15.0, 1.4, 0.8, 0.4, "gold");
        // the badge: a gold anchor in a laurel wreath
        double z = 1.0;
        box(8, 16.1, z, 0.35, 1.9, 0.2, "gold");
        box(8, 16.75, z, 1.3, 0.3, 0.2, "gold");
        ringV(Z, 8, 17.25, z, 0.3, 0.16, 0.2, "gold", 8);
        segXY(8, 15.25, 7.0, 15.8, z, 0.28, 0.2, "gold");
        segXY(8, 15.25, 9.0, 15.8, z, 0.28, 0.2, "gold");
        for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(200 + i * 28);
            double lx = 8 + 1.9 * Math.cos(a), ly = 16.4 + 1.9 * Math.sin(a);
            add(lx, ly, z + 0.05, 0.6, 0.35, 0.15, "gold_light", Z, deg(a) + 90);
            add(16 - lx, ly, z + 0.05, 0.6, 0.35, 0.15, "gold_light", Z, -(deg(a) + 90));
        }
        if (TIER >= 3) add(8, 16.1, z - 0.2, 0.7, 0.7, 0.25, "gem", Z, 45);
        return new Anchor(14.5, 7.3, false, Double.NaN, Double.NaN, 18.8);
    }

    // 7. a coral crown: branching pink/orange/purple coral, brain coral, anemones
    static Anchor hatCoral(Random r) {
        band(12.8, 2.2, 6.8, 0.7, "coral_pink");
        band(14.9, 0.3, 6.9, 0.9, "brain_coral");
        for (int cx = 0; cx < 2; cx++) for (int cz = 0; cz < 2; cz++)
            rbox(8 + (cx * 2 - 1) * 6.8, 15.4, 8 + (cz * 2 - 1) * 6.8, 2.2, 1.6, 2.2, "brain_coral", 0.35);
        String[] cols = {"coral_pink", "coral_orange", "coral_purple"};
        double[][] bases = {{8, 1.2}, {4.4, 1.2}, {11.6, 1.2}, {1.2, 5.0}, {14.8, 5.0}, {1.2, 10.8}, {14.8, 10.8}, {5.4, 14.8}, {10.6, 14.8}};
        for (int i = 0; i < bases.length; i++) {
            double bx = bases[i][0], bz = bases[i][1];
            double ox = (bx - 8) / 7.0 * 0.35, oz = (bz - 8) / 7.0 * 0.35;
            double len = (i == 0 ? 6.5 : 4.2 + r.nextDouble() * 2.5);
            branch(r, bx, 15.0, bz, ox, 1, oz, len, 1.3, 2, cols[i % 3]);
        }
        for (double[] p : new double[][]{{3.4, 1.2}, {12.6, 1.2}}) {
            for (int k = 0; k < 6; k++) {
                double a = Math.toRadians(k * 60);
                segXY(p[0], 15.1, p[0] + 0.9 * Math.cos(a), 17.0, p[1] + 0.4 * Math.sin(a), 0.3, 0.3, "anemone");
                box(p[0] + 0.9 * Math.cos(a), 17.1, p[1] + 0.4 * Math.sin(a), 0.4, 0.4, 0.4, "coral_tip");
            }
        }
        return new Anchor(13.9, 7.15, true, 13.9, 0.75, 27.5);
    }

    static void branch(Random r, double x, double y, double z, double dx, double dy, double dz, double len, double size, int depth, String cell) {
        double n = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= n; dy /= n; dz /= n;
        double ex = x + dx * len, ey = Math.min(29.5, y + dy * len), ez = z + dz * len;
        List<double[]> pts = bez(v(x, y, z), v(x + dx * len * 0.3 + (r.nextDouble() - 0.5), y + dy * len * 0.35, z + dz * len * 0.3 + (r.nextDouble() - 0.5)),
                v(ex - dx * len * 0.3, ey - dy * len * 0.3, ez - dz * len * 0.3), v(ex, ey, ez), 3, size, size * 0.72);
        chain(pts, cell, null, 1);
        if (depth == 0) {
            rbox(ex, ey + 0.2, ez, size * 0.8, size * 0.8, size * 0.8, "coral_tip", size * 0.15);
            return;
        }
        for (int k = 0; k < 2; k++) {
            double s = k == 0 ? 1 : -1;
            double nx = dx + s * (0.5 + r.nextDouble() * 0.4) * (Math.abs(dz) > Math.abs(dx) ? 1 : 0.4);
            double nz = dz + s * (0.5 + r.nextDouble() * 0.4) * (Math.abs(dx) >= Math.abs(dz) ? 1 : 0.4);
            branch(r, ex, ey, ez, nx, dy + 0.3, nz, len * 0.62, size * 0.72, depth - 1, cell);
        }
    }

    // 8. a pufferfish all puffed up: spines everywhere, big eyes, little "o" mouth, fins and a tail
    static Anchor hatPuffer(Random r) {
        ellip(8, 19.6, 8, 13, 11.5, "puffer");
        ellip(8, 18.0, 7.5, 11.8, 7.2, "puffer_belly");
        double[][] rings = {{16.4, 5.6}, {19.6, 6.6}, {22.8, 5.8}};
        for (int i = 0; i < rings.length; i++) {
            for (int k = 0; k < 8; k++) {
                double a = Math.toRadians(45 * k + (i % 2) * 22.5);
                if (i == 1 && Math.abs(Math.sin(a) + 1) < 0.2) continue;
                double R = rings[i][1];
                segXZ(8 + (R - 0.3) * Math.cos(a), 8 + (R - 0.3) * Math.sin(a), 8 + (R + 1.5) * Math.cos(a), 8 + (R + 1.5) * Math.sin(a),
                        rings[i][0], 0.35, 0.35, "puffer_spine");
            }
        }
        for (int k = -1; k <= 1; k++) {
            add(8 + k * 2.6, 25.8, 8, 0.35, 1.6, 0.35, "puffer_spine", Z, -k * 22.5);
            add(8, 25.8, 8 + k * 2.6, 0.35, 1.6, 0.35, "puffer_spine", X, k * 22.5);
        }
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(45 + 90 * k);
            add(8 + 4.2 * Math.cos(a), 24.6, 8 + 4.2 * Math.sin(a), 0.35, 1.5, 0.35, "puffer_spine", Y, 0);
        }
        int from = P.size();
        rbox(5.3, 20.6, 1.9, 2.6, 2.6, 1.0, "eye_white", 0.35);
        box(5.4, 20.5, 1.35, 1.3, 1.5, 0.2, "eye");
        box(5.0, 21.0, 1.22, 0.4, 0.4, 0.1, "white");
        halfDisc(X, 1.6, 17.6, 10.0, 1.9, 0.3, "puffer_lips");
        mirror(from);
        ringV(Z, 8, 16.9, 1.8, 0.75, 0.45, 0.6, "puffer_lips", 8);
        box(8, 16.9, 2.0, 0.9, 0.9, 0.3, "eye");
        segZY(14.2, 19.8, 16.8, 22.4, 8, 1.3, 0.35, "puffer");
        segZY(14.2, 19.4, 16.8, 16.8, 8, 1.3, 0.35, "puffer");
        box(8, 19.6, 16.4, 0.3, 4.6, 1.2, "puffer_lips");
        halfDisc(Z, 8, 25.0, 12.0, 1.6, 0.3, "puffer_lips");
        return new Anchor(14.8, 5.4, false, 15.2, 2.0, 25.6);
    }

    // 9. a sea turtle shell helm: domed scutes, a rim of marginal plates, the turtle peeking out the front
    static Anchor hatTurtle(Random r) {
        disc(Y, 8, 14.6, 8, 17, 0.8, "turtle_rim");
        for (int k = 0; k < 16; k++) {
            double a = Math.toRadians(22.5 * k);
            add(8 + 8.3 * Math.cos(a), 14.6, 8 + 8.3 * Math.sin(a), 1.4, 0.95, 2.0, k % 2 == 0 ? "turtle_scute" : "turtle_rim", Y, -22.5 * k);
        }
        dome(8, 15.0, 8, 15.2, 5.4, "turtle_shell");
        for (double z : new double[]{4.6, 8.0, 11.4}) {
            double yy = 15 + 5.4 * Math.sqrt(Math.max(0, 1 - sq((z - 8) / 7.8)));
            rbox(8, yy - 0.05, z, 3.4, 0.6, 3.0, "turtle_rim", 0.15);
            rbox(8, yy + 0.15, z, 2.8, 0.6, 2.5, "turtle_scute", 0.15);
        }
        for (double z : new double[]{5.4, 10.6}) {
            for (int s = -1; s <= 1; s += 2) {
                double x = 8 + s * 4.4;
                double yy = 15 + 5.4 * Math.sqrt(Math.max(0, 1 - (sq((x - 8) / 7.8) + sq((z - 8) / 7.8))));
                rbox(x, yy - 0.2, z, 2.6, 0.6, 2.8, "turtle_scute", 0.15);
            }
        }
        box(8, 15.3, 1.2, 2.6, 2.2, 2.4, "turtle_skin");
        rbox(8, 15.7, -0.4, 3.4, 2.8, 3.4, "turtle_skin", 0.45);
        box(6.25, 16.3, -1.0, 0.4, 0.8, 0.8, "eye");
        box(9.75, 16.3, -1.0, 0.4, 0.8, 0.8, "eye");
        box(8, 15.0, -2.1, 1.6, 0.6, 0.3, "turtle_rim");
        int from = P.size();
        segXZ(1.6, 4.2, -3.2, 1.0, 14.6, 2.2, 0.5, "turtle_skin");
        segXZ(-3.0, 1.2, -4.4, 0.4, 14.6, 1.2, 0.45, "turtle_skin");
        segXZ(1.6, 13.0, -0.8, 15.2, 14.6, 1.6, 0.45, "turtle_skin");
        mirror(from);
        segZY(16.0, 14.6, 17.6, 14.2, 8, 0.8, 0.8, "turtle_skin");
        for (int i = 0; i < 5; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 2 + r.nextDouble() * 3.5;
            double yy = 15 + 5.4 * Math.sqrt(Math.max(0, 1 - sq(d / 7.8)));
            rbox(8 + d * Math.cos(a), yy, 8 + d * Math.sin(a), 0.9, 0.7, 0.9, "barnacle", 0.15);
        }
        return new Anchor(14.6, 8.9, false, 18.6, 2.0, 20.6);
    }

    // 10. a yellow sou'wester with a long back flap, chin straps, rain drips - and its own little storm cloud
    static Anchor hatSquall(Random r) {
        disc(Y, 8, 14.25, 8.6, 18.5, 0.5, "slicker_dark");
        disc(Y, 8, 13.75, 10.8, 15.5, 0.5, "slicker_dark");
        disc(Y, 8, 13.3, 12.4, 11.5, 0.45, "slicker_dark");
        dome(8, 14.5, 8, 13.2, 6.2, "slicker");
        ring(8, 15.4, 8, ringR(13.2), 1.0, 0.5, "trim");
        disc(Y, 8, 20.75, 8, 1.2, 0.3, "slicker_dark");
        int from = P.size();
        box(1.25, 11.6, 7.0, 0.3, 5.0, 0.9, "leather");
        box(1.15, 9.6, 7.0, 0.3, 1.0, 1.2, "silver");
        mirror(from);
        for (int k = 0; k < 10; k++) {
            double a = Math.toRadians(18 + 36 * k + r.nextDouble() * 10);
            double R = 8.9;
            double x = 8 + R * Math.cos(a), z = 8.6 + R * Math.sin(a);
            box(x, 13.2 - r.nextDouble() * 1.4, z, 0.3, 0.7, 0.3, "rain");
        }
        sphereish(5.6, 25.8, 8, 4.6, "cloud");
        sphereish(8.6, 26.9, 7.6, 5.2, "cloud");
        sphereish(11.2, 25.7, 8.4, 4.2, "cloud");
        sphereish(8.2, 25.2, 9.8, 4.0, "cloud_dark");
        box(8.4, 24.0, 8, 8.4, 0.8, 4.4, "cloud_dark");
        for (int i = 0; i < 9; i++) box(5 + r.nextDouble() * 7, 21.4 + r.nextDouble() * 2.2, 6.4 + r.nextDouble() * 3.4, 0.25, 0.8, 0.25, "rain");
        segXY(10.2, 23.6, 11.1, 22.2, 6.0, 0.5, 0.35, "bolt");
        segXY(11.1, 22.2, 10.1, 21.9, 6.0, 0.45, 0.35, "bolt");
        segXY(10.1, 21.9, 11.2, 20.4, 6.0, 0.45, 0.35, "bolt");
        return new Anchor(15.4, ringR(13.2), false, 15.6, 8 - ringR(13.2) - 0.2, 29.4);
    }

    static void sphereish(double cx, double cy, double cz, double D, String cell) {
        ellip(cx, cy, cz, D, D * 0.85, cell);
    }

    // 11. a moon jellyfish bell: four glowing rings, a lobed rim, tentacles and frilly oral arms
    static Anchor hatJelly(Random r) {
        dome(8, 14.2, 8, 15.6, 7.2, "jelly");
        ring(8, 14.3, 8, 7.9, 0.6, 0.6, "jelly_dark");
        for (int k = 0; k < 16; k++) {
            double a = Math.toRadians(11.25 + 22.5 * k);
            add(8 + 8.2 * Math.cos(a), 14.1, 8 + 8.2 * Math.sin(a), 1.2, 0.6, 1.2, k % 2 == 0 ? "jelly" : "jelly_dark", Y, -22.5 * k);
        }
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(45 + 90 * k);
            ring(8 + 2.4 * Math.cos(a), 20.75, 8 + 2.4 * Math.sin(a), 1.1, 0.3, 0.45, "jelly_pink", 8);
        }
        for (int i = 0; i < 12; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 1 + r.nextDouble() * 5.5;
            double yy = 14.2 + 7.2 * Math.sqrt(Math.max(0, 1 - sq(d / 8.0)));
            box(8 + d * Math.cos(a), yy, 8 + d * Math.sin(a), 0.3, 0.3, 0.3, "jelly_glow");
        }
        for (int k = 0; k < 20; k++) {
            double a = 2 * Math.PI * k / 20;
            double ca = Math.cos(a), sa = Math.sin(a);
            boolean front = sa < -0.5;
            double L = front ? 2.5 : 7 + r.nextDouble() * 5;
            double R0 = 7.9, R1 = 9.4;
            List<double[]> pts = new ArrayList<>();
            for (int j = 0; j <= 6; j++) {
                double f = j / 6.0;
                double rr = R0 + (R1 - R0) * Math.min(1, f * 3);
                double sway = Math.sin(f * 5 + k) * 0.9 * f;
                pts.add(v(8 + rr * ca - sa * sway, 14.0 - L * f, 8 + rr * sa + ca * sway));
            }
            poly(pts, 0.3, "jelly", "jelly_dark");
        }
        for (double[] p : new double[][]{{1.8, 14.6}, {14.2, 14.6}, {4.0, 15.6}, {12.0, 15.6}}) {
            List<double[]> pts = new ArrayList<>();
            for (int j = 0; j <= 8; j++) {
                double f = j / 8.0;
                pts.add(new double[]{p[0] + Math.sin(f * 6 + p[0]) * 0.8, 14.0 - f * 10, p[1] + f * 1.2, 1.1 - f * 0.5});
            }
            chain(pts, "jelly_pink", "jelly", 3);
        }
        return new Anchor(14.4, 8.4, false, 15.6, 8 - 7.7, 21.5);
    }

    // 12. a giant clam opening on your head: ribbed valves, blue mantle, a huge pearl and a pearl string
    static Anchor hatClam(Random r) {
        disc(Y, 8, 14.4, 8, 16, 0.8, "clam_dark");
        disc(Y, 8, 15.2, 8, 17, 0.8, "clam");
        disc(Y, 8, 15.9, 8, 17.4, 0.6, "clam");
        for (int k = 0; k < 16; k++) {
            double a = Math.toRadians(22.5 * k);
            add(8 + 8.55 * Math.cos(a), 15.3, 8 + 8.55 * Math.sin(a), 0.5, 1.8, 0.6, "clam_dark", Y, -22.5 * k);
        }
        disc(Y, 8, 16.25, 8, 15.4, 0.12, "nacre");
        ring(8, 16.35, 8, 8.2, 0.5, 0.8, "mantle");
        for (int k = 0; k < 16; k++) {
            double a = Math.toRadians(11.25 + 22.5 * k);
            box(8 + 8.3 * Math.cos(a), 16.55 + (k % 2) * 0.2, 8 + 8.3 * Math.sin(a), 0.7, 0.5, 0.7, "mantle");
        }
        // the top valve, open at the back
        halfDisc(Z, 8, 16.2, 14.2, 8.6, 0.8, "clam");
        halfDisc(Z, 8, 16.2, 14.9, 8.5, 0.6, "clam_dark");
        for (int k = 1; k <= 7; k++) {
            double a = Math.toRadians(22.5 * k);
            segXY(8, 16.2, 8 + 8.7 * Math.cos(a), 16.2 + 8.7 * Math.sin(a), 13.7, 1.0, 0.5, "clam_dark");
        }
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(11.25 + 22.5 * k);
            box(8 + 8.5 * Math.cos(a), 16.2 + 8.5 * Math.sin(a), 14.2, 1.1, 1.1, 0.9, "clam");
        }
        halfDisc(Z, 8, 16.2, 13.6, 7.4, 0.12, "nacre");
        ellip(8, 19.4, 8.4, 6.2, 6.2, "pearl");
        box(6.6, 21.0, 5.6, 0.8, 0.8, 0.3, "white");
        box(7.3, 21.5, 5.75, 0.4, 0.4, 0.2, "white");
        // a string of little pearls across the forehead
        for (int i = 0; i <= 12; i++) {
            double t = i / 12.0;
            double x = 2.2 + 11.6 * t, y = 14.6 - 1.6 * Math.sin(Math.PI * t);
            add(x, y, 0.95, 0.75, 0.75, 0.75, "pearl", Z, 45);
        }
        return new Anchor(15.2, 8.9, false, 15.9, 8 - 8.9, 24.8);
    }

    // 13. a curling wave crest breaking over your head, foam spray and side swirls
    static Anchor hatRiptide(Random r) {
        disc(Y, 8, 14.9, 8, 15, 1.4, "water_dark");
        ring(8, 15.55, 8, 7.6, 0.3, 0.8, "foam");
        double[][] prof = {{15.0, 15.2}, {14.2, 18.5}, {13.0, 21.6}, {11.2, 24.2}, {8.6, 25.8}, {5.8, 25.9}, {3.6, 24.6}, {2.6, 22.6}, {3.6, 21.0}, {5.4, 20.8}};
        // the wave peels from low on the left to a tall curl on the right
        double[] ks = {0.55, 0.72, 0.86, 0.97, 1.05, 0.92};
        for (int si = 0; si < ks.length; si++) {
            double k = ks[si], x = 1.75 + si * 2.5;
            for (int i = 0; i + 1 < prof.length; i++) {
                double th = (2.3 - i * 0.14) * (0.6 + 0.4 * k);
                String c = i < 3 ? "water_dark" : i < 6 ? "water" : i < 8 ? "water_light" : "foam";
                segZY(15 - (15 - prof[i][0]) * k, 15.2 + (prof[i][1] - 15.2) * k, 15 - (15 - prof[i + 1][0]) * k, 15.2 + (prof[i + 1][1] - 15.2) * k,
                        x, th, 2.55, c);
            }
            for (int j = 0; j < 3; j++) {
                double zz = 15 - (15 - prof[6 + j][0]) * k, yy = 15.2 + (prof[6 + j][1] - 15.2) * k;
                box(x + (r.nextDouble() - 0.5) * 2, yy + 0.4, zz - 0.3, 0.7, 0.7, 0.7, "foam");
            }
        }
        box(8, 16.6, 14.0, 14.4, 3.0, 2.2, "water_dark");
        for (int i = 0; i < 22; i++) {
            double x = 5 + r.nextDouble() * 10;
            double k = 0.6 + (x - 1) / 14 * 0.45;
            double z = 15 - (15 - (2 + r.nextDouble() * 4)) * k, y = 15.2 + (r.nextDouble() * 4 + 21.5 - 15.2) * k + 1;
            double s = 0.3 + r.nextDouble() * 0.5;
            box(x, Math.min(29.5, y), z, s, s, s, i % 3 == 0 ? "water_light" : "foam");
        }
        double[][] swirls = {{0.3, 0.55}, {15.7, 0.92}};
        for (double[] sw : swirls) {
            List<double[]> pts = new ArrayList<>();
            for (int j = 0; j <= 14; j++) {
                double a = j / 14.0 * 2.4 * Math.PI;
                double rr = (0.3 + j * 0.22) * sw[1];
                pts.add(new double[]{sw[0], 15.2 + 6.0 * sw[1] + rr * Math.sin(a), 15 - 6.4 * sw[1] + rr * Math.cos(a), 0.7});
            }
            chain(pts, "foam", "water_light", 3);
        }
        return new Anchor(14.9, 8.0, false, 15.0, 0.2, 26.6);
    }

    // 14. a shark chomping your head: snout and rows of teeth over your forehead, gills, eyes, pectoral fins,
    // a tall dorsal fin and its body tapering back to a big tail fin
    static Anchor hatShark(Random r) {
        rbox(8, 16.6, 6.0, 14.4, 4.8, 11.8, "shark", 0.8);
        rbox(8, 19.4, 7.4, 11.6, 1.2, 10.0, "shark", 0.4);
        box(8, 20.05, 9.6, 6.0, 0.12, 12.0, "shark_dark");
        rbox(8, 16.9, 13.6, 11.8, 4.4, 4.4, "shark", 0.6);
        rbox(8, 17.2, 17.4, 8.4, 3.6, 3.8, "shark", 0.5);
        rbox(8, 17.5, 20.7, 5.0, 2.6, 3.4, "shark", 0.4);
        rbox(8, 17.7, 23.4, 2.6, 1.9, 2.6, "shark", 0.3);
        box(8, 19.0, 15.0, 4.6, 0.12, 6.0, "shark_dark");
        segZY(24.0, 17.8, 27.0, 23.2, 8, 1.5, 0.7, "shark");
        segZY(26.6, 22.6, 27.6, 24.4, 8, 0.9, 0.6, "shark_dark");
        segZY(24.0, 17.4, 26.2, 14.0, 8, 1.2, 0.7, "shark");
        segZY(19.0, 18.8, 20.8, 20.6, 8, 0.9, 0.5, "shark");
        segXY(5.6, 16.0, 3.4, 15.0, 20.2, 0.3, 1.6, "shark");
        segXY(10.4, 16.0, 12.6, 15.0, 20.2, 0.3, 1.6, "shark");
        box(8, 15.0, 17.0, 6.0, 0.4, 6.0, "shark_white");
        rbox(8, 16.8, -1.4, 10.6, 4.0, 3.4, "shark", 0.6);
        rbox(8, 16.6, -3.8, 7.4, 3.0, 2.4, "shark", 0.6);
        rbox(8, 16.4, -5.4, 4.2, 2.0, 1.4, "shark", 0.4);
        box(8, 14.4, -1.8, 9.4, 0.4, 6.4, "shark_white");
        box(8, 14.0, 0.5, 13.8, 0.4, 0.6, "gum");
        for (int i = 0; i < 12; i++) add(2.4 + i * 1.02, 13.5, 0.5, 0.75, 0.75, 0.3, "fang", Z, 45);
        int from = P.size();
        box(1.1, 14.0, 4.0, 0.6, 0.4, 7.0, "gum");
        for (int i = 0; i < 6; i++) add(1.1, 13.5, 1.4 + i * 1.05, 0.3, 0.75, 0.75, "fang", X, 45);
        rbox(0.75, 17.0, 3.2, 0.6, 1.5, 1.5, "eye", 0.2);
        box(0.42, 17.4, 2.8, 0.1, 0.4, 0.4, "white");
        for (double z : new double[]{6.0, 6.9, 7.8}) box(0.75, 16.4, z, 0.2, 2.4, 0.25, "shark_dark");
        segXY(1.0, 15.2, -2.6, 13.4, 9.0, 0.45, 3.0, "shark");
        box(7.2, 18.3, -4.7, 0.5, 0.2, 0.5, "shark_dark");
        mirror(from);
        for (int i = 0; i < 9; i++) {
            double y = 19.6 + i * 0.9;
            double z0 = 6.2 + i * 0.75, z1 = 12.6 - i * 0.12;
            box(8, y, (z0 + z1) / 2, 1.1 - i * 0.06, 0.9, Math.max(0.6, z1 - z0), "shark");
        }
        if (TIER >= 3) {
            for (int s = -1; s <= 1; s += 2) add(8 + s * 7.27, 17.0, 3.2, 0.3, 0.9, 0.9, "gem", X, 45);
        }
        return new Anchor(14.9, 7.5, false, Double.NaN, Double.NaN, 27.0);
    }

    // 15. a lighthouse on a rocky island: red and white tower, gallery, glowing lamp, beams, waves and a gull
    static Anchor hatLighthouse(Random r) {
        disc(Y, 8, 14.8, 8, 15.5, 1.4, "rock_dark");
        for (int i = 0; i < 14; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 3 + r.nextDouble() * 4;
            double s = 1.4 + r.nextDouble() * 1.6;
            rbox(8 + d * Math.cos(a), 15.5 + s * 0.3, 8 + d * Math.sin(a), s, s * 0.8, s, i % 2 == 0 ? "rock" : "rock_dark", 0.25);
        }
        ring(8, 14.6, 8, 8.6, 0.8, 1.2, "water");
        for (int k = 0; k < 12; k++) {
            double a = Math.toRadians(30 * k + 7);
            box(8 + 8.6 * Math.cos(a), 15.1, 8 + 8.6 * Math.sin(a), 1.0, 0.35, 0.6, "foam");
        }
        for (int i = 0; i < 6; i++) disc(Y, 8, 16.2 + i * 1.8 + 0.9, 8, 6.0 - i * 0.32, 1.8, i % 2 == 0 ? "lh_red" : "lh_white");
        box(8, 17.0, 8 - 2.95, 1.1, 1.6, 0.25, "iron");
        box(8, 20.6, 8 - 2.75, 0.7, 1.0, 0.25, "glass");
        box(8, 24.2, 8 - 2.55, 0.7, 1.0, 0.25, "glass");
        disc(Y, 8, 27.2, 8, 6.4, 0.4, "iron");
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(45 * k);
            box(8 + 2.9 * Math.cos(a), 27.7, 8 + 2.9 * Math.sin(a), 0.2, 0.6, 0.2, "iron");
        }
        ring(8, 28.0, 8, 2.95, 0.12, 0.12, "iron", 8);
        box(8, 28.4, 8, 2.6, 1.6, 2.6, "lamp");
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(45 + 90 * k);
            box(8 + 1.5 * Math.cos(a), 28.4, 8 + 1.5 * Math.sin(a), 0.3, 1.8, 0.3, "iron");
        }
        cone(8, 29.3, 8, 3.8, 0.6, 1.8, "lh_red", 3);
        box(8, 31.35, 8, 0.5, 0.5, 0.5, "gold");
        // one sweeping beam out to the front-left, widening like a cone of light, with a soft halo at the lamp
        {
            double ux = -0.92, uz = -0.38, len = 2.3;
            for (int i = 0; i < 5; i++) {
                double r0 = 1.5 + i * len, x0 = 8 + ux * r0, z0 = 8 + uz * r0;
                double w = 0.9 + i * 0.6, h = 0.7 + i * 0.32;
                segXZ(x0, z0, x0 + ux * len, z0 + uz * len, 28.4, w, h, i < 2 ? "lamp" : "beam");
            }
            box(8, 28.4, 8, 3.0, 0.3, 3.0, "beam");
        }
        rbox(12.2, 17.1, 5.0, 1.4, 0.9, 0.8, "white", 0.2);
        box(12.2, 17.3, 5.0, 1.0, 0.3, 1.6, "gull_grey");
        box(11.3, 17.4, 5.0, 0.5, 0.25, 0.3, "beak");
        return new Anchor(15.0, 8.4, false, 14.9, -0.35, 31.6);
    }

    // 16. a brass diving helmet: portholes with grilles, bolts, rivets, patina, air valve and hose, corselet
    static Anchor hatDiver(Random r) {
        disc(Y, 8, 7.8, 8, 17.8, 14.0, "brass");
        dome(8, 14.8, 8, 17.8, 6.2, "brass");
        disc(Y, 8, 0.4, 8, 21.5, 1.4, "copper");
        for (int k = 0; k < 12; k++) {
            double a = Math.toRadians(15 + 30 * k);
            box(8 + 10.1 * Math.cos(a), 1.2, 8 + 10.1 * Math.sin(a), 0.6, 0.5, 0.6, "silver");
        }
        ring(8, 1.4, 8, 9.15, 0.8, 0.8, "brass_dark");
        disc(Z, 8, 8.4, -1.0, 9.0, 0.4, "glass_dark");
        ringV(Z, 8, 8.4, -1.2, 4.7, 1.0, 0.9, "brass_dark", 16);
        box(6.6, 8.4, -1.4, 0.35, 8.4, 0.3, "brass_dark");
        box(9.4, 8.4, -1.4, 0.35, 8.4, 0.3, "brass_dark");
        box(8, 8.4, -1.45, 8.4, 0.35, 0.3, "brass_dark");
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(22.5 + 45 * k);
            box(8 + 4.7 * Math.cos(a), 8.4 + 4.7 * Math.sin(a), -1.75, 0.45, 0.45, 0.3, "silver");
        }
        box(6.2, 10.4, -1.25, 0.6, 0.9, 0.1, "white");
        int from = P.size();
        disc(X, -0.95, 9.0, 8, 6.0, 0.4, "glass_dark");
        ringV(X, -1.15, 9.0, 8, 3.2, 0.8, 0.8, "brass_dark", 16);
        box(-1.35, 9.0, 8, 0.3, 5.4, 0.3, "brass_dark");
        for (int k = 0; k < 6; k++) {
            double yy = 2.6 + k * 2.2;
            box(-0.95, yy, 8 - 8.2, 0.4, 0.4, 0.4, "silver");
        }
        mirror(from);
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(45 + 90 * k);
            for (int j = 0; j < 7; j++) box(8 + 9.3 * Math.cos(a), 2.6 + j * 1.8, 8 + 9.3 * Math.sin(a), 0.4, 0.4, 0.4, "silver");
        }
        for (int i = 0; i < 10; i++) {
            int k = r.nextInt(16);
            double a = Math.toRadians(22.5 * k);
            if (Math.sin(a) < -0.7 && i % 2 == 0) continue;
            double yy = 2.5 + r.nextDouble() * 11;
            add(8 + 8.95 * Math.cos(a), yy, 8 + 8.95 * Math.sin(a), 0.12, 1.0 + r.nextDouble(), 1.4 + r.nextDouble(), "patina", Y, -22.5 * k);
        }
        box(8, 2.8, -1.05, 3.4, 1.0, 0.3, "brass_dark");
        disc(Y, 8, 21.3, 8, 3.0, 0.8, "brass_dark");
        disc(Y, 8, 22.0, 8, 1.4, 0.8, "copper");
        ring(8, 22.7, 8, 1.6, 0.25, 0.3, "iron", 8);
        box(8, 22.7, 8, 3.2, 0.2, 0.25, "iron");
        box(8, 22.7, 8, 0.25, 0.2, 3.2, "iron");
        disc(Z, 8, 13.0, 17.2, 2.6, 1.6, "brass_dark");
        chain(bez(v(8, 13.0, 18.2), v(8, 12.0, 22.0), v(9, 4.0, 21.0), v(9.6, 0.5, 19.5), 12, 1.4, 1.2), "rubber", null, 1);
        return new Anchor(15.0, 9.3, false, 0.4, 8 - 10.95, 22.9);
    }

    // 17. two seahorses with curled tails and coronets guarding a pearl on a shell, on a teal crown
    static Anchor hatSeahorse(Random r) {
        band(12.8, 2.4, 6.8, 0.6, "teal_band");
        band(15.2, 0.3, 6.85, 0.7, "trim");
        int from = P.size();
        double x = 2.6;
        List<double[]> pts = new ArrayList<>();
        for (int j = 0; j <= 10; j++) {
            double a = Math.toRadians(-90 + j * 40);
            double rr = 0.35 + j * 0.11;
            pts.add(new double[]{x, 16.3 + rr * Math.sin(a), 7.5 + rr * Math.cos(a), 0.55 + j * 0.04});
        }
        double[][] body = {{8.9, 16.4, 0.9}, {9.8, 17.6, 1.2}, {10.0, 19.2, 2.0}, {9.4, 20.8, 2.8}, {8.8, 22.3, 2.4}, {8.4, 23.5, 1.8},
                {7.8, 24.6, 2.0}, {6.6, 24.7, 1.2}, {5.0, 24.3, 0.8}, {4.0, 24.1, 0.8}};
        for (double[] b : body) pts.add(new double[]{x, b[1], b[0], b[2]});
        chain(pts, "seahorse", "seahorse_dark", 2);
        box(x, 20.4, 8.3, 1.6, 1.8, 1.4, "seahorse_dark");
        box(x, 21.6, 7.9, 1.4, 1.4, 1.2, "seahorse");
        box(x, 21.0, 10.6, 0.25, 2.4, 1.4, "seahorse_fin");
        for (int i = 0; i < 3; i++) box(x, 25.8 + (i == 1 ? 0.3 : 0), 7.4 + i * 0.6, 0.5, 0.8, 0.4, "seahorse_dark");
        box(x - 1.0, 24.9, 7.2, 0.3, 0.6, 0.6, "eye");
        box(x - 1.12, 25.05, 7.05, 0.1, 0.25, 0.25, "white");
        box(x, 24.1, 3.6, 0.6, 0.6, 0.3, "seahorse_dark");
        mirror(from);
        scallop(8, 15.4, 0.8, 3.0, "shell_cream", "shell_peach", "shell_coral");
        sphereish(8, 16.7, 0.2, 2.2, "pearl");
        star(Z, 8, 13.9, 15.25, 1.2, 0.3, 1, "starfish", null);
        return new Anchor(13.9, 7.25, true, 13.9, 0.7, 26.4);
    }

    // 18. a sunken pirate tricorn: felt, gold braid, skull and crossbones, coins, a red plume, barnacles and seaweed
    static Anchor hatPirate(Random r) {
        disc(Y, 8, 14.4, 8, 19.2, 0.5, "felt");
        dome(8, 14.6, 8, 12.4, 4.8, "felt");
        ring(8, 15.2, 8, ringR(12.4), 1.1, 0.6, "trim");
        double[] corners = {270, 45, 135};
        for (int k = 0; k < 16; k++) {
            double a = 22.5 * k;
            double dmin = 999;
            for (double c : corners) dmin = Math.min(dmin, Math.abs(((a - c) % 360 + 540) % 360 - 180));
            double h = 1.8 + 5.4 * Math.pow(Math.max(0, 1 - dmin / 60.0), 2);
            double ar = Math.toRadians(a);
            double R = 9.3, L = 2 * R * Math.tan(Math.PI / 16) + 0.35;
            double px = 8 + R * Math.cos(ar), pz = 8 + R * Math.sin(ar);
            double tx = -Math.sin(ar), tz = Math.cos(ar);
            segXZ(px - tx * L / 2, pz - tz * L / 2, px + tx * L / 2, pz + tz * L / 2, 14.6 + h / 2, 0.7, h, "felt");
            segXZ(px - tx * L / 2, pz - tz * L / 2, px + tx * L / 2, pz + tz * L / 2, 14.6 + h + 0.15, 0.85, 0.3, "trim");
        }
        for (double c : corners) {
            double ar = Math.toRadians(c);
            box(8 + 9.3 * Math.cos(ar), 22.2, 8 + 9.3 * Math.sin(ar), 0.6, 0.8, 0.6, "felt");
            add(8 + 9.3 * Math.cos(ar), 22.85, 8 + 9.3 * Math.sin(ar), 0.7, 0.7, 0.7, "trim", Y, 45);
        }
        double z = -1.75;
        rbox(8, 18.0, z, 2.3, 2.1, 0.5, "bone", 0.25);
        box(8, 16.7, z, 1.4, 0.7, 0.45, "bone");
        String eyes = TIER >= 3 ? "gem" : "felt";
        box(7.45, 18.1, z - 0.3, 0.6, 0.6, 0.15, eyes);
        box(8.55, 18.1, z - 0.3, 0.6, 0.6, 0.15, eyes);
        box(8, 17.3, z - 0.27, 0.3, 0.35, 0.1, "felt");
        for (int i = 0; i < 3; i++) box(7.55 + i * 0.45, 16.6, z - 0.25, 0.12, 0.4, 0.1, "felt");
        segXY(5.6, 15.4, 10.4, 20.6, z + 0.15, 0.45, 0.3, "bone");
        segXY(10.4, 15.4, 5.6, 20.6, z + 0.15, 0.45, 0.3, "bone");
        for (double[] p : new double[][]{{5.6, 15.4}, {10.4, 15.4}, {5.6, 20.6}, {10.4, 20.6}}) box(p[0], p[1], z + 0.15, 0.7, 0.7, 0.35, "bone");
        add(12.8, 15.6, 3.0, 1.8, 1.8, 0.25, "coin", Y, 22.5);
        add(3.6, 15.5, 12.0, 1.6, 1.6, 0.25, "coin", Y, -45);
        disc(Y, 10.8, 14.75, 13.2, 1.8, 0.2, "coin");
        segXY(2.6, 18.2, -1.0, 25.6, 10.0, 1.6, 0.3, "plume");
        segXY(-1.0, 25.6, -0.2, 28.0, 10.0, 1.1, 0.3, "plume");
        segXY(2.9, 17.4, -0.6, 27.0, 10.0, 0.3, 0.4, "trim");
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(r.nextDouble() * 360);
            box(8 + 9.65 * Math.cos(a), 15.4 + r.nextDouble() * 2, 8 + 9.65 * Math.sin(a), 0.5, 0.5, 0.5, "barnacle");
        }
        for (double x : new double[]{4.0, 9.0, 12.4}) {
            chain(bez(v(x, 14.6, 17.4), v(x + 0.6, 13.0, 17.9), v(x - 0.6, 11.5, 17.6), v(x + 0.3, 9.5, 17.8), 5, 0.6, 0.4), "kelp", "kelp_dark", 2);
        }
        return new Anchor(15.2, ringR(12.4), false, Double.NaN, Double.NaN, 28.0);
    }

    // 19. a humpback whale lying on your head, long flippers, raised flukes and a fountain from the blowhole
    static Anchor hatWhale(Random r) {
        double[][] prof = {{-2.6, 5.5}, {-1.2, 8.6}, {0.4, 10.6}, {2.4, 11.8}, {4.4, 12.2}, {6.4, 12.2}, {8.4, 11.8}, {10.4, 11.0}, {12.2, 9.6},
                {13.8, 7.8}, {15.2, 6.0}, {16.4, 4.4}, {17.4, 3.2}};
        for (int i = 0; i < prof.length; i++) {
            double z = prof[i][0], W = prof[i][1], H = W * 0.72;
            double y = 14.0 + H / 2 - 0.4 + (z > 10 ? (z - 10) * 0.3 : 0);
            ediscZ(8, y, z, W, H, 1.9, "whale");
            if (i < 8) ediscZ(8, y - 0.9, z, W * 0.82, H * 0.86, 1.92, "whale_belly");
        }
        int from = P.size();
        segXY(2.2, 16.4, -2.8, 13.8, 3.6, 0.5, 2.4, "whale_dark");
        box(-2.7, 13.6, 3.6, 0.9, 0.6, 2.0, "whale_belly");
        box(2.55, 16.4, 1.2, 0.3, 0.8, 0.8, "eye");
        box(2.5, 16.7, 0.95, 0.1, 0.25, 0.25, "white");
        box(2.7, 15.5, 1.6, 0.2, 0.3, 6.0, "whale_dark");
        segXZ(8, 18.6, 2.4, 20.8, 19.6, 2.4, 0.5, "whale");
        box(2.8, 19.6, 21.4, 1.2, 0.48, 0.8, "whale_dark");
        mirror(from);
        for (int i = 0; i < 6; i++) rbox(6 + r.nextDouble() * 4, 21.7, -0.5 + r.nextDouble() * 3, 0.7, 0.5, 0.7, "barnacle", 0.12);
        box(8, 22.1, 2.6, 1.4, 0.25, 0.8, "whale_dark");
        chain(bez(v(8, 22.3, 2.6), v(8, 24.5, 2.6), v(8, 26.5, 2.6), v(8, 28.0, 2.6), 4, 1.2, 0.8), "water_light", "foam", 2);
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(45 * k);
            chain(bez(v(8, 28.0, 2.6), v(8 + 1.6 * Math.cos(a), 28.9, 2.6 + 1.6 * Math.sin(a)), v(8 + 2.6 * Math.cos(a), 28.0, 2.6 + 2.6 * Math.sin(a)),
                    v(8 + 3.2 * Math.cos(a), 26.4, 2.6 + 3.2 * Math.sin(a)), 4, 0.6, 0.4), "water_light", "foam", 2);
        }
        return new Anchor(14.4, 6.6, false, 17.6, -3.95, 28.6);
    }

    // 20. a prismarine crown bursting with glowing crystals, a sea lantern and guardian spikes
    static Anchor hatPrismarine(Random r) {
        band(12.6, 2.6, 6.85, 0.7, "prismarine");
        band(15.2, 0.4, 6.95, 0.8, "prismarine_dark");
        band(12.3, 0.4, 6.95, 0.8, "prismarine_dark");
        crystal(8, 15.4, 1.6, 2.6, 9.5, Z, 0);
        crystal(4.8, 15.4, 1.6, 1.8, 6.5, Z, 22.5);
        crystal(11.2, 15.4, 1.6, 1.8, 6.5, Z, -22.5);
        crystal(1.6, 15.4, 1.6, 1.8, 7.5, Y, 0);
        crystal(14.4, 15.4, 1.6, 1.8, 7.0, Y, 0);
        crystal(1.6, 15.4, 14.4, 1.8, 8.0, Y, 0);
        crystal(14.4, 15.4, 14.4, 1.8, 8.5, Y, 0);
        crystal(1.6, 15.4, 8, 1.6, 5.5, Z, 22.5);
        crystal(14.4, 15.4, 8, 1.6, 5.5, Z, -22.5);
        crystal(8, 15.4, 14.4, 2.2, 7.0, X, 22.5);
        crystal(5.0, 15.4, 14.4, 1.4, 4.5, X, 22.5);
        crystal(11.0, 15.4, 14.4, 1.4, 4.5, X, 22.5);
        for (int i = 0; i < 10; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double x = 8 + 5.5 * Math.cos(a), z = 8 + 5.5 * Math.sin(a);
            add(x, 15.8, z, 0.8, 0.8, 0.8, i % 2 == 0 ? "crystal" : "crystal_dark", Y, 45);
        }
        box(8, 13.9, 0.95, 2.4, 2.4, 0.45, TIER >= 3 ? "trim" : "prismarine_dark");
        box(8, 13.9, 0.75, 1.8, 1.8, 0.45, "lantern");
        if (TIER >= 3) add(8, 13.9, 0.45, 0.9, 0.9, 0.3, "gem", Z, 45);
        for (int cx = 0; cx < 2; cx++) for (int cz = 0; cz < 2; cz++)
            add(8 + (cx * 2 - 1) * 7.3, 12.8, 8 + (cz * 2 - 1) * 7.3, 0.8, 0.8, 0.8, "prismarine_dark", Y, 45);
        return new Anchor(13.9, 7.3, true, Double.NaN, Double.NaN, 25.6);
    }

    static void crystal(double x, double y, double z, double w, double H, int axis, double ang) {
        addO(x, y + H * 0.36, z, w, H * 0.72, w, "crystal_dark", axis, ang, x, y, z);
        addO(x, y + H * 0.36, z, w * 0.5, H * 0.74, w * 1.04, "crystal", axis, ang, x, y, z);
        addO(x, y + H * 0.8, z, w * 0.7, H * 0.16, w * 0.7, "crystal_dark", axis, ang, x, y, z);
        addO(x, y + H * 0.92, z, w * 0.4, H * 0.12, w * 0.4, "crystal", axis, ang, x, y, z);
        addO(x, y + H * 0.99, z, w * 0.18, H * 0.06, w * 0.18, "lantern", axis, ang, x, y, z);
    }

    // 21. a nautilus shell: a striped spiral with pearly inner whorls, the hood and tentacles peeking out the front
    static Anchor hatNautilus(Random r) {
        double zc = 9.0, yc = 22.0;
        double prevZ = 0, prevY = 0;
        int i = 0;
        for (double psi = 90; psi <= 1020; psi += 12) {
            double rr = 6.8 * Math.exp(0.18 * Math.toRadians(psi - 1020));
            double a = Math.toRadians(psi);
            double pz = zc - rr * Math.cos(a), py = yc + rr * Math.sin(a);
            if (i > 0) {
                double t = 0.48 * rr + 0.35, w = Math.min(12.8, 1.4 + 1.85 * rr);
                String c = psi > 700 ? ((i % 4 == 0) ? "naut_stripe" : "naut_cream") : (psi > 450 ? "naut_cream" : "nacre");
                segZY(prevZ, prevY, pz, py, 8, t, w, c);
            }
            prevZ = pz; prevY = py;
            i++;
        }
        double rEnd = 6.8;
        double aEnd = Math.toRadians(1020);
        double ez = zc - rEnd * Math.cos(aEnd), ey = yc + rEnd * Math.sin(aEnd);
        rbox(8, ey + 0.6, ez - 0.6, 6.0, 2.4, 2.4, "naut_hood", 0.4);
        for (int k = 0; k < 10; k++) {
            double x = 4.4 + k * 0.8;
            chain(bez(v(x, ey, ez - 0.8), v(x, ey - 1.0, ez - 2.4), v(x + (k % 2 == 0 ? 0.6 : -0.6), ey - 2.2, ez - 3.4),
                    v(x, ey - 2.6 + (k % 3) * 0.3, ez - 4.2), 4, 0.6, 0.4), "naut_tentacle", null, 1);
        }
        for (int s = -1; s <= 1; s += 2) {
            box(8 + s * 3.05, ey + 1.0, ez - 0.6, 0.2, 0.7, 0.7, "eye");
            disc(X, 8 + s * 2.4, yc + 0.2, zc + 0.3, 2.4, 0.3, TIER >= 3 ? "gem" : "nacre");
            if (TIER >= 3) ringV(X, 8 + s * 2.6, yc + 0.2, zc + 0.3, 1.4, 0.35, 0.3, "trim", 8);
        }
        return new Anchor(14.6, 6.4, false, Double.NaN, Double.NaN, 27.0);
    }

    // 22. a narwhal cap: the long spiral tusk, rosy cheeks, smile, flippers and flukes
    static Anchor hatNarwhal(Random r) {
        dome(8, 14.1, 8, 14.4, 5.6, "narwhal");
        int from = P.size();
        rbox(1.4, 16.2, 4.6, 0.4, 1.0, 1.0, "eye", 0.12);
        box(1.25, 16.5, 4.35, 0.1, 0.3, 0.3, "white");
        box(1.6, 15.3, 3.2, 0.3, 0.6, 1.0, "blush");
        segXY(1.5, 15.2, -1.2, 13.6, 9.0, 0.4, 2.4, "narwhal_dark");
        segXZ(8, 15.8, 4.6, 18.4, 14.8, 1.8, 0.4, "narwhal_dark");
        mirror(from);
        box(7.0, 15.1, 1.0, 0.8, 0.25, 0.2, "narwhal_dark");
        box(9.0, 15.1, 1.0, 0.8, 0.25, 0.2, "narwhal_dark");
        box(8, 14.85, 1.0, 1.4, 0.25, 0.2, "narwhal_dark");
        box(8, 15.4, 15.6, 2.0, 1.2, 2.4, "narwhal");
        disc(Z, 8, 18.4, 2.0, 2.6, 0.8, "narwhal_dark");
        double c = Math.cos(Math.toRadians(22.5)), s = Math.sin(Math.toRadians(22.5));
        for (int i = 0; i < 7; i++) {
            double s0 = i * 2.0, s1 = s0 + 2.0;
            double w = 1.7 - i * 0.2;
            segZY(2.4 - s0 * c, 18.4 + s0 * s, 2.4 - s1 * c, 18.4 + s1 * s, 8, w, w, i % 2 == 0 ? "ivory" : "ivory_dark");
            double mid = s0 + 1.0;
            box(8 + (i % 2 == 0 ? 0.5 : -0.5) * w, 18.4 + mid * s + 0.2, 2.4 - mid * c, 0.3, 0.3, 0.6, "ivory_dark");
            if (TIER >= 3 && (i == 1 || i == 4)) {
                double mz = 2.4 - (s0 + 0.2) * c, my = 18.4 + (s0 + 0.2) * s;
                disc(Z, 8, my, mz, w + 0.6, 0.3, "trim");
            }
        }
        if (TIER >= 3) add(8, 24.2, -10.8, 0.9, 0.9, 0.9, "gem", Z, 45);
        return new Anchor(14.5, 7.5, false, Double.NaN, Double.NaN, 24.0);
    }

    // 23. a storm admiral's bicorne: gold-edged felt, a cockade, a feather plume, lightning and storm clouds
    static Anchor hatStorm(Random r) {
        dome(8, 14.2, 8, 12.6, 3.2, "navy_dark");
        double[] half = new double[9];
        double[] dep = new double[9];
        for (int i = 0; i < 9; i++) {
            double t = (i + 0.5) / 9;
            half[i] = 11.5 * Math.sqrt(1 - t * t);
            dep[i] = 5.2 - i * 0.32;
            double y = 14.2 + i + 0.5;
            box(8, y, 8, 2 * half[i], 1.0, dep[i], "navy_felt");
            box(8 - half[i], y, 8, 0.6, 1.02, dep[i] + 0.1, "trim");
            box(8 + half[i], y, 8, 0.6, 1.02, dep[i] + 0.1, "trim");
        }
        box(8, 23.3, 8, 2 * half[8] + 0.6, 0.3, dep[8] + 0.1, "trim");
        box(8, 14.45, 8 - dep[0] / 2 - 0.05, 23, 0.5, 0.15, "trim");
        box(8, 14.45, 8 + dep[0] / 2 + 0.05, 23, 0.5, 0.15, "trim");
        double cz = 8 - 2.6 - 0.35;
        disc(Z, 10.6, 17.6, cz, 3.4, 0.3, "cockade");
        disc(Z, 10.6, 17.6, cz - 0.2, 2.2, 0.3, "white");
        disc(Z, 10.6, 17.6, cz - 0.4, 1.1, 0.3, TIER >= 3 ? "gem" : "trim");
        box(10.6, 20.0, cz - 0.1, 0.3, 4.2, 0.2, "trim");
        box(11.2, 20.0, cz - 0.1, 0.3, 4.2, 0.2, "trim");
        for (int i = 0; i <= 18; i++) {
            double t = -1 + i / 9.0;
            double x = 8 + t * 10.8;
            double yy = 14.4 + 9.2 * Math.sqrt(Math.max(0, 1 - t * t * 0.98)) + 0.5;
            add(x, yy, 8 + (i % 2 == 0 ? 0.5 : -0.5), 1.4, 1.4, 1.4, i % 3 == 0 ? "plume_blue" : "plume_white", Z, 45);
        }
        segXY(8, 23.6, 9.2, 25.4, 8, 0.55, 0.5, "bolt");
        segXY(9.2, 25.4, 7.6, 25.9, 8, 0.5, 0.5, "bolt");
        segXY(7.6, 25.9, 9.0, 28.8, 8, 0.5, 0.5, "bolt");
        segXY(4.4, 23.0, 3.6, 24.6, 8, 0.4, 0.4, "bolt");
        segXY(3.6, 24.6, 4.4, 25.0, 8, 0.4, 0.4, "bolt");
        segXY(4.4, 25.0, 3.4, 26.6, 8, 0.4, 0.4, "bolt");
        segXY(11.6, 23.0, 12.4, 24.6, 8, 0.4, 0.4, "bolt");
        segXY(12.4, 24.6, 11.6, 25.0, 8, 0.4, 0.4, "bolt");
        segXY(11.6, 25.0, 12.6, 26.6, 8, 0.4, 0.4, "bolt");
        for (int s = -1; s <= 1; s += 2) {
            sphereish(8 + s * 11.4, 15.8, 8, 2.8, "cloud_storm");
            sphereish(8 + s * 12.6, 16.4, 8.6, 2.2, "cloud_storm");
            segXY(8 + s * 11.6, 14.4, 8 + s * 12.4, 12.8, 8, 0.35, 0.35, "bolt");
        }
        return new Anchor(14.6, 6.8, false, Double.NaN, Double.NaN, 29.0);
    }

    // 24. a siren's tiara: a pearl-set scallop centrepiece, sweeping fins, pearl swags, a starfish and gold spires
    static Anchor hatSiren(Random r) {
        band(13.3, 1.2, 6.75, 0.45, "siren_gold");
        scallop(8, 14.2, 0.95, 4.6, "shell_pink", "fin_pink", "siren_gold");
        sphereish(8, 14.6, 0.35, 1.8, TIER >= 3 ? "gem" : "pearl");
        add(8, 12.6, 0.8, 0.8, 0.8, 0.8, "pearl", Z, 45);
        box(8, 13.25, 0.8, 0.15, 0.6, 0.15, "siren_gold");
        int from = P.size();
        double[][] fins = {{22.5, 6.8}, {45, 7.6}, {67.5, 7.0}, {90, 5.6}};
        for (double[] f : fins) {
            double a = Math.toRadians(f[0]);
            double ez = 6.0 + f[1] * Math.cos(a), ey = 14.6 + f[1] * Math.sin(a);
            segZY(6.0, 14.6, ez, ey, 1.05, 1.5, 0.2, "fin_teal");
            segZY(6.0, 14.6, ez, ey, 0.95, 0.35, 0.35, "siren_gold");
            box(0.95, ey, ez, 0.3, 0.7, 0.7, "fin_pink");
        }
        halfDisc(X, 1.15, 14.6, 9.2, 4.8, 0.18, "fin_teal");
        halfDisc(X, 1.25, 14.6, 9.4, 3.2, 0.12, "fin_pink");
        for (int i = 0; i <= 5; i++) {
            double t = i / 5.0;
            add(2.0 + 3.4 * t, 13.6 - 1.1 * Math.sin(Math.PI * t), 0.95, 0.55, 0.55, 0.55, "pearl", Z, 45);
        }
        mirror(from);
        star(X, 1.05, 14.1, 3.4, 1.3, 0.4, -1, "starfish", "starfish_dot");
        for (double[] p : new double[][]{{4.0, 14.8}, {12.0, 14.8}, {14.8, 11.5}, {1.2, 11.5}, {8, 14.8}}) {
            box(p[0], 15.6, p[1], 0.45, 1.6, 0.45, "siren_gold");
            box(p[0], 16.8, p[1], 0.3, 0.9, 0.3, "siren_gold");
            pearl(p[0], 17.6, p[1], 0.75);
        }
        cone(13.0, 14.5, 12.0, 1.6, 0.3, 2.2, "shell_pink", 3);
        cone(3.4, 14.5, 13.0, 1.4, 0.3, 1.8, "shell_cream", 3);
        return new Anchor(13.9, 7.0, true, Double.NaN, Double.NaN, 22.4);
    }

    // 25. an anglerfish hood: needle fangs over your forehead, a glowing lure on a rod, bioluminescent spots
    static Anchor hatAngler(Random r) {
        dome(8, 14.0, 8.6, 16.4, 6.6, "angler");
        box(8, 14.4, 0.2, 14.6, 1.6, 2.6, "angler_dark");
        for (int i = 0; i < 9; i++) {
            double x = 1.8 + i * 1.55;
            double L = i % 2 == 0 ? 2.6 : 1.6;
            box(x, 13.6 - L / 2, -0.6, 0.45, L, 0.45, "fang");
            box(x, 13.6 - L - 0.25, -0.6, 0.22, 0.5, 0.22, "fang");
        }
        int from = P.size();
        for (int i = 0; i < 4; i++) box(0.4, 12.9, 2.0 + i * 1.6, 0.4, 1.4 + (i % 2) * 0.8, 0.4, "fang");
        rbox(0.9, 16.6, 3.8, 0.8, 1.3, 1.3, "lure", 0.2);
        box(0.48, 16.6, 3.8, 0.1, 0.6, 0.4, "eye");
        halfDisc(X, 0.5, 15.2, 11.5, 2.4, 0.3, "angler_dark");
        for (int i = 0; i < 6; i++) box(0.75, 15.0 + (i % 2) * 1.2, 5.6 + i * 1.3, 0.3, 0.4, 0.4, "bio");
        mirror(from);
        segZY(5.2, 20.4, 3.2, 25.4, 8, 0.55, 0.55, "angler_dark");
        segZY(3.2, 25.4, -0.6, 26.4, 8, 0.5, 0.5, "angler_dark");
        segZY(-0.6, 26.4, -4.0, 25.2, 8, 0.45, 0.45, "angler_dark");
        segZY(-4.0, 25.2, -5.2, 22.8, 8, 0.4, 0.4, "angler_dark");
        sphereish(8, 21.4, -5.2, 2.6, TIER >= 3 ? "gem" : "lure");
        box(8, 21.6, -6.4, 0.8, 0.8, 0.3, "lure_core");
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(60 * k);
            box(8 + 1.6 * Math.cos(a), 21.4 + 1.6 * Math.sin(a), -5.2, 0.25, 0.25, 0.25, "bio");
        }
        for (int i = 0; i < 4; i++) segZY(9.0 + i * 1.6, 20.4 - i * 0.6, 10.0 + i * 1.6, 22.6 - i * 0.6, 8, 0.35, 0.35, "angler_dark");
        for (int i = 0; i < 14; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * 6.5;
            double yy = 14 + 6.6 * Math.sqrt(Math.max(0, 1 - sq(d / 8.4)));
            box(8 + d * Math.cos(a), yy, 8.6 + d * Math.sin(a), 0.5, 0.3, 0.5, "angler_dark");
        }
        return new Anchor(14.4, 8.6, false, Double.NaN, Double.NaN, 26.5);
    }

    // 26. an abyssal crown of jagged void spikes with glowing veins, a watching eye, floating orbs and shadow tendrils
    static Anchor hatAbyssal(Random r) {
        band(12.6, 2.6, 6.85, 0.7, "void");
        band(15.2, 0.4, 6.95, 0.8, "void_spike");
        band(12.3, 0.4, 6.95, 0.8, "void_spike");
        for (int i = 0; i < 16; i++) {
            int side = i % 4;
            double t = -5.6 + r.nextDouble() * 11.2, y = 13.0 + r.nextDouble() * 1.8;
            switch (side) {
                case 0 -> box(8 + t, y, 8 - 7.25, 0.8, 0.25, 0.1, "void_glow");
                case 1 -> box(8 + t, y, 8 + 7.25, 0.8, 0.25, 0.1, "void_glow");
                case 2 -> box(8 - 7.25, y, 8 + t, 0.1, 0.25, 0.8, "void_glow");
                default -> box(8 + 7.25, y, 8 + t, 0.1, 0.25, 0.8, "void_glow");
            }
        }
        spike(8, 15.4, 1.3, 2.4, 11.0, Z, 0);
        spike(4.6, 15.4, 1.3, 1.6, 7.0, Z, 22.5);
        spike(11.4, 15.4, 1.3, 1.6, 7.0, Z, -22.5);
        spike(1.3, 15.4, 1.3, 1.8, 8.5, Y, 0);
        spike(14.7, 15.4, 1.3, 1.8, 8.5, Y, 0);
        spike(1.3, 15.4, 14.7, 1.8, 9.0, Y, 0);
        spike(14.7, 15.4, 14.7, 1.8, 9.0, Y, 0);
        spike(1.3, 15.4, 8, 1.6, 6.0, Z, 22.5);
        spike(14.7, 15.4, 8, 1.6, 6.0, Z, -22.5);
        spike(8, 15.4, 14.7, 2.0, 9.5, X, 22.5);
        box(8, 13.9, 0.95, 3.0, 1.2, 0.4, "void_eye");
        box(8, 13.9, 0.95, 2.0, 1.8, 0.4, "void_eye");
        box(8, 13.9, 0.7, 0.35, 1.6, 0.2, TIER >= 3 ? "gem" : "eye");
        box(8, 14.95, 0.85, 3.2, 0.3, 0.5, "void_spike");
        box(8, 12.85, 0.85, 3.2, 0.3, 0.5, "void_spike");
        double[][] orbs = {{8, 29.2, 8, 2.0}, {3.6, 26.4, 10.6, 1.4}, {12.4, 26.0, 5.4, 1.4}};
        for (double[] o : orbs) {
            sphereish(o[0], o[1], o[2], o[3], "void_glow");
            ring(o[0], o[1], o[2], o[3] * 0.85, 0.15, 0.25, "void_spike", 8);
        }
        for (int k = 0; k < 3; k++) {
            double x = 4 + k * 4;
            chain(bez(v(x, 15.0, 15.2), v(x + 1, 17.0, 18.5), v(x - 1, 21.0, 18.0), v(x, 23.5, 16.4), 6, 0.9, 0.35), "void", "void_spike", 2);
            box(x, 23.8, 16.3, 0.4, 0.4, 0.4, "void_glow");
        }
        return new Anchor(13.9, 7.3, true, Double.NaN, Double.NaN, 30.3);
    }

    static void spike(double x, double y, double z, double w, double H, int axis, double ang) {
        addO(x, y + H * 0.2, z, w, H * 0.4, w, "void_spike", axis, ang, x, y, z);
        addO(x, y + H * 0.52, z, w * 0.72, H * 0.26, w * 0.72, "void_spike", axis, ang, x, y, z);
        addO(x, y + H * 0.38, z, w * 0.24, H * 0.5, w * 1.06, "void_glow", axis, ang, x, y, z);
        addO(x, y + H * 0.75, z, w * 0.46, H * 0.22, w * 0.46, "void_spike", axis, ang, x, y, z);
        addO(x, y + H * 0.93, z, w * 0.22, H * 0.14, w * 0.22, "void_glow", axis, ang, x, y, z);
    }

    // 27. a kraken on your head: bulbous mantle, big eyes, eight tentacles with suckers curling around you
    static Anchor hatKraken(Random r) {
        disc(Y, 8, 14.6, 8.4, 13.6, 1.0, "kraken_dark");
        ellip(8, 20.2, 9.2, 11.6, 11.0, "kraken");
        ellip(8, 23.8, 11.0, 8.4, 6.0, "kraken");
        int from = P.size();
        rbox(4.6, 17.6, 3.9, 2.6, 2.6, 1.4, "kraken_eye", 0.35);
        box(4.6, 17.5, 3.1, 1.8, 0.55, 0.3, "eye");
        box(4.0, 18.2, 3.05, 0.4, 0.4, 0.1, "white");
        segXY(3.0, 19.2, 6.2, 19.6, 3.6, 0.6, 1.2, "kraken_dark");
        mirror(from);
        for (int k = 0; k < 8; k++) {
            double th = Math.toRadians(22.5 + 45 * k);
            double ca = Math.cos(th), sa = Math.sin(th);
            boolean front = sa < -0.5;
            double[][] rp;
            if (front) rp = new double[][]{{5.6, 15.0, 2.0}, {7.6, 14.6, 1.7}, {8.6, 13.4, 1.3}, {9.2, 12.4, 1.0}, {9.8, 12.8, 0.8}, {9.9, 13.8, 0.6}};
            else {
                double bottom = sa > 0.5 ? 2.2 : 4.6;
                rp = new double[][]{{5.6, 15.0, 2.0}, {8.2, 14.2, 1.8}, {8.9, 11.0, 1.5}, {8.8, bottom + 3.2, 1.2}, {9.2, bottom + 0.6, 0.9},
                        {10.3, bottom, 0.7}, {11.0, bottom + 1.0, 0.6}, {10.6, bottom + 1.8, 0.5}};
            }
            List<double[]> pts = new ArrayList<>();
            for (int j = 0; j < rp.length; j++) {
                double sway = Math.sin(j * 1.3 + k) * 0.5 * j / rp.length;
                pts.add(new double[]{8 + rp[j][0] * ca - sa * sway, rp[j][1], 8.4 + rp[j][0] * sa + ca * sway, rp[j][2]});
            }
            List<double[]> smooth = new ArrayList<>();
            for (int j = 0; j + 1 < pts.size(); j++) {
                double[] a = pts.get(j), b = pts.get(j + 1);
                smooth.add(a);
                smooth.add(new double[]{(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2, (a[3] + b[3]) / 2});
            }
            smooth.add(pts.get(pts.size() - 1));
            chain(smooth, "kraken", null, 1);
            for (int j = 1; j < smooth.size() - 1; j += 2) {
                double[] q = smooth.get(j);
                double rr = Math.hypot(q[0] - 8, q[2] - 8.4) - q[3] * 0.5 - 0.05;
                box(8 + rr * ca, q[1], 8.4 + rr * sa, Math.max(0.3, q[3] * 0.5), Math.max(0.3, q[3] * 0.5), Math.max(0.3, q[3] * 0.5), "kraken_sucker");
            }
        }
        return new Anchor(14.6, 7.6, false, 21.4, 2.9, 26.8);
    }

    // 28. a sea serpent coiled round a gold and emerald crown, rearing up at the front with fangs and horns
    static Anchor hatLeviathan(Random r) {
        band(12.6, 2.6, 6.85, 0.7, "gold");
        band(15.2, 0.35, 6.95, 0.8, "gold_dark");
        band(12.3, 0.35, 6.95, 0.8, "gold_dark");
        for (int s = 0; s < 4; s++) {
            for (int i = 0; i < 3; i++) {
                double t = -4 + i * 4;
                switch (s) {
                    case 0 -> add(8 + t, 13.9, 0.85, 0.8, 0.8, 0.3, "gem_emerald", Z, 45);
                    case 1 -> add(8 + t, 13.9, 15.15, 0.8, 0.8, 0.3, "gem_emerald", Z, 45);
                    case 2 -> add(0.85, 13.9, 8 + t, 0.3, 0.8, 0.8, "gem_emerald", X, 45);
                    default -> add(15.15, 13.9, 8 + t, 0.3, 0.8, 0.8, "gem_emerald", X, 45);
                }
            }
        }
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(45 * k);
            double c = Math.cos(a), s = Math.sin(a);
            double rr = 6.85 / Math.max(Math.abs(c), Math.abs(s));
            box(8 + rr * c, 16.2, 8 + rr * s, 1.0, 1.4, 1.0, "gold");
            box(8 + rr * c, 17.4, 8 + rr * s, 0.6, 1.0, 0.6, "gold");
            box(8 + rr * c, 18.2, 8 + rr * s, 0.3, 0.6, 0.3, "gold_light");
        }
        List<double[]> pts = new ArrayList<>();
        int N = 34;
        for (int i = 0; i <= N; i++) {
            double t = i / (double) N;
            double th = Math.toRadians(210 + 420 * t);
            double c = Math.cos(th), s = Math.sin(th);
            double rr = 8.2 / Math.pow(Math.max(Math.abs(c), Math.abs(s)), 0.55);
            pts.add(new double[]{8 + rr * c, 15.2 + 6.8 * t, 8 + rr * s, 0.9 + 1.5 * t});
        }
        pts.add(new double[]{8, 23.6, 0.6, 2.2});
        pts.add(new double[]{8, 24.8, 0.4, 2.2});
        chain(pts, "serpent", "serpent_dark", 2);
        for (int i = 2; i < N; i += 3) {
            double[] q = pts.get(i);
            box(q[0], q[1] - q[3] * 0.42, q[2], q[3] * 0.7, 0.3, q[3] * 0.7, "serpent_belly");
            box(q[0], q[1] + q[3] * 0.5 + 0.3, q[2], 0.25, 0.8, 0.25, "serpent_fin");
        }
        rbox(8, 25.4, 0.2, 2.8, 2.2, 3.4, "serpent", 0.35);
        box(8, 25.1, -1.9, 2.0, 1.3, 1.6, "serpent");
        add(8, 23.9, -1.2, 1.8, 0.5, 2.8, "serpent_belly", X, 22.5);
        box(7.3, 24.25, -2.4, 0.25, 0.7, 0.25, "fang");
        box(8.7, 24.25, -2.4, 0.25, 0.7, 0.25, "fang");
        int from = P.size();
        box(6.55, 25.9, -0.2, 0.2, 0.6, 0.7, TIER >= 3 ? "gem" : "serpent_eye");
        segZY(1.0, 26.2, 2.8, 28.6, 6.9, 0.5, 0.5, "gold");
        segZY(2.8, 28.6, 3.6, 29.6, 6.9, 0.35, 0.35, "gold_light");
        halfDisc(X, 6.4, 25.0, 1.8, 1.6, 0.2, "serpent_fin");
        mirror(from);
        segXZ(8, 10.4, 6, 12.6, 15.4, 0.8, 0.3, "serpent_fin");
        return new Anchor(13.9, 7.3, true, 13.9, 0.7, 29.8);
    }

    // 29. Poseidon's crown: tall gold tines topped with pearls, a great trident at the front, wave enamel, aquamarines
    static Anchor hatPoseidon(Random r) {
        band(12.6, 3.4, 6.85, 0.8, "gold");
        band(12.3, 0.4, 7.0, 1.0, "gold_dark");
        band(16.0, 0.4, 7.0, 1.0, "gold_dark");
        for (int s = 0; s < 4; s++) {
            for (int i = 0; i < 12; i++) {
                double t = -5.5 + i * 1.0, y = 14.3 + 0.55 * Math.sin(i * 1.2);
                switch (s) {
                    case 0 -> { if (Math.abs(t) > 1.4) box(8 + t, y, 0.73, 0.9, 0.45, 0.15, "enamel"); }
                    case 1 -> box(8 + t, y, 15.27, 0.9, 0.45, 0.15, "enamel");
                    case 2 -> box(0.73, y, 8 + t, 0.15, 0.45, 0.9, "enamel");
                    default -> box(15.27, y, 8 + t, 0.15, 0.45, 0.9, "enamel");
                }
            }
        }
        add(8, 14.3, 15.4, 1.3, 1.3, 0.4, "aquamarine", Z, 45);
        add(0.6, 14.3, 8, 0.4, 1.3, 1.3, "aquamarine", X, 45);
        add(15.4, 14.3, 8, 0.4, 1.3, 1.3, "aquamarine", X, 45);
        dome(8, 15.6, 8, 12.6, 4.2, "velvet");
        for (int k = 0; k < 8; k++) {
            if (k == 6) continue;
            double a = Math.toRadians(45 * k);
            double c = Math.cos(a), s = Math.sin(a);
            double rr = 6.85 / Math.max(Math.abs(c), Math.abs(s));
            double H = (k % 2 == 0) ? 7.5 : 6.0;
            double x = 8 + rr * c, z = 8 + rr * s;
            box(x, 16.4 + H * 0.25, z, 1.4, H * 0.5, 1.4, "gold");
            box(x, 16.4 + H * 0.65, z, 0.9, H * 0.3, 0.9, "gold");
            box(x, 16.4 + H * 0.88, z, 0.5, H * 0.16, 0.5, "gold_light");
            pearl(x, 16.4 + H + 0.4, z, 0.95);
        }
        double tz = 1.15;
        box(8, 19.2, tz, 1.0, 6.0, 1.0, "gold");
        box(8, 22.4, tz, 6.6, 0.8, 0.9, "gold");
        box(8, 25.8, tz, 0.9, 6.0, 0.9, "gold");
        add(8, 29.1, tz, 1.3, 1.3, 0.8, "gold_light", Z, 45);
        for (int s = -1; s <= 1; s += 2) {
            double px = 8 + s * 2.9;
            box(px, 24.9, tz, 0.8, 5.0, 0.8, "gold");
            add(px, 27.8, tz, 1.1, 1.1, 0.7, "gold_light", Z, 45);
            segXY(px, 26.8, px + s * 0.9, 26.1, tz, 0.4, 0.6, "gold");
            segXY(8, 28.0, 8 + s * 0.8, 27.3, tz, 0.4, 0.6, "gold");
        }
        add(8, 22.4, tz - 0.55, 1.1, 1.1, 0.4, "gem", Z, 45);
        return new Anchor(14.3, 7.45, true, 14.3, 0.5, 29.9);
    }

    // 30. Atlantis: a crown that is the lost city - marble walls with glowing arches, concentric canals,
    // a columned temple, gold-domed towers and a central spire crowned with orichalcum
    static Anchor hatAtlantis(Random r) {
        band(12.6, 3.0, 7.0, 0.9, "marble");
        band(15.6, 0.4, 7.1, 1.1, "trim");
        band(12.3, 0.35, 7.1, 1.1, "trim");
        for (int s = 0; s < 4; s++) {
            for (int i = 0; i < 4; i++) {
                double t = -4.5 + i * 3.0;
                if (s == 0 && Math.abs(t) < 2) continue;
                switch (s) {
                    case 0 -> { box(8 + t, 14.0, 0.5, 0.8, 1.3, 0.15, "window"); box(8 + t, 14.75, 0.5, 0.5, 0.25, 0.15, "window"); }
                    case 1 -> box(8 + t, 14.0, 15.5, 0.8, 1.4, 0.15, "window");
                    case 2 -> box(0.5, 14.0, 8 + t, 0.15, 1.4, 0.8, "window");
                    default -> box(15.5, 14.0, 8 + t, 0.15, 1.4, 0.8, "window");
                }
            }
        }
        disc(Y, 8, 15.9, 8, 13.0, 0.6, "marble_dark");
        disc(Y, 8, 16.33, 8, 11.6, 0.3, "canal");
        disc(Y, 8, 16.5, 8, 9.0, 0.6, "marble");
        disc(Y, 8, 16.93, 8, 6.4, 0.3, "canal");
        disc(Y, 8, 17.1, 8, 4.4, 0.7, "marble");
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(90 * k + 45);
            segXZ(8 + 2.2 * Math.cos(a), 8 + 2.2 * Math.sin(a), 8 + 5.6 * Math.cos(a), 8 + 5.6 * Math.sin(a), 17.05, 0.8, 0.25, "marble");
        }
        disc(Y, 8, 19.6, 8, 3.0, 4.6, "marble");
        for (int k = 0; k < 4; k++) box(8, 18.0 + k * 1.1, 8 - 1.55, 0.5, 0.6, 0.1, "window");
        dome(8, 21.9, 8, 3.4, 2.0, "dome_gold");
        box(8, 26.0, 8, 0.6, 4.2, 0.6, "dome_gold");
        add(8, 28.7, 8, 1.2, 1.2, 1.2, "orichalcum", Y, 45);
        add(8, 29.6, 8, 0.6, 0.6, 0.6, "orichalcum", Y, 45);
        for (int cx = 0; cx < 2; cx++) {
            for (int cz = 0; cz < 2; cz++) {
                double x = 8 + (cx * 2 - 1) * 6.6, z = 8 + (cz * 2 - 1) * 6.6;
                disc(Y, x, 18.0, z, 2.6, 4.8, "marble");
                ring(x, 19.6, z, 1.35, 0.25, 0.2, "trim", 8);
                dome(x, 20.4, z, 2.9, 1.6, "dome_gold");
                box(x, 22.4, z, 0.3, 0.9, 0.3, "dome_gold");
                add(x, 23.0, z, 0.55, 0.55, 0.55, "orichalcum", Y, 45);
                box(x, 18.6, z - 1.3, 0.4, 0.7, 0.1, "window");
            }
        }
        for (double x : new double[]{5.6, 7.2, 8.8, 10.4}) box(x, 18.3, 3.0, 0.55, 2.6, 0.55, "marble");
        box(8, 17.05, 3.0, 6.0, 0.3, 1.6, "marble_dark");
        box(8, 19.85, 3.0, 6.2, 0.5, 1.4, "marble");
        box(8, 20.35, 3.0, 5.0, 0.5, 1.3, "marble");
        box(8, 20.85, 3.0, 3.4, 0.5, 1.2, "marble");
        box(8, 21.3, 3.0, 1.6, 0.4, 1.1, "trim");
        box(8, 18.3, 4.6, 5.0, 2.6, 2.4, "marble_dark");
        box(8, 18.0, 3.38, 1.1, 1.8, 0.1, "window");
        return new Anchor(14.1, 7.6, true, 14.1, 0.45, 29.9);
    }

    // ================================================================ armor textures and icons
    static int pat(Theme t, int x, int y) {
        int b = t.base(), d = t.dark(), l = t.light(), a = t.accent();
        double n = hash(x, y, t.seed() + 3) * 2 - 1;
        int c;
        switch (t.pattern()) {
            case "grain" -> { int k = (int) Math.floor(y + 1.2 * Math.sin(x * 0.7)); c = Math.floorMod(k, 3) == 0 ? d : b; if (Math.floorMod(x * 7 + y * 3, 11) == 0) c = l; }
            case "woven" -> { boolean q = ((x >> 1) + (y >> 1)) % 2 == 0; c = q ? b : l; if ((x + y) % 4 == 0) c = d; }
            case "ridges" -> { int m = x % 3; c = m == 0 ? d : m == 1 ? l : b; if (y % 6 == 5) c = mix(c, d, 0.4); }
            case "kelp" -> { int s = (int) Math.floor((x + 1.5 * Math.sin(y * 0.6)) / 2.0); c = Math.floorMod(s, 2) == 0 ? b : d; if (Math.floorMod(s, 4) == 1 && y % 3 == 0) c = l; }
            case "plates" -> { int m = y % 4; c = m == 0 ? d : m == 1 ? l : b; if (m != 0 && Math.floorMod(x + (y / 4) * 3, 6) == 0) c = d; }
            case "sailor" -> { c = b; if (y % 8 == 2 || y % 8 == 3) c = d; if (y % 8 == 3 && x % 2 == 0) c = l; }
            case "pores" -> { c = b; if (x % 3 == 1 && y % 3 == 1) c = d; else if ((x + y) % 5 == 0) c = l; }
            case "spots" -> { c = b; if (hash(x / 2, y / 2, t.seed()) < 0.22 && (x + y) % 2 == 0) c = l; else if (hash(x, y, t.seed() + 9) < 0.08) c = d; }
            case "hex" -> { int off = (y / 4 % 2) * 3; c = (y % 4 == 0 || Math.floorMod(x + off, 6) == 0) ? d : (y % 4 == 1 ? l : b); }
            case "slicker" -> { c = b; if (x % 5 == 1) c = l; if (y % 6 == 5) c = d; }
            case "rings" -> { c = mix(l, b, (y % 6) / 5.0); if (y % 6 == 5) c = d; }
            case "scales" -> { int row = y / 2; int cx = Math.floorMod(x + (row % 2) * 2, 4); c = b; if (y % 2 == 1 && (cx == 0 || cx == 3)) c = d; else if (y % 2 == 0 && cx == 1) c = l; }
            case "waves" -> { double f = Math.sin(x * 0.9 + (y / 3) * 2.1); int m = y % 3; c = m == 0 ? (f > 0.3 ? l : b) : m == 1 ? b : (f < -0.3 ? d : b); }
            case "belly" -> { c = y % 16 >= 11 ? l : (y % 16 == 10 ? mix(b, l, 0.5) : b); if (x % 6 == 0 && y % 16 > 4 && y % 16 < 8) c = d; }
            case "bands" -> c = ((y / 3) % 2 == 0) ? b : l;
            case "rivets" -> { c = b; if (y % 6 == 0 || x % 8 == 0) c = d; if (y % 6 == 2 && x % 4 == 2) c = l; }
            case "coat" -> { c = b; if (y % 7 == 0) c = mix(b, d, 0.5); }
            case "facets" -> { c = b; if (Math.floorMod(x + y, 5) == 0) c = l; else if (Math.floorMod(x - y, 7) == 0) c = d; }
            case "spiral" -> { int k = (int) Math.floor(x + (y * y) / 10.0); int m = Math.floorMod(k, 5); c = m < 2 ? d : (m == 2 ? l : b); }
            case "runes" -> { c = b; if (hash(x, y, t.seed()) < 0.07) c = a; else if ((x + y) % 7 == 0) c = d; }
            case "suckers" -> { c = b; int mx = x % 4, my = y % 4; if (mx == 1 && my == 1) c = l; else if ((mx == 1 && (my == 0 || my == 2)) || (my == 1 && (mx == 0 || mx == 2))) c = mix(b, l, 0.4); }
            case "marble" -> { double vv = Math.sin(x * 0.5 + y * 0.9 + 2.0 * Math.sin(y * 0.45 + x * 0.2)); c = vv > 0.88 ? d : b; if (y % 6 == 0 && x % 2 == 0) c = mix(b, 0xE8B730, 0.7); }
            case "gilded" -> { c = b; if (Math.floorMod(x + y, 6) == 0) c = d; else if (Math.floorMod(x - y, 6) == 0) c = l; }
            case "speckle" -> { c = b; double q = hash(x, y, t.seed()); if (q < 0.12) c = d; else if (q < 0.2) c = l; }
            default -> c = b;
        }
        return shade(c, n * 0.04);
    }

    static int trimRgb(Theme t, int tier) { return tier == 1 ? t.trimRgb() : TIER_TRIM[tier - 1]; }

    static int gemRgb(Theme t) { return CELLS.get(IDX.get(t.gem())).rgb(); }

    /** paints the faces of one armor box (u,v = its corner in the 64x32 layer) between face rows r0..r1-1 */
    static void paintBox(BufferedImage img, Theme t, int tier, int u, int v, int w, int h, int d, int r0, int r1, String part) {
        int[][] faces = {{u, v + d, d, h, 0}, {u + d, v + d, w, h, 1}, {u + d + w, v + d, d, h, 2}, {u + 2 * d + w, v + d, w, h, 3}};
        int trim = trimRgb(t, tier), gem = gemRgb(t), pearl = 0xF4EFE8, glow = shade(t.accent(), 0.35);
        for (int[] f : faces) {
            boolean front = f[4] == 1, back = f[4] == 3;
            for (int ry = r0; ry < r1; ry++) {
                for (int fx = 0; fx < f[2]; fx++) {
                    int x = f[0] + fx, y = f[1] + ry;
                    int c = pat(t, x, y);
                    if (fx == 0 || fx == f[2] - 1) c = shade(c, -0.12);
                    switch (part) {
                        case "chest" -> {
                            if (ry == 0 || ry == h - 1) c = trim;
                            else if (ry == h - 2) c = shade(trim, -0.3);
                            if (tier >= 2 && (front || back) && ry == 1 && fx % 2 == 1) c = pearl;
                            if (t.pattern().equals("coat") && front && (fx == 3 || fx == 4) && ry % 3 == 2 && ry < 10) c = t.accent();
                            if (tier >= 3 && front) {
                                int cx = fx - 3, cy = ry - 4;
                                if (cx >= -1 && cx <= 2 && cy >= -1 && cy <= 2) c = trim;
                                if (cx >= 0 && cx <= 1 && cy >= 0 && cy <= 1) c = (cx == 0 && cy == 0) ? shade(gem, 0.45) : gem;
                            }
                            if (tier >= 4 && front && (fx == 1 || fx == f[2] - 2) && ry >= 2 && ry <= 9) c = glow;
                            if (tier >= 4 && front && ry == 2 && (fx == 3 || fx == 4)) c = shade(trim, 0.2);
                        }
                        case "arm" -> {
                            if (ry == r1 - 1) c = trim;
                            if (ry == 0) c = shade(c, 0.15);
                            if (tier >= 2 && ry == r1 - 2 && fx % 2 == 0) c = pearl;
                            if (tier >= 4 && ry == 4) c = glow;
                        }
                        case "boot" -> {
                            if (ry == r0) c = trim;
                            if (ry == h - 1) c = shade(t.dark(), -0.35);
                            if (tier >= 2 && ry == r0 + 1 && fx % 2 == 0) c = pearl;
                            if (tier >= 3 && front && ry == h - 3 && (fx == 1 || fx == 2)) c = gem;
                            if (tier >= 4 && ry == h - 2 && fx % 2 == 1) c = glow;
                        }
                        case "waist" -> {
                            if (ry == r0 || ry == r0 + 1) c = ry == r0 ? trim : shade(trim, -0.25);
                            if (tier >= 3 && front && ry >= r0 && ry <= r0 + 1 && (fx == 3 || fx == 4)) c = gem;
                            if (tier >= 2 && front && ry == r0 + 2 && fx % 2 == 1) c = pearl;
                        }
                        case "leg" -> {
                            if (ry == r1 - 1) c = trim;
                            if (tier >= 2 && (f[4] == 0 || f[4] == 2) && fx == 1) c = mix(c, trim, 0.7);
                            if (tier >= 4 && (f[4] == 0 || f[4] == 2) && fx == 2 && ry % 2 == 0) c = glow;
                            if (tier >= 3 && front && ry == 2 && (fx == 1 || fx == 2)) c = gem;
                        }
                        default -> { }
                    }
                    img.setRGB(x, y, 0xFF000000 | c);
                }
            }
        }
        if (r0 == 0) {
            for (int fy = 0; fy < d; fy++) for (int fx = 0; fx < w; fx++) {
                int c = pat(t, u + d + fx, v + fy);
                if (part.equals("chest") || part.equals("arm")) c = (fy == 0 || fy == d - 1) ? trim : shade(c, 0.1);
                img.setRGB(u + d + fx, v + fy, 0xFF000000 | c);
            }
        }
        if (r1 == h && part.equals("boot")) {
            for (int fy = 0; fy < d; fy++) for (int fx = 0; fx < w; fx++) img.setRGB(u + d + w + fx, v + fy, 0xFF000000 | shade(t.dark(), -0.4));
        }
    }

    static BufferedImage armorLayer(Theme t, int tier, boolean leggings) {
        BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        if (!leggings) {
            paintBox(img, t, tier, 16, 16, 8, 12, 4, 0, 12, "chest");
            paintBox(img, t, tier, 40, 16, 4, 12, 4, 0, 8, "arm");
            paintBox(img, t, tier, 0, 16, 4, 12, 4, 7, 12, "boot");
        } else {
            paintBox(img, t, tier, 16, 16, 8, 12, 4, 7, 12, "waist");
            paintBox(img, t, tier, 0, 16, 4, 12, 4, 0, 10, "leg");
        }
        return img;
    }

    static final String[] CHEST = {
            "........", ".ooo....", "otttoooo", "othhbttt", "obhbbbbb", "obbbbbbb", "oobhbbbb", ".obhbbbb",
            ".obhbbbb", ".obhbbbg", ".obhbbbg", ".obbbbbb", ".osbbbbb", ".otttttt", ".ooooooo", "........"};
    static final String[] LEGS = {
            "........", ".ooooooo", ".otttttt", ".otttttg", ".obhbbbb", ".obhbbbb", ".obhbbbo", ".obhbbo.",
            ".obhbbo.", ".obhbbo.", ".obhbbo.", ".obhbbo.", ".obbbso.", ".otttto.", ".oooooo.", "........"};
    static final String[] BOOTS = {
            "........", "........", "........", "........", ".ooooo..", ".otttto.", ".obhbbo.", ".obhbbo.",
            ".obhgbo.", ".obhbbo.", "oobhbbo.", "obhbbbo.", "obhbbbo.", "obbbsso.", "ottttto.", "ooooooo."};

    static BufferedImage icon(Theme t, int tier, String[] mask) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int trim = trimRgb(t, tier), gem = gemRgb(t);
        int outline = shade(t.dark(), -0.5);
        if ((outline & 0xFFFFFF) < 0x101010) outline = 0x0A0A0A;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                char ch = x < 8 ? mask[y].charAt(x) : mask[y].charAt(15 - x);
                int c;
                switch (ch) {
                    case 'o' -> c = outline;
                    case 'b' -> c = pat(t, x + 20, y + 18);
                    case 'h' -> c = (tier >= 4 && y % 2 == 1) ? shade(t.accent(), 0.3) : shade(t.light(), 0.1);
                    case 's' -> c = t.dark();
                    case 't' -> c = (tier >= 2 && x % 2 == 0 && y < 5) ? 0xF4EFE8 : trim;
                    case 'g' -> c = tier >= 3 ? gem : pat(t, x + 20, y + 18);
                    default -> { continue; }
                }
                img.setRGB(x, y, 0xFF000000 | c);
            }
        }
        return img;
    }

    // ================================================================ writing
    static Path work, root;
    static final StringBuilder YAML = new StringBuilder();
    static final Map<String, List<El>> BUILT = new LinkedHashMap<>();
    static final Map<String, String> DISPLAY = new HashMap<>();

    static void write(Path p, String text) throws IOException {
        Files.createDirectories(p.getParent());
        Files.writeString(p, text, StandardCharsets.UTF_8);
    }

    static void png(Path p, BufferedImage img) throws IOException {
        Files.createDirectories(p.getParent());
        ImageIO.write(img, "png", p.toFile());
    }

    static String f(double v) {
        String s = String.format(Locale.ROOT, "%.3f", v);
        s = s.indexOf('.') >= 0 ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
        return s.equals("-0") ? "0" : s;
    }

    static double[][] mat(double rx, double ry, double rz) {
        double[][] X1 = rotM(0, rx), Y1 = rotM(1, ry), Z1 = rotM(2, rz);
        return mul(mul(X1, Y1), Z1);
    }

    static double[][] rotM(int axis, double degA) {
        double a = Math.toRadians(degA), c = Math.cos(a), s = Math.sin(a);
        return switch (axis) {
            case 0 -> new double[][]{{1, 0, 0}, {0, c, -s}, {0, s, c}};
            case 1 -> new double[][]{{c, 0, s}, {0, 1, 0}, {-s, 0, c}};
            default -> new double[][]{{c, -s, 0}, {s, c, 0}, {0, 0, 1}};
        };
    }

    static double[][] mul(double[][] A, double[][] B) {
        double[][] C = new double[3][3];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) for (int k = 0; k < 3; k++) C[i][j] += A[i][k] * B[k][j];
        return C;
    }

    static double[] ap(double[][] M, double[] p) {
        return new double[]{M[0][0] * p[0] + M[0][1] * p[1] + M[0][2] * p[2], M[1][0] * p[0] + M[1][1] * p[1] + M[1][2] * p[2],
                M[2][0] * p[0] + M[2][1] * p[1] + M[2][2] * p[2]};
    }

    /** the 8 corners of an element after its own rotation */
    static double[][] corners(El e) {
        double[][] out = new double[8][];
        double[][] R = rotM(e.axis, e.ang);
        int i = 0;
        for (double x : new double[]{e.x0, e.x1}) for (double y : new double[]{e.y0, e.y1}) for (double z : new double[]{e.z0, e.z1}) {
            double[] q = ap(R, new double[]{x - e.ox, y - e.oy, z - e.oz});
            out[i++] = new double[]{q[0] + e.ox, q[1] + e.oy, q[2] + e.oz};
        }
        return out;
    }

    static String fit(String name, double[] c, double[][] bb, double rx, double ry, double target, double maxScale, double[] extraT) {
        double[][] R = mat(rx, ry, 0);
        double minX = 1e9, maxX = -1e9, minY = 1e9, maxY = -1e9;
        for (double[] p : bb) {
            double[] q = ap(R, new double[]{p[0] - c[0], p[1] - c[1], p[2] - c[2]});
            minX = Math.min(minX, q[0]); maxX = Math.max(maxX, q[0]); minY = Math.min(minY, q[1]); maxY = Math.max(maxY, q[1]);
        }
        double s = Math.min(maxScale, target / Math.max(maxX - minX, maxY - minY));
        double[] tq = ap(R, new double[]{(c[0] - 8) * s, (c[1] - 8) * s, (c[2] - 8) * s});
        double tx = clamp(-tq[0] + extraT[0]), ty = clamp(-tq[1] + extraT[1]), tz = clamp(-tq[2] + extraT[2]);
        return "\"" + name + "\":{\"rotation\":[" + f(rx) + "," + f(ry) + ",0],\"translation\":[" + f(tx) + "," + f(ty) + "," + f(tz) + "],\"scale\":["
                + f(s) + "," + f(s) + "," + f(s) + "]}";
    }

    static double clamp(double v) { return Math.max(-80, Math.min(80, v)); }

    static String display(List<El> els) {
        double[] mn = {1e9, 1e9, 1e9}, mx = {-1e9, -1e9, -1e9};
        for (El e : els) for (double[] p : corners(e)) for (int k = 0; k < 3; k++) { mn[k] = Math.min(mn[k], p[k]); mx[k] = Math.max(mx[k], p[k]); }
        double[] c = {(mn[0] + mx[0]) / 2, (mn[1] + mx[1]) / 2, (mn[2] + mx[2]) / 2};
        double[][] bb = new double[8][];
        int i = 0;
        for (double x : new double[]{mn[0], mx[0]}) for (double y : new double[]{mn[1], mx[1]}) for (double z : new double[]{mn[2], mx[2]}) bb[i++] = new double[]{x, y, z};
        String[] parts = {
                fit("gui", c, bb, 20, 210, 15.2, 1.6, new double[]{0, 0, 0}),
                fit("fixed", c, bb, 0, 180, 15.0, 1.6, new double[]{0, 0, 0}),
                fit("ground", c, bb, 0, 0, 7.0, 0.6, new double[]{0, 3, 0}),
                fit("thirdperson_righthand", c, bb, 75, 45, 7.0, 0.45, new double[]{0, 2.5, 0}),
                fit("thirdperson_lefthand", c, bb, 75, 45, 7.0, 0.45, new double[]{0, 2.5, 0}),
                fit("firstperson_righthand", c, bb, 0, 45, 8.0, 0.5, new double[]{0, 2, 0}),
                fit("firstperson_lefthand", c, bb, 0, 225, 8.0, 0.5, new double[]{0, 2, 0}),
                "\"head\":{\"rotation\":[0,0,0],\"translation\":[0,0,0],\"scale\":[1,1,1]}"};
        return String.join(",", parts);
    }

    static String modelJson(List<El> els, String disp) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"textures\":{\"t\":\"abyssal:item/atl_palette\",\"particle\":\"abyssal:item/atl_palette\"},\"gui_light\":\"side\",\"display\":{")
                .append(disp).append("},\"elements\":[");
        for (int i = 0; i < els.size(); i++) {
            El e = els.get(i);
            int ci = IDX.get(e.cell);
            double u = ci % 16, w = ci / 16;
            String face = "{\"uv\":[" + f(u + 0.125) + "," + f(w + 0.125) + "," + f(u + 0.875) + "," + f(w + 0.875) + "],\"texture\":\"#t\"}";
            if (i > 0) sb.append(',');
            sb.append("{\"from\":[").append(f(e.x0)).append(',').append(f(e.y0)).append(',').append(f(e.z0)).append("],\"to\":[")
                    .append(f(e.x1)).append(',').append(f(e.y1)).append(',').append(f(e.z1)).append(']');
            if (e.ang != 0) {
                sb.append(",\"rotation\":{\"angle\":").append(f(e.ang)).append(",\"axis\":\"").append("xyz".charAt(e.axis))
                        .append("\",\"origin\":[").append(f(e.ox)).append(',').append(f(e.oy)).append(',').append(f(e.oz)).append("]}");
            }
            if (CELLS.get(ci).glow()) sb.append(",\"shade\":false,\"light_emission\":15");
            sb.append(",\"faces\":{");
            String[] fs = {"north", "east", "south", "west", "up", "down"};
            for (int k = 0; k < 6; k++) sb.append(k == 0 ? "" : ",").append('"').append(fs[k]).append("\":").append(face);
            sb.append("}}");
        }
        return sb.append("]}").toString();
    }

    /** builds one hat into P (and returns its elements, nudged apart so overlapping faces don't flicker) */
    static List<El> buildHat(Theme t, int tier) {
        P = new ArrayList<>();
        TIER = tier;
        TRIM = switch (tier) { case 1 -> t.trimCell(); case 2 -> "silver"; case 3 -> "gold"; default -> "prism"; };
        TRIM_DARK = switch (tier) { case 1 -> t.trimDark(); case 2 -> "silver_dark"; case 3 -> "gold_dark"; default -> "prism_dark"; };
        GEM = t.gem();
        Anchor a = t.hat().apply(new Random(t.seed()));
        ornaments(a);
        List<El> els = P;
        for (int i = 0; i < els.size(); i++) {
            El e = els.get(i);
            double j = 0.0015 * (i % 9);
            e.x0 -= j; e.y0 -= j; e.z0 -= j; e.x1 += j; e.y1 += j; e.z1 += j;
            for (double v : new double[]{e.x0, e.y0, e.z0, e.x1, e.y1, e.z1}) {
                if (v < -16 || v > 32) throw new IllegalStateException(t.key() + " " + tier + ": element outside -16..32 (" + e.cell + ")");
            }
        }
        return els;
    }

    public static void main(String[] args) throws Exception {
        work = Path.of(args[0]);
        root = Path.of(args[1]);
        Path preview = null;
        for (int i = 2; i + 1 < args.length; i++) if (args[i].equals("--preview")) preview = Path.of(args[i + 1]);
        cells();
        themes();
        if (CELLS.size() > 256) throw new IllegalStateException("too many palette cells");
        Path ab = work.resolve("assets/abyssal");
        BufferedImage pal = paletteImage();
        png(ab.resolve("textures/item/atl_palette.png"), pal);
        String[] mats = {"LEATHER", "CHAINMAIL", "IRON", "GOLDEN", "DIAMOND", "NETHERITE"};
        int total = 0, maxEls = 0; String maxKey = "";
        for (int ti = 0; ti < THEMES.size(); ti++) {
            Theme t = THEMES.get(ti);
            for (int tier = 1; tier <= 4; tier++) {
                String key = "atl_" + t.key() + "_" + tier;
                List<El> els = buildHat(t, tier);
                String disp = display(els);
                write(ab.resolve("models/item/" + key + "_hat.json"), modelJson(els, disp));
                write(ab.resolve("items/" + key + "_hat.json"), "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"abyssal:item/" + key + "_hat\"}}");
                BUILT.put(key, els);
                DISPLAY.put(key, disp);
                total += els.size();
                if (els.size() > maxEls) { maxEls = els.size(); maxKey = key; }
                String[][] pieces = {{"chestplate", null}, {"leggings", null}, {"boots", null}};
                String[][] masks = {CHEST, LEGS, BOOTS};
                for (int p = 0; p < 3; p++) {
                    String pk = key + "_" + pieces[p][0];
                    png(ab.resolve("textures/item/" + pk + ".png"), icon(t, tier, masks[p]));
                    write(ab.resolve("models/item/" + pk + ".json"), "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"abyssal:item/" + pk + "\"}}");
                    write(ab.resolve("items/" + pk + ".json"), "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"abyssal:item/" + pk + "\"}}");
                }
                png(ab.resolve("textures/entity/equipment/humanoid/" + key + ".png"), armorLayer(t, tier, false));
                png(ab.resolve("textures/entity/equipment/humanoid_leggings/" + key + ".png"), armorLayer(t, tier, true));
                write(ab.resolve("equipment/" + key + ".json"), "{\"layers\":{\"humanoid\":[{\"texture\":\"abyssal:" + key
                        + "\"}],\"humanoid_leggings\":[{\"texture\":\"abyssal:" + key + "\"}]}}");
                YAML.append("  - {name: \"").append(t.name()).append(' ').append(ROMAN[tier - 1]).append("\", material: ").append(mats[ti / 5])
                        .append(", color: \"").append(t.chat()).append("\", model: ").append(key).append("}\n");
            }
        }
        Files.writeString(root.resolve("atlantis/sets.yml"), YAML.toString(), StandardCharsets.UTF_8);
        System.out.println("Atlantic armor: " + THEMES.size() + " themes x 4 tiers, " + total + " hat elements (largest " + maxKey + " " + maxEls + "), "
                + CELLS.size() + " palette cells");
        if (preview != null) Preview.render(preview, pal);
    }

    // ================================================================ preview (dev only)
    static final class Preview {
        record Quad(double[][] p, double[] n, BufferedImage tex, double[][] uv, boolean glow) {}

        static Quad q(double[][] p, double[] n, BufferedImage tex, double[][] uv, boolean glow) { return new Quad(p, n, tex, uv, glow); }

        static void elementQuads(List<Quad> out, List<El> els, BufferedImage pal, double scale, double[] off) {
            for (El e : els) {
                int ci = IDX.get(e.cell);
                double u0 = (ci % 16) * 8 + 1, v0 = (ci / 16) * 8 + 1;
                double[][] uv = {{u0, v0}, {u0 + 6, v0}, {u0 + 6, v0 + 6}, {u0, v0 + 6}};
                double[][] R = rotM(e.axis, e.ang);
                double x0 = e.x0, y0 = e.y0, z0 = e.z0, x1 = e.x1, y1 = e.y1, z1 = e.z1;
                double[][][] faces = {
                        {{x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {x1, y0, z0}}, {{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {x1, y0, z1}},
                        {{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}}, {{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}},
                        {{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}}, {{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}}};
                double[][] ns = {{0, 0, -1}, {1, 0, 0}, {0, 0, 1}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
                for (int f = 0; f < 6; f++) {
                    double[][] pts = new double[4][];
                    for (int k = 0; k < 4; k++) {
                        double[] a = faces[f][k];
                        double[] r = ap(R, new double[]{a[0] - e.ox, a[1] - e.oy, a[2] - e.oz});
                        pts[k] = new double[]{(r[0] + e.ox - 8) * scale + off[0], (r[1] + e.oy - 8) * scale + off[1], (r[2] + e.oz - 8) * scale + off[2]};
                    }
                    out.add(q(pts, ap(R, ns[f]), pal, uv, CELLS.get(ci).glow()));
                }
            }
        }

        /** a Minecraft-style textured cuboid (front = -z), texture layout from (u,v) with w,h,d */
        static void cuboid(List<Quad> out, double x0, double y0, double z0, double x1, double y1, double z1, BufferedImage tex, int u, int v, int w, int h, int d) {
            add(out, new double[][]{{x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {x1, y0, z0}}, new double[]{0, 0, -1}, tex, u + d, v + d, w, h);
            add(out, new double[][]{{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}}, new double[]{0, 0, 1}, tex, u + 2 * d + w, v + d, w, h);
            add(out, new double[][]{{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {x1, y0, z1}}, new double[]{1, 0, 0}, tex, u, v + d, d, h);
            add(out, new double[][]{{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}}, new double[]{-1, 0, 0}, tex, u + d + w, v + d, d, h);
            add(out, new double[][]{{x1, y1, z1}, {x0, y1, z1}, {x0, y1, z0}, {x1, y1, z0}}, new double[]{0, 1, 0}, tex, u + d, v, w, d);
            add(out, new double[][]{{x1, y0, z0}, {x0, y0, z0}, {x0, y0, z1}, {x1, y0, z1}}, new double[]{0, -1, 0}, tex, u + d + w, v, w, d);
        }

        static void add(List<Quad> out, double[][] p, double[] n, BufferedImage tex, double tu, double tv, double tw, double th) {
            out.add(q(p, n, tex, new double[][]{{tu, tv}, {tu + tw, tv}, {tu + tw, tv + th}, {tu, tv + th}}, false));
        }

        static BufferedImage solid(int rgb) {
            BufferedImage b = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) b.setRGB(x, y, 0xFF000000 | shade(rgb, (hash(x, y, 5) - 0.5) * 0.08));
            return b;
        }

        static void raster(List<Quad> qs, BufferedImage out, int ox, int oy, int W, int H, double yaw, double pitch, double ppu, double[] center) {
            double[] zb = new double[W * H];
            java.util.Arrays.fill(zb, Double.NEGATIVE_INFINITY);
            double[][] M = mul(rotM(0, pitch), rotM(1, yaw));
            double[] L = {-0.35, 0.8, 0.5};
            double ll = Math.sqrt(L[0] * L[0] + L[1] * L[1] + L[2] * L[2]);
            for (Quad qd : qs) {
                double[] n = ap(M, qd.n());
                if (n[2] <= 1e-4) continue;
                double sh = qd.glow() ? 1.0 : 0.5 + 0.5 * Math.max(0, (qd.n()[0] * L[0] + qd.n()[1] * L[1] + qd.n()[2] * L[2]) / ll);
                double[][] s = new double[4][];
                for (int k = 0; k < 4; k++) {
                    double[] p = ap(M, new double[]{qd.p()[k][0] - center[0], qd.p()[k][1] - center[1], qd.p()[k][2] - center[2]});
                    s[k] = new double[]{W / 2.0 + p[0] * ppu, H / 2.0 - p[1] * ppu, p[2]};
                }
                tri(s[0], s[1], s[2], qd.uv()[0], qd.uv()[1], qd.uv()[2], qd.tex(), sh, out, ox, oy, W, H, zb);
                tri(s[0], s[2], s[3], qd.uv()[0], qd.uv()[2], qd.uv()[3], qd.tex(), sh, out, ox, oy, W, H, zb);
            }
        }

        static void tri(double[] a, double[] b, double[] c, double[] ta, double[] tb, double[] tc, BufferedImage tex, double sh,
                        BufferedImage out, int ox, int oy, int W, int H, double[] zb) {
            double area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
            if (Math.abs(area) < 1e-9) return;
            int minx = Math.max(0, (int) Math.floor(Math.min(a[0], Math.min(b[0], c[0]))));
            int maxx = Math.min(W - 1, (int) Math.ceil(Math.max(a[0], Math.max(b[0], c[0]))));
            int miny = Math.max(0, (int) Math.floor(Math.min(a[1], Math.min(b[1], c[1]))));
            int maxy = Math.min(H - 1, (int) Math.ceil(Math.max(a[1], Math.max(b[1], c[1]))));
            for (int y = miny; y <= maxy; y++) for (int x = minx; x <= maxx; x++) {
                double X0 = x + 0.5, Y0 = y + 0.5;
                double w0 = ((b[0] - X0) * (c[1] - Y0) - (b[1] - Y0) * (c[0] - X0)) / area;
                double w1 = ((c[0] - X0) * (a[1] - Y0) - (c[1] - Y0) * (a[0] - X0)) / area;
                double w2 = 1 - w0 - w1;
                if (w0 < -1e-6 || w1 < -1e-6 || w2 < -1e-6) continue;
                double z = w0 * a[2] + w1 * b[2] + w2 * c[2];
                int i = y * W + x;
                if (z <= zb[i]) continue;
                double uu = w0 * ta[0] + w1 * tb[0] + w2 * tc[0], vv = w0 * ta[1] + w1 * tb[1] + w2 * tc[1];
                int tx = Math.min(tex.getWidth() - 1, Math.max(0, (int) uu)), ty = Math.min(tex.getHeight() - 1, Math.max(0, (int) vv));
                int col = tex.getRGB(tx, ty);
                if (((col >>> 24) & 255) < 100) continue;
                zb[i] = z;
                int r = (int) (((col >> 16) & 255) * sh), g = (int) (((col >> 8) & 255) * sh), bl = (int) ((col & 255) * sh);
                out.setRGB(ox + x, oy + y, 0xFF000000 | (r << 16) | (g << 8) | bl);
            }
        }

        static void fill(BufferedImage img, int x, int y, int w, int h, int rgb) {
            for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) img.setRGB(i, j, 0xFF000000 | rgb);
        }

        static void player(List<Quad> qs, Theme t, int tier, BufferedImage pal) {
            BufferedImage skin = solid(0xC69C7A), shirt = solid(0x3F7FBF), pants = solid(0x3B3B6B);
            cuboid(qs, -4, 24, -4, 4, 32, 4, skin, 0, 0, 8, 8, 8);
            cuboid(qs, -4, 12, -2, 4, 24, 2, shirt, 0, 0, 8, 12, 4);
            cuboid(qs, 4, 12, -2, 8, 24, 2, skin, 0, 0, 4, 12, 4);
            cuboid(qs, -8, 12, -2, -4, 24, 2, skin, 0, 0, 4, 12, 4);
            cuboid(qs, 0, 0, -2, 4, 12, 2, pants, 0, 0, 4, 12, 4);
            cuboid(qs, -4, 0, -2, 0, 12, 2, pants, 0, 0, 4, 12, 4);
            BufferedImage l1 = armorLayer(t, tier, false), l2 = armorLayer(t, tier, true);
            cuboid(qs, -4.5, 11.5, -2.5, 4.5, 24.5, 2.5, l2, 16, 16, 8, 12, 4);
            cuboid(qs, 0 - 0.5, -0.5, -2.5, 4.5, 12.5, 2.5, l2, 0, 16, 4, 12, 4);
            cuboid(qs, -4.5, -0.5, -2.5, 0.5, 12.5, 2.5, l2, 0, 16, 4, 12, 4);
            cuboid(qs, -5, 11, -3, 5, 25, 3, l1, 16, 16, 8, 12, 4);
            cuboid(qs, 3, 11, -3, 9, 25, 3, l1, 40, 16, 4, 12, 4);
            cuboid(qs, -9, 11, -3, -3, 25, 3, l1, 40, 16, 4, 12, 4);
            cuboid(qs, -1, -1, -3, 5, 13, 3, l1, 0, 16, 4, 12, 4);
            cuboid(qs, -5, -1, -3, 1, 13, 3, l1, 0, 16, 4, 12, 4);
            elementQuads(qs, BUILT.get("atl_" + t.key() + "_" + tier), pal, 0.625, new double[]{0, 28, 0});
        }

        static void render(Path dir, BufferedImage pal) throws IOException {
            Files.createDirectories(dir);
            int CW = 230, CH = 330, HW = 300;
            int perSheet = 5;
            for (int s = 0; s * perSheet < THEMES.size(); s++) {
                int n = Math.min(perSheet, THEMES.size() - s * perSheet);
                BufferedImage img = new BufferedImage(CW * 4 + HW * 2, CH * n, BufferedImage.TYPE_INT_ARGB);
                fill(img, 0, 0, img.getWidth(), img.getHeight(), 0x2A3440);
                for (int i = 0; i < n; i++) {
                    Theme t = THEMES.get(s * perSheet + i);
                    for (int tier = 1; tier <= 4; tier++) {
                        List<Quad> qs = new ArrayList<>();
                        player(qs, t, tier, pal);
                        fill(img, (tier - 1) * CW + 2, i * CH + 2, CW - 4, CH - 4, tier % 2 == 0 ? 0x34404E : 0x2E3946);
                        raster(qs, img, (tier - 1) * CW, i * CH, CW, CH, 205, 12, 5.6, new double[]{0, 21, 0});
                    }
                    for (int v = 0; v < 2; v++) {
                        List<Quad> qs = new ArrayList<>();
                        elementQuads(qs, BUILT.get("atl_" + t.key() + "_" + (v == 0 ? 1 : 4)), pal, 1.0, new double[]{0, 0, 0});
                        fill(img, 4 * CW + v * HW + 2, i * CH + 2, HW - 4, CH - 4, 0x4A5A6A);
                        raster(qs, img, 4 * CW + v * HW, i * CH, HW, CH, v == 0 ? 215 : 30, v == 0 ? 18 : 22, 8.0, new double[]{0, 7, 0});
                    }
                }
                ImageIO.write(img, "png", dir.resolve("sheet" + (s + 1) + ".png").toFile());
            }
            // icons sheet: every set's 3 icons + the hat in its inventory pose
            int cols = 8, cell = 4 * 16 * 4 + 20;
            BufferedImage ic = new BufferedImage(cols * cell, ((THEMES.size() * 4 + cols - 1) / cols) * 72, BufferedImage.TYPE_INT_ARGB);
            fill(ic, 0, 0, ic.getWidth(), ic.getHeight(), 0x8B8B8B);
            int idx = 0;
            for (Theme t : THEMES) for (int tier = 1; tier <= 4; tier++) {
                int bx = (idx % cols) * cell, by = (idx / cols) * 72;
                List<Quad> qs = new ArrayList<>();
                elementQuads(qs, BUILT.get("atl_" + t.key() + "_" + tier), pal, 1.0, new double[]{0, 0, 0});
                guiRender(qs, ic, bx, by + 4, 64, DISPLAY.get("atl_" + t.key() + "_" + tier));
                String[][] m = {CHEST, LEGS, BOOTS};
                for (int p = 0; p < 3; p++) {
                    BufferedImage icon = icon(t, tier, m[p]);
                    for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                        int c = icon.getRGB(x, y);
                        if (((c >>> 24) & 255) > 0) fill(ic, bx + 68 + p * 64 + x * 4, by + 4 + y * 4, 4, 4, c & 0xFFFFFF);
                    }
                }
                idx++;
            }
            ImageIO.write(ic, "png", dir.resolve("icons.png").toFile());
        }

        /** draws a hat the way the inventory does, from its "gui" display transform (64px slot) */
        static void guiRender(List<Quad> qs, BufferedImage img, int ox, int oy, int S, String disp) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"gui\":\\{\"rotation\":\\[([^\\]]+)\\],\"translation\":\\[([^\\]]+)\\],\"scale\":\\[([^\\]]+)\\]").matcher(disp);
            if (!m.find()) return;
            double[] rot = parse(m.group(1)), tr = parse(m.group(2)), sc = parse(m.group(3));
            double[][] M = mat(rot[0], rot[1], rot[2]);
            List<Quad> moved = new ArrayList<>();
            for (Quad qd : qs) {
                double[][] p = new double[4][];
                for (int k = 0; k < 4; k++) {
                    double[] r = ap(M, new double[]{qd.p()[k][0] * sc[0], qd.p()[k][1] * sc[1], qd.p()[k][2] * sc[2]});
                    p[k] = new double[]{r[0] + tr[0], r[1] + tr[1], r[2] + tr[2]};
                }
                moved.add(q(p, ap(M, qd.n()), qd.tex(), qd.uv(), qd.glow()));
            }
            fill(img, ox, oy, S, S, 0x6E6E6E);
            raster(moved, img, ox, oy, S, S, 0, 0, S / 16.0, new double[]{0, 0, 0});
        }

        static double[] parse(String s) {
            String[] a = s.split(",");
            return new double[]{Double.parseDouble(a[0]), Double.parseDouble(a[1]), Double.parseDouble(a[2])};
        }
    }
}
