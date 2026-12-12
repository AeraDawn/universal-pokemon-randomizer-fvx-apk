# UPR FVX for Android

An Android app (APK) that runs the Universal Pokemon Randomizer FVX on a phone or tablet.
It supports the same games as the desktop randomizer for **Generations 1 to 6** (Game Boy, Game Boy Color,
Game Boy Advance, Nintendo DS and Nintendo 3DS games up to X/Y and Omega Ruby/Alpha Sapphire).
Generation 7 (Sun/Moon/Ultra Sun/Ultra Moon) is not included.

## Download and install

Every push to the `android` branch builds a signed APK. It is attached to the
[“Android APK” pre-release](../../releases) (tag `android-android`) and to the workflow run
(Actions → “Android APK” → the run → Artifacts).

To install it, open the APK on the device and allow installing apps from that source when Android asks.
Every build is signed with the same key, so newer APKs install over older ones and keep your files.

## Using the app

1. **Open ROM** and pick your game file. The app copies it into its own storage, so the original is never changed.
2. Choose settings:
   - **Settings** opens the same sections as the desktop window: General Options and each of its tabs
     (Pokémon Traits, Starters/Statics, …, Graphics, Misc. Tweaks). Only the sections and options the loaded game
     has are shown, as on the desktop, and options turn on and off together the same way. Long-press an option
     for its tooltip. **Limit Pokémon** opens the desktop's generation dialog.
   - **Load settings file (.rnqs)** and **Load settings string** take settings made with the desktop randomizer
     (or shared by someone else), so you can set things up on a computer and randomize on the phone.
   - **Save settings file** and **Copy settings string** take your settings back to the desktop.
3. Optionally type a seed. Custom Player Graphics are chosen in the Graphics section, as on the desktop.
4. **Randomize and save**, then choose where to save the new game. Afterwards you can save the log.

### Differences from the desktop version

- Generation 7 games can't be opened.
- The settings screens are drawn by the app (Android controls in place of the desktop's), one section per
  screen, so the layout differs; the options and how they depend on each other are the desktop window's.
  Things the desktop window does outside the settings (presets, the update check, theme) aren't in the app.
- 3DS games are saved as a single file. Saving as a LayeredFS folder and applying game updates aren't available.
- 3DS games need a lot of memory. On devices that give apps less memory, they may fail to load or randomize.
- Custom Player Graphics: one Generation 2 pack (Giygas) comes out slightly different. The desktop version
  changes a few of its pixels when it combines images (Java's image drawing dithers colors); the app keeps
  them as drawn. All other packs give the same bytes as the desktop version.

## How it works

The app is a compatibility layer around the original program, not a rewrite. The randomizer itself
(ROM reading and writing, all randomizers, settings, logs, Custom Player Graphics) is the desktop project's
own code in `utils`, `romio` and `random`, compiled for Android when the app is built.

| Folder | What it is |
|---|---|
| `compat` | Stand-ins for the desktop Java APIs that Android doesn't have and that the randomizer uses: `java.awt` images (`BufferedImage`, `IndexColorModel`, …), `javax.imageio` (a PNG reader and writer that keeps palettes), Swing (the controls as plain models that keep Swing's states and fire its events in the same order, with nothing drawn) with a `FormLoader` that builds the GUI's IntelliJ `.form` files, and two exception classes. |
| `core` | Builds the desktop source folders for Android. At build time the sources are copied with only mechanical changes: imports of the desktop-only APIs point to `compat`; Generation 7 is left out; the GUI classes get one line that builds their `.form` layout with `FormLoader` (what IntelliJ's form compiler adds on the desktop); the Windows-only Lunar Compress wrapper is replaced (the randomizer already uses its Java compressor on other systems). |
| `corelint` | Only for checking: compiles the same core sources as an Android library so Android Lint can check every Java API call against Android 8.0 (lint doesn't do that for plain Java modules). Not part of the APK. |
| `app` | The Android front end. It opens ROMs with `RomOpener`, runs `GameRandomizer`, and moves files in and out through Android's file picker. For settings it runs the desktop `RandomizerGUI` itself (`GuiHost`): `romLoaded()` sets up the sections for the game, its own listeners handle every click, `createSettingsFromState()` gives the settings, and `restoreStateFromSettings()` loads settings files and strings. `SwingViews` draws the GUI's controls as Android views, section by section, so new options in the desktop window show up in the app without changes here. |

The desktop project needed only small changes for this, and they keep the desktop version working the same:

- The few places that used Java 21+ syntax or library methods (`_` in lambdas, `switch` patterns,
  `List.getFirst()`, `Math.clamp`) use their Java 17 equivalents, which Android supports.
- A few Java library calls that are missing on older Android versions use long-standing equivalents
  (`Scanner(..., "UTF-8")`, `collect(Collectors.toList())`). `Random.nextInt/nextDouble(origin, bound)`
  go through `RandomSource` helpers with the JDK's own algorithm, so a seed gives the same game as before.
- The `data` folder can be moved with the `uprfvx.dataDirectory` system property (default: `data`, as before).
- The GUI classes avoid the same few newer APIs (unnamed `_` variables, `Stream.toList()`, `Charset` overloads).
- Finding Custom Player Graphics packs moved from the Swing class `CPGSelection` to `CPGPacks`, so the
  command line version and the app can use it without the GUI.

### Tests

The Android workflow (`.github/workflows/android.yml`) runs:

- the desktop project's unit tests (`./gradlew test` in the root folder),
- `compat` tests that compare the stand-ins with the real `java.awt`/`javax.imageio`, using every PNG in the
  randomizer's resources (type, palette, raster layout, every pixel, and the color matching used when
  drawing into indexed images), and with real Swing (states and event order of check boxes, radio button
  groups, combo boxes, sliders and spinners),
- the desktop unit tests that don't need ROM files, run against the Android build of the core,
- Android Lint, checking the app and core for APIs newer than the minimum Android version (8.0) and for
  Java APIs missing on Android,
- on-device tests in Android emulators, on Android 8.0 (the oldest supported) and Android 15
  (`app/src/androidTest`): the data folder, custom names, every Custom Player Graphics pack (its ROM data
  is compared with the desktop JVM's), the desktop settings window for each generation (no
  errors, every option clickable, settings strings that load back the same), ROM detection, the GUI strings,
  and opening every settings section.

The APK is only published as a release when all of these pass.

## Building it yourself

You need JDK 17 and the Android SDK (Android Studio includes both). Then, in this folder:

```
./gradlew :app:assembleRelease
```

The APK is in `app/build/outputs/apk/release/`. To also run the tests, add `:compat:test :core:test`
(and `:app:connectedDebugAndroidTest` with a device or emulator connected);
the core tests need a JDK 23 installed (Gradle finds it, or point to it with
`-Porg.gradle.java.installations.paths=/path/to/jdk23`).

The signing key `upr-fvx-android.keystore` is in the repository on purpose, so that every build can be
installed over the previous one. Because it is public, the signature says nothing about who built an APK.
