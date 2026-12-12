package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.event.ActionListener;
import com.uprfvx.compat.swing.text.JTextComponent;

import java.util.ArrayList;
import java.util.List;

/** Stand-in for {@code javax.swing.JTextField}. */
public class JTextField extends JTextComponent implements SwingConstants {
    private final List<ActionListener> actionListeners = new ArrayList<>();

    public JTextField() {
    }

    public JTextField(String text) {
        setText(text);
    }

    public JTextField(int columns) {
    }

    public JTextField(String text, int columns) {
        setText(text);
    }

    public void setColumns(int columns) {
    }

    public void setHorizontalAlignment(int alignment) {
    }

    public void addActionListener(ActionListener l) {
        if (l != null) actionListeners.add(l);
    }

    public void removeActionListener(ActionListener l) {
        actionListeners.remove(l);
    }
}
