package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Component;
import com.uprfvx.compat.awt.Window;

import java.util.concurrent.Executor;

/**
 * Stand-in for {@code javax.swing.SwingUtilities}. The "event dispatch thread" is whatever
 * executor the app installs (the Android app uses its main thread); by default tasks run at once.
 */
public class SwingUtilities {

    private static volatile Executor eventQueue = Runnable::run;
    private static volatile Thread eventThread;

    public static void setEventQueue(Executor executor, Thread thread) {
        eventQueue = executor;
        eventThread = thread;
    }

    public static void invokeLater(Runnable r) {
        eventQueue.execute(r);
    }

    public static void invokeAndWait(Runnable r) {
        if (isEventDispatchThread()) {
            r.run();
            return;
        }
        java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
        eventQueue.execute(() -> {
            try {
                r.run();
            } finally {
                done.countDown();
            }
        });
        try {
            done.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static boolean isEventDispatchThread() {
        return eventThread == null || Thread.currentThread() == eventThread;
    }

    public static Window getWindowAncestor(Component c) {
        Component p = c;
        while (p != null && !(p instanceof Window)) p = p.getParent();
        return (Window) p;
    }

    public static void updateComponentTreeUI(Component c) {
    }
}
