package com.ascendinggens.art;

import java.awt.*;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Entry point of the original-art pipeline (gradlew art). Writes into resourcepack/pack/assets/ascending and, with
 * --preview, large inspection sheets into build/art-preview.
 */
public final class ArtMain {

    public static final Path PACK = Path.of("resourcepack/pack/assets/ascending");
    public static final Path PREVIEW = Path.of("build/art-preview");

    public static void main(String[] args) throws Exception {
        boolean preview = Arrays.asList(args).contains("--preview");
        if (preview) {
            typefaceSpecimen();
            logoPreview();
            RealmEmblems.sheet().save(PREVIEW.resolve("realm_emblems.png"));
            System.out.println("preview: realm_emblems.png");
        }
    }

    /** The full logo on charcoal and on a light background, to judge it in both contexts. */
    static void logoPreview() throws Exception {
        Layer logo = Logo.full(1600, 1400);
        Layer dark = new Layer(1600, 1400);
        Materials.lacquer(dark, new Rectangle(0, 0, 1600, 1400), Pal.CHARCOAL_RAISED, Pal.CHARCOAL_DEEP, 2);
        dark.draw(logo);
        dark.save(PREVIEW.resolve("logo.png"));
        logo.save(PREVIEW.resolve("logo_transparent.png"));
        System.out.println("preview: logo.png");
    }

    /** All glyphs of the typeface, large, in engraved gold on charcoal, plus small sizes to judge legibility. */
    static void typefaceSpecimen() throws Exception {
        String[] lines = {"ABCDEFGHIJKLM", "NOPQRSTUVWXYZ", "0123456789 -·.,'!:/", "ASCENDING GENS", "FROM MORTAL TO DIVINE"};
        int w = 1700, h = 1200;
        Layer l = new Layer(w, h);
        Materials.lacquer(l, new Rectangle(0, 0, w, h), Pal.CHARCOAL_RAISED, Pal.CHARCOAL_DEEP, 1);
        double y = 150;
        for (int i = 0; i < 3; i++) {
            Shape s = Typeface.text(lines[i], 60, y, 110, 1.4);
            Materials.metal(l, s, Materials.GOLD, 2.5, 3, 6);
            y += 170;
        }
        Shape title = Typeface.text(lines[3], 60, y + 30, 90, 2.2);
        Materials.metal(l, title, Materials.JADE, 2.5, 3, 6);
        y += 170;
        double[] small = {28, 18, 12, 9};
        for (double cap : small) {
            Shape s = Typeface.text(lines[4], 60, y, cap, 2.0);
            Materials.metal(l, s, Materials.GOLD, Math.max(0.6, cap / 20), Math.max(0.5, cap / 14), cap / 8);
            Shape iv = Typeface.text(lines[4], 900, y, cap, 2.0);
            l.fill(iv, Pal.IVORY);
            y += cap + 34;
        }
        l.save(PREVIEW.resolve("typeface.png"));
        System.out.println("preview: typeface.png");
    }
}
