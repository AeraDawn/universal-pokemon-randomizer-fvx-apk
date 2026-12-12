package com.uprfvx.compat.swing.border;

import com.uprfvx.compat.awt.Color;
import com.uprfvx.compat.awt.Font;

/** Stand-in for {@code javax.swing.border.TitledBorder}: a section title around a panel. */
public class TitledBorder implements Border {
    public static final int DEFAULT_JUSTIFICATION = 0;
    public static final int DEFAULT_POSITION = 0;

    private String title;
    private Font titleFont;
    private Color titleColor;

    public TitledBorder(String title) {
        this.title = title;
    }

    public TitledBorder(Border border, String title) {
        this.title = title;
    }

    public TitledBorder(Border border, String title, int justification, int position, Font font, Color color) {
        this.title = title;
        this.titleFont = font;
        this.titleColor = color;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    /** As in Swing, a border without its own font uses the default one. */
    public Font getTitleFont() {
        return titleFont != null ? titleFont : new Font(Font.DIALOG, Font.PLAIN, 12);
    }

    public void setTitleFont(Font font) {
        this.titleFont = font;
    }

    public Color getTitleColor() {
        return titleColor;
    }

    public void setTitleColor(Color color) {
        this.titleColor = color;
    }
}
