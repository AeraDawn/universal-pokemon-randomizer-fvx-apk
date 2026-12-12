package com.uprfvx.android;

import com.uprfvx.romio.gamedata.ExpCurve;
import com.uprfvx.romio.gamedata.Species;
import com.uprfvx.romio.gamedata.TypeTable;
import com.uprfvx.romio.romhandlers.RomHandler;

import java.lang.reflect.Array;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A stand-in RomHandler for testing the settings screens without a game file: it says it supports
 * every feature, and has a few Pokémon. Real games are only checked by hand.
 */
final class FakeRom {

    private FakeRom() {
    }

    static RomHandler of(int generation) {
        List<Species> species = new ArrayList<>();
        species.add(null);
        for (int i = 1; i <= 6; i++) {
            Species sp = new Species(i);
            sp.setName("Mon" + i);
            species.add(sp);
        }
        return (RomHandler) Proxy.newProxyInstance(FakeRom.class.getClassLoader(), new Class<?>[]{RomHandler.class},
                (proxy, method, args) -> {
                    Class<?> r = method.getReturnType();
                    switch (method.getName()) {
                        case "generationOfPokemon":
                            return generation;
                        case "getROMName":
                            return "Fake Gen " + generation;
                        case "getROMCode":
                            return "FAKE";
                        case "getSupportLevel":
                            return "Complete";
                        case "isRomValid":
                            return true;
                        case "toString":
                            return "FakeRom";
                        case "hashCode":
                            return generation;
                        case "equals":
                            return proxy == args[0];
                        case "getSpecies":
                        case "getSpeciesInclFormes":
                            return species;
                        case "getStarters":
                            return new ArrayList<>(species.subList(1, 4));
                        case "getTypeTable":
                            return generation == 1 ? TypeTable.getVanillaGen1Table()
                                    : generation < 6 ? TypeTable.getVanillaGen2To5Table()
                                    : TypeTable.getVanillaGen6PlusTable();
                        case "getExpCurves":
                            return ExpCurve.values();
                        case "hasTotemPokemon":
                            return false;
                        case "hasMegaEvolutions":
                            return generation >= 6;
                        case "isYellow":
                            return false;
                        case "abilitiesPerSpecies":
                            return generation >= 5 ? 3 : generation >= 3 ? 2 : 0;
                        case "miscTweaksAvailable":
                            return -1;
                        case "getHighestEvoLvl":
                            return 64;
                        default:
                            break;
                    }
                    if (r == boolean.class) return true;
                    if (r == int.class) return 0;
                    if (r == long.class) return 0L;
                    if (r == String.class) return "x";
                    if (r.isArray()) return Array.newInstance(r.getComponentType(), 0);
                    if (r.isEnum()) return r.getEnumConstants()[0];
                    if (List.class.isAssignableFrom(r)) return new ArrayList<>();
                    if (Set.class.isAssignableFrom(r)) return new HashSet<>();
                    if (Map.class.isAssignableFrom(r)) return new HashMap<>();
                    return null;
                });
    }
}
