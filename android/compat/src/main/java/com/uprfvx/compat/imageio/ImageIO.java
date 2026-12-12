package com.uprfvx.compat.imageio;

import com.uprfvx.compat.awt.image.BufferedImage;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;

/**
 * Stand-in for {@code javax.imageio.ImageIO}. Reads and writes PNG only, which is the only
 * format the randomizer's bundled graphics use. Like ImageIO, reading an unknown format returns null.
 */
public final class ImageIO {

    private ImageIO() {
    }

    public static BufferedImage read(File input) throws IOException {
        if (input == null) throw new IllegalArgumentException("input == null!");
        if (!input.canRead()) throw new IOException("Can't read input file!");
        try (InputStream in = new FileInputStream(input)) {
            return read(in);
        }
    }

    public static BufferedImage read(URL input) throws IOException {
        if (input == null) throw new IllegalArgumentException("input == null!");
        try (InputStream in = input.openStream()) {
            return read(in);
        }
    }

    public static BufferedImage read(InputStream input) throws IOException {
        if (input == null) throw new IllegalArgumentException("input == null!");
        BufferedInputStream in = new BufferedInputStream(input);
        in.mark(8);
        byte[] header = new byte[8];
        int n = in.read(header);
        in.reset();
        if (n < 8 || !PngCodec.hasSignature(header)) {
            return null;
        }
        return PngCodec.read(in);
    }

    public static boolean write(BufferedImage im, String formatName, File output) throws IOException {
        if (output == null) throw new IllegalArgumentException("output == null!");
        if (!"png".equalsIgnoreCase(formatName)) return false;
        try (OutputStream out = new FileOutputStream(output)) {
            PngCodec.write(im, out);
        }
        return true;
    }

    public static boolean write(BufferedImage im, String formatName, OutputStream output) throws IOException {
        if (!"png".equalsIgnoreCase(formatName)) return false;
        PngCodec.write(im, output);
        return true;
    }
}
