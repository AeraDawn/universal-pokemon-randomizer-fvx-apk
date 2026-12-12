package com.uprfvx.random;

import com.uprfvx.romio.constants.Gen3Constants;
import com.uprfvx.romio.graphics.packs.*;
import com.uprfvx.romio.romhandlers.RomHandler;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Finds the Custom Player Graphics packs in the data folder.
 * Kept separate from the GUI so the CLI and the Android app can use it too.
 */
public class CPGPacks {

    /**
     * Returns a list of all Custom Player Graphics packs, which work with the given {@link RomHandler}.
     * These are {@link GraphicsPack}, since that's the superclass.<br>
     * The list is sorted; first according to Category (POKEMON -> GAMES -> OTHER),
     * then alphabetically by source ("from"), then alphabetically by name.
     */
    public static List<GraphicsPack> getAllCPGPacks(RomHandler romHandler) {
        // TODO: this doesn't really belong in this class
        List<GraphicsPack> allPacks = new ArrayList<>();

        File players = new File(SysConstants.cpgDirectory);
        File[] playerDirectories = players.listFiles(File::isDirectory);
        if (playerDirectories != null) {
            for (File playerDir : playerDirectories) {
                try {
                    String path = playerDir.getCanonicalPath();
                    List<GraphicsPackEntry> inFile = GraphicsPackEntry.readAllFromFolder(path);
                    inFile.forEach(entry -> {
                        if (romHandler.generationOfPokemon() == 1 &&
                                entry.getStringValue("RomType").equalsIgnoreCase("Gen1")) {
                            allPacks.add(new Gen1PlayerCharacterGraphics(entry));
                        } else if (romHandler.generationOfPokemon() == 2 &&
                                entry.getStringValue("RomType").equalsIgnoreCase("Gen2")) {
                            allPacks.add(new Gen2PlayerCharacterGraphics(entry));
                        } else if (romHandler.generationOfPokemon() == 3) {
                            if ((romHandler.getROMType() == Gen3Constants.RomType_Ruby ||
                                    romHandler.getROMType() == Gen3Constants.RomType_Sapp ||
                                    romHandler.getROMType() == Gen3Constants.RomType_Em) &&
                                    entry.getStringValue("RomType").equalsIgnoreCase("RSE")) {
                                allPacks.add(new RSEPlayerCharacterGraphics(entry));
                            } else if (romHandler.getROMType() == Gen3Constants.RomType_FRLG &&
                                    entry.getStringValue("RomType").equalsIgnoreCase("FRLG")) {
                                allPacks.add(new FRLGPlayerCharacterGraphics(entry));
                            }
                        }
                    });
                } catch (Exception e) {
                    System.out.println("Could not read CPG in: " + playerDir);
                    e.printStackTrace();
                }
            }
        }

        allPacks.sort((o1, o2) -> {
            int cat = o1.getCategory().compareTo(o2.getCategory());
            if (cat != 0) return cat;
            int from = o1.getFrom().compareTo(o2.getFrom());
            if (from != 0) return from;
            return o1.getName().compareTo(o2.getName());
        });

        return Collections.unmodifiableList(allPacks);
    }

}
