package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.JMenuItem}. */
public class JMenuItem extends AbstractButton {
    public JMenuItem() {
    }

    public JMenuItem(String text) {
        setText(text);
    }

    public void setAccelerator(KeyStroke k) {
    }
}
