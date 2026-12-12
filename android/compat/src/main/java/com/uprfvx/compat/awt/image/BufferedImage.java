package com.uprfvx.compat.awt.image;

import com.uprfvx.compat.awt.Graphics;
import com.uprfvx.compat.awt.Graphics2D;
import com.uprfvx.compat.awt.Image;
import com.uprfvx.compat.awt.Transparency;

/**
 * Stand-in for {@code java.awt.image.BufferedImage}, which does not exist on Android.
 * <br>
 * Supports the image types the randomizer uses: the packed RGB types, 8-bit gray,
 * and indexed images ({@link #TYPE_BYTE_INDEXED} and the packed {@link #TYPE_BYTE_BINARY}).
 */
public class BufferedImage extends Image implements Transparency {

    public static final int TYPE_CUSTOM = 0;
    public static final int TYPE_INT_RGB = 1;
    public static final int TYPE_INT_ARGB = 2;
    public static final int TYPE_INT_ARGB_PRE = 3;
    public static final int TYPE_INT_BGR = 4;
    public static final int TYPE_3BYTE_BGR = 5;
    public static final int TYPE_4BYTE_ABGR = 6;
    public static final int TYPE_4BYTE_ABGR_PRE = 7;
    public static final int TYPE_USHORT_565_RGB = 8;
    public static final int TYPE_USHORT_555_RGB = 9;
    public static final int TYPE_BYTE_GRAY = 10;
    public static final int TYPE_USHORT_GRAY = 11;
    public static final int TYPE_BYTE_BINARY = 12;
    public static final int TYPE_BYTE_INDEXED = 13;

    private final int imageType;
    private final ColorModel colorModel;
    private final WritableRaster raster;

    public BufferedImage(int width, int height, int imageType) {
        this.imageType = imageType;
        switch (imageType) {
            case TYPE_INT_RGB:
            case TYPE_INT_BGR:
                colorModel = new DirectColorModel(24, 0xFF0000, 0xFF00, 0xFF);
                raster = Raster.createPacked(width, height, false, DataBuffer.TYPE_INT);
                break;
            case TYPE_INT_ARGB:
                colorModel = new DirectColorModel(32, 0xFF0000, 0xFF00, 0xFF, 0xFF000000);
                raster = Raster.createPacked(width, height, true, DataBuffer.TYPE_INT);
                break;
            case TYPE_3BYTE_BGR:
                colorModel = new DirectColorModel(24, 0xFF0000, 0xFF00, 0xFF);
                raster = Raster.createPacked(width, height, false, DataBuffer.TYPE_BYTE);
                break;
            case TYPE_4BYTE_ABGR:
                colorModel = new DirectColorModel(32, 0xFF0000, 0xFF00, 0xFF, 0xFF000000);
                raster = Raster.createPacked(width, height, true, DataBuffer.TYPE_BYTE);
                break;
            case TYPE_BYTE_GRAY:
                colorModel = new GrayColorModel();
                raster = Raster.createSingleBand(width, height, 8, DataBuffer.TYPE_BYTE);
                break;
            case TYPE_BYTE_BINARY:
                byte[] bw = {(byte) 0, (byte) 0xFF};
                colorModel = new IndexColorModel(1, 2, bw, bw, bw);
                raster = Raster.createSingleBand(width, height, 1, DataBuffer.TYPE_BYTE);
                break;
            case TYPE_BYTE_INDEXED:
                colorModel = defaultIndexedColorModel();
                raster = Raster.createSingleBand(width, height, 8, DataBuffer.TYPE_BYTE);
                break;
            default:
                throw new IllegalArgumentException("Unsupported image type " + imageType);
        }
    }

    public BufferedImage(int width, int height, int imageType, IndexColorModel cm) {
        this.imageType = imageType;
        this.colorModel = cm;
        switch (imageType) {
            case TYPE_BYTE_BINARY:
                int mapSize = cm.getMapSize();
                int bits;
                if (mapSize <= 2) bits = 1;
                else if (mapSize <= 4) bits = 2;
                else if (mapSize <= 16) bits = 4;
                else throw new IllegalArgumentException("Color map for TYPE_BYTE_BINARY must have no more than 16 entries");
                raster = Raster.createSingleBand(width, height, bits, DataBuffer.TYPE_BYTE);
                break;
            case TYPE_BYTE_INDEXED:
                if (cm.getMapSize() > 256) {
                    throw new IllegalArgumentException("Color map for TYPE_BYTE_INDEXED must have no more than 256 entries");
                }
                raster = Raster.createSingleBand(width, height, 8, DataBuffer.TYPE_BYTE);
                break;
            default:
                throw new IllegalArgumentException("Invalid image type (" + imageType + ").  Image type must"
                        + " be either TYPE_BYTE_BINARY or  TYPE_BYTE_INDEXED");
        }
    }

    /** Wraps an existing raster; used for sub-images and decoded images. */
    BufferedImage(int imageType, ColorModel colorModel, WritableRaster raster) {
        this.imageType = imageType;
        this.colorModel = colorModel;
        this.raster = raster;
    }

    /**
     * Creates an image from decoded pixel data. Package-external code (the PNG decoder) uses this.
     *
     * @param pixels    one element per pixel: the sample for single-band types, ARGB otherwise
     * @param sampleBits bits per sample for single-band types
     */
    public static BufferedImage fromPixels(int imageType, ColorModel colorModel, int width, int height,
                                           int[] pixels, int sampleBits) {
        WritableRaster r;
        if (colorModel instanceof IndexColorModel || colorModel instanceof GrayColorModel) {
            r = Raster.createSingleBand(width, height, sampleBits, DataBuffer.TYPE_BYTE);
        } else {
            r = Raster.createPacked(width, height, colorModel.hasAlpha(),
                    imageType == TYPE_INT_ARGB || imageType == TYPE_INT_RGB ? DataBuffer.TYPE_INT
                            : DataBuffer.TYPE_BYTE);
        }
        System.arraycopy(pixels, 0, r.data, 0, width * height);
        return new BufferedImage(imageType, colorModel, r);
    }

    /** OpenJDK's default palette for TYPE_BYTE_INDEXED: a 6x6x6 color cube plus a gray ramp. */
    private static IndexColorModel defaultIndexedColorModel() {
        int[] cmap = new int[256];
        int i = 0;
        for (int r = 0; r < 256; r += 51) {
            for (int g = 0; g < 256; g += 51) {
                for (int b = 0; b < 256; b += 51) {
                    cmap[i++] = (r << 16) | (g << 8) | b;
                }
            }
        }
        int grayIncr = 256 / (256 - i);
        int gray = grayIncr * 3;
        for (; i < 256; i++) {
            cmap[i] = (gray << 16) | (gray << 8) | gray;
            gray += grayIncr;
        }
        return new IndexColorModel(8, 256, cmap, 0, false, -1, DataBuffer.TYPE_BYTE);
    }

    public int getType() {
        return imageType;
    }

    public ColorModel getColorModel() {
        return colorModel;
    }

    public WritableRaster getRaster() {
        return raster;
    }

    /**
     * In AWT this returns a copy of the raster. Here it returns a read-only view instead,
     * which behaves the same for reading and is much cheaper (the core calls it per pixel).
     */
    public Raster getData() {
        return raster.createChild(0, 0, raster.getWidth(), raster.getHeight(), 0, 0, null);
    }

    public SampleModel getSampleModel() {
        return raster.getSampleModel();
    }

    public int getWidth() {
        return raster.getWidth();
    }

    public int getHeight() {
        return raster.getHeight();
    }

    @Override
    public int getWidth(ImageObserver observer) {
        return getWidth();
    }

    @Override
    public int getHeight(ImageObserver observer) {
        return getHeight();
    }

    public int getMinX() {
        return 0;
    }

    public int getMinY() {
        return 0;
    }

    @Override
    public int getTransparency() {
        return colorModel.getTransparency();
    }

    public boolean isAlphaPremultiplied() {
        return false;
    }

    private boolean isSingleBand() {
        return !raster.isPacked();
    }

    public int getRGB(int x, int y) {
        int e = raster.getElement(x, y);
        if (isSingleBand()) {
            return colorModel.getRGB(e);
        }
        return colorModel.hasAlpha() ? e : (0xFF000000 | e);
    }

    public int[] getRGB(int startX, int startY, int w, int h, int[] rgbArray, int offset, int scansize) {
        if (rgbArray == null) rgbArray = new int[offset + h * scansize];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                rgbArray[offset + y * scansize + x] = getRGB(startX + x, startY + y);
            }
        }
        return rgbArray;
    }

    public void setRGB(int x, int y, int rgb) {
        if (colorModel instanceof IndexColorModel) {
            int pix = ((IndexColorModel) colorModel).findPixel(rgb);
            raster.setElement(x, y, pix & raster.sampleMask);
        } else if (colorModel instanceof GrayColorModel) {
            raster.setElement(x, y, GrayColorModel.toGray(rgb));
        } else {
            raster.setElement(x, y, colorModel.hasAlpha() ? rgb : (0xFF000000 | rgb));
        }
    }

    public void setRGB(int startX, int startY, int w, int h, int[] rgbArray, int offset, int scansize) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                setRGB(startX + x, startY + y, rgbArray[offset + y * scansize + x]);
            }
        }
    }

    /** Returns a sub-image sharing this image's data, as in AWT. */
    public BufferedImage getSubimage(int x, int y, int w, int h) {
        return new BufferedImage(imageType, colorModel, raster.createWritableChild(x, y, w, h, 0, 0, null));
    }

    public Graphics2D createGraphics() {
        return new BufferedImageGraphics(this);
    }

    @Override
    public Graphics getGraphics() {
        return createGraphics();
    }

    @Override
    public String toString() {
        return "BufferedImage@" + Integer.toHexString(hashCode()) + ": type = " + imageType + " " + colorModel
                + " " + getWidth() + "x" + getHeight();
    }

    /** Color model of {@link #TYPE_BYTE_GRAY} images. */
    static final class GrayColorModel extends ColorModel {
        GrayColorModel() {
            super(8, DataBuffer.TYPE_BYTE, OPAQUE, false);
        }

        static int toGray(int rgb) {
            int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
            return (77 * r + 150 * g + 29 * b + 128) / 256;
        }

        @Override
        public int getRGB(int pixel) {
            int v = pixel & 0xFF;
            return 0xFF000000 | (v << 16) | (v << 8) | v;
        }

        @Override
        public boolean isCompatibleRaster(Raster raster) {
            return raster.getNumBands() == 1 && !raster.isPacked();
        }
    }
}
