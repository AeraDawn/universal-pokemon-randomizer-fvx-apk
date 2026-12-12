package com.uprfvx.compat.swing;

import com.uprfvx.compat.swing.text.JTextComponent;

/** Stand-in for {@code javax.swing.JTextArea}. */
public class JTextArea extends JTextComponent {
    public JTextArea() {
    }

    public JTextArea(String text) {
        setText(text);
    }

    public JTextArea(int rows, int columns) {
    }

    public void setLineWrap(boolean b) {
    }

    public void setWrapStyleWord(boolean b) {
    }

    public void setRows(int rows) {
    }

    public void setColumns(int columns) {
    }

    public void append(String s) {
        setText(getText() + s);
    }
}
