<div align="center">

<img src="docs/images/banner.png" alt="Utility Trail. Your apps, over your game">

# Utility Trail

**A sidebar for your games. Open WhatsApp, Instagram or any app in a floating window without leaving the match.**

Made for Nothing phones, in the Nothing spirit. Free, open source, and private: it goes online only for its own updates.

**We don't collect or forward your data.** Nothing about you leaves your phone.

[![CI](https://github.com/TrendySloth1001/utility-trail/actions/workflows/ci.yml/badge.svg)](https://github.com/TrendySloth1001/utility-trail/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-black)](LICENSE)

### [Download the APK](https://github.com/TrendySloth1001/utility-trail/releases/latest)

</div>

<img src="docs/images/tour.png" alt="Your apps over your game. Put it where you want it. No need to pause. See when it heats up. What's yours stays yours.">

<div align="center">

<img src="docs/images/arc.gif" width="800" alt="A finger rolls the arc around, then flicks it to spin through the apps, and the arc expands into the full panel">

| Anywhere on screen | Your colors |
| :---: | :---: |
| <img src="docs/images/arc_floating.png" alt="The arc open around a round button in the middle of the screen"> | <img src="docs/images/arc_light.png" alt="A light arc with a red ring at the left edge"> |
| **Slim layout** | **Quick controls** |
| <img src="docs/images/slim.png" alt="A thin column of app icons"> | <img src="docs/images/controls.png" alt="Volume, brightness and toggles, with live stats in the corner"> |
| **Live stats** | **Clipboard shelf** |
| <img src="docs/images/stats.png" alt="Graphs for FPS, heat, CPU and memory"> | <img src="docs/images/clipboard.png" alt="Saved texts"> |

<img src="docs/images/home.png" width="250" alt="Home screen, dark"> <img src="docs/images/home_light.png" width="250" alt="Home screen, light"> <img src="docs/images/appearance.png" width="250" alt="Appearance options">

<sub>The app's real interface, rendered over an illustrated scene with stand-in app icons and sample values.</sub>

</div>

## What it does

- **Floating apps.** Tap an app in the sidebar and it opens in a floating window over your game. Minimize it when you're
  done; the game stays open behind it.
- **Three layouts.** *Arc* fans your apps out around the handle. Roll it like a dial, or flick it to spin, with a haptic
  click for each app, or turn on *Swipe to open* and flick from the middle toward an app. The button in its middle opens the full panel. *Slim* is one thin column, and *Full* has
  everything in tabs.
- **Put it anywhere.** Hold the handle and drag it. It glides to the nearest edge, or stays exactly where you let go.
- **Quick controls.** Volume, brightness, mute, Do Not Disturb, rotation lock, keep awake, flashlight, timer and music.
- **Live stats.** Battery heat, CPU speed, memory, refresh rate and download speed as clean graphs, or as a small
  readout that stays on screen. Real game FPS is an [optional extra](#game-fps-optional).
- **Essential Key.** On Nothing phones, use the sidebar without touching the screen. Press to open it right next to the
  button, press again to move through your apps, hold to open the one you picked, and press twice to close. Every press
  is yours to change: open any app, take a screenshot, flashlight, music and more. You can hide the handle, and
  [stop Essential Space](#essential-key-and-essential-space) from getting in the way.
- **Clipboard shelf.** Keep up to 20 texts at hand, such as room codes.
- **Only what you need.** Leave controls, stats or the clipboard out of the panel.
- **Your look.** Handle style, size and color, panel color and transparency, icon size, and more.

It shows only in games, or everywhere if you prefer.

## Install

1. Download the APK from the [latest release](https://github.com/TrendySloth1001/utility-trail/releases/latest) and open
   it. Android asks once whether your browser may install apps.
2. Open Utility Trail and follow the setup: **Display over other apps** is needed to draw the sidebar, **Usage access**
   to know when a game is open.
3. Turn on **Sidebar** and start a game.

From version 0.4.0 the app can update itself: **Settings > Version**. You can also download each update in your browser, or
choose **Never online** so the app makes no connections at all. It checks each download against the checksum GitHub
publishes, and Android installs it only if it is signed with the same key.

If Android says "Restricted setting" when you allow access, open the app's *App info* page, tap ⋮ and choose *Allow
restricted settings*.

## Will it work on my phone?

| Phone | Floating windows |
| --- | --- |
| Nothing OS | Yes, using its pop-up view. This is what the app is built and tested on |
| Other phones with freeform windows | Should work, not tested |
| Everything else, Android 8.0 or later | Apps open full screen; the rest of the sidebar should work |

Floating windows rely on a system option that isn't public, so a system update can break them.

Online games with anti-cheat may react to anything drawn over them. I can't promise how a particular game treats it, so
use it there at your own risk.

## Essential Key and Essential Space

Nothing OS also passes the button to Essential Space, so it can open while you use it. In the
app, **Essential Key > Stop Essential Space** is one switch: on stops Nothing's Essential apps, off puts each one back the way
it was. The first time, you pair the app with your phone's own wireless debugging, without a computer or another app. It
connects only to the phone itself and can only switch those apps. Your notes stay on the phone. Turn the switch off
before you uninstall Utility Trail. The pairing is new and has had little testing. Only the Phone (3) has been tried for real; on other phones the position of the
button comes from photos, and you can adjust it.

## Game FPS (optional)

Android doesn't let apps see another app's frame rate. If you want it, run this once from a computer with
[adb](https://developer.android.com/tools/adb), and keep USB debugging on only while you do:

```bash
adb shell pm grant com.utilitytrail.app android.permission.DUMP
```

That permission covers system reports in general; the app only reads which windows are drawing and when. Without a
computer you can use [Shizuku](https://shizuku.rikka.app/) instead. This part is new and has had little testing.

## Privacy

**We don't collect, upload, sell, share or forward any data.** The app goes online only to get its own updates from GitHub,
when you ask or if you turn on automatic checks. There are no accounts, ads or trackers, and what you save stays on your phone until you uninstall. The full
[privacy policy](docs/privacy-policy.md) lists every permission and why it's there. The
[terms and conditions](docs/terms.md) cover using it. Both are in the app too, under Settings.

## What it won't do

No "RAM booster" and no "FPS boost". Since Android 14 an app can't close other apps, so those buttons would do nothing.

## Build it yourself

Install JDK 17 and the Android SDK, then:

```bash
./gradlew installDebug
```

[CONTRIBUTING.md](CONTRIBUTING.md) explains the code and how to help.

## License

[Apache License 2.0](LICENSE). The bundled fonts, Doto, Space Grotesk and Space Mono, are under the SIL Open Font License. The pairing uses
[libadb-android](https://github.com/MuntashirAkon/libadb-android), [spake2-java](https://github.com/MuntashirAkon/spake2-java)
(LGPL-3.0), [Conscrypt](https://github.com/google/conscrypt) and Bouncy Castle; their
[notices](app/src/github/assets/licenses/pairing-libraries.txt) ship in the app.

This is an independent community project. It is not made or endorsed by Nothing Technology. Product names and logos
belong to their owners.
