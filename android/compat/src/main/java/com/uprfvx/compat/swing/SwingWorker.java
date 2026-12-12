package com.uprfvx.compat.swing;

/** Stand-in for {@code javax.swing.SwingWorker}: runs in a new thread, then done() on the event queue. */
public abstract class SwingWorker<T, V> {
    private T result;
    private Exception error;
    private volatile boolean isDone;

    protected abstract T doInBackground() throws Exception;

    protected void done() {
    }

    public final void execute() {
        new Thread(() -> {
            try {
                result = doInBackground();
            } catch (Exception e) {
                error = e;
            }
            isDone = true;
            SwingUtilities.invokeLater(this::done);
        }).start();
    }

    public final T get() throws java.util.concurrent.ExecutionException {
        if (error != null) throw new java.util.concurrent.ExecutionException(error);
        return result;
    }

    public final boolean isDone() {
        return isDone;
    }
}
