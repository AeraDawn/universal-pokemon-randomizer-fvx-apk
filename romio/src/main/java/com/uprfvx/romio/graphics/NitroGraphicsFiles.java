package com.uprfvx.romio.graphics;

/*----------------------------------------------------------------------------*/
/*--  Part of "Universal Pokemon Randomizer" by Dabomstew                   --*/
/*--  Pokemon and any associated names and the like are                     --*/
/*--  trademark and (C) Nintendo 1996-2012.                                 --*/
/*--                                                                        --*/
/*--  The custom code written here is licensed under the terms of the GPL:  --*/
/*--                                                                        --*/
/*--  This program is free software: you can redistribute it and/or modify  --*/
/*--  it under the terms of the GNU General Public License as published by  --*/
/*--  the Free Software Foundation, either version 3 of the License, or     --*/
/*--  (at your option) any later version.                                   --*/
/*--                                                                        --*/
/*--  This program is distributed in the hope that it will be useful,       --*/
/*--  but WITHOUT ANY WARRANTY; without even the implied warranty of        --*/
/*--  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the          --*/
/*--  GNU General Public License for more details.                          --*/
/*--                                                                        --*/
/*--  You should have received a copy of the GNU General Public License     --*/
/*--  along with this program. If not, see <http://www.gnu.org/licenses/>.  --*/
/*----------------------------------------------------------------------------*/

import com.uprfvx.romio.graphics.palettes.Palette;

import java.util.Arrays;

/**
 * Reads the parts of Nintendo DS ("Nitro") graphics files needed to recolor sprites: palettes in
 * BTX0 textures (e.g. HGSS overworld sprites) and NCLR palette files, and pixel use in NCGR images.
 * Every method checks the file's structure, and returns null/-1 for files that don't look as expected,
 * so callers can leave those alone.
 */
public class NitroGraphicsFiles {

    private NitroGraphicsFiles() {
    }

    /**
     * Returns the offset in a BTX0 file of its palette data, if it holds the expected number of
     * 16-color palettes (one after another from that offset), otherwise -1.
     */
    public static int btx0PaletteDataOffset(byte[] btx, int expectedPalettes) {
        if (btx == null || btx.length < 0x14 || !hasMagic(btx, 0, "BTX0")) {
            return -1;
        }
        int tex0 = readInt(btx, 0x10);
        if (tex0 < 0 || tex0 + 0x3C > btx.length || !hasMagic(btx, tex0, "TEX0")) {
            return -1;
        }
        int paletteDataSize = readInt(btx, tex0 + 0x30) << 3;
        int paletteInfo = tex0 + readInt(btx, tex0 + 0x34);
        int paletteData = tex0 + readInt(btx, tex0 + 0x38);
        if (paletteDataSize != expectedPalettes * 32 || paletteData < 0 || paletteData + paletteDataSize > btx.length
                || paletteInfo < 0 || paletteInfo + 2 > btx.length) {
            return -1;
        }
        // the palette dictionary: one entry per palette
        int paletteCount = btx[paletteInfo + 1] & 0xFF;
        if (paletteCount != expectedPalettes) {
            return -1;
        }
        return paletteData;
    }

    /**
     * Counts how many pixels of a BTX0 file's textures use each of the 16 palette indexes, for files
     * whose textures are all 4bpp (16 colors), or returns null.
     */
    public static int[] btx0PixelCounts(byte[] btx) {
        if (btx == null || btx.length < 0x14 || !hasMagic(btx, 0, "BTX0")) {
            return null;
        }
        int tex0 = readInt(btx, 0x10);
        if (tex0 < 0 || tex0 + 0x3C > btx.length || !hasMagic(btx, tex0, "TEX0")) {
            return null;
        }
        int textureDataSize = ((btx[tex0 + 0x0C] & 0xFF) | (btx[tex0 + 0x0D] & 0xFF) << 8) << 3;
        int textureInfo = tex0 + ((btx[tex0 + 0x0E] & 0xFF) | (btx[tex0 + 0x0F] & 0xFF) << 8);
        int textureData = tex0 + readInt(btx, tex0 + 0x14);
        if (textureData < 0 || textureData + textureDataSize > btx.length || textureInfo + 2 > btx.length) {
            return null;
        }
        // every texture must be 4bpp: read the texture dictionary's parameters
        int count = btx[textureInfo + 1] & 0xFF;
        int dataStart = textureInfo + 12 + count * 4;
        if (dataStart + 4 + count * 8 > btx.length) {
            return null;
        }
        int unitSize = (btx[dataStart] & 0xFF) | (btx[dataStart + 1] & 0xFF) << 8;
        for (int t = 0; t < count; t++) {
            int entry = dataStart + 4 + t * unitSize;
            int params = (btx[entry + 2] & 0xFF) | (btx[entry + 3] & 0xFF) << 8;
            if (((params >> 10) & 7) != 3) {
                return null;
            }
        }
        int[] counts = new int[16];
        for (int i = textureData; i < textureData + textureDataSize; i++) {
            counts[btx[i] & 0xF]++;
            counts[(btx[i] >> 4) & 0xF]++;
        }
        return counts;
    }

    /**
     * For a BTX0 file with only 4bpp textures: how often each palette index (1-15) is drawn next to each
     * other one (left, right, above or below), over all its textures; {@code [a][b]} counts pixels of index a
     * next to a pixel of index b. Transparency (index 0) and pixels of the same index aren't counted. Returns
     * null if the file isn't such a BTX0.
     */
    public static int[][] btx0Neighbors(byte[] btx) {
        if (btx0PixelCounts(btx) == null) {
            return null;
        }
        int tex0 = readInt(btx, 0x10);
        int textureInfo = tex0 + ((btx[tex0 + 0x0E] & 0xFF) | (btx[tex0 + 0x0F] & 0xFF) << 8);
        int textureData = tex0 + readInt(btx, tex0 + 0x14);
        int count = btx[textureInfo + 1] & 0xFF;
        int dataStart = textureInfo + 12 + count * 4;
        int unitSize = (btx[dataStart] & 0xFF) | (btx[dataStart + 1] & 0xFF) << 8;
        int[][] neighbors = new int[16][16];
        for (int t = 0; t < count; t++) {
            int entry = dataStart + 4 + t * unitSize;
            int offset = ((btx[entry] & 0xFF) | (btx[entry + 1] & 0xFF) << 8) << 3;
            int params = (btx[entry + 2] & 0xFF) | (btx[entry + 3] & 0xFF) << 8;
            int width = 8 << ((params >> 4) & 7);
            int height = 8 << ((params >> 7) & 7);
            int start = textureData + offset;
            if (start + width * height / 2 > btx.length) {
                return null;
            }
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int a = pixel4bpp(btx, start, width, x, y);
                    if (a == 0) {
                        continue;
                    }
                    if (x + 1 < width) {
                        countNeighbors(neighbors, a, pixel4bpp(btx, start, width, x + 1, y));
                    }
                    if (y + 1 < height) {
                        countNeighbors(neighbors, a, pixel4bpp(btx, start, width, x, y + 1));
                    }
                }
            }
        }
        return neighbors;
    }

    private static int pixel4bpp(byte[] data, int start, int width, int x, int y) {
        int b = data[start + (y * width + x) / 2] & 0xFF;
        return (x & 1) == 0 ? b & 0xF : b >> 4;
    }

    private static void countNeighbors(int[][] neighbors, int a, int b) {
        if (b != 0 && b != a) {
            neighbors[a][b]++;
            neighbors[b][a]++;
        }
    }

    /** Reads the first {@code count} 16-color palettes of an NCLR file, or returns null if it isn't one. */
    public static Palette[] readNCLRPalettes(byte[] nclr, int count) {
        if (nclr == null || nclr.length < 0x28 || !hasMagic(nclr, 0, "RLCN") || !hasMagic(nclr, 0x10, "TTLP")) {
            return null;
        }
        int dataOffset = 0x18 + readInt(nclr, 0x18 + 0x0C);
        if (dataOffset + count * 32 > nclr.length) {
            return null;
        }
        Palette[] palettes = new Palette[count];
        for (int p = 0; p < count; p++) {
            int start = dataOffset + p * 32;
            palettes[p] = new Palette(Arrays.copyOfRange(nclr, start, start + 32));
        }
        return palettes;
    }

    /**
     * Counts how many pixels of a 4bpp NCGR image use each of the 16 palette indexes, or returns null
     * if it isn't a 4bpp NCGR file.
     */
    public static int[] ncgr4bppPixelCounts(byte[] ncgr) {
        if (ncgr == null || ncgr.length < 0x30 || !hasMagic(ncgr, 0, "RGCN") || !hasMagic(ncgr, 0x10, "RAHC")) {
            return null;
        }
        int bitDepth = readInt(ncgr, 0x1C);
        int dataSize = readInt(ncgr, 0x28);
        int dataOffset = 0x18 + readInt(ncgr, 0x2C);
        if (bitDepth != 3 || dataSize <= 0 || dataOffset + dataSize > ncgr.length) {
            return null;
        }
        int[] counts = new int[16];
        for (int i = dataOffset; i < dataOffset + dataSize; i++) {
            counts[ncgr[i] & 0xF]++;
            counts[(ncgr[i] >> 4) & 0xF]++;
        }
        return counts;
    }

    /**
     * For a 4bpp NCGR image of 8x8 tiles laid out {@code tilesPerRow} per row (e.g. 4 for the 32-pixel wide
     * Pokémon icons): how often each palette index (1-15) is drawn next to each other one (left, right, above
     * or below); {@code [a][b]} counts pixels of index a next to a pixel of index b. Transparency (index 0) and
     * pixels of the same index aren't counted. Returns null if the file isn't a 4bpp NCGR.
     */
    public static int[][] ncgr4bppNeighbors(byte[] ncgr, int tilesPerRow) {
        if (ncgr4bppPixelCounts(ncgr) == null || tilesPerRow <= 0) {
            return null;
        }
        int dataSize = readInt(ncgr, 0x28);
        int dataOffset = 0x18 + readInt(ncgr, 0x2C);
        int tiles = dataSize / 32;
        int width = tilesPerRow * 8;
        int height = (tiles + tilesPerRow - 1) / tilesPerRow * 8;
        int[][] image = new int[height][width];
        for (int t = 0; t < tiles; t++) {
            int tx = (t % tilesPerRow) * 8, ty = (t / tilesPerRow) * 8;
            for (int i = 0; i < 32; i++) {
                int b = ncgr[dataOffset + t * 32 + i] & 0xFF;
                image[ty + i / 4][tx + (i % 4) * 2] = b & 0xF;
                image[ty + i / 4][tx + (i % 4) * 2 + 1] = b >> 4;
            }
        }
        int[][] neighbors = new int[16][16];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (image[y][x] == 0) {
                    continue;
                }
                if (x + 1 < width) {
                    countNeighbors(neighbors, image[y][x], image[y][x + 1]);
                }
                if (y + 1 < height) {
                    countNeighbors(neighbors, image[y][x], image[y + 1][x]);
                }
            }
        }
        return neighbors;
    }

    /**
     * Changes the palette indexes of the pixels of a 4bpp NCGR image in place: a pixel of index i gets
     * index {@code map[i]}. Returns whether the file is a 4bpp NCGR (otherwise nothing is changed).
     */
    public static boolean remapNcgr4bpp(byte[] ncgr, int[] map) {
        if (ncgr4bppPixelCounts(ncgr) == null || map.length != 16) {
            return false;
        }
        int dataSize = readInt(ncgr, 0x28);
        int dataOffset = 0x18 + readInt(ncgr, 0x2C);
        for (int i = dataOffset; i < dataOffset + dataSize; i++) {
            int low = map[ncgr[i] & 0xF] & 0xF;
            int high = map[(ncgr[i] >> 4) & 0xF] & 0xF;
            ncgr[i] = (byte) (low | high << 4);
        }
        return true;
    }

    /** Whether the bytes at the offset are the magic, read backwards or forwards. */
    private static boolean hasMagic(byte[] data, int offset, String magic) {
        if (offset + 4 > data.length) {
            return false;
        }
        for (int i = 0; i < 4; i++) {
            if (data[offset + i] != magic.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    private static int readInt(byte[] data, int offset) {
        return (data[offset] & 0xFF) | (data[offset + 1] & 0xFF) << 8 | (data[offset + 2] & 0xFF) << 16
                | (data[offset + 3] & 0xFF) << 24;
    }

}
