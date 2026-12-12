package com.ascendinggens.art;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** An ARGB drawing surface with the few image operations the art needs: antialiased drawing, blur, glow, compositing. */
public final class Layer {

    public final int w, h;
    public final BufferedImage img;

    public Layer(int w, int h) {
        this.w = w;
        this.h = h;
        this.img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    /** A high-quality antialiased Graphics2D. Dispose it after use. */
    public Graphics2D g() {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        return g;
    }

    public Layer fill(Shape s, Paint p) {
        Graphics2D g = g();
        g.setPaint(p);
        g.fill(s);
        g.dispose();
        return this;
    }

    public Layer stroke(Shape s, Paint p, float width) {
        Graphics2D g = g();
        g.setPaint(p);
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(s);
        g.dispose();
        return this;
    }

    /** Draws another layer on top of this one (source-over) with an opacity. */
    public Layer draw(Layer other, int x, int y, double opacity) {
        Graphics2D g = g();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, opacity))));
        g.drawImage(other.img, x, y, null);
        g.dispose();
        return this;
    }

    public Layer draw(Layer other) { return draw(other, 0, 0, 1); }

    /** A copy of this layer. */
    public Layer copy() {
        Layer c = new Layer(w, h);
        c.draw(this);
        return c;
    }

    /** Keeps this layer only where the mask shape is (clip after the fact). */
    public Layer mask(Shape keep) {
        Layer m = new Layer(w, h);
        m.fill(keep, Color.WHITE);
        int[] a = pixels(), k = m.pixels();
        for (int i = 0; i < a.length; i++) {
            int ka = k[i] >>> 24, pa = a[i] >>> 24;
            a[i] = ((pa * ka / 255) << 24) | (a[i] & 0xFFFFFF);
        }
        setPixels(a);
        return this;
    }

    /** Replaces every pixel's colour with c, keeping its alpha (a silhouette). */
    public Layer tint(Color c) {
        int[] a = pixels();
        int rgb = c.getRGB() & 0xFFFFFF;
        for (int i = 0; i < a.length; i++) a[i] = (a[i] & 0xFF000000) | rgb;
        setPixels(a);
        return this;
    }

    /** Separable box blur, three passes (close to a gaussian), premultiplied so edges don't darken. */
    public Layer blur(double radius) {
        int r = (int) Math.max(1, Math.round(radius / 1.7));
        int[] p = pixels();
        float[][] ch = new float[4][w * h];
        for (int i = 0; i < p.length; i++) {
            float a = (p[i] >>> 24) / 255f;
            ch[0][i] = a;
            ch[1][i] = ((p[i] >> 16) & 255) * a;
            ch[2][i] = ((p[i] >> 8) & 255) * a;
            ch[3][i] = (p[i] & 255) * a;
        }
        for (int pass = 0; pass < 3; pass++) for (float[] c : ch) { boxH(c, r); boxV(c, r); }
        for (int i = 0; i < p.length; i++) {
            float a = ch[0][i];
            if (a <= 0.0001f) { p[i] = 0; continue; }
            int ai = Math.min(255, Math.round(a * 255));
            p[i] = (ai << 24) | (cl(ch[1][i] / a) << 16) | (cl(ch[2][i] / a) << 8) | cl(ch[3][i] / a);
        }
        setPixels(p);
        return this;
    }

    private void boxH(float[] c, int r) {
        float[] row = new float[w];
        for (int y = 0; y < h; y++) {
            float sum = 0;
            int base = y * w;
            for (int x = -r; x <= r; x++) sum += c[base + Math.max(0, Math.min(w - 1, x))];
            for (int x = 0; x < w; x++) {
                row[x] = sum / (2 * r + 1);
                sum += c[base + Math.min(w - 1, x + r + 1)] - c[base + Math.max(0, x - r)];
            }
            System.arraycopy(row, 0, c, base, w);
        }
    }

    private void boxV(float[] c, int r) {
        float[] col = new float[h];
        for (int x = 0; x < w; x++) {
            float sum = 0;
            for (int y = -r; y <= r; y++) sum += c[Math.max(0, Math.min(h - 1, y)) * w + x];
            for (int y = 0; y < h; y++) {
                col[y] = sum / (2 * r + 1);
                sum += c[Math.min(h - 1, y + r + 1) * w + x] - c[Math.max(0, y - r) * w + x];
            }
            for (int y = 0; y < h; y++) c[y * w + x] = col[y];
        }
    }

    /** Multiplies every alpha by k (fades the layer). */
    public Layer opacity(double k) {
        int[] a = pixels();
        for (int i = 0; i < a.length; i++) a[i] = (cl((a[i] >>> 24) * k) << 24) | (a[i] & 0xFFFFFF);
        setPixels(a);
        return this;
    }

    /** A soft glow of the shape's silhouette: blurred copy in colour c. */
    public static Layer glow(int w, int h, Shape s, Color c, double radius, double strength) {
        Layer l = new Layer(w, h);
        l.fill(s, c);
        l.blur(radius);
        if (strength > 1) {
            Layer twice = l.copy();
            for (int i = 1; i < strength; i++) l.draw(twice);
        } else l.opacity(strength);
        return l;
    }

    public int[] pixels() { return img.getRGB(0, 0, w, h, null, 0, w); }

    public void setPixels(int[] p) { img.setRGB(0, 0, w, h, p, 0, w); }

    /** Scales down with high-quality filtering (for downsampled previews / supersampled renders). */
    public Layer scaled(int nw, int nh) {
        Layer out = new Layer(nw, nh);
        Graphics2D g = out.g();
        // progressive halving keeps thin gold lines from aliasing
        BufferedImage cur = img;
        int cw = w, chh = h;
        while (cw / 2 >= nw && chh / 2 >= nh) {
            BufferedImage half = new BufferedImage(cw / 2, chh / 2, BufferedImage.TYPE_INT_ARGB);
            Graphics2D hg = half.createGraphics();
            hg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            hg.drawImage(cur, 0, 0, cw / 2, chh / 2, null);
            hg.dispose();
            cur = half;
            cw /= 2;
            chh /= 2;
        }
        g.drawImage(cur, 0, 0, nw, nh, null);
        g.dispose();
        return out;
    }

    public void save(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        ImageIO.write(img, "png", file.toFile());
    }

    public static Shape moved(Shape s, double dx, double dy) {
        return AffineTransform.getTranslateInstance(dx, dy).createTransformedShape(s);
    }

    private static int cl(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
}
