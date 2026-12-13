package com.uprfvx.romio.graphics.palettes;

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

/**
 * A style for randomized Pokémon palettes, applied to the random colors the palette randomizer picks.
 * Together with "avoid clashing colors" (a separate option, which {@link #MONOTONE} makes unnecessary)
 * it is applied in two steps:
 * <ul>
 *     <li>{@link #restyle(Color)} changes a single color's saturation and brightness (pastel, neon).
 *     Brighter colors stay brighter, so a palette's shading stays readable.</li>
 *     <li>{@link #relateTo(Color, Color, boolean)} changes a color's hue relative to the palette's main
 *     color: the same hue for {@link #MONOTONE}, or no clashing hues when avoiding clashing colors. It is
 *     idempotent, so it can be applied again when e.g. an evolution changes one color.</li>
 * </ul>
 * Neutral colors (white, grays, near-black, e.g. eye whites and outlines) have no meaningful hue; the
 * hue step leaves them as they are, and the other steps keep them neutral.
 * <p>
 * For {@link #MONOTONE}, {@link #toneForPart(Color, int)} gives the separate parts of a sprite different
 * tones of the one hue (darker, lighter, softer), so they stay apart instead of becoming one flat color.
 */
public enum PaletteColorStyle {

    /** The colors as the palette randomizer picks them. */
    NORMAL,
    /** Soft, light colors with little saturation. */
    PASTEL,
    /** Fully saturated, bright colors. */
    NEON,
    /** Shades of one (random) hue per Pokémon; neutral colors are kept. */
    MONOTONE;

    /** Below this saturation, or this brightness, a color counts as neutral (no meaningful hue). */
    private static final double NEUTRAL_SATURATION = 0.10;
    private static final double NEUTRAL_VALUE = 0.12;
    /** {@link #NEON} is fully applied from this much saturation above neutral. */
    private static final double NEON_FADE_IN = 0.25;

    /** When avoiding clashing colors: hue differences allowed around the main color, and around its complement. */
    private static final double ANALOGOUS_RANGE = 35;
    private static final double COMPLEMENTARY_RANGE = 30;

    /**
     * {@link #MONOTONE}: the tone of each part of a sprite, as {brightness change, saturation factor}.
     * A positive brightness change moves that part's shades towards white by that fraction, a negative
     * one towards black; either way the part's own shading is kept. Parts after the last repeat the list.
     */
    private static final double[][] MONOTONE_PART_TONES = {
            {0, 1.0},       // main part: the hue as picked
            {-0.30, 1.15},  // darker, richer
            {0.35, 0.70},   // lighter, softer
            {-0.15, 0.80},  // a bit darker, muted
            {0.20, 1.10},   // a bit lighter, richer
    };

    /** Gets the style with the given ordinal, or {@link #NORMAL} if there is none (e.g. from a newer settings string). */
    public static PaletteColorStyle fromOrdinal(int ordinal) {
        PaletteColorStyle[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NORMAL;
    }

    /** Whether this style, with the given "avoid clashing colors" option, changes any colors. */
    public boolean changesColors(boolean avoidClashing) {
        return this != NORMAL || avoidClashing;
    }

    /** Whether "avoid clashing colors" can be chosen with this style (it has no effect with {@link #MONOTONE}). */
    public boolean allowsAvoidClashing() {
        return this != MONOTONE;
    }

    /**
     * Returns the color with this style's saturation and brightness. Of two colors, the brighter one stays
     * the brighter. Returns a new Color; the argument is not changed.
     */
    public Color restyle(Color color) {
        double[] hsv = color.toHSV();
        double h = hsv[0];
        double s = hsv[1];
        double v = hsv[2];
        switch (this) {
            case PASTEL:
                // lighten towards white and wash out the color, like mixing in white paint
                s = s * 0.45;
                v = v + (1 - v) * 0.55;
                break;
            case NEON:
                // Brightened the same way whatever the saturation, so shades keep their order;
                // saturation is pushed up only for colorful colors, fading in from neutral.
                // (Grays stay gray, black stays black, white stays white.)
                double w = isNeutral(hsv) ? 0
                        : Math.max(0, Math.min(1, (s - NEUTRAL_SATURATION) / NEON_FADE_IN));
                s = s + (0.75 + s * 0.25 - s) * w;
                // lifts mid tones most, near-black and white hardly; always increasing, so order is kept
                v = v + 0.45 * v * (1 - v);
                break;
            default:
                return new Color(color);
        }
        return fromHSV(h, s, v);
    }

    /**
     * Returns the color with its hue fitted to the main color: the main color's hue for {@link #MONOTONE},
     * otherwise, if avoiding clashing colors, a hue close to the main color's or opposite it. Neutral
     * colors, colors that already fit, and all colors when the main color is neutral, are returned
     * unchanged (as new Color objects).
     */
    public Color relateTo(Color main, Color color, boolean avoidClashing) {
        boolean monotone = this == MONOTONE;
        if (!monotone && !avoidClashing) {
            return new Color(color);
        }
        double[] mainHsv = main.toHSV();
        double[] hsv = color.toHSV();
        if (isNeutral(mainHsv) || isNeutral(hsv)) {
            return new Color(color);
        }
        double mainHue = normalizeHue(mainHsv[0]);
        double hue = normalizeHue(hsv[0]);
        double d = hueDifference(mainHue, hue);
        double newHue;
        if (monotone) {
            if (Math.abs(d) <= 1) {
                return new Color(color);
            }
            newHue = mainHue;
        } else {
            double distance = Math.abs(d);
            if (distance <= ANALOGOUS_RANGE || distance >= 180 - COMPLEMENTARY_RANGE) {
                return new Color(color);
            }
            // in the clashing range in between: move to the nearer allowed hue
            double toAnalogous = distance - ANALOGOUS_RANGE;
            double toComplementary = (180 - COMPLEMENTARY_RANGE) - distance;
            double newDistance = toAnalogous <= toComplementary ? ANALOGOUS_RANGE : 180 - COMPLEMENTARY_RANGE;
            newHue = mainHue + Math.signum(d) * newDistance;
        }
        return fromHSV(newHue, hsv[1], hsv[2]);
    }

    /** Restyles a newly picked color, and fits its hue to the main color (which should already be restyled). */
    public Color apply(Color main, Color color, boolean avoidClashing) {
        return relateTo(main, restyle(color), avoidClashing);
    }

    /**
     * {@link #MONOTONE} only (other styles return the color unchanged): the tone of the given part of a
     * sprite (0 = main part). Applied the same way to every shade of the part, so its shading is kept.
     * Neutral colors are returned unchanged.
     */
    public Color toneForPart(Color color, int partNumber) {
        double[] hsv = color.toHSV();
        if (this != MONOTONE || partNumber <= 0 || isNeutral(hsv)) {
            return new Color(color);
        }
        double[] tone = MONOTONE_PART_TONES[partNumber % MONOTONE_PART_TONES.length];
        double v = hsv[2];
        v = tone[0] >= 0 ? v + (1 - v) * tone[0] : v * (1 + tone[0]);
        double s = hsv[1] * tone[1];
        return fromHSV(hsv[0], s, v);
    }

    /** Whether a color is neutral: white, gray or near-black, without a meaningful hue. */
    public static boolean isNeutral(Color color) {
        return isNeutral(color.toHSV());
    }

    private static boolean isNeutral(double[] hsv) {
        return hsv[1] < NEUTRAL_SATURATION || hsv[2] < NEUTRAL_VALUE;
    }

    /** The difference from hue a to hue b, in (-180, 180]. */
    static double hueDifference(double a, double b) {
        double d = (b - a) % 360;
        if (d <= -180) {
            d += 360;
        } else if (d > 180) {
            d -= 360;
        }
        return d;
    }

    /** A hue in [0, 360). */
    private static double normalizeHue(double h) {
        double n = h % 360;
        if (n < 0) {
            n += 360;
        }
        return n >= 360 ? 0 : n;
    }

    private static Color fromHSV(double h, double s, double v) {
        return Color.colorFromHSV(normalizeHue(h), clamp01(s), clamp01(v));
    }

    private static double clamp01(double x) {
        return Math.max(0, Math.min(1, x));
    }

}
