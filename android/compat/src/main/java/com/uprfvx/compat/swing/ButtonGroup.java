package com.uprfvx.compat.swing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/** Stand-in for {@code javax.swing.ButtonGroup}: at most one selected button, as in Swing. */
public class ButtonGroup {

    private final List<AbstractButton> buttons = new ArrayList<>();
    private AbstractButton selection;

    public void add(AbstractButton b) {
        if (b == null) return;
        buttons.add(b);
        if (b.isSelected()) {
            if (selection == null) {
                selection = b;
            } else {
                b.setSelectedQuietlyAndNotify(false);
            }
        }
        b.group = this;
    }

    public void remove(AbstractButton b) {
        if (b == null) return;
        buttons.remove(b);
        if (b == selection) selection = null;
        b.group = null;
    }

    public void clearSelection() {
        if (selection != null) {
            AbstractButton old = selection;
            selection = null;
            old.setSelectedQuietlyAndNotify(false);
        }
    }

    public Enumeration<AbstractButton> getElements() {
        return Collections.enumeration(new ArrayList<>(buttons));
    }

    public int getButtonCount() {
        return buttons.size();
    }

    public Object getSelection() {
        return selection;
    }

    /** As in Swing: selecting deselects the previous button; unselecting the selected one is ignored. */
    void setSelected(AbstractButton b, boolean selected) {
        if (selected && b != selection) {
            AbstractButton old = selection;
            selection = b;
            if (old != null) old.setSelectedQuietlyAndNotify(false);
        }
    }

    public void setSelected(Object model, boolean selected) {
        if (model instanceof AbstractButton) setSelected((AbstractButton) model, selected);
    }

    boolean isSelected(AbstractButton b) {
        return b == selection;
    }

    public boolean isSelected(Object model) {
        return model == selection;
    }
}
