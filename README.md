# BlobFit

**T9 Gym Buddy.** A workout logbook for keypad phones, with a small blob that grows as you train.

BlobFit is made for phones like the Qin F21 Pro, the Dumber Mini and the Sidephone SP-01: a small screen, a D-pad, OK, `*`, `#` and the number keys. Everything works with keys alone. Touch works too, but only on the things that look like buttons.

- No internet permission, no accounts, no ads, no tracking. Your data stays on the phone.
- Log a set with one key. Rest timer with vibration.
- Routines, free workouts, supersets and your own exercises.
- T9 search for exercises (type `2-3-6` for BENCH).
- A blob that hatches, grows and changes shape with what you train. Or switch to minimal mode.
- Backup and restore as a JSON file, plus a CSV export.
- English and German.

## Layout

| Folder | What is in it |
| --- | --- |
| `core/` | The whole app logic, drawing and screens in plain Kotlin. No Android needed. It draws into a 120 x 160 pixel buffer that the app scales up. |
| `app/` | The thin Android shell: input, sound, vibration, alarms, files. |
| `data/` | The exercise library source. |
| `tools/` | Python scripts that generate the catalog, the equipment scenes and the sound kit. |
| `fastlane/` | Store texts and images for Google Play. |

Inside `core`, the files you touch most:

- `Screens.kt` and `Setup.kt`: every screen. Each one is a `Screen` with `key()`, `render()` and optional `tapRow()`.
- `App.kt`: navigation, the workout session, sounds and the `Platform` interface the Android shell implements.
- `Data.kt` and `Backup.kt`: storage and the backup format.
- `Strings.kt`: every text in English and German.
- `Rules.kt`: the numbers that decide behaviour (night hours, welcome back, recovery).
- `Gfx.kt`: the palette. Colors are only defined there.

## Build and test

You need JDK 17. The core builds without the Android SDK:

```sh
./gradlew -PcoreOnly :core:test      # unit, flow and text-fit tests
./gradlew -PcoreOnly :core:screens   # renders every screen to core/build/screens
```

The screenshot task writes PNGs for English and German (prefix `de-`), which is the quickest way to review a change.

The version lives in `gradle.properties` (`blobfit.versionName`, `blobfit.versionCode`). Core and the APK both read it from there.

### Run the app in Android Studio

Open the project root in Android Studio (Gradle JDK 17 or 21). Gradle sync downloads the Android Gradle plugin and SDK 35. Pick an emulator and press Run. A good stand-in for a keypad phone: 480x640 screen, about 2.8 inch, hardware keyboard on, D-pad navigation. The emulator keys map like this: arrows and D-pad move, Enter is OK, Esc or Backspace is Back, `*` (or F1/soft left) is the left soft key, `#` opens stats, digits are digits.

The app module is a thin shell (`app/src/main/kotlin/app/blobfit`): one Activity that draws the core's 120x160 frame at a whole-number scale, maps keys and taps, and implements `Platform` (SoundPool, vibration, exact rest alarm, backups to Downloads/BlobFit). Data is a single JSON file written atomically by `FileStore` in the core.

Compiler warnings fail the build, and `HygieneTest` keeps colors in the palette and the source free of TODOs.

## Backups

`Backup.VERSION` is the format version written into every export. When the format changes, raise it and add one migration step in `Backup.kt`. Old backups then still restore. A backup from a newer version is refused with a clear message, and a failed restore changes nothing.

## Status

The core is feature complete and tested on the JVM. The Android shell builds and launches on a 480x640 API 34 emulator; testing on a real keypad phone is still open, see [docs/device-test-plan.md](docs/device-test-plan.md). Nothing has been verified on a physical keypad phone yet.

## License

The code is licensed under the GNU General Public License v3.0 or later (GPL-3.0-or-later), see [LICENSE](LICENSE).

The blob art, the equipment art, the animations, the sounds, the logo and the name BlobFit are not covered by the GPL. They are all rights reserved by Leuchtturm Entertainment. See [ASSETS.md](ASSETS.md) for the list of files.

See [PRIVACY.md](PRIVACY.md) for the privacy policy.
