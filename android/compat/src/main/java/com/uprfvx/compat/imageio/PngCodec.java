package com.uprfvx.compat.imageio;

import com.uprfvx.compat.awt.image.BufferedImage;
import com.uprfvx.compat.awt.image.ColorModel;
import com.uprfvx.compat.awt.image.DirectColorModel;
import com.uprfvx.compat.awt.image.IndexColorModel;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * A pure-Java PNG reader/writer. Android's own decoder turns every image into ARGB and loses
 * the palette, but the randomizer needs the palette (its order decides the colors in the game).
 * <br>
 * The images produced match what {@code javax.imageio.ImageIO.read} produces on the desktop:
 * <ul>
 *     <li>palette, 8 bits: {@link BufferedImage#TYPE_BYTE_INDEXED}</li>
 *     <li>palette, 1/2/4 bits: {@link BufferedImage#TYPE_BYTE_BINARY}</li>
 *     <li>(short palettes are padded the same way ImageIO pads them)</li>
 *     <li>gray, 1/2/4 bits: {@link BufferedImage#TYPE_BYTE_BINARY} with a gray ramp palette</li>
 *     <li>gray, 8 bits: {@link BufferedImage#TYPE_BYTE_GRAY}</li>
 *     <li>RGB: {@link BufferedImage#TYPE_3BYTE_BGR}; RGBA: {@link BufferedImage#TYPE_4BYTE_ABGR}</li>
 * </ul>
 */
public final class PngCodec {

    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private static final int GRAY = 0, RGB = 2, PALETTE = 3, GRAY_ALPHA = 4, RGBA = 6;

    private PngCodec() {
    }

    public static boolean hasSignature(byte[] header) {
        return header.length >= 8 && Arrays.equals(Arrays.copyOf(header, 8), SIGNATURE);
    }

    public static BufferedImage read(InputStream in) throws IOException {
        DataInputStream din = new DataInputStream(in);
        byte[] sig = new byte[8];
        din.readFully(sig);
        if (!Arrays.equals(sig, SIGNATURE)) {
            throw new IOException("Not a PNG file");
        }

        int width = -1, height = -1, bitDepth = 0, colorType = 0, interlace = 0;
        byte[] plte = null, trns = null;
        ByteArrayOutputStream idat = new ByteArrayOutputStream();

        while (true) {
            int length;
            try {
                length = din.readInt();
            } catch (EOFException e) {
                break;
            }
            byte[] typeBytes = new byte[4];
            din.readFully(typeBytes);
            String type = new String(typeBytes, StandardCharsets.US_ASCII);
            if (length < 0) throw new IOException("Corrupt PNG chunk length");
            byte[] chunk = new byte[length];
            din.readFully(chunk);
            din.readInt(); // CRC, not checked

            switch (type) {
                case "IHDR":
                    width = readInt(chunk, 0);
                    height = readInt(chunk, 4);
                    bitDepth = chunk[8] & 0xFF;
                    colorType = chunk[9] & 0xFF;
                    interlace = chunk[12] & 0xFF;
                    break;
                case "PLTE":
                    plte = chunk;
                    break;
                case "tRNS":
                    trns = chunk;
                    break;
                case "IDAT":
                    idat.write(chunk);
                    break;
                default:
                    break;
            }
            if (type.equals("IEND")) break;
        }
        if (width <= 0 || height <= 0) throw new IOException("PNG has no valid IHDR");

        int channels = channels(colorType);
        int bitsPerPixel = channels * bitDepth;
        byte[] raw = inflate(idat.toByteArray());
        int[][] samples = decodePixels(raw, width, height, bitDepth, channels, bitsPerPixel, interlace == 1);
        return buildImage(width, height, bitDepth, colorType, plte, trns, samples);
    }

    private static int channels(int colorType) throws IOException {
        switch (colorType) {
            case GRAY: return 1;
            case RGB: return 3;
            case PALETTE: return 1;
            case GRAY_ALPHA: return 2;
            case RGBA: return 4;
            default: throw new IOException("Unknown PNG color type " + colorType);
        }
    }

    private static int readInt(byte[] b, int off) {
        return ((b[off] & 0xFF) << 24) | ((b[off + 1] & 0xFF) << 16) | ((b[off + 2] & 0xFF) << 8) | (b[off + 3] & 0xFF);
    }

    private static byte[] inflate(byte[] compressed) throws IOException {
        Inflater inflater = new Inflater();
        inflater.setInput(compressed);
        ByteArrayOutputStream out = new ByteArrayOutputStream(compressed.length * 4);
        byte[] buf = new byte[8192];
        try {
            while (!inflater.finished()) {
                int n = inflater.inflate(buf);
                if (n == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break;
                }
                out.write(buf, 0, n);
            }
        } catch (DataFormatException e) {
            throw new IOException("Corrupt PNG image data", e);
        } finally {
            inflater.end();
        }
        return out.toByteArray();
    }

    /**
     * Returns samples[y*width+x][channel], each sample in its original bit depth
     * (16-bit samples are reduced to 8 bits).
     */
    private static int[][] decodePixels(byte[] raw, int width, int height, int bitDepth, int channels,
                                        int bitsPerPixel, boolean interlaced) throws IOException {
        int[][] out = new int[width * height][];
        int[] pos = {0};
        if (!interlaced) {
            decodePass(raw, pos, width, height, bitDepth, channels, bitsPerPixel, out, width, 0, 0, 1, 1);
        } else {
            int[][] passes = {{0, 0, 8, 8}, {4, 0, 8, 8}, {0, 4, 4, 8}, {2, 0, 4, 4}, {0, 2, 2, 4}, {1, 0, 2, 2},
                    {0, 1, 1, 2}};
            for (int[] p : passes) {
                int pw = (width - p[0] + p[2] - 1) / p[2];
                int ph = (height - p[1] + p[3] - 1) / p[3];
                if (pw <= 0 || ph <= 0) continue;
                decodePass(raw, pos, pw, ph, bitDepth, channels, bitsPerPixel, out, width, p[0], p[1], p[2], p[3]);
            }
        }
        for (int i = 0; i < out.length; i++) {
            if (out[i] == null) out[i] = new int[channels];
        }
        return out;
    }

    private static void decodePass(byte[] raw, int[] pos, int w, int h, int bitDepth, int channels, int bitsPerPixel,
                                   int[][] out, int fullWidth, int x0, int y0, int dx, int dy) throws IOException {
        int stride = (w * bitsPerPixel + 7) / 8;
        int bpp = Math.max(1, bitsPerPixel / 8);
        byte[] prev = new byte[stride];
        byte[] cur = new byte[stride];
        for (int y = 0; y < h; y++) {
            if (pos[0] + 1 + stride > raw.length) throw new IOException("PNG image data is too short");
            int filter = raw[pos[0]++] & 0xFF;
            System.arraycopy(raw, pos[0], cur, 0, stride);
            pos[0] += stride;
            unfilter(filter, cur, prev, bpp);
            for (int x = 0; x < w; x++) {
                int[] px = new int[channels];
                for (int c = 0; c < channels; c++) {
                    px[c] = readSample(cur, x * channels + c, bitDepth);
                }
                out[(y0 + y * dy) * fullWidth + x0 + x * dx] = px;
            }
            byte[] t = prev;
            prev = cur;
            cur = t;
        }
    }

    private static int readSample(byte[] row, int index, int bitDepth) {
        switch (bitDepth) {
            case 8:
                return row[index] & 0xFF;
            case 16:
                return row[index * 2] & 0xFF; // high byte
            default:
                int bitPos = index * bitDepth;
                int b = row[bitPos >> 3] & 0xFF;
                int shift = 8 - bitDepth - (bitPos & 7);
                return (b >> shift) & ((1 << bitDepth) - 1);
        }
    }

    private static void unfilter(int filter, byte[] cur, byte[] prev, int bpp) throws IOException {
        int n = cur.length;
        switch (filter) {
            case 0:
                return;
            case 1:
                for (int i = bpp; i < n; i++) cur[i] = (byte) (cur[i] + cur[i - bpp]);
                return;
            case 2:
                for (int i = 0; i < n; i++) cur[i] = (byte) (cur[i] + prev[i]);
                return;
            case 3:
                for (int i = 0; i < n; i++) {
                    int left = i >= bpp ? cur[i - bpp] & 0xFF : 0;
                    cur[i] = (byte) (cur[i] + ((left + (prev[i] & 0xFF)) >> 1));
                }
                return;
            case 4:
                for (int i = 0; i < n; i++) {
                    int a = i >= bpp ? cur[i - bpp] & 0xFF : 0;
                    int b = prev[i] & 0xFF;
                    int c = i >= bpp ? prev[i - bpp] & 0xFF : 0;
                    int p = a + b - c;
                    int pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
                    int pred = (pa <= pb && pa <= pc) ? a : (pb <= pc ? b : c);
                    cur[i] = (byte) (cur[i] + pred);
                }
                return;
            default:
                throw new IOException("Unknown PNG filter type " + filter);
        }
    }

    private static BufferedImage buildImage(int width, int height, int bitDepth, int colorType, byte[] plte,
                                            byte[] trns, int[][] samples) throws IOException {
        int n = width * height;
        int[] pixels = new int[n];
        int depth8 = bitDepth == 16 ? 8 : bitDepth;

        switch (colorType) {
            case PALETTE: {
                if (plte == null || plte.length < 3) throw new IOException("Palette PNG without PLTE chunk");
                // Same palette layout as ImageIO: PNGMetadata rounds the PLTE length up to 2, 4, 16 or 256
                // entries (filling with black), then PNGImageReader pads it to 2^bitDepth entries by
                // repeating the last entry of that rounded palette.
                int size = 1 << bitDepth;
                int entries = Math.min(plte.length / 3, size);
                int rounded = entries > 16 ? 256 : entries > 4 ? 16 : entries > 2 ? 4 : 2;
                int mapSize = Math.max(rounded, size);
                byte[] r = new byte[mapSize], g = new byte[mapSize], b = new byte[mapSize];
                for (int i = 0; i < entries; i++) {
                    r[i] = plte[i * 3];
                    g[i] = plte[i * 3 + 1];
                    b[i] = plte[i * 3 + 2];
                }
                for (int i = rounded; i < mapSize; i++) {
                    r[i] = r[rounded - 1];
                    g[i] = g[rounded - 1];
                    b[i] = b[rounded - 1];
                }
                IndexColorModel cm;
                if (trns != null) {
                    byte[] a = new byte[mapSize];
                    Arrays.fill(a, (byte) 0xFF);
                    System.arraycopy(trns, 0, a, 0, Math.min(trns.length, mapSize));
                    cm = new IndexColorModel(bitDepth, mapSize, r, g, b, a);
                } else {
                    cm = new IndexColorModel(bitDepth, mapSize, r, g, b);
                }
                for (int i = 0; i < n; i++) pixels[i] = samples[i][0];
                int type = bitDepth == 8 ? BufferedImage.TYPE_BYTE_INDEXED : BufferedImage.TYPE_BYTE_BINARY;
                return BufferedImage.fromPixels(type, cm, width, height, pixels, bitDepth);
            }
            case GRAY: {
                if (depth8 < 8 && trns == null) {
                    int entries = 1 << depth8;
                    byte[] ramp = new byte[entries];
                    for (int i = 0; i < entries; i++) ramp[i] = (byte) (i * 255 / (entries - 1));
                    IndexColorModel cm = new IndexColorModel(depth8, entries, ramp, ramp, ramp);
                    for (int i = 0; i < n; i++) pixels[i] = samples[i][0];
                    return BufferedImage.fromPixels(BufferedImage.TYPE_BYTE_BINARY, cm, width, height, pixels, depth8);
                }
                if (trns == null) {
                    BufferedImage bim = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
                    for (int i = 0; i < n; i++) pixels[i] = scaleTo8(samples[i][0], depth8);
                    return BufferedImage.fromPixels(BufferedImage.TYPE_BYTE_GRAY, bim.getColorModel(), width, height,
                            pixels, 8);
                }
                int transGray = ((trns[0] & 0xFF) << 8 | (trns[1] & 0xFF));
                if (bitDepth == 16) transGray >>= 8;
                for (int i = 0; i < n; i++) {
                    int s = samples[i][0];
                    int v = scaleTo8(s, depth8);
                    int a = s == transGray ? 0 : 0xFF;
                    pixels[i] = (a << 24) | (v << 16) | (v << 8) | v;
                }
                return argbImage(width, height, pixels);
            }
            case GRAY_ALPHA: {
                for (int i = 0; i < n; i++) {
                    int v = samples[i][0];
                    pixels[i] = (samples[i][1] << 24) | (v << 16) | (v << 8) | v;
                }
                return argbImage(width, height, pixels);
            }
            case RGB: {
                int tr = -1, tg = -1, tb = -1;
                if (trns != null && trns.length >= 6) {
                    int shift = bitDepth == 16 ? 8 : 0;
                    tr = (((trns[0] & 0xFF) << 8) | (trns[1] & 0xFF)) >> shift;
                    tg = (((trns[2] & 0xFF) << 8) | (trns[3] & 0xFF)) >> shift;
                    tb = (((trns[4] & 0xFF) << 8) | (trns[5] & 0xFF)) >> shift;
                }
                for (int i = 0; i < n; i++) {
                    int[] s = samples[i];
                    int a = (s[0] == tr && s[1] == tg && s[2] == tb) ? 0 : 0xFF;
                    pixels[i] = (a << 24) | (s[0] << 16) | (s[1] << 8) | s[2];
                }
                if (trns != null) return argbImage(width, height, pixels);
                DirectColorModel cm = new DirectColorModel(24, 0xFF0000, 0xFF00, 0xFF);
                return BufferedImage.fromPixels(BufferedImage.TYPE_3BYTE_BGR, cm, width, height, pixels, 8);
            }
            case RGBA: {
                for (int i = 0; i < n; i++) {
                    int[] s = samples[i];
                    pixels[i] = (s[3] << 24) | (s[0] << 16) | (s[1] << 8) | s[2];
                }
                return argbImage(width, height, pixels);
            }
            default:
                throw new IOException("Unknown PNG color type " + colorType);
        }
    }

    private static int scaleTo8(int v, int bits) {
        return bits == 8 ? v : v * 255 / ((1 << bits) - 1);
    }

    private static BufferedImage argbImage(int width, int height, int[] pixels) {
        ColorModel cm = new DirectColorModel(32, 0xFF0000, 0xFF00, 0xFF, 0xFF000000);
        return BufferedImage.fromPixels(BufferedImage.TYPE_4BYTE_ABGR, cm, width, height, pixels, 8);
    }

    /** Writes the image as a 32-bit RGBA PNG. */
    public static void write(BufferedImage bim, OutputStream out) throws IOException {
        int w = bim.getWidth(), h = bim.getHeight();
        ByteArrayOutputStream rawRows = new ByteArrayOutputStream(h * (w * 4 + 1));
        for (int y = 0; y < h; y++) {
            rawRows.write(0);
            for (int x = 0; x < w; x++) {
                int argb = bim.getRGB(x, y);
                rawRows.write((argb >> 16) & 0xFF);
                rawRows.write((argb >> 8) & 0xFF);
                rawRows.write(argb & 0xFF);
                rawRows.write((argb >>> 24) & 0xFF);
            }
        }
        Deflater deflater = new Deflater();
        deflater.setInput(rawRows.toByteArray());
        deflater.finish();
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        while (!deflater.finished()) {
            int len = deflater.deflate(buf);
            compressed.write(buf, 0, len);
        }
        deflater.end();

        DataOutputStream dout = new DataOutputStream(out);
        dout.write(SIGNATURE);
        ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
        DataOutputStream ih = new DataOutputStream(ihdr);
        ih.writeInt(w);
        ih.writeInt(h);
        ih.writeByte(8);
        ih.writeByte(RGBA);
        ih.writeByte(0);
        ih.writeByte(0);
        ih.writeByte(0);
        writeChunk(dout, "IHDR", ihdr.toByteArray());
        writeChunk(dout, "IDAT", compressed.toByteArray());
        writeChunk(dout, "IEND", new byte[0]);
        dout.flush();
    }

    private static void writeChunk(DataOutputStream out, String type, byte[] data) throws IOException {
        byte[] t = type.getBytes(StandardCharsets.US_ASCII);
        out.writeInt(data.length);
        out.write(t);
        out.write(data);
        CRC32 crc = new CRC32();
        crc.update(t);
        crc.update(data);
        out.writeInt((int) crc.getValue());
    }
}
