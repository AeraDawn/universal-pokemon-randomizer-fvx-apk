package com.uprfvx.compat.awt.event;

/** Stand-in for {@code java.awt.event.InputEvent}. */
public class InputEvent extends AWTEvent {
    public static final int SHIFT_DOWN_MASK = 1 << 6;
    public static final int CTRL_DOWN_MASK = 1 << 7;

    public InputEvent(Object source, int id) {
        super(source, id);
    }

    public void consume() {
    }

    public boolean isConsumed() {
        return false;
    }
}
