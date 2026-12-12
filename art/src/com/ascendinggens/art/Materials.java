package com.ascendinggens.art;

import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;

/**
 * Surface treatments shared by every original asset, so gold always looks like the same gold. Each paints a shape
 * onto a layer in several passes: shadow, dark rim, body gradient, a bright upper bevel and a soft lower bevel.
 */
public final class Materials {
    private Materials() {}

    public record Metal(Color rim, Color top, Color mid, Color bottom, Color shine, Color bevelLow) {}

    public static final Metal GOLD = new Metal(Pal.GOLD_DARK, Pal.GOLD_LIGHT, Pal.GOLD, Pal.GOLD_DEEP,
            new Color(0xFFF6DA), Pal.rgb(0x7A5418));
    public static final Metal JADE = new Metal(Pal.JADE_DARK, Pal.JADE_LIGHT, Pal.JADE, Pal.JADE_DEEP,
            new Color(0xE6FFF3), Pal.rgb(0x0E5A3B));
    public static final Metal IVORY = new Metal(Pal.rgb(0x4A4236), Pal.rgb(0xFFFBF0), Pal.IVORY, Pal.IVORY_MUTED,
            Color.WHITE, Pal.rgb(0x8C8270));
    public static final Metal CELESTIAL = new Metal(Pal.rgb(0x1E1240), Pal.CELESTIAL_LIGHT, Pal.CELESTIAL,
            Pal.CELESTIAL_DEEP, new Color(0xF1EAFF), Pal.rgb(0x2E1B66));

    /**
     * Engraved metal: drop shadow, a dark rim of {@code rim} px, a vertical gradient over the shape's height with a
     * bright band at 38%, a light upper bevel and a dark lower bevel of {@code bevel} px.
     */
    public static void metal(Layer l, Shape s, Metal m, double rim, double bevel, double shadow) {
        Rectangle2D b = s.getBounds2D();
        if (shadow > 0) {
            Layer sh = new Layer(l.w, l.h);
            sh.fill(Layer.moved(s, 0, shadow * 0.8), new Color(0, 0, 0, 190));
            sh.blur(shadow * 1.4);
            l.draw(sh);
        }
        if (rim > 0) {
            l.fill(new BasicStroke((float) (rim * 2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(s), m.rim());
        }
        float y0 = (float) b.getMinY(), y1 = (float) b.getMaxY();
        if (y1 - y0 < 1) y1 = y0 + 1;
        LinearGradientPaint body = new LinearGradientPaint(0, y0, 0, y1,
                new float[]{0f, 0.38f, 0.5f, 1f}, new Color[]{m.top(), m.shine(), m.mid(), m.bottom()});
        l.fill(s, body);
        if (bevel > 0) {
            // upper bevel: the part of the shape that the shape moved down doesn't cover
            Area up = new Area(s);
            up.subtract(new Area(Layer.moved(s, bevel * 0.35, bevel)));
            l.fill(up, Pal.alpha(m.shine(), 0.75));
            Area down = new Area(s);
            down.subtract(new Area(Layer.moved(s, -bevel * 0.35, -bevel)));
            l.fill(down, Pal.alpha(m.bevelLow(), 0.5));
        }
    }

    /** Polished gemstone: radial body, a dark rim, an inner glow and a crescent specular highlight. */
    public static void gem(Layer l, double cx, double cy, double r, Color light, Color mid, Color dark) {
        Shape disk = new java.awt.geom.Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        l.fill(disk, new RadialGradientPaint(new java.awt.geom.Point2D.Double(cx - r * 0.25, cy - r * 0.3), (float) (r * 1.25),
                new float[]{0f, 0.45f, 1f}, new Color[]{light, mid, dark}));
        l.stroke(disk, Pal.alpha(dark.darker(), 0.9), (float) Math.max(1, r * 0.12));
        Area spec = new Area(new java.awt.geom.Ellipse2D.Double(cx - r * 0.62, cy - r * 0.72, r * 0.9, r * 0.6));
        spec.subtract(new Area(new java.awt.geom.Ellipse2D.Double(cx - r * 0.5, cy - r * 0.55, r * 0.95, r * 0.6)));
        l.fill(spec, new Color(255, 255, 255, 200));
        l.fill(new java.awt.geom.Ellipse2D.Double(cx + r * 0.25, cy + r * 0.3, r * 0.22, r * 0.22), new Color(255, 255, 255, 90));
    }

    /** A lacquered charcoal panel with a faint vertical sheen and fine grain. */
    public static void lacquer(Layer l, Shape s, Color top, Color bottom, long seed) {
        Rectangle2D b = s.getBounds2D();
        l.fill(s, new LinearGradientPaint((float) b.getMinX(), (float) b.getMinY(), (float) b.getMinX(), (float) b.getMaxY(),
                new float[]{0f, 0.5f, 1f}, new Color[]{top, Pal.mix(top, bottom, 0.55), bottom}));
        Layer grain = new Layer(l.w, l.h);
        java.util.Random rnd = new java.util.Random(seed);
        Graphics2D g = grain.g();
        g.setClip(s);
        for (int i = 0; i < (int) (b.getWidth() * b.getHeight() / 60); i++) {
            double x = b.getMinX() + rnd.nextDouble() * b.getWidth(), y = b.getMinY() + rnd.nextDouble() * b.getHeight();
            g.setColor(rnd.nextBoolean() ? new Color(255, 255, 255, 6) : new Color(0, 0, 0, 10));
            g.fill(new Rectangle2D.Double(x, y, 1 + rnd.nextDouble() * 6, 1));
        }
        g.dispose();
        l.draw(grain);
    }
}
