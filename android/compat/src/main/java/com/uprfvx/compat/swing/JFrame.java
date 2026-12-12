package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Container;
import com.uprfvx.compat.awt.Frame;

/** Stand-in for {@code javax.swing.JFrame}. Never shown. */
public class JFrame extends Frame implements WindowConstants {
    private Container contentPane = new JPanel();

    public JFrame() {
    }

    public JFrame(String title) {
        super(title);
    }

    public Container getContentPane() {
        return contentPane;
    }

    public void setContentPane(Container contentPane) {
        this.contentPane = contentPane;
    }

    public void setDefaultCloseOperation(int operation) {
    }

    public void setJMenuBar(JComponent menuBar) {
    }

    public JRootPane getRootPane() {
        return new JRootPane();
    }
}
