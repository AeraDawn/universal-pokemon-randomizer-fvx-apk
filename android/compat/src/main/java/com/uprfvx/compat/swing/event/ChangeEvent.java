package com.uprfvx.compat.swing.event;

import java.util.EventObject;

/** Stand-in for {@code javax.swing.event.ChangeEvent}. */
public class ChangeEvent extends EventObject {
    public ChangeEvent(Object source) {
        super(source);
    }
}
