package com.uprfvx.compat.swing.text;

/** Stand-in for {@code javax.swing.text.BadLocationException}. */
public class BadLocationException extends Exception {
    public BadLocationException(String s, int offs) {
        super(s);
    }
}
