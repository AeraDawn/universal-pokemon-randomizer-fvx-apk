package com.uprfvx.compat.awt;

import java.util.ArrayList;
import java.util.List;

/**
 * Stand-in for {@code java.awt.Container}: holds child components in order, with the
 * layout constraints they were added with.
 */
public class Container extends Component {

    private final List<Component> children = new ArrayList<>();
    private final List<Object> constraints = new ArrayList<>();
    private LayoutManager layout;

    public Component add(Component c) {
        return add(c, null, -1);
    }

    public Component add(Component c, int index) {
        return add(c, null, index);
    }

    public void add(Component c, Object constraint) {
        add(c, constraint, -1);
    }

    public Component add(String name, Component c) {
        return add(c, name, -1);
    }

    public Component add(Component c, Object constraint, int index) {
        if (c.parent != null) c.parent.remove(c);
        c.parent = this;
        if (index < 0 || index > children.size()) {
            children.add(c);
            constraints.add(constraint);
        } else {
            children.add(index, c);
            constraints.add(index, constraint);
        }
        return c;
    }

    public void remove(Component c) {
        int i = children.indexOf(c);
        if (i >= 0) remove(i);
    }

    public void remove(int index) {
        Component c = children.remove(index);
        constraints.remove(index);
        c.parent = null;
    }

    public void removeAll() {
        for (Component c : children) c.parent = null;
        children.clear();
        constraints.clear();
    }

    public int getComponentCount() {
        return children.size();
    }

    public Component getComponent(int n) {
        return children.get(n);
    }

    public Component[] getComponents() {
        return children.toArray(new Component[0]);
    }

    /** The constraints the child at this index was added with (may be null). */
    public Object getConstraintsAt(int n) {
        return constraints.get(n);
    }

    public LayoutManager getLayout() {
        return layout;
    }

    public void setLayout(LayoutManager layout) {
        this.layout = layout;
    }

    public Insets getInsets() {
        return new Insets(0, 0, 0, 0);
    }

    public void doLayout() {
    }
}
