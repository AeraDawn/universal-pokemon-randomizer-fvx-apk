package com.uprfvx.compat.awt;

import com.uprfvx.compat.awt.image.ImageObserver;

/**
 * Stand-in for {@code java.awt.Image}.
 */
public abstract class Image {

    public abstract int getWidth(ImageObserver observer);

    public abstract int getHeight(ImageObserver observer);

    public abstract Graphics getGraphics();

    public void flush() {
    }
}
