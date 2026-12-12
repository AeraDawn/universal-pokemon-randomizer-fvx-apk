package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Component;

/** Stand-in for {@code javax.swing.ListCellRenderer}. */
public interface ListCellRenderer<E> {
    Component getListCellRendererComponent(JList<? extends E> list, E value, int index, boolean isSelected,
                                           boolean cellHasFocus);
}
