package com.uprfvx.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.uprfvx.compat.awt.Component;
import com.uprfvx.compat.awt.Container;
import com.uprfvx.compat.swing.AbstractButton;
import com.uprfvx.compat.swing.JComponent;
import com.uprfvx.compat.swing.border.TitledBorder;
import com.uprfvx.random.gui.GenerationLimitDialog;

import java.util.List;

/**
 * One section of the settings (a tab of the desktop window, or its General Options), drawn from
 * the window's own controls by {@link SwingViews}. Changes go straight into the window's controls,
 * so there is nothing to save when leaving.
 */
public class SectionActivity extends Activity {

    static final String EXTRA_SECTION = "section";

    private LinearLayout content;
    private Component section;
    private SwingViews views;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!GuiHost.hasRom()) {
            finish();
            return;
        }
        List<GuiHost.Section> sections = GuiHost.sections();
        int index = getIntent().getIntExtra(EXTRA_SECTION, 0);
        if (index < 0 || index >= sections.size()) {
            finish();
            return;
        }
        setTitle(sections.get(index).title);
        section = sections.get(index).content;

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(4), dp(16), dp(32));
        scroll.addView(content);
        setContentView(scroll);

        views = new SwingViews(this, new SwingViews.Callbacks() {
            @Override
            public void changed() {
                redraw();
            }

            @Override
            public boolean buttonClicked(AbstractButton button) {
                if (GuiHost.isLimitPokemonButton(button)) {
                    showLimitPokemonDialog();
                    return true;
                }
                return false;
            }
        });
        redraw();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!GuiHost.hasRom()) finish();
    }

    private void redraw() {
        content.removeAllViews();
        TextView hint = new TextView(this);
        hint.setText("Long-press an option to see what it does.");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        hint.setPadding(0, dp(4), 0, dp(4));
        content.addView(hint);
        // a section that is a titled panel itself (General Options): its title is the screen's title
        if (section instanceof JComponent && ((JComponent) section).getBorder() instanceof TitledBorder) {
            for (Component c : ((Container) section).getComponents()) views.render(c, content, 0);
        } else {
            views.render(section, content, 0);
        }
    }

    /** The desktop's "Limit Pokemon" dialog. */
    private void showLimitPokemonDialog() {
        new LimitPokemonDialog(GuiHost.openLimitDialog()).show();
    }

    /**
     * Shows the desktop's generation limit dialog, drawn from its own controls. Its OK and Cancel
     * buttons close it, as on the desktop; then the "Limit Pokemon" button's listener is finished.
     */
    private final class LimitPokemonDialog implements SwingViews.Callbacks {
        private final GenerationLimitDialog dialog;
        private final LinearLayout box;
        private final AlertDialog shown;
        private final SwingViews dialogViews;

        LimitPokemonDialog(GenerationLimitDialog dialog) {
            this.dialog = dialog;
            ScrollView scroll = new ScrollView(SectionActivity.this);
            box = new LinearLayout(SectionActivity.this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(20), dp(8), dp(20), dp(8));
            scroll.addView(box);
            shown = new AlertDialog.Builder(SectionActivity.this)
                    .setTitle(GuiHost.limitPokemonTitle())
                    .setView(scroll)
                    .setOnCancelListener(d -> redraw())
                    .create();
            dialogViews = new SwingViews(SectionActivity.this, this);
        }

        void show() {
            draw();
            shown.show();
        }

        private void draw() {
            box.removeAllViews();
            for (Component c : dialog.getComponents()) dialogViews.render(c, box, 0);
        }

        @Override
        public void changed() {
            if (dialog.isVisible()) {
                draw();
                return;
            }
            shown.dismiss();
            GuiHost.limitDialogClosed(dialog);
            redraw();
        }

        @Override
        public boolean buttonClicked(AbstractButton button) {
            return false;
        }
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }
}
