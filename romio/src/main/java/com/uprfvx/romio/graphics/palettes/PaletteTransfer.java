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
 * Carries a Pokémon's palette change over to its other sprites (e.g. overworld sprites, box icons),
 * which were drawn with their own palettes in roughly the same colors as its battle sprites.
 * <p>
 * Each color of the other sprite is matched to the closest color of the battle sprite's original
 * palette. It then gets the new color of that slot, as light or dark relative to it as it was to the
 * original. Colors with no close match in the battle palette (e.g. outlines drawn darker than any
 * battle color), and colors matching a slot that didn't change (e.g. eye whites), are kept.
 */
public class PaletteTransfer {

    /**
     * How far (see {@link #distance(Color, Color)}) a color may be from the closest battle sprite color
     * and still follow it. Small sprites use simplified, slightly different colors; this allows for that
     * while leaving unrelated colors (outlines, eyes) alone.
     */
    public static final double MAX_MATCH_DISTANCE = 150;

    /** Colorful colors only match colorful reference colors this close in hue (in degrees). */
    public static final double MAX_MATCH_HUE_DIFFERENCE = 45;

    private PaletteTransfer() {
    }

    /**
     * Returns the color a sprite color should become when a battle sprite palette changes from
     * {@code oldReference} to {@code newReference}. Slot 0 (transparency) of the references is ignored.
     * Returns the color itself (a new Color with the same value) if it should not change.
     */
    public static Color transfer(Color color, Palette oldReference, Palette newReference) {
        int match = closestSlot(color, oldReference);
        if (match < 0 || distance(color, oldReference.get(match)) > MAX_MATCH_DISTANCE) {
            return new Color(color);
        }
        Color oldRef = oldReference.get(match);
        Color newRef = newReference.get(match);
        if (oldRef.equals(newRef)) {
            return new Color(color);
        }
        return relightLike(newRef, oldRef, color);
    }

    /** Returns a copy of the palette with {@link #transfer} applied to each color but slot 0 (transparency). */
    public static Palette transfer(Palette palette, Palette oldReference, Palette newReference) {
        Palette out = new Palette(palette);
        for (int i = 1; i < palette.size(); i++) {
            out.set(i, transfer(palette.get(i), oldReference, newReference));
        }
        return out;
    }

    /**
     * The slot (1 and up) of the reference color closest to the color, or -1 if there is none. When both
     * are colorful, only reference colors of a similar hue count, so e.g. a blue never follows a teal
     * that is merely closest in brightness.
     */
    static int closestSlot(Color color, Palette reference) {
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        double[] hsv = color.toHSV();
        for (int i = 1; i < reference.size(); i++) {
            double[] refHsv = reference.get(i).toHSV();
            if (isColorful(hsv) && isColorful(refHsv) && hueDifference(hsv[0], refHsv[0]) > MAX_MATCH_HUE_DIFFERENCE) {
                continue;
            }
            double d = distance(color, reference.get(i));
            if (d < bestDistance) {
                bestDistance = d;
                best = i;
            }
        }
        return best;
    }

    /**
     * The new reference color, made lighter or darker the way {@code color} is compared with the old
     * reference color (in HSV value), and with saturation scaled the same way.
     */
    static Color relightLike(Color newRef, Color oldRef, Color color) {
        double[] newHsv = newRef.toHSV();
        double[] oldHsv = oldRef.toHSV();
        double[] hsv = color.toHSV();
        double v = newHsv[2];
        if (oldHsv[2] > 0.02) {
            double ratio = hsv[2] / oldHsv[2];
            v = ratio <= 1 ? v * ratio : v + (1 - v) * (1 - 1 / ratio);
        }
        double s = newHsv[1];
        if (oldHsv[1] > 0.05) {
            s = s * Math.min(2, hsv[1] / oldHsv[1]);
        }
        double h = newHsv[0] % 360;
        if (h < 0) {
            h += 360;
        }
        return Color.colorFromHSV(h >= 360 ? 0 : h, clamp01(s), clamp01(v));
    }

    /**
     * A perceptual distance between colors ("redmean"), roughly 0 (same) to 765 (black and white).
     */
    public static double distance(Color a, Color b) {
        double rMean = (a.getComp(0) + b.getComp(0)) / 2.0;
        double dr = a.getComp(0) - b.getComp(0);
        double dg = a.getComp(1) - b.getComp(1);
        double db = a.getComp(2) - b.getComp(2);
        return Math.sqrt((2 + rMean / 256) * dr * dr + 4 * dg * dg + (2 + (255 - rMean) / 256) * db * db);
    }

    private static boolean isColorful(double[] hsv) {
        return hsv[1] > 0.25 && hsv[2] > 0.2;
    }

    /** The difference between two hues, 0 to 180 degrees. */
    private static double hueDifference(double a, double b) {
        double d = Math.abs(a - b) % 360;
        return d > 180 ? 360 - d : d;
    }

    private static double clamp01(double x) {
        return Math.max(0, Math.min(1, x));
    }

}
