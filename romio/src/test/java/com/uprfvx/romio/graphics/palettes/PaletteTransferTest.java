package com.uprfvx.romio.graphics.palettes;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PaletteTransferTest {

    // Squirtle in HeartGold: its battle sprite palette, and its overworld sprite palette
    private static final int[] SQUIRTLE_FRONT = {0xc5b49c, 0xffffff, 0xcdc5c5, 0xd59452, 0xbd6a00, 0x622900, 0xffe69c,
            0xffd56a, 0xe6ac5a, 0xcd7b29, 0x7b3108, 0xb4f6ee, 0x94d5cd, 0x5aac9c, 0x417362, 0x101010};
    private static final int[] SQUIRTLE_OVERWORLD = {0x000000, 0x204a62, 0x398bbd, 0x5abdf6, 0xdeac31, 0xf6d573,
            0xcd7b18, 0xff08ff, 0xa40831, 0xff08ff, 0xff08ff, 0xff08ff, 0xff08ff, 0x000000, 0xbdbdbd, 0xeeeeff};

    private static Palette palette(int[] rgb) {
        return new Palette(rgb);
    }

    @Test
    public void unchangedReference_ChangesNothing() {
        Palette front = palette(SQUIRTLE_FRONT);
        Palette overworld = palette(SQUIRTLE_OVERWORLD);
        assertEquals(overworld, PaletteTransfer.transfer(overworld, front, new Palette(front)));
    }

    @Test
    public void followsTheMatchingBattleColors_AndKeepsTheRest() {
        Palette front = palette(SQUIRTLE_FRONT);
        Palette recolored = new Palette(front);
        // the body (light blue slots 11-14) becomes red
        recolored.set(11, new Color(0xffb4b4));
        recolored.set(12, new Color(0xe68383));
        recolored.set(13, new Color(0xc54a4a));
        recolored.set(14, new Color(0x7b2020));
        Palette overworld = palette(SQUIRTLE_OVERWORLD);
        Palette out = PaletteTransfer.transfer(overworld, front, recolored);

        // the overworld body blues (slots 1-3) became reddish
        for (int i = 1; i <= 3; i++) {
            double hue = out.get(i).toHSV()[0];
            assertTrue(hue < 20 || hue > 340, "slot " + i + " " + out.get(i));
        }
        // the shell (yellow/orange, unchanged in battle) and the eye/outline colors stay
        for (int i : new int[]{4, 5, 6, 13, 14, 15}) {
            assertEquals(overworld.get(i), out.get(i), "slot " + i);
        }
        // unused filler colors with no match stay
        assertEquals(overworld.get(7), out.get(7));
        // brightness order of the body shades is kept
        assertTrue(out.get(1).toHSV()[2] < out.get(2).toHSV()[2]);
        assertTrue(out.get(2).toHSV()[2] < out.get(3).toHSV()[2]);
    }

    @Test
    public void colorfulColorsOnlyFollowSimilarHues() {
        Palette ref = new Palette(new int[]{0, 0x30c030, 0x3050e0});
        Palette newRef = new Palette(new int[]{0, 0xe03030, 0x30e050});
        // a yellow-green follows the green (similar hue)...
        Color yellowGreen = new Color(0x90d030);
        assertEquals(1, PaletteTransfer.closestSlot(yellowGreen, ref));
        // ...but an orange has no reference color of a similar hue, and is kept
        Color orange = new Color(0xf08020);
        assertEquals(-1, PaletteTransfer.closestSlot(orange, ref));
        assertEquals(orange, PaletteTransfer.transfer(orange, ref, newRef));
    }

    @Test
    public void grayFollowsSlightlyTintedGrayIntoAColor() {
        // Rhyhorn in HeartGold: bluish grays in battle, pure grays in the overworld
        Palette oldRef = new Palette(new int[]{0, 0x8b94a4, 0x5a6273, 0xc5cdd5});
        Palette newRef = new Palette(new int[]{0, 0xd5a441, 0x9c6a20, 0xf6d583});
        Color gray = new Color(0x8b8b8b);
        Color out = PaletteTransfer.transfer(gray, oldRef, newRef);
        double[] hsv = out.toHSV();
        assertTrue(hsv[1] > 0.4, "became colorful: " + out);
        assertTrue(hsv[0] > 25 && hsv[0] < 55, "gold hue: " + out);
    }
}
