package com.uprfvx.compat.awt.image;

/**
 * Stand-in for {@code java.awt.image.Raster}.
 * <br>
 * Pixels are held in an int array, one element per pixel. There are two layouts:
 * <ul>
 *     <li>"single-band": the element is the sample itself (an index for indexed images,
 *     a gray value for gray images), masked to the band's bit size.</li>
 *     <li>"packed": the element is a 0xAARRGGBB color; bands are R, G, B (and A),
 *     like the bands of the standard AWT RGB image types.</li>
 * </ul>
 * Sub-rasters share their parent's array, like {@code createWritableChild} in AWT.
 */
public class Raster {

    protected final int width;
    protected final int height;
    protected final int[] data;
    protected final int offset;
    protected final int scanlineStride;
    protected final boolean packed;
    protected final SampleModel sampleModel;
    protected final int sampleMask;

    Raster(int width, int height, int[] data, int offset, int scanlineStride, boolean packed,
           SampleModel sampleModel) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Width (" + width + ") and height (" + height
                    + ") cannot be <= 0");
        }
        this.width = width;
        this.height = height;
        this.data = data;
        this.offset = offset;
        this.scanlineStride = scanlineStride;
        this.packed = packed;
        this.sampleModel = sampleModel;
        this.sampleMask = packed ? 0xFF : (int) ((1L << sampleModel.getSampleSize(0)) - 1);
    }

    static WritableRaster createSingleBand(int width, int height, int bits, int transferType) {
        return new WritableRaster(width, height, new int[width * height], 0, width, false,
                new SampleModel(width, height, transferType, new int[]{bits}));
    }

    static WritableRaster createPacked(int width, int height, boolean alpha, int transferType) {
        int[] sizes = alpha ? new int[]{8, 8, 8, 8} : new int[]{8, 8, 8};
        return new WritableRaster(width, height, new int[width * height], 0, width, true,
                new SampleModel(width, height, transferType, sizes));
    }

    public final int getWidth() {
        return width;
    }

    public final int getHeight() {
        return height;
    }

    public final int getMinX() {
        return 0;
    }

    public final int getMinY() {
        return 0;
    }

    public final int getNumBands() {
        return sampleModel.getNumBands();
    }

    public final int getNumDataElements() {
        return packed ? 1 : sampleModel.getNumBands();
    }

    public final int getTransferType() {
        return sampleModel.getTransferType();
    }

    public SampleModel getSampleModel() {
        return sampleModel;
    }

    boolean isPacked() {
        return packed;
    }

    final int index(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            throw new ArrayIndexOutOfBoundsException("Coordinate out of bounds! (" + x + ", " + y + ")");
        }
        return offset + y * scanlineStride + x;
    }

    /** The raw element of a pixel: the sample for single-band rasters, ARGB for packed ones. */
    final int getElement(int x, int y) {
        return data[index(x, y)];
    }

    final void setElement(int x, int y, int value) {
        data[index(x, y)] = value;
    }

    public int getSample(int x, int y, int b) {
        int e = getElement(x, y);
        if (!packed) {
            if (b != 0) throw new ArrayIndexOutOfBoundsException("Band " + b);
            return e;
        }
        return component(e, b);
    }

    private int component(int argb, int b) {
        switch (b) {
            case 0: return (argb >> 16) & 0xFF;
            case 1: return (argb >> 8) & 0xFF;
            case 2: return argb & 0xFF;
            case 3:
                if (getNumBands() == 4) return (argb >>> 24) & 0xFF;
            default:
                throw new ArrayIndexOutOfBoundsException("Band " + b);
        }
    }

    public int[] getPixel(int x, int y, int[] iArray) {
        int n = getNumBands();
        if (iArray == null) iArray = new int[n];
        for (int b = 0; b < n; b++) iArray[b] = getSample(x, y, b);
        return iArray;
    }

    public int[] getPixels(int x, int y, int w, int h, int[] iArray) {
        int n = getNumBands();
        if (iArray == null) iArray = new int[w * h * n];
        int i = 0;
        for (int yy = y; yy < y + h; yy++) {
            for (int xx = x; xx < x + w; xx++) {
                for (int b = 0; b < n; b++) {
                    iArray[i++] = getSample(xx, yy, b);
                }
            }
        }
        return iArray;
    }

    public int[] getSamples(int x, int y, int w, int h, int b, int[] iArray) {
        if (iArray == null) iArray = new int[w * h];
        int i = 0;
        for (int yy = y; yy < y + h; yy++) {
            for (int xx = x; xx < x + w; xx++) {
                iArray[i++] = getSample(xx, yy, b);
            }
        }
        return iArray;
    }

    /** A read-only view of a rectangle of this raster, sharing the same data. */
    public Raster createChild(int x, int y, int w, int h, int childMinX, int childMinY, int[] bandList) {
        if (bandList != null) throw new UnsupportedOperationException("band subsets are not supported");
        checkChildBounds(x, y, w, h);
        return new Raster(w, h, data, offset + y * scanlineStride + x, scanlineStride, packed,
                new SampleModel(w, h, getTransferType(), sampleModel.getSampleSize()));
    }

    final void checkChildBounds(int x, int y, int w, int h) {
        if (x < 0 || y < 0 || w <= 0 || h <= 0 || x + w > width || y + h > height) {
            throw new RasterFormatException("(x,y,w,h) = (" + x + "," + y + "," + w + "," + h
                    + ") is outside of the " + width + "x" + height + " Raster");
        }
    }

    /** Returns an independent copy of this raster. */
    final WritableRaster copy() {
        int[] d = new int[width * height];
        for (int y = 0; y < height; y++) {
            System.arraycopy(data, offset + y * scanlineStride, d, y * width, width);
        }
        return new WritableRaster(width, height, d, 0, width, packed,
                new SampleModel(width, height, getTransferType(), sampleModel.getSampleSize()));
    }

    /** Stand-in for {@code java.awt.image.RasterFormatException}. */
    public static class RasterFormatException extends RuntimeException {
        public RasterFormatException(String s) {
            super(s);
        }
    }
}
