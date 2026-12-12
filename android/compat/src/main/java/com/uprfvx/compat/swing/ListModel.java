package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.ListModel}. */
public interface ListModel<E> {
    int getSize();

    E getElementAt(int index);
}
