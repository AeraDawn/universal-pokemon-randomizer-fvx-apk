package com.uprfvx.compat.awt;

/** Stand-in for {@code java.awt.Toolkit}. */
public class Toolkit {
    private static final Toolkit DEFAULT = new Toolkit();

    public static Toolkit getDefaultToolkit() {
        return DEFAULT;
    }

    public Dimension getScreenSize() {
        return new Dimension(1920, 1080);
    }

    public void beep() {
    }

    public Image getImage(java.net.URL url) {
        return null;
    }

    public Image createImage(byte[] data) {
        try {
            return com.uprfvx.compat.imageio.ImageIO.read(new java.io.ByteArrayInputStream(data));
        } catch (java.io.IOException e) {
            return null;
        }
    }
}
