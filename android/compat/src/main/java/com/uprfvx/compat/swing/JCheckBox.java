package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.JCheckBox}. */
public class JCheckBox extends JToggleButton {
    public JCheckBox() {
    }

    public JCheckBox(String text) {
        super(text);
    }

    public JCheckBox(String text, boolean selected) {
        super(text, selected);
    }
}
