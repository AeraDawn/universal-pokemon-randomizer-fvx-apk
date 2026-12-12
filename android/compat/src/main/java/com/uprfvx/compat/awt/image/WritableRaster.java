package com.uprfvx.compat.awt.image;

/**
 * Stand-in for {@code java.awt.image.WritableRaster}.
 */
public class WritableRaster extends Raster {

    WritableRaster(int width, int height, int[] data, int offset, int scanlineStride, boolean packed,
                   SampleModel sampleModel) {
        super(width, height, data, offset, scanlineStride, packed, sampleModel);
    }

    public void setSample(int x, int y, int b, int s) {
        if (!packed) {
            if (b != 0) throw new ArrayIndexOutOfBoundsException("Band " + b);
            setElement(x, y, s & sampleMask);
            return;
        }
        if (b < 0 || b >= getNumBands()) throw new ArrayIndexOutOfBoundsException("Band " + b);
        int shift = b == 3 ? 24 : 16 - 8 * b;
        int e = getElement(x, y);
        e = (e & ~(0xFF << shift)) | ((s & 0xFF) << shift);
        setElement(x, y, e);
    }

    public void setPixel(int x, int y, int[] iArray) {
        for (int b = 0; b < getNumBands(); b++) setSample(x, y, b, iArray[b]);
    }

    public void setPixels(int x, int y, int w, int h, int[] iArray) {
        int n = getNumBands();
        int i = 0;
        for (int yy = y; yy < y + h; yy++) {
            for (int xx = x; xx < x + w; xx++) {
                for (int b = 0; b < n; b++) {
                    setSample(xx, yy, b, iArray[i++]);
                }
            }
        }
    }

    public void setSamples(int x, int y, int w, int h, int b, int[] iArray) {
        int i = 0;
        for (int yy = y; yy < y + h; yy++) {
            for (int xx = x; xx < x + w; xx++) {
                setSample(xx, yy, b, iArray[i++]);
            }
        }
    }

    public void setRect(int dx, int dy, Raster src) {
        for (int y = 0; y < src.getHeight(); y++) {
            int ty = y + dy;
            if (ty < 0 || ty >= height) continue;
            for (int x = 0; x < src.getWidth(); x++) {
                int tx = x + dx;
                if (tx < 0 || tx >= width) continue;
                for (int b = 0; b < Math.min(getNumBands(), src.getNumBands()); b++) {
                    setSample(tx, ty, b, src.getSample(x, y, b));
                }
            }
        }
    }

    public void setRect(Raster src) {
        setRect(0, 0, src);
    }

    /** A writable view of a rectangle of this raster, sharing the same data. */
    public WritableRaster createWritableChild(int x, int y, int w, int h, int childMinX, int childMinY,
                                              int[] bandList) {
        if (bandList != null) throw new UnsupportedOperationException("band subsets are not supported");
        checkChildBounds(x, y, w, h);
        return new WritableRaster(w, h, data, offset + y * scanlineStride + x, scanlineStride, packed,
                new SampleModel(w, h, getTransferType(), sampleModel.getSampleSize()));
    }
}
