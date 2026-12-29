<p align="right"><a href="README.de.md">Deutsch</a></p>

# Stico Frame Control

**Photos, videos and notes from the phone to the frame**

Stico is short for **St**ay-**i**n-**co**ntact. The app sends photos, short videos and notes from the phone to a frame
with [Stico Photo Frame](https://github.com/schnebeck/stico-photo-frame) and controls it from afar. Everything runs
through the Nextcloud of the frame: no VPN, no Google services and no further server. Those invited need no account in
the Nextcloud.

**20 testers wanted:** Both apps are on their way to the Google Play Store. If you would like to test them for 14 days
before that, the [call for testers](https://github.com/schnebeck/stico-photo-frame/issues/1) tells you how.

<table>
  <tr>
    <td align="center" width="25%"><img src="docs/screenshots/en/phone_send.png" width="190" alt="Sending a photo"><br><sub><b>Send photos</b><br>with a caption, shown at once if you like</sub></td>
    <td align="center" width="25%"><img src="docs/screenshots/en/phone_home.png" width="190" alt="Start page"><br><sub><b>Remote control</b><br>show pages, notes with a read receipt</sub></td>
    <td align="center" width="25%"><img src="docs/screenshots/en/phone_photos.png" width="190" alt="All photos"><br><sub><b>Manage photos</b><br>favourites, hide, delete and bring back</sub></td>
    <td align="center" width="25%"><img src="docs/screenshots/en/phone_folders.png" width="190" alt="Folders"><br><sub><b>Choose folders</b><br>what is running and what is added</sub></td>
  </tr>
</table>

<sub>All pictures and names on this page are invented. Only people invited as managers on the frame look after photos and
folders.</sub>

## What the app can do

- choose photos or share them from the gallery, even without a network; they then leave by themselves later
- send videos, at most their first minute; the frame plays them without sound until somebody turns it on there
- see whether the frame is on, resting for the night or not answering
- show your own photos, the overview, the weather, the news or the quote of the day on the frame
- send notes, see when they were read, and show them once more if needed
- see which of your photos have been given a heart at the frame
- for managers: favourites, hidden and deleted photos, folders, settings and invitations
- several frames on one phone
- German on phones set to German, English on all others

## Requirements

- a phone with Android 7.0 or later
- a frame with [Stico Photo Frame](https://github.com/schnebeck/stico-photo-frame) and an invitation from it. Its page
  also says what the Nextcloud needs.

## Download

Open the package [`stico-frame-control-….apk`](https://github.com/schnebeck/stico-frame-control/releases/latest) on
the phone. The first time, Android asks whether apps from this source may be installed.

Invitations are created on the frame under *Settings → Participants → Invite a participant*. The app scans the QR code
that appears there. The [setup guide](https://github.com/schnebeck/stico-photo-frame/blob/main/docs/setup/README.md)
shows every step with pictures.

## Building

You need a JDK from version 17 and the Android SDK with platform 37:

```sh
git clone --recurse-submodules https://github.com/schnebeck/stico-frame-control.git
cd stico-frame-control
./gradlew testDebugUnitTest assembleRelease
adb install -r companion/build/outputs/apk/release/stico-frame-control-*-release.apk
```

## More

- [Common description of both apps](https://github.com/schnebeck/stico-photo-frame)
- [Setup guide](https://github.com/schnebeck/stico-photo-frame/blob/main/docs/setup/README.md) for the Nextcloud, the
  frame and the phones
- [Privacy policy](https://schnebeck.github.io/stico-core/privacy/en.html)
- [Manual of Stico Frame Control](docs/handbuch.md) and [design notes](docs/bedienkonzept.md), both in German
- [Shared library](https://github.com/schnebeck/stico-core)

## Licence

GNU General Public License, version 3 or later, see `COPYING`. This project is independent of Nextcloud GmbH. Nextcloud
is a trademark of Nextcloud GmbH, Android is a trademark of Google LLC.
