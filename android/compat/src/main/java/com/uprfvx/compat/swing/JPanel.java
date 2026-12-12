package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.LayoutManager;

/** Stand-in for {@code javax.swing.JPanel}. */
public class JPanel extends JComponent {
    public JPanel() {
    }

    public JPanel(LayoutManager layout) {
        setLayout(layout);
    }
}
