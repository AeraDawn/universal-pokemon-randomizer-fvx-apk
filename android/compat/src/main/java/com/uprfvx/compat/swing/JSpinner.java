package com.uprfvx.compat.swing;

import com.uprfvx.compat.swing.event.ChangeEvent;
import com.uprfvx.compat.swing.event.ChangeListener;

import java.util.ArrayList;
import java.util.List;

/** Stand-in for {@code javax.swing.JSpinner}: passes on its model's change events. */
public class JSpinner extends JComponent {

    private SpinnerModel model;
    private final ChangeListener modelListener = e -> fireStateChanged();
    private final List<ChangeListener> listeners = new ArrayList<>();
    private JComponent editor;

    public JSpinner() {
        this(new SpinnerNumberModel());
    }

    public JSpinner(SpinnerModel model) {
        setModel(model);
    }

    public SpinnerModel getModel() {
        return model;
    }

    public void setModel(SpinnerModel model) {
        if (model == null) throw new IllegalArgumentException("null model");
        if (this.model != null) this.model.removeChangeListener(modelListener);
        boolean changed = this.model != null && this.model != model;
        this.model = model;
        model.addChangeListener(modelListener);
        if (changed) fireStateChanged();
    }

    public Object getValue() {
        return model.getValue();
    }

    public void setValue(Object value) {
        model.setValue(value);
    }

    public Object getNextValue() {
        return model.getNextValue();
    }

    public Object getPreviousValue() {
        return model.getPreviousValue();
    }

    public JComponent getEditor() {
        if (editor == null) editor = new DefaultEditor(this);
        return editor;
    }

    public void setEditor(JComponent editor) {
        this.editor = editor;
    }

    /** The number format pattern of the editor, if a NumberEditor was set (e.g. "0'%'"). */
    public String getFormatPattern() {
        return editor instanceof NumberEditor ? ((NumberEditor) editor).pattern : null;
    }

    public void addChangeListener(ChangeListener l) {
        if (l != null) listeners.add(l);
    }

    public void removeChangeListener(ChangeListener l) {
        listeners.remove(l);
    }

    protected void fireStateChanged() {
        ChangeEvent e = new ChangeEvent(this);
        for (ChangeListener l : new ArrayList<>(listeners)) l.stateChanged(e);
    }

    /** Stand-in for {@code javax.swing.JSpinner.DefaultEditor}. */
    public static class DefaultEditor extends JPanel {
        private final JFormattedTextField textField = new JFormattedTextField();

        public DefaultEditor(JSpinner spinner) {
        }

        public JFormattedTextField getTextField() {
            return textField;
        }
    }

    /** Stand-in for {@code javax.swing.JSpinner.NumberEditor}. */
    public static class NumberEditor extends DefaultEditor {
        final String pattern;

        public NumberEditor(JSpinner spinner) {
            this(spinner, null);
        }

        public NumberEditor(JSpinner spinner, String pattern) {
            super(spinner);
            this.pattern = pattern;
        }
    }
}
