package com.uprfvx.compat.awt;

import com.uprfvx.compat.swing.SwingUtilities;

/** Stand-in for {@code java.awt.EventQueue}. */
public class EventQueue {
    public static void invokeLater(Runnable r) {
        SwingUtilities.invokeLater(r);
    }

    public static boolean isDispatchThread() {
        return SwingUtilities.isEventDispatchThread();
    }
}
