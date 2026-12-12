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

    @Test
    public void settingsRoundTripAndEditorSchema() throws Exception {
        Settings s = AppState.defaultSettings();
        String str = s.toString();
        assertEquals(str, Settings.fromString(str).toString());

        SettingsSchema schema = SettingsSchema.get(app());
        assertTrue("editable settings: " + schema.items.size(), schema.items.size() > 150);
        Settings working = Settings.fromString(str);
        // change every setting through the editor's reflection, then check the settings string still works
        for (SettingsSchema.Item item : schema.items) {
            Object v = item.get(working);
            switch (item.kind) {
                case BOOLEAN:
                    item.set(working, !Boolean.TRUE.equals(v));
                    break;
                case ENUM:
                    Object[] c = item.type.getEnumConstants();
                    item.set(working, c[c.length - 1]);
                    break;
                case INT:
                    item.set(working, item.min != null ? item.max : 1);
                    break;
                default:
                    break;
            }
        }
        String changed = working.toString();
        assertFalse(changed.equals(str));
        assertEquals(changed, Settings.fromString(changed).toString());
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
        Intent main = new Intent(app(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity mainActivity = inst.startActivitySync(main);
        inst.waitForIdleSync();
        assertFalse(mainActivity.isFinishing());

        Intent settings = new Intent(app(), SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity settingsActivity = inst.startActivitySync(settings);
        inst.waitForIdleSync();
        assertFalse(settingsActivity.isFinishing());
        settingsActivity.finish();
        mainActivity.finish();
        inst.waitForIdleSync();
    }
}
