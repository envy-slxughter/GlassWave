# GlassWave

A modular local music player for Android, built with Kotlin, Jetpack Compose and Jetpack Media3.
Dark, minimal UI with a "Liquid Glass" surface treatment powered by
[`Kyant0/AndroidLiquidGlass`](https://github.com/Kyant0/AndroidLiquidGlass) (`io.github.kyant0:backdrop`).

## Features

- **Local library scan** — reads device audio through `MediaStore`, filtered to MP3, FLAC, OGG,
  WAV, M4A/AAC and Opus, with title/artist/album/duration metadata and search.
- **Background playback** — ExoPlayer hosted in a `MediaSessionService`, so audio and the system
  media notification keep working when the app is backgrounded or dismissed.
- **Transport controls** — play/pause, next/previous, seek, shuffle and repeat (off → all → one).
- **Bass / EQ sheet** — wired to Android's platform `Equalizer` and `BassBoost`, with every effect
  guarded so unsupported devices degrade gracefully instead of crashing.
- **Now Playing screen** — album art used as a blurred backdrop behind the glass transport pills.
- **Glass quality switch** — Full (blur + lens refraction), Reduced (blur only) or Off (solid
  surfaces) for older devices or low-end hardware.

## Requirements

| Item | Version |
| --- | --- |
| JDK | 17 |
| Android Gradle Plugin | 9.5.3 |
| Gradle | 9.9.3 |
| compileSdk / targetSdk | 37 |
| minSdk | 24 |
| Kotlin | 2.4.21 |

## Build

```bash
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.

On Android 13+ the app requests `READ_MEDIA_AUDIO` and `POST_NOTIFICATIONS`; on older releases it
falls back to `READ_EXTERNAL_STORAGE`. Playback also declares `FOREGROUND_SERVICE`,
`FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK` and `MODIFY_AUDIO_SETTINGS`.

## Project layout

```
app/src/main/java/com/glasswave/
├── GlassWaveApp.kt          Application: settings + media controller bootstrap
├── MainActivity.kt          Compose host, permission flow, screen routing
├── data/                    Track model, MediaStore scanning, glass-quality settings
├── playback/                MediaSessionService, controller connection, queue building,
│                            audio effects wrapper, now-playing state
└── ui/
    ├── glass/               Liquid glass components: cards, buttons, pills, slider, artwork
    ├── screens/             Library, Now Playing, MiniPlayer, EQ sheet, Settings
    └── theme/               Dark palette and typography
```

## Continuous integration

`.github/workflows/android.yml` builds a debug APK on every push and pull request and uploads it
as a build artifact.

## Notes

- Device album art is read from `content://media/external/audio/albumart/<albumId>`, so no
  third-party image library is required.
- Glass effects need Android 12+ for `RenderEffect` blur and Android 13+ for the AGSL refraction
  shader; other versions automatically fall back to the reduced/off path.





  Licensed under the [GNU General Public License v3.0](LICENSE).
