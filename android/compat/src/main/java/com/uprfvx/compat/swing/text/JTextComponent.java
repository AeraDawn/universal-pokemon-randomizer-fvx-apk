package com.uprfvx.compat.swing.text;

import com.uprfvx.compat.swing.JComponent;
import com.uprfvx.compat.swing.event.DocumentEvent;
import com.uprfvx.compat.swing.event.DocumentListener;

import java.util.ArrayList;
import java.util.List;

/** Stand-in for {@code javax.swing.text.JTextComponent}: its text, with document listeners. */
public abstract class JTextComponent extends JComponent {

    private String text = "";
    private boolean editable = true;
    private final List<DocumentListener> listeners = new ArrayList<>();
    private final Document document = new Document() {
        @Override
        public void addDocumentListener(DocumentListener l) {
            if (l != null) listeners.add(l);
        }

        @Override
        public void removeDocumentListener(DocumentListener l) {
            listeners.remove(l);
        }

        @Override
        public int getLength() {
            return text.length();
        }

        @Override
        public String getText(int offset, int length) throws BadLocationException {
            if (offset < 0 || offset + length > text.length()) throw new BadLocationException("bad location", offset);
            return text.substring(offset, offset + length);
        }
    };

    public String getText() {
        return text;
    }

    public void setText(String t) {
        String old = text;
        text = t == null ? "" : t;
        if (!old.equals(text)) {
            DocumentEvent e = new DocumentEvent() {
                @Override
                public Document getDocument() {
                    return document;
                }

                @Override
                public int getLength() {
                    return text.length();
                }

                @Override
                public int getOffset() {
                    return 0;
                }
            };
            for (DocumentListener l : new ArrayList<>(listeners)) {
                if (!old.isEmpty()) l.removeUpdate(e);
                if (!text.isEmpty()) l.insertUpdate(e);
            }
        }
    }

    public Document getDocument() {
        return document;
    }

    public boolean isEditable() {
        return editable;
    }

    public void setEditable(boolean b) {
        this.editable = b;
    }

    public void selectAll() {
    }

    public void select(int start, int end) {
    }

    public void setCaretPosition(int position) {
    }

    public String getSelectedText() {
        return null;
    }
}
