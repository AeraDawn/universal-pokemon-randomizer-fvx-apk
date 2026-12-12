package com.uprfvx.compat.awt;

/** Stand-in for {@code java.awt.Frame}. */
public class Frame extends Window {
    private String title = "";

    public Frame() {
        super(null);
    }

    public Frame(String title) {
        super(null);
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setResizable(boolean resizable) {
    }

    public void setUndecorated(boolean undecorated) {
    }

    public void setExtendedState(int state) {
    }
}
