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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Makes another sprite of a Pokémon (an overworld sprite, a box icon) follow the change of its battle
 * sprite's palette, part by part.
 * <p>
 * The other sprite's colors don't simply match the battle sprite's: e.g. vanilla Gengar's icon body is
 * gray where its battle sprite is purple, and Bulbasaur's icon is olive all over. So the other sprite's
 * colors are grouped into families of shades (one hue family per color, and one for grays), and each
 * family is given a part of the battle sprite (body, belly, ... as the palette randomizer knows them):
 * <ul>
 *     <li>a colored family gets the part of the most similar hue (and the larger part, if alike);</li>
 *     <li>a gray family, or a colored one with no part of a similar hue, gets the largest part no other
 *     family got (or else the largest part), if it covers enough of the sprite to be a body part
 *     (otherwise it's e.g. eyes or a highlight, and is kept);</li>
 *     <li>outlines (dark grays) and whites are kept, and so are colors matching a battle sprite color the
 *     randomizer doesn't change (e.g. Pikachu's red cheeks, eyes).</li>
 * </ul>
 * Each shade of a family then takes the new color of the part's shade closest to it in lightness,
 * made as light or dark relative to it as it was to the old color.
 */
public class SpritePaletteFollower {

    /** Below this CIELAB chroma, a color is gray. */
    private static final double GRAY_CHROMA = 12;
    /** Grays darker than this (CIELAB lightness) are outlines/dark shading, and are kept. */
    private static final double OUTLINE_LIGHTNESS = 30;
    /** Grays lighter than this are white (highlights, eyes, teeth), and are kept. */
    private static final double WHITE_LIGHTNESS = 90;
    /** Colors of one family are at most this far apart in hue (degrees), linked one to the next. */
    private static final double FAMILY_HUE_RANGE = 30;
    /** A colored family only gets a part with a hue this close (degrees). */
    private static final double PART_HUE_RANGE = 40;
    /** A family needs to cover this much of the sprite's colored pixels to stand for a part by its size alone. */
    private static final double MIN_BODY_SHARE = 0.15;

    /** A family's shades are at most this far in hue (degrees) from its first. */
    private static final double FAMILY_MAX_SPREAD = 45;
    /** How close (CIELAB) a color must be to an unchanged battle color to be kept as it is. */
    private static final double UNCHANGED_MATCH_DISTANCE = 20;

    private final int[] families = new int[16];
    private final boolean[] inPart = new boolean[16];
    private final Palette oldReference;
    private final Palette newReference;
    private final List<Part> parts = new ArrayList<>();

    /**
     * @param oldReference the battle sprite's palette before randomization
     * @param newReference the battle sprite's palette now
     * @param partSlots    the battle palette's parts, each the palette slots (1-15) of its shades
     * @param pixelCounts  how many pixels of the battle sprite use each palette slot (16 values), or null
     *                     if unknown (then parts count as equally large)
     */
    public SpritePaletteFollower(Palette oldReference, Palette newReference, List<int[]> partSlots,
                                 int[] pixelCounts) {
        this.oldReference = oldReference;
        this.newReference = newReference;
        for (int[] slots : partSlots) {
            int[] valid = Arrays.stream(slots).filter(s -> s >= 1 && s < 16 && s < oldReference.size()
                    && s < newReference.size()).distinct().toArray();
            if (valid.length > 0) {
                parts.add(new Part(valid, pixelCounts));
                for (int v : valid) {
                    inPart[v] = true;
                }
            }
        }
    }

    /**
     * Returns the colors the sprite's palette should have now. Slot 0 (transparency), and slots that
     * should not change, keep their colors.
     *
     * @param palette     the sprite's palette
     * @param pixelCounts how many pixels of the sprite use each palette index (16 values)
     */
    public Palette follow(Palette palette, int[] pixelCounts) {
        return follow(palette, pixelCounts, new boolean[16]);
    }

    /**
     * Like {@link #follow(Palette, int[])}, but the indexes marked in {@code keep} are always kept (e.g.
     * colors shared by every icon palette, which are the icons' outline and highlight colors).
     */
    public Palette follow(Palette palette, int[] pixelCounts, boolean[] keep) {
        Arrays.fill(this.families, -1);
        Palette out = new Palette(palette);
        if (oldReference.equals(newReference) || parts.isEmpty()) {
            return out;
        }

        // group the sprite's colors into families
        double coloredPixels = 0;
        for (int i = 1; i < palette.size() && i < pixelCounts.length; i++) {
            if (!isOutlineOrWhite(palette.get(i))) {
                coloredPixels += pixelCounts[i];
            }
        }
        List<Integer> grays = new ArrayList<>();
        List<Integer> colored = new ArrayList<>();
        for (int i = 1; i < palette.size() && i < pixelCounts.length; i++) {
            // small details matching unchanged battle colors (cheeks, eyes) are kept; large areas are body
            if (pixelCounts[i] == 0 || (i < keep.length && keep[i]) || (pixelCounts[i] < MIN_BODY_SHARE * coloredPixels
                    && matchesUnchangedColor(palette.get(i)))) {
                continue;
            }
            double[] lab = PaletteTransfer.toLab(palette.get(i));
            double chroma = Math.hypot(lab[1], lab[2]);
            if (chroma < GRAY_CHROMA) {
                if (lab[0] >= OUTLINE_LIGHTNESS && lab[0] <= WHITE_LIGHTNESS) {
                    grays.add(i);
                }
            } else {
                colored.add(i);
            }
        }
        List<Family> familyList = new ArrayList<>();
        if (!grays.isEmpty()) {
            familyList.add(new Family(grays, palette, pixelCounts, true));
        }
        colored.sort(Comparator.comparingDouble(i -> hue(palette.get(i))));
        List<Integer> current = new ArrayList<>();
        for (int i : colored) {
            // a family's shades are close in hue to the next one, and not too far from the first
            if (!current.isEmpty() && (hueDifference(hue(palette.get(current.get(current.size() - 1))),
                    hue(palette.get(i))) > FAMILY_HUE_RANGE
                    || hueDifference(hue(palette.get(current.get(0))), hue(palette.get(i))) > FAMILY_MAX_SPREAD)) {
                familyList.add(new Family(current, palette, pixelCounts, false));
                current = new ArrayList<>();
            }
            current.add(i);
        }
        if (!current.isEmpty()) {
            // the hue circle wraps around: reds at both ends belong together
            if (familyList.size() > (grays.isEmpty() ? 0 : 1)) {
                Family first = familyList.get(grays.isEmpty() ? 0 : 1);
                if (hueDifference(hue(palette.get(current.get(current.size() - 1))),
                        hue(palette.get(first.indexes.get(0)))) <= FAMILY_HUE_RANGE) {
                    current.addAll(first.indexes);
                    familyList.remove(first);
                }
            }
            familyList.add(new Family(current, palette, pixelCounts, false));
        }
        double total = familyList.stream().mapToDouble(f -> f.area).sum();
        if (total == 0) {
            return out;
        }

        // colored families: by hue
        familyList.sort(Comparator.comparingDouble((Family f) -> f.area).reversed());
        List<Part> taken = new ArrayList<>();
        double totalPartArea = parts.stream().mapToDouble(p -> p.area).sum();
        for (Family f : familyList) {
            if (f.gray) {
                continue;
            }
            Part best = null;
            double bestScore = Double.MAX_VALUE;
            for (Part p : parts) {
                if (p.gray) {
                    continue;
                }
                double d = hueDifference(f.hue, p.hue);
                if (d > PART_HUE_RANGE) {
                    continue;
                }
                double score = d - 20 * (totalPartArea == 0 ? 0 : p.area / totalPartArea);
                if (score < bestScore) {
                    bestScore = score;
                    best = p;
                }
            }
            if (best != null) {
                f.part = best;
                taken.add(best);
            }
        }
        // the rest: by size
        for (Family f : familyList) {
            if (f.part != null || f.area / total < MIN_BODY_SHARE) {
                continue;
            }
            Part largest = null;
            for (Part p : parts) {
                if (!taken.contains(p) && (largest == null || p.area > largest.area)) {
                    largest = p;
                }
            }
            if (largest == null) {
                // every part was taken by a family of its hue; a family this large still is part of the
                // body (e.g. Gengar's icon: gray body, purple shading), so it shares the largest part
                for (Part p : parts) {
                    if (largest == null || p.area > largest.area) {
                        largest = p;
                    }
                }
            }
            if (largest != null) {
                f.part = largest;
                taken.add(largest);
            }
        }

        int familyNumber = 0;
        for (Family f : familyList) {
            if (f.part == null) {
                continue;
            }
            for (int i : f.indexes) {
                this.families[i] = familyNumber;
            }
            familyNumber++;
            for (int i : f.indexes) {
                Color color = palette.get(i);
                int slot = f.part.closestInLightness(color, oldReference);
                Color oldColor = oldReference.get(slot);
                Color newColor = newReference.get(slot);
                if (!oldColor.equals(newColor)) {
                    out.set(i, PaletteTransfer.relightLike(newColor, oldColor, color));
                }
            }
        }
        return out;
    }

    /**
     * For the last {@link #follow} call: which family each palette index was recolored with (0, 1, ...),
     * or -1 for indexes that were kept. Shades of one family belong to one part of the Pokémon.
     */
    public int[] getFamilies() {
        return families.clone();
    }

    /**
     * Whether the color is (nearly) a battle sprite color that the randomization didn't change and that
     * isn't part of a randomized part, e.g. Pikachu's cheeks, eyes or a mouth: then it's kept.
     */
    private boolean matchesUnchangedColor(Color color) {
        double bestUnchanged = Double.MAX_VALUE;
        double bestPart = Double.MAX_VALUE;
        for (int s = 1; s < oldReference.size() && s < newReference.size(); s++) {
            double d = PaletteTransfer.labDistance(color, oldReference.get(s), 1);
            if (inPart[s]) {
                bestPart = Math.min(bestPart, d);
            } else if (oldReference.get(s).equals(newReference.get(s))) {
                bestUnchanged = Math.min(bestUnchanged, d);
            }
        }
        return bestUnchanged <= UNCHANGED_MATCH_DISTANCE && bestUnchanged < bestPart;
    }

    private static boolean isOutlineOrWhite(Color color) {
        double[] lab = PaletteTransfer.toLab(color);
        return Math.hypot(lab[1], lab[2]) < GRAY_CHROMA && (lab[0] < OUTLINE_LIGHTNESS || lab[0] > WHITE_LIGHTNESS);
    }

    private static double hue(Color c) {
        double[] lab = PaletteTransfer.toLab(c);
        double h = Math.toDegrees(Math.atan2(lab[2], lab[1]));
        return h < 0 ? h + 360 : h;
    }

    private static double hueDifference(double a, double b) {
        double d = Math.abs(a - b) % 360;
        return d > 180 ? 360 - d : d;
    }

    /** A family of shades of the other sprite. */
    private static class Family {
        final List<Integer> indexes;
        final boolean gray;
        final double area;
        final double hue;
        Part part;

        Family(List<Integer> indexes, Palette palette, int[] pixelCounts, boolean gray) {
            this.indexes = indexes;
            this.gray = gray;
            double a = 0, x = 0, y = 0;
            for (int i : indexes) {
                a += pixelCounts[i];
                double h = Math.toRadians(hue(palette.get(i)));
                x += pixelCounts[i] * Math.cos(h);
                y += pixelCounts[i] * Math.sin(h);
            }
            this.area = a;
            double h = Math.toDegrees(Math.atan2(y, x));
            this.hue = h < 0 ? h + 360 : h;
        }
    }

    /** A part of the battle sprite. */
    private class Part {
        final int[] slots;
        final double area;
        final boolean gray;
        final double hue;

        Part(int[] slots, int[] pixelCounts) {
            this.slots = slots;
            double a = 0, x = 0, y = 0, w = 0;
            for (int s : slots) {
                double count = pixelCounts == null ? 1 : pixelCounts[s];
                a += count;
                double[] lab = PaletteTransfer.toLab(oldReference.get(s));
                double chroma = Math.hypot(lab[1], lab[2]);
                if (chroma >= GRAY_CHROMA) {
                    double h = Math.atan2(lab[2], lab[1]);
                    double weight = count + 1;
                    x += weight * Math.cos(h);
                    y += weight * Math.sin(h);
                    w += weight;
                }
            }
            this.area = a;
            this.gray = w == 0;
            double h = Math.toDegrees(Math.atan2(y, x));
            this.hue = h < 0 ? h + 360 : h;
        }

        /** The slot whose old color's lightness is closest to the color's. */
        int closestInLightness(Color color, Palette reference) {
            double l = PaletteTransfer.toLab(color)[0];
            int best = slots[0];
            double bestDistance = Double.MAX_VALUE;
            for (int s : slots) {
                double d = Math.abs(PaletteTransfer.toLab(reference.get(s))[0] - l);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = s;
                }
            }
            return best;
        }
    }

}
