package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.KeyStroke}. */
public class KeyStroke {
    public static KeyStroke getKeyStroke(int keyCode, int modifiers) {
        return new KeyStroke();
    }
}
