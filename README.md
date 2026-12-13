# SingTV

*A minimal Android TV home screen, built for people who only have a few apps.*

SingTV is a fork of [CleanYourTV](https://github.com/Gathin23/cleanyourtv) (MIT) with a deliberately quiet home screen.
No rows of suggestions, no ads, no clutter: a big clock with the greeting and weather beside it, a frosted glass dock
with the four apps you actually use, and a slowly drifting nature wallpaper. If you have a handful of apps and want the
TV to get out of the way, this is for you. Need more? The dock row scrolls, and a long-press gives **App info** and
**Uninstall** on any app.

**The original project, its TV cleaning workflow, supported TVs, restore steps and translations are unchanged:
read the original README: [README.upstream.md](README.upstream.md)** (or the
[upstream repo](https://github.com/Gathin23/cleanyourtv#readme)). Everything there still applies to this fork.

<p align="center">
  <img src="docs/songtv/home.jpg" alt="The SingTV home screen: a large clock with 'Good evening · 25°C' and the date beside it, over a waterfall wallpaper, with a glass dock of YouTube, Netflix, Google Play Store and Prime Video." width="800">
</p>

<p align="center">
  <img src="docs/songtv/inputs-popover.jpg" alt="The inputs popover opening above the header icons, right-aligned with them." width="800">
</p>

## What changed

All changes are in `launcher/` and are opt-in options in a theme's `config.json`, so the stock themes look as before.
The shipped [`themes/nature-dock`](themes/nature-dock) turns them on.

| Change | Option | What it does |
|---|---|---|
| **Uninstall** | always on | Long-press a tile (or use the app library) to get *App info* and, for apps you installed, *Uninstall*. System apps never show it. |
| **Hero clock** | `hero_clock` | Large bold clock centred on the wallpaper. Greeting (smaller type) beside it, the date under the greeting. |
| **Weather** | `weather_latitude`, `weather_longitude` | "Good evening · 24°C ☁" from [Open-Meteo](https://open-meteo.com) (no account), refreshed about every 30 minutes. Unset, the launcher makes no network requests. |
| **Dock window** | `dock_visible` | The dock shows N apps (4 in the theme); the rest of the single row scrolls in from the right. The focus highlight and the band stay inside the window. |
| **Dock header** | `dock_caption`, `dock_header` | The focused app's name above the dock's left corner, the top buttons (inputs, Wi-Fi, settings) above its right corner as plain icons. |
| **Even padding** | `dock_padding` | Equal padding on all four sides of the band, capped at the given dp (14 in the theme). |
| **Centred short rows** | always on | A single row with fewer apps than the window centres, and the band follows the app count. No empty dock slots. |
| **Frosted dock** | `dock_blur` | A small blurred copy of the wallpaper shows inside the band. |
| **Wallpaper motion** | `wallpaper_motion` | Wallpapers crossfade (about 1.6 s) and drift slowly (a gentle zoom and pan, GPU only). |
| **Popovers on top** | always on | The inputs, gear and other header popovers open above their icon when there is room, right-aligned with the icon group. |

Also in the theme: twelve shuffled nature wallpapers (credits in [`themes/nature-dock/CREDITS.md`](themes/nature-dock/CREDITS.md);
CC BY and CC BY-SA, keep that file if you redistribute them).

## Use it

Build the launcher (Gradle 8.9 does not run on JDK 25; use JDK 17 to 21):

```bash
cd launcher && JAVA_HOME=<JDK 17-21> ./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

The APK is signed with the debug key. If CleanYourTV is already installed with another key, Android refuses the update:
uninstall it first (this clears its layout and settings), install this one, then make it Home with
`adb shell cmd package set-home-activity com.gathin.tvhome/.MainActivity`.

Push the theme without the repo's Python tooling:

```bash
D=/sdcard/Android/data/com.gathin.tvhome/files
adb shell mkdir -p $D/wallpapers
adb push themes/nature-dock/config.json $D/config.json
adb push themes/nature-dock/wallpapers/. $D/wallpapers/
adb shell "date +%s > $D/theme_revision"
```

For weather, add your own coordinates to the `config.json` you push (the shipped one leaves them out). Placeholder
values, replace them with yours:

```json
"weather_latitude": 0.0,
"weather_longitude": 0.0
```

## Credits and licence

Built on [CleanYourTV](https://github.com/Gathin23/cleanyourtv) by Gathin23 and its contributors, MIT licensed; see
[LICENSE](LICENSE). Weather data from [Open-Meteo](https://open-meteo.com).
