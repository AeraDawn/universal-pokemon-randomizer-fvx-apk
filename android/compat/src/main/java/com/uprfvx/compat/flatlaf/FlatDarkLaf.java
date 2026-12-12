package com.uprfvx.compat.flatlaf;

import com.uprfvx.compat.swing.LookAndFeel;

/** Stand-in for FlatLaf's dark theme (themes don't apply on Android). */
public class FlatDarkLaf extends LookAndFeel {
    public static boolean setup() {
        return true;
    }

    public static void installLafInfo() {
        com.uprfvx.compat.swing.UIManager.installLookAndFeel(new com.uprfvx.compat.swing.UIManager.LookAndFeelInfo(
                "FlatDarkLaf", FlatDarkLaf.class.getName()));
    }
}
