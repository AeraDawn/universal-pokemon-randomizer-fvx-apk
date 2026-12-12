---
name: Android App
---
There is an Android version of the Randomizer, which runs on phones and tablets (Android 8.0 or newer).
It uses the same randomization code as the desktop version and supports **Generations 1 to 6**.
Generation 7 games (Sun, Moon, Ultra Sun and Ultra Moon) are not supported in the Android version.

## Getting the app

The APK is built automatically from the `android` branch of the repository. Download the newest one from the
"Android APK" pre-release on the repository's Releases page, open it on your device, and allow installing apps
from that source when Android asks.

## Randomizing a game

1. Tap **Open ROM** and choose your game file. The app works on its own copy, so your file is not changed.
2. Choose your settings. You can:
    - set them in the app: **Settings** lists the same sections as the desktop window (General Options and each tab),
      showing only those that apply to your game; tap one to change its options,
    - load a settings file (`.rnqs`) or a settings string made with the desktop Randomizer, or
    - save your settings as a file or copy them as a settings string, to use them on the desktop.
3. Optionally enter a seed. [Custom Player Graphics](cpgs.html) are in the Graphics section.
4. Tap **Randomize and save** and choose where to save the randomized game. You can save the log afterwards.

## Differences from the desktop version

- The settings have the same options as the desktop window, but each section is its own screen.
  Long-press an option to see its tooltip. Presets and themes are not available.
- 3DS games are saved as a single file; saving as a LayeredFS folder and applying game updates are not available.
- 3DS games need a lot of memory ([see here](3ds_games.html)), and may not work on devices that give apps
  less memory.

More technical details are in `android/README.md` in the repository.
