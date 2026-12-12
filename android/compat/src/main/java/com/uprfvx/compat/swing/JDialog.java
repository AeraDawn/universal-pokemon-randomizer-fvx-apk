package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Container;
import com.uprfvx.compat.awt.Dialog;
import com.uprfvx.compat.awt.Frame;
import com.uprfvx.compat.awt.Window;

/**
 * Stand-in for {@code javax.swing.JDialog}. Dialogs are never shown: setVisible(true) returns
 * right away, so a modal dialog behaves as if it was closed without confirming.
 */
public class JDialog extends Dialog implements WindowConstants {
    private Container contentPane = new JPanel();

    public JDialog() {
        super(null);
    }

    public JDialog(Frame owner) {
        super(owner);
    }

    public JDialog(Frame owner, boolean modal) {
        super(owner, "", modal);
    }

    public JDialog(Frame owner, String title) {
        super(owner, title, false);
    }

    public JDialog(Frame owner, String title, boolean modal) {
        super(owner, title, modal);
    }

    public JDialog(Dialog owner, boolean modal) {
        super(owner, "", modal);
    }

    public JDialog(Dialog owner, String title, boolean modal) {
        super(owner, title, modal);
    }

    public JDialog(Window owner) {
        super(owner);
    }

    public Container getContentPane() {
        return contentPane;
    }

    public void setContentPane(Container contentPane) {
        this.contentPane = contentPane;
    }

    public void setDefaultCloseOperation(int operation) {
    }

    public JRootPane getRootPane() {
        return new JRootPane();
    }
}
