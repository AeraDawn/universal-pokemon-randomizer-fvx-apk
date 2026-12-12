package com.uprfvx.compat.awt;

/**
 * Stand-in for {@code java.awt.Dialog}. Setting a modal dialog visible does not wait for it
 * to be closed, since there is no window to show.
 */
public class Dialog extends Window {
    private String title = "";
    private boolean modal;

    public Dialog(Window owner) {
        super(owner);
    }

    public Dialog(Window owner, String title, boolean modal) {
        super(owner);
        this.title = title;
        this.modal = modal;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public boolean isModal() {
        return modal;
    }

    public void setModal(boolean modal) {
        this.modal = modal;
    }

    public void setResizable(boolean resizable) {
    }

    public void setUndecorated(boolean undecorated) {
    }
}
