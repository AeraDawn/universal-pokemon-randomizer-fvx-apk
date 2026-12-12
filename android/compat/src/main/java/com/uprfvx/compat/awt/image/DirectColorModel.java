package com.uprfvx.compat.awt.image;

/**
 * Stand-in for {@code java.awt.image.DirectColorModel}, as used by the packed ARGB/RGB image types.
 */
public class DirectColorModel extends ColorModel {

    private final int redMask, greenMask, blueMask, alphaMask;

    public DirectColorModel(int bits, int rmask, int gmask, int bmask) {
        this(bits, rmask, gmask, bmask, 0);
    }

    public DirectColorModel(int bits, int rmask, int gmask, int bmask, int amask) {
        super(bits, DataBuffer.TYPE_INT, amask == 0 ? OPAQUE : TRANSLUCENT, amask != 0);
        this.redMask = rmask;
        this.greenMask = gmask;
        this.blueMask = bmask;
        this.alphaMask = amask;
    }

    public int getRedMask() {
        return redMask;
    }

    public int getGreenMask() {
        return greenMask;
    }

    public int getBlueMask() {
        return blueMask;
    }

    public int getAlphaMask() {
        return alphaMask;
    }

    private static int extract(int pixel, int mask) {
        if (mask == 0) return 0;
        int shift = Integer.numberOfTrailingZeros(mask);
        int bits = Integer.bitCount(mask);
        int v = (pixel & mask) >>> shift;
        return bits == 8 ? v : (v * 255 + ((1 << bits) - 1) / 2) / ((1 << bits) - 1);
    }

    @Override
    public int getRGB(int pixel) {
        int a = alphaMask == 0 ? 0xFF : extract(pixel, alphaMask);
        return (a << 24) | (extract(pixel, redMask) << 16) | (extract(pixel, greenMask) << 8)
                | extract(pixel, blueMask);
    }

    @Override
    public boolean isCompatibleRaster(Raster raster) {
        return raster.isPacked() && raster.getNumBands() == (alphaMask == 0 ? 3 : 4);
    }
}
