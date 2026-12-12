package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Image;
import com.uprfvx.compat.awt.image.BufferedImage;

/** Stand-in for {@code javax.swing.ImageIcon}. */
public class ImageIcon implements Icon {
    private Image image;

    public ImageIcon() {
    }

    public ImageIcon(Image image) {
        this.image = image;
    }

    public ImageIcon(java.net.URL url) {
    }

    public ImageIcon(String filename) {
    }

    public Image getImage() {
        return image;
    }

    public void setImage(Image image) {
        this.image = image;
    }

    @Override
    public int getIconWidth() {
        return image instanceof BufferedImage ? ((BufferedImage) image).getWidth() : -1;
    }

    @Override
    public int getIconHeight() {
        return image instanceof BufferedImage ? ((BufferedImage) image).getHeight() : -1;
    }
}
