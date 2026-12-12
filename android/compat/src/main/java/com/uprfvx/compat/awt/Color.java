package com.uprfvx.compat.awt;

/**
 * Minimal stand-in for {@code java.awt.Color}, which does not exist on Android.
 * Only the parts used by the randomizer core are implemented.
 */
public class Color {

    public static final Color white = new Color(255, 255, 255);
    public static final Color WHITE = white;
    public static final Color lightGray = new Color(192, 192, 192);
    public static final Color LIGHT_GRAY = lightGray;
    public static final Color gray = new Color(128, 128, 128);
    public static final Color GRAY = gray;
    public static final Color darkGray = new Color(64, 64, 64);
    public static final Color DARK_GRAY = darkGray;
    public static final Color black = new Color(0, 0, 0);
    public static final Color BLACK = black;
    public static final Color red = new Color(255, 0, 0);
    public static final Color RED = red;
    public static final Color green = new Color(0, 255, 0);
    public static final Color GREEN = green;
    public static final Color blue = new Color(0, 0, 255);
    public static final Color BLUE = blue;

    private final int value;

    public Color(int r, int g, int b) {
        this(r, g, b, 255);
    }

    public Color(int r, int g, int b, int a) {
        checkRange(r, "Red");
        checkRange(g, "Green");
        checkRange(b, "Blue");
        checkRange(a, "Alpha");
        this.value = (a << 24) | (r << 16) | (g << 8) | b;
    }

    public Color(int rgb) {
        this.value = 0xFF000000 | rgb;
    }

    public Color(int rgba, boolean hasAlpha) {
        this.value = hasAlpha ? rgba : 0xFF000000 | rgba;
    }

    public Color(float r, float g, float b) {
        this((int) (r * 255 + 0.5), (int) (g * 255 + 0.5), (int) (b * 255 + 0.5));
    }

    private static void checkRange(int v, String name) {
        if (v < 0 || v > 255) {
            throw new IllegalArgumentException("Color parameter outside of expected range: " + name);
        }
    }

    public int getRGB() {
        return value;
    }

    public int getRed() {
        return (value >> 16) & 0xFF;
    }

    public int getGreen() {
        return (value >> 8) & 0xFF;
    }

    public int getBlue() {
        return value & 0xFF;
    }

    public int getAlpha() {
        return (value >>> 24) & 0xFF;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Color && ((Color) obj).value == value;
    }

    @Override
    public int hashCode() {
        return value;
    }

    @Override
    public String toString() {
        return getClass().getName() + "[r=" + getRed() + ",g=" + getGreen() + ",b=" + getBlue() + "]";
    }
}
