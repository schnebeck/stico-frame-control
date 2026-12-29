# Handbuch zu Stico Frame Control

Was die App kann und was sie braucht, steht in der [README](../README.de.md). Dieses Handbuch
beschreibt Einrichten, Bedienen und Bauen. Das Gegenstück auf dem Tablet hat ein eigenes
[Handbuch](https://github.com/schnebeck/stico-photo-frame/blob/main/docs/handbuch.md).

## Einrichten

Schritt für Schritt und mit Bildern erklärt das die [Anleitung zum
Einrichten](https://github.com/schnebeck/stico-photo-frame/blob/main/docs/einrichtung/handy.md). Kurz gefasst:

Auf dem Rahmen *Einstellungen → Teilnehmer → Teilnehmer einladen* öffnen und den QR-Code mit Stico Frame Control
scannen. Jede Person bekommt einen eigenen Zugang, der nur zu ihrem Ordner führt. Was die Nextcloud dafür braucht und
was Teilnehmer und Verwalter dürfen, steht im Handbuch des Rahmens unter [*Teilnehmer und Stico Frame
Control*](https://github.com/schnebeck/stico-photo-frame/blob/main/docs/handbuch.md#teilnehmer-und-stico-frame-control).

Handy und Rahmen tragen dieselbe Versionsnummer.

## Was der Rahmen gerade macht

Das Bild oben auf der Startseite steht für den Rahmen zu Hause. Läuft er, zeigt es, was du zuletzt auf ihn gebracht
hast. Sonst nennt es den Grund, warum dort gerade nichts zu sehen ist:

| Anzeige | Bedeutung |
| --- | --- |
| An, mit grünem Punkt | Der Rahmen läuft und hat gerade geantwortet. |
| Im Ruhezustand | Der Bildschirm ist dunkel, der Rahmen nimmt aber Aufträge an. |
| Ruht bis … Uhr | Der Bildschirm ist über Nacht aus. |
| Aus | Der Bildschirm ist ausgeschaltet, oder eine andere App liegt vor dem Rahmen. |
| Keine Antwort | Der Rahmen meldet sich nicht. Vermutlich fehlt ihm Strom oder WLAN. |

Ob der Rahmen läuft, fragt die App ihn beim Öffnen und danach alle fünf Minuten. Antwortet er 20 Sekunden lang nicht,
erscheint *Keine Antwort*; danach fragt sie öfter nach. Steht kein Zustand im Bild, weiß die App es nicht sicher: Sie
wartet noch auf die Antwort, erreicht die Nextcloud nicht, oder dem Rahmen fehlt Client Push. Dann sieht er nur alle 30
Minuten nach und könnte gar nicht rechtzeitig antworten.

## Fotos und Videos schicken

In der App *Fotos oder Videos aussuchen* antippen, oder in der Galerie etwas teilen und dort *Auf den Fotorahmen*
wählen. Vor dem Senden verkleinert die App das Foto auf höchstens 2560 Pixel. Aufnahmedatum und Bildtext
bleiben erhalten, Standort und Angaben zur Kamera nicht. Ohne Netz warten die Fotos und gehen später von
selbst hinaus.

Von einem **Video** kommt höchstens die erste Minute an. Die App rechnet es vorher klein, auf 720 Pixel an der kurzen
Seite. Das dauert je nach Handy so lange wie das Video selbst, auf dem Bildschirm steht, wie weit sie ist. Aufnahmeort
und Angaben zur Kamera fallen auch hier weg, der Ton bleibt erhalten. Der Rahmen spielt das Video trotzdem stumm. Den
Ton schaltet dort jemand mit einem Tipp ein, vom Handy aus geht das nicht.

Sind Videos am Rahmen abgeschaltet, heißt der Knopf *Fotos aussuchen*, und die App bietet keine Videos an.

## Notizen schreiben

*Notiz schreiben* schickt einen Text mit höchstens 300 Zeichen auf den Rahmen. Dort bleibt er stehen, bis
jemand auf den Bildschirm tippt. Unter *Deine Notizen* steht bei jeder Notiz, wie weit sie ist:

| Zeile | Bedeutung |
| --- | --- |
| Unterwegs zum Rahmen | Der Rahmen hat die Notiz noch nicht abgeholt. |
| Auf dem Rahmen seit …, noch nicht gelesen | Der Rahmen hat sie, bestätigt hat sie niemand. |
| Gelesen: … | Jemand hat sie zu dieser Uhrzeit mit einem Tipp bestätigt. |

Die Zeilen ändern sich, solange die App offen ist. Eine Benachrichtigung schickt sie nicht. Jede Person sieht
nur ihre eigenen Notizen, auch Verwalter.

*Noch einmal zeigen* holt eine gelesene Notiz für 45 Sekunden auf den Rahmen zurück. Niemand muss sie dort ein zweites Mal
bestätigen. Der Knopf fehlt, solange auf dem Rahmen eine ältere Fassung der App läuft.

Die neueste Notiz steht oben. Zu sehen sind zuerst drei, *Alle … Notizen zeigen* öffnet die ganze Liste. Sie wächst
nicht endlos: Das Handy zeigt die ungelesenen, höchstens zehn, und die letzten 20 gelesenen. Auf dem Rahmen bleiben
gelesene Notizen ein Jahr. Dort klebt im Kalender an jedem Tag mit einer Notiz ein kleiner gelber Zettel. Fotos und
Videos bleiben, bis jemand sie löscht.

## Fotos verwalten

Unter *Alle Fotos* sehen Verwalter den Bestand des Rahmens nach Ordnern, dazu *Lieblingsfotos*, *Ausgeblendet*
und *Gelöscht*. *Auswählen* oder langes Drücken nimmt mehrere Fotos auf einmal, höchstens 100.

- **Lieblingsfotos**: Ein Herz ist eine Markierung an der Stelle, an der das Foto liegt. Es entsteht keine
  Kopie.
- **Ausgeblendet**: Die Diashow lässt diese Fotos aus. In der Nextcloud bleiben sie unverändert.
- **Gelöscht**: Löschen lassen sich nur Fotos, die Teilnehmer geschickt haben. Sie verschwinden vom Rahmen
  und aus der Nextcloud und liegen dort im Papierkorb. Solange er sie aufhebt, holt der Rahmen sie
  zurück. Die Liste nennt die Fotos, die ein Verwalter gelöscht hat; was Teilnehmer selbst löschen, steht
  nicht darin.

Fotos aus den Ordnern des Kontos lassen sich ausblenden, aber nicht löschen, denn diese Ordner liest der
Rahmen nur.

Hat der Rahmen mehr als 5.000 Fotos, nennt die Liste von sehr großen Ordnern nur die neuesten. Lieblingsfotos, ausgeblendete
Fotos und die von Teilnehmern stehen immer darin. In der Diashow laufen auch die übrigen.

## Ordner wählen

Unter *Ordner* legen Verwalter fest, welcher Ordner gerade läuft und welche Ordner der Nextcloud zur Diashow gehören.
Mit *Lieblingsfotos* laufen nur die Fotos mit Herz.

*Unterordner einbeziehen* nimmt bei einem Ordner auch alles darunter dazu, zum Beispiel ein Archiv nach Jahren. Der
Schalter steht bei jedem Ordner und beim Hinzunehmen eines weiteren. Er erscheint, wenn auf dem Rahmen mindestens die
Version 1.3.0 läuft. Welche Fotos dann mitlaufen, beschreibt das [Handbuch des
Rahmens](https://github.com/schnebeck/stico-photo-frame/blob/main/docs/handbuch.md#unterordner).

## Wenn der Rahmen nicht antwortet

Oben auf der Seite steht, warum gerade nichts sofort erscheint:

- **Der Rahmen ruht**: Nachts bleibt er dunkel. Die Zeile nennt die Uhrzeit, bis zu der er ruht. Was
  nachts geschickt wird, läuft am Morgen in der Diashow, und Notizen stehen dann auf dem Bildschirm.
- **Client Push fehlt**, **antwortet nicht** oder **meldet keine Änderungen**: Die App der Nextcloud, die den
  Rahmen benachrichtigt, arbeitet nicht. Fotos und Notizen kommen dann erst mit dem nächsten Abgleich an,
  und sofort zeigen geht nicht. Was zu tun ist, steht am Rahmen unter *Einstellungen → Teilnehmer*.

Was Verwalter in dieser Zeit ändern, liegt in der Nextcloud, bis der Rahmen es abholt. Schalter und
Regler bleiben auf der neuen Stellung, und unten steht „Wartet auf den Rahmen“, auch wenn die App
zwischendurch geschlossen war.

## Daten auf dem Handy

Die Einladungen liegen verschlüsselt auf dem Handy, der Schlüssel im Schlüsselspeicher von Android. Die
App spricht nur mit der Nextcloud des Rahmens. Geht das Handy verloren, wird es am Rahmen unter
*Einstellungen → Teilnehmer* ausgeschlossen.

Ein Tipp auf den Namen des Rahmens und dann auf *Über diese App* zeigt Version, Lizenzen und die
[Datenschutzerklärung](https://github.com/schnebeck/stico-core/blob/main/docs/privacy/de.md).

## Bauen

Nötig sind ein JDK ab Version 17 und das Android-SDK mit der Plattform 37. Was die App mit dem Rahmen teilt, liegt in
der Bibliothek [`stico-core`](https://github.com/schnebeck/stico-core). Sie ist als Git-Submodul im Ordner `core`
eingebunden:

```sh
git clone --recurse-submodules https://github.com/schnebeck/stico-frame-control.git
cd stico-frame-control
./gradlew testDebugUnitTest assembleDebug   # Tests und Testfassung
./gradlew assembleRelease                   # verkleinerte Fassung für das Gerät
python3 core/tools/check_l10n.py            # Rechtschreibung der Umlaute und Zeichensatz
adb install -r companion/build/outputs/apk/release/stico-frame-control-*-release.apk
```

Wer an der Bibliothek arbeitet, baut mit einer Arbeitskopie an anderer Stelle:

```sh
./gradlew -Pphotoframe.core=../stico-core testDebugUnitTest
```

Die Versionsnummer steht in `companion/build.gradle.kts` und ist dieselbe wie die des Rahmens.

## Signatur und Updates

Android spielt ein Update nur ein, wenn es mit demselben Schlüssel signiert ist wie die installierte App.

- Die [Pakete zum Herunterladen](https://github.com/schnebeck/stico-frame-control/releases) sind mit dem Schlüssel des
  Projekts signiert. Der SHA-256-Fingerabdruck seines Zertifikats lautet
  `B1:DE:51:CF:2B:3F:B4:C0:0D:76:E9:CA:9E:E0:E4:2D:5C:C2:79:29:C7:6B:F9:96:B3:8C:A3:39:18:5D:EC:CC`. Prüfen lässt er
  sich mit `apksigner verify --print-certs <Paket>`.
- Selbst gebaute Pakete sind mit dem Debug-Schlüssel des Rechners signiert, auf dem sie entstanden sind.

Wer vom einen zum anderen wechselt, muss die App vorher deinstallieren und braucht danach eine neue Einladung. Den alten
Zugang schließt man am Rahmen unter *Einstellungen → Teilnehmer* aus. Die geschickten Fotos können dabei bleiben.

## Aufbau

| Paket | Inhalt |
| --- | --- |
| `data` | Verbindung zum Rahmen, Einladungen, wartende Fotos und Notizen, Vorschaubilder |
| `ui/pairing` | Einladung scannen |
| `ui/send` | Fotos schicken |
| `ui/frame` | Startseite, eigene Fotos, Notizen, Seiten zeigen |
| `ui/manage` | Fotos, Ordner, Einstellungen und Einladungen für Verwalter |

Die Gründe für die Gestaltung stehen im [Bedienkonzept](bedienkonzept.md).

## Lizenz

GNU General Public License, Version 3 oder neuer, siehe [`COPYING`](../COPYING).
