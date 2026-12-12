package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Color;
import com.uprfvx.compat.awt.Font;
import com.uprfvx.compat.swing.border.Border;
import com.uprfvx.compat.swing.border.EmptyBorder;
import com.uprfvx.compat.swing.border.TitledBorder;

/** Stand-in for {@code javax.swing.BorderFactory}. Only titles matter here. */
public class BorderFactory {
    public static TitledBorder createTitledBorder(String title) {
        return new TitledBorder(title);
    }

    public static TitledBorder createTitledBorder(Border border, String title) {
        return new TitledBorder(border, title);
    }

    public static TitledBorder createTitledBorder(Border border, String title, int justification, int position) {
        return new TitledBorder(border, title);
    }

    public static TitledBorder createTitledBorder(Border border, String title, int justification, int position,
                                                  Font font) {
        return new TitledBorder(border, title, justification, position, font, null);
    }

    public static TitledBorder createTitledBorder(Border border, String title, int justification, int position,
                                                  Font font, Color color) {
        return new TitledBorder(border, title, justification, position, font, color);
    }

    public static Border createEmptyBorder() {
        return new EmptyBorder(0, 0, 0, 0);
    }

    public static Border createEmptyBorder(int top, int left, int bottom, int right) {
        return new EmptyBorder(top, left, bottom, right);
    }

    public static Border createEtchedBorder() {
        return new EmptyBorder(0, 0, 0, 0);
    }

    public static Border createLineBorder(Color color) {
        return new EmptyBorder(0, 0, 0, 0);
    }

    public static Border createLineBorder(Color color, int thickness) {
        return new EmptyBorder(0, 0, 0, 0);
    }
}
