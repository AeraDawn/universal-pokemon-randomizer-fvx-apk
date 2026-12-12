package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Component;
import com.uprfvx.compat.awt.Container;
import com.uprfvx.compat.awt.LayoutManager;

/**
 * Stand-in for {@code javax.swing.GroupLayout} (used by dialogs built with NetBeans).
 * The groups only record nothing; layouts don't apply here.
 */
public class GroupLayout implements LayoutManager {
    public static final int DEFAULT_SIZE = -1;
    public static final int PREFERRED_SIZE = -2;

    public enum Alignment { LEADING, TRAILING, CENTER, BASELINE }

    public GroupLayout(Container host) {
    }

    public void setHorizontalGroup(Group g) {
    }

    public void setVerticalGroup(Group g) {
    }

    public void setAutoCreateGaps(boolean b) {
    }

    public void setAutoCreateContainerGaps(boolean b) {
    }

    public void linkSize(Component... components) {
    }

    public void linkSize(int axis, Component... components) {
    }

    public ParallelGroup createParallelGroup() {
        return new ParallelGroup();
    }

    public ParallelGroup createParallelGroup(Alignment alignment) {
        return new ParallelGroup();
    }

    public ParallelGroup createParallelGroup(Alignment alignment, boolean resizable) {
        return new ParallelGroup();
    }

    public ParallelGroup createBaselineGroup(boolean resizable, boolean anchorBaselineToTop) {
        return new ParallelGroup();
    }

    public SequentialGroup createSequentialGroup() {
        return new SequentialGroup();
    }

    /** Stand-in for {@code GroupLayout.Group}. */
    public abstract static class Group {
    }

    /** Stand-in for {@code GroupLayout.ParallelGroup}. */
    public static class ParallelGroup extends Group {
        public ParallelGroup addGroup(Group g) {
            return this;
        }

        public ParallelGroup addGroup(Alignment a, Group g) {
            return this;
        }

        public ParallelGroup addComponent(Component c) {
            return this;
        }

        public ParallelGroup addComponent(Component c, int min, int pref, int max) {
            return this;
        }

        public ParallelGroup addComponent(Component c, Alignment a) {
            return this;
        }

        public ParallelGroup addComponent(Component c, Alignment a, int min, int pref, int max) {
            return this;
        }

        public ParallelGroup addGap(int size) {
            return this;
        }

        public ParallelGroup addGap(int min, int pref, int max) {
            return this;
        }
    }

    /** Stand-in for {@code GroupLayout.SequentialGroup}. */
    public static class SequentialGroup extends Group {
        public SequentialGroup addGroup(Group g) {
            return this;
        }

        public SequentialGroup addGroup(boolean useAsBaseline, Group g) {
            return this;
        }

        public SequentialGroup addComponent(Component c) {
            return this;
        }

        public SequentialGroup addComponent(Component c, int min, int pref, int max) {
            return this;
        }

        public SequentialGroup addComponent(boolean useAsBaseline, Component c) {
            return this;
        }

        public SequentialGroup addGap(int size) {
            return this;
        }

        public SequentialGroup addGap(int min, int pref, int max) {
            return this;
        }

        public SequentialGroup addContainerGap() {
            return this;
        }

        public SequentialGroup addContainerGap(int pref, int max) {
            return this;
        }

        public SequentialGroup addPreferredGap(LayoutStyle.ComponentPlacement type) {
            return this;
        }

        public SequentialGroup addPreferredGap(LayoutStyle.ComponentPlacement type, int pref, int max) {
            return this;
        }

        public SequentialGroup addPreferredGap(JComponent c1, JComponent c2, LayoutStyle.ComponentPlacement type) {
            return this;
        }
    }
}
