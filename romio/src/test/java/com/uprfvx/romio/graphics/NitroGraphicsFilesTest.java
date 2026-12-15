package com.uprfvx.romio.graphics;

import com.uprfvx.romio.graphics.palettes.Palette;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class NitroGraphicsFilesTest {

    private static void putInt(byte[] b, int offset, int value) {
        for (int i = 0; i < 4; i++) {
            b[offset + i] = (byte) (value >> (8 * i));
        }
    }

    private static void putMagic(byte[] b, int offset, String magic) {
        for (int i = 0; i < 4; i++) {
            b[offset + i] = (byte) magic.charAt(i);
        }
    }

    /** A minimal BTX0 with the layout of HGSS overworld sprites: palettes after the texture data. */
    private static byte[] btx0(int palettes) {
        byte[] b = new byte[0x200];
        putMagic(b, 0, "BTX0");
        int tex0 = 0x14;
        putInt(b, 0x10, tex0);
        putMagic(b, tex0, "TEX0");
        putInt(b, tex0 + 0x30, palettes * 32 >> 3);
        putInt(b, tex0 + 0x34, 0x40);          // palette dictionary
        b[tex0 + 0x40 + 1] = (byte) palettes;
        putInt(b, tex0 + 0x38, 0x100);         // palette data
        return b;
    }

    @Test
    public void btx0PaletteDataOffset_FindsPalettes() {
        assertEquals(0x14 + 0x100, NitroGraphicsFiles.btx0PaletteDataOffset(btx0(2), 2));
    }

    @Test
    public void btx0PaletteDataOffset_RejectsOtherFiles() {
        assertEquals(-1, NitroGraphicsFiles.btx0PaletteDataOffset(btx0(1), 2));
        byte[] notBtx = btx0(2);
        notBtx[0] = 'X';
        assertEquals(-1, NitroGraphicsFiles.btx0PaletteDataOffset(notBtx, 2));
        assertEquals(-1, NitroGraphicsFiles.btx0PaletteDataOffset(new byte[8], 2));
    }

    @Test
    public void readNCLRPalettes_ReadsColors() {
        byte[] b = new byte[0x28 + 3 * 32];
        putMagic(b, 0, "RLCN");
        putMagic(b, 0x10, "TTLP");
        putInt(b, 0x24, 0x10);
        // palette 1, color 2: pure red (0x001F)
        b[0x28 + 32 + 4] = 0x1F;
        Palette[] palettes = NitroGraphicsFiles.readNCLRPalettes(b, 3);
        assertNotNull(palettes);
        assertEquals(255, palettes[1].get(2).getComp(0));
        assertEquals(0, palettes[1].get(2).getComp(1));
        assertNull(NitroGraphicsFiles.readNCLRPalettes(new byte[0x28], 3));
    }

    @Test
    public void ncgr4bppPixelCounts_CountsBothNibbles() {
        byte[] b = new byte[0x30 + 4];
        putMagic(b, 0, "RGCN");
        putMagic(b, 0x10, "RAHC");
        putInt(b, 0x1C, 3);
        putInt(b, 0x28, 4);
        putInt(b, 0x2C, 0x18);
        b[0x30] = 0x21;  // pixels 1, 2
        b[0x31] = 0x11;  // pixels 1, 1
        int[] counts = NitroGraphicsFiles.ncgr4bppPixelCounts(b);
        assertNotNull(counts);
        assertEquals(3, counts[1]);
        assertEquals(1, counts[2]);
        assertEquals(4, counts[0]);
        b[0x1C] = 4; // 8bpp: not handled
        assertNull(NitroGraphicsFiles.ncgr4bppPixelCounts(b));
    }

    @Test
    public void remapNcgr4bpp_ChangesIndexesOfBothNibbles() {
        byte[] b = new byte[0x30 + 2];
        putMagic(b, 0, "RGCN");
        putMagic(b, 0x10, "RAHC");
        putInt(b, 0x1C, 3);
        putInt(b, 0x28, 2);
        putInt(b, 0x2C, 0x18);
        b[0x30] = 0x21;  // pixels 1, 2
        b[0x31] = 0x0F;  // pixels 15, 0
        int[] map = new int[16];
        for (int i = 0; i < 16; i++) {
            map[i] = i;
        }
        map[1] = 7;
        map[2] = 9;
        assertTrue(NitroGraphicsFiles.remapNcgr4bpp(b, map));
        assertEquals((byte) 0x97, b[0x30]);
        assertEquals((byte) 0x0F, b[0x31]);
        assertFalse(NitroGraphicsFiles.remapNcgr4bpp(new byte[0x30], map));
    }

}
