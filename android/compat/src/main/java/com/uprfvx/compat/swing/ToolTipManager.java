package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.ToolTipManager}. */
public class ToolTipManager {
    private static final ToolTipManager INSTANCE = new ToolTipManager();

    public static ToolTipManager sharedInstance() {
        return INSTANCE;
    }

    public void setInitialDelay(int ms) {
    }

    public void setDismissDelay(int ms) {
    }

    public void setReshowDelay(int ms) {
    }

    public void setEnabled(boolean b) {
    }
}
