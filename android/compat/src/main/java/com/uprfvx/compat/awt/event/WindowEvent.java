package com.uprfvx.compat.awt.event;

/** Stand-in for {@code java.awt.event.WindowEvent}. */
public class WindowEvent extends ComponentEvent {
    public static final int WINDOW_CLOSING = 201;

    public WindowEvent(Object source, int id) {
        super(source, id);
    }

    public com.uprfvx.compat.awt.Window getWindow() {
        return (com.uprfvx.compat.awt.Window) getSource();
    }
}
