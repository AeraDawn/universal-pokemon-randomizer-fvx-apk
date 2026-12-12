package com.uprfvx.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import com.uprfvx.random.Settings;
import com.uprfvx.random.gui.MiscTweakStrings;
import com.uprfvx.romio.MiscTweak;
import com.uprfvx.romio.gamedata.BattleStyle;
import com.uprfvx.romio.gamedata.Type;
import com.uprfvx.romio.romhandlers.RomHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Edits a copy of the current {@link Settings}, one control per setting, in the order of
 * Settings.java (see {@link SettingsSchema}). Leaving the screen with "Done" or Back keeps the changes.
 * <br>
 * Unlike the desktop GUI, options are not hidden or greyed out per game; the core's
 * {@code Settings.tweakForRom} still adjusts settings that don't apply to the loaded game.
 */
public class SettingsActivity extends Activity {

    private Settings working;
    private boolean applied;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        working = AppState.copyOfSettings();
        SettingsSchema schema;
        try {
            schema = SettingsSchema.get(this);
        } catch (Exception e) {
            new AlertDialog.Builder(this).setTitle("Settings")
                    .setMessage("Could not read the list of settings: " + e)
                    .setPositiveButton(android.R.string.ok, (d, w) -> finish()).show();
            return;
        }
        setContentView(buildLayout(schema));
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private View buildLayout(SettingsSchema schema) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        ScrollView scroll = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(24));
        scroll.addView(col);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        RomHandler rh = AppState.romHandler;
        col.addView(note(rh == null
                ? "No game is loaded. Settings that don't apply to the game you randomize are adjusted when randomizing."
                : "Loaded game: " + rh.getROMName() + " (Generation " + rh.generationOfPokemon() + "). "
                + "Settings that don't apply to it are adjusted when randomizing."));

        String section = null;
        for (SettingsSchema.Item item : schema.items) {
            if (!item.section.equals(section)) {
                section = item.section;
                col.addView(header(section));
            }
            switch (item.kind) {
                case BOOLEAN:
                    col.addView(booleanControl(item));
                    break;
                case INT:
                    col.addView(intControl(item));
                    break;
                case ENUM:
                    col.addView(enumControl(item));
                    break;
                case TYPE_INDEX:
                    col.addView(typeControl(item));
                    break;
                case BATTLE_STYLE:
                    col.addView(battleStyleControl(item));
                    break;
                case MISC_TWEAKS:
                    addMiscTweakControls(col, item, rh);
                    break;
                default:
                    break;
            }
        }
        if (!schema.notEditable.isEmpty()) {
            col.addView(header("Not editable here"));
            col.addView(note("These are kept as they are in a loaded settings file or settings string: "
                    + String.join(", ", schema.notEditable) + "."));
        }

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(dp(8), dp(4), dp(8), dp(4));
        Button discard = new Button(this);
        discard.setText("Discard changes");
        discard.setAllCaps(false);
        discard.setOnClickListener(v -> finish());
        Button done = new Button(this);
        done.setText("Done");
        done.setAllCaps(false);
        done.setOnClickListener(v -> applyAndFinish());
        bar.addView(discard, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(done, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bar);
        return root;
    }

    private TextView header(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(20), 0, dp(2));
        return t;
    }

    private TextView note(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setPadding(0, dp(8), 0, 0);
        return t;
    }

    private View booleanControl(SettingsSchema.Item item) {
        CheckBox cb = new CheckBox(this);
        cb.setText(item.label);
        cb.setChecked(Boolean.TRUE.equals(item.get(working)));
        cb.setOnCheckedChangeListener((b, checked) -> item.set(working, checked));
        return cb;
    }

    private View intControl(SettingsSchema.Item item) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        String range = item.min != null ? " (" + item.min + " to " + item.max + ")" : "";
        box.addView(label(item.label + range));
        EditText field = new EditText(this);
        field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        field.setSingleLine(true);
        field.setText(String.valueOf(item.get(working)));
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                try {
                    int v = Integer.parseInt(s.toString().trim());
                    if (item.min != null) v = Math.max(item.min, Math.min(item.max, v));
                    item.set(working, v);
                    field.setError(null);
                } catch (NumberFormatException e) {
                    field.setError("Enter a whole number");
                }
            }
        });
        box.addView(field);
        return box;
    }

    private Spinner spinner(List<String> names, int selected, IntConsumer onSelect) {
        Spinner sp = new Spinner(this);
        sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        sp.setSelection(Math.max(0, selected), false);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                onSelect.accept(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        return sp;
    }

    private interface IntConsumer {
        void accept(int value);
    }

    private View enumControl(SettingsSchema.Item item) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(label(item.label));
        Object[] constants = item.type.getEnumConstants();
        Object current = item.get(working);
        // some enum settings start out unset (null)
        boolean nullable = current == null;
        List<String> names = new ArrayList<>();
        if (nullable) names.add("(not set)");
        int selected = 0;
        for (int i = 0; i < constants.length; i++) {
            names.add(enumName(constants[i]));
            if (constants[i] == current) selected = names.size() - 1;
        }
        box.addView(spinner(names, selected, pos -> {
            int index = nullable ? pos - 1 : pos;
            item.set(working, index < 0 ? null : constants[index]);
        }));
        return box;
    }

    private static String enumName(Object constant) {
        String s = constant.toString();
        String name = ((Enum<?>) constant).name();
        // enums with their own display names (e.g. ExpCurve) override toString()
        return s.equals(name) ? SettingsSchema.humanize(name) : s;
    }

    private View typeControl(SettingsSchema.Item item) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(label(item.label));
        Type current = (Type) item.get(working);
        List<String> names = new ArrayList<>();
        names.add("(not set)");
        for (Type t : Type.values()) names.add(SettingsSchema.humanize(t.name()));
        int selected = current == null ? 0 : current.ordinal() + 1;
        // setStartersSingleType(int): 0 = not set, n = the type with ordinal n - 1
        box.addView(spinner(names, selected, pos -> item.set(working, pos)));
        return box;
    }

    private View battleStyleControl(SettingsSchema.Item item) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        BattleStyle current = (BattleStyle) item.get(working);
        BattleStyle.Modification[] mods = BattleStyle.Modification.values();
        BattleStyle.Style[] styles = BattleStyle.Style.values();
        final BattleStyle.Modification[] mod = {current != null ? current.getModification() : mods[0]};
        final BattleStyle.Style[] style = {current != null ? current.getStyle() : styles[0]};

        List<String> modNames = new ArrayList<>();
        for (BattleStyle.Modification m : mods) modNames.add(SettingsSchema.humanize(m.name()));
        List<String> styleNames = new ArrayList<>();
        for (BattleStyle.Style s : styles) styleNames.add(SettingsSchema.humanize(s.name()));

        box.addView(label("Battle style"));
        box.addView(spinner(modNames, mod[0] == null ? 0 : mod[0].ordinal(), pos -> {
            mod[0] = mods[pos];
            item.set(working, new BattleStyle(mod[0], style[0]));
        }));
        box.addView(label("Battle style used when it is set to a single style"));
        box.addView(spinner(styleNames, style[0] == null ? 0 : style[0].ordinal(), pos -> {
            style[0] = styles[pos];
            item.set(working, new BattleStyle(mod[0], style[0]));
        }));
        return box;
    }

    private void addMiscTweakControls(LinearLayout col, SettingsSchema.Item item, RomHandler rh) {
        int available = rh != null ? rh.miscTweaksAvailable() : -1;
        if (rh == null) {
            col.addView(note("Load a game to see only the tweaks it supports."));
        }
        for (MiscTweak tweak : MiscTweak.allTweaks) {
            if ((available & tweak.getValue()) == 0) continue;
            CheckBox cb = new CheckBox(this);
            cb.setText(AppState.stripHtml(MiscTweakStrings.getName(tweak, AppState.bundle())));
            int value = (Integer) item.get(working);
            cb.setChecked((value & tweak.getValue()) != 0);
            cb.setOnCheckedChangeListener((b, checked) -> {
                int v = (Integer) item.get(working);
                item.set(working, checked ? (v | tweak.getValue()) : (v & ~tweak.getValue()));
            });
            col.addView(cb);
            try {
                String tip = AppState.stripHtml(MiscTweakStrings.getToolTipText(tweak, AppState.bundle()));
                if (!tip.isEmpty()) {
                    TextView t = note(tip);
                    t.setPadding(dp(32), 0, 0, dp(6));
                    col.addView(t);
                }
            } catch (RuntimeException ignored) {
                // no description for this tweak
            }
        }
    }

    private void applyAndFinish() {
        if (applied) return;
        applied = true;
        AppState.settings = working;
        if (!AppState.settingsSource.endsWith("(edited)")) {
            AppState.settingsSource = AppState.settingsSource + " (edited)";
        }
        finish();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        applyAndFinish();
    }
}
