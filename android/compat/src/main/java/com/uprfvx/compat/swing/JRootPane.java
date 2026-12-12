package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.JRootPane}. */
public class JRootPane extends JComponent {
    public void setDefaultButton(JButton button) {
    }

    public void registerKeyboardAction(com.uprfvx.compat.awt.event.ActionListener l, KeyStroke k, int condition) {
    }
}
