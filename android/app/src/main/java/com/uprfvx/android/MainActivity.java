package com.uprfvx.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.text.InputType;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.uprfvx.random.GameRandomizer;
import com.uprfvx.random.Settings;
import com.uprfvx.random.Version;
import com.uprfvx.random.exceptions.RandomizationException;
import com.uprfvx.random.random.SeedPicker;
import com.uprfvx.romio.graphics.packs.CustomPlayerGraphics;
import com.uprfvx.romio.romhandlers.RomHandler;
import com.uprfvx.romio.romio.RomOpener;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * The Android front end. It does what RandomizerGUI does around the randomizer core:
 * open a ROM with {@link RomOpener}, hold {@link Settings}, and run {@link GameRandomizer}.
 * Files go through the Storage Access Framework and are copied to and from app storage,
 * since the core works on plain file paths.
 */
public class MainActivity extends Activity {

    private static final int REQ_OPEN_ROM = 1;
    private static final int REQ_OPEN_SETTINGS = 2;
    private static final int REQ_SAVE_SETTINGS = 3;
    private static final int REQ_SAVE_ROM = 4;
    private static final int REQ_SAVE_LOG = 5;
    private static final int REQ_EDIT_SETTINGS = 6;

    private final Handler main = new Handler(Looper.getMainLooper());

    /** The settings string when the settings screen was opened, to tell whether they were changed. */
    private String settingsBeforeEditing;

    private TextView romInfo;
    private TextView settingsInfo;
    private EditText seedField;
    private ProgressBar progress;
    private Button longRunDetails;

    /** Shows how long randomizing has taken; after a while, offers to copy where it is. */
    private final Runnable randomizingTicker = new Runnable() {
        @Override
        public void run() {
            long since = AppState.randomizingSince;
            if (since == 0 || !AppState.busy) {
                longRunDetails.setVisibility(View.GONE);
                return;
            }
            long seconds = (android.os.SystemClock.elapsedRealtime() - since) / 1000;
            status.setText(AppState.text("GUI.savingText") + " (" + seconds + " s)");
            if (seconds >= LONG_RUN_SECONDS) longRunDetails.setVisibility(View.VISIBLE);
            main.postDelayed(this, 1000);
        }
    };

    /** Randomizing usually takes seconds (3DS games: up to a few minutes). */
    private static final int LONG_RUN_SECONDS = 30;
    private TextView status;
    private final List<View> romButtons = new ArrayList<>();
    private final List<View> allButtons = new ArrayList<>();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildLayout());
        refresh();
    }

    // ---------------------------------------------------------------- layout

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private View buildLayout() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(12), dp(16), dp(24));
        scroll.addView(col);

        TextView title = new TextView(this);
        title.setText("Universal Pokémon Randomizer FVX " + Version.LATEST.name);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(title);
        col.addView(note("Android version. Supports Generations 1 to 6 (Generation 7 is not included)."));

        col.addView(header("Game"));
        romInfo = new TextView(this);
        col.addView(romInfo);
        col.addView(button("Open ROM", v -> pickRom(), false));

        col.addView(header("Settings"));
        settingsInfo = new TextView(this);
        col.addView(settingsInfo);
        Button settingsButton = button("Settings", v -> {
            try {
                settingsBeforeEditing = GuiHost.currentSettings().toString();
            } catch (RuntimeException e) {
                settingsBeforeEditing = null;
            }
            startActivityForResult(new Intent(this, SettingsActivity.class), REQ_EDIT_SETTINGS);
        }, true);
        settingsButton.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(settingsButton);
        col.addView(button("Load settings file (.rnqs)", v -> pickSettingsFile(), true));
        col.addView(button("Load settings string", v -> askSettingsString(), true));
        col.addView(button("Save settings file", v -> saveSettingsFile(), true));
        col.addView(button("Copy settings string", v -> copySettingsString(), true));
        col.addView(button("Reset to default settings", v -> {
            GuiHost.resetSettings();
            AppState.settingsSource = "default settings";
            refresh();
        }, true));

        col.addView(header("Randomization"));
        col.addView(label("Seed (leave empty for a random one)"));
        seedField = new EditText(this);
        seedField.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        seedField.setSingleLine(true);
        col.addView(seedField);

        Button randomize = button("Randomize and save", v -> pickOutputFile(), true);
        randomize.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(randomize);
        col.addView(button("Save log of last randomization", v -> pickLogFile(), false));

        longRunDetails = button("Taking long? Copy details for a bug report", v -> copyLongRunDetails(), false);
        longRunDetails.setVisibility(View.GONE);
        allButtons.remove(longRunDetails); // usable while busy
        progress = new ProgressBar(this);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        col.addView(progress);
        status = new TextView(this);
        status.setPadding(0, dp(4), 0, 0);
        col.addView(status);
        col.addView(longRunDetails);
        main.post(randomizingTicker); // e.g. after the screen was rotated while randomizing
        return scroll;
    }

    private TextView header(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(20), 0, dp(4));
        return t;
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setPadding(0, dp(8), 0, 0);
        return t;
    }

    private TextView note(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setPadding(0, dp(4), 0, 0);
        return t;
    }

    private Button button(String text, View.OnClickListener l, boolean needsRom) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        b.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        allButtons.add(b);
        if (needsRom) romButtons.add(b);
        return b;
    }

    // ---------------------------------------------------------------- state

    private void refresh() {
        RomHandler rh = AppState.romHandler;
        if (rh == null) {
            romInfo.setText("No ROM loaded.");
        } else {
            romInfo.setText(AppState.romDisplayName + "\n" + rh.getROMName() + " (" + rh.getROMCode() + ")"
                    + "\nGeneration " + rh.generationOfPokemon()
                    + "\n" + AppState.text("GUI.romSupportPrefix") + " " + rh.getSupportLevel());
        }
        settingsInfo.setText(rh == null
                ? "Open a ROM to choose settings for it (the options depend on the game)."
                : "Using " + AppState.settingsSource + ". Custom Player Graphics are in the Graphics section.");

        boolean busy = AppState.busy;
        for (View b : allButtons) b.setEnabled(!busy);
        for (View b : romButtons) b.setEnabled(!busy && rh != null);
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
    }

    private void setBusy(boolean busy, String message) {
        AppState.busy = busy;
        status.setText(message == null ? "" : message);
        refresh();
    }

    private void showMessage(String title, String message) {
        if (isFinishing()) return;
        new AlertDialog.Builder(this).setTitle(title).setMessage(message)
                .setPositiveButton(android.R.string.ok, null).show();
    }

    private void showError(String title, String message, Throwable t) {
        StringWriter sw = new StringWriter();
        if (t != null) t.printStackTrace(new PrintWriter(sw));
        String details = message + (t != null ? "\n\n" + sw : "");
        if (isFinishing()) return;
        new AlertDialog.Builder(this).setTitle(title).setMessage(details)
                .setPositiveButton(android.R.string.ok, null)
                .setNeutralButton("Copy details", (d, w) -> copyToClipboard("UPR error", details))
                .show();
    }

    /** Copies where the randomizer is right now, with the game, settings and seed, for a bug report. */
    private void copyLongRunDetails() {
        long since = AppState.randomizingSince;
        StringBuilder sb = new StringBuilder("UPR FVX Android: randomizing is taking long");
        if (since != 0) {
            sb.append(" (").append((android.os.SystemClock.elapsedRealtime() - since) / 1000).append(" s)");
        }
        sb.append("\n").append(AppState.randomizingWhat).append("\n\nWhere the randomizer is:\n");
        Thread t = AppState.workerThread;
        if (t != null) {
            for (StackTraceElement e : t.getStackTrace()) sb.append("    at ").append(e).append('\n');
        }
        copyToClipboard("UPR details", sb.toString());
        Toast.makeText(this, "Details copied", Toast.LENGTH_SHORT).show();
    }

    private void copyToClipboard(String label, String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText(label, text));
        Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
    }

    private void runInBackground(String message, Runnable work) {
        if (AppState.busy) return;
        setBusy(true, message);
        AppState.WORKER.execute(() -> {
            try {
                work.run();
            } catch (Throwable t) {
                main.post(() -> {
                    String what = t instanceof OutOfMemoryError
                            ? "The device ran out of memory. 3DS games need much more memory than other games."
                            : String.valueOf(t.getMessage());
                    showError("Something went wrong", what, t);
                });
            } finally {
                main.post(() -> setBusy(false, null));
            }
        });
    }

    // ---------------------------------------------------------------- ROM

    private void pickRom() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_OPEN_ROM);
    }

    private void openRom(Uri uri) {
        String displayName = Files.displayName(getContentResolver(), uri, "rom");
        runInBackground("Loading " + displayName + "…", () -> {
            AppState.unloadRomHandler();
            AppState.clearRomioTempDir();
            File dir = new File(getCacheDir(), "rom");
            Files.deleteRecursively(dir);
            if (!dir.mkdirs()) throw new RuntimeException("Could not create " + dir);
            File romFile = new File(dir, Files.safeName(displayName));
            main.post(() -> status.setText("Copying " + displayName + "…"));
            try {
                Files.copyUriToFile(getContentResolver(), uri, romFile);
            } catch (Exception e) {
                throw new RuntimeException("Could not read " + displayName, e);
            }
            main.post(() -> status.setText("Loading " + displayName + "…"));
            RomOpener.Results results = AppState.ROM_OPENER.openRomFile(romFile);
            if (results.wasOpeningSuccessful()) {
                RomHandler rh = results.getRomHandler();
                main.post(() -> {
                    AppState.romHandler = rh;
                    AppState.romFile = romFile;
                    AppState.romDisplayName = displayName;
                    // the desktop window's controls are set up for the game, as when it opens a ROM
                    GuiHost.romLoaded(rh);
                    AppState.settingsSource = "default settings";
                    refresh();
                });
            } else {
                Files.deleteRecursively(dir);
                String message = openFailureMessage(results.getFailType(), displayName);
                main.post(() -> {
                    AppState.romFile = null;
                    GuiHost.romUnloaded();
                    refresh();
                    showMessage("Could not load the ROM", message);
                });
            }
        });
    }

    /** Same messages as RandomizerGUI.reportOpenRomFailure. */
    private static String openFailureMessage(RomOpener.FailType failType, String name) {
        switch (failType) {
            case UNREADABLE: return AppState.text("GUI.unreadableRom", name);
            case INVALID_TOO_SHORT: return AppState.text("GUI.tooShortToBeARom", name);
            case INVALID_ZIP_FILE: return AppState.text("GUI.openedZIPfile", name);
            case INVALID_RAR_FILE: return AppState.text("GUI.openedRARfile", name);
            case INVALID_IPS_FILE: return AppState.text("GUI.openedIPSfile", name);
            case ENCRYPTED_ROM: return AppState.text("GUI.encryptedRom", name);
            case EXTRA_MEMORY_NOT_AVAILABLE:
                return "This game needs more memory than this device gives the app.";
            case UNSUPPORTED_ROM:
            default:
                return AppState.text("GUI.unsupportedRom", name)
                        + "\n\nThis Android version supports Generations 1 to 6.";
        }
    }

    /** Re-opens the ROM after randomizing, as RandomizerGUI.reinitializeRomHandler() does. */
    private void reloadRomInBackground() {
        File romFile = AppState.romFile;
        AppState.unloadRomHandler();
        AppState.clearRomioTempDir();
        if (romFile == null || !romFile.isFile()) return;
        RomOpener.Results results = AppState.ROM_OPENER.openRomFile(romFile);
        if (results.wasOpeningSuccessful()) {
            RomHandler rh = results.getRomHandler();
            main.post(() -> {
                AppState.romHandler = rh;
                // keeps the chosen settings, as the desktop does after randomizing
                GuiHost.romReplaced(rh);
                refresh();
            });
        }
    }

    // ---------------------------------------------------------------- settings

    /** Shows loaded settings in the settings sections, with the desktop's warnings (as loadQS() does). */
    private void loadSettings(Settings settings, String source) {
        Settings.TweakForROMFeedback feedback = GuiHost.applySettings(settings);
        AppState.settingsSource = source;
        refresh();
        StringBuilder sb = new StringBuilder();
        if (feedback.isChangedStarter() && settings.getStartersMod() == Settings.StartersMod.CUSTOM) {
            sb.append(AppState.text("GUI.starterUnavailable")).append("\n\n");
        }
        if (settings.isUpdatedFromOldVersion()) {
            sb.append(AppState.text("GUI.settingsFileOlder")).append("\n\n");
        }
        if (sb.length() > 0) showMessage("Settings", sb.toString().trim());
    }

    private void copySettingsString() {
        try {
            copyToClipboard("UPR settings", GuiHost.currentSettings().toString());
        } catch (RuntimeException e) {
            showError("Settings", "The settings could not be read.", e);
        }
    }

    private void pickSettingsFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_OPEN_SETTINGS);
    }

    private void loadSettingsFile(Uri uri) {
        String name = Files.displayName(getContentResolver(), uri, "settings");
        try (ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(uri, "r");
             FileInputStream fis = new FileInputStream(pfd.getFileDescriptor())) {
            Settings s = Settings.readFromFileFormat(fis);
            loadSettings(s, "settings from " + name);
            Toast.makeText(this, AppState.text("GUI.settingsLoaded", name), Toast.LENGTH_SHORT).show();
        } catch (UnsupportedOperationException e) {
            showMessage("Settings", String.valueOf(e.getMessage()));
        } catch (IllegalArgumentException e) {
            showMessage("Settings", AppState.text("GUI.invalidSettingsFile"));
        } catch (Exception e) {
            showError("Settings", AppState.text("GUI.settingsLoadFailed"), e);
        }
    }

    private void askSettingsString() {
        EditText input = new EditText(this);
        input.setHint("Settings string");
        input.setMinLines(3);
        new AlertDialog.Builder(this)
                .setTitle("Load settings string")
                .setMessage("Paste a settings string, e.g. from the desktop randomizer or a preset.")
                .setView(input)
                .setPositiveButton("Load", (d, w) -> {
                    String text = input.getText().toString().trim();
                    try {
                        Settings s;
                        try {
                            s = Settings.fromString(text);
                        } catch (RuntimeException e) {
                            showMessage("Settings", AppState.text("GUI.invalidSettingsString"));
                            return;
                        }
                        loadSettings(s, "settings from a settings string");
                    } catch (RuntimeException e) {
                        showError("Settings", "The settings could not be shown.", e);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void saveSettingsFile() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/octet-stream");
        i.putExtra(Intent.EXTRA_TITLE, "settings.rnqs");
        startActivityForResult(i, REQ_SAVE_SETTINGS);
    }

    private void writeSettingsFile(Uri uri) {
        try (ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(uri, "wt");
             FileOutputStream fos = new FileOutputStream(pfd.getFileDescriptor())) {
            GuiHost.currentSettings().writeToFileFormat(fos);
            Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            showError("Settings", AppState.text("GUI.settingsSaveFailed"), e);
        }
    }

    // ---------------------------------------------------------------- randomization

    private void pickOutputFile() {
        RomHandler rh = AppState.romHandler;
        if (rh == null) return;
        Long seed = readSeed();
        if (seed == null) return;
        // the checks the desktop makes before saving
        String problem = GuiHost.checkBeforeRandomizing();
        if (problem != null) {
            showMessage("Settings", problem);
            return;
        }
        String name = Files.baseName(AppState.romDisplayName) + "-randomized." + rh.getDefaultExtension();
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/octet-stream");
        i.putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(i, REQ_SAVE_ROM);
    }

    /** The seed typed in, a new random one if empty, or null (with a message) if invalid. */
    private Long readSeed() {
        String text = seedField.getText().toString().trim();
        if (text.isEmpty()) return SeedPicker.pickSeed();
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            showMessage("Seed", "The seed must be a whole number.");
            return null;
        }
    }

    private void randomize(Uri output) {
        RomHandler rh = AppState.romHandler;
        if (rh == null) return;
        Long seedOrNull = readSeed();
        if (seedOrNull == null) return;
        long seed = seedOrNull;
        String outputName = Files.displayName(getContentResolver(), output,
                Files.baseName(AppState.romDisplayName) + "." + rh.getDefaultExtension());
        CustomPlayerGraphics cpg;
        Settings settings;
        try {
            // from the settings sections, as the desktop's getCurrentSettings() and getCPGFromGUI()
            settings = GuiHost.currentSettings();
            cpg = GuiHost.customPlayerGraphics();
        } catch (RuntimeException e) {
            showError("Settings", "The current settings could not be used.", e);
            return;
        }

        runInBackground(AppState.text("GUI.savingText"), () -> {
            try {
                File outDir = new File(getCacheDir(), "out");
                Files.deleteRecursively(outDir);
                if (!outDir.mkdirs()) throw new RuntimeException("Could not create " + outDir);
                File outFile = new File(outDir, Files.safeName(Files.baseName(outputName)) + "." + rh.getDefaultExtension());

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                PrintStream log;
                try {
                    log = new PrintStream(baos, false, "UTF-8");
                } catch (java.io.UnsupportedEncodingException e) {
                    log = new PrintStream(baos);
                }
                GameRandomizer randomizer = new GameRandomizer(settings, cpg, rh, AppState.bundle(), false);
                AppState.randomizingWhat = "Game: " + rh.getROMName() + " (" + rh.getROMCode() + ")"
                        + "\nSettings: " + settings.toString() + "\nSeed: " + seed;
                AppState.randomizingSince = android.os.SystemClock.elapsedRealtime();
                main.post(randomizingTicker);
                GameRandomizer.Results results;
                try {
                    results = randomizer.randomize(outFile.getAbsolutePath(), log, seed);
                } finally {
                    AppState.randomizingSince = 0;
                }
                log.close();

                if (results.wasSaveSuccessful()) {
                    long outputSize = outFile.length();
                    long inputSize = AppState.romFile != null ? AppState.romFile.length() : -1;
                    try {
                        main.post(() -> status.setText("Checking the randomized game…"));
                        String problem = checkOutput(outFile, rh);
                        if (problem != null) {
                            deleteDocument(output);
                            main.post(() -> showError("Randomization failed",
                                    "The randomized game was written, but it doesn't load correctly: " + problem
                                            + "\n\nNothing was saved. Please report this, with the game and settings used.",
                                    null));
                            return;
                        }
                        main.post(() -> status.setText("Saving " + outputName + "…"));
                        Files.copyFileToUri(getContentResolver(), outFile, output);
                        long saved = Files.size(getContentResolver(), output);
                        if (saved >= 0 && saved != outputSize) {
                            throw new java.io.IOException("Only " + saved + " of " + outputSize
                                    + " bytes ended up in the saved file.");
                        }
                    } catch (Exception e) {
                        deleteDocument(output);
                        throw new RuntimeException("The game was randomized, but could not be saved to " + outputName, e);
                    } finally {
                        Files.deleteRecursively(outDir);
                    }
                    AppState.lastLog = baos.toByteArray();
                    AppState.lastOutputName = outputName;
                    String settingsString = settings.toString();
                    int checkValue = results.getCheckValue();
                    boolean logOk = results.wasLogSuccessful();
                    main.post(() -> showSuccess(outputName, seed, checkValue, settingsString, logOk,
                            inputSize, outputSize));
                } else {
                    Files.deleteRecursively(outDir);
                    deleteDocument(output);
                    Exception e = results.getException();
                    String message = e instanceof RandomizationException
                            ? "The randomization failed: " + e.getMessage()
                            : "The randomized game could not be saved.";
                    main.post(() -> showError("Randomization failed", message, e));
                }
            } finally {
                // the RomHandler has been changed by randomizing; load the game again for the next run
                reloadRomInBackground();
            }
        });
    }

    /**
     * Opens the randomized game again with the core's own ROM loader, as a check that it was
     * written correctly. Returns null if it loads, otherwise what went wrong.
     * (Skipped for 3DS games, which need too much memory to have two loaded at once.)
     */
    private static String checkOutput(File outFile, RomHandler original) {
        if (original.generationOfPokemon() >= 6) return null;
        RomOpener.Results check;
        try {
            check = AppState.ROM_OPENER.openRomFile(outFile);
        } catch (Throwable t) {
            return "reading it back failed (" + t + ")";
        }
        if (!check.wasOpeningSuccessful()) {
            return "the randomizer doesn't recognize it any more (" + check.getFailType() + ")";
        }
        RomHandler rh = check.getRomHandler();
        try {
            if (!rh.getROMCode().equals(original.getROMCode())) {
                return "it reads as a different game (" + rh.getROMCode() + ")";
            }
            return null;
        } finally {
            if (rh.getResourceLifetime() == RomHandler.ResourceLifetime.SAME_AS_ROMHANDLER) {
                try {
                    rh.closeResources();
                } catch (Exception ignored) {
                    // only a check
                }
            }
        }
    }

    /** Removes a file the user picked for saving, when nothing (or nothing usable) went into it. */
    private void deleteDocument(Uri uri) {
        try {
            android.provider.DocumentsContract.deleteDocument(getContentResolver(), uri);
        } catch (Exception ignored) {
            // the provider may not allow it; the file is then left empty
        }
    }

    private static String megabytes(long bytes) {
        return bytes < 0 ? "?" : String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1_000_000.0);
    }

    private void showSuccess(String outputName, long seed, int checkValue, String settingsString, boolean logOk,
                             long inputSize, long outputSize) {
        if (isFinishing()) return;
        String message = "Saved " + outputName + " (" + megabytes(outputSize) + "; the original game is "
                + megabytes(inputSize) + ").\n\nSeed: " + seed
                + "\nCheck value: " + String.format("%08X", checkValue)
                + (logOk ? "" : "\n\nThe log could not be fully written.")
                + "\n\n" + AppState.text("GUI.saveLogDialog.text");
        new AlertDialog.Builder(this)
                .setTitle("Randomization done")
                .setMessage(message)
                .setPositiveButton("Save log", (d, w) -> pickLogFile())
                .setNegativeButton("Done", null)
                .setNeutralButton("Copy settings + seed", (d, w) -> copyToClipboard("UPR preset",
                        "Settings: " + settingsString + "\nSeed: " + seed))
                .show();
    }

    private void pickLogFile() {
        if (AppState.lastLog == null) {
            showMessage("Log", "Randomize a game first.");
            return;
        }
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TITLE, AppState.lastOutputName + ".log");
        startActivityForResult(i, REQ_SAVE_LOG);
    }

    private void writeLog(Uri uri) {
        try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) throw new java.io.IOException("Could not open the file");
            // UTF-8 byte order mark, as the desktop randomizer writes it
            out.write(0xEF);
            out.write(0xBB);
            out.write(0xBF);
            out.write(AppState.lastLog);
            Toast.makeText(this, "Log saved", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            showError("Log", "Could not save the log.", e);
        }
    }

    // ---------------------------------------------------------------- results from pickers

    @Override
    protected void onDestroy() {
        main.removeCallbacks(randomizingTicker);
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_EDIT_SETTINGS) {
            if (settingsBeforeEditing != null && GuiHost.hasRom()) {
                try {
                    if (!settingsBeforeEditing.equals(GuiHost.currentSettings().toString())
                            && !AppState.settingsSource.endsWith("(changed)")) {
                        AppState.settingsSource += " (changed)";
                    }
                } catch (RuntimeException ignored) {
                    // only for the label
                }
            }
            refresh();
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        switch (requestCode) {
            case REQ_OPEN_ROM:
                openRom(uri);
                break;
            case REQ_OPEN_SETTINGS:
                loadSettingsFile(uri);
                break;
            case REQ_SAVE_SETTINGS:
                writeSettingsFile(uri);
                break;
            case REQ_SAVE_ROM:
                randomize(uri);
                break;
            case REQ_SAVE_LOG:
                writeLog(uri);
                break;
            default:
                break;
        }
    }
}
