# Rockit

Change tracks with your phone's volume buttons.

Hold volume up for the next track and volume down for the previous one, while your phone is locked or the screen is off. A normal press still changes the volume, and nothing changes while your phone is unlocked.

<p>
  <img src="docs/main.png" width="270" alt="Rockit's main page, with the on switch and when it works">
  <img src="docs/settings.png" width="270" alt="Other settings, with vibration, tick counts, swap buttons and theme">
</p>

## Features

- Works with most music and media players
- Custom vibration, with 1 to 5 ticks for each direction
- Adjustable hold time
- Swappable buttons
- Colors that match your wallpaper
- No ads, no tracking, no root

## Requirements

Needs Android 14 or newer. It has only been tested on a Pixel 11 Pro with Android 17 so far.

## Install

1. Download `rockit.apk` from [Releases](../../releases) and open it on your phone.
2. Allow installs from your browser or file app if Android asks.
3. Open Rockit once. It is already on, and it starts again by itself after a restart.

Holding the buttons now changes tracks while the screen is off.

### Optional: use it on the lock screen with the screen on

Android needs one extra permission for this. Turn on USB debugging, connect your phone to a computer with [adb](https://developer.android.com/tools/adb), and run this once:

```
adb shell pm grant app.rockit android.permission.SET_VOLUME_KEY_LONG_PRESS_LISTENER
```

The app shows this command too. You only need it again if you uninstall and reinstall Rockit.

### Check your download

Rockit's signing certificate has this SHA-256 fingerprint. You can compare it with `apksigner verify --print-certs rockit.apk`.

```
c3ec096e336da81902833b54081b9399167a925e09c9b00d5d3b2d382fc86ab5
```

## Privacy and permissions

Rockit has no internet access, so nothing leaves your phone.

| Permission | Why Rockit needs it |
|---|---|
| Foreground service | To notice the volume buttons while your phone is locked |
| Run at startup | To start again after a restart |
| Vibrate | To let you feel that a track changed |
| Volume key long press (optional, over adb) | To work on the lock screen with the screen on |

## Good to know

- Holding a button only changes tracks while something is playing.
- With the screen off, a normal press changes the volume when you let go of the button.
- Android may ask for extra steps before it installs apps from outside the Play Store.
- Some phone brands close background apps, which stops Rockit from working.

## Build it yourself

You need Windows, Git Bash, Java, and the Android SDK with platform 36 and build tools 37.0.0. `bash build.sh` runs the tests and creates `rockit.apk`. The app is plain Java with no libraries. [GLOSSARY.md](GLOSSARY.md) explains the terms used in the code.

## Contributing

Found a bug or have an idea? [Open an issue](../../issues) and include your phone model and Android version. Pull requests are welcome too, and you are free to use this code in your own app.

This project was built with AI assistance, and tested on my personal phone.

## License

[MIT](LICENSE)
