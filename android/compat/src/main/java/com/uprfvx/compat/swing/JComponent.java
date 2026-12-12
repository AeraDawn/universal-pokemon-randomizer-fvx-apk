package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Container;
import com.uprfvx.compat.swing.border.Border;

import java.util.HashMap;
import java.util.Map;

/** Stand-in for {@code javax.swing.JComponent}. */
public abstract class JComponent extends Container {

    public static final int WHEN_FOCUSED = 0;
    public static final int WHEN_ANCESTOR_OF_FOCUSED_COMPONENT = 1;
    public static final int WHEN_IN_FOCUSED_WINDOW = 2;

    private String toolTipText;
    private Border border;
    private boolean opaque = true;
    private final Map<Object, Object> clientProperties = new HashMap<>();

    public String getToolTipText() {
        return toolTipText;
    }

    public void setToolTipText(String text) {
        this.toolTipText = text;
    }

    public Border getBorder() {
        return border;
    }

    public void setBorder(Border border) {
        this.border = border;
    }

    public boolean isOpaque() {
        return opaque;
    }

    public void setOpaque(boolean opaque) {
        this.opaque = opaque;
    }

    public void putClientProperty(Object key, Object value) {
        clientProperties.put(key, value);
    }

    public Object getClientProperty(Object key) {
        return clientProperties.get(key);
    }

    public void setAlignmentX(float a) {
    }

    public void setAlignmentY(float a) {
    }

    public void setAutoscrolls(boolean b) {
    }

    public void setInheritsPopupMenu(boolean b) {
    }

    public void setRequestFocusEnabled(boolean b) {
    }

    public void setVerifyInputWhenFocusTarget(boolean b) {
    }

    public void setDoubleBuffered(boolean b) {
    }

    public void setComponentPopupMenu(JPopupMenu popup) {
    }

    public JRootPane getRootPane() {
        return new JRootPane();
    }

    public void scrollRectToVisible(Object rect) {
    }

    public void registerKeyboardAction(com.uprfvx.compat.awt.event.ActionListener l, KeyStroke k, int condition) {
    }
}
