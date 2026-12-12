package com.uprfvx.compat.awt.event;

/** Stand-in for {@code java.awt.event.ComponentEvent}. */
public class ComponentEvent extends AWTEvent {
    public ComponentEvent(Object source, int id) {
        super(source, id);
    }

    public com.uprfvx.compat.awt.Component getComponent() {
        return (com.uprfvx.compat.awt.Component) getSource();
    }
}
