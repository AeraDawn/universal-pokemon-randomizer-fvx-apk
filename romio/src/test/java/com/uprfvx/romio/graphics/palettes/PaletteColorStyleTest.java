package com.uprfvx.romio.graphics.palettes;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

public class PaletteColorStyleTest {

    /** Rounding to whole RGB values moves hues of dark/unsaturated colors a little; this is enough. */
    private static final double HUE_TOLERANCE = 4;

    private static List<Color> sampleColors() {
        List<Color> colors = new ArrayList<>();
        Random random = new Random(1234);
        for (int i = 0; i < 3000; i++) {
            colors.add(new Color(random.nextInt(256), random.nextInt(256), random.nextInt(256)));
        }
        colors.add(new Color(Color.WHITE));
        colors.add(new Color(Color.BLACK));
        colors.add(new Color(255, 0, 0));
        colors.add(new Color(0, 0, 255));
        colors.add(new Color(255, 0, 1)); // hue just under 360
        return colors;
    }

    private static boolean isColorful(Color c) {
        double[] hsv = c.toHSV();
        return hsv[1] > 0.3 && hsv[2] > 0.3;
    }

    @Test
    public void normal_ChangesNothing() {
        for (Color c : sampleColors()) {
            assertEquals(c, PaletteColorStyle.NORMAL.restyle(c));
            assertEquals(c, PaletteColorStyle.NORMAL.relateTo(new Color(200, 30, 30), c, false));
            assertEquals(c, PaletteColorStyle.NORMAL.toneForPart(c, 1));
        }
        assertFalse(PaletteColorStyle.NORMAL.changesColors(false));
        assertTrue(PaletteColorStyle.NORMAL.changesColors(true));
    }

    @Test
    public void pastel_IsLighterAndLessSaturated() {
        for (Color c : sampleColors()) {
            double[] before = c.toHSV();
            double[] after = PaletteColorStyle.PASTEL.restyle(c).toHSV();
            assertTrue(after[2] >= 0.54, "pastel brightness of " + c);
            assertTrue(after[2] >= before[2] - 0.01, "pastel doesn't darken " + c);
            assertTrue(after[1] <= 0.46, "pastel saturation of " + c);
        }
    }

    @Test
    public void neon_IsSaturatedAndBright_AndKeepsNeutralsNeutral() {
        for (Color c : sampleColors()) {
            double[] before = c.toHSV();
            double[] after = PaletteColorStyle.NEON.restyle(c).toHSV();
            assertTrue(after[2] >= before[2] - 0.01, "neon doesn't darken " + c);
            if (PaletteColorStyle.isNeutral(c)) {
                // (near-black colors have coarse saturation steps in whole RGB values)
                assertTrue(after[1] <= before[1] + 0.1, "neutral " + c + " stays neutral");
            } else if (before[1] >= 0.35) {
                assertTrue(after[1] >= 0.74, "neon saturation of " + c);
            }
        }
        assertEquals(Color.WHITE, PaletteColorStyle.NEON.restyle(new Color(Color.WHITE)));
        assertEquals(Color.BLACK, PaletteColorStyle.NEON.restyle(new Color(Color.BLACK)));
    }

    @Test
    public void restyle_KeepsBrightnessOrder() {
        // a palette's shades must stay in order, or the sprite's shading breaks
        Random random = new Random(5);
        for (PaletteColorStyle style : PaletteColorStyle.values()) {
            for (int i = 0; i < 2000; i++) {
                int hueBase = random.nextInt(256);
                Color dark = new Color(hueBase / 3, random.nextInt(60), random.nextInt(80));
                Color light = new Color(Math.min(255, dark.getComp(0) + 60), Math.min(255, dark.getComp(1) + 60),
                        Math.min(255, dark.getComp(2) + 60));
                assertTrue(style.restyle(dark).toHSV()[2] <= style.restyle(light).toHSV()[2] + 0.01,
                        style + ": " + dark + " / " + light);
            }
        }
    }

    @Test
    public void monotone_GivesColorsTheMainHue_ButKeepsNeutrals() {
        Color main = new Color(40, 160, 60);
        double mainHue = main.toHSV()[0];
        for (Color c : sampleColors()) {
            Color after = PaletteColorStyle.MONOTONE.apply(main, c, false);
            if (PaletteColorStyle.isNeutral(c)) {
                assertEquals(c, after, "neutral (e.g. eye white, outline) kept");
            } else if (isColorful(after)) {
                assertTrue(Math.abs(PaletteColorStyle.hueDifference(mainHue, after.toHSV()[0])) <= HUE_TOLERANCE,
                        c + " -> " + after);
            }
        }
        assertFalse(PaletteColorStyle.MONOTONE.allowsAvoidClashing());
    }

    @Test
    public void monotone_PartsGetDifferentTonesOfTheHue() {
        Color shade = new Color(60, 140, 200);
        double hue = shade.toHSV()[0];
        List<Color> parts = new ArrayList<>();
        for (int part = 0; part < 5; part++) {
            Color c = PaletteColorStyle.MONOTONE.toneForPart(shade, part);
            assertTrue(Math.abs(PaletteColorStyle.hueDifference(hue, c.toHSV()[0])) <= HUE_TOLERANCE);
            assertFalse(parts.contains(c), "part " + part + " has its own tone");
            parts.add(c);
        }
        assertEquals(shade, PaletteColorStyle.MONOTONE.toneForPart(shade, 0));
        assertEquals(Color.WHITE, PaletteColorStyle.MONOTONE.toneForPart(new Color(Color.WHITE), 1));
        assertEquals(shade, PaletteColorStyle.PASTEL.toneForPart(shade, 1));
    }

    @Test
    public void monotone_PartToneKeepsShadingOrder() {
        for (int part = 0; part < 7; part++) {
            for (int v = 40; v < 230; v += 10) {
                Color darker = new Color(v / 2, v, v / 3);
                Color lighter = new Color((v + 20) / 2, v + 20, (v + 20) / 3);
                assertTrue(PaletteColorStyle.MONOTONE.toneForPart(darker, part).toHSV()[2]
                        <= PaletteColorStyle.MONOTONE.toneForPart(lighter, part).toHSV()[2] + 0.01);
            }
        }
    }

    @Test
    public void avoidClashing_KeepsHuesCloseOrOpposite() {
        Random random = new Random(77);
        for (PaletteColorStyle style : new PaletteColorStyle[]{PaletteColorStyle.NORMAL, PaletteColorStyle.PASTEL,
                PaletteColorStyle.NEON}) {
            for (int i = 0; i < 300; i++) {
                Color main = style.restyle(Color.colorFromHSV(random.nextDouble() * 359.9, 0.5 + random.nextDouble() / 2,
                        0.5 + random.nextDouble() / 2));
                double mainHue = main.toHSV()[0];
                for (Color c : sampleColors().subList(0, 200)) {
                    Color after = style.apply(main, c, true);
                    if (!isColorful(after) || PaletteColorStyle.isNeutral(main)) {
                        continue;
                    }
                    double d = Math.abs(PaletteColorStyle.hueDifference(mainHue, after.toHSV()[0]));
                    assertTrue(d <= 35 + HUE_TOLERANCE || d >= 150 - HUE_TOLERANCE,
                            style + " main " + main + ", " + c + " -> " + after + " is " + d + " degrees off");
                }
            }
        }
    }

    @Test
    public void relateTo_KeepsColorsThatAlreadyFit() {
        Color main = new Color(220, 60, 40);
        for (Color c : sampleColors()) {
            for (PaletteColorStyle style : PaletteColorStyle.values()) {
                Color once = style.relateTo(main, c, true);
                Color twice = style.relateTo(main, once, true);
                double d = Math.abs(PaletteColorStyle.hueDifference(once.toHSV()[0], twice.toHSV()[0]));
                assertTrue(d <= HUE_TOLERANCE, style + ": " + c + " -> " + once + " -> " + twice);
            }
        }
    }

    @Test
    public void fromOrdinal_UnknownIsNormal() {
        assertEquals(PaletteColorStyle.MONOTONE, PaletteColorStyle.fromOrdinal(3));
        assertEquals(PaletteColorStyle.NORMAL, PaletteColorStyle.fromOrdinal(7));
        assertEquals(PaletteColorStyle.NORMAL, PaletteColorStyle.fromOrdinal(-1));
    }

}
