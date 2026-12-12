package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.JToggleButton}. */
public class JToggleButton extends AbstractButton {
    public JToggleButton() {
    }

    public JToggleButton(String text) {
        setText(text);
    }

    public JToggleButton(String text, boolean selected) {
        setText(text);
        setSelected(selected);
    }

    @Override
    protected boolean isToggle() {
        return true;
    }
}
