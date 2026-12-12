package com.uprfvx.compat;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Compares the compat layer with the real java.awt / javax.imageio (available on the desktop JVM
 * running these tests): every PNG in the randomizer's resources must decode to the same image type,
 * palette, raster layout and pixels, and writing colors into the images must pick the same indices.
 */
class AwtCompatibilityTest {

    private static List<Path> allPngs() throws IOException {
        Path root = Paths.get(System.getProperty("uprRepoRoot", "../.."));
        List<Path> files = new ArrayList<>();
        for (String dir : new String[]{"random/src/main/resources", "romio/src/main/resources"}) {
            try (Stream<Path> s = Files.walk(root.resolve(dir))) {
                s.filter(p -> p.toString().endsWith(".png")).forEach(files::add);
            }
        }
        return files;
    }

    @Test
    void foundResourcePngs() throws IOException {
        assertTrue(allPngs().size() > 100, "expected the randomizer's PNG resources to be found");
    }

    @Test
    void pngsDecodeLikeImageIO() throws IOException {
        List<String> failures = new ArrayList<>();
        for (Path p : allPngs()) {
            java.awt.image.BufferedImage expected = javax.imageio.ImageIO.read(p.toFile());
            com.uprfvx.compat.awt.image.BufferedImage actual = com.uprfvx.compat.imageio.ImageIO.read(p.toFile());
            String err = compare(expected, actual);
            if (err != null) failures.add(p + ": " + err);
        }
        assertTrue(failures.isEmpty(), failures.size() + " PNGs differ:\n" + String.join("\n", failures));
    }

    private static String compare(java.awt.image.BufferedImage x, com.uprfvx.compat.awt.image.BufferedImage y) {
        if (x == null || y == null) return (x == null) == (y == null) ? null : "only one decoder read the file";
        if (x.getWidth() != y.getWidth() || x.getHeight() != y.getHeight()) return "size";
        if (x.getType() != y.getType()) return "type " + x.getType() + " vs " + y.getType();
        boolean xi = x.getColorModel() instanceof java.awt.image.IndexColorModel;
        boolean yi = y.getColorModel() instanceof com.uprfvx.compat.awt.image.IndexColorModel;
        if (xi != yi) return "indexed " + xi + " vs " + yi;
        if (x.getRaster().getNumBands() != y.getRaster().getNumBands()) return "bands";
        if (x.getRaster().getSampleModel().getSampleSize(0) != y.getRaster().getSampleModel().getSampleSize(0))
            return "sample size";
        if (x.getColorModel().getPixelSize() != y.getColorModel().getPixelSize()) return "pixel size";
        if (x.getTransparency() != y.getTransparency()) return "transparency";
        if (xi) {
            java.awt.image.IndexColorModel cx = (java.awt.image.IndexColorModel) x.getColorModel();
            com.uprfvx.compat.awt.image.IndexColorModel cy = (com.uprfvx.compat.awt.image.IndexColorModel) y.getColorModel();
            if (cx.getMapSize() != cy.getMapSize()) return "map size " + cx.getMapSize() + " vs " + cy.getMapSize();
            int[] r1 = new int[cx.getMapSize()], r2 = new int[cy.getMapSize()];
            cx.getRGBs(r1);
            cy.getRGBs(r2);
            if (!Arrays.equals(r1, r2)) return "palette";
            for (int i = 0; i < 256; i++) if (cx.getRGB(i) != cy.getRGB(i)) return "getRGB(" + i + ")";
            if (cx.isCompatibleRaster(x.getData()) != cy.isCompatibleRaster(y.getData())) return "isCompatibleRaster";
        }
        for (int yy = 0; yy < x.getHeight(); yy++) {
            for (int xx = 0; xx < x.getWidth(); xx++) {
                if (x.getRGB(xx, yy) != y.getRGB(xx, yy)) return "pixel " + xx + "," + yy;
                for (int b = 0; b < x.getRaster().getNumBands(); b++) {
                    if (x.getRaster().getSample(xx, yy, b) != y.getRaster().getSample(xx, yy, b))
                        return "sample " + xx + "," + yy + " band " + b;
                }
            }
        }
        if (x.getType() == java.awt.image.BufferedImage.TYPE_BYTE_GRAY) return null;
        // setRGB through a sub-image (which shares its parent's pixels), with random colors
        int w = Math.min(8, x.getWidth()), h = Math.min(8, x.getHeight());
        java.awt.image.BufferedImage sx = x.getSubimage(x.getWidth() - w, x.getHeight() - h, w, h);
        com.uprfvx.compat.awt.image.BufferedImage sy = y.getSubimage(y.getWidth() - w, y.getHeight() - h, w, h);
        Random rnd = new Random(1);
        for (int i = 0; i < 40; i++) {
            int c = rnd.nextInt();
            if (i % 4 == 0) c |= 0xFF000000;
            if (i % 7 == 0) c &= 0x00FFFFFF;
            int px = rnd.nextInt(w), py = rnd.nextInt(h);
            sx.setRGB(px, py, c);
            sy.setRGB(px, py, c);
            if (sx.getRaster().getSample(px, py, 0) != sy.getRaster().getSample(px, py, 0))
                return "setRGB(" + Integer.toHexString(c) + ")";
            if (x.getRGB(x.getWidth() - w + px, x.getHeight() - h + py)
                    != y.getRGB(y.getWidth() - w + px, y.getHeight() - h + py))
                return "sub-image does not share pixels";
        }
        return null;
    }

    @Test
    void indexColorModelMatchesAwt() {
        Random rnd = new Random(7);
        for (int bits : new int[]{1, 2, 4, 8}) {
            int size = 1 << bits;
            byte[] r = new byte[size], g = new byte[size], b = new byte[size], a = new byte[size];
            rnd.nextBytes(r);
            rnd.nextBytes(g);
            rnd.nextBytes(b);
            Arrays.fill(a, (byte) 0xFF);
            a[0] = 0;
            for (boolean alpha : new boolean[]{false, true}) {
                java.awt.image.IndexColorModel ex = alpha ? new java.awt.image.IndexColorModel(bits, size, r, g, b, a)
                        : new java.awt.image.IndexColorModel(bits, size, r, g, b);
                com.uprfvx.compat.awt.image.IndexColorModel ac = alpha
                        ? new com.uprfvx.compat.awt.image.IndexColorModel(bits, size, r, g, b, a)
                        : new com.uprfvx.compat.awt.image.IndexColorModel(bits, size, r, g, b);
                assertEquals(ex.getTransparency(), ac.getTransparency());
                assertEquals(ex.getTransparentPixel(), ac.getTransparentPixel());
                java.awt.image.BufferedImage ei = new java.awt.image.BufferedImage(4, 4,
                        java.awt.image.BufferedImage.TYPE_BYTE_INDEXED, ex);
                com.uprfvx.compat.awt.image.BufferedImage ai = new com.uprfvx.compat.awt.image.BufferedImage(4, 4,
                        com.uprfvx.compat.awt.image.BufferedImage.TYPE_BYTE_INDEXED, ac);
                for (int i = 0; i < 500; i++) {
                    int c = rnd.nextInt();
                    if (i % 3 == 0) c |= 0xFF000000;
                    ei.setRGB(1, 1, c);
                    ai.setRGB(1, 1, c);
                    assertEquals(ei.getRaster().getSample(1, 1, 0), ai.getRaster().getSample(1, 1, 0),
                            "bits=" + bits + " alpha=" + alpha + " color=" + Integer.toHexString(c));
                }
            }
        }
    }

    @Test
    void byteBinaryDefaultsMatchAwt() {
        java.awt.image.BufferedImage ex = new java.awt.image.BufferedImage(16, 8,
                java.awt.image.BufferedImage.TYPE_BYTE_BINARY);
        com.uprfvx.compat.awt.image.BufferedImage ac = new com.uprfvx.compat.awt.image.BufferedImage(16, 8,
                com.uprfvx.compat.awt.image.BufferedImage.TYPE_BYTE_BINARY);
        java.awt.Graphics2D g1 = ex.createGraphics();
        g1.setColor(java.awt.Color.WHITE);
        g1.fillRect(0, 0, 16, 8);
        com.uprfvx.compat.awt.Graphics2D g2 = ac.createGraphics();
        g2.setColor(com.uprfvx.compat.awt.Color.WHITE);
        g2.fillRect(0, 0, 16, 8);
        ex.setRGB(3, 3, 0xff000000);
        ac.setRGB(3, 3, 0xff000000);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) {
                assertEquals(ex.getRGB(x, y), ac.getRGB(x, y));
                assertEquals(ex.getRaster().getSample(x, y, 0), ac.getRaster().getSample(x, y, 0));
            }
        }
        assertEquals(ex.getRaster().getSampleModel().getSampleSize(0), ac.getRaster().getSampleModel().getSampleSize(0));
    }

    @Test
    void drawImageCopiesArgbLikeAwt() {
        Random rnd = new Random(3);
        java.awt.image.BufferedImage es = new java.awt.image.BufferedImage(20, 12, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        com.uprfvx.compat.awt.image.BufferedImage as = new com.uprfvx.compat.awt.image.BufferedImage(20, 12,
                com.uprfvx.compat.awt.image.BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 12; y++) {
            for (int x = 0; x < 20; x++) {
                int c = rnd.nextBoolean() ? (0xFF000000 | rnd.nextInt()) : 0;
                es.setRGB(x, y, c);
                as.setRGB(x, y, c);
            }
        }
        java.awt.image.BufferedImage ed = new java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        com.uprfvx.compat.awt.image.BufferedImage ad = new com.uprfvx.compat.awt.image.BufferedImage(16, 16,
                com.uprfvx.compat.awt.image.BufferedImage.TYPE_INT_ARGB);
        ed.createGraphics().drawImage(es, 2, 3, null);
        ad.createGraphics().drawImage(as, 2, 3, null);
        ed.getGraphics().drawImage(es, 0, 0, 8, 4, 10, 5, 18, 9, null);
        ad.getGraphics().drawImage(as, 0, 0, 8, 4, 10, 5, 18, 9, null);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                assertEquals(ed.getRGB(x, y), ad.getRGB(x, y), "pixel " + x + "," + y);
            }
        }
    }

    @Test
    void pngWriteRoundTrips() throws IOException {
        com.uprfvx.compat.awt.image.BufferedImage img = new com.uprfvx.compat.awt.image.BufferedImage(9, 5,
                com.uprfvx.compat.awt.image.BufferedImage.TYPE_INT_ARGB);
        Random rnd = new Random(5);
        for (int y = 0; y < 5; y++) for (int x = 0; x < 9; x++) img.setRGB(x, y, rnd.nextInt());
        File f = File.createTempFile("compat", ".png");
        try {
            assertTrue(com.uprfvx.compat.imageio.ImageIO.write(img, "png", f));
            java.awt.image.BufferedImage back = javax.imageio.ImageIO.read(f);
            for (int y = 0; y < 5; y++) for (int x = 0; x < 9; x++) assertEquals(img.getRGB(x, y), back.getRGB(x, y));
        } finally {
            f.delete();
        }
    }
}
