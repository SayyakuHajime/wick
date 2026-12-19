<div align="center">
  <img src="docs/media/wick-icon.png" alt="Wick App Icon" width="120" height="120" style="border-radius: 26px;" />

  # Wick

  **Calm, local-LAN-first Android lighting companion for Philips WiZ and Bardi / Tuya**

  [![Platform](https://img.shields.io/badge/Android-9.0%2B%20(API%2028)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
  [![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
  [![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
  [![License: MIT](https://img.shields.io/badge/License-MIT-F59E0B?style=flat-square)](LICENSE)

  *No cloud lag. No promo tabs. Instant home-screen widgets.*
</div>

---

## Why Wick?

Stock smart-bulb apps (**WiZ v2**, **Bardi / Tuya Smart**) pack everyday room lighting behind marketing tabs, slow cloud round-trips, and home-screen widgets that silently stall when Android puts the app to sleep.

**Wick** replaces that clutter with an open-source, server-free Android app that talks directly to your lights over local Wi-Fi:

- **Direct LAN Protocols:** Sends local UDP JSON (`38899`) directly to **Philips WiZ** bulbs and encrypted local TCP (`6668`, v3.3 / v3.4) frames to **Bardi / Tuya** lamps — zero cloud server or always-on hub required.
- **Reliable Adaptive Widgets (`4×1`, `2×2`, `4×2`, `4×4`):** Powered directly by native `RemoteViews` + `AppWidgetManager` inside `BroadcastReceiver.goAsync()` with `FLAG_RECEIVER_FOREGROUND`, avoiding Glance's 45-second composition lock and showing clear `Synced` / `Sending` / `Offline + Retry` state badges.
- **Tactile Liquid Glass UI:** Inspired by [Artefact](https://github.com/ArtefactApp/Artefact), featuring a draggable floating 4-tab `GlassTabs` dock (`Home · Routines · Widgets · Devices`), semantic color-coded bento tiles and routine switches, continuous Kelvin & brightness controls, selectable spring physics (`Calm · Bouncy · Jelly`), Dark/Light Sky modes, and a `Solid Glass` contrast toggle.
- **Zero-Jargon Everyday UX:** Primary screens focus on rooms, moods (`Evening`, `Cozy`, `Night`, `Day`, `Movie`), and schedules. IP addresses, Tuya device IDs, and local keys stay tucked cleanly inside **Devices → Local keys & IP**.

---

## Features & Navigation

| Surface | What it does |
| :--- | :--- |
| **Home** | Room hero card with inline power toggle, glowing Kelvin orb, `- / scrubber / +` dimmer, 1-tap mood bento tiles, next routine shortcut, and single unambiguous **Settings (`⚙`)** entry. |
| **Bedroom** *(pushed)* | Dedicated room fine-tuning: tactile brightness arc dial, continuous 2000 K–6500 K Kelvin slider with warm/cool presets, and per-lamp switches. |
| **Routines** | Sun-to-moon day-arc timeline (`Wake-up`, `Sunset`, `Night`), semantic color-matched switches, and custom AlarmManager schedule creation. |
| **Widgets** | Interactive size switcher (`4×1`, `2×2`, `4×2`, `4×4`), shortcut picker (`Day`, `Night`, `Cozy`, `Dimmer`, `Brighter`, `Movie`) with automatic parking and `≥ 48dp` targets, plus 1-tap launcher pinning. |
| **Devices** | Side-by-side fixture cards, 1-tap local Wi-Fi broadcast discovery, optional away-from-home relay toggle, and local IP / Tuya key editor. |
| **Settings** *(pushed)* | Dark/Light Sky theme, spring physics preset, Solid Glass dock, haptics, live Android battery-unrestricted check for widget reliability, and manual Wi-Fi sync. |

---

## Architecture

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

### Supported Local Protocols

1. **Philips WiZ (`WizUdpAdapter`)**
   - Broadcast discovery (`getPilot` on `255.255.255.255:38899`) and unicast `setPilot` commands.
   - Maps `dimming` (`10..100`), `temp` (`2200..6500 K`), and native `sceneId` presets directly over local Wi-Fi.
2. **Bardi / Tuya (`TuyaLanAdapter`)**
   - Implements local TCP `6668` framing for **Tuya v3.3** (`CONTROL`, AES-128-ECB + CRC32) and **Tuya v3.4** (`CONTROL_NEW`, AES-128-ECB + HMAC-SHA256).
   - Maps brightness (`1..100%` ↔ DPS `22`: `10..1000`) and color temperature (`2000..6500 K` ↔ DPS `23`: `0..1000`).

---

## Building & Testing

**Requirements:** JDK 21 and Android SDK (API 36).

```bash
# Run JVM unit tests (protocol codecs, widget sizing/parking, room state)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

---

## License

MIT — see [LICENSE](LICENSE).
