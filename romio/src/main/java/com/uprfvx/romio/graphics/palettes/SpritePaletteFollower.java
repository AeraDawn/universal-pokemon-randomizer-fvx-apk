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
 *     <li>large families (body areas) are assigned all together, to the parts (or kept) so that hues
 *     match and the shares of the sprite they cover match the shares the parts cover in the battle
 *     sprite as well as possible (see {@link #assignmentCost});</li>
 *     <li>a small colored family (a detail) gets the part of the most similar hue; small gray ones are
 *     kept;</li>
 *     <li>outlines (dark grays) and whites are kept, and so are small details (mouths, blushes, cheeks,
 *     eyes) unless the battle color closest to them in hue is that of a randomized part.</li>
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
    /** ...or, for a large family with no part of comparable size that close, this close. */
    private static final double WIDE_PART_HUE_RANGE = 70;
    /** A family needs to cover this much of the sprite's colored pixels to stand for a part by its size alone. */
    private static final double MIN_BODY_SHARE = 0.15;

    /** A family's shades are at most this far in hue (degrees) from its first. */
    private static final double FAMILY_MAX_SPREAD = 45;

    /** A small color this close (CIELAB) to a large colored area's color is a shade of it, not a detail. */
    private static final double SHADE_DISTANCE = 18;
    /** A small detail only follows a part whose color is this close in hue (degrees). */
    private static final double SMALL_DETAIL_HUE_RANGE = 30;

    private String lastDescription = "";
    private final int[] referencePixelCounts;
    private final int[] families = new int[16];
    private final int[] assignedParts = new int[16];
    private final boolean[] inPart = new boolean[16];
    private final Palette oldReference;
    private final Palette newReference;
    private final List<Part> parts = new ArrayList<>();
    /** Areas of the battle sprite that aren't recolored (see buildFixedGroups). */
    private final List<Part> fixedGroups = new ArrayList<>();

    /**
     * @param oldReference the battle sprite's palette before randomization
     * @param newReference the battle sprite's palette now
     * @param partSlots    the battle palette's parts, each the palette slots (1-15) of its shades
     * @param pixelCounts  how many pixels of the battle sprite use each palette slot (16 values), or null
     *                     if unknown (then parts count as equally large)
     */
    public SpritePaletteFollower(Palette oldReference, Palette newReference, List<int[]> partSlots,
                                 int[] pixelCounts) {
        this.referencePixelCounts = pixelCounts;
        this.oldReference = oldReference;
        this.newReference = newReference;
        for (int n = 0; n < partSlots.size(); n++) {
            int[] valid = Arrays.stream(partSlots.get(n)).filter(s -> s >= 1 && s < 16 && s < oldReference.size()
                    && s < newReference.size()).distinct().toArray();
            if (valid.length > 0) {
                Part part = new Part(valid, pixelCounts);
                part.number = n;
                parts.add(part);
                for (int v : valid) {
                    inPart[v] = true;
                }
            }
        }
        buildFixedGroups();
    }

    /**
     * The battle sprite's areas the randomizer doesn't recolor (not in any part; not outline or white),
     * grouped like the sprite's families: one gray group, and colored ones by hue. E.g. Charizard's cream
     * belly, Squirtle's shell. A large area of another sprite can match one of these, and is then kept.
     */
    private void buildFixedGroups() {
        if (referencePixelCounts == null) {
            return;
        }
        List<Integer> grays = new ArrayList<>();
        List<Integer> colored = new ArrayList<>();
        for (int s = 1; s < oldReference.size() && s < referencePixelCounts.length; s++) {
            if (inPart[s] || referencePixelCounts[s] == 0 || isOutlineOrWhite(oldReference.get(s))) {
                continue;
            }
            double[] lab = PaletteTransfer.toLab(oldReference.get(s));
            (Math.hypot(lab[1], lab[2]) < GRAY_CHROMA ? grays : colored).add(s);
        }
        if (!grays.isEmpty()) {
            fixedGroups.add(new Part(grays.stream().mapToInt(Integer::intValue).toArray(), referencePixelCounts));
        }
        colored.sort(Comparator.comparingDouble(s -> hue(oldReference.get(s))));
        List<Integer> current = new ArrayList<>();
        for (int s : colored) {
            if (!current.isEmpty() && hueDifference(hue(oldReference.get(current.get(current.size() - 1))),
                    hue(oldReference.get(s))) > FAMILY_HUE_RANGE) {
                fixedGroups.add(new Part(current.stream().mapToInt(Integer::intValue).toArray(), referencePixelCounts));
                current = new ArrayList<>();
            }
            current.add(s);
        }
        if (!current.isEmpty()) {
            fixedGroups.add(new Part(current.stream().mapToInt(Integer::intValue).toArray(), referencePixelCounts));
        }
        for (Part g : fixedGroups) {
            g.number = -1;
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
        Arrays.fill(this.assignedParts, -1);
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
            // Small details (mouths, blushes, cheeks, eyes) are kept unless they clearly have the color
            // of a randomized part; large areas are body, and follow it.
            if (pixelCounts[i] == 0 || (i < keep.length && keep[i])) {
                continue;
            }
            double[] lab = PaletteTransfer.toLab(palette.get(i));
            double chroma = Math.hypot(lab[1], lab[2]);
            // a small colored detail is kept unless it belongs to a randomized part (grays are judged as a
            // whole family below: a body's gray shades are each small)
            if (chroma >= GRAY_CHROMA && pixelCounts[i] < MIN_BODY_SHARE * coloredPixels
                    && !isShadeOfLargerColor(palette, pixelCounts, i, coloredPixels)
                    && !smallDetailFollowsPart(palette.get(i))) {
                continue;
            }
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
                    || hueDifference(hue(palette.get(current.get(0))), hue(palette.get(i))) > FAMILY_MAX_SPREAD
                    || !similarStrength(palette.get(current.get(current.size() - 1)), palette.get(i)))) {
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

        familyList.sort(Comparator.comparingDouble((Family f) -> f.area).reversed());
        double totalPartArea = parts.stream().mapToDouble(p -> p.area).sum();
        double referenceArea = referenceBodyArea();

        // small families (details): a colored one takes the part of the most similar hue; gray ones are kept
        List<Family> large = new ArrayList<>();
        for (Family f : familyList) {
            if (f.area / total >= MIN_BODY_SHARE) {
                large.add(f);
            } else if (!f.gray) {
                f.part = bestPartByHue(f, 0, PART_HUE_RANGE, totalPartArea, total);
            }
        }
        // large families (body areas): the best assignment of all of them together (see assignmentCost)
        if (!large.isEmpty()) {
            int options = parts.size() + fixedGroups.size() + 1; // a part, a fixed area (kept), or kept
            int[] choice = new int[large.size()];
            int[] best = null;
            double bestCost = Double.MAX_VALUE;
            while (true) {
                double cost = assignmentCost(large, choice, total, referenceArea);
                if (cost < bestCost) {
                    bestCost = cost;
                    best = choice.clone();
                }
                int k = 0;
                while (k < choice.length && ++choice[k] == options) {
                    choice[k] = 0;
                    k++;
                }
                if (k == choice.length) {
                    break;
                }
            }
            for (int k = 0; k < large.size(); k++) {
                large.get(k).part = best[k] < parts.size() ? parts.get(best[k]) : null; // else kept
            }
        }

        StringBuilder description = new StringBuilder();
        for (Family f : familyList) {
            description.append(f.gray ? "gray" : String.format("hue %.0f", f.hue)).append(' ')
                    .append(f.indexes).append(String.format(" (%.0f%%) -> ", 100 * f.area / total))
                    .append(f.part == null ? "kept" : Arrays.toString(f.part.slots)
                            + String.format(" (hue %.0f, %.0f%%)", f.part.hue, 100 * f.part.area / Math.max(1, totalPartArea)))
                    .append("; ");
        }
        lastDescription = description.toString();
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
                int slot = shadesMatchAcrossParts && !f.gray ? closestSimilarPartSlot(color, f.part)
                        : f.part.closestInLightness(color, oldReference);
                if (slot < 0) {
                    this.families[i] = -1;
                    continue; // closest to an area that isn't recolored: kept
                }
                assignedParts[i] = partOfSlot(slot, f.part).number;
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
    /**
     * For the last {@link #follow} call: the part (index in the constructor's part list) each palette index
     * follows, or -1 for kept indexes.
     */
    public int[] getAssignedParts() {
        return assignedParts.clone();
    }

    /**
     * Recolors the sprite's palette with an explicit assignment instead of working it out: each palette
     * index follows the given part (index in the constructor's part list), or keeps its color (-1). The old
     * colors of a part's indexes are replaced outright by the part's new battle sprite colors: the shades,
     * from dark to light, take the part's shades in the same order (each the closest in lightness, see
     * {@code matchShades}), without adjusting the new colors. A part whose colors didn't change keeps the
     * sprite's colors. Afterwards {@link #getFamilies()} gives the part per index, so the shades of one part
     * are treated together.
     */
    public Palette followAssigned(Palette palette, int[] partOfIndex) {
        return followAssigned(palette, partOfIndex, null, null, null);
    }

    /**
     * Like {@link #followAssigned(Palette, int[])}, taking care of the sprite's lines: its outline colors
     * (marked in {@code outline}: drawn mostly on its edge) and, if {@code neighbors} is given, the colors
     * that were clearly darker than the colors drawn next to them (lines inside the sprite, e.g. between body
     * parts). A line of a part starts from its matching new shade and takes a darker shade of the part if
     * needed, so it stays clearly darker than the new colors it is drawn next to, not much more saturated than
     * them, and not much lighter than it was; if no shade of the part does, it takes the darkest color of the
     * new battle palette (the battle sprite's own outline). So lines never end up lighter or louder than what
     * they separate, e.g. when the randomizer made all of a part's shades light. Lines of no part (-1) keep
     * their color, unless the new colors next to them make it stand out; then they take that darkest color
     * too. {@code neighbors[a][b]} says how often index a is drawn next to index b. With {@code pixelCounts}
     * (how many pixels of the sprite use each index), the shades of a part are matched around its main shade:
     * the sprite's most used shade of the part takes the battle sprite's most used one, and the others the
     * ones about as much lighter or darker (e.g. an icon drawn lighter overall than the battle sprite).
     */
    public Palette followAssigned(Palette palette, int[] partOfIndex, boolean[] outline, int[][] neighbors,
                                  int[] pixelCounts) {
        Arrays.fill(this.families, -1);
        Arrays.fill(this.assignedParts, -1);
        Palette out = new Palette(palette);
        StringBuilder description = new StringBuilder("assigned");
        boolean[] lines = lineColors(palette, outline, neighbors);
        List<int[]> lineTasks = new ArrayList<>();   // {index, part number, matched shade position}
        List<double[]> partFills = new ArrayList<>(); // per task: the part's fill lightness and chroma
        for (Part part : parts) {
            List<Integer> indexes = new ArrayList<>();
            for (int i = 1; i < palette.size() && i < partOfIndex.length; i++) {
                if (partOfIndex[i] == part.number) {
                    indexes.add(i);
                    families[i] = part.number;
                    assignedParts[i] = part.number;
                }
            }
            int[] slots = part.shadesDarkToLight();
            boolean changed = false;
            for (int s : slots) {
                changed |= !oldReference.get(s).equals(newReference.get(s));
            }
            if (indexes.isEmpty() || slots.length == 0 || !changed) {
                continue;
            }
            // the old colors are dropped: each shade takes the new color of the matching shade of the part
            indexes.sort(Comparator.comparingDouble(i -> lightness(palette.get(i))));
            List<Integer> fills = new ArrayList<>();
            for (int i : indexes) {
                if (!lines[i]) {
                    fills.add(i);
                }
            }
            int[] match = matchShades(indexes, palette, slots, mainShadeShift(fills, palette, slots, pixelCounts));
            double fillLightness = Double.MAX_VALUE, fillChroma = 0;
            boolean anyFill = false;
            for (int k = 0; k < indexes.size(); k++) {
                Color color = newReference.get(slots[match[k]]);
                out.set(indexes.get(k), color);
                if (!lines[indexes.get(k)]) {
                    double[] lab = PaletteTransfer.toLab(color);
                    fillLightness = Math.min(fillLightness, lab[0]);
                    fillChroma = Math.max(fillChroma, Math.hypot(lab[1], lab[2]));
                    anyFill = true;
                }
            }
            if (!anyFill) {
                fillChroma = Double.MAX_VALUE;
            }
            for (int k = 0; k < indexes.size(); k++) {
                if (lines[indexes.get(k)]) {
                    lineTasks.add(new int[]{indexes.get(k), part.number, match[k]});
                    partFills.add(new double[]{fillLightness, fillChroma});
                }
            }
            description.append(' ').append(part.number).append(':').append(indexes);
        }
        // lines last, once the colors next to them are known
        for (int t = 0; t < lineTasks.size(); t++) {
            int i = lineTasks.get(t)[0];
            Part part = null;
            for (Part p : parts) {
                if (p.number == lineTasks.get(t)[1]) {
                    part = p;
                }
            }
            double fillLightness = partFills.get(t)[0], fillChroma = partFills.get(t)[1];
            double[] around = colorsAround(i, out, lines, neighbors);
            if (around != null) {
                fillLightness = around[0];
                fillChroma = around[1];
            }
            // and it stays about as dark as it was
            double darkEnough = Math.min(fillLightness - LINE_DARKER, lightness(palette.get(i)) + LINE_LIGHTER);
            int[] slots = part.shadesDarkToLight();
            Color chosen = null;
            for (int p = Math.min(lineTasks.get(t)[2], slots.length - 1); p >= 0 && chosen == null; p--) {
                Color color = newReference.get(slots[p]);
                double[] lab = PaletteTransfer.toLab(color);
                boolean marked = outline != null && i < outline.length && outline[i];
                // marked outlines also stay about as saturated as what they surround; lines found by their
                // darkness only need to stay darker (they may be a part's dark, saturated shading)
                if (lab[0] <= darkEnough && (!marked || Math.hypot(lab[1], lab[2]) <= fillChroma + LINE_MORE_SATURATED)) {
                    chosen = color;
                }
            }
            out.set(i, chosen != null ? chosen : darkestBattleColor());
        }
        // kept lines: only if the colors next to them changed and now make them stand out
        if (neighbors != null && !oldReference.equals(newReference)) {
            for (int i = 1; i < out.size() && i < partOfIndex.length && i < neighbors.length; i++) {
                if (!lines[i] || partOfIndex[i] >= 0) {
                    continue;
                }
                boolean aroundChanged = false;
                for (int j = 1; j < out.size() && j < neighbors[i].length; j++) {
                    aroundChanged |= neighbors[i][j] > 0 && !out.get(j).equals(palette.get(j));
                }
                double[] around = colorsAround(i, out, lines, neighbors);
                if (!aroundChanged || around == null) {
                    continue;
                }
                double[] lab = PaletteTransfer.toLab(out.get(i));
                boolean marked = outline != null && i < outline.length && outline[i];
                if (lab[0] > around[0] - LINE_DARKER
                        || (marked && Math.hypot(lab[1], lab[2]) > around[1] + LINE_MORE_SATURATED)) {
                    out.set(i, darkestBattleColor());
                }
            }
        }
        lastDescription = description.toString();
        return out;
    }

    /** A color is a line inside the sprite if it was at least this much darker (L*) than what is next to it, */
    private static final double LINE_CONTRAST = 12;
    /** ... and not lighter than this. */
    private static final double LINE_MAX_LIGHTNESS = 60;

    /**
     * The sprite's line colors: the marked outlines and, with {@code neighbors}, the colors that were clearly
     * darker than the colors drawn next to them (on average, weighted by how often).
     */
    private static boolean[] lineColors(Palette palette, boolean[] outline, int[][] neighbors) {
        boolean[] lines = new boolean[palette.size()];
        for (int i = 1; i < lines.length; i++) {
            lines[i] = outline != null && i < outline.length && outline[i];
            if (lines[i] || neighbors == null || i >= neighbors.length) {
                continue;
            }
            double l = 0, w = 0;
            for (int j = 1; j < palette.size() && j < neighbors[i].length; j++) {
                if (neighbors[i][j] > 0) {
                    l += neighbors[i][j] * lightness(palette.get(j));
                    w += neighbors[i][j];
                }
            }
            double own = lightness(palette.get(i));
            lines[i] = w > 0 && own < LINE_MAX_LIGHTNESS && l / w - own >= LINE_CONTRAST;
        }
        return lines;
    }

    /** The darkest color of the new battle palette that the battle sprite uses (its outline color). */
    private Color darkestBattleColor() {
        Color darkest = null;
        for (int s = 1; s < newReference.size(); s++) {
            if ((referencePixelCounts == null || referencePixelCounts[s] > 0)
                    && (darkest == null || lightness(newReference.get(s)) < lightness(darkest))) {
                darkest = newReference.get(s);
            }
        }
        return darkest != null ? darkest : new Color(0);
    }

    /** How much darker (CIELAB L*) than what it is drawn next to a line stays. */
    private static final double LINE_DARKER = 6;
    /** How much lighter (CIELAB L*) than it was a line may get. */
    private static final double LINE_LIGHTER = 10;
    /** How much more saturated (CIELAB chroma) than what it is drawn next to a line may be. */
    private static final double LINE_MORE_SATURATED = 15;

    /** A color next to a line counts for its lightness if it is at least this share of what is next to it. */
    private static final double MAJOR_NEIGHBOR = 0.15;

    /**
     * What an index is drawn next to, in the new colors: the lightness (CIELAB L*) of the darkest color that
     * is a fair share of it, and the average chroma, weighted by how often. Lines and transparency aren't
     * counted. Null if unknown.
     */
    private static double[] colorsAround(int i, Palette colors, boolean[] outline, int[][] neighbors) {
        if (neighbors == null || i >= neighbors.length) {
            return null;
        }
        double total = 0;
        for (int j = 1; j < colors.size() && j < neighbors[i].length; j++) {
            boolean otherOutline = outline != null && j < outline.length && outline[j];
            if (!otherOutline) {
                total += neighbors[i][j];
            }
        }
        if (total == 0) {
            return null;
        }
        double darkest = Double.MAX_VALUE, c = 0;
        for (int j = 1; j < colors.size() && j < neighbors[i].length; j++) {
            boolean otherOutline = outline != null && j < outline.length && outline[j];
            if (neighbors[i][j] > 0 && !otherOutline) {
                double[] lab = PaletteTransfer.toLab(colors.get(j));
                if (neighbors[i][j] >= MAJOR_NEIGHBOR * total) {
                    darkest = Math.min(darkest, lab[0]);
                }
                c += neighbors[i][j] * Math.hypot(lab[1], lab[2]);
            }
        }
        return new double[]{darkest, c / total};
    }

    /** Lightness (CIELAB L*) of a color, only to order and match shades. */
    private static double lightness(Color color) {
        return PaletteTransfer.toLab(color)[0];
    }

    /**
     * How much lighter (L*) the battle sprite's main (most used) shade of a part is than the sprite's main
     * shade of it, to match the other shades around them; 0 without pixel counts.
     */
    private double mainShadeShift(List<Integer> indexes, Palette palette, int[] slots, int[] pixelCounts) {
        if (pixelCounts == null || referencePixelCounts == null) {
            return 0;
        }
        int mainIndex = -1, mainSlot = -1;
        for (int i : indexes) {
            if (i < pixelCounts.length && (mainIndex < 0 || pixelCounts[i] > pixelCounts[mainIndex])) {
                mainIndex = i;
            }
        }
        for (int s : slots) {
            if (mainSlot < 0 || referencePixelCounts[s] > referencePixelCounts[mainSlot]) {
                mainSlot = s;
            }
        }
        if (mainIndex < 0 || mainSlot < 0 || pixelCounts[mainIndex] == 0) {
            return 0;
        }
        return lightness(oldReference.get(mainSlot)) - lightness(palette.get(mainIndex));
    }

    /** How much farther a shade may go so it doesn't share a color with a clearly lighter/darker one. */
    private static final double SHADE_MERGE_PENALTY = 10;
    /** Shades this far apart in lightness are clearly different. */
    private static final double DIFFERENT_SHADES = 8;

    /**
     * Matches the sprite's shades of a part (sorted dark to light) with the part's shades (dark to light,
     * as {@code slots}), keeping their order: the darkest stays the darkest and so on. Each takes the shade
     * closest in lightness (the sprite's shifted by {@code shift}), but clearly different shades only share one
     * when that is much closer. Returns, per sprite shade, the position in {@code slots}.
     */
    private int[] matchShades(List<Integer> indexes, Palette palette, int[] slots, double shift) {
        int n = indexes.size(), m = slots.length;
        double[] spriteL = new double[n];
        for (int k = 0; k < n; k++) {
            spriteL[k] = lightness(palette.get(indexes.get(k))) + shift;
        }
        double[] partL = new double[m];
        for (int j = 0; j < m; j++) {
            partL[j] = lightness(oldReference.get(slots[j]));
        }
        double[][] cost = new double[n][m];
        int[][] from = new int[n][m];
        for (int k = 0; k < n; k++) {
            for (int j = 0; j < m; j++) {
                double own = Math.abs(spriteL[k] - partL[j]);
                if (k == 0) {
                    cost[k][j] = own;
                    continue;
                }
                cost[k][j] = Double.MAX_VALUE;
                for (int p = 0; p <= j; p++) {
                    double c = cost[k - 1][p] + own;
                    if (p == j && spriteL[k] - spriteL[k - 1] > DIFFERENT_SHADES) {
                        c += SHADE_MERGE_PENALTY;
                    }
                    if (c < cost[k][j]) {
                        cost[k][j] = c;
                        from[k][j] = p;
                    }
                }
            }
        }
        int[] match = new int[n];
        int best = 0;
        for (int j = 1; j < m; j++) {
            if (cost[n - 1][j] < cost[n - 1][best]) {
                best = j;
            }
        }
        for (int k = n - 1; k >= 0; k--) {
            match[k] = best;
            best = from[k][best];
        }
        return match;
    }

    /** The part containing the slot: the given one if it does, else the first that does. */
    private Part partOfSlot(int slot, Part preferred) {
        for (int s : preferred.slots) {
            if (s == slot) {
                return preferred;
            }
        }
        for (Part p : parts) {
            for (int s : p.slots) {
                if (s == slot) {
                    return p;
                }
            }
        }
        return preferred;
    }

    /** For the last {@link #follow} call: which family of colors went to which part, for checking. */
    public String describeLastFollow() {
        return lastDescription;
    }

    public int[] getFamilies() {
        return families.clone();
    }

    private boolean shadesMatchAcrossParts;

    /**
     * Sets whether each shade of a colored family follows the closest color (lightness included) of the
     * parts of a similar hue, rather than only the family's part: for sprites whose colors closely match
     * the battle sprite's (overworld sprites), where e.g. a light tan face and a dark brown body of the
     * same hue (Noctowl) are separate parts. Not for icons, whose colors are rough.
     */
    public void setShadesMatchAcrossParts(boolean shadesMatchAcrossParts) {
        this.shadesMatchAcrossParts = shadesMatchAcrossParts;
    }

    /**
     * The used slot closest to the color (lightness counting double) among the given part and the colorful
     * parts of a similar hue; or -1 if a color of an area the randomizer doesn't recolor (e.g. Charizard's
     * cream belly) is closer still: then the shade is kept.
     */
    private int closestSimilarPartSlot(Color color, Part assigned) {
        double hue = hue(color);
        int best = assigned.closestInLightness(color, oldReference);
        double bestDistance = PaletteTransfer.labDistance(color, oldReference.get(best), 2);
        for (Part p : parts) {
            if (p != assigned && (p.gray || hueDifference(hue, p.hue) > PART_HUE_RANGE)) {
                continue;
            }
            for (int s : p.slots) {
                if (referencePixelCounts != null && referencePixelCounts[s] == 0) {
                    continue;
                }
                double d = PaletteTransfer.labDistance(color, oldReference.get(s), 2);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = s;
                }
            }
        }
        for (Part g : fixedGroups) {
            for (int s : g.slots) {
                if (PaletteTransfer.labDistance(color, oldReference.get(s), 2) < bestDistance) {
                    return -1;
                }
            }
        }
        return best;
    }

    /** Hue cost (per 90 degrees off) and size cost (per whole share off) of assigning families to parts. */
    private static final double HUE_COST = 100;
    private static final double SIZE_COST = 120;
    /** Extra cost of keeping a large family as it is (it's usually a body part, which should follow). */
    private static final double KEEP_COST = 40;

    /**
     * The cost of an assignment of the sprite's large families to parts ({@code choice[k]}: a part index,
     * or parts.size() for kept). It adds up how far off each family's hue is from its part's, and how far
     * the share of the sprite the families of each part cover is from the share that part covers in the
     * battle sprite. Besides parts, a family can match an area the randomizer doesn't recolor (e.g.
     * Charizard's cream belly, Poliwhirl's gray belly), and is then kept; several families may share a
     * part (e.g. Gengar's icon: a gray body and its purple shading, both its battle body).
     * ({@code choice[k]}: a part index, then fixed area indexes, then one more for kept as such.)
     */
    private double assignmentCost(List<Family> families, int[] choice, double total, double referenceArea) {
        double cost = 0;
        int areas = parts.size() + fixedGroups.size();
        double[] covered = new double[areas + 1];
        for (int k = 0; k < families.size(); k++) {
            Family f = families.get(k);
            covered[choice[k]] += f.area / total;
            if (choice[k] == areas) {
                // kept although matching nothing: a large colored area kept as it is would clearly not
                // follow its Pokémon's new colors
                cost += f.gray ? KEEP_COST : 6 * KEEP_COST;
                continue;
            }
            Part p = choice[k] < parts.size() ? parts.get(choice[k]) : fixedGroups.get(choice[k] - parts.size());
            if (f.gray) {
                cost += p.gray ? 0 : HUE_COST / 2;
            } else if (p.gray) {
                cost += HUE_COST * 0.8;
            } else {
                double d = hueDifference(f.hue, p.hue);
                cost += HUE_COST * Math.min(d, 90) / 90 + (d > 90 ? 2 * HUE_COST : 0);
            }
        }
        for (int i = 0; i < areas; i++) {
            if (covered[i] > 0) {
                Part p = i < parts.size() ? parts.get(i) : fixedGroups.get(i - parts.size());
                cost += SIZE_COST * Math.abs(covered[i] - p.area / referenceArea);
            }
        }
        return cost;
    }

    /** How many pixels of the battle sprite aren't outline or white (or transparency). */
    private double referenceBodyArea() {
        if (referencePixelCounts == null) {
            return Math.max(1, parts.stream().mapToDouble(p -> p.area).sum());
        }
        double all = 0;
        for (int s = 1; s < oldReference.size() && s < referencePixelCounts.length; s++) {
            if (!isOutlineOrWhite(oldReference.get(s))) {
                all += referencePixelCounts[s];
            }
        }
        return Math.max(1, all);
    }

    /**
     * The colorful part closest in hue (within {@code hueRange}) and size to a family, of at least
     * {@code minShare} of the battle sprite's parts, or null.
     */
    private Part bestPartByHue(Family f, double minShare, double hueRange, double totalPartArea, double total) {
        Part best = null;
        double bestScore = Double.MAX_VALUE;
        for (Part p : parts) {
            double partShare = totalPartArea == 0 ? 0 : p.area / totalPartArea;
            if (p.gray || partShare < minShare) {
                continue;
            }
            double d = hueDifference(f.hue, p.hue);
            if (d > hueRange) {
                continue;
            }
            double score = d + 60 * Math.abs(f.area / total - partShare);
            if (score < bestScore) {
                bestScore = score;
                best = p;
            }
        }
        return best;
    }

    /**
     * Whether a small colored detail of the sprite belongs to a randomized part: the colorful color the
     * battle sprite uses that is closest to it in hue is a color of a randomized part, with a similar hue
     * and strength. If that color didn't change (e.g. a mouth, blush or cheeks the randomizer leaves
     * alone), or nothing is close, the detail keeps its color. Gray details are kept.
     */
    private boolean smallDetailFollowsPart(Color color) {
        double[] lab = PaletteTransfer.toLab(color);
        double chroma = Math.hypot(lab[1], lab[2]);
        if (chroma < GRAY_CHROMA) {
            return false;
        }
        double hue = hue(color);
        int best = -1;
        double bestDifference = Double.MAX_VALUE;
        for (int s = 1; s < oldReference.size() && s < newReference.size(); s++) {
            if (referencePixelCounts != null && (s >= referencePixelCounts.length || referencePixelCounts[s] == 0)) {
                continue;
            }
            double[] refLab = PaletteTransfer.toLab(oldReference.get(s));
            if (Math.hypot(refLab[1], refLab[2]) < GRAY_CHROMA) {
                continue;
            }
            double d = hueDifference(hue, hue(oldReference.get(s)));
            if (d < bestDifference) {
                bestDifference = d;
                best = s;
            }
        }
        if (best < 0 || bestDifference > SMALL_DETAIL_HUE_RANGE || !inPart[best]
                || oldReference.get(best).equals(newReference.get(best))) {
            return false;
        }
        double[] refLab = PaletteTransfer.toLab(oldReference.get(best));
        double ratio = chroma / Math.hypot(refLab[1], refLab[2]);
        // (icon colors are often much stronger than the battle colors they stand for)
        return ratio >= 0.3 && ratio <= 4;
    }


    /**
     * Whether a (small) color is a shade of a larger area: close to a colored color that covers more of
     * the sprite, e.g. Golbat's mid-teal between two body blues. Then it's not a detail of its own.
     */
    private static boolean isShadeOfLargerColor(Palette palette, int[] pixelCounts, int i, double coloredPixels) {
        for (int j = 1; j < palette.size() && j < pixelCounts.length; j++) {
            if (j == i || pixelCounts[j] < MIN_BODY_SHARE * coloredPixels) {
                continue;
            }
            double[] lab = PaletteTransfer.toLab(palette.get(j));
            if (Math.hypot(lab[1], lab[2]) >= GRAY_CHROMA
                    && PaletteTransfer.labDistance(palette.get(i), palette.get(j), 1) <= SHADE_DISTANCE) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether two colors are of a similar strength (CIELAB chroma), as shades of one area are; e.g. a pale
     * cream belly is not a shade of a strong orange body, although their hues are close.
     */
    private static boolean similarStrength(Color a, Color b) {
        double[] la = PaletteTransfer.toLab(a);
        double[] lb = PaletteTransfer.toLab(b);
        double ca = Math.hypot(la[1], la[2]);
        double cb = Math.hypot(lb[1], lb[2]);
        return Math.abs(ca - cb) <= 25 || Math.min(ca, cb) / Math.max(ca, cb) >= 0.5;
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
        /** Its index in the part list given to the constructor. */
        int number;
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
        /** The part's slots used by the battle sprite (all if none are), from the darkest to the lightest. */
        int[] shadesDarkToLight() {
            List<Integer> used = new ArrayList<>();
            for (int s : slots) {
                if (s > 0 && s < oldReference.size()
                        && (referencePixelCounts == null || referencePixelCounts[s] > 0) && !used.contains(s)) {
                    used.add(s);
                }
            }
            if (used.isEmpty()) {
                for (int s : slots) {
                    if (s > 0 && s < oldReference.size() && !used.contains(s)) {
                        used.add(s);
                    }
                }
            }
            used.sort(Comparator.comparingDouble(s -> lightness(oldReference.get(s))));
            return used.stream().mapToInt(Integer::intValue).toArray();
        }

        int closestInLightness(Color color, Palette reference) {
            double l = PaletteTransfer.toLab(color)[0];
            int best = slots[0];
            double bestDistance = Double.MAX_VALUE;
            for (int s : slots) {
                if (referencePixelCounts != null && referencePixelCounts[s] == 0 && slots.length > 1) {
                    continue;
                }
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
