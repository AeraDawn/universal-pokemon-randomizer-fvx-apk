package com.uprfvx.compat.awt.image;

import com.uprfvx.compat.awt.Color;
import com.uprfvx.compat.awt.Graphics2D;
import com.uprfvx.compat.awt.Image;

/**
 * Draws onto a {@link BufferedImage}, with the default AWT behaviour of "source over" compositing
 * and nearest-neighbour scaling. Drawing between indexed images with the same palette copies the
 * indices directly, so palette order (which matters for game graphics) is kept.
 */
final class BufferedImageGraphics extends Graphics2D {

    private final BufferedImage target;
    private Color color = Color.WHITE;

    BufferedImageGraphics(BufferedImage target) {
        this.target = target;
    }

    @Override
    public Color getColor() {
        return color;
    }

    @Override
    public void setColor(Color c) {
        if (c != null) color = c;
    }

    @Override
    public void fillRect(int x, int y, int width, int height) {
        int x0 = Math.max(0, x), y0 = Math.max(0, y);
        int x1 = Math.min(target.getWidth(), x + width), y1 = Math.min(target.getHeight(), y + height);
        int argb = color.getRGB();
        for (int yy = y0; yy < y1; yy++) {
            for (int xx = x0; xx < x1; xx++) {
                drawPixel(xx, yy, argb);
            }
        }
    }

    @Override
    public boolean drawImage(Image img, int x, int y, ImageObserver observer) {
        if (img == null) return true;
        BufferedImage src = (BufferedImage) img;
        return drawImage(img, x, y, x + src.getWidth(), y + src.getHeight(),
                0, 0, src.getWidth(), src.getHeight(), observer);
    }

    @Override
    public boolean drawImage(Image img, int x, int y, int width, int height, ImageObserver observer) {
        if (img == null) return true;
        BufferedImage src = (BufferedImage) img;
        return drawImage(img, x, y, x + width, y + height, 0, 0, src.getWidth(), src.getHeight(), observer);
    }

    @Override
    public boolean drawImage(Image img, int dx1, int dy1, int dx2, int dy2,
                             int sx1, int sy1, int sx2, int sy2, ImageObserver observer) {
        if (img == null || dx1 == dx2 || dy1 == dy2 || sx1 == sx2 || sy1 == sy2) return true;
        BufferedImage src = (BufferedImage) img;

        boolean copyIndices = src.getColorModel() instanceof IndexColorModel
                && target.getColorModel() instanceof IndexColorModel
                && ((IndexColorModel) src.getColorModel()).sameLookup((IndexColorModel) target.getColorModel());

        double scaleX = (double) (sx2 - sx1) / (dx2 - dx1);
        double scaleY = (double) (sy2 - sy1) / (dy2 - dy1);
        int dxMin = Math.max(0, Math.min(dx1, dx2)), dxMax = Math.min(target.getWidth(), Math.max(dx1, dx2));
        int dyMin = Math.max(0, Math.min(dy1, dy2)), dyMax = Math.min(target.getHeight(), Math.max(dy1, dy2));

        for (int dy = dyMin; dy < dyMax; dy++) {
            int sy = (int) Math.floor(sy1 + (dy - dy1 + 0.5) * scaleY);
            if (sy < 0 || sy >= src.getHeight()) continue;
            for (int dx = dxMin; dx < dxMax; dx++) {
                int sx = (int) Math.floor(sx1 + (dx - dx1 + 0.5) * scaleX);
                if (sx < 0 || sx >= src.getWidth()) continue;
                int argb = src.getRGB(sx, sy);
                if ((argb >>> 24) == 0) continue; // fully transparent: nothing to draw
                if (copyIndices && (argb >>> 24) == 0xFF) {
                    target.getRaster().setElement(dx, dy, src.getRaster().getElement(sx, sy)
                            & target.getRaster().sampleMask);
                } else {
                    drawPixel(dx, dy, argb);
                }
            }
        }
        return true;
    }

    /** Draws one color with "source over" compositing. */
    private void drawPixel(int x, int y, int argb) {
        int a = argb >>> 24;
        if (a == 0) return;
        if (a == 0xFF) {
            target.setRGB(x, y, argb);
            return;
        }
        int dst = target.getRGB(x, y);
        int da = dst >>> 24;
        float sa = a / 255f, dA = da / 255f;
        float outA = sa + dA * (1 - sa);
        int r = blend((argb >> 16) & 0xFF, (dst >> 16) & 0xFF, sa, dA, outA);
        int g = blend((argb >> 8) & 0xFF, (dst >> 8) & 0xFF, sa, dA, outA);
        int b = blend(argb & 0xFF, dst & 0xFF, sa, dA, outA);
        int oa = Math.round(outA * 255);
        target.setRGB(x, y, (oa << 24) | (r << 16) | (g << 8) | b);
    }

    private static int blend(int s, int d, float sa, float da, float outA) {
        if (outA == 0) return 0;
        return Math.min(255, Math.round((s * sa + d * da * (1 - sa)) / outA));
    }

    @Override
    public void dispose() {
    }
}
