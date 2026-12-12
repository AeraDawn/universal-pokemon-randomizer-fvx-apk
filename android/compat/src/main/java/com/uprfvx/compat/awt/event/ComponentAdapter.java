package com.uprfvx.compat.awt.event;

/** Stand-in for {@code java.awt.event.ComponentAdapter}. */
public abstract class ComponentAdapter implements ComponentListener {
    @Override
    public void componentResized(ComponentEvent e) {
    }

    @Override
    public void componentMoved(ComponentEvent e) {
    }

    @Override
    public void componentShown(ComponentEvent e) {
    }

    @Override
    public void componentHidden(ComponentEvent e) {
    }
}
