package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Component;

/** Stand-in for {@code javax.swing.JScrollPane}: just holds its view as its only child. */
public class JScrollPane extends JComponent {
    public static final int VERTICAL_SCROLLBAR_AS_NEEDED = 20;
    public static final int HORIZONTAL_SCROLLBAR_AS_NEEDED = 30;
    public static final int HORIZONTAL_SCROLLBAR_NEVER = 31;

    public JScrollPane() {
    }

    public JScrollPane(Component view) {
        setViewportView(view);
    }

    public void setViewportView(Component view) {
        removeAll();
        if (view != null) add(view);
    }

    public void setHorizontalScrollBarPolicy(int policy) {
    }

    public void setVerticalScrollBarPolicy(int policy) {
    }

    public void setHorizontalScrollBar(JScrollBar bar) {
    }

    public void setVerticalScrollBar(JScrollBar bar) {
    }

    public JScrollBar getVerticalScrollBar() {
        return new JScrollBar();
    }

    /** Stand-in for {@code javax.swing.JScrollBar}. */
    public static class JScrollBar extends JComponent {
        public void setUnitIncrement(int unit) {
        }
    }
}
