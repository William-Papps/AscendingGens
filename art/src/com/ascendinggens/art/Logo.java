package com.ascendinggens.art;

import java.awt.*;
import java.awt.geom.*;

/**
 * The AscendingGens logo. The emblem is the "Ascension Seal": a gold ring around a night-sky disc in which jade
 * mountains (the mortal world) rise through a band of cloud towards a radiant orb (the divine), joined by a thread of
 * light; a lotus crowns the ring. The wordmark sets ASCENDING in engraved gold and GENS in jade between fine rules.
 */
public final class Logo {
    private Logo() {}

    /** Paints the emblem centred at (cx, cy) with outer radius R. */
    public static void emblem(Layer l, double cx, double cy, double R) {
        int W = l.w, H = l.h;
        // heavenly light behind the seal
        Layer light = new Layer(W, H);
        light.fill(Motifs.rays(cx, cy, R * 0.9, R * 1.75, 24, 7, -90), Pal.alpha(Pal.GOLD_LIGHT, 0.55));
        light.blur(R * 0.06);
        l.draw(light, 0, 0, 0.55);
        l.draw(Layer.glow(W, H, new Ellipse2D.Double(cx - R, cy - R, 2 * R, 2 * R), Pal.GOLD, R * 0.25, 0.6));

        // the sky disc
        double r = R * 0.8;
        Shape disc = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        l.fill(disc, new RadialGradientPaint(new Point2D.Double(cx, cy - r * 0.55), (float) (r * 1.6),
                new float[]{0f, 0.35f, 1f}, new Color[]{Pal.rgb(0x4A3A86), Pal.CELESTIAL_NIGHT, Pal.CHARCOAL_DEEP}));
        Layer sky = new Layer(W, H);
        Motifs.stars(sky, disc, (int) (R * 0.9), 7, Pal.IVORY);
        l.draw(sky, 0, 0, 0.8);

        // the divine orb with its halo, and the thread of light down to the peak
        double oy = cy - r * 0.42, orb = r * 0.15;
        Layer halo = Layer.glow(W, H, new Ellipse2D.Double(cx - orb * 2.4, oy - orb * 2.4, orb * 4.8, orb * 4.8), Pal.GOLD_LIGHT, orb * 1.4, 1.0);
        halo.mask(disc);
        l.draw(halo);
        Layer orbRays = new Layer(W, H);
        orbRays.fill(Motifs.rays(cx, oy, orb * 1.1, orb * 3.4, 12, 9, -90), Pal.alpha(Pal.GOLD_LIGHT, 0.7));
        orbRays.blur(orb * 0.18);
        orbRays.mask(disc);
        l.draw(orbRays, 0, 0, 0.8);
        Layer beam = new Layer(W, H);
        beam.fill(new Rectangle2D.Double(cx - r * 0.018, oy, r * 0.036, r * 0.75), new GradientPaint(0, (float) oy, Pal.alpha(Pal.GOLD_LIGHT, 0.95), 0, (float) (oy + r * 0.75), Pal.alpha(Pal.GOLD_LIGHT, 0)));
        beam.blur(r * 0.012);
        l.draw(beam);
        l.fill(new Ellipse2D.Double(cx - orb, oy - orb, 2 * orb, 2 * orb), new RadialGradientPaint(new Point2D.Double(cx - orb * 0.2, oy - orb * 0.25),
                (float) (orb * 1.2), new float[]{0f, 0.5f, 1f}, new Color[]{Color.WHITE, Pal.DIVINE, Pal.GOLD}));

        // clouds drifting across the middle
        Layer clouds = new Layer(W, H);
        double cyc = cy + r * 0.05;
        Shape cl = new Area(Motifs.cloud(cx - r * 0.45, cyc, r * 0.42, 1, r * 0.045));
        ((Area) cl).add(new Area(Motifs.cloud(cx + r * 0.5, cyc + r * 0.06, r * 0.36, -1, r * 0.04)));
        Materials.metal(clouds, cl, Materials.IVORY, r * 0.012, r * 0.01, r * 0.02);
        clouds.mask(disc);
        l.draw(clouds, 0, 0, 0.92);

        // the jade mountains: three ranges of karst peaks, each fading into mist at its foot (far = paler)
        double[][][] ranges = {
                {{-0.78, 0.30, 0.46}, {-0.40, 0.38, 0.40}, {0.05, 0.34, 0.5}, {0.45, 0.42, 0.42}, {0.82, 0.28, 0.44}},
                {{-0.62, 0.50, 0.40}, {-0.22, 0.40, 0.34}, {0.30, 0.52, 0.36}, {0.70, 0.36, 0.40}},
                {{-0.40, 0.58, 0.34}, {0.0, 0.78, 0.30}, {0.40, 0.56, 0.32}}};
        double[] baseY = {cy + r * 0.42, cy + r * 0.62, cy + r * 0.86};
        for (int layer = 0; layer < 3; layer++) {
            Area range = new Area();
            for (double[] pk : ranges[layer]) range.add(new Area(karst(cx + pk[0] * r, baseY[layer], pk[2] * r, pk[1] * r)));
            range.add(new Area(new Rectangle2D.Double(cx - r, baseY[layer] - r * 0.02, 2 * r, r)));
            Layer rl = new Layer(W, H);
            double top = baseY[layer] - r * 0.8;
            Color peakTop = layer == 0 ? Pal.mix(Pal.JADE_MID, Pal.CELESTIAL_NIGHT, 0.55) : layer == 1 ? Pal.mix(Pal.JADE_MID, Pal.CELESTIAL_NIGHT, 0.25) : Pal.JADE;
            Color peakFoot = layer == 2 ? Pal.JADE_DARK : Pal.mix(Pal.JADE_DARK, Pal.CELESTIAL_NIGHT, 0.5);
            rl.fill(range, new GradientPaint(0, (float) top, peakTop, 0, (float) baseY[layer], peakFoot));
            // moonlit left flanks: a soft light edge on the upper part of each peak
            Layer lit = new Layer(W, H);
            lit.fill(Layer.moved(range, -r * 0.012, -r * 0.012), Pal.alpha(layer == 2 ? Pal.JADE_LIGHT : Pal.mix(Pal.JADE_LIGHT, Pal.IVORY, 0.4), layer == 2 ? 0.9 : 0.45));
            Area inner = new Area(range);
            lit.mask(new BasicStroke((float) (r * 0.03)).createStrokedShape(range));
            lit.mask(new Rectangle2D.Double(cx - r, top, 2 * r, (baseY[layer] - top) * 0.7));
            rl.draw(lit);
            rl.mask(disc);
            l.draw(rl);
            // mist rising from the foot of the range
            Layer mist = new Layer(W, H);
            float m0 = (float) (baseY[layer] - r * 0.24), m1 = (float) (baseY[layer] + r * 0.14);
            Color mc = Pal.mix(Pal.IVORY, Pal.CELESTIAL_LIGHT, 0.3);
            mist.fill(new Rectangle2D.Double(cx - r, m0, 2 * r, m1 - m0), new LinearGradientPaint(0, m0, 0, m1,
                    new float[]{0f, 0.62f, 1f}, new Color[]{Pal.alpha(mc, 0), Pal.alpha(mc, layer == 2 ? 0.22 : 0.4), Pal.alpha(mc, 0)}));
            mist.blur(r * 0.03);
            mist.mask(disc);
            l.draw(mist);
        }

        // the gold ring, with jade beads at the diagonals and fine engraved lines
        Area ring = new Area(new Ellipse2D.Double(cx - R * 0.93, cy - R * 0.93, R * 1.86, R * 1.86));
        ring.subtract(new Area(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r)));
        Materials.metal(l, ring, Materials.GOLD, R * 0.012, R * 0.02, R * 0.03);
        l.stroke(new Ellipse2D.Double(cx - R * 0.865, cy - R * 0.865, R * 1.73, R * 1.73), Pal.alpha(Pal.GOLD_DARK, 0.7), (float) (R * 0.008));
        for (int k = 0; k < 24; k++) {
            double a = Math.toRadians(k * 15);
            double x0 = cx + Math.cos(a) * R * 0.82, y0 = cy + Math.sin(a) * R * 0.82;
            double x1 = cx + Math.cos(a) * R * 0.85, y1 = cy + Math.sin(a) * R * 0.85;
            l.stroke(new Line2D.Double(x0, y0, x1, y1), Pal.alpha(Pal.GOLD_DARK, 0.8), (float) (R * 0.008));
        }
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(45 + k * 90);
            Materials.gem(l, cx + Math.cos(a) * R * 0.865, cy + Math.sin(a) * R * 0.865, R * 0.055, Pal.JADE_LIGHT, Pal.JADE, Pal.JADE_DARK);
        }
        // the lotus crest on top, and a small celestial gem at the bottom
        Motifs.paintLotus(l, cx, cy - R * 0.86, R * 0.4, Materials.GOLD);
        Materials.gem(l, cx, cy - R * 0.98, R * 0.045, Pal.JADE_LIGHT, Pal.JADE, Pal.JADE_DARK);
        Materials.gem(l, cx, cy + R * 0.9, R * 0.07, Pal.CELESTIAL_LIGHT, Pal.CELESTIAL, Pal.CELESTIAL_DEEP);
    }

    /** The wordmark centred on cx, with ASCENDING's baseline at y and cap height cap. Returns its total height. */
    public static double wordmark(Layer l, double cx, double y, double cap, boolean tagline) {
        double track = 1.8;
        double w1 = Typeface.width("ASCENDING", cap, track);
        Shape asc = Typeface.text("ASCENDING", cx - w1 / 2, y, cap, track);
        l.draw(Layer.glow(l.w, l.h, asc, Pal.GOLD, cap * 0.22, 0.45));
        Materials.metal(l, asc, Materials.GOLD, cap * 0.028, cap * 0.035, cap * 0.06);

        double cap2 = cap * 0.5, y2 = y + cap * 0.32 + cap2;
        double w2 = Typeface.width("GENS", cap2, 3.2);
        Shape gens = Typeface.text("GENS", cx - w2 / 2, y2, cap2, 3.2);
        Materials.metal(l, gens, Materials.JADE, cap2 * 0.04, cap2 * 0.04, cap2 * 0.06);
        // fine gold rules with diamond ends either side of GENS
        double ry = y2 - cap2 * 0.5, gap = cap * 0.22, len = w1 / 2 - w2 / 2 - gap - cap * 0.1;
        for (int side : new int[]{-1, 1}) {
            double x0 = cx + side * (w2 / 2 + gap), x1 = x0 + side * len;
            Area rule = new Area(new Rectangle2D.Double(Math.min(x0, x1), ry - cap * 0.012, Math.abs(x1 - x0), cap * 0.024));
            double dx = x1, dy = ry;
            Path2D.Double dia = new Path2D.Double();
            double d = cap * 0.07;
            dia.moveTo(dx, dy - d); dia.lineTo(dx + d * 0.8, dy); dia.lineTo(dx, dy + d); dia.lineTo(dx - d * 0.8, dy); dia.closePath();
            rule.add(new Area(dia));
            Materials.metal(l, rule, Materials.GOLD, cap * 0.008, 0, cap * 0.02);
            Materials.gem(l, x0 + side * cap * 0.02, ry, cap * 0.045, Pal.JADE_LIGHT, Pal.JADE, Pal.JADE_DARK);
        }
        double hgt = y2 - (y - cap);
        if (tagline) {
            double cap3 = cap * 0.17, y3 = y2 + cap2 * 0.55 + cap3;
            double w3 = Typeface.width("FROM MORTAL TO DIVINE", cap3, 5);
            l.fill(Typeface.text("FROM MORTAL TO DIVINE", cx - w3 / 2, y3, cap3, 5), Pal.IVORY);
            hgt = y3 - (y - cap);
        }
        return hgt;
    }

    /** A karst peak: steep rounded flanks, a soft rounded summit. Base centre (cx, base), width w, height h. */
    static Shape karst(double cx, double base, double w, double h) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx - w / 2, base);
        p.curveTo(cx - w * 0.30, base - h * 0.25, cx - w * 0.26, base - h * 0.80, cx - w * 0.08, base - h * 0.97);
        p.quadTo(cx, base - h * 1.03, cx + w * 0.09, base - h * 0.95);
        p.curveTo(cx + w * 0.24, base - h * 0.78, cx + w * 0.32, base - h * 0.22, cx + w / 2, base);
        p.closePath();
        return p;
    }

    /** The full logo: emblem above the wordmark and tagline, on transparent. */
    public static Layer full(int w, int h) {
        Layer l = new Layer(w, h);
        double R = Math.min(w, h) * 0.24;
        emblem(l, w / 2.0, R * 1.4, R);
        double cap = Math.min(w / (Typeface.width("ASCENDING", 1, 1.8) * 1.18), h * 0.13);
        wordmark(l, w / 2.0, R * 2.55 + cap, cap, true);
        return l;
    }
}
