package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.event.ActionEvent;
import com.uprfvx.compat.awt.event.ActionListener;
import com.uprfvx.compat.awt.event.ItemEvent;
import com.uprfvx.compat.awt.event.ItemListener;
import com.uprfvx.compat.swing.event.ChangeEvent;
import com.uprfvx.compat.swing.event.ChangeListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Stand-in for {@code javax.swing.AbstractButton}, with Swing's selection and event rules:
 * {@link #setSelected} fires change and item events (not action events); {@link #doClick}
 * (a click by the user) toggles toggle buttons and then fires an action event; a selected radio
 * button in a {@link ButtonGroup} can't be unselected with setSelected(false).
 */
public abstract class AbstractButton extends JComponent {

    private String text = "";
    private boolean selected;
    private String actionCommand;
    private Icon icon;
    ButtonGroup group;
    private final List<ActionListener> actionListeners = new ArrayList<>();
    private final List<ItemListener> itemListeners = new ArrayList<>();
    private final List<ChangeListener> changeListeners = new ArrayList<>();

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getLabel() {
        return text;
    }

    public void setLabel(String label) {
        setText(label);
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean b) {
        if (group != null) {
            group.setSelected(this, b);
            b = group.isSelected(this);
        }
        setSelectedQuietlyAndNotify(b);
    }

    /** Changes the state (if it differs) and fires change and item events. Used by ButtonGroup too. */
    void setSelectedQuietlyAndNotify(boolean b) {
        if (selected == b) return;
        selected = b;
        fireStateChanged();
        fireItemStateChanged(new ItemEvent(this, ItemEvent.ITEM_STATE_CHANGED, this,
                b ? ItemEvent.SELECTED : ItemEvent.DESELECTED));
    }

    /** Whether a click toggles the selection (check boxes, radio buttons, toggle buttons). */
    protected boolean isToggle() {
        return false;
    }

    /** A click by the user. Does nothing if the button is disabled, like in Swing. */
    public void doClick() {
        if (!isEnabled()) return;
        if (isToggle()) {
            setSelected(!isSelected());
        }
        fireActionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, getActionCommand()));
    }

    public void doClick(int pressTime) {
        doClick();
    }

    public String getActionCommand() {
        return actionCommand != null ? actionCommand : text;
    }

    public void setActionCommand(String command) {
        this.actionCommand = command;
    }

    public Icon getIcon() {
        return icon;
    }

    public void setIcon(Icon icon) {
        this.icon = icon;
    }

    public void setMnemonic(int mnemonic) {
    }

    public void setMnemonic(char mnemonic) {
    }

    public void setHorizontalAlignment(int alignment) {
    }

    public void setHorizontalTextPosition(int position) {
    }

    public void setHideActionText(boolean b) {
    }

    public void setMargin(com.uprfvx.compat.awt.Insets margin) {
    }

    public void setFocusPainted(boolean b) {
    }

    public void setContentAreaFilled(boolean b) {
    }

    public void setBorderPainted(boolean b) {
    }

    public Object getModel() {
        return this;
    }

    public void addActionListener(ActionListener l) {
        if (l != null) actionListeners.add(l);
    }

    public void removeActionListener(ActionListener l) {
        actionListeners.remove(l);
    }

    public ActionListener[] getActionListeners() {
        return actionListeners.toArray(new ActionListener[0]);
    }

    public void addItemListener(ItemListener l) {
        if (l != null) itemListeners.add(l);
    }

    public void removeItemListener(ItemListener l) {
        itemListeners.remove(l);
    }

    public void addChangeListener(ChangeListener l) {
        if (l != null) changeListeners.add(l);
    }

    public void removeChangeListener(ChangeListener l) {
        changeListeners.remove(l);
    }

    protected void fireActionPerformed(ActionEvent e) {
        for (ActionListener l : new ArrayList<>(actionListeners)) l.actionPerformed(e);
    }

    protected void fireItemStateChanged(ItemEvent e) {
        for (ItemListener l : new ArrayList<>(itemListeners)) l.itemStateChanged(e);
    }

    protected void fireStateChanged() {
        ChangeEvent e = new ChangeEvent(this);
        for (ChangeListener l : new ArrayList<>(changeListeners)) l.stateChanged(e);
    }
}
