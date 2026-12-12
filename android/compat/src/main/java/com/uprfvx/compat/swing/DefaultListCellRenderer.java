package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Component;

/** Stand-in for {@code javax.swing.DefaultListCellRenderer}: a label showing the value's text. */
public class DefaultListCellRenderer extends JLabel implements ListCellRenderer<Object> {
    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                                                  boolean cellHasFocus) {
        setText(value == null ? "" : value.toString());
        return this;
    }
}
