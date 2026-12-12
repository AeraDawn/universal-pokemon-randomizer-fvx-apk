package com.uprfvx.compat.awt.image;

/**
 * Only the transfer type constants of {@code java.awt.image.DataBuffer}.
 * Pixel data is kept inside {@link Raster} instead.
 */
public final class DataBuffer {
    public static final int TYPE_BYTE = 0;
    public static final int TYPE_USHORT = 1;
    public static final int TYPE_SHORT = 2;
    public static final int TYPE_INT = 3;
    public static final int TYPE_FLOAT = 4;
    public static final int TYPE_DOUBLE = 5;
    public static final int TYPE_UNDEFINED = 32;

    private DataBuffer() {
    }
}
