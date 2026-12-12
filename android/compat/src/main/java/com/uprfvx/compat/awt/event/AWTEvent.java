package com.uprfvx.compat.awt.event;

import java.util.EventObject;

/** Stand-in for {@code java.awt.AWTEvent}. */
public class AWTEvent extends EventObject {
    private final int id;

    public AWTEvent(Object source, int id) {
        super(source);
        this.id = id;
    }

    public int getID() {
        return id;
    }
}
