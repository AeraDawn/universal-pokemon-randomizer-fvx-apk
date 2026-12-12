package com.uprfvx.compat.awt;

/** Stand-in for {@code java.awt.BorderLayout}. */
public class BorderLayout implements LayoutManager {
    public static final String NORTH = "North";
    public static final String SOUTH = "South";
    public static final String EAST = "East";
    public static final String WEST = "West";
    public static final String CENTER = "Center";
    public static final String PAGE_START = "First";
    public static final String PAGE_END = "Last";
    public static final String LINE_START = "Before";
    public static final String LINE_END = "After";

    public BorderLayout() {
    }

    public BorderLayout(int hgap, int vgap) {
    }
}
