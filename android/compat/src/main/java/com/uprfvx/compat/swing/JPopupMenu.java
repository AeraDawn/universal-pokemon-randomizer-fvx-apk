package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Component;

/** Stand-in for {@code javax.swing.JPopupMenu}. Menus are never shown here. */
public class JPopupMenu extends JComponent {
    public JMenuItem add(JMenuItem item) {
        super.add(item);
        return item;
    }

    public void addSeparator() {
        super.add(new JSeparator());
    }

    public void show(Component invoker, int x, int y) {
    }
}
