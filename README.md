<p align="center">
  <img src="assets/notcustom-banner.svg" alt="NotCustom — Make home yours" width="760" />
</p>

> **NotCustom is no longer maintained.** 0.4.8-beta is the last release. The repo is archived; the APKs stay up, but there will be no more updates or fixes.


<p align="center">
  <a href="https://github.com/ddddaaaattttoooo/notcustom/releases/tag/v0.4.8-beta"><img alt="Download NotCustom 0.4.8-beta" src="https://img.shields.io/badge/Download-NotCustom%200.4.8--beta-ed1c24?style=for-the-badge&logo=android&logoColor=white" /></a>
  <br />
  <a href="https://ko-fi.com/ddddaaaattttoooo"><img alt="Support NotCustom on Ko-fi" src="https://img.shields.io/badge/Support-on%20Ko--fi-FF5E5B?style=for-the-badge&logo=kofi&logoColor=white" /></a>
  <a href="https://discord.gg/gr4uwUyYTG"><img alt="Join the Discord" src="https://img.shields.io/badge/Join-on%20Discord-5865F2?style=for-the-badge&logo=discord&logoColor=white" /></a>
</p>

<p align="center">
  <img alt="Android 12+" src="https://img.shields.io/badge/Android-12%2B-111214?style=flat-square" />
  <img alt="No root" src="https://img.shields.io/badge/root-not%20needed-111214?style=flat-square" />
  <img alt="No tracking" src="https://img.shields.io/badge/tracking-none-111214?style=flat-square" />
  <img alt="MIT license" src="https://img.shields.io/badge/license-MIT-111214?style=flat-square" />
</p>

NotCustom is a black-and-white Android home screen inspired by Nothing OS.
Pages, folders, widgets, a smart app drawer, and system tweaks that work
without root. Your phone's own launcher stays untouched, so you can switch
back any time.

<p align="center">
  <img src="assets/screenshots/home.png" width="30%" alt="Home with a big folder, a clock widget, live Calendar icon and the dock" />
  <img src="assets/screenshots/drawer.png" width="30%" alt="App drawer with suggested apps and A-Z scroll" />
  <img src="assets/screenshots/smart.png" width="30%" alt="SMART drawer grouping apps into categories" />
</p>
<p align="center">
  <img src="assets/screenshots/folder.png" width="30%" alt="An open folder" />
  <img src="assets/screenshots/pages.png" width="30%" alt="Page overview" />
  <img src="assets/screenshots/menu.png" width="30%" alt="App menu with rename, custom icon and shortcuts" />
</p>
<p align="center">
  <img src="assets/screenshots/search.png" width="30%" alt="Search showing a Wi-Fi settings shortcut and web search" />
  <img src="assets/screenshots/settings.png" width="30%" alt="Settings with the update checker on top" />
  <img src="assets/screenshots/homesettings.png" width="30%" alt="Home screen settings: columns, rows, dock slots" />
</p>
<p align="center">
  <img src="assets/screenshots/icons.png" width="30%" alt="Icon settings: themed and live icons" />
  <img src="assets/screenshots/gestures.png" width="30%" alt="Gestures: swipe down and double-tap actions" />
  <img src="assets/screenshots/glance.png" width="30%" alt="At a Glance settings with calendar events" />
</p>
<p align="center">
  <img src="assets/screenshots/tweaks-top.png" width="30%" alt="NotCustom app with animation speed presets" />
  <img src="assets/screenshots/tweaks.png" width="30%" alt="System tweaks: animation speed, screen timeout and toggles" />
  <img src="assets/screenshots/about.png" width="30%" alt="About page" />
</p>

> Not affiliated with Nothing Technology Limited.

## What it does

- **Home:** pages with a pinch-to-open overview, folders and 2x2 big folders, a 3 to 6 slot dock, widgets you can resize, and 4 to 8 rows.
- **At a Glance:** a big clock with the date, your next calendar event, battery or next alarm.
- **App drawer:** GRID, LIST or SMART, which sorts apps into categories like Nothing OS.
- **Search:** apps, Android settings pages, quick maths (`12*3`) and web search.
- **Icons:** icon packs, themed icons for every app, live Calendar and Clock icons, or plain monochrome. Rename apps and set your own icons.
- **Nothing widgets:** on Nothing phones, add Nothing's own widgets (music player, weather, clocks and more) straight from ADD WIDGET.
- **Feels right:** a drawer that follows your finger, gestures you choose, haptics, notification dots, app shortcuts.
- **Backup:** save your layout to a file and restore it on a new phone.
- **System tweaks:** animation speed, font size and weight, screen timeout, auto-rotate and more.

## Nothing widgets

Nothing widgets only work on Nothing phones. They aren't copied into NotCustom: NotCustom shows the widgets from the Nothing apps already on your phone, so on other phones the NOTHING section doesn't appear. Only the music player widget has been tested so far. If a Nothing widget looks wrong or doesn't work, report it in the **#bug-reports** channel on our [Discord](https://discord.gg/gr4uwUyYTG) with your phone model and the widget's name.

## Install

1. Download `NotCustom-0.4.8-beta-release.apk` from the [release page](https://github.com/ddddaaaattttoooo/notcustom/releases/tag/v0.4.8-beta) on your phone.
2. Open it and allow the install.
3. Press **Home**, choose **NotCustom Home**, tap **Always**.

Updating: install the new APK over the old one, or tap **CHECK** at the top of Settings. Your layout stays.

## System tweaks

No root needed, and Shizuku is optional.

| Tweak | What it needs |
|---|---|
| Font size, screen timeout, auto-rotate, touch sounds and vibration | One **ALLOW** switch on the phone |
| Animation speed, font weight | One command from a computer, or Shizuku once |
| Density | Shizuku. Otherwise NotCustom opens Android's Display size |

The command, run once over USB debugging:

```bash
adb shell pm grant dev.notcustom.app android.permission.WRITE_SECURE_SETTINGS
```

NotCustom never changes your display size unless you tap a density option yourself.

## Permissions

| Permission | Why |
|---|---|
| Internet | checking for and downloading NotCustom updates, nothing else |
| Notification access (optional) | counting notifications for the dots, never reading them |
| Accessibility (optional) | double-tap to lock and pulling down notifications |
| Calendar (optional) | your next event on Home, read on the phone only |
| Modify system settings (optional) | the tweaks in the table above |

No analytics, no tracking, no account. Your layout stays on the phone.

## Build

```bash
git clone https://github.com/ddddaaaattttoooo/notcustom.git
cd notcustom
./gradlew assembleDebug
```

Needs JDK 17 and Android SDK 34. Found a bug? Open an [issue](https://github.com/ddddaaaattttoooo/notcustom/issues) with
your phone model and Android version. Contributions welcome, see
[CONTRIBUTING.md](CONTRIBUTING.md).

## License

[MIT](LICENSE). Free, no ads. If you like it, you can support it on
[Ko-fi](https://ko-fi.com/ddddaaaattttoooo).
