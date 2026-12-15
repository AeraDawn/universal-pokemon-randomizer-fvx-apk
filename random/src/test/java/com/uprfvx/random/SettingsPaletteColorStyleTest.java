package com.uprfvx.random;

import com.uprfvx.romio.gamedata.ExpCurve;
import com.uprfvx.romio.graphics.palettes.PaletteColorStyle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SettingsPaletteColorStyleTest {

    /** Default settings, which can be written as a settings string (that needs an EXP curve and ROM name). */
    private static Settings newSettings() {
        Settings s = new Settings();
        s.setSelectedEXPCurve(ExpCurve.MEDIUM_FAST);
        s.setRomName("Test ROM");
        return s;
    }

    @Test
    public void colorStyleAndAvoidClashing_SurviveSettingsString() {
        for (PaletteColorStyle style : PaletteColorStyle.values()) {
            for (boolean avoidClashing : new boolean[]{false, true}) {
                Settings s = newSettings();
                s.setPokemonPalettesMod(Settings.PokemonPalettesMod.RANDOM);
                s.setPokemonPalettesFollowTypes(true);
                s.setPokemonPalettesFollowEvolutions(false);
                s.setPokemonPalettesShinyFromNormal(true);
                s.setPokemonPalettesColorStyle(style);
                s.setPokemonPalettesAvoidClashingColors(avoidClashing);

                Settings back = Settings.fromString(s.toString());
                assertEquals(style, back.getPokemonPalettesColorStyle());
                assertEquals(avoidClashing, back.isPokemonPalettesAvoidClashingColors());
                // the other palette options in the same byte are unaffected
                assertEquals(Settings.PokemonPalettesMod.RANDOM, back.getPokemonPalettesMod());
                assertTrue(back.isPokemonPalettesFollowTypes());
                assertFalse(back.isPokemonPalettesFollowEvolutions());
                assertTrue(back.isPokemonPalettesShinyFromNormal());
                assertEquals(s.toString(), back.toString());
            }
        }
    }

    @Test
    public void defaultSettings_HaveNormalStyle() {
        Settings back = Settings.fromString(newSettings().toString());
        assertEquals(PaletteColorStyle.NORMAL, back.getPokemonPalettesColorStyle());
        assertFalse(back.isPokemonPalettesAvoidClashingColors());
    }


    @Test
    public void iconsAndOverworldFollow_SurviveSettingsString_WithTheTMOptionsInTheSameByte() {
        for (int bits = 0; bits < 32; bits++) {
            Settings s = newSettings();
            s.setPokemonPalettesIconsFollow((bits & 1) != 0);
            s.setPokemonPalettesOverworldFollow((bits & 2) != 0);
            s.setFullHMCompat((bits & 4) != 0);
            s.setTmsFollowEvolutions((bits & 8) != 0);
            s.setTutorFollowEvolutions((bits & 16) != 0);
            Settings back = Settings.fromString(s.toString());
            assertEquals((bits & 1) != 0, back.isPokemonPalettesIconsFollow());
            assertEquals((bits & 2) != 0, back.isPokemonPalettesOverworldFollow());
            assertEquals((bits & 4) != 0, back.isFullHMCompat());
            assertEquals((bits & 8) != 0, back.isTmsFollowEvolutions());
            assertEquals((bits & 16) != 0, back.isTutorFollowEvolutions());
        }
    }

}
