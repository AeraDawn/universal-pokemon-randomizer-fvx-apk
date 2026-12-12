package com.uprfvx.compat.swing;

import com.uprfvx.compat.swing.event.ChangeListener;

/** Stand-in for {@code javax.swing.SpinnerModel}. */
public interface SpinnerModel {
    Object getValue();

    void setValue(Object value);

    Object getNextValue();

    Object getPreviousValue();

    void addChangeListener(ChangeListener l);

    void removeChangeListener(ChangeListener l);
}
