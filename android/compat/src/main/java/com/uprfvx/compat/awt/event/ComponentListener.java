package com.uprfvx.compat.awt.event;

import java.util.EventListener;

/** Stand-in for {@code java.awt.event.ComponentListener}. */
public interface ComponentListener extends EventListener {
    void componentResized(ComponentEvent e);

    void componentMoved(ComponentEvent e);

    void componentShown(ComponentEvent e);

    void componentHidden(ComponentEvent e);
}
