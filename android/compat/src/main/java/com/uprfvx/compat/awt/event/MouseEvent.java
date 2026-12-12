package com.uprfvx.compat.awt.event;

/** Stand-in for {@code java.awt.event.MouseEvent}. */
public class MouseEvent extends InputEvent {
    public static final int MOUSE_CLICKED = 500;
    public static final int BUTTON1 = 1;

    public MouseEvent(Object source, int id) {
        super(source, id);
    }

    public int getClickCount() {
        return 1;
    }

    public int getButton() {
        return BUTTON1;
    }

    public int getX() {
        return 0;
    }

    public int getY() {
        return 0;
    }

    public com.uprfvx.compat.awt.Component getComponent() {
        return (com.uprfvx.compat.awt.Component) getSource();
    }
}
