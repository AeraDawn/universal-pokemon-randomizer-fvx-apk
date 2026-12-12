package com.uprfvx.compat.awt;

import com.uprfvx.compat.awt.event.WindowListener;

import java.util.ArrayList;
import java.util.List;

/** Stand-in for {@code java.awt.Window}. Windows are never shown; showing one returns immediately. */
public class Window extends Container {

    protected final List<WindowListener> windowListeners = new ArrayList<>();
    private final Window owner;

    public Window(Window owner) {
        this.owner = owner;
        setVisible(false);
    }

    public Window getOwner() {
        return owner;
    }

    public void pack() {
    }

    public void dispose() {
        setVisible(false);
    }

    public void toFront() {
    }

    public void setLocationRelativeTo(Component c) {
    }

    public void setIconImage(Image image) {
    }

    public void setIconImages(java.util.List<? extends Image> images) {
    }

    public void addWindowListener(WindowListener l) {
        if (l != null) windowListeners.add(l);
    }

    public void removeWindowListener(WindowListener l) {
        windowListeners.remove(l);
    }

    public void setAlwaysOnTop(boolean b) {
    }
}
