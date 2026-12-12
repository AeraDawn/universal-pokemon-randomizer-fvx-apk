package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Component;

/** Stand-in for {@code javax.swing.JLabel}. */
public class JLabel extends JComponent implements SwingConstants {
    private String text = "";
    private Icon icon;
    private Component labelFor;

    public JLabel() {
    }

    public JLabel(String text) {
        this.text = text;
    }

    public JLabel(String text, int horizontalAlignment) {
        this.text = text;
    }

    public JLabel(Icon icon) {
        this.icon = icon;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public Icon getIcon() {
        return icon;
    }

    public void setIcon(Icon icon) {
        this.icon = icon;
    }

    public Component getLabelFor() {
        return labelFor;
    }

    public void setLabelFor(Component c) {
        this.labelFor = c;
    }

    public void setHorizontalAlignment(int alignment) {
    }

    public void setVerticalAlignment(int alignment) {
    }

    public void setHorizontalTextPosition(int position) {
    }
}
