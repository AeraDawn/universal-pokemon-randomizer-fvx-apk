package com.uprfvx.compat.swing.event;

import java.util.EventListener;

/** Stand-in for {@code javax.swing.event.DocumentListener}. */
public interface DocumentListener extends EventListener {
    void insertUpdate(DocumentEvent e);

    void removeUpdate(DocumentEvent e);

    void changedUpdate(DocumentEvent e);
}
