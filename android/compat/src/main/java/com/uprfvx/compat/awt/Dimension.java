package com.uprfvx.compat.awt;

/** Stand-in for {@code java.awt.Dimension}. */
public class Dimension {
    public int width;
    public int height;

    public Dimension() {
    }

    public Dimension(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public double getWidth() {
        return width;
    }

    public double getHeight() {
        return height;
    }
}
