package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.JButton}. */
public class JButton extends AbstractButton {
    public JButton() {
    }

    public JButton(String text) {
        setText(text);
    }

    public JButton(Icon icon) {
        setIcon(icon);
    }

    public void setDefaultCapable(boolean b) {
    }
}
