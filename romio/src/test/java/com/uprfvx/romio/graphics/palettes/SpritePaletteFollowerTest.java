package com.uprfvx.romio.graphics.palettes;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class SpritePaletteFollowerTest {

    // Gengar in HeartGold: battle palette (body = slots 11-14, mouth/eyes = 5-7), with pixel counts
    private static final int[] GENGAR_FRONT = {0, 0xfff7ff, 0xded6de, 0xbdadbd, 0x6b637b, 0xffb57b, 0xf75239,
            0xce3921, 0xff00ff, 0xff00ff, 0xff00ff, 0xa594ce, 0x846bb5, 0x5a4a8c, 0x4a294a, 0x101010};
    private static final int[] GENGAR_FRONT_PIXELS = {0, 51, 0, 21, 16, 24, 24, 0, 0, 0, 0, 120, 838, 437, 115, 132};
    // its icon (shared palette 2): mostly gray, a little purple
    private static final int[] ICON = {0, 0x7b7b7b, 0xbdbdb4, 0xffffff, 0x7373cd, 0xa4acf6, 0xb4835a, 0xeec58b,
            0xc5ac29, 0xf6f629, 0xf66252, 0x947bcd, 0xc5a4cd, 0xbd299c, 0x62625a, 0x414141};
    private static final int[] ICON_PIXELS = {0, 234, 10, 17, 0, 0, 0, 0, 0, 0, 12, 0, 130, 6, 145, 176};

    private static List<int[]> gengarParts() {
        return Arrays.asList(new int[]{11, 12, 13, 14}, new int[]{5, 6, 7});
    }

    private static Palette pinkGengar() {
        Palette p = new Palette(GENGAR_FRONT);
        p.set(11, new Color(0xff94ff));
        p.set(12, new Color(0xe631e6));
        p.set(13, new Color(0xa4189c));
        p.set(14, new Color(0x620862));
        return p;
    }

    @Test
    public void grayIconBodyFollowsTheBattleBody() {
        SpritePaletteFollower follower = new SpritePaletteFollower(new Palette(GENGAR_FRONT), pinkGengar(),
                gengarParts(), GENGAR_FRONT_PIXELS);
        Palette out = follower.follow(new Palette(ICON), ICON_PIXELS);
        // the gray body shades became pink/magenta
        for (int i : new int[]{1, 14}) {
            double[] hsv = out.get(i).toHSV();
            assertTrue(hsv[1] > 0.4 && (hsv[0] > 270 || hsv[0] < 10), "slot " + i + " " + out.get(i));
        }
        // the body keeps its shading: slot 14 darker than slot 1
        assertTrue(out.get(14).toHSV()[2] < out.get(1).toHSV()[2]);
        // white, outline and the unused slots are kept; the red eyes (their part didn't change) too
        for (int i : new int[]{3, 15, 4, 9, 10}) {
            assertEquals(new Palette(ICON).get(i), out.get(i), "slot " + i);
        }
    }

    @Test
    public void unchangedBattlePalette_ChangesNothing() {
        SpritePaletteFollower follower = new SpritePaletteFollower(new Palette(GENGAR_FRONT),
                new Palette(GENGAR_FRONT), gengarParts(), GENGAR_FRONT_PIXELS);
        assertEquals(new Palette(ICON), follower.follow(new Palette(ICON), ICON_PIXELS));
    }

    @Test
    public void smallGrayDetailsAreKept() {
        // a sprite that is mostly purple, with a small gray detail (e.g. a claw): the gray stays
        int[] pixels = new int[16];
        pixels[12] = 300;
        pixels[1] = 10;
        SpritePaletteFollower follower = new SpritePaletteFollower(new Palette(GENGAR_FRONT), pinkGengar(),
                gengarParts(), GENGAR_FRONT_PIXELS);
        Palette out = follower.follow(new Palette(ICON), pixels);
        assertEquals(new Palette(ICON).get(1), out.get(1));
        assertNotEquals(new Palette(ICON).get(12), out.get(12));
    }
}
