package com.uprfvx.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.res.AssetManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import com.uprfvx.compat.swing.JOptionPane;
import com.uprfvx.compat.swing.SwingUtilities;
import com.uprfvx.romio.RootPath;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Prepares the environment the desktop randomizer code expects before any of it runs:
 * its "data" folder (custom names and Custom Player Graphics are read from disk) is unpacked
 * from the APK into app storage, and the core is told where it is through the
 * "uprfvx.dataDirectory" system property (see {@code SysConstants.dataDirectory}).
 */
public class UprApp extends Application {

    private static final String TAG = "UprApp";
    private static final String DATA_DIR = "data";

    @Override
    public void onCreate() {
        super.onCreate();
        File dataDir = new File(getFilesDir(), DATA_DIR);
        System.setProperty("uprfvx.dataDirectory", dataDir.getAbsolutePath());
        // Where the core keeps the files it unpacks from DS/3DS games while working on them.
        // By default that is the working directory, which isn't writable on Android; the core would
        // then keep everything in memory instead of working like it does on the desktop.
        AppState.romioTempDir = new File(getCacheDir(), "romio-tmp");
        AppState.clearRomioTempDir();
        RootPath.path = AppState.romioTempDir.getAbsolutePath() + File.separator;
        // The desktop GUI's logic (see GuiHost) runs on the main thread, as Swing's event thread,
        // and shows its messages through the app.
        Handler main = new Handler(Looper.getMainLooper());
        SwingUtilities.setEventQueue(main::post, Looper.getMainLooper().getThread());
        JOptionPane.setHandler(new DialogHandler());
        registerActivityLifecycleCallbacks(new CurrentActivityTracker());
        try {
            unpackData(dataDir);
        } catch (IOException e) {
            Log.e(TAG, "Could not unpack the randomizer data folder", e);
        }
    }

    /**
     * Copies assets/data to the data folder. The Custom Player Graphics are refreshed when the app
     * version changes; the custom names files are only written if missing, so edits are kept.
     */
    private static Activity currentActivity;

    /** Keeps track of the activity in front, to show the GUI's messages on. */
    private static final class CurrentActivityTracker implements ActivityLifecycleCallbacks {
        @Override
        public void onActivityResumed(Activity activity) {
            currentActivity = activity;
        }

        @Override
        public void onActivityPaused(Activity activity) {
            if (currentActivity == activity) currentActivity = null;
        }

        @Override
        public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
        }

        @Override
        public void onActivityStarted(Activity activity) {
        }

        @Override
        public void onActivityStopped(Activity activity) {
        }

        @Override
        public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
        }

        @Override
        public void onActivityDestroyed(Activity activity) {
        }
    }

    /**
     * Shows the GUI's JOptionPane messages as Android dialogs. Questions can't wait for an answer
     * here (the code asking runs on the main thread), so they are shown and answered "closed", which
     * the GUI treats as not choosing anything.
     */
    private final class DialogHandler implements JOptionPane.Handler {
        @Override
        public void showMessage(String title, Object message, int messageType) {
            show(title, message);
        }

        @Override
        public int ask(String title, Object message, int optionType, Object[] options, Object initialValue) {
            show(title, message);
            return JOptionPane.CLOSED_OPTION;
        }

        private void show(String title, Object message) {
            String text = AppState.stripHtml(String.valueOf(message));
            Runnable r = () -> {
                Activity a = currentActivity;
                if (a != null && !a.isFinishing()) {
                    new AlertDialog.Builder(a).setTitle(title).setMessage(text)
                            .setPositiveButton(android.R.string.ok, null).show();
                } else {
                    Toast.makeText(UprApp.this, text, Toast.LENGTH_LONG).show();
                }
            };
            if (Looper.myLooper() == Looper.getMainLooper()) r.run();
            else new Handler(Looper.getMainLooper()).post(r);
        }
    }

    @SuppressWarnings("deprecation")
    private void unpackData(File dataDir) throws IOException {
        long versionCode;
        try {
            // getLongVersionCode() needs Android 9; the int version is enough here
            versionCode = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Exception e) {
            versionCode = -1;
        }
        File marker = new File(dataDir, ".unpacked-version");
        String wanted = Long.toString(versionCode);
        boolean upToDate = marker.isFile() && wanted.equals(Files.readText(marker).trim());

        AssetManager assets = getAssets();
        copyAssetDir(assets, DATA_DIR + "/trainer_and_mon_names", new File(dataDir, "trainer_and_mon_names"), false);
        if (!upToDate) {
            File cpg = new File(dataDir, "custom_player_graphics");
            Files.deleteRecursively(cpg);
            copyAssetDir(assets, DATA_DIR + "/custom_player_graphics", cpg, true);
            Files.writeText(marker, wanted);
        }
    }

    private static void copyAssetDir(AssetManager assets, String assetPath, File target, boolean overwrite)
            throws IOException {
        String[] children = assets.list(assetPath);
        if (children == null || children.length == 0) {
            // a file (asset folders always have children)
            if (!overwrite && target.exists()) {
                return;
            }
            File parent = target.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                throw new IOException("Could not create " + parent);
            }
            try (InputStream in = assets.open(assetPath); OutputStream out = new FileOutputStream(target)) {
                Files.copy(in, out);
            }
            return;
        }
        if (!target.isDirectory() && !target.mkdirs()) {
            throw new IOException("Could not create " + target);
        }
        for (String child : children) {
            copyAssetDir(assets, assetPath + "/" + child, new File(target, child), overwrite);
        }
    }
}
