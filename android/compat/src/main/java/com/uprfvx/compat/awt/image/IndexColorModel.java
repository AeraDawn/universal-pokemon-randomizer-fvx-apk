package com.uprfvx.compat.awt.image;

import java.util.Arrays;

/**
 * Stand-in for {@code java.awt.image.IndexColorModel}.
 * <br>
 * The color lookup when a color is written to an indexed image ({@link #findPixel(int)})
 * follows the algorithm of OpenJDK's {@code IndexColorModel.getDataElements(int, Object)},
 * so the same pixel indices come out as on the desktop.
 */
public class IndexColorModel extends ColorModel {

    private final int mapSize;
    private final int[] rgb;
    private final int transparentIndex;
    private final boolean allGrayOpaque;

    public IndexColorModel(int bits, int size, byte[] r, byte[] g, byte[] b) {
        this(bits, size, r, g, b, (byte[]) null);
    }

    public IndexColorModel(int bits, int size, byte[] r, byte[] g, byte[] b, int trans) {
        this(bits, size, r, g, b, transparentAlpha(size, trans));
    }

    public IndexColorModel(int bits, int size, byte[] r, byte[] g, byte[] b, byte[] a) {
        this(bits, size, toARGB(size, r, g, b, a));
    }

    public IndexColorModel(int bits, int size, int[] cmap, int start, boolean hasAlpha, int trans, int transferType) {
        this(bits, size, fromCmap(size, cmap, start, hasAlpha, trans));
    }

    private IndexColorModel(int bits, int size, int[] argb) {
        this(bits, size, argb, Analysis.of(size, argb));
    }

    private IndexColorModel(int bits, int size, int[] argb, Analysis a) {
        super(checkBits(bits), bits <= 8 ? DataBuffer.TYPE_BYTE : DataBuffer.TYPE_USHORT,
                a.transparency, a.transparency != OPAQUE);
        if (size < 1) {
            throw new IllegalArgumentException("Map size (" + size + ") must be >= 1");
        }
        this.mapSize = size;
        // like OpenJDK, the table is at least 256 entries (or 2^bits) long; unused entries are 0
        this.rgb = new int[Math.max(Math.max(1 << bits, size), 256)];
        System.arraycopy(argb, 0, this.rgb, 0, size);
        this.transparentIndex = a.transparentIndex;
        this.allGrayOpaque = a.allGrayOpaque;
    }

    private static int checkBits(int bits) {
        if (bits < 1 || bits > 16) {
            throw new IllegalArgumentException("Number of bits must be between 1 and 16.");
        }
        return bits;
    }

    private static byte[] transparentAlpha(int size, int trans) {
        if (trans < 0 || trans >= size) {
            return null;
        }
        byte[] a = new byte[size];
        Arrays.fill(a, (byte) 0xFF);
        a[trans] = 0;
        return a;
    }

    private static int[] toARGB(int size, byte[] r, byte[] g, byte[] b, byte[] a) {
        int[] argb = new int[size];
        for (int i = 0; i < size; i++) {
            int alpha = a == null ? 0xFF : a[i] & 0xFF;
            argb[i] = (alpha << 24) | ((r[i] & 0xFF) << 16) | ((g[i] & 0xFF) << 8) | (b[i] & 0xFF);
        }
        return argb;
    }

    private static int[] fromCmap(int size, int[] cmap, int start, boolean hasAlpha, int trans) {
        int[] argb = new int[size];
        for (int i = 0; i < size; i++) {
            int c = cmap[start + i];
            argb[i] = hasAlpha ? c : (0xFF000000 | c);
        }
        if (trans >= 0 && trans < size) {
            argb[trans] &= 0x00FFFFFF;
        }
        return argb;
    }

    private static final class Analysis {
        int transparency = OPAQUE;
        int transparentIndex = -1;
        boolean allGrayOpaque = true;

        static Analysis of(int size, int[] argb) {
            Analysis an = new Analysis();
            for (int i = 0; i < size; i++) {
                int c = argb[i];
                int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
                int alpha = (c >>> 24) & 0xFF;
                an.allGrayOpaque = an.allGrayOpaque && r == g && g == b;
                if (alpha != 0xFF) {
                    if (alpha == 0) {
                        if (an.transparency == OPAQUE) {
                            an.transparency = BITMASK;
                        }
                        if (an.transparentIndex < 0) {
                            an.transparentIndex = i;
                        }
                    } else {
                        an.transparency = TRANSLUCENT;
                    }
                    an.allGrayOpaque = false;
                }
            }
            return an;
        }
    }

    public final int getMapSize() {
        return mapSize;
    }

    public final int getTransparentPixel() {
        return transparentIndex;
    }

    public final void getRGBs(int[] rgbs) {
        System.arraycopy(rgb, 0, rgbs, 0, mapSize);
    }

    public final void getReds(byte[] r) {
        for (int i = 0; i < mapSize; i++) r[i] = (byte) (rgb[i] >> 16);
    }

    public final void getGreens(byte[] g) {
        for (int i = 0; i < mapSize; i++) g[i] = (byte) (rgb[i] >> 8);
    }

    public final void getBlues(byte[] b) {
        for (int i = 0; i < mapSize; i++) b[i] = (byte) rgb[i];
    }

    public final void getAlphas(byte[] a) {
        for (int i = 0; i < mapSize; i++) a[i] = (byte) (rgb[i] >>> 24);
    }

    @Override
    public final int getRGB(int pixel) {
        return rgb[pixel & pixelMask()];
    }

    private int pixelMask() {
        return (1 << pixelBits) - 1;
    }

    /**
     * Returns the pixel index used to represent the given ARGB color, as
     * {@code IndexColorModel.getDataElements(rgb, null)} does in OpenJDK
     * (exact match first, otherwise the nearest color).
     */
    public int findPixel(int argb) {
        int red = (argb >> 16) & 0xFF;
        int green = (argb >> 8) & 0xFF;
        int blue = argb & 0xFF;
        int alpha = argb >>> 24;
        int pix = 0;
        int[] lut = this.rgb;

        if (allGrayOpaque) {
            int minDist = 256;
            int gray = (red * 77 + green * 150 + blue * 29 + 128) / 256;
            for (int i = 0; i < mapSize; i++) {
                if (lut[i] == 0x0) {
                    continue;
                }
                int d = (lut[i] & 0xFF) - gray;
                if (d < 0) d = -d;
                if (d < minDist) {
                    pix = i;
                    if (d == 0) break;
                    minDist = d;
                }
            }
        } else if (getTransparency() == OPAQUE) {
            int smallestError = Integer.MAX_VALUE;
            for (int i = 0; i < mapSize; i++) {
                int lutrgb = lut[i];
                if (lutrgb == argb && lutrgb != 0) {
                    pix = i;
                    smallestError = 0;
                    break;
                }
            }
            if (smallestError != 0) {
                for (int i = 0; i < mapSize; i++) {
                    int lutrgb = lut[i];
                    if (lutrgb == 0) continue;
                    int tmp = ((lutrgb >> 16) & 0xFF) - red;
                    int currentError = tmp * tmp;
                    if (currentError < smallestError) {
                        tmp = ((lutrgb >> 8) & 0xFF) - green;
                        currentError += tmp * tmp;
                        if (currentError < smallestError) {
                            tmp = (lutrgb & 0xFF) - blue;
                            currentError += tmp * tmp;
                            if (currentError < smallestError) {
                                pix = i;
                                smallestError = currentError;
                            }
                        }
                    }
                }
            }
        } else if (alpha == 0 && transparentIndex >= 0) {
            pix = transparentIndex;
        } else {
            int smallestError = Integer.MAX_VALUE;
            for (int i = 0; i < mapSize; i++) {
                int lutrgb = lut[i];
                if (lutrgb == argb) {
                    pix = i;
                    break;
                }
                int tmp = ((lutrgb >> 16) & 0xFF) - red;
                int currentError = tmp * tmp;
                if (currentError < smallestError) {
                    tmp = ((lutrgb >> 8) & 0xFF) - green;
                    currentError += tmp * tmp;
                    if (currentError < smallestError) {
                        tmp = (lutrgb & 0xFF) - blue;
                        currentError += tmp * tmp;
                        if (currentError < smallestError) {
                            tmp = (lutrgb >>> 24) - alpha;
                            currentError += tmp * tmp;
                            if (currentError < smallestError) {
                                pix = i;
                                smallestError = currentError;
                            }
                        }
                    }
                }
            }
        }
        return pix;
    }

    @Override
    public boolean isCompatibleRaster(Raster raster) {
        int size = raster.getSampleModel().getSampleSize(0);
        return raster.getTransferType() == transferType && raster.getNumBands() == 1 && (1 << size) >= mapSize;
    }

    /** True if both models map every index of this model to the same color. */
    boolean sameLookup(IndexColorModel other) {
        if (other.mapSize < mapSize) {
            return false;
        }
        for (int i = 0; i < mapSize; i++) {
            if (rgb[i] != other.rgb[i]) return false;
        }
        return true;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof IndexColorModel)) return false;
        IndexColorModel o = (IndexColorModel) obj;
        if (pixelBits != o.pixelBits || mapSize != o.mapSize || transparentIndex != o.transparentIndex
                || getTransparency() != o.getTransparency()) {
            return false;
        }
        for (int i = 0; i < mapSize; i++) {
            if (rgb[i] != o.rgb[i]) return false;
        }
        return true;
    }

    @Override
    public int hashCode() {
        int h = 31 * pixelBits + mapSize;
        for (int i = 0; i < mapSize; i++) h = 31 * h + rgb[i];
        return h;
    }

    @Override
    public String toString() {
        return "IndexColorModel: #pixelBits = " + pixelBits + " numComponents = " + (hasAlpha() ? 4 : 3)
                + " transparency = " + getTransparency() + " transIndex   = " + transparentIndex
                + " has alpha = " + hasAlpha();
    }
}
