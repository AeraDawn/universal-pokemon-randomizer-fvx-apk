package com.uprfvx.compat.awt;

/** Stand-in for {@code java.awt.Cursor}. */
public class Cursor {
    public static final int DEFAULT_CURSOR = 0;
    public static final int WAIT_CURSOR = 3;
    public static final int HAND_CURSOR = 12;

    private final int type;

    public Cursor(int type) {
        this.type = type;
    }

    public int getType() {
        return type;
    }

    public static Cursor getPredefinedCursor(int type) {
        return new Cursor(type);
    }

    public static Cursor getDefaultCursor() {
        return new Cursor(DEFAULT_CURSOR);
    }
}
