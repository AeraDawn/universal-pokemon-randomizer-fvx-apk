package com.uprfvx.android;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * The settings, as a list of the desktop window's sections (General Options and its tabs). Only the
 * sections with something to set for the loaded game are listed; each opens {@link SectionActivity}.
 */
public class SettingsActivity extends Activity {

    private LinearLayout list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(16), dp(8), dp(16), dp(24));
        scroll.addView(list);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!GuiHost.hasRom()) {
            finish();
            return;
        }
        // which sections apply can change with the options chosen, so the list is made each time
        list.removeAllViews();
        TextView intro = new TextView(this);
        intro.setText("Settings for " + AppState.romHandler.getROMName()
                + ". Only the sections that apply to this game are shown.");
        intro.setPadding(0, dp(4), 0, dp(12));
        list.addView(intro);
        List<GuiHost.Section> sections = GuiHost.sections();
        for (int i = 0; i < sections.size(); i++) {
            GuiHost.Section section = sections.get(i);
            if (!SwingViews.hasVisibleControls(section.content)) continue;
            Button b = new Button(this);
            b.setText(section.title);
            b.setAllCaps(false);
            b.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            b.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            int index = i;
            b.setOnClickListener(v -> startActivity(new Intent(this, SectionActivity.class)
                    .putExtra(SectionActivity.EXTRA_SECTION, index)));
            list.addView(b);
        }
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }
}
