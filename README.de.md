<p align="center"><img src="fastlane/metadata/android/de-DE/images/featureGraphic.png" width="100%" alt="BlobFit, T9 Gym Buddy. Ein Pixel-Blob wächst vom Ei zum starken Erwachsenen mit Langhantel."></p>

# BlobFit

Ein kostenloser Gym-Tracker für **Android-Handys mit Zifferntasten**, zum Beispiel Qin F21 Pro, Dumber Mini und Sidephone SP-01. Du trägst einen Satz mit einer Taste ein, und ein kleiner Pixel-Blob wächst mit deinem Training.

BlobFit hat keine Internetberechtigung. Es gibt kein Konto, keine Werbung und kein Tracking. Deine Trainings bleiben auf deinem Handy.

[English](README.md) · [Website](https://puyan.de/blobfit/de/) · [Selbst bauen (Englisch)](docs/development.md)

> **Stand:** Version 1.0.0 hat alle geplanten Funktionen und läuft im Android-Emulator. Auf einem echten Tastenhandy wurde sie noch nicht getestet, deshalb gibt es noch keinen Download.

<table>
<tr>
<td><img src="docs/images/de-home-adult.png" width="200" alt="Startbildschirm mit Blob und Startknopf"></td>
<td><img src="docs/images/de-set.png" width="200" alt="Satz eintragen: Bankdrücken mit Gewicht und Wiederholungen"></td>
<td><img src="docs/images/de-rest.png" width="200" alt="Pausentimer mit dem nächsten Satz darunter"></td>
<td><img src="docs/images/de-summary-pr.png" width="200" alt="Neuer Rekord beim Bankdrücken"></td>
</tr>
<tr>
<td align="center">Start</td>
<td align="center">Satz eintragen</td>
<td align="center">Pause</td>
<td align="center">Neuer Rekord</td>
</tr>
</table>

## Was die App kann

- **Eine Taste pro Satz.** Gewicht und Wiederholungen stehen vom letzten Mal schon da. Mit OK ist der Satz gespeichert.
- **Sie sagt dir, wann mehr Gewicht dran ist.** Schaffst du dein Ziel in allen Sätzen, schlägt das nächste Training mehr vor.
- **Pausentimer** nach jedem Satz, mit Ton und Vibration. Bei Supersätzen kommt die Pause nach der Runde.
- **90 Übungen** mit kurzer Anleitung und Animation. Eigene Übungen gehen auch.
- **Suche über die Zifferntasten.** Tippe `2 2 6 5` und du findest BANKDRÜCKEN.
- **Trainingspläne:** Ganzkörper 3x, Push/Pull/Legs, ein eigener Plan oder freies Training.
- **Wochenziele statt Tagesserien.** Ruhetage gehören zum Training.
- **Rekorde, Level und 49 Trophäen.** Der Minimal-Modus blendet die verspielten Extras aus.
- **Backup** als Datei, dazu eine Tabelle (CSV) für den Computer.
- **Deutsch und Englisch.**

## Dein erstes Training

1. **Einrichten.** Gib deinem Blob einen Namen und such dir ein Wochenziel (2 bis 6 Trainings) und einen Plan aus. Für den Anfang passt Ganzkörper 3x am besten. Die Sprache kommt von deinem Handy, in den Einstellungen kannst du sie ändern.
2. **Plan an dein Studio anpassen.** Öffne einen Tag und tausche die Übungen, die es bei dir nicht gibt.
3. **OK drücken** auf dem Startbildschirm, dann geht es los.
4. **Satz machen, dann OK.** War es ein anderes Gewicht, ändere vorher die Zahlen: ← → wechselt zwischen Gewicht und Wiederholungen, ↑ ↓ ändert den Wert, oder du tippst ihn ein.
5. **Pause.** Der Timer startet von selbst. OK überspringt ihn, ← → ändert ihn um 15 Sekunden.
6. **Beenden.** Drücke `*` und wähle Training beenden, oder drücke in diesem Menü die `9`.

Beim ersten Satz schlüpft dein Blob aus dem Ei.

## Tasten

| Taste | Start | Satz | Pause | Übungsliste |
|---|---|---|---|---|
| **OK** oder **Anrufen** | starten oder fortsetzen | Satz speichern | überspringen | auswählen |
| **↑ ↓** | | Wert ändern | | bewegen |
| **← →** | freies Training, nächster Plantag | Gewicht oder Wiederholungen | 15 Sekunden weniger oder mehr | Gruppe wechseln |
| **0 bis 9** | `0` stupst den Blob an | Wert eintippen | | `2` bis `9` suchen |
| **`*`** oder **linke Menütaste** | Einstellungen | Trainingsmenü | Trainingsmenü | Suche leeren |
| **`#`** | Statistik | Komma | | Anleitung |
| **Zurück** oder **rechte Menütaste** | App schließen | Ziffer löschen oder zum Start | letzten Satz zurücknehmen | Buchstaben löschen oder zurück |

Die Leiste unten im Bild zeigt immer, was die wichtigsten Tasten tun. Touch geht auch, wenn dein Handy es hat, du brauchst es aber nie.

<table>
<tr>
<td><img src="docs/images/de-picker-t9.png" width="200" alt="Übungssuche über die Zifferntasten"></td>
<td><img src="docs/images/de-howto-lat-pulldown.png" width="200" alt="Anleitung für das Latziehen"></td>
<td><img src="docs/images/de-stats.png" width="200" alt="Statistik mit Level, Wochenserie und den letzten 12 Wochen"></td>
</tr>
<tr>
<td align="center">Suche</td>
<td align="center">Anleitung</td>
<td align="center">Statistik</td>
</tr>
</table>

## So wächst der Blob

<p>
<img src="docs/images/egg-hatch.gif" width="200" alt="Das Ei schlüpft">
<img src="docs/images/demo-press.gif" width="200" alt="Der Blob drückt eine Langhantel über den Kopf">
<img src="docs/images/strong-blob.gif" width="200" alt="Ein starker, erwachsener Blob spannt die Arme an">
</p>

| Stufe | Wann |
|---|---|
| Ei | am Anfang |
| Baby | erster Satz |
| Kind | 4 Trainings |
| Teen | 12 Trainings |
| Erwachsen | 30 Trainings |

Seine Form hängt davon ab, was du in den letzten 8 Wochen trainiert hast: Ausgeglichen, Push, Pull, Beine oder Cardio. Dazu gibt es vier geheime Formen. Der Blob wird nie krank und schrumpft nie, auch nicht nach einer langen Pause.

## Deine Daten

Alles liegt nur auf deinem Handy. In den Einstellungen speichert **Daten exportieren** zwei Dateien:

- `blobfit-<Datum>.json`: das Backup. Mit **Backup laden** holst du es zurück.
- `blobfit-<Datum>.csv`: eine Tabelle mit allen Sätzen, zum Beispiel für Excel.

Sie liegen im Ordner `Download/BlobFit`. Unter Android 8 und 9 liegen sie stattdessen im Ordner der App. Kopiere sie dort heraus, bevor du die App deinstallierst. Beim Deinstallieren wird alles andere gelöscht.

BlobFit braucht zwei Berechtigungen: Vibration und genaue Wecker für den Pausentimer. Mehr steht in der [Datenschutzerklärung](PRIVACY.md#datenschutzerklärung-für-blobfit).

## Feedback

Fehler gefunden oder eine Idee? [Schreib ein Issue](https://github.com/puyan-mayer/BlobFit/issues) oder eine Mail an hi@puyan.de. Bei Fehlern hilft uns dein Handymodell und die Version aus Einstellungen, Über.

## Lizenz

Der Code steht unter der [GNU GPL 3.0 oder neuer](LICENSE). Du darfst ihn unter derselben Lizenz nutzen, ändern und weitergeben.

Der Blob, die Geräte, die Animationen, die Sounds, das Logo und der Name BlobFit gehören **nicht** dazu. Sie sind © Leuchtturm Entertainment, alle Rechte vorbehalten. Wenn du eine eigene Version veröffentlichst, ersetze sie. Die Liste steht in [ASSETS.md](ASSETS.md).

BlobFit ist ein Trainingsbuch, keine medizinische Beratung. Starte leicht und hör auf, wenn etwas wehtut.
