package com.uprfvx.compat.swing.filechooser;

import java.io.File;

/** Stand-in for {@code javax.swing.filechooser.FileFilter}. */
public abstract class FileFilter {
    public abstract boolean accept(File f);

    public abstract String getDescription();
}
