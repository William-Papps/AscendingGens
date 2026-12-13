import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 20B: every pet's 3D model (abyssal:pet/<id>, what follows you around), its menu icon (abyssal:pet/<id>_icon),
 * the 18 egg icons (abyssal:egg/<id> and _locked) and the Dragon Egg at the lake (abyssal:dragon_egg).
 * Reads the plugin's pets.yml so the list of pets always matches; Huge pets are their egg's Mythic pet wearing a crown.
 * Also writes src/main/resources/pet-looks.yml (how each pet moves and how big its model is) for the plugin.
 * The looks themselves are in Designs.java (built from Kit.java and Vox.java in this folder).
 *
 * Run by resourcepack/build-pack.ps1:  java PetGen.java <pack work dir> <resourcepack dir> [--preview <dir>] [--only <id>]
 */
public class PetGen extends Designs {

    // ================================================================ pets.yml
    record PetInfo(String id, String name, String rarity) {}
    record EggInfo(String id, String name, int color, List<PetInfo> pets) {}

    static List<EggInfo> readEggs(Path file) throws Exception {
        List<EggInfo> out = new ArrayList<>();
        Pattern eggLine = Pattern.compile("^  ([a-z0-9_]+):\\s*$"), nameLine = Pattern.compile("^    name: \"([^\"]+)\""),
                colorLine = Pattern.compile("^    color: \"#([0-9A-Fa-f]{6})\""),
                petLine = Pattern.compile("^      ([a-z0-9_]+): \\{name: \"([^\"]+)\", rarity: ([A-Z]+)");
        boolean inEggs = false;
        String id = null, name = null; int color = 0; List<PetInfo> pets = null;
        for (String line : Files.readAllLines(file)) {
            if (line.startsWith("eggs:")) { inEggs = true; continue; }
            if (!inEggs) continue;
            if (!line.isEmpty() && !line.startsWith(" ") && !line.startsWith("#")) break;
            Matcher m;
            if ((m = eggLine.matcher(line)).matches()) {
                if (id != null) out.add(new EggInfo(id, name, color, pets));
                id = m.group(1); name = id; color = 0x888888; pets = new ArrayList<>();
            } else if ((m = nameLine.matcher(line)).find()) name = m.group(1);
            else if ((m = colorLine.matcher(line)).find()) color = Integer.parseInt(m.group(1), 16);
            else if ((m = petLine.matcher(line)).find() && pets != null) pets.add(new PetInfo(m.group(1), m.group(2), m.group(3)));
        }
        if (id != null) out.add(new EggInfo(id, name, color, pets));
        return out;
    }

    // ================================================================ output
    /** GUI view fitted to the model; fixed (what the follower ItemDisplay uses) is the model as built. */
    static String display(double[] cam) {
        int[] b = bounds();
        double cx = (b[0] + b[3]) / 2.0 * 0.5 + 8, cy = (b[1] + b[4]) / 2.0 * 0.5 + 8, cz = (b[2] + b[5]) / 2.0 * 0.5 + 8;
        double ext = Math.max(b[3] - b[0], Math.max(b[4] - b[1], b[5] - b[2])) * 0.5;
        double s = Math.min(1.6, 15.0 / ext);
        double[][] m = mm(rotX(20), rotY(215));
        double[] t = ap(m, v((cx - 8) * s, (cy - 8) * s, (cz - 8) * s));
        double g = Math.min(0.8, 8.0 / ext);
        return "\"gui\":{\"rotation\":[20,215,0],\"translation\":[" + f(clamp(-t[0], -80, 80)) + "," + f(clamp(-t[1], -80, 80)) + "," + f(clamp(-t[2], -80, 80)) + "],\"scale\":[" + f(s) + "," + f(s) + "," + f(s) + "]},"
                + "\"fixed\":{\"rotation\":[0,0,0],\"translation\":[0,0,0],\"scale\":[1,1,1]},"
                + "\"ground\":{\"rotation\":[0,0,0],\"translation\":[0,2,0],\"scale\":[" + f(g) + "," + f(g) + "," + f(g) + "]},"
                + "\"head\":{\"rotation\":[0,180,0],\"translation\":[0,8,0],\"scale\":[1,1,1]},"
                + "\"thirdperson_righthand\":{\"rotation\":[0,180,0],\"translation\":[0,2,1],\"scale\":[" + f(g * 0.8) + "," + f(g * 0.8) + "," + f(g * 0.8) + "]},"
                + "\"thirdperson_lefthand\":{\"rotation\":[0,180,0],\"translation\":[0,2,1],\"scale\":[" + f(g * 0.8) + "," + f(g * 0.8) + "," + f(g * 0.8) + "]},"
                + "\"firstperson_righthand\":{\"rotation\":[0,200,0],\"translation\":[0,2,0],\"scale\":[" + f(g * 0.8) + "," + f(g * 0.8) + "," + f(g * 0.8) + "]},"
                + "\"firstperson_lefthand\":{\"rotation\":[0,160,0],\"translation\":[0,2,0],\"scale\":[" + f(g * 0.8) + "," + f(g * 0.8) + "," + f(g * 0.8) + "]}";
    }
    /** Same as a vanilla block item (the Dragon Egg replaces one, so it keeps the block's sizes). */
    static final String BLOCK_DISPLAY = "\"gui\":{\"rotation\":[30,225,0],\"translation\":[0,0,0],\"scale\":[0.625,0.625,0.625]},"
            + "\"fixed\":{\"rotation\":[0,0,0],\"translation\":[0,0,0],\"scale\":[0.5,0.5,0.5]},"
            + "\"ground\":{\"rotation\":[0,0,0],\"translation\":[0,3,0],\"scale\":[0.25,0.25,0.25]},"
            + "\"head\":{\"rotation\":[0,0,0],\"translation\":[0,0,0],\"scale\":[1,1,1]},"
            + "\"thirdperson_righthand\":{\"rotation\":[75,45,0],\"translation\":[0,2.5,0],\"scale\":[0.375,0.375,0.375]},"
            + "\"thirdperson_lefthand\":{\"rotation\":[75,45,0],\"translation\":[0,2.5,0],\"scale\":[0.375,0.375,0.375]},"
            + "\"firstperson_righthand\":{\"rotation\":[0,45,0],\"translation\":[0,0,0],\"scale\":[0.4,0.4,0.4]},"
            + "\"firstperson_lefthand\":{\"rotation\":[0,225,0],\"translation\":[0,0,0],\"scale\":[0.4,0.4,0.4]}";

    static double[][] rotX(double d) { double a = Math.toRadians(d); return new double[][]{{1, 0, 0}, {0, Math.cos(a), -Math.sin(a)}, {0, Math.sin(a), Math.cos(a)}}; }
    static double[][] rotY(double d) { double a = Math.toRadians(d); return new double[][]{{Math.cos(a), 0, Math.sin(a)}, {0, 1, 0}, {-Math.sin(a), 0, Math.cos(a)}}; }

    static Model writeModel(Path ab, String key, String display) throws Exception {
        Model m = model(0.5, v(0, 0, 0));
        png(ab.resolve("textures/item/" + key + ".png"), m.tex());
        write(ab.resolve("models/item/" + key + ".json"), "{\"textures\":{\"t\":\"abyssal:item/" + key + "\",\"particle\":\"abyssal:item/" + key
                + "\"},\"gui_light\":\"side\",\"display\":{" + display + "},\"elements\":[" + m.elements() + "]}");
        write(ab.resolve("items/" + key + ".json"), "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"abyssal:item/" + key + "\"}}");
        return m;
    }

    static void writeFlat(Path ab, String key, BufferedImage img) throws Exception {
        png(ab.resolve("textures/item/" + key + ".png"), img);
        write(ab.resolve("models/item/" + key + ".json"), "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"abyssal:item/" + key + "\"}}");
        write(ab.resolve("items/" + key + ".json"), "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"abyssal:item/" + key + "\"}}");
    }

    record Cell(String label, BufferedImage main, BufferedImage alt) {}

    public static void main(String[] args) throws Exception {
        Path work = Path.of(args[0]), root = Path.of(args[1]);
        // 2026-12-14: the pets' models, icons and pet-looks.yml now come from art/assets/pets.py (original 3D models
        // that match the pets' names); this generator then only makes the egg icons and the Dragon Egg.
        boolean artPets = Files.exists(root.toAbsolutePath().getParent().resolve("art/assets/pets/order.txt"));
        if (artPets) {
            // eggs and the Dragon Egg come from art/assets/eggs.py too: nothing left for this generator to make
            System.out.println("PetGen: pets, eggs and the Dragon Egg come from art/assets/pets.py and eggs.py - skipped");
            return;
        }
        Path project = root.toAbsolutePath().getParent();
        Path preview = null;
        String only = null;
        for (int i = 2; i + 1 < args.length; i++) {
            if (args[i].equals("--preview")) preview = Path.of(args[i + 1]);
            if (args[i].equals("--only")) only = args[i + 1];
        }
        designs();
        List<EggInfo> eggs = readEggs(project.resolve("src/main/resources/pets.yml"));
        Path ab = work.resolve("assets/abyssal");
        StringBuilder looks = new StringBuilder();
        looks.append("# Made by resourcepack/pets/PetGen.java together with the resource pack - don't edit by hand.\n")
                .append("# How each pet's 3D model moves (swim / fly / hover float next to you, walk stays on the ground) and its size in blocks\n")
                .append("# at scale 1: top / bottom = highest and lowest point above / below the model's anchor, length = its biggest side.\n")
                .append("pets:\n");
        int total = 0, maxBoxes = 0, count = 0;
        String maxId = "";
        List<String> missing = new ArrayList<>();
        List<List<Cell>> rows = new ArrayList<>();
        List<Cell> eggCells = new ArrayList<>();
        for (EggInfo egg : eggs) {
            String mythic = null;
            for (PetInfo p : egg.pets()) if (p.rarity().equals("MYTHIC")) mythic = p.id();
            List<Cell> row = new ArrayList<>();
            for (PetInfo p : egg.pets()) {
                boolean huge = p.rarity().equals("HUGE");
                String base = huge && mythic != null ? mythic : p.id();
                if (only != null && !only.equals(p.id()) && !only.equals(egg.id())) continue;
                if (artPets) continue;
                Design d = D.get(base);
                clear(p.id());
                double[] top;
                if (d == null) {
                    missing.add(p.id());
                    fill(E(0, 0, 0, 8, 8, 8), egg.color());
                    eyes(v(3, 1.5, -7), 1.4, v(0.3, 0, -1));
                    top = v(0, 8, 0);
                    d = new Design("hover", FRONT, null);
                } else {
                    top = d.build().get();
                }
                if (huge && top != null) crown(add(top, v(0, -0.6, 0)), 1.0);
                grain(0.07);
                int[] b = bounds();
                boolean anyGlow = false;
                for (int i = 0; i < V.length; i++) if (V[i] != 0 && GL[i]) { anyGlow = true; break; }
                Model m = writeModel(ab, "pet/" + p.id(), display(d.cam()));
                total += m.boxes();
                count++;
                if (m.boxes() > maxBoxes) { maxBoxes = m.boxes(); maxId = p.id(); }
                BufferedImage icon = icon(64, d.cam(), 3);
                writeFlat(ab, "pet/" + p.id() + "_icon", icon);
                double len = Math.max(b[3] - b[0], Math.max(b[4] - b[1], b[5] - b[2])) * 0.5 / 16;
                looks.append("  ").append(p.id()).append(": {move: ").append(d.move()).append(", top: ").append(f(b[4] * 0.5 / 16)).append(", bottom: ")
                        .append(f(b[1] * 0.5 / 16)).append(", length: ").append(f(len)).append(", glow: ").append(anyGlow).append("}\n");
                if (preview != null) {
                    double[] alt = v(0.75, 0.45, 0.5);
                    row.add(new Cell(p.name() + " (" + m.boxes() + "b " + m.tex().getWidth() + "px)", icon, icon(64, alt, 2)));
                }
            }
            if (!row.isEmpty()) rows.add(row);
            // the egg's own icon
            if (only != null && !only.equals(egg.id()) && !only.equals("eggs")) continue;
            EggLook look = EGGS.getOrDefault(egg.id(), new EggLook(egg.color(), sh(egg.color(), 0.7), WHITE, "spots", false));
            clear("egg " + egg.id());
            eggShape(look, Math.abs(egg.id().hashCode() % 1000));
            grain(0.05);
            BufferedImage eggIcon = icon(64, v(-0.35, 0.22, -0.9), 3);
            writeFlat(ab, "egg/" + egg.id(), eggIcon);
            BufferedImage lockedIcon = locked(eggIcon);
            writeFlat(ab, "egg/" + egg.id() + "_locked", lockedIcon);
            if (preview != null) eggCells.add(new Cell(egg.name(), eggIcon, lockedIcon));
        }
        // the Dragon Egg on the podium
        if (only == null || only.equals("eggs") || only.equals("dragon_egg")) {
            clear("dragon_egg");
            dragonEgg();
            grain(0.05);
            Model m = writeModel(ab, "dragon_egg", BLOCK_DISPLAY);
            if (preview != null) eggCells.add(new Cell("Dragon Egg (" + m.boxes() + "b)", icon(64, v(-0.6, 0.35, -0.72), 3), icon(64, v(0.7, 0.2, 0.7), 2)));
        }
        // 23B: one 3D block fish per fishing rarity (abyssal:fish/<rarity>), jumping out of the water on a catch
        List<Cell> fishCells = new ArrayList<>();
        if (only == null || only.equals("fish")) {
            for (String r : List.of("common", "uncommon", "rare", "epic", "legendary", "mythic", "divine", "secret")) {
                clear("fish " + r);
                rarityFish(r);
                grain(0.05);
                Model m = writeModel(ab, "fish/" + r, display(SIDE));
                if (preview != null) fishCells.add(new Cell(r + " (" + m.boxes() + "b)", icon(64, SIDE, 3), icon(64, v(0.75, 0.45, 0.5), 2)));
            }
            System.out.println("Fish: 8 rarity models (abyssal:fish/<rarity>)");
        }
        if (preview != null && !fishCells.isEmpty()) sheets(preview, "fish", List.of(fishCells), 6);
        // the eggs that have icons in this pack (an egg added to pets.yml later keeps its vanilla item)
        looks.append("eggs: [");
        for (int i = 0; i < eggs.size(); i++) looks.append(i == 0 ? "" : ", ").append(eggs.get(i).id());
        looks.append("]\n");
        if (only == null && !artPets) Files.writeString(project.resolve("src/main/resources/pet-looks.yml"), looks.toString());
        System.out.println("Pets: " + count + " models (" + total + " boxes, most " + maxId + " " + maxBoxes + ")"
                + (missing.isEmpty() ? "" : ", no design yet: " + String.join(", ", missing)));
        if (preview != null) {
            sheets(preview, "pets", rows, 6);
            List<List<Cell>> eggRows = new ArrayList<>();
            for (int i = 0; i < eggCells.size(); i += 7) eggRows.add(eggCells.subList(i, Math.min(eggCells.size(), i + 7)));
            if (!eggRows.isEmpty()) sheets(preview, "eggs", eggRows, 6);
        }
    }

    /** 23B: the fish for each fishing rarity: plainer for Common, more colour, fins and glow up to Secret. */
    static void rarityFish(String rarity) {
        switch (rarity) {
            case "common" -> {
                fish(28, 11, 8, 0x8C8A58, 0xEFE8D2, 0xA19A6A, 0, true);
                paint(behind(-13), over(spots(c(0), 0x5F5B37, 1.6, 0.7, 3), 0.5));
            }
            case "uncommon" -> {
                fish(28, 12, 8, 0x5E8C3A, 0xE8EFC8, 0xE07A2E, 1, true);
                paint(E(0, 0.5, -1, 5, 6, 12), over(bands(c(0), 0x2F4A1E, 2, -9, 5, 1.6), -1));
            }
            case "rare" -> {
                fish(26, 14, 7, 0x1E63D6, 0x4FA3FF, 0xFFD23F, 2, true);
                line2(v(3.4, 2.5, -7), v(3.2, -1, 5), 0x0B1F4D);
                line2(v(-3.4, 2.5, -7), v(-3.2, -1, 5), 0x0B1F4D);
            }
            case "epic" -> {
                fish(26, 12, 7, 0x8E24AA, 0xE1BEE7, 0xD500F9, 3, true);
                paint(E(0, 0, -2, 5, 7, 11), speck(c(0), 0xF8BBD0, 0.07, 5));
            }
            case "legendary" -> {
                fish(30, 11, 8, GOLD, 0xFFF3C4, 0xFFB300, 3, true);
                paint(E(0, 1, -2, 5, 6, 13), over(spots(c(0), 0xE53935, 2.2, 0.68, 11), 0));
                line2(v(1.2, -2.5, -15), v(3.5, -5.5, -17), GOLD_D);
                line2(v(-1.2, -2.5, -15), v(-3.5, -5.5, -17), GOLD_D);
            }
            case "mythic" -> {
                double[] top = fish(32, 12, 8, 0xC62828, 0xFFCDD2, 0xFF6D00, 2, true);
                glow = true;
                paint(E(0, 0, -2, 5, 7, 14), speck(c(0), 0xFFAB40, 0.05, 9));
                eyes(v(2.4, 1.2, -12), 1.3, v(1, 0.15, -0.3), 0xFFEA00, 0xFFFFFF);
                glow = false;
                for (int i = 0; i < 4; i++) under(T(v(0, 4.5, -8 + i * 3), v(0, 8, -7 + i * 3), v(0, 4.5, -6 + i * 3), 1.2), 0x7F0000);
            }
            case "divine" -> {
                double[] top = fish(24, 18, 6, 0xF5FAFF, 0xFFFFFF, 0x80DEEA, 2, true);
                glow = true;
                paint(behind(5), c(0xB2FFFF));
                fill(minus(E(0, 12, -6, 5, 0.9, 5), E(0, 12, -6, 3.6, 2, 3.6)), GOLD);
                glow = false;
                paint(E(0, 0, -2, 4, 8, 9), over(bands(c(0), 0xE0F7FA, 2, -7, 4, 1.2), -4));
            }
            default -> { // secret
                fish(30, 12, 8, 0x12001F, 0x2A0A3D, 0x6A1B9A, 0, true);
                glow = true;
                paint(E(0, 0, 0, 6, 8, 16), speck(c(0), 0xFF40FF, 0.06, 7));
                paint(E(0, 0, 0, 6, 8, 16), speck(c(0), 0x40C4FF, 0.03, 13));
                eyes(v(2.4, 1.1, -11), 1.4, v(1, 0.15, -0.3), 0xFF00E5, 0xFFFFFF);
                glow = false;
            }
        }
    }

    /** Grey, darker, with a padlock. */
    static BufferedImage locked(BufferedImage src) {
        int s = src.getWidth();
        BufferedImage out = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < s; y++) for (int x = 0; x < s; x++) {
            int c = src.getRGB(x, y);
            if ((c >>> 24) == 0) continue;
            int l = (int) (0.3 * r(c) + 0.55 * g(c) + 0.15 * b(c));
            out.setRGB(x, y, 0xFF000000 | rgb(l * 0.55 + 14, l * 0.55 + 14, l * 0.6 + 20));
        }
        String[] lock = {
                "....KKKKKK....",
                "...KSSSSSSK...",
                "..KSKKKKKKSK..",
                "..KSK....KSK..",
                "..KSK....KSK..",
                "KKKKKKKKKKKKKK",
                "KGGGGGGGGGGGGK",
                "KGYYYYYYYYYYGK",
                "KGYYYYKKYYYYGK",
                "KGYYYYKKYYYYGK",
                "KGYYYYYKYYYYGK",
                "KGYYYYYYYYYYGK",
                "KGGGGGGGGGGGGK",
                "KKKKKKKKKKKKKK"};
        int sc = 2, ox = s - lock[0].length() * sc - 2, oy = s - lock.length * sc - 2;
        for (int y = 0; y < lock.length; y++) for (int x = 0; x < lock[y].length(); x++) {
            int col = switch (lock[y].charAt(x)) { case 'K' -> 0x1A1410; case 'S' -> 0xB8BEC8; case 'G' -> 0xC98A12; case 'Y' -> 0xFFC83D; default -> -1; };
            if (col < 0) continue;
            for (int a = 0; a < sc; a++) for (int b = 0; b < sc; b++) out.setRGB(ox + x * sc + a, oy + y * sc + b, 0xFF000000 | col);
        }
        return out;
    }

    static void sheets(Path dir, String name, List<List<Cell>> rows, int per) throws Exception {
        Files.createDirectories(dir);
        int cw = 200, ch = 150;
        for (int sheet = 0; sheet * per < rows.size(); sheet++) {
            List<List<Cell>> part = rows.subList(sheet * per, Math.min(rows.size(), (sheet + 1) * per));
            int cols = part.stream().mapToInt(List::size).max().orElse(1);
            BufferedImage img = new BufferedImage(cols * cw, part.size() * ch, BufferedImage.TYPE_INT_RGB);
            Graphics2D gr = img.createGraphics();
            gr.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            gr.setColor(new Color(0x2B2D36));
            gr.fillRect(0, 0, img.getWidth(), img.getHeight());
            gr.setFont(new Font("SansSerif", Font.PLAIN, 11));
            for (int r = 0; r < part.size(); r++) for (int c = 0; c < part.get(r).size(); c++) {
                Cell cell = part.get(r).get(c);
                int x = c * cw, y = r * ch;
                gr.setColor(new Color(0x8B8B8B));
                gr.fillRect(x + 4, y + 4, 128, 128);
                gr.drawImage(cell.main(), x + 4, y + 4, 128, 128, null);
                gr.setColor(new Color(0x3A3C48));
                gr.fillRect(x + 134, y + 4, 64, 64);
                gr.drawImage(cell.alt(), x + 134, y + 4, 64, 64, null);
                gr.setColor(Color.WHITE);
                gr.drawString(cell.label(), x + 4, y + 145);
            }
            gr.dispose();
            javax.imageio.ImageIO.write(img, "png", dir.resolve(name + (sheet + 1) + ".png").toFile());
        }
    }
}
