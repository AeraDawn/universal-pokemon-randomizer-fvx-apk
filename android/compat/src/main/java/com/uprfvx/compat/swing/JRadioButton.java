package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.JRadioButton}. */
public class JRadioButton extends JToggleButton {
    public JRadioButton() {
    }

    public JRadioButton(String text) {
        super(text);
    }

    public JRadioButton(String text, boolean selected) {
        super(text, selected);
    }

    /** Clicking a selected radio button in a group leaves it selected (setSelected(false) is ignored). */
    @Override
    public void doClick() {
        super.doClick();
    }
}
