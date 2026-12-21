# TV Launcher

**A production-style Android TV home screen — stunning wallpaper, Jarvis voice assistant, live home panels, and 20 themes.**

Built by [Mayur Samak](https://github.com/MayurSamak) · Package `com.mytvhome` · Version 1.0

[![Build APK](https://github.com/MayurSamak/TV-Launcher/actions/workflows/build.yml/badge.svg)](https://github.com/MayurSamak/TV-Launcher/actions/workflows/build.yml)
[![Latest Release](https://img.shields.io/github/v/release/MayurSamak/TV-Launcher?label=latest%20APK)](https://github.com/MayurSamak/TV-Launcher/releases/latest)
[![Android TV](https://img.shields.io/badge/platform-Android%20TV-3DDC84)](#requirements)
[![Java](https://img.shields.io/badge/Java-17-orange)](#build-from-source)
[![Themes](https://img.shields.io/badge/themes-20-blueviolet)](#highlights)
[![Wallpapers](https://img.shields.io/badge/wallpapers-18%20%C3%97%208K-ff69b4)](#highlights)
[![Jarvis](https://img.shields.io/badge/Jarvis-voice%20assistant-00bfff)](#jarvis-voice-commands)

---

![TV Launcher home screen](docs/screenshot.jpg)

*Home screen — medium slim glass boxes, separate top icons and app tiles, Jarvis orb with no border, live side note, real Home Now.*

## Download

1. Open **[Releases](https://github.com/MayurSamak/TV-Launcher/releases/latest)**.
2. Download **`TV-Launcher.apk`** from Assets.
3. Copy it to the TV (USB / Send Files to TV / adb) and install it.
4. Open the launcher, tap **Set as default launcher**, and approve the one Android system dialog.

After that, power-on and the Home button open this launcher every time.

> No Release yet? Open the latest green run in the **Actions** tab and download the `MyTVHome-apk` artifact instead. Artifacts need a signed-in GitHub account.

---

## Highlights

- **Stunning home screen** — medium slim glass boxes over a full-screen wallpaper, high transparency, wallpaper stays itself. No colour wash.
- **18 wallpapers in 8K** (7680×4320) with a 30-minute carousel, crossfade, shuffle, and a wallpaper picker with thumbnails. Bigger source pixels first.
- **20 production themes** — Aura, Glass, Redblood, Floora, Pinkblossom, Ocean, Sunset, Graphite, Neon, Gold, Midnight, Aurora, Sakura, Lava, Ice, Forest, Royal Purple, Cyberpunk, Minimal White, Cinematic Black.
  - Theme = accent + shape + signature effect (halo, frost, vignette, petals, neon) on neutral dark glass.
  - Theme applies to **Home only**. Settings and inner screens stay neutral.
  - Top time/icons stay neutral white in every theme. Jarvis orb stays default blue, with no border/frame.
- **Separate everything** — top-right Monitor / Input / Wallpaper / Settings are four separate circular glass icons with the name below on a black pill. Bottom apps are separate tiles, no combined tab. Bottom navigation pills follow the selected theme.
- **Bottom apps row** — YouTube, Netflix, Prime Video, Hotstar, Disney+, Spotify, JioCinema, Zee5, SonyLIV, Play Store, Settings. Real installed icons when present, brand tiles otherwise.
- **Jarvis voice assistant** — tap the orb or say a command in English, Hindi, or Hinglish.
- **Live side note** — bigger live panel on Home, controlled from phone/PC through the built-in control website.
- **Real Home Now + Today** — real network, device, storage, RAM, weather, clock, and calendar. No fake numbers.
- **Guest mode** — apps, casting, cricket, and news only. Nothing private.
- **Default launcher** — HOME role request + boot receiver, so the TV returns home on power-on.

---

## Home Screen Layout

| Area | What is there |
|---|---|
| Top left | Date and live weather |
| Top right | Who's home, bell, **bold time**, Monitor / Input / Wallpaper / Settings icons (separate, name below) |
| Left | Today (weather + calendar) and the big **LIVE side note** |
| Centre | **HOME**, Jarvis orb (blue, no border), greeting, Jarvis suggestions |
| Right | Home Now — real device/network/storage, set-as-default option |
| Bottom | Separate app tiles, then Home · Jarvis · Lights · Media Wall · Music · Cricket · News · More · Settings pills |

---

![20 themes storyboard](docs/themes.jpg)

*Same wallpaper, different themes — neutral dark glass, accent and signature effect only, no colour wash. Top time/icons and Jarvis stay unchanged.*

## Jarvis Voice Commands

Tap the orb (D-pad OK) or open Jarvis and type. Examples:

| Say | What happens |
|---|---|
| `open YouTube` / `YouTube kholo` | Opens the app |
| `open Netflix` | Opens Netflix |
| `watch RRR on Netflix` | Opens Netflix search for the title — pick the result with the remote |
| `play Arijit Singh songs` | Spotify search, or YouTube search if Spotify is not installed |
| `go home` | Returns to Home |
| `weather` | Speaks the current Sirsi weather |
| `close YouTube` | Stops the app in the background and returns home |
| `theme Redblood` | Changes the Home theme |
| `next wallpaper` | Next wallpaper in the carousel |
| `remember that …` / `forget …` | Saves or removes a memory |
| `show input` / `show account` / `show settings` | Opens that screen |
| `help` | Lists commands |

Honest limits: Android does not let a launcher force-close another app's foreground process, and Netflix exposes search, not guaranteed autoplay. Jarvis says so instead of pretending.

---

## Assistant Features

- **Talks and listens** in English, Hindi, and Hinglish — voice or text, one shared memory.
- **Memory screen** — facts, preferences, and unfinished things. Add or delete on TV or from the control website.
- **Morning brief** — weather, unfinished items, side note, and check alerts, spoken on request or at the set time.
- **Checks every 30 minutes** — doors, leaks, internet. Silent unless it matters.
- **Day panel** — calendar/email summaries, car charge, investments summary.
- **Asks first** — locks, alarm, spending, and sending are queued for phone approval, never executed from the TV.
- **Hand gestures** — open palm to stop, two hands to zoom the memory map (actions wired; camera recognition needs a hand-tracking model).
- **Builds itself** — plan → phone approve → build → test queue. Nothing auto-installs.

Smart-home control, live calendar/email/car/investment feeds, presence, phone approvals, and gesture recognition run through a home server / Home Assistant. Until that server is connected, those panels are clearly labelled **sample only** — the TV never invents real-looking numbers.

---

## Real Data, Not Fake

- **Weather** — live Open-Meteo data for Sirsi (temperature, feels-like, humidity, wind).
- **Calendar** — real Android Calendar events after one in-app permission tap. No events means "No events today".
- **Home Now** — real Wi-Fi/Ethernet state and link speed, TV IP, device model, Android version, uptime, free storage and RAM, installed TV-apps count, current wallpaper number.
- **Inputs** — real TV inputs from `TvInputManager` when the TV exposes them; otherwise a labelled sample list. Some TVs only switch source from their own Source button, and the launcher says so.

---

## Control Website (Side Note + Remote Control)

The TV serves a single control page on your home Wi-Fi:

```text
http://<TV-IP>:8771/
```

The exact address is shown in Settings. From phone or PC you can set the live side note, send Jarvis commands, change wallpaper, jump screens, toggle guest mode, control lights/music, edit memory, and change language/brief/check settings.

- LAN only. **Never port-forward port 8771.**
- If a TV key is set in Settings, the API requires it.
- Big actions from the website still hit the approval gate.

---

## Guest Mode

Guest mode keeps only apps, casting, cricket, and news. Settings, Play Store, Lights, memory, and private panels are blocked — by remote and by voice. Unlocking needs the household PIN (salted SHA-256, 3 wrong tries = 5-minute lock).

---

## Requirements

- Android TV / Google TV device, Android 5.0+ (minSdk 21)
- D-pad remote
- Internet for weather and app deep links
- Optional: microphone for voice, Home Assistant / home server for smart-home features

---

## Install

### From Release (recommended)

Download `TV-Launcher.apk` from [Releases](https://github.com/MayurSamak/TV-Launcher/releases/latest), install it, then set it as the default launcher in-app.

### With adb

```bash
adb connect <TV-IP>:5555
adb install -r TV-Launcher.apk
```

### Set as default

Open the launcher → **Home Now → Set as default launcher** → approve the Android dialog once. Android requires that one system tap; no app can force itself default without it. On Xiaomi/Mi TV, also check Settings → Apps → Default apps → Home app if the dialog does not appear.

---

## Build From Source

Every push to `main` builds the APK in GitHub Actions and auto-creates a Release with `TV-Launcher.apk` attached — no manual upload, so the 25 MB web-upload limit never applies.

Local build:

```bash
cd MyTVHome
gradle assembleDebug --no-daemon
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Toolchain: Java 17 (Temurin), Gradle 8.4, compileSdk 34, targetSdk 28.

---

## Repository Structure

```text
TV-Launcher/
├── .github/workflows/build.yml      # Build APK + auto Release
├── MyTVHome/
│   ├── build.gradle
│   ├── settings.gradle
│   └── app/
│       ├── build.gradle
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── assets/
│           │   ├── control.html     # Phone/PC control website
│           │   └── wallpapers/8k/   # 18 wallpapers, 7680×4320
│           ├── java/com/mytvhome/
│           │   ├── AvanHomeActivity.java   # Home screen + screens
│           │   ├── MainActivity.java
│           │   ├── OrbView.java             # Jarvis orb (always blue)
│           │   ├── Theme.java               # 20 themes
│           │   ├── ThemeFxView.java         # Theme signature effects
│           │   ├── TopIconView.java         # Top-right vector icons
│           │   ├── VoiceCommandParser.java  # EN / Hindi / Hinglish
│           │   ├── Assistant.java
│           │   ├── AssistantStore.java      # Memory, brief, approvals
│           │   ├── ControlServer.java       # :8771 control website
│           │   ├── HomeStore.java           # Settings persistence
│           │   ├── BootReceiver.java        # Power-on home
│           │   └── wallpaper/WallpaperCarousel.java
│           └── res/
└── README.md
```

---

## Privacy & Safety

- The TV holds **no house passwords and no Home Assistant token** — only a revocable TV key for the home server.
- Locks and alarm are never controlled from the remote; they need phone approval.
- Calendar is read only after you grant permission, and only to show today's events.
- The control website is LAN-only. Do not expose it to the internet.
- Guest mode shows nothing private.

---

## Troubleshooting

| Problem | Fix |
|---|---|
| APK download "not found" | Sign in to GitHub first — artifacts and some downloads hide when logged out. Use Releases. |
| "File size too big: 25 MB" on upload | Do not upload the APK by hand. Push code; Actions builds and releases it automatically. |
| Home button opens the old launcher | Set default again in-app, or TV Settings → Apps → Default apps → Home app. |
| Voice does not listen | Grant microphone permission; if the TV has no recognizer, Jarvis falls back to typed commands. |
| Input switch does nothing | Some TVs only switch from their own Source button — use that, then press Home. |
| Weather/calendar empty | Check internet; tap "Allow calendar" once for events. |
| Control website does not open | Same Wi-Fi as the TV, use the exact `http://<TV-IP>:8771/` from Settings. |

---

## Roadmap

- Home Assistant live lights, scenes, and music
- Phone presence ("Is that you?") and one-time guest PIN approved on phone
- Live cricket and news feeds
- Camera hand-gesture recognition
- Hue / Sync Box edge lighting

---

## Credits

- Inspired by [Avan TV](https://dilgrover.github.io/avan-tv/) by dilgrover.
- Weather data by [Open-Meteo](https://open-meteo.com/).
- Wallpaper artwork belongs to its respective owners; included for personal TV use. If you fork this repo publicly, replace the wallpapers with your own.

## Author

**Mayur Samak** — CSE (Cyber Security) student and creator-developer.
GitHub: [@MayurSamak](https://github.com/MayurSamak)

## Licence

Personal project. Code is shared for learning and personal use; wallpaper and brand artwork remain the property of their owners.
