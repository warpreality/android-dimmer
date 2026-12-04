<p align="center">
  <img src="docs/icon.png" width="128" alt="Dimmer icon">
</p>

<h1 align="center">Dimmer</h1>

<p align="center">
  Make an Android screen darker than its lowest brightness — for reading in bed at night.<br>
  <a href="README.ru.md">Русская версия</a>
</p>

---

Many phones and tablets are still too bright at the minimum brightness in a dark room. Dimmer puts a
black, partly transparent layer over the **whole** screen — status bar, notification shade and
navigation bar included — and lets you adjust it without leaving the app you are in.

## Features

- **Dims everything**, including the notification shade and the navigation bar. Touches pass through.
- **Quick settings tiles**: *Dimmer* (on/off with the current strength), *Darker* and *Brighter*.
- **Notification controls**: *Brighter* / *Darker* / *On–Off* buttons. Tap the notification to get a
  floating slider over the current app — it does not open the app and hides itself after a few seconds.
- **Safety cap**: strength is limited to 80 % by default (adjustable 50–95 %), so you cannot dim the
  screen so far that you can't see how to undo it.
- Configurable step for the buttons and tiles (1, 2, 5 or 10 %) and slider timeout.
- English and Russian. Material You themed icon.
- **No root, no internet permission, no ads, no tracking.** ~40 KB, no third-party libraries.
- Android 11 or newer.

## Install

1. Download `Dimmer-x.y.z.apk` from [Releases](../../releases/latest) and install it.
2. Open Dimmer and tap **Open accessibility settings**, then turn **Dimmer** on.
   - On Android 13+ a sideloaded app may show *“Restricted setting”*. Open
     **Settings → Apps → Dimmer → ⋮ → Allow restricted settings**, then try again.
3. Allow notifications to get the controls in the notification shade.
4. Optional: add the *Dimmer*, *Darker* and *Brighter* tiles to quick settings
   (pull down quick settings → Edit). Long-press a tile to open the settings.

## Why an accessibility service?

Android only allows a window that covers the status bar and the notification shade, does not block
touches and is darker than 80 % opacity when it belongs to an accessibility service
(`TYPE_ACCESSIBILITY_OVERLAY`). Regular “screen filter” apps use `TYPE_APPLICATION_OVERLAY`, which
Android 12+ limits to 80 % opacity for pass-through touches and which cannot cover the shade.

Dimmer uses the permission **only** to draw that layer: the service subscribes to no events
(`canRetrieveWindowContent="false"`), never reads the screen and has no network access.

## Tips

- Combine Dimmer with the system minimum brightness: lower the backlight first, then add the layer.
  The layer cannot make black pixels on an LCD any darker than the backlight allows.
- Screenshots and screen recordings include the dark layer — turn it off before capturing.

## Build

```sh
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew lintDebug
```

Release builds are signed in CI from repository secrets when a `v*` tag is pushed
(see [`.github/workflows/release.yml`](.github/workflows/release.yml)). To sign locally, set
`DIMMER_KEYSTORE`, `DIMMER_KEYSTORE_PASSWORD`, `DIMMER_KEY_ALIAS` and `DIMMER_KEY_PASSWORD`
and run `./gradlew assembleRelease`.

The icons are generated from code: `python3 tools/icons.py` writes the vector drawables and
`docs/icon.svg`.

## License

[MIT](LICENSE)
