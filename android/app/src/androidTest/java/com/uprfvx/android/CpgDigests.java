package com.uprfvx.android;

import com.uprfvx.romio.graphics.images.TiledImage;
import com.uprfvx.romio.graphics.packs.FRLGPlayerCharacterGraphics;
import com.uprfvx.romio.graphics.packs.Gen1PlayerCharacterGraphics;
import com.uprfvx.romio.graphics.packs.Gen2PlayerCharacterGraphics;
import com.uprfvx.romio.graphics.packs.GraphicsPack;
import com.uprfvx.romio.graphics.packs.GraphicsPackEntry;
import com.uprfvx.romio.graphics.packs.RSEPlayerCharacterGraphics;
import com.uprfvx.romio.graphics.palettes.Palette;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Digests of what each Custom Player Graphics pack would write into a ROM: the tile data and
 * palettes returned by the pack's getters. Plain Java (no Android APIs), so the same code produces
 * the expected values on the desktop JVM (assets/cpg_digests.txt) and the actual values on a device.
 */
final class CpgDigests {

    private CpgDigests() {
    }

    static List<String> compute(File cpgFolder) throws Exception {
        List<String> lines = new ArrayList<>();
        File[] dirs = cpgFolder.listFiles(File::isDirectory);
        if (dirs == null) throw new IOException("Not a folder: " + cpgFolder);
        Arrays.sort(dirs, Comparator.comparing(File::getName));
        for (File dir : dirs) {
            for (GraphicsPackEntry e : GraphicsPackEntry.readAllFromFolder(dir.getCanonicalPath())) {
                String type = e.getStringValue("RomType");
                GraphicsPack pack;
                if (type.equalsIgnoreCase("Gen1")) pack = new Gen1PlayerCharacterGraphics(e);
                else if (type.equalsIgnoreCase("Gen2")) pack = new Gen2PlayerCharacterGraphics(e);
                else if (type.equalsIgnoreCase("RSE")) pack = new RSEPlayerCharacterGraphics(e);
                else if (type.equalsIgnoreCase("FRLG")) pack = new FRLGPlayerCharacterGraphics(e);
                else continue;
                List<Method> getters = new ArrayList<>();
                for (Method m : pack.getClass().getMethods()) {
                    if (m.getParameterCount() == 0 && m.getName().startsWith("get")
                            && (TiledImage.class.isAssignableFrom(m.getReturnType())
                            || Palette.class.isAssignableFrom(m.getReturnType()))) {
                        getters.add(m);
                    }
                }
                getters.sort(Comparator.comparing(Method::getName));
                for (Method m : getters) {
                    lines.add(dir.getName() + " " + type + " " + m.getName() + " " + digest(m.invoke(pack)));
                }
            }
        }
        return lines;
    }

    private static String digest(Object o) throws Exception {
        if (o == null) return "null";
        MessageDigest md = MessageDigest.getInstance("MD5");
        Palette palette;
        if (o instanceof TiledImage) {
            TiledImage ti = (TiledImage) o;
            md.update(ti.toBytes());
            palette = ti.getPalette();
        } else {
            palette = (Palette) o;
        }
        for (int c : palette.toARGB()) {
            md.update(new byte[]{(byte) (c >>> 24), (byte) (c >>> 16), (byte) (c >>> 8), (byte) c});
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    /** Writes the expected digests (run on the desktop JVM with the Android build of the core). */
    public static void main(String[] args) throws Exception {
        for (String line : compute(new File(args[0]))) System.out.println(line);
    }
}
