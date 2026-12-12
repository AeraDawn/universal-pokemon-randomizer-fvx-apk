package com.uprfvx.compat.awt;

import com.uprfvx.compat.awt.event.ComponentListener;
import com.uprfvx.compat.awt.event.KeyListener;
import com.uprfvx.compat.awt.event.MouseListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Stand-in for {@code java.awt.Component}: a model of a control (visible, enabled, colors, ...),
 * without any drawing. The Android app draws the controls itself from this model.
 */
public abstract class Component implements com.uprfvx.compat.awt.image.ImageObserver {

    private String name;
    private boolean visible = true;
    private boolean enabled = true;
    Container parent;
    private Color foreground;
    private Color background;
    private Font font;
    private Cursor cursor;
    private Dimension preferredSize;
    private Dimension minimumSize;
    private Dimension maximumSize;
    private Dimension size = new Dimension(0, 0);
    protected final List<MouseListener> mouseListeners = new ArrayList<>();
    protected final List<ComponentListener> componentListeners = new ArrayList<>();
    protected final List<KeyListener> keyListeners = new ArrayList<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    /** Visible, and so are all its parents. */
    public boolean isShowing() {
        return visible && (parent == null || parent.isShowing());
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Container getParent() {
        return parent;
    }

    public Color getForeground() {
        return foreground;
    }

    public void setForeground(Color c) {
        this.foreground = c;
    }

    public Color getBackground() {
        return background;
    }

    public void setBackground(Color c) {
        this.background = c;
    }

    public Font getFont() {
        return font != null ? font : new Font("Dialog", Font.PLAIN, 12);
    }

    public void setFont(Font f) {
        this.font = f;
    }

    public Cursor getCursor() {
        return cursor;
    }

    public void setCursor(Cursor cursor) {
        this.cursor = cursor;
    }

    public Dimension getPreferredSize() {
        return preferredSize != null ? preferredSize : new Dimension(0, 0);
    }

    public void setPreferredSize(Dimension d) {
        this.preferredSize = d;
    }

    public Dimension getMinimumSize() {
        return minimumSize != null ? minimumSize : new Dimension(0, 0);
    }

    public void setMinimumSize(Dimension d) {
        this.minimumSize = d;
    }

    public Dimension getMaximumSize() {
        return maximumSize != null ? maximumSize : new Dimension(Short.MAX_VALUE, Short.MAX_VALUE);
    }

    public void setMaximumSize(Dimension d) {
        this.maximumSize = d;
    }

    public Dimension getSize() {
        return size;
    }

    public void setSize(Dimension d) {
        this.size = d;
    }

    public void setSize(int w, int h) {
        this.size = new Dimension(w, h);
    }

    public int getWidth() {
        return size.width;
    }

    public int getHeight() {
        return size.height;
    }

    public int getX() {
        return 0;
    }

    public int getY() {
        return 0;
    }

    public void setBounds(int x, int y, int w, int h) {
        setSize(w, h);
    }

    public void setLocation(int x, int y) {
    }

    public Point getLocationOnScreen() {
        return new Point(0, 0);
    }

    public void addMouseListener(MouseListener l) {
        if (l != null) mouseListeners.add(l);
    }

    public void removeMouseListener(MouseListener l) {
        mouseListeners.remove(l);
    }

    public MouseListener[] getMouseListeners() {
        return mouseListeners.toArray(new MouseListener[0]);
    }

    public void addComponentListener(ComponentListener l) {
        if (l != null) componentListeners.add(l);
    }

    public void removeComponentListener(ComponentListener l) {
        componentListeners.remove(l);
    }

    public void addKeyListener(KeyListener l) {
        if (l != null) keyListeners.add(l);
    }

    public void removeKeyListener(KeyListener l) {
        keyListeners.remove(l);
    }

    public void requestFocus() {
    }

    public boolean requestFocusInWindow() {
        return true;
    }

    public void setFocusable(boolean focusable) {
    }

    public void repaint() {
    }

    public void invalidate() {
    }

    public void validate() {
    }

    public void revalidate() {
    }

    public Toolkit getToolkit() {
        return Toolkit.getDefaultToolkit();
    }

    public Graphics getGraphics() {
        return null;
    }

    @Override
    public boolean imageUpdate(Image img, int infoflags, int x, int y, int width, int height) {
        return false;
    }
}
