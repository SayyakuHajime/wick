<div align="center">
  <img src="docs/media/wick-logo.png" alt="Wicklux Logo" width="128" height="128" style="border-radius: 28px;" />

  # Wicklux

  A fast, calm Android app for **Philips WiZ** and **Bardi / Tuya** lights.
  No cloud delay. No cluttered tabs. Just instant room lighting.

  [![Download Latest APK](https://img.shields.io/badge/Download-Latest%20APK-F59E0B?style=for-the-badge&logo=android&logoColor=0B0E17)](https://github.com/SayyakuHajime/wicklux/releases/latest)

  [![Android 9+](https://img.shields.io/badge/Android-9.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/SayyakuHajime/wicklux/releases/latest)
  [![Local Wi-Fi](https://img.shields.io/badge/Works%20Over-Local%20Wi--Fi-38BDF8?style=flat-square)](#getting-started)
  [![License: MIT](https://img.shields.io/badge/Free%20%26%20Open%20Source-MIT-A78BFA?style=flat-square)](LICENSE)

  <p>
    <a href="#why-i-made-wicklux">Story</a> |
    <a href="#demo">Demo</a> |
    <a href="#how-wicklux-compares">Compare</a> |
    <a href="#what-you-can-do">Features</a> |
    <a href="#getting-started">Get Started</a> |
    <a href="#faq">FAQ</a>
  </p>
</div>

---

## Why I made Wicklux

Turning off a bedroom lamp should feel like flipping a switch, not waiting on a server.

Using the stock Philips WiZ app every day kept getting on my nerves. The delay between tapping a button and the light actually reacting felt way too long, and the interface always felt pretty meh: busy, dated, and not something I enjoyed opening at night.

I wanted a lighting app that responds right away over home Wi-Fi, feels calm and modern, and gives me home-screen widgets I can actually rely on when I'm half asleep. Since some setups also use Bardi / Tuya lamps, Wicklux supports those over local Wi-Fi too — all in one quiet app with no account required.

---

## Demo

https://github.com/user-attachments/assets/e52f9a49-caa2-4055-bc76-898ee270a9bc

---

## How Wicklux compares

Most open-source WiZ tools are desktop apps or CLIs, while stock vendor apps require accounts, sync with cloud services, and keep WiZ separate from Bardi/Tuya. Wicklux is built specifically as a fast daily-driver Android lighting app with zero cloud dependency.

| Capability | Wicklux | Stock WiZ / Bardi Apps | Open-Source Desktop / CLI WiZ Tools | Home Assistant Companion |
| --- | --- | --- | --- | --- |
| **Response path** | Direct local Wi-Fi (ms) | Local when reachable, cloud sync/fallback | Direct local Wi-Fi (ms) | Local (via always-on HA server) |
| **Account, cloud, or hub required** | None | Account + cloud sign-in | None | Always-on HA server (UI setup for WiZ; integration/key for Tuya) |
| **Native Android app + Widgets + QS Tile** | Yes (4 resizable sizes + Tile) | Basic widgets | Desktop / CLI only | Yes (via HA server) |
| **Multi-brand in one app** | Philips WiZ + Bardi / Tuya | Single brand only | WiZ only | Yes (via server integrations) |
| **Works with VPN active** | Auto Wi-Fi socket binding + recovery guide | Varies by VPN / LAN settings | Depends on OS routing | Depends on VPN / remote access |
| **Router reboot IP recovery + subnet fallback** | Auto MAC IP healing + `/24` sweep | Cloud-managed | Some support MAC recovery | Server-managed |
| **Warm Glow, Brighter Colors & Custom Photo Moods** | Built in (with EXIF-stripped covers) | Partial (varies by app) | Partial | Via integrations / blueprints |

---

## What you can do

- **Instant local Wi-Fi control (VPN-ready & self-healing)** — Commands go straight from your phone to your lights over local Wi-Fi in milliseconds. Automatically binds local sockets to your Wi-Fi interface when a VPN is active, recovers changed bulb IPs by MAC address after router reboots, and falls back to a `/24` subnet sweep if your router blocks UDP broadcasts.
- **Hardware auto-detection & 1-tap Blink** — Automatically queries WiZ hardware capabilities (`RGB + White`, `Tunable White`, `Dimmable`, or `Smart Plug`), real Kelvin limits, firmware version, and Wi-Fi signal strength (`RSSI`), with a 1-tap **Blink** button in Device Settings to identify any bulb.
- **AGSL Liquid Glass UI & Direct-Drag Controls** — Hardware-accelerated Android 13+ AGSL `RuntimeShader` backdrop refraction on the floating dock plus 1:1 thumb-tracking drag scrubbing with haptic detents across the dock, preset filters, White/Color toggle, routine filters, and settings bars.
- **White, Warm Glow, Color & Dynamic Modes** — Drag the glowing brightness dial directly, enable **Warm Glow** (dim-to-warm curve that shifts warmer as you dim), toggle **Brighter colors** (hardware white-LED blend), enter exact `#HEX` colors, or trigger 16 curated photographic presets (*Wake Up*, *Bedtime*, *Cozy*, *Focus*, *Candlelight*, *Fireplace*, *Movie*, *Tokyo*, and more) with adjustable speed.
- **Custom Mood Builder** — Customize brightness, warmth or RGB color, and pick either your own gallery photo (zero-permission Android Photo Picker, sanitized & EXIF-stripped) or any of the 16 built-in mood covers right inside the builder sheet.
- **Photo Mood Home Widgets (`2×1` to `4×4+`)** — Real native previews in your Android widget picker, launcher-matched corner radius (`system_app_widget_background_radius`), live ambient bulb glow, and progressive scaling from `2` photo cards (`2×2`) → `4` (`4×2`) → **`6` (`4×3`)** → **`8` (`4×4+`)**.
- **Quick Settings Tile** — Add the **Wicklux** tile to Android's Quick Settings panel to toggle your lights from the notification shade or lock screen without opening the app.
- **Clean for 1 lamp, ready for many rooms** — Stays uncluttered for a single bedroom bulb, and automatically switches to an adaptive multi-room overview with photo-backed slide-to-dim room cards and **All Off / All On** when a place has 2+ rooms.
- **Per-room local routines & sleep tools** — Schedule daily, weekday, or weekend routines targeting either the whole home or a specific room (runs locally via Android exact alarms), use a `15m / 30m / 60m` **Sleep fade** timer, or enable **Circadian warmth**.

---

## Getting started

1. **Download the app**
   Grab the latest `wicklux-v*.apk` from the [GitHub Releases](https://github.com/SayyakuHajime/wicklux/releases/latest) page and install it on any Android 9+ phone.
2. **Find your lights**
   Make sure your phone is on the same Wi-Fi as your bulbs, then open **Devices → Find nearby lights**.
   - **Philips WiZ bulbs** are discovered automatically in about a second.
   - **Bardi / Tuya devices** can be added with **`+`** using their local IP, Device ID, and local key.
3. **Keep widgets instant** *(recommended)*
   Open **Settings → Background reliability** to exempt Wicklux from Android battery sleep so home-screen widget taps always fire immediately.

---

## FAQ

**Do I need to create an account or sign in?**
No. Everything stays privately on your phone, and cloud backups are disabled by default so your local keys never leave your device.

**Can I still use my physical wall switch or the WiZ app?**
Yes. Whenever you open Wicklux, it automatically checks your lights over local Wi-Fi and updates the screen and widgets to match their real state.

**Does it work if my internet goes down?**
Yes — as long as your phone and bulbs are on the same local Wi-Fi router, Wicklux keeps working.

---

<details>
<summary><strong>For Developers</strong> — Architecture, Local Protocols &amp; Building from Source</summary>

### Architecture

```text
app/src/main/java/dev/wick/app/
├── domain/        # Immutable RoomState, PlaceItem, LightDevice, CustomMood, ScenePreset, WidgetPlan
├── protocol/      # ProtocolCodec (WiZ UDP 38899 + Tuya TCP 6668 v3.3/v3.4), LocalNetworkBinder, WizUdpAdapter, TuyaLanAdapter
├── data/          # SettingsStore (SharedPreferences JSON), MoodCoverStore (sanitized EXIF-stripped WebP), WickRepository
├── widget/        # Responsive RemoteViews WickWidgetRenderer (2x1..4x4+ Photo Mood Cards), goAsync() WickWidgetReceiver
├── tile/          # Android Quick Settings WickQuickTileService
├── scheduler/     # AlarmManager RoutineScheduler (with days-of-week repeat) & RoutineReceiver
└── ui/
    ├── theme/     # Dark/Light WickTheme tokens, WickMotion springs, WickHaptics
    ├── components/# LiquidGlass (AGSL RuntimeShader), SkyBackground, GlowingOrb, BrightnessArcDial, GlassTabs, WickSegmentedBar, RoomCardComponents, CustomMoodComponents, WickModalSheet
    └── screens/   # Home, Presets, Bedroom (Tune), Routines, Devices, Settings, WickRoot
```

### Supported Local Protocols
- **Philips WiZ (`WizUdpAdapter`)**: Local UDP `38899` (`getPilot` broadcast + strict RFC1918 `/24` unicast sweep fallback, `getSystemConfig` + `getModelConfig` hardware/Kelvin detection, `pulse` identify blink, `setPilot` dimming, Kelvin, RGB + white-LED `w` blend, `sceneId`, and dynamic `speed`), with MAC-based DHCP IP auto-recovery and a reused fast-path socket for smooth 60–120 Hz scrubbing.
- **Bardi / Tuya (`TuyaLanAdapter`)**: Local TCP `6668` (`tcpNoDelay = true`) for Tuya v3.3 (`AES-128-ECB + CRC32`) and v3.4 (`AES-128-ECB + HMAC-SHA256`), supporting white mode (DPS `20–23`), RGB color (DPS `24`), and smart plugs (DPS `1`).
- **Security**: Strict RFC1918 / link-local IPv4 validation (`ProtocolCodec.isValidLocalLanIp`), `android:allowBackup="false"`, `android:usesCleartextTraffic="false"`, zero-permission Android Photo Picker with raster MIME allowlist, pixel-bomb bounds caps, EXIF/GPS stripping, canonical path confinement (`MoodCoverStore`), and timeout-bounded `goAsync()` receivers.

### Build & Test
Requires **JDK 21** and **Android SDK (API 36)**.

```bash
# Run JVM unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`

</details>

---

## License

MIT — see [LICENSE](LICENSE).
