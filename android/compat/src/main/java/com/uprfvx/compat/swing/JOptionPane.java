package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Component;

/**
 * Stand-in for {@code javax.swing.JOptionPane}. Messages go to a {@link Handler} the app installs
 * (the Android app shows them as dialogs). Questions can't wait for an answer here, so they get
 * the handler's answer, which by default is "closed without choosing".
 */
public class JOptionPane extends JComponent {
    public static final int DEFAULT_OPTION = -1;
    public static final int YES_NO_OPTION = 0;
    public static final int YES_NO_CANCEL_OPTION = 1;
    public static final int OK_CANCEL_OPTION = 2;
    public static final int YES_OPTION = 0;
    public static final int NO_OPTION = 1;
    public static final int CANCEL_OPTION = 2;
    public static final int OK_OPTION = 0;
    public static final int CLOSED_OPTION = -1;
    public static final int ERROR_MESSAGE = 0;
    public static final int INFORMATION_MESSAGE = 1;
    public static final int WARNING_MESSAGE = 2;
    public static final int QUESTION_MESSAGE = 3;
    public static final int PLAIN_MESSAGE = -1;

    /** Shows messages and answers questions for the code that uses JOptionPane. */
    public interface Handler {
        void showMessage(String title, Object message, int messageType);

        /** Returns one of the *_OPTION values, or an index into options for option dialogs. */
        int ask(String title, Object message, int optionType, Object[] options, Object initialValue);
    }

    private static volatile Handler handler = new Handler() {
        @Override
        public void showMessage(String title, Object message, int messageType) {
            System.err.println("[message] " + (title != null ? title + ": " : "") + message);
        }

        @Override
        public int ask(String title, Object message, int optionType, Object[] options, Object initialValue) {
            System.err.println("[question, not answered] " + message);
            return CLOSED_OPTION;
        }
    };

    public static void setHandler(Handler h) {
        handler = h;
    }

    public static void showMessageDialog(Component parent, Object message) {
        handler.showMessage(null, message, INFORMATION_MESSAGE);
    }

    public static void showMessageDialog(Component parent, Object message, String title, int messageType) {
        handler.showMessage(title, message, messageType);
    }

    public static void showMessageDialog(Component parent, Object message, String title, int messageType, Icon icon) {
        handler.showMessage(title, message, messageType);
    }

    public static int showConfirmDialog(Component parent, Object message) {
        return handler.ask(null, message, YES_NO_CANCEL_OPTION, null, null);
    }

    public static int showConfirmDialog(Component parent, Object message, String title, int optionType) {
        return handler.ask(title, message, optionType, null, null);
    }

    public static int showConfirmDialog(Component parent, Object message, String title, int optionType,
                                        int messageType) {
        return handler.ask(title, message, optionType, null, null);
    }

    public static int showOptionDialog(Component parent, Object message, String title, int optionType,
                                       int messageType, Icon icon, Object[] options, Object initialValue) {
        return handler.ask(title, message, optionType, options, initialValue);
    }

    public static String showInputDialog(Component parent, Object message) {
        handler.ask(null, message, OK_CANCEL_OPTION, null, null);
        return null;
    }

    public static String showInputDialog(Component parent, Object message, Object initialValue) {
        return showInputDialog(parent, message);
    }
}
