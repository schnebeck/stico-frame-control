<p align="right"><a href="README.md">English</a></p>

# Stico Frame Control

**Fotos, Videos und Notizen vom Handy auf den Rahmen**

Stico steht für **St**ay-**i**n-**co**ntact, also in Kontakt bleiben. Foto aussuchen, abschicken, und schon ist es bei
den Eltern im Wohnzimmer zu sehen: Die App bringt Fotos auf ein Tablet, auf dem der Fotorahmen [Stico Photo
Frame](https://github.com/schnebeck/stico-photo-frame/blob/main/README.de.md) läuft, auf Wunsch mit ein paar Worten
dazu. Kurze Videos gehen genauso. Auch Notizen kommen so auf den Rahmen, und auf dem Handy ist zu sehen, ob sie gelesen
sind.

Alles läuft über die Nextcloud des Rahmens. Ein eigenes Konto braucht man dort nicht, ein VPN oder Google-Dienste auch
nicht.

**20 Tester gesucht:** Beide Apps sollen in den Google Play Store. Wer vorher 14 Tage lang mittesten möchte, findet
alles Nötige im [Aufruf](https://github.com/schnebeck/stico-photo-frame/issues/1).

<table>
  <tr>
    <td align="center" width="25%"><img src="docs/screenshots/de/phone_send.png" width="190" alt="Foto senden"><br><sub><b>Fotos schicken</b><br>aussuchen, Bildtext dazu, abschicken</sub></td>
    <td align="center" width="25%"><img src="docs/screenshots/de/phone_home.png" width="190" alt="Startseite"><br><sub><b>Fernbedienung</b><br>Notizen, Wetter, Nachrichten auf den Rahmen holen</sub></td>
    <td align="center" width="25%"><img src="docs/screenshots/de/phone_photos.png" width="190" alt="Alle Fotos"><br><sub><b>Fotos pflegen</b><br>Lieblingsfotos, ausblenden, löschen, zurückholen</sub></td>
    <td align="center" width="25%"><img src="docs/screenshots/de/phone_folders.png" width="190" alt="Ordner"><br><sub><b>Ordner wählen</b><br>welche Fotos gerade laufen</sub></td>
  </tr>
</table>

<sub>Bilder und Namen auf dieser Seite sind erfunden. Fotos und Ordner pflegen dürfen nur Verwalter.</sub>

## Was die App kann

- Fotos aussuchen oder direkt aus der Galerie teilen. Ohne Empfang warten sie und gehen später von selbst hinaus.
- Videos schicken, höchstens die erste Minute. Der Rahmen spielt sie stumm, bis dort jemand den Ton einschaltet.
- sehen, ob der Rahmen an ist, über Nacht ruht oder nicht antwortet
- eigene Fotos, Überblick, Wetter, Nachrichten oder den Spruch des Tages auf den Rahmen holen
- Notizen schreiben, nachsehen, wann sie gelesen wurden, und sie bei Bedarf noch einmal zeigen
- sehen, welche der eigenen Fotos am Rahmen ein Herz bekommen haben
- als Verwalter Fotos, Ordner und Einstellungen des Rahmens pflegen und weitere Teilnehmer einladen
- mehrere Rahmen versorgen

Die App spricht Deutsch, wenn das Handy auf Deutsch steht, sonst Englisch.

## So geht es los

1. Das Paket `stico-frame-control-….apk` von der
   [Download-Seite](https://github.com/schnebeck/stico-frame-control/releases/latest) laden und auf dem Handy öffnen.
   Nötig ist Android 7.0 oder neuer. Beim ersten Mal fragt Android, ob es Apps aus dieser Quelle zulassen soll.
2. Am Rahmen *Einstellungen → Teilnehmer → Teilnehmer einladen* öffnen.
3. Den QR-Code, der dort erscheint, mit Stico Frame Control scannen.

Mit Bildern und Tipps für den Fall, dass etwas klemmt, steht das in der [Anleitung zum
Einrichten](https://github.com/schnebeck/stico-photo-frame/blob/main/docs/einrichtung/README.md). Sie erklärt auch, was
die Nextcloud mitbringen muss.

## Zum Weiterlesen

- [Anleitung zum Einrichten](https://github.com/schnebeck/stico-photo-frame/blob/main/docs/einrichtung/README.md) von
  Nextcloud, Rahmen und Handys
- [Handbuch](docs/handbuch.md), auch mit der Anleitung zum Bauen
- [Bedienkonzept](docs/bedienkonzept.md)
- [Datenschutzerklärung](https://schnebeck.github.io/stico-core/privacy/de.html)
- [Programmteile, die beide Apps gemeinsam nutzen](https://github.com/schnebeck/stico-core)

## Lizenz

Freie Software unter der GNU General Public License, Version 3 oder neuer (siehe `COPYING`). Das Projekt hat mit der
Nextcloud GmbH nichts zu tun. Nextcloud ist eine Marke der Nextcloud GmbH, Android eine Marke von Google LLC.
