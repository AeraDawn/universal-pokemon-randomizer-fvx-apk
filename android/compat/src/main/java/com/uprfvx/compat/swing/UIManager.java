package com.uprfvx.compat.swing;

import java.util.HashMap;
import java.util.Map;

/** Stand-in for {@code javax.swing.UIManager}: looks and feels don't apply here. */
public class UIManager {
    private static final Map<Object, Object> defaults = new HashMap<>();
    private static LookAndFeel lookAndFeel;

    public static void setLookAndFeel(LookAndFeel laf) throws UnsupportedLookAndFeelException {
        lookAndFeel = laf;
    }

    public static void setLookAndFeel(String className) throws UnsupportedLookAndFeelException {
    }

    public static LookAndFeel getLookAndFeel() {
        return lookAndFeel;
    }

    public static String getSystemLookAndFeelClassName() {
        return "";
    }

    public static String getCrossPlatformLookAndFeelClassName() {
        return "";
    }

    /** Stand-in for {@code UIManager.LookAndFeelInfo}. */
    public static class LookAndFeelInfo {
        private final String name;
        private final String className;

        public LookAndFeelInfo(String name, String className) {
            this.name = name;
            this.className = className;
        }

        public String getName() {
            return name;
        }

        public String getClassName() {
            return className;
        }
    }

    private static final java.util.List<LookAndFeelInfo> installed = new java.util.ArrayList<>();

    public static LookAndFeelInfo[] getInstalledLookAndFeels() {
        return installed.toArray(new LookAndFeelInfo[0]);
    }

    public static void installLookAndFeel(LookAndFeelInfo info) {
        installed.add(info);
    }

    public static Object get(Object key) {
        return defaults.get(key);
    }

    public static Object put(Object key, Object value) {
        return defaults.put(key, value);
    }

    public static com.uprfvx.compat.awt.Color getColor(Object key) {
        Object o = defaults.get(key);
        return o instanceof com.uprfvx.compat.awt.Color ? (com.uprfvx.compat.awt.Color) o : null;
    }

    public static com.uprfvx.compat.awt.Font getFont(Object key) {
        Object o = defaults.get(key);
        return o instanceof com.uprfvx.compat.awt.Font ? (com.uprfvx.compat.awt.Font) o : null;
    }
}
