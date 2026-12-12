package com.uprfvx.compat.awt.image;

import com.uprfvx.compat.awt.Transparency;

/**
 * Stand-in for {@code java.awt.image.ColorModel}.
 */
public abstract class ColorModel implements Transparency {

    protected final int pixelBits;
    protected final int transferType;
    private final int transparency;
    private final boolean hasAlpha;

    protected ColorModel(int pixelBits, int transferType, int transparency, boolean hasAlpha) {
        this.pixelBits = pixelBits;
        this.transferType = transferType;
        this.transparency = transparency;
        this.hasAlpha = hasAlpha;
    }

    /** Returns the default sRGB color of a pixel, as 0xAARRGGBB. */
    public abstract int getRGB(int pixel);

    public int getAlpha(int pixel) {
        return (getRGB(pixel) >>> 24) & 0xFF;
    }

    public int getRed(int pixel) {
        return (getRGB(pixel) >> 16) & 0xFF;
    }

    public int getGreen(int pixel) {
        return (getRGB(pixel) >> 8) & 0xFF;
    }

    public int getBlue(int pixel) {
        return getRGB(pixel) & 0xFF;
    }

    public int getPixelSize() {
        return pixelBits;
    }

    public int getTransferType() {
        return transferType;
    }

    @Override
    public int getTransparency() {
        return transparency;
    }

    public boolean hasAlpha() {
        return hasAlpha;
    }

    public boolean isAlphaPremultiplied() {
        return false;
    }

    public abstract boolean isCompatibleRaster(Raster raster);
}
