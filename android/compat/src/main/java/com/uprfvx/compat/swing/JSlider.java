package com.uprfvx.compat.swing;

import com.uprfvx.compat.swing.event.ChangeEvent;
import com.uprfvx.compat.swing.event.ChangeListener;

import java.util.ArrayList;
import java.util.Dictionary;
import java.util.List;

/** Stand-in for {@code javax.swing.JSlider}: fires a change event when its value changes. */
public class JSlider extends JComponent implements SwingConstants {

    private int min;
    private int max;
    private int value;
    private int majorTickSpacing;
    private int minorTickSpacing;
    private boolean snapToTicks;
    private boolean paintTicks;
    private boolean paintLabels;
    private boolean valueIsAdjusting;
    @SuppressWarnings("rawtypes")
    private Dictionary labelTable;
    private final List<ChangeListener> changeListeners = new ArrayList<>();

    public JSlider() {
        this(HORIZONTAL, 0, 100, 50);
    }

    public JSlider(int min, int max) {
        this(HORIZONTAL, min, max, (min + max) / 2);
    }

    public JSlider(int min, int max, int value) {
        this(HORIZONTAL, min, max, value);
    }

    public JSlider(int orientation, int min, int max, int value) {
        this.min = min;
        this.max = max;
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    public void setValue(int n) {
        set(min, max, n);
    }

    public int getMinimum() {
        return min;
    }

    public void setMinimum(int newMin) {
        set(newMin, Math.max(max, newMin), Math.max(value, newMin));
    }

    public int getMaximum() {
        return max;
    }

    public void setMaximum(int newMax) {
        set(Math.min(min, newMax), newMax, Math.min(value, newMax));
    }

    private void set(int newMin, int newMax, int newValue) {
        newValue = Math.max(newMin, Math.min(newMax, newValue));
        boolean changed = newMin != min || newMax != max || newValue != value;
        min = newMin;
        max = newMax;
        value = newValue;
        if (changed) fireStateChanged();
    }

    public boolean getValueIsAdjusting() {
        return valueIsAdjusting;
    }

    public void setValueIsAdjusting(boolean b) {
        this.valueIsAdjusting = b;
    }

    public int getMajorTickSpacing() {
        return majorTickSpacing;
    }

    public void setMajorTickSpacing(int n) {
        this.majorTickSpacing = n;
    }

    public int getMinorTickSpacing() {
        return minorTickSpacing;
    }

    public void setMinorTickSpacing(int n) {
        this.minorTickSpacing = n;
    }

    public boolean getSnapToTicks() {
        return snapToTicks;
    }

    public void setSnapToTicks(boolean b) {
        this.snapToTicks = b;
    }

    public boolean getPaintTicks() {
        return paintTicks;
    }

    public void setPaintTicks(boolean b) {
        this.paintTicks = b;
    }

    public boolean getPaintLabels() {
        return paintLabels;
    }

    public void setPaintLabels(boolean b) {
        this.paintLabels = b;
    }

    @SuppressWarnings("rawtypes")
    public Dictionary getLabelTable() {
        return labelTable;
    }

    @SuppressWarnings("rawtypes")
    public void setLabelTable(Dictionary labels) {
        this.labelTable = labels;
    }

    /** Labels for every increment-th value from start, as Swing makes them. */
    @SuppressWarnings("rawtypes")
    public java.util.Hashtable createStandardLabels(int increment, int start) {
        java.util.Hashtable<Integer, JLabel> table = new java.util.Hashtable<>();
        for (int v = start; v <= max; v += increment) table.put(v, new JLabel(Integer.toString(v)));
        return table;
    }

    @SuppressWarnings("rawtypes")
    public java.util.Hashtable createStandardLabels(int increment) {
        return createStandardLabels(increment, min);
    }

    public void addChangeListener(ChangeListener l) {
        if (l != null) changeListeners.add(l);
    }

    public void removeChangeListener(ChangeListener l) {
        changeListeners.remove(l);
    }

    protected void fireStateChanged() {
        ChangeEvent e = new ChangeEvent(this);
        for (ChangeListener l : new ArrayList<>(changeListeners)) l.stateChanged(e);
    }
}
