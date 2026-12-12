package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.ComboBoxModel}. */
public interface ComboBoxModel<E> extends ListModel<E> {
    void setSelectedItem(Object item);

    Object getSelectedItem();
}
