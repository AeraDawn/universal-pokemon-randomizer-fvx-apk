package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Component;

import java.util.ArrayList;
import java.util.List;

/** Stand-in for {@code javax.swing.JTabbedPane}: a list of titled tabs. */
public class JTabbedPane extends JComponent {

    private final List<String> titles = new ArrayList<>();
    private final List<Boolean> enabled = new ArrayList<>();
    private final List<String> tips = new ArrayList<>();
    private int selectedIndex = -1;

    public void addTab(String title, Component c) {
        insertTab(title, null, c, null, getTabCount());
    }

    public void addTab(String title, Icon icon, Component c) {
        insertTab(title, icon, c, null, getTabCount());
    }

    public void addTab(String title, Icon icon, Component c, String tip) {
        insertTab(title, icon, c, tip, getTabCount());
    }

    public void insertTab(String title, Icon icon, Component c, String tip, int index) {
        super.add(c, null, index);
        titles.add(index, title);
        enabled.add(index, true);
        tips.add(index, tip);
        if (selectedIndex < 0) selectedIndex = 0;
    }

    @Override
    public void remove(int index) {
        super.remove(index);
        titles.remove(index);
        enabled.remove(index);
        tips.remove(index);
        if (selectedIndex >= getTabCount()) selectedIndex = getTabCount() - 1;
    }

    public void removeTabAt(int index) {
        remove(index);
    }

    public int getTabCount() {
        return titles.size();
    }

    public String getTitleAt(int i) {
        return titles.get(i);
    }

    public void setTitleAt(int i, String title) {
        titles.set(i, title);
    }

    public Component getComponentAt(int i) {
        return getComponent(i);
    }

    public boolean isEnabledAt(int i) {
        return enabled.get(i);
    }

    public void setEnabledAt(int i, boolean b) {
        enabled.set(i, b);
    }

    public String getToolTipTextAt(int i) {
        return tips.get(i);
    }

    public void setToolTipTextAt(int i, String tip) {
        tips.set(i, tip);
    }

    public int indexOfComponent(Component c) {
        for (int i = 0; i < getTabCount(); i++) if (getComponent(i) == c) return i;
        return -1;
    }

    public int indexOfTab(String title) {
        return titles.indexOf(title);
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(int i) {
        selectedIndex = i;
    }

    public Component getSelectedComponent() {
        return selectedIndex >= 0 ? getComponent(selectedIndex) : null;
    }

    public void setSelectedComponent(Component c) {
        selectedIndex = indexOfComponent(c);
    }

    public void setTabLayoutPolicy(int policy) {
    }

    public void setTabPlacement(int placement) {
    }
}
