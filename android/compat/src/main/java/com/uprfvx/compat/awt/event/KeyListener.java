package com.uprfvx.compat.awt.event;

import java.util.EventListener;

/** Stand-in for {@code java.awt.event.KeyListener}. */
public interface KeyListener extends EventListener {
    void keyTyped(KeyEvent e);

    void keyPressed(KeyEvent e);

    void keyReleased(KeyEvent e);
}
