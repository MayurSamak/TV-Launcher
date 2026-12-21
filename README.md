# TV Launcher

**A production-style Android TV home screen — stunning wallpaper, Jarvis voice assistant, live home panels, and 21 themes including Arc Orange.**

Built by [Mayur Samak](https://github.com/MayurSamak) · Package `com.mytvhome` · Version 1.0

[![Build APK](https://github.com/MayurSamak/TV-Launcher/actions/workflows/build.yml/badge.svg)](https://github.com/MayurSamak/TV-Launcher/actions/workflows/build.yml)
[![Latest Release](https://img.shields.io/github/v/release/MayurSamak/TV-Launcher?label=latest%20APK)](https://github.com/MayurSamak/TV-Launcher/releases/latest)
[![Android TV](https://img.shields.io/badge/platform-Android%20TV-3DDC84)](#requirements)
[![Java](https://img.shields.io/badge/Java-17-orange)](#build-from-source)
[![Themes](https://img.shields.io/badge/themes-21-blueviolet)](#highlights)
[![Wallpapers](https://img.shields.io/badge/wallpapers-18%20%C3%97%208K-ff69b4)](#highlights)
[![Jarvis](https://img.shields.io/badge/Jarvis-voice%20assistant-00bfff)](#jarvis-voice-commands)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

![Final approved home screen — more vertical space](docs/screenshot-latest-final.jpg)

![Ocean theme with Forza Horizon wallpaper](docs/screenshot-ocean-forza.jpg)


*Final approved home screen — white production icons, themed Today / Home Now / Live Side Note titles, Jarvis atom orb, Default Launcher in the app set, and more vertical space between the side panels, apps set, and Home/Jarvis set.*

## Contents

- [Download](#download)
- [Highlights](#highlights)
- [Home Screen Layout](#home-screen-layout)
- [Screenshots](#screenshots)
- [Jarvis Voice Commands](#jarvis-voice-commands)
- [Assistant Features](#assistant-features)
- [Real Data, Not Fake](#real-data-not-fake)
- [Control Website](#control-website-side-note--remote-control)
- [Guest Mode](#guest-mode)
- [Requirements](#requirements)
- [Install](#install) — [Release](#from-release-recommended) · [ADB](#install-with-adb-pc--tv) · [Set as default](#set-as-default)
- [Update](#update)
- [Uninstall](#uninstall)
- [Permissions](#permissions)
- [Build From Source](#build-from-source)
- [Repository Structure](#repository-structure)
- [Privacy & Safety](#privacy--safety)
- [Troubleshooting](#troubleshooting)
- [Known Limitations](#known-limitations)
- [FAQ](#faq)
- [Roadmap](#roadmap)
- [Contributing](#contributing)
- [Credits](#credits)
- [License](#license)

---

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
- **21 production themes** — Aura, Glass, Redblood, Floora, Pinkblossom, Ocean, Sunset, Graphite, Neon, Gold, Midnight, Aurora, Sakura, Lava, Ice, Forest, Royal Purple, Cyberpunk, Minimal White, Cinematic Black, Arc Orange.
  - Theme = accent + shape + signature effect (halo, frost, vignette, petals, neon) on neutral dark glass.
  - Theme applies to **Home only**. Settings and inner screens stay neutral.
  - Top time/icons stay neutral white in every theme. Jarvis orb stays default blue, with no border/frame.
- **Separate everything** — top-right Monitor / Input / Wallpaper / Settings are four separate circular glass icons with the name below on a black pill. Bottom apps are separate tiles, no combined tab. Bottom navigation pills follow the selected theme.
- **Bottom apps row** — YouTube, Netflix, Prime Video, Hotstar, Disney+, Spotify, JioCinema, Zee5, SonyLIV, Play Store, Settings, Default Launcher. Real installed icons when present, brand tiles otherwise.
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

## Screenshots

Different themes and wallpapers — same final layout, colour grading follows the selected theme:

| Theme | Wallpaper | Screenshot |
|---|---|---|
| Redblood | Iron Man | `docs/screenshot-latest-final.jpg` (final approved, top of this README) |
| Ocean | Forza Horizon | `docs/screenshot-ocean-forza.jpg` |
| Arc Orange | Iron Man | `docs/screenshot-arc-orange-ironman.jpg` |
| Aura | Thanos | `docs/screenshot-aura-thanos.jpg` |
| Redblood | Iron Man (earlier layout) | `docs/screenshot-redblood-ironman.jpg` |

![Ocean theme — Forza Horizon wallpaper](docs/screenshot-ocean-forza.jpg)

*Ocean theme (cyan to blue grading) with Forza Horizon wallpaper.*

![Arc Orange theme — Iron Man wallpaper](docs/screenshot-arc-orange-ironman.jpg)

*Arc Orange theme (orange to gold grading) with Iron Man wallpaper.*

![Aura theme — Thanos wallpaper](docs/screenshot-aura-thanos.jpg)

*Aura theme (lavender to cyan grading) with Thanos wallpaper.*

![Redblood theme — Iron Man wallpaper](docs/screenshot-redblood-ironman.jpg)

*Redblood theme (red to orange grading) with Iron Man wallpaper.*

![Six themes storyboard](docs/themes-storyboard-6.jpg)

*Six of the 21 themes on the same home layout — grading changes, wallpaper and top icons stay neutral.*

Earlier layout screenshots MAYUR picked (4, 5, 10, 11):

![Slim Jarvis home](docs/screenshot-4-slim-jarvis.jpg)

*Slim layout with Jarvis.*

![Medium glass Aura](docs/screenshot-5-medium-glass-aura.jpg)

*Medium slim glass boxes, Aura theme.*

![Separate apps and theme navigation](docs/screenshot-10-separate-apps.jpg)

*Separate app tiles, theme-coloured Home/Jarvis tab, production top icons.*

![Wallpaper neat fit](docs/screenshot-11-wallpaper-fit.jpg)

*Wallpaper neat fit, full home screen edge-to-edge.*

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

### Install with ADB (PC → TV)

Use this if USB / Send Files to TV is not convenient. The TV and PC must be on the **same Wi-Fi / LAN**.

#### 1. Install ADB on your PC

- **Windows:** Download **SDK Platform-Tools** from Google (`developer.android.com/tools/releases/platform-tools`), unzip it (for example to `C:\platform-tools`), then open that folder in PowerShell / Command Prompt. Or install with `winget install Google.PlatformTools`, then reopen the terminal.
- **macOS:** `brew install --cask android-platform-tools`
- **Linux (Debian/Ubuntu):** `sudo apt install adb`

Check it works:

```bash
adb version
```

#### 2. Turn on ADB debugging on the TV

1. TV **Settings → About** → tap **Build** 7 times to unlock Developer options (wording varies by brand).
2. **Settings → Developer options** → turn on **USB debugging** and, if shown, **Wireless debugging / Network debugging / ADB over network**.
3. Find the TV IP: **Settings → Network → Wi-Fi/Ethernet → IP address** (example `192.168.1.50`).

> Some TVs use a pairing code for Wireless debugging: choose **Pair device with pairing code** on the TV, then run `adb pair <TV-IP>:<pairing-port>` on the PC and enter the code shown. After pairing, use the normal connect port shown on the TV (often `5555`).

#### 3. Connect and install

Download `TV-Launcher.apk` from Releases to the PC first, then:

```bash
adb connect <TV-IP>:5555
adb devices
adb install -r TV-Launcher.apk
```

- `adb devices` should list the TV as `device` (not `offline` / `unauthorized`).
- Accept the **Allow USB/wireless debugging?** prompt on the TV if it appears, then run the install command again.
- `-r` reinstalls/updates while keeping app data.

Optional — start the launcher from the PC:

```bash
adb shell am start -n com.mytvhome/.AvanHomeActivity
```

#### ADB troubleshooting

| Problem | Fix |
|---|---|
| `adb: command not found` | Platform-Tools is not installed or not on PATH — reopen the terminal, or run `adb` from inside the unzipped `platform-tools` folder |
| `failed to connect` / `offline` | Same Wi-Fi on PC + TV, correct TV IP, Wireless/Network debugging ON; try `adb disconnect` then `adb connect <TV-IP>:5555` again |
| `unauthorized` | Accept the debugging prompt on the TV screen |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Old build was signed differently — uninstall the old launcher first, then install again |
| Port is not `5555` | Use the IP:port shown under Wireless debugging on the TV |

When finished, you can disconnect with `adb disconnect <TV-IP>:5555`. Turn Developer options / network debugging off afterwards if you do not use ADB regularly.

### Set as default

Open the launcher → **Home Now → Set as default launcher** → approve the Android dialog once. Android requires that one system tap; no app can force itself default without it. On Xiaomi/Mi TV, also check Settings → Apps → Default apps → Home app if the dialog does not appear.


---

## Update

The TV does **not** auto-update this launcher. To update:

1. Download the newest `TV-Launcher.apk` from [Releases](https://github.com/MayurSamak/TV-Launcher/releases/latest).
2. Install it over the old version (USB / Send Files to TV, or `adb install -r TV-Launcher.apk`).
3. Your themes, side note, memory, and settings are kept, because it is the same app (`com.mytvhome`) with the same signing.

Every push to `main` auto-builds and auto-creates a new Release, so the latest Release is always the newest build. If Android says the update is incompatible, the old build was signed differently — uninstall the old launcher first (see below), then install the new APK.

---

## Uninstall

> **Set another launcher as default first.** If this is the only/default home app and you remove it, some TVs show a black screen until a home app is chosen again.

1. TV **Settings → Apps → Default apps → Home app** → choose the stock launcher.
2. Press **Home** once and confirm the stock home screen opens.
3. **Settings → Apps → TV Launcher / MyTVHome → Uninstall**.

Or with ADB:

```bash
adb uninstall com.mytvhome
```

---

## Permissions

Only these Android permissions are declared in `AndroidManifest.xml`:

| Permission | Why it is needed |
|---|---|
| `INTERNET` | Weather, app deep links, home-server calls |
| `ACCESS_NETWORK_STATE` | Real Home Now network state |
| `ACCESS_WIFI_STATE` | Real Wi-Fi state and link speed in Home Now |
| `RECORD_AUDIO` | Jarvis voice commands (only when you tap the orb / mic) |
| `READ_CALENDAR` | Today's events in the Today panel (after you allow it) |
| `RECEIVE_BOOT_COMPLETED` | Return to this home screen on power-on |
| `KILL_BACKGROUND_PROCESSES` | Jarvis "close <app>" background stop |

No location, contacts, storage, camera, or SMS permission is requested. The camera feature is declared optional for future hand gestures and is not read by this build.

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
│           │   ├── Theme.java               # 21 themes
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
├── docs/                            # README screenshots
├── LICENSE                          # MIT (code only)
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

## Known Limitations

- **No TV auto-update** — download the new Release APK and install it over the old one.
- **Smart-home panels are sample-only** until a home server / Home Assistant is connected. Lights, car, energy, calendar/email feeds, presence, and phone approvals need that server.
- **Netflix / Prime / Hotstar voice open** goes to title search; the streaming apps do not expose guaranteed autoplay, so you pick the result with the remote.
- **"Close app"** stops the app in the background and returns home. Android does not let a launcher force-close another app's foreground process without accessibility/device-admin.
- **Input switching** depends on the TV. Some TVs only switch source from their own Source button.
- **Hand gestures** — stop/zoom actions are wired, but camera hand-tracking recognition is not in this build yet.
- **Wallpapers are 8K upscales** (7680×4320 files) from smaller source images, so they are not native 8K detail.
- **Voice** needs a speech recognizer on the TV; without one, Jarvis falls back to typed commands and chips.

---

## FAQ

**Is it free?**
Yes. The code is MIT licensed (see [License](#license)). Download the APK from Releases — there is no account, ads, or paid tier in the app.

**Will it work on my TV?**
Any Android TV / Google TV device on Android 5.0+ with a D-pad remote. Fire TV and other Android boxes may work, but the default-home behaviour varies by brand.

**Does it replace my TV's home screen permanently?**
No. It becomes default only after you approve Android's one system dialog, and you can switch back any time in TV Settings → Apps → Default apps → Home app.

**Why is the APK about 52 MB?**
Most of the size is the 18 bundled 8K wallpapers. The code itself is small.

**Why can't I upload the APK to GitHub by hand?**
GitHub's web upload limit is 25 MB per file. That is why Actions builds the APK and attaches it to a Release automatically — never upload the APK manually.

**Do I need Home Assistant?**
No. Home, apps, wallpapers, themes, Jarvis app commands, weather, calendar, side note, and guest mode work without it. Only real lights/scenes/music and live home data need a home server.

**Is my data sent anywhere?**
Weather comes from Open-Meteo. Calendar is read on the TV after you allow it. The control website is LAN-only on your home Wi-Fi. The TV holds no house passwords and no Home Assistant token.

**Can guests see my things?**
No. Guest mode shows only apps, casting, cricket, and news, and blocks Settings, Play Store, Lights, and memory by remote and by voice.

---

## Roadmap

- Home Assistant live lights, scenes, and music
- Phone presence ("Is that you?") and one-time guest PIN approved on phone
- Live cricket and news feeds
- Camera hand-gesture recognition
- Hue / Sync Box edge lighting


---

## Contributing

Issues and pull requests are welcome.

1. Fork the repo and create a branch from `main`.
2. Keep changes focused — one feature or fix per pull request.
3. Match the existing style: plain Java, no new heavy dependencies, D-pad focus must keep working on every control.
4. Test on a real Android TV / Google TV device if you can, and say in the pull request what you tested (device, Android version, remote/mic).
5. Do not commit APKs, keystores, passwords, tokens, or copyrighted wallpaper/brand artwork. Replace wallpapers with your own in forks.
6. Every push to `main` auto-builds and auto-releases, so keep `main` buildable.

Found a bug? Open an [issue](https://github.com/MayurSamak/TV-Launcher/issues) with your TV model, Android version, what you pressed/said, and what happened. For a security problem, do not post tokens or private addresses in a public issue.

---

## Credits

- Inspired by [Avan TV](https://dilgrover.github.io/avan-tv/) by dilgrover.
- Weather data by [Open-Meteo](https://open-meteo.com/).
- Wallpaper artwork belongs to its respective owners; included for personal TV use. If you fork this repo publicly, replace the wallpapers with your own.

## Author

**Mayur Samak** — CSE (Cyber Security) student and creator-developer.
GitHub: [@MayurSamak](https://github.com/MayurSamak)

## License

The **code** in this repository is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for the full text. You may use, copy, modify, merge, publish, distribute, sublicense, and sell copies of the code, as long as the copyright and permission notices are kept. The software is provided "as is", without warranty.

**Not covered by MIT:** the bundled wallpaper images and any movie/series/game/brand artwork or logos. Those belong to their respective owners and are included for personal TV use only. If you fork or redistribute this project publicly, replace the wallpapers and brand artwork with your own.
