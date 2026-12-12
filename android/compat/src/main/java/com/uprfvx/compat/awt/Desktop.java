package com.uprfvx.compat.awt;

import java.net.URI;

/** Stand-in for {@code java.awt.Desktop}: not supported here. */
public class Desktop {
    public static boolean isDesktopSupported() {
        return false;
    }

    public static Desktop getDesktop() {
        throw new UnsupportedOperationException("Desktop is not supported");
    }

    public void browse(URI uri) throws java.io.IOException {
        throw new UnsupportedOperationException("Desktop is not supported");
    }

    public void open(java.io.File file) throws java.io.IOException {
        throw new UnsupportedOperationException("Desktop is not supported");
    }
}
