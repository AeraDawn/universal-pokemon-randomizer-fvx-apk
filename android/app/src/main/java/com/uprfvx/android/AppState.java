package com.uprfvx.android;

import com.uprfvx.random.Settings;
import com.uprfvx.romio.gamedata.ExpCurve;
import com.uprfvx.romio.romhandlers.RomHandler;
import com.uprfvx.romio.romio.RomOpener;

import java.io.File;
import java.io.IOException;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * What the desktop GUI keeps in RandomizerGUI's fields: the loaded ROM, the current settings, etc.
 * Kept here (process-wide) so it survives the Activity being recreated.
 */
final class AppState {

    private AppState() {
    }

    /** Randomizer work runs here, one task at a time, like the desktop GUI's worker threads. */
    static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        // the randomizer can recurse deeply; give it a desktop-sized stack
        Thread t = new Thread(null, r, "randomizer", 64L * 1024 * 1024);
        t.setDaemon(true);
        return t;
    });

    static final RomOpener ROM_OPENER = new RomOpener();

    static {
        // On the desktop, 3DS games need the launcher's bigger heap. Android apps get what the device
        // allows (largeHeap is requested in the manifest); running out of memory is reported instead.
        ROM_OPENER.setExtraMemoryAvailable(true);
    }

    private static ResourceBundle bundle;

    /** The desktop GUI's strings (com/uprfvx/random/gui/Bundle.properties), also used by the core. */
    static synchronized ResourceBundle bundle() {
        if (bundle == null) {
            bundle = ResourceBundle.getBundle("com/uprfvx/random/gui/Bundle");
        }
        return bundle;
    }

    /** A string from the desktop GUI's bundle, without the HTML that Swing understands. */
    static String text(String key, Object... args) {
        String s;
        try {
            s = bundle().getString(key);
        } catch (RuntimeException e) {
            s = key;
        }
        if (args.length > 0) {
            try {
                s = String.format(s, args);
            } catch (RuntimeException ignored) {
                // keep the unformatted text
            }
        }
        return stripHtml(s);
    }

    static String stripHtml(String s) {
        return s.replaceAll("(?i)<br\\s*/?>", "\n").replaceAll("<[^>]+>", "").replace("&nbsp;", " ")
                .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&").trim();
    }

    /** The core's temporary folder (RootPath.path), set by UprApp. */
    static File romioTempDir;

    /** Empties the core's temporary folder; only call it when no RomHandler is loaded. */
    static void clearRomioTempDir() {
        if (romioTempDir == null) return;
        Files.deleteRecursively(romioTempDir);
        //noinspection ResultOfMethodCallIgnored
        romioTempDir.mkdirs();
    }

    static volatile boolean busy;

    static RomHandler romHandler;
    /** The app's copy of the opened ROM file. */
    static File romFile;
    /** The name of the ROM file as the user picked it. */
    static String romDisplayName;

    static Settings settings = defaultSettings();
    static String settingsSource = "default settings";

    static byte[] lastLog;
    static String lastOutputName;

    /** Closes what the RomHandler holds open, as RandomizerGUI.unloadRomHandler() does. */
    static void unloadRomHandler() {
        RomHandler rh = romHandler;
        romHandler = null;
        if (rh != null && rh.getResourceLifetime() == RomHandler.ResourceLifetime.SAME_AS_ROMHANDLER) {
            try {
                rh.closeResources();
            } catch (IOException ignored) {
                // nothing left to do with it
            }
        }
    }

    /**
     * The Settings class's own defaults. Two fields have no default there because the desktop GUI
     * always fills them in from its controls (the ROM name, and the EXP curve from a dropdown that
     * starts at Medium Fast); without them the settings can't be turned into a settings string.
     */
    static Settings defaultSettings() {
        Settings s = new Settings();
        s.setRomName("");
        s.setSelectedEXPCurve(ExpCurve.MEDIUM_FAST);
        return s;
    }

    /** A copy of the current settings, made through the settings string like the desktop's presets. */
    static Settings copyOfSettings() {
        return Settings.fromString(settings.toString());
    }
}
