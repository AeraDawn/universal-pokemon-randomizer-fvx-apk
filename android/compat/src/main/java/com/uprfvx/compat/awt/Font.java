package com.uprfvx.compat.awt;

/** Stand-in for {@code java.awt.Font}: only its name, style and size. */
public class Font {
    public static final int PLAIN = 0;
    public static final int BOLD = 1;
    public static final int ITALIC = 2;
    public static final String DIALOG = "Dialog";
    public static final String MONOSPACED = "Monospaced";
    public static final String SANS_SERIF = "SansSerif";

    private final String name;
    private final int style;
    private final float size;

    public Font(String name, int style, int size) {
        this(name, style, (float) size);
    }

    private Font(String name, int style, float size) {
        this.name = name;
        this.style = style;
        this.size = size;
    }

    public String getName() {
        return name;
    }

    public String getFamily() {
        return name;
    }

    public int getStyle() {
        return style;
    }

    public int getSize() {
        return (int) size;
    }

    public float getSize2D() {
        return size;
    }

    public boolean isBold() {
        return (style & BOLD) != 0;
    }

    public boolean isItalic() {
        return (style & ITALIC) != 0;
    }

    public Font deriveFont(int style) {
        return new Font(name, style, size);
    }

    public Font deriveFont(float size) {
        return new Font(name, style, size);
    }

    public Font deriveFont(int style, float size) {
        return new Font(name, style, size);
    }
}
