package com.uprfvx.compat.awt;

/**
 * Stand-in for {@code java.awt.Transparency}.
 */
public interface Transparency {
    int OPAQUE = 1;
    int BITMASK = 2;
    int TRANSLUCENT = 3;

    int getTransparency();
}
