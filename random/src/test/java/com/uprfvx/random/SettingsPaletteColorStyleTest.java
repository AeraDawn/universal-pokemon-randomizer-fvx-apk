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

}
