# Rahmen-Begleiter

Schickt Fotos vom Handy auf einen Fotorahmen für Nextcloud (Projekt `photo-frame`) und bedient ihn aus der
Ferne. Alles läuft über die Nextcloud des Rahmens, ohne VPN, ohne Google-Dienste und ohne weiteren
Server.

- Android 7.0 (API 24) oder neuer
- Fotos aussuchen oder aus der Galerie teilen, auch ohne Netz
- eigene Fotos, Überblick, Wetter, Nachrichten oder Spruch des Tages sofort auf dem Rahmen zeigen
- Notizen auf den Rahmen schicken und sehen, wann sie gelesen wurden
- für Verwalter: Lieblingsfotos, ausgeblendete und gelöschte Fotos, Ordner und Einstellungen
- mehrere Rahmen auf einem Handy
- Deutsch und Englisch, je nach Sprache des Geräts

## Einrichten

Auf dem Rahmen *Einstellungen → Teilnehmer → Teilnehmer einladen* öffnen und den QR-Code mit dem
Rahmen-Begleiter scannen. Jede Person bekommt einen eigenen Zugang, der nur zu ihrem Ordner führt. Was
die Nextcloud dafür braucht und was Teilnehmer und Verwalter dürfen, steht in der README des Rahmens
unter *Teilnehmer und der Rahmen-Begleiter*.

Handy und Rahmen tragen dieselbe Versionsnummer.

## Fotos schicken

Im Rahmen-Begleiter *Fotos aussuchen* antippen oder ein Foto in der Galerie mit dem Rahmen-Begleiter
teilen. Vor dem Senden verkleinert die App das Foto auf höchstens 2560 Pixel. Aufnahmedatum und Bildtext
bleiben erhalten, Standort und Angaben zur Kamera nicht. Ohne Netz warten die Fotos und gehen später von
selbst hinaus.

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

## Fotos verwalten

Unter *Alle Fotos* sehen Verwalter den Bestand des Rahmens nach Ordnern, dazu *Favoriten*, *Ausgeblendet*
und *Gelöscht*. *Auswählen* oder langes Drücken nimmt mehrere Fotos auf einmal, höchstens 100.

- **Favoriten**: Ein Herz ist eine Markierung an der Stelle, an der das Foto liegt. Es entsteht keine
  Kopie.
- **Ausgeblendet**: Die Diashow lässt diese Fotos aus. In der Nextcloud bleiben sie unverändert.
- **Gelöscht**: Löschen lassen sich nur Fotos, die Teilnehmer geschickt haben. Sie verschwinden vom Rahmen
  und aus der Nextcloud und liegen dort im Papierkorb. Solange er sie aufhebt, holt der Rahmen sie
  zurück. Die Liste nennt die Fotos, die ein Verwalter gelöscht hat; was Teilnehmer selbst löschen, steht
  nicht darin.

Fotos aus den Ordnern des Kontos lassen sich ausblenden, aber nicht löschen, denn diese Ordner liest der
Rahmen nur.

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

## Bauen

Nötig sind ein JDK ab Version 17 und das Android-SDK mit der Plattform 37. Was die App mit dem Rahmen
teilt, liegt in der Bibliothek `photo-frame-core`. Sie ist als Git-Submodul im Ordner `core` eingebunden:

```sh
git submodule update --init                 # holt die Bibliothek
./gradlew testDebugUnitTest assembleDebug   # Tests und Testfassung
./gradlew assembleRelease                   # verkleinerte Fassung für das Gerät
python3 core/tools/check_l10n.py            # Rechtschreibung der Umlaute und Zeichensatz
adb install -r companion/build/outputs/apk/release/companion-release.apk
```

Wer an der Bibliothek arbeitet, baut mit einer Arbeitskopie an anderer Stelle:

```sh
./gradlew -Pphotoframe.core=../photo-frame-core testDebugUnitTest
```

Die Versionsnummer steht in `companion/build.gradle.kts` und ist dieselbe wie die des Rahmens.

Die Release-Fassung ist mit dem Debug-Schlüssel des Rechners signiert, auf dem sie gebaut wurde.
Ein Update lässt sich nur mit demselben Schlüssel installieren. Vor einer Veröffentlichung gehört ein
eigener Schlüssel in `companion/build.gradle.kts`.

## Aufbau

| Paket | Inhalt |
| --- | --- |
| `data` | Verbindung zum Rahmen, Einladungen, wartende Fotos und Notizen, Vorschaubilder |
| `ui/pairing` | Einladung scannen |
| `ui/send` | Fotos schicken |
| `ui/frame` | Startseite, eigene Fotos, Notizen, Seiten zeigen |
| `ui/manage` | Fotos, Ordner, Einstellungen und Einladungen für Verwalter |

Die Gründe für die Gestaltung stehen im [Bedienkonzept](docs/bedienkonzept.md).

## Lizenz

GNU General Public License, Version 3 oder neuer, siehe `COPYING`.
