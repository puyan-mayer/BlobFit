<p align="center"><img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="100%" alt="BlobFit, T9 Gym Buddy. A pixel blob grows from an egg into a strong adult holding a barbell."></p>

# BlobFit

A free gym tracker for **Android phones with a number keypad**, like the Qin F21 Pro, the Dumber Mini and the Sidephone SP-01. You log a set with one key, and a small pixel blob grows with your training.

BlobFit has no internet permission. There is no account, no ads and no tracking. Your workouts stay on your phone.

[Deutsche Anleitung](README.de.md) · [Website](https://puyan.de/blobfit/) · [Build it yourself](docs/development.md)

> **Status:** version 1.0.0 is feature complete and runs on the Android emulator. It has not been tested on a real keypad phone yet, so there is no download yet.

<table>
<tr>
<td><img src="docs/images/home-adult.png" width="200" alt="Home screen with the blob and the button Start Push"></td>
<td><img src="docs/images/set.png" width="200" alt="Set screen: bench press, 50 kg, 8 reps"></td>
<td><img src="docs/images/rest.png" width="200" alt="Rest timer at 1:35 with the next set below"></td>
<td><img src="docs/images/summary-pr.png" width="200" alt="New personal record: bench press, 50 kg x 8"></td>
</tr>
<tr>
<td align="center">Start</td>
<td align="center">Log a set</td>
<td align="center">Rest</td>
<td align="center">New record</td>
</tr>
</table>

## What it does

- **One key per set.** Weight and reps are filled in from last time. Press OK and the set is saved.
- **It tells you when to add weight.** Reach your goal on all sets, and the next workout suggests more.
- **Rest timer** after every set, with sound and vibration. Supersets rest after the round.
- **90 exercises** with a short how-to and an animation. Your own exercises work too.
- **Search by keypad.** Type `2 3 6` and you find BENCH PRESS.
- **Workout plans:** Full Body 3x, Push/Pull/Legs, your own plan, or a free workout.
- **Weekly goals, no daily streaks.** Rest days are part of training.
- **Records, levels and 49 trophies.** Minimal mode hides the playful extras.
- **Backup** as a file, plus a table (CSV) for your computer.
- **English and German.**

## Your first workout

1. **Set it up.** Name your blob, pick a weekly goal (2 to 6 workouts) and a plan. Full Body 3x is best to start with. The language follows your phone, you can change it in the settings.
2. **Fit the plan to your gym.** Open a day and swap the exercises your gym does not have.
3. **Press OK** on the home screen to start.
4. **Do your set, then press OK.** If you lifted something else, change the numbers first: ← → switches between weight and reps, ↑ ↓ changes the value, or type it in.
5. **Rest.** The timer starts by itself. OK skips it, ← → changes it by 15 seconds.
6. **Finish.** Press `*` and choose Finish workout, or press `9` in that menu.

Your first set hatches the egg.

## Keys

| Key | Home | Set | Rest | Exercise list |
|---|---|---|---|---|
| **OK** or **Call** | start or continue | save the set | skip | pick |
| **↑ ↓** | | change the value | | move |
| **← →** | free workout, next plan day | weight or reps | 15 seconds less or more | change the group |
| **0 to 9** | `0` pokes the blob | type the value | | `2` to `9` search |
| **`*`** or **left soft key** | settings | workout menu | workout menu | clear the search |
| **`#`** | stats | decimal point | | how-to |
| **Back** or **right soft key** | close the app | delete a digit, or go home | undo the last set | delete a letter, or go back |

The bar at the bottom of the screen always shows what the main keys do. Touch works too if your phone has it, but you never need it.

<table>
<tr>
<td><img src="docs/images/picker-t9.png" width="200" alt="Exercise search with the keys 2 and 6"></td>
<td><img src="docs/images/howto-lat-pulldown.png" width="200" alt="How-to page for the lat pulldown"></td>
<td><img src="docs/images/stats.png" width="200" alt="Stats with level, weekly streak and the last 12 weeks"></td>
</tr>
<tr>
<td align="center">Search</td>
<td align="center">How-to</td>
<td align="center">Stats</td>
</tr>
</table>

## How the blob grows

<p>
<img src="docs/images/egg-hatch.gif" width="200" alt="The egg hatches">
<img src="docs/images/demo-press.gif" width="200" alt="The blob presses a barbell overhead">
<img src="docs/images/strong-blob.gif" width="200" alt="A strong adult blob flexes">
</p>

| Stage | When |
|---|---|
| Egg | at the start |
| Baby | first set |
| Kid | 4 workouts |
| Teen | 12 workouts |
| Adult | 30 workouts |

Its shape depends on what you trained in the last 8 weeks: Balanced, Push, Pull, Legs or Cardio. There are also four secret forms. The blob never gets sick and never shrinks back, even after a long break.

## Your data

Everything is stored only on your phone. In the settings, **Export data** saves two files:

- `blobfit-<date>.json`: the backup. You can load it again with **Restore backup**.
- `blobfit-<date>.csv`: a table with every set, for example for Excel.

They are in the folder `Download/BlobFit`. On Android 8 and 9 they are in the app's own folder instead, so copy them before you uninstall the app. Uninstalling deletes everything else.

BlobFit needs two permissions: vibration, and exact alarms for the rest timer. More in the [privacy policy](PRIVACY.md).

## Build it yourself

You need JDK 17 or 21 and the Android SDK 35.

```sh
./gradlew :app:assembleDebug
```

Tests, screenshots, the emulator setup and the structure of the code are in [docs/development.md](docs/development.md).

| Folder | Content |
|---|---|
| `core/` | the whole app logic, drawing and screens in plain Kotlin |
| `app/` | the thin Android part: keys, sound, vibration, alarms, files |
| `data/` | the exercise library |
| `tools/` | scripts for the exercise catalog, the gym equipment and the sounds |
| `docs/` | development guide, device test plan, images |
| `fastlane/` | store texts and images |

## Feedback

Found a bug, or have an idea? [Open an issue](https://github.com/puyan-mayer/BlobFit/issues) or write to hi@puyan.de. For bugs, please add your phone model and the version from Settings, About.

## Licence

The code is under the [GNU GPL 3.0 or later](LICENSE). You may use, change and share it under the same licence.

The blob, the gym equipment, the animations, the sounds, the logo and the name BlobFit are **not** included. They are © Leuchtturm Entertainment, all rights reserved. If you publish your own version, replace them. The list is in [ASSETS.md](ASSETS.md).

BlobFit is a training log, not medical advice. Start light and stop if something hurts.
