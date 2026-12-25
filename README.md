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
    <a href="#why-i-made-wicklux">Story</a> ·
    <a href="#screenshots">Screenshots</a> ·
    <a href="#what-you-can-do">Features</a> ·
    <a href="#getting-started">Get Started</a> ·
    <a href="#faq">FAQ</a>
  </p>
</div>

---

## Why I made Wicklux

Turning off a bedroom lamp should feel like flipping a switch, not waiting on a server.

Using the stock Philips WiZ app every day kept getting on my nerves. The delay between tapping a button and the light actually reacting felt way too long, and the interface always felt pretty meh: busy, dated, and not something I enjoyed opening at night.

I wanted a lighting app that responds right away over home Wi-Fi, feels calm and modern, and gives me home-screen widgets I can actually rely on when I'm half asleep. Since some setups also use Bardi / Tuya lamps, Wicklux supports those over local Wi-Fi too — all in one quiet app with no account required.

---

## Screenshots

| Home | Photographic Presets | Resizable Home Widgets |
| :---: | :---: | :---: |
| <img src="docs/media/screenshots/home.png" alt="Wicklux Home Screen" width="220" /> | <img src="docs/media/screenshots/presets.png" alt="Wicklux Presets Gallery" width="220" /> | <img src="docs/media/screenshots/widgets.png" alt="Wicklux Resizable Home-Screen Widgets" width="220" /> |

<details>
<summary><strong>More screenshots</strong> — Direct-Drag Dial, Routines &amp; Settings</summary>

<br />

| White &amp; Direct-Drag Dial | Routines Directory | Grouped Settings |
| :---: | :---: | :---: |
| <img src="docs/media/screenshots/tune-white.png" alt="Wicklux White & Direct-Drag Dial" width="220" /> | <img src="docs/media/screenshots/routines.png" alt="Wicklux Routines Directory" width="220" /> | <img src="docs/media/screenshots/settings.png" alt="Wicklux Settings Screen" width="220" /> |

</details>

---

## What you can do

- **Instant local Wi-Fi control (VPN-ready)** — Commands go straight from your phone to your lights over local Wi-Fi in milliseconds. Automatically binds local sockets to your Wi-Fi interface when a VPN is active, with a built-in recovery guide for strict lockdown VPNs. No cloud wait, no login, and no hub required.
- **AGSL Liquid Glass UI & Smooth Motion** — Hardware-accelerated Android 13+ AGSL `RuntimeShader` backdrop refraction on the floating tab dock (tap or drag smoothly across tabs), compositor-blurred bottom sheets, and smooth segmented preset filters.
- **White, Color & Dynamic Modes** — Drag the glowing brightness dial directly, slide smoothly from warm candle white (2000 K) to crisp daylight (6500 K), pick ambient RGB colors, or trigger 16 curated photographic presets (*Wake Up*, *Bedtime*, *Cozy*, *Focus*, *Candlelight*, *Fireplace*, *Movie*, *Tokyo*, and more) with adjustable speed.
- **Save your own photo moods** — Found a brightness and color you love? Tap **Save current** to create a personal photo mood card using either your own gallery photo (via Android's zero-permission Photo Picker, automatically sanitized & EXIF-stripped) or any of the 16 built-in mood covers.
- **Photo Mood Home Widgets (`2×1` to `4×4+`)** — Place a Wicklux widget on your home screen and resize it to any grid. Matches your launcher's exact corner curvature (`system_app_widget_background_radius`), casts a live ambient glow matching your bulb's color, and scales progressively from `2` photo cards (`2×2`) → `4` (`4×2`) → **`6` (`4×3`)** → **`8` (`4×4+`)**.
- **Quick Settings Tile** — Add the **Wicklux** tile to Android's Quick Settings panel to toggle your lights from the notification shade or lock screen without even opening the app.
- **Clean for 1 lamp, ready for many** — If you only have one bedroom bulb, Wicklux stays uncluttered. The moment you add more lamps, rooms, or even a second place (like *Kos* and *Family Home*), clean switchers appear automatically so you can control everything together or one lamp at a time.
- **Comfortable night routines** — Set daily, weekday, or weekend schedules, use a `15m / 30m / 60m` **Sleep fade** timer that dims your light gently to off, or enable **Circadian auto-warmth** so lights match the time of day when you turn them on.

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
    ├── components/# LiquidGlass (AGSL RuntimeShader), SkyBackground, GlowingOrb, BrightnessArcDial, GlassTabs, CustomMoodComponents, WickModalSheet
    └── screens/   # Home, Presets, Bedroom (Tune), Routines, Devices, Settings, WickRoot
```

### Supported Local Protocols
- **Philips WiZ (`WizUdpAdapter`)**: Local UDP `38899` (`getPilot` broadcast discovery + `setPilot` dimming, Kelvin, RGB, `sceneId`, and dynamic `speed`), with a reused fast-path socket for smooth 60–120 Hz scrubbing.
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
