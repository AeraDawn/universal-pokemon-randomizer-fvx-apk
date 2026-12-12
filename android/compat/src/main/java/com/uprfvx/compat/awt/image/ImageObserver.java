package com.uprfvx.compat.awt.image;

/**
 * Stand-in for {@code java.awt.image.ImageObserver}. Images here are always fully loaded,
 * so observers are never called.
 */
public interface ImageObserver {
    boolean imageUpdate(com.uprfvx.compat.awt.Image img, int infoflags, int x, int y, int width, int height);
}
