package com.uprfvx.android;

import android.content.Context;

import com.uprfvx.random.Settings;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Describes the editable settings of {@link Settings}, in the order they are declared in the
 * desktop randomizer's Settings.java (shipped as an asset), so new settings added upstream show up
 * in the editor without any Android-side changes. Values are read and written through Settings'
 * own getters and setters.
 */
final class SettingsSchema {

    enum Kind {
        BOOLEAN, INT, ENUM, MISC_TWEAKS,
        /** startersSingleType: read as a Type (or null), written as an index (0 = none, n = Type ordinal n-1) */
        TYPE_INDEX,
        /** settingBattleStyle: a BattleStyle, edited as its two enums */
        BATTLE_STYLE
    }

    static final class Item {
        final String section;
        final String fieldName;
        final String label;
        final Kind kind;
        final Class<?> type;
        final Method getter;
        final Method setter;
        final Integer min;
        final Integer max;

        Item(String section, String fieldName, Kind kind, Class<?> type, Method getter, Method setter,
             Integer min, Integer max) {
            this.section = section;
            this.fieldName = fieldName;
            this.label = humanize(fieldName);
            this.kind = kind;
            this.type = type;
            this.getter = getter;
            this.setter = setter;
            this.min = min;
            this.max = max;
        }

        Object get(Settings s) {
            try {
                return getter.invoke(s);
            } catch (Exception e) {
                throw new RuntimeException("Could not read setting " + fieldName, e);
            }
        }

        void set(Settings s, Object value) {
            try {
                setter.invoke(s, value);
            } catch (Exception e) {
                throw new RuntimeException("Could not change setting " + fieldName, e);
            }
        }
    }

    final List<Item> items;
    /** Settings that exist but can't be edited here (kept as loaded from a settings file/string). */
    final List<String> notEditable;

    private SettingsSchema(List<Item> items, List<String> notEditable) {
        this.items = items;
        this.notEditable = notEditable;
    }

    private static SettingsSchema cached;

    static synchronized SettingsSchema get(Context context) throws IOException {
        if (cached == null) {
            try (InputStream in = context.getAssets().open("Settings.java.txt")) {
                cached = parse(Files.readText(in));
            }
        }
        return cached;
    }

    // e.g. "    private boolean raceMode;", "    private int a, b;", "    private BSTMod bstMod = BSTMod.UNCHANGED;"
    // and an optional range comment: "    private int wildLevelModifier; // -100 ~ 155"
    private static final Pattern FIELD = Pattern.compile(
            "^ {4}private\\s+(?!static\\b)(?!final\\b)([\\w.<>\\[\\]]+)\\s+([\\w\\s,]+?)\\s*(=[^;]*)?;\\s*"
                    + "(?://\\s*(-?\\d+)\\s*~\\s*(-?\\d+))?.*$");

    /** Fields whose getter/setter names don't follow the field name: field -> {getter, setter}. */
    private static final Map<String, String[]> ALIASES = new HashMap<>();
    private static final Map<String, Kind> SPECIAL = new HashMap<>();

    static {
        ALIASES.put("estimateLevelForEvolutionImprovements",
                new String[]{"useEstimatedLevelsForEvolutionImprovements", "setEstimateLevelForEvolutionImprovements"});
        ALIASES.put("consumableItemsOnlyForTrainerPokemon",
                new String[]{"isConsumableItemsOnlyForTrainers", "setConsumableItemsOnlyForTrainers"});
        ALIASES.put("sensibleItemsOnlyForTrainerPokemon",
                new String[]{"isSensibleItemsOnlyForTrainers", "setSensibleItemsOnlyForTrainers"});
        ALIASES.put("highestLevelOnlyGetsItemsForTrainerPokemon",
                new String[]{"isHighestLevelGetsItemsForTrainers", "setHighestLevelGetsItemsForTrainers"});
        ALIASES.put("startersSingleType", new String[]{"getStartersSingleType", "setStartersSingleType"});
        ALIASES.put("settingBattleStyle", new String[]{"getBattleStyle", "setBattleStyle"});
        SPECIAL.put("startersSingleType", Kind.TYPE_INDEX);
        SPECIAL.put("settingBattleStyle", Kind.BATTLE_STYLE);
    }

    private static final List<String> SKIPPED = java.util.Arrays.asList("romName", "updatedFromOldVersion");

    static SettingsSchema parse(String source) {
        int start = source.indexOf("public class Settings");
        int end = source.indexOf("getters and setters", Math.max(start, 0));
        String body = source.substring(Math.max(start, 0), end > 0 ? end : source.length());

        Map<String, List<Method>> methods = new HashMap<>();
        for (Method m : Settings.class.getMethods()) {
            methods.computeIfAbsent(m.getName().toLowerCase(Locale.ROOT), k -> new ArrayList<>()).add(m);
        }

        List<Item> items = new ArrayList<>();
        List<String> notEditable = new ArrayList<>();
        String section = "General";
        for (String line : body.split("\n")) {
            Matcher m = FIELD.matcher(line);
            if (!m.matches()) continue;
            Integer min = m.group(4) != null ? Integer.valueOf(m.group(4)) : null;
            Integer max = m.group(5) != null ? Integer.valueOf(m.group(5)) : null;
            for (String rawName : m.group(2).split(",")) {
                String name = rawName.trim();
                if (name.isEmpty() || SKIPPED.contains(name)) continue;
                if (isGen7Only(name)) continue;

                String[] alias = ALIASES.get(name);
                Method getter;
                Method setter;
                if (alias != null) {
                    getter = find(methods, alias[0], null);
                    setter = getter == null ? null : find(methods, alias[1],
                            name.equals("startersSingleType") ? int.class : getter.getReturnType());
                    if (getter != null && setter != null && SPECIAL.containsKey(name)) {
                        items.add(new Item(section, name, SPECIAL.get(name), getter.getReturnType(), getter, setter,
                                null, null));
                        continue;
                    }
                } else {
                    getter = find(methods, "is" + name, null);
                    if (getter == null) getter = find(methods, "get" + name, null);
                    setter = null;
                }
                // setters can be overloaded (e.g. setBstMod(BSTMod) and setBstMod(boolean...)),
                // so take the one matching the getter
                if (alias == null) {
                    setter = getter == null ? null : find(methods, "set" + name, getter.getReturnType());
                }
                if (setter == null || getter == null) {
                    notEditable.add(humanize(name));
                    continue;
                }
                Class<?> type = setter.getParameterTypes()[0];
                Kind kind;
                if (name.equals("currentMiscTweaks")) {
                    kind = Kind.MISC_TWEAKS;
                } else if (type == boolean.class) {
                    kind = Kind.BOOLEAN;
                } else if (type == int.class) {
                    kind = Kind.INT;
                } else if (type.isEnum()) {
                    kind = Kind.ENUM;
                    if (type.getSimpleName().endsWith("Mod") && type.getEnclosingClass() == Settings.class) {
                        section = humanize(type.getSimpleName().substring(0, type.getSimpleName().length() - 3));
                    }
                } else {
                    notEditable.add(humanize(name));
                    continue;
                }
                items.add(new Item(kind == Kind.MISC_TWEAKS ? "Misc. tweaks" : section, name, kind, type,
                        getter, setter, min, max));
            }
        }
        // the misc. tweaks come first in Settings.java, but read better at the end
        List<Item> ordered = new ArrayList<>();
        for (Item i : items) if (i.kind != Kind.MISC_TWEAKS) ordered.add(i);
        for (Item i : items) if (i.kind == Kind.MISC_TWEAKS) ordered.add(i);
        return new SettingsSchema(ordered, notEditable);
    }

    /** Settings only used by Sun/Moon/Ultra Sun/Ultra Moon, which this build does not support. */
    private static boolean isGen7Only(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.contains("totem") || n.startsWith("ally") || n.startsWith("aura");
    }

    /**
     * Finds a public method by name (ignoring case). With parameterType null, a no-argument method;
     * otherwise a method taking exactly one argument of that type.
     */
    private static Method find(Map<String, List<Method>> methods, String name, Class<?> parameterType) {
        List<Method> list = methods.get(name.toLowerCase(Locale.ROOT));
        if (list == null) return null;
        for (Method m : list) {
            Class<?>[] p = m.getParameterTypes();
            if (parameterType == null ? p.length == 0 : (p.length == 1 && p[0] == parameterType)) return m;
        }
        return null;
    }

    private static final Map<String, String> WORDS = new HashMap<>();

    static {
        String[][] w = {{"bst", "BST"}, {"exp", "EXP"}, {"tm", "TM"}, {"tms", "TMs"}, {"hm", "HM"}, {"hms", "HMs"},
                {"ot", "OT"}, {"ots", "OTs"}, {"ivs", "IVs"}, {"op", "OP"}, {"pc", "PC"}, {"pps", "PPs"}, {"em", "\'em"},
                {"evos", "evolutions"}, {"evo", "evolution"}, {"pokemon", "Pokémon"}, {"600", "600"}};
        for (String[] p : w) WORDS.put(p[0], p[1]);
    }

    /** "bstFollowEvolutions" -> "BST follow evolutions", "RANDOM_WITH_TWO_EVOLUTIONS" -> "Random with two evolutions". */
    static String humanize(String identifier) {
        String spaced;
        if (identifier.equals(identifier.toUpperCase(Locale.ROOT))) {
            spaced = identifier.replace('_', ' ').toLowerCase(Locale.ROOT);
        } else {
            spaced = identifier
                    .replaceAll("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z]{2,})|(?<=[A-Za-z])(?=[0-9])", " ")
                    .toLowerCase(Locale.ROOT);
        }
        StringBuilder sb = new StringBuilder();
        for (String word : spaced.trim().split("\\s+")) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(WORDS.getOrDefault(word, word));
        }
        if (sb.length() > 0 && Character.isLowerCase(sb.charAt(0))) {
            sb.setCharAt(0, Character.toUpperCase(sb.charAt(0)));
        }
        return sb.toString();
    }
}
