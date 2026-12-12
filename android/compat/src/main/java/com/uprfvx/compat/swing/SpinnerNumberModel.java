package com.uprfvx.compat.swing;

import com.uprfvx.compat.swing.event.ChangeEvent;
import com.uprfvx.compat.swing.event.ChangeListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Stand-in for {@code javax.swing.SpinnerNumberModel} (integer and decimal values). */
public class SpinnerNumberModel implements SpinnerModel {

    private Number value;
    @SuppressWarnings("rawtypes")
    private Comparable minimum;
    @SuppressWarnings("rawtypes")
    private Comparable maximum;
    private Number stepSize;
    private final List<ChangeListener> listeners = new ArrayList<>();

    public SpinnerNumberModel() {
        this(Integer.valueOf(0), null, null, Integer.valueOf(1));
    }

    public SpinnerNumberModel(int value, int minimum, int maximum, int stepSize) {
        this(Integer.valueOf(value), Integer.valueOf(minimum), Integer.valueOf(maximum), Integer.valueOf(stepSize));
    }

    public SpinnerNumberModel(double value, double minimum, double maximum, double stepSize) {
        this(Double.valueOf(value), Double.valueOf(minimum), Double.valueOf(maximum), Double.valueOf(stepSize));
    }

    @SuppressWarnings("rawtypes")
    public SpinnerNumberModel(Number value, Comparable minimum, Comparable maximum, Number stepSize) {
        this.value = value;
        this.minimum = minimum;
        this.maximum = maximum;
        this.stepSize = stepSize;
    }

    @Override
    public Object getValue() {
        return value;
    }

    public Number getNumber() {
        return value;
    }

    @Override
    public void setValue(Object v) {
        if (!(v instanceof Number)) throw new IllegalArgumentException("illegal value");
        if (!Objects.equals(v, value)) {
            value = (Number) v;
            fireStateChanged();
        }
    }

    @SuppressWarnings("rawtypes")
    public Comparable getMinimum() {
        return minimum;
    }

    @SuppressWarnings("rawtypes")
    public void setMinimum(Comparable minimum) {
        this.minimum = minimum;
    }

    @SuppressWarnings("rawtypes")
    public Comparable getMaximum() {
        return maximum;
    }

    @SuppressWarnings("rawtypes")
    public void setMaximum(Comparable maximum) {
        this.maximum = maximum;
    }

    public Number getStepSize() {
        return stepSize;
    }

    public void setStepSize(Number stepSize) {
        this.stepSize = stepSize;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Number incrValue(int dir) {
        Number newValue;
        if (value instanceof Double || value instanceof Float) {
            newValue = value.doubleValue() + stepSize.doubleValue() * dir;
        } else {
            long v = value.longValue() + stepSize.longValue() * (long) dir;
            newValue = value instanceof Long ? Long.valueOf(v) : (Number) Integer.valueOf((int) v);
        }
        if (maximum != null && maximum.compareTo(newValue) < 0) return null;
        if (minimum != null && minimum.compareTo(newValue) > 0) return null;
        return newValue;
    }

    @Override
    public Object getNextValue() {
        return incrValue(1);
    }

    @Override
    public Object getPreviousValue() {
        return incrValue(-1);
    }

    @Override
    public void addChangeListener(ChangeListener l) {
        if (l != null) listeners.add(l);
    }

    @Override
    public void removeChangeListener(ChangeListener l) {
        listeners.remove(l);
    }

    protected void fireStateChanged() {
        ChangeEvent e = new ChangeEvent(this);
        for (ChangeListener l : new ArrayList<>(listeners)) l.stateChanged(e);
    }
}
