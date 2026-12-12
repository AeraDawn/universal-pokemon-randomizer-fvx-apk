package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.LookAndFeel}. */
public abstract class LookAndFeel {
    public String getName() {
        return getClass().getSimpleName();
    }
}
