<div align="center">
  <img src="docs/media/wick-logo.png" alt="Wick Logo" width="128" height="128" style="border-radius: 28px;" />

  # Wick

  A fast, local-Wi-Fi Android app for Philips WiZ and Bardi / Tuya lights, built around calm design instead of cloud lag.

  [![Platform](https://img.shields.io/badge/Android-9.0%2B%20(API%2028)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
  [![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
  [![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
  [![License: MIT](https://img.shields.io/badge/License-MIT-F59E0B?style=flat-square)](LICENSE)

  <p>
    <a href="#why-i-built-wick">Story</a> ·
    <a href="#screenshots">Screenshots</a> ·
    <a href="#design--feel">Design</a> ·
    <a href="#whats-inside">Screens</a> ·
    <a href="#how-it-stays-fast">Local LAN</a> ·
    <a href="#build--test">Build</a>
  </p>
</div>

---

## Why I built Wick

Turning off a bedroom lamp should feel like flipping a switch, not waiting on a server.

Using the stock Philips WiZ app every day kept getting on my nerves. The delay between tapping a button and the light actually reacting felt way too long, and the interface itself always felt pretty meh: cluttered, dated, and nowhere near something I enjoyed opening at night.

I wanted a lighting app that did two things right: respond immediately over local Wi-Fi, and actually match my own design taste. Modern, calm, and tactile, with home-screen widgets I can trust when I'm half asleep. Since my setup also touches Bardi / Tuya lamps, I added direct local Tuya support too so everything lives in one place with no cloud hop and no separate home server to maintain.

---

## Screenshots

<p align="center">
  <img src="docs/media/screenshots/home.png" alt="Wick Home Screen" width="240" />
  <img src="docs/media/screenshots/tune-white.png" alt="Wick White & Direct-Drag Dial" width="240" />
  <img src="docs/media/screenshots/tune-color.png" alt="Wick Local WiZ RGB Color" width="240" />
</p>
<p align="center">
  <img src="docs/media/screenshots/tune-modes.png" alt="Wick WiZ Dynamic Modes" width="240" />
  <img src="docs/media/screenshots/devices.png" alt="Wick Devices Screen" width="240" />
  <img src="docs/media/screenshots/widgets.png" alt="Wick Adaptive Home-Screen Widgets" width="240" />
</p>

---

## Design & feel

Wick is heavily inspired by [Artefact](https://github.com/ArtefactApp/Artefact) and built around a Liquid Glass aesthetic that stays quiet at night instead of blasting your eyes:

- **Tactile controls:** A draggable floating 4-tab `GlassTabs` dock (`Home · Routines · Widgets · Devices`), continuous Kelvin and brightness controls, and selectable spring physics (`Calm`, `Bouncy`, `Jelly`).
- **Color with a job:** Semantic bento mood tiles (`Evening`, `Cozy`, `Night`, `Day`, `Movie`) and routine switches that carry meaning at a glance, paired with Dark/Light Sky modes and a `Solid Glass` high-contrast toggle.
- **Technical details out of the way:** Everyday screens stay focused on rooms, moods, and schedules. IP addresses, Tuya device IDs, and local keys sit neatly inside **Devices → Local keys & IP** when you need them.

---

## What's inside

| Screen | What you can do |
| :--- | :--- |
| **Home** | Room hero card with an inline power toggle, glowing Kelvin orb, `- / scrubber / +` dimmer, 1-tap mood tiles, next routine shortcut, and a single **Settings (`⚙`)** entry. |
| **Bedroom** *(detail)* | Fine-tune a room with a brightness arc dial, a continuous 2000 K–6500 K Kelvin slider with warm/cool presets, and per-lamp toggles. |
| **Routines** | Sun-to-moon day-arc timeline (`Wake-up`, `Sunset`, `Night`), color-matched switches, and custom `AlarmManager` schedules. |
| **Widgets** | Live preview and size switcher (`4×1`, `2×2`, `4×2`, `4×4`), shortcut picker (`Day`, `Night`, `Cozy`, `Dimmer`, `Brighter`, `Movie`) with automatic parking and `≥ 48dp` touch targets, plus 1-tap launcher pinning. |
| **Devices** | Side-by-side lamp cards, 1-tap local Wi-Fi broadcast discovery, optional away-from-home relay toggle, and local IP / Tuya key editing. |
| **Settings** | Dark/Light Sky theme, spring preset, Solid Glass dock, haptics, a live Android battery-unrestricted check for widget reliability, and manual Wi-Fi sync. |

---

## How it stays fast

### Direct LAN protocols (no cloud round-trip)

1. **Philips WiZ (`WizUdpAdapter`)**
   - Broadcasts `getPilot` on `255.255.255.255:38899` for local discovery and sends unicast `setPilot` UDP JSON directly to each bulb.
   - Maps `dimming` (`10..100`), `temp` (`2200..6500 K`), and native `sceneId` presets straight over Wi-Fi.
2. **Bardi / Tuya (`TuyaLanAdapter`)**
   - Speaks local TCP `6668` for **Tuya v3.3** (`CONTROL`, AES-128-ECB + CRC32) and **Tuya v3.4** (`CONTROL_NEW`, AES-128-ECB + HMAC-SHA256).
   - Maps brightness (`1..100%` ↔ DPS `22`: `10..1000`) and color temperature (`2000..6500 K` ↔ DPS `23`: `0..1000`).

### Home-screen widgets that don't stall

Stock smart-home widgets often go silent once Android puts the app to sleep. Wick renders its `4×1`, `2×2`, `4×2`, and `4×4` widgets directly through native `RemoteViews` + `AppWidgetManager` inside `BroadcastReceiver.goAsync()` with `FLAG_RECEIVER_FOREGROUND`. That sidesteps Glance's 45-second composition lock and gives clear `Synced`, `Sending`, and `Offline + Retry` state badges right on the widget.

---

## Project layout

```text
app/src/main/java/dev/wick/app/
├── domain/        # Immutable RoomState, LightDevice, ScenePreset, WidgetPlan, LightAdapter
├── protocol/      # ProtocolCodec (WiZ UDP 38899 + Tuya TCP 6668 v3.3/v3.4), WizUdpAdapter, TuyaLanAdapter
├── data/          # SettingsStore (SharedPreferences JSON), WickRepository (optimistic LAN fan-out)
├── widget/        # Direct RemoteViews WickWidgetRenderer, goAsync() WickWidgetReceiver, 4 AppWidgetProviders
├── scheduler/     # AlarmManager RoutineScheduler & Boot/Alarm RoutineReceiver
└── ui/
    ├── theme/     # Dark/Light WickTheme tokens, WickMotion springs, WickHaptics
    ├── components/# SkyBackground concentric light-wave motif, custom Canvas WickIcons, GlassTabs, BentoPrimitives
    └── screens/   # Home, Bedroom, Routines, Widgets, Devices, Settings, WickRoot
```

---

## Build & test

**Requirements:** JDK 21 and Android SDK (API 36).

```bash
# Run JVM unit tests (protocol codecs, widget sizing/parking, room state)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

The debug APK outputs to `app/build/outputs/apk/debug/app-debug.apk`.

---

## License

MIT — see [LICENSE](LICENSE).
