# Modifications to CleanYourTV's launcher

Fork of [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv) (MIT). Changes in `launcher/`:

- **Uninstall** row in the tile long-press menu and the app library (user-installed apps only).
- `hero_clock`: large centred clock and date over the wallpaper.
- `dock_visible`: single row shows N apps in a centred window; the rest scroll in. Focus highlight and band are clipped to the window.
- `dock_caption` / `dock_header`: focused app's name above the dock's left corner, top buttons above its right corner as plain icons.
- `dock_padding`: cap (dp) on the band's padding; padding is equal on all four sides.
- Single row no longer keeps empty dock slots; the row centres when it has fewer apps than the window.

Theme with these options and shuffled nature wallpapers: `themes/nature-dock/` (screenshot: `themes/nature-dock/screenshot.jpg`; photos CC BY / CC BY-SA, see its `CREDITS.md`).
Push it without the repo's Python tooling:

    D=/sdcard/Android/data/com.gathin.tvhome/files
    adb shell mkdir -p $D/wallpapers
    adb push themes/nature-dock/config.json $D/config.json
    adb push themes/nature-dock/wallpapers/. $D/wallpapers/

Build: `cd launcher && JAVA_HOME=<JDK 17-21> ./gradlew assembleRelease` (Gradle 8.9 does not run on JDK 25).

## Weather beside the greeting

With `hero_clock`, set `"weather_latitude"` and `"weather_longitude"` in the theme's `config.json` to show
"Good evening · 24°C ☁" (Open-Meteo, no account, refreshed about every 30 minutes). Unset, the app makes no
network requests. The shipped theme leaves them out; put your own coordinates in the copy you push to the TV.
