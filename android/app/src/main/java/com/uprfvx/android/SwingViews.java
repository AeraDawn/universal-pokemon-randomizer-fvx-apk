package com.uprfvx.android;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import com.uprfvx.compat.awt.Component;
import com.uprfvx.compat.awt.Container;
import com.uprfvx.compat.swing.AbstractButton;
import com.uprfvx.compat.swing.JButton;
import com.uprfvx.compat.swing.JComboBox;
import com.uprfvx.compat.swing.JComponent;
import com.uprfvx.compat.swing.JLabel;
import com.uprfvx.compat.swing.JMenuItem;
import com.uprfvx.compat.swing.JRadioButton;
import com.uprfvx.compat.swing.JSeparator;
import com.uprfvx.compat.swing.JSlider;
import com.uprfvx.compat.swing.JSpinner;
import com.uprfvx.compat.swing.JTabbedPane;
import com.uprfvx.compat.swing.JTextArea;
import com.uprfvx.compat.swing.JTextField;
import com.uprfvx.compat.swing.border.TitledBorder;
import com.uprfvx.random.gui.SpinSlider;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the desktop window's controls (the :compat Swing models) as Android views, in the window's
 * order. Hidden controls are left out, as are titled panels with nothing to set in them. Using a
 * view calls the control the way a click in the desktop window would (so the window's own listeners
 * react), then {@link Callbacks#changed()} asks for the views to be drawn again from the new state.
 * Long-pressing a control shows its tooltip.
 */
final class SwingViews {

    interface Callbacks {
        /** A control was used; draw everything again. */
        void changed();

        /** A button that the app handles itself; return true if it did. */
        boolean buttonClicked(AbstractButton button);
    }

    private final Context context;
    private final Callbacks callbacks;

    SwingViews(Context context, Callbacks callbacks) {
        this.context = context;
        this.callbacks = callbacks;
    }

    // ------------------------------------------------------------------ what is shown

    private static boolean isControl(Component c) {
        return (c instanceof AbstractButton && !(c instanceof JMenuItem)) || c instanceof JComboBox
                || c instanceof JSlider || c instanceof JSpinner || c instanceof JTextField || c instanceof SpinSlider;
    }

    /** Whether a component shows at least one control (so it is worth showing). */
    static boolean hasVisibleControls(Component c) {
        if (c == null || !c.isVisible()) return false;
        if (isControl(c)) return true;
        if (c instanceof Container) {
            for (Component k : ((Container) c).getComponents()) {
                if (hasVisibleControls(k)) return true;
            }
        }
        return false;
    }

    private static String titleOf(Component c) {
        if (c instanceof JComponent && ((JComponent) c).getBorder() instanceof TitledBorder) {
            String t = ((TitledBorder) ((JComponent) c).getBorder()).getTitle();
            return t == null ? null : AppState.stripHtml(t);
        }
        return null;
    }

    // ------------------------------------------------------------------ drawing

    /** Adds the views for a component and its children to out. */
    void render(Component c, LinearLayout out, int depth) {
        if (c == null || !c.isVisible()) return;
        if (c instanceof SpinSlider) {
            View v = spinSlider((SpinSlider) c);
            if (v != null) out.addView(v);
            return;
        }
        if (c instanceof JTabbedPane) {
            JTabbedPane tabs = (JTabbedPane) c;
            for (int i = 0; i < tabs.getTabCount(); i++) {
                Component tab = tabs.getComponentAt(i);
                if (!hasVisibleControls(tab)) continue;
                out.addView(header(AppState.stripHtml(tabs.getTitleAt(i)), depth));
                render(tab, indented(out, depth), depth + 1);
            }
            return;
        }
        if (isControl(c) || c instanceof JLabel || c instanceof JTextArea || c instanceof JSeparator) {
            View v = leaf(c);
            if (v != null) out.addView(v);
            return;
        }
        if (c instanceof Container) {
            String title = titleOf(c);
            if (title != null && !title.isEmpty()) {
                if (!hasVisibleControls(c)) return;
                out.addView(header(title, depth));
                LinearLayout inner = indented(out, depth);
                for (Component k : ((Container) c).getComponents()) render(k, inner, depth + 1);
            } else {
                for (Component k : ((Container) c).getComponents()) render(k, out, depth);
            }
        }
    }

    private LinearLayout indented(LinearLayout out, int depth) {
        LinearLayout inner = new LinearLayout(context);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(depth == 0 ? 0 : dp(12), 0, 0, dp(4));
        out.addView(inner);
        return inner;
    }

    private View leaf(Component c) {
        if (c instanceof JRadioButton) return compound(new RadioButton(context), (AbstractButton) c);
        if (c instanceof JButton) return button((JButton) c);
        if (c instanceof AbstractButton && !(c instanceof JMenuItem)) {
            return compound(new CheckBox(context), (AbstractButton) c);
        }
        if (c instanceof JComboBox) return comboBox((JComboBox<?>) c);
        if (c instanceof JSlider) return slider((JSlider) c);
        if (c instanceof JSpinner) return spinner((JSpinner) c);
        if (c instanceof JTextField) return textField((JTextField) c);
        if (c instanceof JTextArea) return label(((JTextArea) c).getText(), c);
        if (c instanceof JLabel) return label(((JLabel) c).getText(), c);
        if (c instanceof JSeparator) return null;
        return null;
    }

    private View header(String text, int depth) {
        TextView t = new TextView(context);
        t.setText(text);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, depth == 0 ? 18 : depth == 1 ? 16 : 15);
        t.setPadding(0, dp(depth == 0 ? 16 : 10), 0, dp(2));
        return t;
    }

    private View label(String text, Component c) {
        String s = text == null ? "" : AppState.stripHtml(text);
        if (s.isEmpty()) return null;
        TextView t = new TextView(context);
        t.setText(s);
        t.setPadding(0, dp(6), 0, dp(2));
        common(t, c);
        return t;
    }

    private View compound(CompoundButton b, AbstractButton model) {
        b.setText(AppState.stripHtml(model.getText()));
        b.setChecked(model.isSelected());
        b.setOnClickListener(v -> {
            model.doClick();
            callbacks.changed();
        });
        common(b, model);
        return b;
    }

    private View button(JButton model) {
        Button b = new Button(context);
        b.setText(AppState.stripHtml(model.getText()));
        b.setAllCaps(false);
        b.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        b.setOnClickListener(v -> {
            if (!callbacks.buttonClicked(model)) {
                model.doClick();
            }
            callbacks.changed();
        });
        common(b, model);
        return b;
    }

    private View comboBox(JComboBox<?> model) {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < model.getItemCount(); i++) names.add(AppState.stripHtml(model.getDisplayText(i)));
        if (names.isEmpty()) return null;
        Spinner sp = new Spinner(context);
        sp.setAdapter(new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, names));
        int selected = model.getSelectedIndex();
        if (selected >= 0) sp.setSelection(selected, false);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position != model.getSelectedIndex()) {
                    model.setSelectedIndex(position);
                    callbacks.changed();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        common(sp, model);
        return sp;
    }

    private View slider(JSlider model) {
        return seekRow(model.getMinimum(), model.getMaximum(), model.getValue(), "", model.isEnabled(), model,
                value -> {
                    int v = value;
                    if (model.getSnapToTicks()) {
                        int tick = model.getMinorTickSpacing() > 0 ? model.getMinorTickSpacing()
                                : model.getMajorTickSpacing();
                        if (tick > 0) {
                            v = model.getMinimum() + Math.round((v - model.getMinimum()) / (float) tick) * tick;
                        }
                    }
                    model.setValue(v);
                });
    }

    private View spinSlider(SpinSlider model) {
        JSlider slider = find(model, JSlider.class);
        JSpinner spinner = find(model, JSpinner.class);
        if (slider == null || spinner == null) return null;
        String pattern = spinner.getFormatPattern();
        String suffix = pattern != null && pattern.contains("%") ? "%" : "";
        return seekRow(slider.getMinimum(), slider.getMaximum(), slider.getValue(), suffix, slider.isEnabled(),
                slider, spinner::setValue);
    }

    private interface IntSetter {
        void set(int value);
    }

    private View seekRow(int min, int max, int value, String suffix, boolean enabled, JComponent tooltipSource,
                         IntSetter setter) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        SeekBar bar = new SeekBar(context);
        bar.setMax(Math.max(0, max - min));
        bar.setProgress(value - min);
        TextView label = new TextView(context);
        label.setMinWidth(dp(56));
        label.setGravity(Gravity.END);
        label.setText(value + suffix);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                label.setText((progress + min) + suffix);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                setter.set(seekBar.getProgress() + min);
                callbacks.changed();
            }
        });
        row.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(label);
        bar.setEnabled(enabled);
        row.setAlpha(enabled ? 1f : 0.5f);
        addTooltip(row, tooltipSource);
        addTooltip(bar, tooltipSource);
        return row;
    }

    private View spinner(JSpinner model) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        String pattern = model.getFormatPattern();
        String suffix = pattern != null && pattern.contains("%") ? "%" : "";
        Button minus = new Button(context);
        minus.setText("−");
        Button plus = new Button(context);
        plus.setText("+");
        TextView value = new TextView(context);
        value.setText(model.getValue() + suffix);
        value.setGravity(Gravity.CENTER);
        value.setMinWidth(dp(56));
        minus.setOnClickListener(v -> {
            Object prev = model.getPreviousValue();
            if (prev != null) {
                model.setValue(prev);
                callbacks.changed();
            }
        });
        plus.setOnClickListener(v -> {
            Object next = model.getNextValue();
            if (next != null) {
                model.setValue(next);
                callbacks.changed();
            }
        });
        row.addView(minus);
        row.addView(value);
        row.addView(plus);
        minus.setEnabled(model.isEnabled());
        plus.setEnabled(model.isEnabled());
        row.setAlpha(model.isEnabled() ? 1f : 0.5f);
        addTooltip(row, model);
        return row;
    }

    private View textField(JTextField model) {
        EditText e = new EditText(context);
        e.setText(model.getText());
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        e.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                // typing doesn't redraw the screen (that would interrupt the typing)
                model.setText(s.toString());
            }
        });
        common(e, model);
        return e;
    }

    private void common(View v, Component c) {
        v.setEnabled(c.isEnabled());
        if (!c.isEnabled()) v.setAlpha(0.5f);
        if (c instanceof JComponent) addTooltip(v, (JComponent) c);
    }

    private void addTooltip(View v, JComponent c) {
        String tip = c.getToolTipText();
        if (tip == null || tip.trim().isEmpty()) return;
        String text = AppState.stripHtml(tip);
        v.setOnLongClickListener(x -> {
            new AlertDialog.Builder(context).setMessage(text).setPositiveButton(android.R.string.ok, null).show();
            return true;
        });
    }

    private static <T extends Component> T find(Component c, Class<T> type) {
        if (type.isInstance(c)) return type.cast(c);
        if (c instanceof Container) {
            for (Component k : ((Container) c).getComponents()) {
                T found = find(k, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, context.getResources().getDisplayMetrics());
    }
}
