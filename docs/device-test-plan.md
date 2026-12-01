# Device test plan

Nothing in BlobFit has been checked on a physical keypad phone yet. The JVM tests and screenshots prove the logic and the drawing, not the keys, the speaker, the vibration motor or the alarm. This plan is the first real run. It needs the Android shell (`app/`) built as an APK.

## Phones

| Phone | Screen | Why it matters |
| --- | --- | --- |
| Qin F21 Pro | 2.8" 480 x 640, touch | Main target. Long Back opens recent apps. Call key. |
| Dumber Mini | small, keys only | No touch at all: every flow must work with keys. |
| Sidephone SP-01 | small, keys | Different key codes and a quieter speaker. |

Record for each phone: Android version, screen size in dp, and the key codes of OK, Call, Back, `*`, `#`, 0 to 9 and the D-pad (log them from a debug build).

## How to run

1. Fresh install, phone language German, then repeat once in English.
2. Volume at a normal level, vibration on, battery saver off. Then once with battery saver on.
3. Mark each row pass, fail or n/a, with a note and a photo for anything that looks wrong.

## 1. Keys

- [ ] Every key does what the review page says on Home, Set, Rest, Picker, Settings and Stats.
- [ ] Call does the same as OK on every screen.
- [ ] Short Back is one step back everywhere. Long Back on the Qin does not leave a workout in a broken state.
- [ ] Holding a key does not repeat an action it should not repeat (logging a set, deleting).
- [ ] Multi-tap name entry: 2 2 gives B, the cursor timeout feels right, # clears only on the second press.
- [ ] T9 search: BENCH via 2 3 6 2 4, BANK finds Bankdrücken in German.

## 2. Touch (Qin only)

- [ ] Tapping the blob or the gym scene does nothing.
- [ ] The OK line at the bottom of Set and Rest logs the set or skips rest.
- [ ] List rows, steppers and confirm rows react to a tap; nothing is too small to hit.
- [ ] A phone in a pocket with the screen on for 2 minutes logs no sets.

## 3. Screen

- [ ] The 120 x 160 buffer scales to whole pixels, no blur, no cut edges.
- [ ] Text is readable at arm's length in a bright gym and in a dark room.
- [ ] The longest German texts (safety note, how-to cues, routine names) are not cut off.

## 4. Rest timer and alarm

- [ ] Rest ends with the double buzz and the rest over sound with the app open.
- [ ] Same with the screen off, after 3 minutes, and after 10 minutes.
- [ ] Same with another app in front, and with battery saver on.
- [ ] Skipping rest cancels the alarm: no buzz later.
- [ ] Finishing the workout during rest cancels the alarm.

## 5. Sound and vibration

- [ ] Only one sound at a time: a PR or trophy replaces the set sound and is not cut off.
- [ ] Sound off in Settings silences everything, vibration still works.
- [ ] Phone on silent: no sound, vibration follows the phone setting.
- [ ] Superset switch gives the short buzz only.

## 6. Data

- [ ] Export writes a JSON and a CSV the phone's file manager can find. The status line says so.
- [ ] Restore asks first, Cancel is preselected. A real backup restores everything.
- [ ] Restoring a text file shows "not a BlobFit backup" and changes nothing.
- [ ] Kill the app during a workout (swipe away, then reboot): the workout and the key counter are still there.
- [ ] Phone date or time zone changed: weeks, night mode and the early and late trophies still make sense.

## 7. Battery and speed

- [ ] Idle on Settings or Stats for 10 minutes: the app does not keep redrawing (check battery stats).
- [ ] Home opens in under 1 second after a cold start.
- [ ] A full workout of 20 sets costs under 3 % battery.

## 8. Store and privacy

- [ ] The APK has no internet permission (`aapt dump permissions`).
- [ ] The installed size is noted for the store page.
- [ ] The store screenshots match what the phone shows.

## After the run

File every fail with phone, steps, expected and actual. Update the review page and README where a claim turned out wrong, and remove "untested on a phone" only for the items that passed.
