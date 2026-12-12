package com.uprfvx.android;

import com.uprfvx.compat.awt.Component;
import com.uprfvx.compat.awt.Container;
import com.uprfvx.compat.swing.AbstractButton;
import com.uprfvx.compat.swing.JCheckBox;
import com.uprfvx.compat.swing.JComponent;
import com.uprfvx.compat.swing.JFrame;
import com.uprfvx.compat.swing.JTabbedPane;
import com.uprfvx.compat.swing.border.TitledBorder;
import com.uprfvx.random.Settings;
import com.uprfvx.random.gui.GenerationLimitDialog;
import com.uprfvx.random.gui.OperationDialog;
import com.uprfvx.random.gui.RandomizerGUI;
import com.uprfvx.romio.RootPath;
import com.uprfvx.romio.gamedata.GenRestrictions;
import com.uprfvx.romio.graphics.packs.CustomPlayerGraphics;
import com.uprfvx.romio.romhandlers.RomHandler;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs the desktop randomizer's own window logic ({@link RandomizerGUI}) inside the app.
 * <br>
 * Its controls (built from RandomizerGUI.form by the :compat FormLoader) are models without any
 * drawing; the app draws them ({@link SwingViews}). Everything else is the desktop code: which
 * sections and options a game supports, defaults, which options depend on which, and turning the
 * controls into {@link Settings} and back. This class calls the window's methods the way the desktop
 * does when a game is loaded, settings are loaded, or the game is randomized. Many of them are
 * private, as on the desktop they are only called from inside the window, so they are called through
 * reflection here.
 * <br>
 * Everything here runs on the main thread, which the app uses as Swing's event thread.
 */
final class GuiHost {

    private static RandomizerGUI gui;

    private GuiHost() {
    }

    /** Creates the window object (once), as RandomizerGUI.main() does. */
    static synchronized RandomizerGUI gui() {
        if (gui == null) {
            try {
                // main() creates the frame first; the constructor uses it
                setStatic("frame", new JFrame("RandomizerGUI"));
                // the desktop launcher starts the program with more memory, which 3DS games need;
                // on Android the app asks for a large heap instead
                RandomizerGUI.usedLauncher = true;
                // the window keeps a config file in RootPath; start without one, so desktop-only
                // preferences (themes, folders) don't come into play
                //noinspection ResultOfMethodCallIgnored
                new File(RootPath.path, "config.ini").delete();
                gui = new RandomizerGUI();
                // openRom() creates this before loading a game; romLoaded() uses it for error reports
                set("opDialog", new OperationDialog(AppState.text("GUI.loadingText"), frame(), true));
                call("initialState");
            } catch (Exception e) {
                throw new IllegalStateException("Could not set up the randomizer's settings window", e);
            }
        }
        return gui;
    }

    /** A game was opened: as openRom() does, the controls are reset and set up for the game. */
    static void romLoaded(RomHandler rh) {
        gui();
        call("initialState");
        set("romHandler", rh);
        call("romLoaded");
    }

    /**
     * The same game was opened again (after randomizing changed the loaded copy): only the
     * RomHandler is replaced and the settings are kept, as reinitializeRomHandler() does.
     */
    static void romReplaced(RomHandler rh) {
        gui();
        set("romHandler", rh);
    }

    /** No game is loaded any more. */
    static void romUnloaded() {
        if (gui == null) return;
        set("romHandler", null);
        call("initialState");
    }

    static boolean hasRom() {
        return gui != null && get("romHandler") != null;
    }

    /** Settings from the controls, as for randomizing or saving a settings file. */
    static Settings currentSettings() {
        return (Settings) call("createSettingsFromState");
    }

    /**
     * Shows loaded settings in the controls, as loadQS() does. Returns the feedback of tweaking the
     * settings for the loaded game.
     */
    static Settings.TweakForROMFeedback applySettings(Settings settings) {
        RomHandler rh = (RomHandler) get("romHandler");
        call("initialState");
        call("romLoaded");
        Settings.TweakForROMFeedback feedback = settings.tweakForRom(rh);
        callWith("restoreStateFromSettings", new Class<?>[]{Settings.class}, settings);
        return feedback;
    }

    /** Puts the controls back to the defaults for the loaded game. */
    static void resetSettings() {
        call("initialState");
        if (get("romHandler") != null) call("romLoaded");
    }

    /** The Custom Player Graphics chosen in the Graphics section, or null. */
    static CustomPlayerGraphics customPlayerGraphics() {
        return (CustomPlayerGraphics) call("getCPGFromGUI");
    }

    /**
     * The checks saveROM() makes before randomizing. Returns the message to show, or null if the
     * settings can be used.
     */
    static String checkBeforeRandomizing() {
        boolean raceMode = ((AbstractButton) get("raceModeCheckBox")).isSelected();
        boolean wildRandomized = ((AbstractButton) get("wpRandomizeWildPokemonCheckBox")).isSelected();
        if (raceMode && isTrainerSetting("TRAINER_UNCHANGED") && !wildRandomized) {
            return AppState.text("GUI.raceModeRequirements");
        }
        GenRestrictions restrictions = (GenRestrictions) get("currentRestrictions");
        if (((AbstractButton) get("limitPokemonCheckBox")).isSelected()
                && (restrictions == null || restrictions.nothingSelected())) {
            return AppState.text("GUI.pokeLimitNotChosen");
        }
        return null;
    }

    // ------------------------------------------------------------------ sections

    /** A section of the settings: the "General Options" panel or one of the window's tabs. */
    static final class Section {
        final String title;
        final Component content;

        Section(String title, Component content) {
            this.title = title;
            this.content = content;
        }
    }

    /** The window's sections, in the window's order: General Options, then the tabs. */
    static List<Section> sections() {
        gui();
        List<Section> sections = new ArrayList<>();
        String generalTitle = AppState.bundle().getString("GUI.generalOptionsPanel.title");
        Component general = findTitledPanel((Component) get("mainPanel"), generalTitle);
        if (general != null) {
            sections.add(new Section(AppState.stripHtml(generalTitle), general));
        }
        JTabbedPane tabs = (JTabbedPane) get("tabbedPane1");
        for (int i = 0; i < tabs.getTabCount(); i++) {
            sections.add(new Section(AppState.stripHtml(tabs.getTitleAt(i)), tabs.getComponentAt(i)));
        }
        return sections;
    }

    private static Component findTitledPanel(Component c, String title) {
        if (c instanceof JComponent && ((JComponent) c).getBorder() instanceof TitledBorder
                && title.equals(((TitledBorder) ((JComponent) c).getBorder()).getTitle())) {
            return c;
        }
        if (c instanceof Container) {
            for (Component k : ((Container) c).getComponents()) {
                Component found = findTitledPanel(k, title);
                if (found != null) return found;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ "Limit Pokemon"

    static String limitPokemonTitle() {
        return AppState.stripHtml(((AbstractButton) get("limitPokemonButton")).getText());
    }

    static boolean isLimitPokemonButton(Component c) {
        return gui != null && c == get("limitPokemonButton");
    }

    /**
     * Opens the window's generation limit dialog. It is a modal dialog on the desktop; here the app
     * shows it, and {@link #limitDialogClosed} does what the button's listener does after it closes.
     */
    static GenerationLimitDialog openLimitDialog() {
        RomHandler rh = (RomHandler) get("romHandler");
        return new GenerationLimitDialog(frame(), (GenRestrictions) get("currentRestrictions"),
                rh.generationOfPokemon(), rh.forceSwapStaticMegaEvos());
    }

    /** The rest of the "Limit Pokemon" button's listener, once its dialog is closed. */
    static void limitDialogClosed(GenerationLimitDialog dialog) {
        if (!dialog.pressedOK()) return;
        RomHandler rh = (RomHandler) get("romHandler");
        GenRestrictions restrictions = dialog.getChoice();
        set("currentRestrictions", restrictions);
        boolean isTypeTheme = isTrainerSetting("TRAINER_TYPE_THEMED")
                || isTrainerSetting("TRAINER_TYPE_THEMED_ELITE4_GYMS")
                || isTrainerSetting("TRAINER_KEEP_THEMED") || isTrainerSetting("TRAINER_KEEP_THEME_OR_PRIMARY");
        if (restrictions != null && !restrictions.allowTrainerSwapMegaEvolvables(
                rh.forceSwapStaticMegaEvos(), isTypeTheme)) {
            callWith("disableAndDeselectButtons", new Class<?>[]{JCheckBox[].class},
                    (Object) new JCheckBox[]{(JCheckBox) get("tpSwapMegaEvosCheckBox")});
        }
    }

    private static boolean isTrainerSetting(String constant) {
        int value = (Integer) get(constant);
        return (Boolean) callWith("isTrainerSetting", new Class<?>[]{int.class}, value);
    }

    // ------------------------------------------------------------------ reflection

    private static JFrame frame() {
        try {
            Field f = RandomizerGUI.class.getDeclaredField("frame");
            f.setAccessible(true);
            return (JFrame) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void setStatic(String field, Object value) throws ReflectiveOperationException {
        Field f = RandomizerGUI.class.getDeclaredField(field);
        f.setAccessible(true);
        f.set(null, value);
    }

    static Object get(String field) {
        try {
            Field f = RandomizerGUI.class.getDeclaredField(field);
            f.setAccessible(true);
            return f.get(java.lang.reflect.Modifier.isStatic(f.getModifiers()) ? null : gui);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("RandomizerGUI." + field, e);
        }
    }

    private static void set(String field, Object value) {
        try {
            Field f = RandomizerGUI.class.getDeclaredField(field);
            f.setAccessible(true);
            f.set(gui, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("RandomizerGUI." + field, e);
        }
    }

    private static Object call(String method) {
        return callWith(method, new Class<?>[0]);
    }

    private static Object callWith(String method, Class<?>[] types, Object... args) {
        try {
            Method m = RandomizerGUI.class.getDeclaredMethod(method, types);
            m.setAccessible(true);
            return m.invoke(java.lang.reflect.Modifier.isStatic(m.getModifiers()) ? null : gui, args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            if (cause instanceof Error) throw (Error) cause;
            throw new IllegalStateException(cause);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("RandomizerGUI." + method, e);
        }
    }
}
