package com.uprfvx.compat.swing.event;

import com.uprfvx.compat.swing.text.Document;

/** Stand-in for {@code javax.swing.event.DocumentEvent}. */
public interface DocumentEvent {
    Document getDocument();

    int getLength();

    int getOffset();
}
