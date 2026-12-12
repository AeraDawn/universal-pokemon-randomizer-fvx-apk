package com.uprfvx.compat.awt.event;

/** Stand-in for {@code java.awt.event.KeyAdapter}. */
public abstract class KeyAdapter implements KeyListener {
    @Override
    public void keyTyped(KeyEvent e) {
    }

    @Override
    public void keyPressed(KeyEvent e) {
    }

    @Override
    public void keyReleased(KeyEvent e) {
    }
}
