package com.uprfvx.compat.awt.event;

import java.util.EventListener;

/** Stand-in for {@code java.awt.event.ActionListener}. */
public interface ActionListener extends EventListener {
    void actionPerformed(ActionEvent e);
}
