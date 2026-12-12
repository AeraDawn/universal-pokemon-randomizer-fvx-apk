package com.uprfvx.compat.awt;

import com.uprfvx.compat.awt.image.ImageObserver;

/**
 * Stand-in for {@code java.awt.Graphics}. Only drawing images and filling rectangles is supported,
 * which is all the randomizer core does.
 */
public abstract class Graphics {

    public abstract Color getColor();

    public abstract void setColor(Color c);

    public abstract void fillRect(int x, int y, int width, int height);

    public abstract boolean drawImage(Image img, int x, int y, ImageObserver observer);

    public abstract boolean drawImage(Image img, int x, int y, int width, int height, ImageObserver observer);

    public abstract boolean drawImage(Image img, int dx1, int dy1, int dx2, int dy2,
                                      int sx1, int sy1, int sx2, int sy2, ImageObserver observer);

    public abstract void dispose();
}
