package com.uprfvx.compat.flatlaf;

import com.uprfvx.compat.swing.LookAndFeel;

/** Stand-in for FlatLaf's light theme (themes don't apply on Android). */
public class FlatLightLaf extends LookAndFeel {
    public static boolean setup() {
        return true;
    }

    public static void installLafInfo() {
        com.uprfvx.compat.swing.UIManager.installLookAndFeel(new com.uprfvx.compat.swing.UIManager.LookAndFeelInfo(
                "FlatLightLaf", FlatLightLaf.class.getName()));
    }
}
