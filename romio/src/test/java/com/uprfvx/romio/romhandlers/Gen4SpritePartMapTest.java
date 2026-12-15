package com.uprfvx.romio.romhandlers;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests reading the reviewed HGSS sprite part map (which battle palette part each palette index of the box
 * icons and following sprites follows).
 */
public class Gen4SpritePartMapTest {

    private static InputStream text(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void readsIconAndOverworldEntries() {
        Gen4RomHandler.SpritePartMap map = Gen4RomHandler.readSpritePartMap(text(
                "# comment\n" +
                "1\tI=....21..........\tO297=.21122..........\n" +
                "3\tI=................\tO299=.211223...434...\tO300=.2..............\n"));
        int[] icon = map.iconParts.get(1);
        assertNotNull(icon);
        assertEquals(-1, icon[0]);
        assertEquals(1, icon[4]);
        assertEquals(0, icon[5]);
        assertEquals(-1, icon[6]);
        int[] overworld = map.overworldParts.get(299);
        assertEquals(3, overworld[12]);
        assertEquals(2, overworld[11]);
        assertEquals(-1, overworld[13]);
        assertNotNull(map.overworldParts.get(300));
        assertNull(map.iconParts.get(2));
    }

    @Test
    public void brokenOrMissingMapIsEmpty() {
        assertTrue(Gen4RomHandler.readSpritePartMap(null).iconParts.isEmpty());
        assertTrue(Gen4RomHandler.readSpritePartMap(text("x\tI=1\n")).iconParts.isEmpty());
        // entries of the wrong length are skipped
        assertTrue(Gen4RomHandler.readSpritePartMap(text("5\tI=12\n")).iconParts.isEmpty());
    }

    @Test
    public void bundledMapCoversEveryHgssPokemon() {
        Gen4RomHandler.SpritePartMap map = Gen4RomHandler.readSpritePartMap(
                Gen4RomHandler.class.getResourceAsStream("/com/uprfvx/romio/graphics/hgssSpritePartMap.txt"));
        for (int species = 1; species <= 493; species++) {
            assertNotNull(map.iconParts.get(species), "icon of #" + species);
        }
        // following sprites: a/0/8/1 files 297 (Bulbasaur) onwards
        assertNotNull(map.overworldParts.get(297));
        assertTrue(map.overworldParts.size() >= 493);
    }
}
