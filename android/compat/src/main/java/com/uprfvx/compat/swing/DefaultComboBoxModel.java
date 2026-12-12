package com.uprfvx.compat.swing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Vector;

/**
 * Stand-in for {@code javax.swing.DefaultComboBoxModel}. As in Swing, the first item added to an
 * empty model becomes the selection. The owning JComboBox is told about changes.
 */
public class DefaultComboBoxModel<E> implements ComboBoxModel<E> {

    private final List<E> items = new ArrayList<>();
    private Object selected;
    Runnable onChange;

    public DefaultComboBoxModel() {
    }

    public DefaultComboBoxModel(E[] items) {
        this.items.addAll(Arrays.asList(items));
        if (!this.items.isEmpty()) selected = this.items.get(0);
    }

    public DefaultComboBoxModel(Vector<E> items) {
        this.items.addAll(items);
        if (!this.items.isEmpty()) selected = this.items.get(0);
    }

    @Override
    public int getSize() {
        return items.size();
    }

    @Override
    public E getElementAt(int index) {
        return index >= 0 && index < items.size() ? items.get(index) : null;
    }

    public int getIndexOf(Object o) {
        return items.indexOf(o);
    }

    @Override
    public Object getSelectedItem() {
        return selected;
    }

    @Override
    public void setSelectedItem(Object item) {
        if ((selected != null && !selected.equals(item)) || (selected == null && item != null)) {
            selected = item;
            changed();
        }
    }

    public void addElement(E item) {
        items.add(item);
        if (items.size() == 1 && selected == null && item != null) {
            setSelectedItem(item);
        }
    }

    public void insertElementAt(E item, int index) {
        items.add(index, item);
    }

    public void removeElementAt(int index) {
        E removed = items.get(index);
        if (removed == selected) {
            if (index == 0) {
                setSelectedItem(items.size() == 1 ? null : items.get(1));
            } else {
                setSelectedItem(items.get(index - 1));
            }
        }
        items.remove(index);
    }

    public void removeElement(Object item) {
        int i = items.indexOf(item);
        if (i >= 0) removeElementAt(i);
    }

    public void removeAllElements() {
        if (!items.isEmpty()) {
            items.clear();
            selected = null;
            changed();
        } else {
            selected = null;
        }
    }

    public void addAll(java.util.Collection<? extends E> c) {
        for (E e : c) addElement(e);
    }

    private void changed() {
        if (onChange != null) onChange.run();
    }
}
