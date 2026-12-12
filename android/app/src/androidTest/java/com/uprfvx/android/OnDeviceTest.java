package com.uprfvx.android;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.uprfvx.random.CPGPacks;
import com.uprfvx.random.Settings;
import com.uprfvx.random.SysConstants;
import com.uprfvx.random.customnames.CustomNamesSet;
import com.uprfvx.random.gui.MiscTweakStrings;
import com.uprfvx.romio.MiscTweak;
import com.uprfvx.romio.romio.RomOpener;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.ResourceBundle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Runs the randomizer core on Android itself (ART, the device's Java library, and the app's
 * packaging), without needing a game file: everything that can be checked without a ROM.
 */
@RunWith(AndroidJUnit4.class)
public class OnDeviceTest {

    private static Context app() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    private static Context testContext() {
        return InstrumentationRegistry.getInstrumentation().getContext();
    }

    @Test
    public void dataFolderIsUnpackedAndUsedByTheCore() {
        File expected = new File(app().getFilesDir(), "data");
        assertEquals(expected.getAbsolutePath(), System.getProperty("uprfvx.dataDirectory"));
        assertEquals(expected.getAbsolutePath(), SysConstants.dataDirectory);
        File[] packs = new File(SysConstants.cpgDirectory).listFiles(File::isDirectory);
        assertNotNull(packs);
        assertTrue("Custom Player Graphics packs: " + packs.length, packs.length > 40);
    }

    @Test
    public void coreTempFolderIsWritable() {
        // the DS/3DS code unpacks game files to RootPath.path, as on the desktop
        File tmp = new File(com.uprfvx.romio.RootPath.path);
        assertTrue(tmp.getAbsolutePath(), tmp.getAbsolutePath().startsWith(app().getCacheDir().getAbsolutePath()));
        File probe = new File(tmp, "tmp_probe");
        assertTrue(probe.mkdir() || probe.isDirectory());
        assertTrue(probe.canWrite());
        Files.deleteRecursively(probe);
    }

    @Test
    public void customNamesCanBeRead() throws Exception {
        CustomNamesSet names = CustomNamesSet.readNamesFromFile();
        assertFalse(names.trainerNames().isEmpty());
        assertFalse(names.pokemonNicknames().isEmpty());
    }

    /** Every pack gives the same tile data and palettes as the same code on the desktop JVM. */
    @Test
    public void customPlayerGraphicsMatchTheDesktop() throws Exception {
        List<String> expected;
        try (InputStream in = testContext().getAssets().open("cpg_digests.txt")) {
            expected = new ArrayList<>(Arrays.asList(Files.readText(in).trim().split("\n")));
        }
        List<String> actual = CpgDigests.compute(new File(SysConstants.cpgDirectory));
        List<String> missing = new ArrayList<>(expected);
        missing.removeAll(actual);
        List<String> unexpected = new ArrayList<>(actual);
        unexpected.removeAll(expected);
        assertTrue("Differences from the desktop:\nexpected but not found: " + missing
                + "\nfound but not expected: " + unexpected, missing.isEmpty() && unexpected.isEmpty());
    }

    /** Runs on the main thread, as the app runs the desktop window's logic there. */
    private static void onMain(Runnable r) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(r);
    }

    private static void collect(com.uprfvx.compat.awt.Component c, List<com.uprfvx.compat.awt.Component> out) {
        if (!c.isVisible()) return;
        out.add(c);
        if (c instanceof com.uprfvx.compat.swing.JTabbedPane) {
            com.uprfvx.compat.swing.JTabbedPane t = (com.uprfvx.compat.swing.JTabbedPane) c;
            for (int i = 0; i < t.getTabCount(); i++) collect(t.getComponentAt(i), out);
        } else if (c instanceof com.uprfvx.compat.awt.Container) {
            for (com.uprfvx.compat.awt.Component k : ((com.uprfvx.compat.awt.Container) c).getComponents()) {
                collect(k, out);
            }
        }
    }

    /**
     * The desktop window's logic, for each generation: loading a game sets up the sections without
     * errors, every visible option can be clicked (running the window's own listeners), and the
     * settings come out as a settings string that can be loaded back.
     */
    @Test
    public void desktopSettingsWindowWorksForEachGeneration() {
        List<String> messages = new ArrayList<>();
        com.uprfvx.compat.swing.JOptionPane.setHandler(new com.uprfvx.compat.swing.JOptionPane.Handler() {
            @Override
            public void showMessage(String title, Object message, int type) {
                messages.add(String.valueOf(message));
            }

            @Override
            public int ask(String title, Object message, int optionType, Object[] options, Object initial) {
                messages.add(String.valueOf(message));
                return com.uprfvx.compat.swing.JOptionPane.CLOSED_OPTION;
            }
        });
        for (int gen = 1; gen <= 6; gen++) {
            int generation = gen;
            onMain(() -> {
                com.uprfvx.romio.romhandlers.RomHandler rom = FakeRom.of(generation);
                AppState.romHandler = rom;
                GuiHost.romLoaded(rom);
                assertTrue("errors loading gen " + generation + ": " + messages, messages.isEmpty());

                List<GuiHost.Section> sections = GuiHost.sections();
                assertTrue(sections.size() >= 10);
                int shown = 0;
                for (GuiHost.Section s : sections) if (SwingViews.hasVisibleControls(s.content)) shown++;
                assertTrue("sections shown for gen " + generation + ": " + shown, shown >= 8);

                String before = GuiHost.currentSettings().toString();
                // (a string read back can differ once: e.g. no generation limits is read as "all generations")
                String once = Settings.fromString(before).toString();
                assertEquals(once, Settings.fromString(once).toString());

                // click every visible check box and radio button, as a user could
                List<com.uprfvx.compat.awt.Component> all = new ArrayList<>();
                for (GuiHost.Section s : sections) collect(s.content, all);
                int clicked = 0;
                for (com.uprfvx.compat.awt.Component c : all) {
                    if (c instanceof com.uprfvx.compat.swing.JToggleButton && c.isEnabled() && c.isVisible()) {
                        ((com.uprfvx.compat.swing.AbstractButton) c).doClick();
                        clicked++;
                    }
                }
                assertTrue("clicked " + clicked, clicked > 50);
                String changedString = GuiHost.currentSettings().toString();

                // loading settings shows them again. (Loading adjusts them for the game first, as on the
                // desktop, e.g. "all generations" becomes "generations up to this game's"; after that
                // they stay the same.)
                GuiHost.applySettings(Settings.fromString(changedString));
                String loaded = GuiHost.currentSettings().toString();
                GuiHost.applySettings(Settings.fromString(loaded));
                assertEquals(loaded, GuiHost.currentSettings().toString());
                GuiHost.resetSettings();
                assertTrue("errors in gen " + generation + ": " + messages, messages.isEmpty());
            });
        }
    }

    @Test
    public void guiStringsAndMiscTweaksLoad() {
        ResourceBundle bundle = AppState.bundle();
        assertFalse(AppState.text("GUI.unsupportedRom", "x").isEmpty());
        assertFalse(MiscTweak.allTweaks.isEmpty());
        for (MiscTweak t : MiscTweak.allTweaks) {
            assertFalse(MiscTweakStrings.getName(t, bundle).isEmpty());
        }
    }

    @Test
    public void romOpenerRejectsNonRomsWithoutCrashing() throws Exception {
        File dir = new File(app().getCacheDir(), "test-roms");
        dir.mkdirs();
        Random rnd = new Random(1);
        for (String name : new String[]{"fake.gb", "fake.gbc", "fake.gba", "fake.nds", "fake.3ds", "fake.cxi"}) {
            File f = new File(dir, name);
            byte[] data = new byte[1 << 20];
            rnd.nextBytes(data);
            try (FileOutputStream out = new FileOutputStream(f)) {
                out.write(data);
            }
            RomOpener.Results r = AppState.ROM_OPENER.openRomFile(f);
            assertFalse(name, r.wasOpeningSuccessful());
            assertEquals(name, RomOpener.FailType.UNSUPPORTED_ROM, r.getFailType());
        }
        Files.deleteRecursively(dir);
    }

    @Test
    public void classesWithResourcesInitialize() throws Exception {
        // these read the randomizer's Java resources when they are first used
        for (String cls : new String[]{
                "com.uprfvx.random.randomizers.MoveNameRandomizer",
                "text.UnicodeParser",
                "com.uprfvx.random.CPGPacks"}) {
            Class.forName(cls, true, CPGPacks.class.getClassLoader());
        }
        assertNotNull(CPGPacks.class.getClassLoader().getResource("com/uprfvx/romio/romentries/gen5_offsets.ini"));
    }

    @Test
    public void gen2CompressorWorks() {
        byte[] data = new byte[2048];
        new Random(2).nextBytes(data);
        Arrays.fill(data, 100, 900, (byte) 7);
        byte[] compressed = compressors.Gen2Cmp.compress(data);
        assertTrue(compressed.length > 0 && compressed.length < data.length);
    }

    @Test
    public void screensOpen() {
        Instrumentation inst = InstrumentationRegistry.getInstrumentation();
        onMain(() -> {
            com.uprfvx.romio.romhandlers.RomHandler rom = FakeRom.of(4);
            AppState.romHandler = rom;
            GuiHost.romLoaded(rom);
        });
        Intent main = new Intent(app(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity mainActivity = inst.startActivitySync(main);
        inst.waitForIdleSync();
        assertFalse(mainActivity.isFinishing());
        assertBelowTitleBar(mainActivity);

        Intent settings = new Intent(app(), SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity settingsActivity = inst.startActivitySync(settings);
        inst.waitForIdleSync();
        assertFalse(settingsActivity.isFinishing());
        assertBelowTitleBar(settingsActivity);

        // every section of the settings
        int sections = GuiHost.sections().size();
        for (int i = 0; i < sections; i++) {
            Intent section = new Intent(app(), SectionActivity.class).putExtra(SectionActivity.EXTRA_SECTION, i)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Activity sectionActivity = inst.startActivitySync(section);
            inst.waitForIdleSync();
            assertFalse("section " + i, sectionActivity.isFinishing());
            assertBelowTitleBar(sectionActivity);
            sectionActivity.finish();
            inst.waitForIdleSync();
        }
        settingsActivity.finish();
        mainActivity.finish();
        inst.waitForIdleSync();
        onMain(() -> {
            AppState.romHandler = null;
            GuiHost.romUnloaded();
        });
    }

    /** The screen's content starts below the title bar and ends above the navigation bar (not behind them). */
    private static void assertBelowTitleBar(Activity activity) {
        onMain(() -> {
            android.view.View content = activity.findViewById(android.R.id.content);
            android.view.View decor = activity.getWindow().getDecorView();
            int[] at = new int[2];
            content.getLocationOnScreen(at);
            int titleBar = activity.getActionBar() == null ? 0 : activity.getActionBar().getHeight();
            assertTrue(activity.getClass().getSimpleName() + " content starts at " + at[1]
                    + ", title bar is " + titleBar + " high", titleBar > 0 && at[1] >= titleBar);
            android.view.WindowInsets insets = decor.getRootWindowInsets();
            if (insets != null) {
                int bottom = at[1] + content.getHeight();
                int navigationBar = insets.getStableInsetBottom();
                assertTrue(activity.getClass().getSimpleName() + " content ends at " + bottom + " of "
                        + decor.getHeight() + ", navigation bar " + navigationBar,
                        bottom <= decor.getHeight() - navigationBar);
            }
        });
    }
}
