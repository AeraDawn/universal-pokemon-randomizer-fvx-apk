package com.uprfvx.compat.swing;

import com.uprfvx.compat.awt.Component;
import com.uprfvx.compat.swing.filechooser.FileFilter;

import java.io.File;

/**
 * Stand-in for {@code javax.swing.JFileChooser}. There is no file dialog here (the Android app
 * uses the system's file picker itself), so showing one always reports "cancelled".
 */
public class JFileChooser extends JComponent {
    public static final int OPEN_DIALOG = 0;
    public static final int SAVE_DIALOG = 1;
    public static final int CANCEL_OPTION = 1;
    public static final int APPROVE_OPTION = 0;
    public static final int ERROR_OPTION = -1;
    public static final int FILES_ONLY = 0;
    public static final int DIRECTORIES_ONLY = 1;
    public static final int FILES_AND_DIRECTORIES = 2;

    private File currentDirectory;
    private File selectedFile;
    private FileFilter fileFilter;
    private int dialogType = OPEN_DIALOG;

    public JFileChooser() {
    }

    public JFileChooser(File currentDirectory) {
        this.currentDirectory = currentDirectory;
    }

    public JFileChooser(String currentDirectoryPath) {
        this.currentDirectory = currentDirectoryPath == null ? null : new File(currentDirectoryPath);
    }

    public File getCurrentDirectory() {
        return currentDirectory;
    }

    public void setCurrentDirectory(File dir) {
        this.currentDirectory = dir;
    }

    public File getSelectedFile() {
        return selectedFile;
    }

    public void setSelectedFile(File f) {
        this.selectedFile = f;
    }

    public FileFilter getFileFilter() {
        return fileFilter;
    }

    public void setFileFilter(FileFilter filter) {
        this.fileFilter = filter;
    }

    public void addChoosableFileFilter(FileFilter filter) {
    }

    public void setAcceptAllFileFilterUsed(boolean b) {
    }

    public void setFileSelectionMode(int mode) {
    }

    public void setMultiSelectionEnabled(boolean b) {
    }

    public int getDialogType() {
        return dialogType;
    }

    public void setDialogType(int type) {
        this.dialogType = type;
    }

    public void setDialogTitle(String title) {
    }

    public int showOpenDialog(Component parent) {
        return CANCEL_OPTION;
    }

    public int showSaveDialog(Component parent) {
        return CANCEL_OPTION;
    }

    public int showDialog(Component parent, String approveButtonText) {
        return CANCEL_OPTION;
    }
}
