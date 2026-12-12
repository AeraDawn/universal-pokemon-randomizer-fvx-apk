package com.uprfvx.compat.swing.event;

import java.util.EventListener;

/** Stand-in for {@code javax.swing.event.ChangeListener}. */
public interface ChangeListener extends EventListener {
    void stateChanged(ChangeEvent e);
}
