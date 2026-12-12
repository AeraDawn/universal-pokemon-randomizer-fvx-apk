package com.uprfvx.compat.awt;

/** Stand-in for {@code java.awt.GridBagLayout}. */
public class GridBagLayout implements LayoutManager {
    public int[] columnWidths;
    public int[] rowHeights;
    public double[] columnWeights;
    public double[] rowWeights;
}
