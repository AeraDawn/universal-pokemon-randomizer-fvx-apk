package com.uprfvx.compat.awt.event;

import java.util.EventListener;

/** Stand-in for {@code java.awt.event.ItemListener}. */
public interface ItemListener extends EventListener {
    void itemStateChanged(ItemEvent e);
}
