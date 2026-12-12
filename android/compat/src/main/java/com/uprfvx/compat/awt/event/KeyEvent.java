package com.uprfvx.compat.awt.event;

/** Stand-in for {@code java.awt.event.KeyEvent}. */
public class KeyEvent extends InputEvent {
    public static final int VK_ENTER = 10;
    public static final int VK_ESCAPE = 27;

    public KeyEvent(Object source, int id) {
        super(source, id);
    }

    public int getKeyCode() {
        return 0;
    }

    public char getKeyChar() {
        return 0;
    }
}
