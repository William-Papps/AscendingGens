package com.ascendinggens.art;

import java.awt.*;
import java.awt.geom.*;

/**
 * The nine cultivation-realm emblems. Each is a medallion with its own symbol and colour, and the frame grows more
 * precious with the realm: stone and bronze for Mortal, jade, then gold with beads, then filigree and gems, and finally
 * a double ring with a living halo for Divinity.
 */
public final class RealmEmblems {
    private RealmEmblems() {}

    public static final String[] KEYS = {"mortal", "qi_awakening", "foundation_establishment", "core_formation",
            "nascent_soul", "spirit_ascension", "immortal", "celestial_sovereign", "divinity"};

    /** realm accent colours (docs/ART_DIRECTION.md, "Realm colours") */
    static final Color[] ACCENT = {Pal.rgb(0xC9C2B0), Pal.JADE_LIGHT, Pal.JADE, Pal.GOLD, Pal.GOLD_LIGHT,
            Pal.rgb(0xC9A8FF), Pal.CELESTIAL, Pal.rgb(0x8E5CFF), Pal.DIVINE};

    public static void emblem(Layer l, double cx, double cy, double R, int tier) {
        Color acc = ACCENT[tier];
        int W = l.w, H = l.h;
        // halo for the higher realms
        if (tier >= 4) {
            l.draw(Layer.glow(W, H, new Ellipse2D.Double(cx - R, cy - R, 2 * R, 2 * R), acc, R * 0.18, tier >= 7 ? 0.9 : 0.55));
        }
        if (tier == 8) {
            Layer rays = new Layer(W, H);
            rays.fill(Motifs.rays(cx, cy, R * 0.8, R * 1.0, 16, 9, -90), Pal.alpha(Pal.DIVINE, 0.85));
            rays.blur(R * 0.02);
            l.draw(rays);
        }
        // frame
        Materials.Metal frame = tier == 0 ? new Materials.Metal(Pal.rgb(0x2B2620), Pal.rgb(0xC9B08A), Pal.rgb(0xA88A5E),
                Pal.rgb(0x6B5235), Pal.rgb(0xE6D2B0), Pal.rgb(0x4A3A26))
                : tier <= 2 ? Materials.JADE : tier <= 6 ? Materials.GOLD : tier == 7 ? Materials.CELESTIAL : Materials.GOLD;
        double ro = R * (tier == 8 ? 0.86 : 0.92), ri = R * (tier == 8 ? 0.70 : 0.76);
        Area ring = new Area(new Ellipse2D.Double(cx - ro, cy - ro, 2 * ro, 2 * ro));
        ring.subtract(new Area(new Ellipse2D.Double(cx - ri, cy - ri, 2 * ri, 2 * ri)));
        Materials.metal(l, ring, frame, R * 0.02, R * 0.035, R * 0.04);
        if (tier == 7 || tier == 8) {
            // a second, finer gold ring outside
            Area outer = new Area(new Ellipse2D.Double(cx - R * 0.99, cy - R * 0.99, R * 1.98, R * 1.98));
            outer.subtract(new Area(new Ellipse2D.Double(cx - R * 0.93, cy - R * 0.93, R * 1.86, R * 1.86)));
            if (tier == 8) {
                outer = new Area(new Ellipse2D.Double(cx - R * 0.98, cy - R * 0.98, R * 1.96, R * 1.96));
                outer.subtract(new Area(new Ellipse2D.Double(cx - R * 0.9, cy - R * 0.9, R * 1.8, R * 1.8)));
            }
            Materials.metal(l, outer, Materials.GOLD, R * 0.015, R * 0.02, R * 0.02);
        }
        // inner field
        Shape field = new Ellipse2D.Double(cx - ri, cy - ri, 2 * ri, 2 * ri);
        Color f1 = Pal.mix(Pal.CHARCOAL_RAISED, acc, tier == 0 ? 0.12 : 0.22), f2 = Pal.CHARCOAL_DEEP;
        if (tier >= 5) f1 = Pal.mix(Pal.CELESTIAL_NIGHT, acc, 0.25);
        l.fill(field, new RadialGradientPaint(new Point2D.Double(cx, cy - ri * 0.3), (float) (ri * 1.3),
                new float[]{0f, 1f}, new Color[]{f1, f2}));
        if (tier >= 5) {
            Layer st = new Layer(W, H);
            Motifs.stars(st, field, (int) (R * 0.5), 11 + tier, Pal.IVORY);
            l.draw(st, 0, 0, 0.6);
        }
        // inner engraved ring
        l.stroke(new Ellipse2D.Double(cx - ri * 0.9, cy - ri * 0.9, ri * 1.8, ri * 1.8), Pal.alpha(acc, 0.35), (float) (R * 0.012));
        // beads / gems on the frame
        int beads = tier <= 2 ? 0 : tier <= 4 ? 4 : 8;
        double br = (ro + ri) / 2;
        for (int k = 0; k < beads; k++) {
            double a = Math.toRadians(-90 + k * 360.0 / beads + (beads == 4 ? 45 : 0));
            Color g1 = tier >= 6 ? Pal.CELESTIAL_LIGHT : Pal.JADE_LIGHT, g2 = tier >= 6 ? Pal.CELESTIAL : Pal.JADE,
                    g3 = tier >= 6 ? Pal.CELESTIAL_DEEP : Pal.JADE_DARK;
            Materials.gem(l, cx + Math.cos(a) * br, cy + Math.sin(a) * br, R * (beads == 8 && k % 2 == 1 ? 0.045 : 0.065), g1, g2, g3);
        }
        // the symbol
        Layer sym = new Layer(W, H);
        symbol(sym, cx, cy, ri * 0.78, tier);
        l.draw(sym);
    }

    private static void symbol(Layer l, double cx, double cy, double s, int tier) {
        switch (tier) {
            case 0 -> { // Mortal: a seedling rising from a stone
                Shape stone = new Ellipse2D.Double(cx - s * 0.6, cy + s * 0.32, s * 1.2, s * 0.42);
                Materials.metal(l, stone, Materials.IVORY, s * 0.02, s * 0.04, s * 0.04);
                Path2D.Double stalk = new Path2D.Double();
                stalk.moveTo(cx, cy + s * 0.4);
                stalk.quadTo(cx + s * 0.05, cy, cx - s * 0.02, cy - s * 0.35);
                Area plant = new Area(Motifs.stroke(stalk, s * 0.09));
                plant.add(new Area(Motifs.petal(cx - s * 0.02, cy - s * 0.12, s * 0.5, s * 0.22, -55)));
                plant.add(new Area(Motifs.petal(cx, cy - s * 0.25, s * 0.42, s * 0.2, 50)));
                Materials.metal(l, plant, Materials.JADE, s * 0.02, s * 0.03, s * 0.03);
            }
            case 1 -> { // Qi Awakening: a double spiral of qi
                Area q = new Area(Motifs.stroke(Motifs.spiral(cx - s * 0.18, cy, s * 0.5, 1.4, 0, true), s * 0.11));
                q.add(new Area(Motifs.stroke(Motifs.spiral(cx + s * 0.18, cy, s * 0.5, 1.4, 180, true), s * 0.11)));
                l.draw(Layer.glow(l.w, l.h, q, Pal.JADE, s * 0.15, 1.0));
                Materials.metal(l, q, Materials.JADE, s * 0.02, s * 0.025, s * 0.03);
            }
            case 2 -> { // Foundation Establishment: a three-tier foundation altar
                Area alt = new Area();
                double[][] tiers = {{0.9, 0.18, 0.35}, {0.66, 0.16, 0.14}, {0.42, 0.15, -0.05}};
                for (double[] t : tiers) alt.add(new Area(new RoundRectangle2D.Double(cx - s * t[0] / 2, cy + s * t[2], s * t[0], s * t[1], s * 0.05, s * 0.05)));
                alt.add(new Area(new Rectangle2D.Double(cx - s * 0.05, cy - s * 0.55, s * 0.1, s * 0.5)));
                alt.add(new Area(Motifs.sparkle(cx, cy - s * 0.58, s * 0.2)));
                Materials.metal(l, alt, Materials.JADE, s * 0.02, s * 0.03, s * 0.04);
            }
            case 3 -> { // Core Formation: a golden core held by two swirling crescents of qi
                Shape core = new Ellipse2D.Double(cx - s * 0.3, cy - s * 0.3, s * 0.6, s * 0.6);
                l.draw(Layer.glow(l.w, l.h, core, Pal.GOLD_LIGHT, s * 0.28, 1.3));
                Area swirl = new Area();
                for (int k = 0; k < 2; k++) {
                    Area cres = new Area(new Ellipse2D.Double(cx - s * 0.62, cy - s * 0.62, s * 1.24, s * 1.24));
                    cres.subtract(new Area(new Ellipse2D.Double(cx - s * 0.5, cy - s * 0.66, s * 1.12, s * 1.2)));
                    cres.intersect(new Area(new Rectangle2D.Double(cx - s * 0.7, cy - s * 0.7, s * 0.7, s * 1.4)));
                    swirl.add(new Area(AffineTransform.getRotateInstance(Math.PI * k + 0.5, cx, cy).createTransformedShape(cres)));
                }
                Materials.metal(l, swirl, Materials.JADE, s * 0.015, s * 0.025, s * 0.03);
                Materials.gem(l, cx, cy, s * 0.3, Pal.DIVINE, Pal.GOLD, Pal.GOLD_DEEP);
            }
            case 4 -> { // Nascent Soul: an open lotus cradling a luminous seed
                Motifs.paintLotus(l, cx, cy + s * 0.45, s * 0.9, Materials.GOLD);
                Shape seed = new Ellipse2D.Double(cx - s * 0.12, cy - s * 0.5, s * 0.24, s * 0.24);
                l.draw(Layer.glow(l.w, l.h, seed, Pal.DIVINE, s * 0.22, 1.6));
                l.fill(seed, Pal.DIVINE);
            }
            case 5 -> { // Spirit Ascension: wings rising around a beam
                Area wings = new Area();
                for (int side : new int[]{-1, 1}) {
                    for (int f = 0; f < 4; f++) {
                        double len = s * (0.75 - f * 0.12);
                        wings.add(new Area(Motifs.petal(cx + side * s * 0.08, cy + s * 0.3 - f * s * 0.06, len, s * 0.13, side * (28 + f * 14))));
                    }
                }
                Materials.metal(l, wings, Materials.CELESTIAL, s * 0.015, s * 0.025, s * 0.03);
                Shape beam = new Rectangle2D.Double(cx - s * 0.03, cy - s * 0.7, s * 0.06, s * 1.1);
                l.draw(Layer.glow(l.w, l.h, beam, Pal.IVORY, s * 0.08, 1.2));
            }
            case 6 -> { // Immortal: the endless knot
                Path2D.Double knot = new Path2D.Double();
                int n = 240;
                for (int i = 0; i <= n; i++) {
                    double t = i * Math.PI * 2 / n;
                    double x = cx + s * 0.58 * Math.sin(t) / (1 + Math.pow(Math.cos(t), 2)) * 1.25;
                    double y = cy + s * 0.58 * Math.sin(t) * Math.cos(t) / (1 + Math.pow(Math.cos(t), 2)) * 1.4;
                    if (i == 0) knot.moveTo(x, y); else knot.lineTo(x, y);
                }
                Area k = new Area(Motifs.stroke(knot, s * 0.13));
                Shape kr = AffineTransform.getRotateInstance(Math.toRadians(90), cx, cy).createTransformedShape(k);
                Area both = new Area(k);
                both.add(new Area(kr));
                l.draw(Layer.glow(l.w, l.h, both, Pal.CELESTIAL, s * 0.15, 1.0));
                Materials.metal(l, both, Materials.CELESTIAL, s * 0.02, s * 0.025, s * 0.03);
            }
            case 7 -> { // Celestial Sovereign: a crown of stars
                Path2D.Double crown = new Path2D.Double();
                double b = cy + s * 0.3, t = cy - s * 0.32;
                crown.moveTo(cx - s * 0.6, b);
                crown.lineTo(cx - s * 0.66, t + s * 0.1);
                crown.lineTo(cx - s * 0.33, cy);
                crown.lineTo(cx, t - s * 0.05);
                crown.lineTo(cx + s * 0.33, cy);
                crown.lineTo(cx + s * 0.66, t + s * 0.1);
                crown.lineTo(cx + s * 0.6, b);
                crown.closePath();
                Area c = new Area(crown);
                c.add(new Area(new RoundRectangle2D.Double(cx - s * 0.64, b - s * 0.02, s * 1.28, s * 0.2, s * 0.06, s * 0.06)));
                Materials.metal(l, c, Materials.GOLD, s * 0.02, s * 0.03, s * 0.04);
                for (double[] p : new double[][]{{-0.66, t + s * 0.1 - cy}, {0, t - s * 0.05 - cy}, {0.66, t + s * 0.1 - cy}}) {
                    Shape star = Motifs.sparkle(cx + p[0] * s, cy + p[1] - s * 0.1, s * 0.16);
                    l.draw(Layer.glow(l.w, l.h, star, Pal.CELESTIAL_LIGHT, s * 0.08, 1.2));
                    l.fill(star, Pal.IVORY);
                }
                Materials.gem(l, cx, b + s * 0.08, s * 0.08, Pal.CELESTIAL_LIGHT, Pal.CELESTIAL, Pal.CELESTIAL_DEEP);
            }
            default -> { // Divinity: a radiant sun inside a lotus halo
                Shape halo = Motifs.rays(cx, cy, s * 0.36, s * 0.78, 12, 14, -90);
                Materials.metal(l, halo, Materials.GOLD, s * 0.012, s * 0.015, s * 0.02);
                Shape sun = new Ellipse2D.Double(cx - s * 0.34, cy - s * 0.34, s * 0.68, s * 0.68);
                l.draw(Layer.glow(l.w, l.h, sun, Pal.DIVINE, s * 0.3, 1.6));
                l.fill(sun, new RadialGradientPaint(new Point2D.Double(cx - s * 0.08, cy - s * 0.1), (float) (s * 0.4),
                        new float[]{0f, 0.6f, 1f}, new Color[]{Color.WHITE, Pal.DIVINE, Pal.GOLD_LIGHT}));
                Shape lot = Motifs.lotus(cx, cy + s * 0.12, s * 0.42);
                l.fill(lot, Pal.alpha(Pal.GOLD, 0.85));
            }
        }
    }

    /** A sheet with all nine emblems, large and at icon size, for review. */
    public static Layer sheet() {
        int cell = 300, w = cell * 9, h = cell + 140;
        Layer l = new Layer(w, h);
        Materials.lacquer(l, new Rectangle(0, 0, w, h), Pal.CHARCOAL_RAISED, Pal.CHARCOAL_DEEP, 4);
        for (int t = 0; t < 9; t++) {
            Layer big = new Layer(cell, cell);
            emblem(big, cell / 2.0, cell / 2.0, cell * 0.4, t);
            l.draw(big, t * cell, 0, 1);
            Layer src = new Layer(512, 512);
            emblem(src, 256, 256, 230, t);
            Layer icon = src.scaled(64, 64);
            l.draw(icon, t * cell + cell / 2 - 80, cell + 30, 1);
            Layer tiny = src.scaled(32, 32);
            l.draw(tiny, t * cell + cell / 2 + 20, cell + 46, 1);
        }
        return l;
    }
}
