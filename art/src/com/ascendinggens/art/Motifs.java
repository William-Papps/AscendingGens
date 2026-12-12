package com.ascendinggens.art;

import java.awt.*;
import java.awt.geom.*;
import java.util.Random;

/** Reusable original motifs: auspicious clouds, lotus, mountains, heavenly rays, sparkles, stars, formation rings. */
public final class Motifs {
    private Motifs() {}

    /** An Archimedean spiral path from the centre outwards. */
    public static Path2D.Double spiral(double cx, double cy, double r, double turns, double startDeg, boolean cw) {
        Path2D.Double p = new Path2D.Double();
        int n = (int) Math.max(24, turns * 64);
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            double a = Math.toRadians(startDeg) + (cw ? 1 : -1) * t * turns * Math.PI * 2;
            double rr = r * (0.18 + 0.82 * t);
            double x = cx + Math.cos(a) * rr, y = cy + Math.sin(a) * rr;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        return p;
    }

    /**
     * An auspicious cloud: a flowing base stroke that rolls up into curls. Returned as an outline of width {@code w}
     * (tapered by drawing a thinner second stroke at the tail). {@code dir} 1 = curls to the right, -1 mirrored.
     */
    public static Shape cloud(double x, double y, double size, int dir, double w) {
        Area a = new Area();
        double s = size;
        // main curl, a smaller curl above-left, and a tail sweeping out
        a.add(new Area(stroke(spiral(x + dir * s * 0.55, y - s * 0.22, s * 0.28, 1.15, dir > 0 ? 90 : 90, dir > 0), w)));
        a.add(new Area(stroke(spiral(x + dir * s * 0.12, y - s * 0.38, s * 0.2, 1.05, 90, dir < 0), w * 0.9)));
        Path2D.Double base = new Path2D.Double();
        base.moveTo(x - dir * s * 0.55, y + s * 0.02);
        base.curveTo(x - dir * s * 0.2, y + s * 0.08, x + dir * s * 0.2, y + s * 0.1, x + dir * s * 0.55, y + s * 0.06);
        a.add(new Area(stroke(base, w)));
        Path2D.Double tail = new Path2D.Double();
        tail.moveTo(x - dir * s * 0.55, y + s * 0.02);
        tail.quadTo(x - dir * s * 0.85, y - s * 0.02, x - dir * s * 1.05, y - s * 0.16);
        a.add(new Area(stroke(tail, w * 0.75)));
        return a;
    }

    public static Shape stroke(Shape s, double w) {
        return new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(s);
    }

    /** A lotus seen from the side: centre petal, two inner and two outer petals, on a shallow base. */
    public static Shape lotus(double cx, double base, double size) {
        Area a = new Area();
        double s = size;
        a.add(new Area(petal(cx, base, s * 0.95, s * 0.36, 0)));
        for (int k : new int[]{-1, 1}) {
            a.add(new Area(petal(cx, base, s * 0.82, s * 0.34, k * 34)));
            a.add(new Area(petal(cx, base, s * 0.66, s * 0.3, k * 68)));
        }
        a.add(new Area(new Ellipse2D.Double(cx - s * 0.55, base - s * 0.08, s * 1.1, s * 0.2)));
        return a;
    }

    /** Paints a lotus petal by petal (back to front) so every petal keeps its own rim and shading. */
    public static void paintLotus(Layer l, double cx, double base, double size, Materials.Metal m) {
        double s = size;
        double[][] petals = {{-72, 0.62, 0.27}, {72, 0.62, 0.27}, {-38, 0.8, 0.3}, {38, 0.8, 0.3}, {0, 0.95, 0.32}};
        for (double[] p : petals) {
            Shape ps = petal(cx, base, s * p[1], s * p[2], p[0]);
            Materials.metal(l, ps, m, s * 0.018, s * 0.03, s * 0.025);
            // a fine central vein
            Shape vein = AffineTransform.getRotateInstance(Math.toRadians(p[0]), cx, base)
                    .createTransformedShape(new Line2D.Double(cx, base - s * p[1] * 0.15, cx, base - s * p[1] * 0.8));
            l.stroke(vein, Pal.alpha(m.bevelLow(), 0.45), (float) (s * 0.012));
        }
        Shape cup = new Ellipse2D.Double(cx - s * 0.42, base - s * 0.07, s * 0.84, s * 0.16);
        Materials.metal(l, cup, m, s * 0.015, s * 0.02, s * 0.02);
    }

    /** One pointed petal rooted at (cx, base), length L, width W, rotated by deg (0 = straight up). */
    public static Shape petal(double cx, double base, double L, double W, double deg) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx, base);
        p.curveTo(cx - W, base - L * 0.35, cx - W * 0.55, base - L * 0.8, cx, base - L);
        p.curveTo(cx + W * 0.55, base - L * 0.8, cx + W, base - L * 0.35, cx, base);
        p.closePath();
        return AffineTransform.getRotateInstance(Math.toRadians(deg), cx, base).createTransformedShape(p);
    }

    /** A soft fan of heavenly rays around a point (to be filled with a translucent light colour). */
    public static Shape rays(double cx, double cy, double r0, double r1, int n, double widthDeg, double offsetDeg) {
        Area a = new Area();
        for (int i = 0; i < n; i++) {
            double a0 = Math.toRadians(offsetDeg + i * 360.0 / n);
            double hw = Math.toRadians(widthDeg / 2) * (i % 2 == 0 ? 1 : 0.55);
            double len = i % 2 == 0 ? r1 : r0 + (r1 - r0) * 0.6;
            Path2D.Double p = new Path2D.Double();
            p.moveTo(cx + Math.cos(a0 - hw) * r0, cy + Math.sin(a0 - hw) * r0);
            p.lineTo(cx + Math.cos(a0) * len, cy + Math.sin(a0) * len);
            p.lineTo(cx + Math.cos(a0 + hw) * r0, cy + Math.sin(a0 + hw) * r0);
            p.closePath();
            a.add(new Area(p));
        }
        return a;
    }

    /** A four-pointed sparkle (long vertical, shorter horizontal). */
    public static Shape sparkle(double cx, double cy, double r) {
        Path2D.Double p = new Path2D.Double();
        double k = r * 0.16, h = r * 0.7;
        p.moveTo(cx, cy - r);
        p.quadTo(cx + k, cy - k, cx + h, cy);
        p.quadTo(cx + k, cy + k, cx, cy + r);
        p.quadTo(cx - k, cy + k, cx - h, cy);
        p.quadTo(cx - k, cy - k, cx, cy - r);
        p.closePath();
        return p;
    }

    /** A layered mountain range: returns peaks as one shape (base at y, height h, width w, centred on cx). */
    public static Shape peaks(double cx, double y, double w, double h, double[] xs, double[] hs) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx - w / 2, y);
        for (int i = 0; i < xs.length; i++) {
            double px = cx + xs[i] * w / 2, py = y - hs[i] * h;
            double prevX = i == 0 ? cx - w / 2 : cx + (xs[i - 1] + xs[i]) / 2 * w / 2;
            double valley = y - Math.min(i == 0 ? 0 : hs[i - 1], hs[i]) * h * 0.45;
            if (i > 0) p.quadTo(prevX, valley + h * 0.05, prevX, valley);
            p.quadTo(px - w * 0.03, py + h * 0.05, px, py);
        }
        p.lineTo(cx + w / 2, y);
        p.closePath();
        return p;
    }

    /** Scattered stars inside a shape, some brighter, seeded. */
    public static void stars(Layer l, Shape inside, int count, long seed, Color c) {
        Rectangle2D b = inside.getBounds2D();
        Random r = new Random(seed);
        for (int i = 0; i < count; i++) {
            double x = b.getMinX() + r.nextDouble() * b.getWidth(), y = b.getMinY() + r.nextDouble() * b.getHeight();
            if (!inside.contains(x, y)) continue;
            double size = r.nextDouble() < 0.12 ? 1.6 + r.nextDouble() * 1.4 : 0.5 + r.nextDouble() * 0.8;
            l.fill(new Ellipse2D.Double(x - size / 2, y - size / 2, size, size), Pal.alpha(c, 0.35 + r.nextDouble() * 0.6));
            if (size > 2) l.fill(sparkle(x, y, size * 2.2), Pal.alpha(c, 0.5));
        }
    }
}
