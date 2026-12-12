package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.JFormattedTextField}. */
public class JFormattedTextField extends JTextField {
    public void setEditable(boolean b) {
        super.setEditable(b);
    }
}
