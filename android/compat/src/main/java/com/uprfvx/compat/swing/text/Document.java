package com.uprfvx.compat.swing.text;

import com.uprfvx.compat.swing.event.DocumentListener;

/** Stand-in for {@code javax.swing.text.Document}. */
public interface Document {
    void addDocumentListener(DocumentListener l);

    void removeDocumentListener(DocumentListener l);

    int getLength();

    String getText(int offset, int length) throws BadLocationException;
}
