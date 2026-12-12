package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Component;
import com.uprfvx.compat.awt.event.ActionEvent;
import com.uprfvx.compat.awt.event.ActionListener;
import com.uprfvx.compat.awt.event.ItemEvent;
import com.uprfvx.compat.awt.event.ItemListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Vector;

/**
 * Stand-in for {@code javax.swing.JComboBox}, with Swing's events: selecting fires item events
 * (deselected, then selected) when the selection changes, and an action event.
 */
public class JComboBox<E> extends JComponent {

    private ComboBoxModel<E> model;
    private Object selectedItemReminder;
    private boolean selectingItem;
    private ListCellRenderer<? super E> renderer;
    private boolean editable;
    private int maximumRowCount = 8;
    private final List<ActionListener> actionListeners = new ArrayList<>();
    private final List<ItemListener> itemListeners = new ArrayList<>();

    public JComboBox() {
        setModel(new DefaultComboBoxModel<>());
    }

    public JComboBox(E[] items) {
        setModel(new DefaultComboBoxModel<>(items));
    }

    public JComboBox(Vector<E> items) {
        setModel(new DefaultComboBoxModel<>(items));
    }

    public JComboBox(ComboBoxModel<E> model) {
        setModel(model);
    }

    public ComboBoxModel<E> getModel() {
        return model;
    }

    public void setModel(ComboBoxModel<E> model) {
        if (this.model instanceof DefaultComboBoxModel) ((DefaultComboBoxModel<E>) this.model).onChange = null;
        this.model = model;
        if (model instanceof DefaultComboBoxModel) ((DefaultComboBoxModel<E>) model).onChange = this::contentsChanged;
        selectedItemReminder = model.getSelectedItem();
    }

    /** Called when the model's selection changed (Swing's contentsChanged). */
    private void contentsChanged() {
        Object oldSelection = selectedItemReminder;
        Object newSelection = model.getSelectedItem();
        if (oldSelection == null || !oldSelection.equals(newSelection)) {
            selectedItemChanged();
            if (!selectingItem) {
                fireActionEvent();
            }
        }
    }

    private void selectedItemChanged() {
        if (selectedItemReminder != null) {
            fireItemStateChanged(new ItemEvent(this, ItemEvent.ITEM_STATE_CHANGED, selectedItemReminder,
                    ItemEvent.DESELECTED));
        }
        selectedItemReminder = model.getSelectedItem();
        if (selectedItemReminder != null) {
            fireItemStateChanged(new ItemEvent(this, ItemEvent.ITEM_STATE_CHANGED, selectedItemReminder,
                    ItemEvent.SELECTED));
        }
    }

    public int getItemCount() {
        return model.getSize();
    }

    public E getItemAt(int index) {
        return model.getElementAt(index);
    }

    public Object getSelectedItem() {
        return model.getSelectedItem();
    }

    public void setSelectedItem(Object item) {
        Object oldSelection = selectedItemReminder;
        Object objectToSelect = item;
        if (oldSelection == null || !oldSelection.equals(item)) {
            if (item != null && !editable) {
                boolean found = false;
                for (int i = 0; i < model.getSize(); i++) {
                    if (item.equals(model.getElementAt(i))) {
                        found = true;
                        objectToSelect = model.getElementAt(i);
                        break;
                    }
                }
                if (!found) return;
            }
            selectingItem = true;
            model.setSelectedItem(objectToSelect);
            selectingItem = false;
            if (selectedItemReminder != model.getSelectedItem()) {
                selectedItemChanged();
            }
        }
        fireActionEvent();
    }

    public int getSelectedIndex() {
        Object sel = model.getSelectedItem();
        for (int i = 0; i < model.getSize(); i++) {
            if (Objects.equals(sel, model.getElementAt(i))) return i;
        }
        return -1;
    }

    public void setSelectedIndex(int index) {
        int size = model.getSize();
        if (index == -1) {
            setSelectedItem(null);
        } else if (index < -1 || index >= size) {
            throw new IllegalArgumentException("setSelectedIndex: " + index + " out of bounds");
        } else {
            setSelectedItem(model.getElementAt(index));
        }
    }

    private DefaultComboBoxModel<E> mutableModel() {
        if (!(model instanceof DefaultComboBoxModel)) {
            throw new RuntimeException("Cannot use this method with a non-Mutable data model.");
        }
        return (DefaultComboBoxModel<E>) model;
    }

    public void addItem(E item) {
        mutableModel().addElement(item);
    }

    public void insertItemAt(E item, int index) {
        mutableModel().insertElementAt(item, index);
    }

    public void removeItem(Object item) {
        mutableModel().removeElement(item);
    }

    public void removeItemAt(int index) {
        mutableModel().removeElementAt(index);
    }

    public void removeAllItems() {
        mutableModel().removeAllElements();
    }

    public ListCellRenderer<? super E> getRenderer() {
        return renderer;
    }

    private JList<E> popupList;

    public void setRenderer(ListCellRenderer<? super E> renderer) {
        this.renderer = renderer;
    }

    /** The text shown for an item: from the renderer if one is set, as Swing would draw it. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public String getDisplayText(int index) {
        E value = model.getElementAt(index);
        if (renderer != null) {
            // Swing passes the popup's list; renderers may set its tool tip etc.
            if (popupList == null) popupList = new JList<>();
            Component c = ((ListCellRenderer) renderer).getListCellRendererComponent(popupList, value, index, false, false);
            if (c instanceof JLabel) return ((JLabel) c).getText();
        }
        return value == null ? "" : value.toString();
    }

    public boolean isEditable() {
        return editable;
    }

    public void setEditable(boolean editable) {
        this.editable = editable;
    }

    public void setMaximumRowCount(int count) {
        this.maximumRowCount = count;
    }

    public int getMaximumRowCount() {
        return maximumRowCount;
    }

    public void setPrototypeDisplayValue(E value) {
    }

    public void addActionListener(ActionListener l) {
        if (l != null) actionListeners.add(l);
    }

    public void removeActionListener(ActionListener l) {
        actionListeners.remove(l);
    }

    public void addItemListener(ItemListener l) {
        if (l != null) itemListeners.add(l);
    }

    public void removeItemListener(ItemListener l) {
        itemListeners.remove(l);
    }

    protected void fireActionEvent() {
        ActionEvent e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "comboBoxChanged");
        for (ActionListener l : new ArrayList<>(actionListeners)) l.actionPerformed(e);
    }

    protected void fireItemStateChanged(ItemEvent e) {
        for (ItemListener l : new ArrayList<>(itemListeners)) l.itemStateChanged(e);
    }
}
