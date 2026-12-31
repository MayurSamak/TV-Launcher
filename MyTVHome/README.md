# TV Launcher

**A production-style Android TV home screen — stunning wallpaper, Jarvis voice assistant, live home panels, and 25 themes including Gradient Pink-Orange and Arc Orange.**

Built by [Mayur Samak](https://github.com/MayurSamak) · Package `com.mytvhome` · Version 2.3

[![Build APK](https://github.com/MayurSamak/TV-Launcher/actions/workflows/build.yml/badge.svg)](https://github.com/MayurSamak/TV-Launcher/actions/workflows/build.yml)
[![Latest Release](https://img.shields.io/github/v/release/MayurSamak/TV-Launcher?label=latest%20APK)](https://github.com/MayurSamak/TV-Launcher/releases/latest)
[![Android TV](https://img.shields.io/badge/platform-Android%20TV-3DDC84)](#requirements)
[![Java](https://img.shields.io/badge/Java-17-orange)](#build-from-source)
[![Themes](https://img.shields.io/badge/themes-25-blueviolet)](#highlights)
[![Wallpapers](https://img.shields.io/badge/wallpapers-18%20%C3%97%208K-ff69b4)](#highlights)
[![Jarvis](https://img.shields.io/badge/Jarvis-voice%20assistant-00bfff)](#jarvis-voice-commands)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

![Latest screenshot — v2.3 Home, Today + Live Side Note + Home Now](docs/latest.jpg)

*Latest screenshot — v2.3 Home (2026-12-31): TODAY (left) + LIVE SIDE NOTE below it above the big app tiles + HOME NOW (right), big real TV app tiles, Set as default launcher reachable, top Settings icon focused white/bold.*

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

- **Lightweight by design** — plain Java, source about 1.3 MB, only one library dependency (ZXing, for the QR code), release build minified + resources shrunk, no heavy framework. Wallpaper is decoded on a background thread, sampled to the TV's real resolution and capped (not oversized 8K bitmaps in memory), thumbnails decode one-by-one, no invisible 60 fps layers, cached installed-app list, single-drawable glass with no heavy shadows. Most of the APK size is the bundled wallpapers, not the code.
- **Auto-fit size** — layout scales to the real screen, so nothing is half-cut on 720p, 1080p or 4K TVs of any size. Android 7.0+ (minSdk 24 — the accurate floor for the APIs used).
- **Full wallpaper, transparent glass** — wallpaper neat edge-to-edge full screen; Today, Live Side Note and Home Now are transparent glass with **no white border**, so the wallpaper shows through every section. No glass bar behind the top row, app row or dock.
- **18 wallpapers** with a 30-minute carousel, crossfade and shuffle. Each wallpaper is centre-cropped and decoded exactly to the TV resolution — full screen, no stretch, no bars, no half image.
- **25 production themes** — Gradient Pink-Orange, Aura, Glass, Redpill, Flower Lotus, Redblood, Ocean, Sunset, Mint, Gold, Midnight, Floora, Pinkblossom, Graphite, Neon, Aurora, Sakura, Arc Orange, Lava, Ice, Forest, Royal Purple, Cyberpunk, Minimal White, Cinematic Black.
  - Panels stay neutral transparent glass — no colour wash over the wallpaper.
  - Colour lives on the selected dock pill, the **Set as default launcher** oval button and panel-title accents. Gradient Pink-Orange grading: light pink `#F58C9D` → coral-red `#F26060` → orange `#F78E3B`.
  - Top icons are white in every theme — theme colour never touches them; the focused top icon is a bold white disc with a dark glyph (v2.2). Jarvis orb stays fixed blue, with no border/frame.
  - **Changing theme keeps your wallpaper** — the theme applies in place with no screen restart, so the same wallpaper, same screen and your place in the list stay. Theme choice and a manually chosen wallpaper are saved on the TV and survive restart.
- **Top 5 icons** — Monitor · Input · Wallpaper · Theme · Settings: neat, same size, centred in their circles, straight line over Home Now, labels aligned, white/bold highlight only (no theme colour). Each opens one full section; Back/✕ returns Home. No glass behind them.
- **Apps — only "+" to start, BIG tiles** — no pre-set app row. The row starts with a single separate **+ Add app** tile, same big size (168×116dp, 72dp icon) as added apps. Tap it to pick from your installed TV apps; added apps show their **real original icons** big, launch the real app, and stay in the order you added them. Remove one in **+ Add app** (tap the pinned app again) — hold-OK is Jarvis only and never deletes an app (v2.2). App tiles are separate with gaps — no tab/bar behind them.
- **One combined oval dock** — Home · Jarvis · Lights · Media · Music · Cricket · News · More · Settings in a single oval capsule on the wallpaper, with a clear gap between options so pills never touch or overlap. Big readable labels with full-size drawn vector icons (visible on every TV font).
- **Icon pack everywhere** — every option has its own proper vector icon: dock, More, Settings, Jarvis suggestion chips, section buttons, Lights/Input tiles and Add-app. No blank/clipped icons and no text-only options where an icon belongs.
- **Explicit D-pad focus, clearly highlighted** — Left/Right moves in order and stops at the ends (no wrap, no jump back to Home): dock Home → Jarvis → Lights → … → Settings. Inside a section, Left/Right steps through every option in row order (Right on the 4th card goes to the next row, so all 4 are reachable), Up/Down goes to the nearest column, and the panel scrolls to follow focus; Down from a section lands on that screen's dock tab, Up from the dock returns into the section, and Back returns Home. The option you are about to click is unmistakable: on Home a **theme-gradient pill in the exact shape of the option** (true oval in the dock); inside sections a **white glossy row/card with black text and a theme-colour edge**, like a real TV Inputs dropdown. Changing theme recolours the highlighted option to that theme — there is never confusion about where you are.
- **Glossy glass section options** — every option inside every section (Wallpaper, Input, Theme, Settings, Add App, More, Lights, Jarvis…) is dark grey glossy glass with a top shine, subtle border and white text/icons; the focused option is a white glossy row with black text/icon and only a theme-colour edge. Home screen and layout unchanged.
- **One full section only (v2.2)** — clicking any option opens ONE full section: no inner card/tab, no double panel, no header/dock tab around it; Back/Close returns Home. Options inside are equal dark cards/buttons with a clear gap (16dp in Apps), real app icons and names.
- **No overlap** — Jarvis suggestion chips have a clear 16dp gap and dock pills a clear 10dp gap, with no focus enlargement, so neighbouring options never touch.
- **Jarvis OFF by default** — no wake listening at start, and auto-ask is off unless you turn it on from the control website (then it is honoured on the next launcher open). Jarvis activates on **hold-OK (600 ms)**, the remote mic key, the Jarvis tab mic, or the phone/PC control website. On app open it only speaks the greeting: *"Hey, User. Welcome to Launcher!"*
- **Opening splash + new icon** — the yellow Need for Speed car photo shows immediately when the app opens and fades after about 2.2 s (any key/tap skips); after that, only the wallpaper carousel. New red/blue app icon, round/adaptive icon and TV banner.
- **Lightweight transitions** — 200–240 ms fade/rise/scale for popups, tabs and returning Home; hardware transforms only, no heavy blur, so low-end TVs stay smooth.
- **Live side note — always on Home (v2.3)** — LIVE SIDE NOTE card below TODAY, above the app tiles, controlled from phone/PC through the built-in control website. With no note set it shows "No note yet — Add a note from phone / PC control" instead of disappearing; guest mode shows no private note text.
- **Real Home Now + Today** — real network, device, storage, RAM, clock and calendar. **Real weather** from Open-Meteo (Sirsi): fetched on open, refreshed every 30 minutes, cached and shown instantly; only a never-loaded offline state is labelled offline. No fake numbers, no "SAMPLE" on real data.
- **Music / Cricket / News work** — real buttons: Open Spotify, Music on YouTube, Cricket live/highlights on YouTube, News live/top news on YouTube. Lights and live scores/headlines stay sample-labelled until a home server is connected.
- **Guest mode** — apps, casting, cricket, and news only. Nothing private. Guest mode and the wrong-PIN lockout persist across restart/recreate, guest-on needs a household PIN set first (no trap), and the phone control page is guest-gated too.
- **Default launcher** — HOME role request + boot receiver, so the TV returns home on power-on.

---

## Home Screen Layout

| Area | What is there |
|---|---|
| Top left | Date/day (same size as the time) and live weather |
| Top right | Home label, **time**, then the **top 5 icons** — Monitor · Input · Wallpaper · Theme · Settings — neat straight line over Home Now, directly on the wallpaper, no glass behind |
| Left | **Today** (real weather + calendar + clock) and **Live Side Note** — transparent glass, no border |
| Centre | Single **HOME** heading, Jarvis orb (blue, no border, OFF until hold-OK), **JARVIS SUGGESTS** centred with suggestion chips in one neat row, no overlap |
| Right | **Home Now** — real Wi-Fi, device, storage/RAM, installed apps, default-launcher state, and the oval gradient **Set as default launcher** button |
| Bottom | Separate app tiles starting with only **+ Add app** (real icons for apps you add), then the **one combined oval dock**: Home · Jarvis · Lights · Media · Music · Cricket · News · More · Settings — clear gaps, gradient-pill highlight on the option you are about to click |

---

## Screenshots

![Latest screenshot — v2.3 Home, Today + Live Side Note + Home Now](docs/latest.jpg)

**Latest screenshot — v2.3 Home (2026-12-31)** — TODAY + LIVE SIDE NOTE (below Today, above apps) + HOME NOW all visible, big real TV app tiles, Set as default launcher reachable, top Settings icon white/bold.

![Full section — Add App](docs/full-section.jpg)

**One full section (v2.2)** — clicked option opens one full section only: no inner tab, no double panel, no dock/header tab.

![Default launcher choice](docs/default-launcher.jpg)

**Default launcher lock/unlock (v2.2)** — choose MS TV Launcher to lock Home to it, or the TV launcher to unlock/reverse. System chooser look varies by TV.

![Input glossy glass](docs/input-glossy.jpg)

**Input (v2.0)** — glossy glass options like a real TV Inputs dropdown; focused HDMI 1 is the white row with black text.

![Theme glossy glass](docs/theme-glossy.jpg)

**Themes (v2.0)** — 4 per row, 4th focused white with its theme edge; theme swatches unchanged.

![Section panel — Apps](docs/section-apps.jpg)

**Section panel (v1.7)** — opening a section shows one solid dark panel only, home screen not seen behind it; equal app cards with real icons and a clear gap.

![Theme change keeps wallpaper](docs/theme-same-wallpaper.jpg)

**Theme change (v1.7)** — theme applies in place; the same wallpaper stays.

![More options icon pack](docs/more-option-icons.jpg)

**More options (v1.8)** — every option has its own icon; the focused option is a theme-gradient shape with a white edge.

![Fourth build](docs/build-04.jpg)

**Fourth build** — 20 themes + top 4 icons: Monitor · Input · Wallpaper · Settings. Theme: Pinkblossom · Wallpaper: wallpaper-17.

![Fifth build](docs/build-05.jpg)

**Fifth build** — Jarvis orb fixed blue, slim-frame home layout. Theme: Ocean · Wallpaper: wallpaper-26.

![Tenth build](docs/build-10.jpg)

**Tenth build** — Bigger LIVE side note, HOME only, bold time, named top icons. Theme: Midnight · Wallpaper: wallpaper-31.

![Eleventh build](docs/build-11.jpg)

**Eleventh build** — Separate top icons, real Home Now/Today, Set as default launcher. Theme: Aurora · Wallpaper: wallpaper-32.

![Previous build](docs/build-21.jpg)

**Previous build (v1.0)** — White icons, themed titles, no underline, Jarvis photo orb, aligned top icons, more vertical space, QR/PIN remote. Theme: Redblood · Wallpaper: wallpaper-37 Iron Man Red.

## Jarvis Voice Commands

Jarvis is **OFF at start** by default — no wake listening, and auto-ask only if you turned it on from the control website (honoured on the next open). "Lights band karo" turns lights off; it does not put Jarvis to sleep. Activate it with **hold-OK (600 ms)**, the remote mic key, the Jarvis tab mic, or the phone/PC control website, then speak or type. On app open Jarvis only speaks the greeting *"Hey, User. Welcome to Launcher!"* Examples:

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
- **Home Now** — real Wi-Fi/Ethernet state and link speed, device model, Android version, uptime, free storage and RAM, installed TV-apps count, current wallpaper number. No TV IP / control address on Home (guest or normal) — that lives only in Settings → Phone Remote.
- **Inputs** — real TV inputs from `TvInputManager` when the TV exposes them; otherwise a labelled sample list. Some TVs only switch source from their own Source button, and the launcher says so.

---

## Control Website (Side Note + Remote Control)

**Easy open — QR / PIN, no typing IP:**

1. On TV: top-right **Settings icon → ▦ Phone Remote — QR + PIN** (first button). Also in **More → Remote** and **Jarvis → Phone Remote QR**. Big QR + 6-digit one-time PIN + address are shown.
2. **Phone:** scan the QR with the camera (same Wi-Fi). The smart remote opens; type the PIN shown on the TV (QR carries no PIN — a photographed QR is useless). Then browser menu → **Add to Home Screen** — next time it opens like an app, one tap.
3. **PC:** open `http://<TV-IP>:8771/` (address shown with the QR), enter the PIN once, tap **Connect**. Session lasts 4 hours, then pair again.
4. Remote: D-pad/OK/Back/Home, volume, media, numbers, keyboard typing, touchpad mouse, app shortcuts — plus side note, Jarvis, wallpaper, theme, guest, lights/music, memory, settings below it.
5. **Disconnect = auto-reset:** tap **Disconnect** on the phone/PC page, or **Disconnect all + New PIN** on the TV Remote screen. Every device session ends immediately, the PIN changes, and the TV shows the fresh PIN — the next device pairs as a brand-new session with the new PIN. The old PIN and old tokens are useless.

- LAN only. **Never port-forward port 8771.** The TV IP/QR/PIN are shown only inside Settings → Phone Remote, never on the home screen.
- Wrong PIN 5 times = 5-minute lock for that device; 15 wrong from anywhere = 10-minute global lock and the PIN changes. PIN is one-time and expires after 10 minutes. Sessions are 256-bit, stored hashed, expire after 4 hours (max 4), and work only from the paired device's IP address.
- Big actions from the website still hit the approval gate.

---


## Guest Mode

Guest mode keeps only apps, casting, cricket, and news. Settings, Play Store, Lights, memory, and private panels are blocked — by remote, by voice, and on the phone control page (memory/settings/theme/apps/mic/text/mouse blocked there in guest mode; navigation, volume, music and next-wallpaper still work). Unlocking needs the household PIN (PBKDF2-HMAC-SHA256, 120k rounds, 3 wrong tries = 5-minute lock). Guest mode and the lockout persist across restart/recreate, guest-on requires a household PIN set first (otherwise it stays off and says set a PIN first — never a trap), and Settings who's-home updates guest mode live. Guest mode cannot be turned off from the website or by voice.

---

## Requirements

- Android TV / Google TV device, **Android 7.0+** (minSdk 24) — the accurate floor: the code uses API 23/24 APIs (AndroidKeyStore AES-GCM, active-network checks), so older Android versions are not claimed
- **Any screen size/resolution** — 720p, 1080p and 4K auto-fit, nothing half-cut
- Non-Android TVs (Samsung Tizen, LG webOS) cannot install APKs, so this launcher cannot run there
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

Open the launcher → **Home Now → Set as default launcher** (D-pad: Right from the **Next wallpaper** chip, or Down from the top Settings icon; OK clicks it) → choose **MS TV Launcher** in the Android dialog to lock Home/power-on to it, or Cancel / the TV launcher to keep/unlock the TV home. Reversible any time: tap **Default launcher settings** in Home Now/Settings, or TV Settings → Apps → Default apps → Home app, and pick the other launcher. Android requires that one system tap; no app can force itself default without it.


---

## Update

The TV does **not** auto-update this launcher. To update:

1. Download the newest `TV-Launcher.apk` from [Releases](https://github.com/MayurSamak/TV-Launcher/releases/latest).
2. Install it over the old version (USB / Send Files to TV, or `adb install -r TV-Launcher.apk`).
3. Your themes, side note, memory, and settings are kept, because it is the same app (`com.mytvhome`) with the same signing.

Every push to `main` auto-builds and auto-creates a new Release, so the latest Release is always the newest build. If Android says the update is incompatible, the old build was signed differently — uninstall the old launcher first (see below), then install the new APK.

**After installing an update, quick test:** ① dock Left/Right Home → Jarvis → … → Settings, gradient pill clearly on one option, pills not touching; ② chips below JARVIS SUGGESTS separated, no overlap; ③ open Apps/Theme/Wallpaper — solid dark section panel, home not seen behind; ④ change theme — same wallpaper stays, highlight recolours; ⑤ More/Settings icons all visible; ⑥ Settings → Phone Remote QR/PIN still pairs, Disconnect ends the session; ⑦ Home button still opens this launcher.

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
| `RECORD_AUDIO` | Jarvis voice commands (only after hold-OK / mic activation — Jarvis is OFF at start) |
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

Toolchain: Java 17 (Temurin), Gradle 8.4, compileSdk 34, targetSdk 34, minSdk 24. Only dependency: ZXing core 3.5.3 (QR code). Release build: minify + shrinkResources on.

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
│           │   ├── Theme.java               # 25 themes
│           │   ├── ThemeFxView.java         # Theme signature effects
│           │   ├── TopIconView.java         # Top 5 vector icons
│           │   ├── DockIconDrawable.java    # Dock vector icons
│           │   ├── PanelIconView.java       # Today/Home Now row icons
│           │   ├── VoiceCommandParser.java  # EN / Hindi / Hinglish
│           │   ├── Assistant.java
│           │   ├── AssistantStore.java      # Memory, brief, approvals
│           │   ├── ControlServer.java       # :8771 control website
│           │   ├── HomeStore.java           # Settings persistence
│           │   ├── BootReceiver.java        # Power-on home
│           │   └── wallpaper/WallpaperCarousel.java
│           └── res/
├── docs/                            # README screenshots (latest.jpg = v2.0 section; home unchanged in v2.1)
├── LICENSE                          # MIT (code only)
└── README.md
```

---

## Privacy & Safety

- The TV holds **no house passwords and no Home Assistant token** — only a revocable TV key for the home server, stored AES-256-GCM encrypted in AndroidKeyStore (never plaintext, never a website credential).
- Locks and alarm are never controlled from the remote; they need phone approval.
- Calendar is read only after you grant permission, and only to show today's events.
- The control website is LAN-only. Do not expose it to the internet, and **never port-forward port 8771**.
- Phone pairing is protected: the QR carries **no PIN** (type the 6-digit one-time PIN shown on the TV; it expires in 10 minutes), sessions are hashed, expire after 4 hours (max 4) and work only from the paired device's IP. **Disconnect** ends every session immediately and rotates the PIN, so old PINs/tokens are useless. The TV IP/QR/PIN appear only inside Settings → Phone Remote, never on the home screen.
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
| Focus looks lost / wrong option highlighted | Inside sections the highlighted option is the white glossy row with black text; on Home it is the theme-gradient pill. v2.0: every option is reachable Left/Right in row order and the panel scrolls to follow focus. Press Back to return Home. |
| Wallpaper changed after picking a theme | It should not (v1.7+): theme applies in place and keeps the same wallpaper. If it changed, you are on an older APK — install the latest Release. |
| Icons blank or options overlapping | Fixed in v1.8/v1.9 — install the latest Release APK over the old one. |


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
Any Android TV / Google TV device on Android 7.0+ with a D-pad remote. Fire TV and other Android boxes may work, but the default-home behaviour varies by brand.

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

## v2.3 — 2026-12-31 (Today / Live Side Note / Home Now restored on Home)

- **MAYUR catch fixed** — TODAY (left), LIVE SIDE NOTE below it above the big app tiles, and HOME NOW (right) are always shown on Home, exactly the previous home layout. Root cause: with no note set the Live Side Note panel was `GONE`, so on a fresh TV the whole card was missing; uncapped calendar events could also grow TODAY and push the note off screen.
- **Live Side Note always visible** — no note = honest "No note yet" placeholder (add from phone/PC control); a real note replaces it live; guest mode hides private note text.
- **Today capped** — one calendar row (first event + "+N more today"), so Today can never push the Live Side Note off Home.
- Big app tiles, Set-as-default lock/unlock, white/bold top icons and one-full-section behaviour unchanged from v2.2. Fixed in code + javac-compiled; on-TV test is the proof. Screenshot is a preview render of the v2.3 home layout.

## v2.2 — 2026-12-31 (focus/back/more + on-TV catches)

- **More reachable** — More's horizontal scroller no longer traps D-pad focus; all 15 More buttons are reachable Left/Right (collectors recurse into scroll containers, containers never take focus).
- **Back/Home** — Back in a section returns Home; Back on Home is consumed (launcher never exits). Home button while a section is open returns Home.
- **Hold-OK safe** — pinned app tiles have no long-press delete; hold-OK wakes Jarvis only. Remove apps in + Add app (tap pinned app again).
- **Remote/Checks open at top** — QR/PIN stays visible; focus lands on Close/top without scrolling past it.
- **No focus yank** — weather refresh and theme apply preserve the focused chip/panel/app-tile spot instead of jumping to Home.
- **Chips/voice do what they say** — Lights warm sets all rooms warm then opens Lights; Next wallpaper chip and voice "next wallpaper" advance the wallpaper; Try it weather preview is now visible inside the card.
- **Safe opening focus** — Memory/Approvals open on Back home, never on Delete/Cancel request.
- **Honest Save** — Settings Save rejects an invalid home-server URL or PIN with a named message (nothing silently dropped/erased); brief time is validated as HH:mm.
- **Set as default launcher reachable + reversible** — Right from Next wallpaper chip / Down from top Settings icon lands on it, OK opens the HOME-role choice: MS TV Launcher = lock, TV launcher/Cancel = unlock/keep. Already-default opens the system Home-app chooser to switch back.
- **Big home app tiles** — added apps + Add app are big real TV tiles (168×116dp, 72dp real icon, 15sp label).
- **Top icons white/bold only** — Monitor/Input/Wallpaper/Theme/Settings never take theme colour; focused = bold white disc, dark glyph.
- **One full section only** — clicked option opens one full section: no inner card/tab, no double panel, no header/dock tab around it; Back/Close returns Home.
- Fixed in code + javac-compiled against android.jar (UTF-8) + parser/validation checks; on-TV test is the proof. Screenshots are preview renders of the v2.2 layout.

## v2.1 — 2026-12-31 (production audit fixes, no home/layout change)

- **Guest mode fixed** — guest-on and the wrong-PIN lockout now persist across recreate/restart (before, recreating the screen silently left guest mode and restarting cleared the lockout). Guest-on requires a household PIN set first; with no PIN it stays off and says set a PIN first instead of trapping the owner. Settings who's-home now updates guest mode live (nobody home = guest on now, with a PIN).
- **No IP on Home** — the TV IP / control address was shown in Home Now (guest and normal) despite the docs saying never; removed. It lives only in Settings → Phone Remote (QR + PIN), which guests cannot open. Home layout unchanged, only that text line.
- **Accurate minSdk** — 21 → 24 (Android 7.0+). The code uses API 23/24 APIs, so the Android 5 claim was wrong.
- **Phone remote guest gate + honest results** — in guest mode the control page can only use guest screens, music, next wallpaper and navigation/volume/media keys; memory, settings, theme, apps, Jarvis wake/auto, side note, lights, commands, typed text, mouse, number keys and the remote mic are blocked (state stays guest-redacted, disconnect still works). Fixed control.html "Media Wall" (Apps silently went Home) and memory kind "unfinished" (silently saved as fact). The Remote/Checks PIN screen refreshes itself before the PIN expires, so it never shows a dead PIN. Control actions now return their actual success instead of blanket "accepted".
- **Jarvis** — "lights band karo" / "music band karo" no longer put Jarvis to sleep (the generic "band karo" sleep check ran first). Auto-ask is honoured when turned on from the control website; default stays OFF.
- **Leaks** — onDestroy now stops the 30-minute weather refresh, shuts down the thumbnail executor and cancels queued thumbnail decodes; wallpaper stop cancels in-flight decode/animations.
- **Honest sample labels** — hardcoded Music/Cricket/News/Brief/Day/Security (and Car/Energy/Prayer) are always labelled sample, whatever the sample-data toggle says.
- **Wallpaper Add/Delete** — a picked custom image now actually joins and shows in the carousel (before it was saved and never used); deleting it removes it and releases its permission; deleted built-ins can be restored; the last wallpaper cannot be deleted; guests cannot Add/Delete/Restore.
- Home screen/layout, focus behaviour (`bringToFront` still unused) and security design unchanged. Fixed in code + javac-compiled against android.jar; on-TV test is the proof.

## v2.0 — 2026-12-31 (glossy glass sections + all options reachable)

- **Glossy glass section options** — only the options inside sections changed (home screen/layout unchanged): dark grey glossy glass with top shine, subtle border, white text/icons in every section (Wallpaper/Input/Theme/Settings/Add App/More/Lights/Jarvis/…). Focused option = white glossy row/card, black text/icon, theme-colour edge only, like the reference Inputs dropdown (HDMI 1).
- **Add App all-4 fix (root cause)** — focused cards/buttons used `bringToFront()` inside a LinearLayout row, which reorders children: the focused option slid to the end of its row, so a 4-option row could only be clicked on 2. Removed everywhere; focus lift is now translationZ only, order never changes.
- **Deterministic section navigation** — Left/Right steps through every option in row order (Right on 4th → next row 1st, Left on 1st → row above 4th), Up/Down nearest column, Down from last row → dock tab, Up from dock → last section row. Panel/horizontal rows scroll to follow focus (focus can no longer hide below the fold or off the side). Same-screen rebuilds (pin/unpin app, wallpaper, Lights, theme) return focus to the same option. Input tiles wrap 3 per row (6 in one row clipped behind the popup). Home side-panel buttons (Allow calendar / Set as default) are now D-pad reachable.
- Layout, home screen, wallpaper behaviour and security design unchanged. Fixed in code + focus-graph tested; on-TV test is the proof.

## v1.9 — 2026-12-31 (Jarvis overlap fix)

- **No overlap below Jarvis** — suggestion chips under JARVIS SUGGESTS now have a clear 16dp gap between equal cells and no focus scale, so neighbouring pills never touch/overlap.
- **Dock pills separated** — bottom dock options have a clear 10dp gap and no focus scale; the focused Jarvis gradient pill no longer touches the Home pill.
- Layout, gradient focus, icons, D-pad navigation, wallpaper behaviour and security design unchanged.

## v1.8 — 2026-12-31 (option icon pack + theme-gradient clicked shape)

- **Icon pack everywhere** — bottom dock icons are full-size (20dp) with intrinsic bounds so they cannot render blank/clipped, and every other option now has its own proper vector icon: More (Remote/Memory/Brief/Checks/Build/Gestures/Car/Energy/Security/Prayer/Try it/Themes/Account), Settings, Jarvis chips, section buttons, Lights/Input tiles, Add-app and app-icon fallbacks. No text-only options where an icon belongs.
- **Clicked/focused shape fixed** — the focused option keeps its exact correct shape (true oval pill in the dock, same corner radius as unfocused in sections/tiles/cards, no shape jump) and is filled with the **applied theme gradient** + white edge; app cards/tiles and text fields get a theme-gradient ring in the exact card shape. Top icons focus as a theme-gradient disc. Changing theme recolours the clicked option to that theme.
- Layout, D-pad navigation, wallpaper behaviour and security design (QR/PIN/sessions, LAN-only, never port-forward 8771) unchanged.

## v1.7 — 2026-12-31 (focus, section panel, theme keeps wallpaper)

- **D-pad selecting fixed** — every direction is explicit and clamped: dock Home → Jarvis → Lights → … in order, no wrap, no jump back to Home. Section panels move to the nearest option in the pressed direction; Down from a section lands on that screen's dock tab, Up from the dock returns into the section. Stale focus posts can no longer pull focus back.
- **Focus clearly visible** — the option you are about to click is a solid white pill/card with black bold text (dock, buttons, top icons), like a real TV Inputs menu. The current screen tab keeps its theme gradient, so cursor and current screen are never confused.
- **Section panel like reference** — opening any section shows one solid dark rounded panel only; the home screen is not seen behind it. Apps / Add-app are equal dark cards with real icons and a clear 16dp gap, focused card gets a thick white ring.
- **Theme change keeps wallpaper** — theme now applies in place (no screen restart), so the same wallpaper stays, the same screen stays, and focus returns to the theme you picked. A manually chosen wallpaper is also saved and survives restart.
- Layout, security design (QR/PIN/sessions, LAN-only, never port-forward 8771) unchanged.

## v1.6 — 2026-12-24 (disconnect auto-reset + remaining security)

- **Disconnect auto-reset** — **Disconnect** button on the phone/PC control page and **Disconnect all + New PIN** on the TV Remote screen. Either one invalidates **all** session tokens immediately and rotates the PIN; if the QR/PIN screen is showing on the TV it refreshes itself with the new PIN, otherwise a status line says a new PIN is ready in Settings → Phone Remote. Next connection is a new session with the new PIN. Anti-grinding lockouts are **not** reset by disconnecting.
- **Session bound to device IP** — a copied/stolen token does not work from any other phone or PC on the Wi-Fi; if the device IP changes, pair again with the PIN on TV.
- **Atomic one-time PIN** — pairing is a single locked step, so the same PIN can never pair two devices at once, and a disconnect-reset cannot race a pairing in flight. A rotated PIN is never the same as the previous PIN.
- **Request-smuggling defence** — duplicate Host/Origin/Authorization/Content-Type headers are refused outright.
- **Phone page hygiene** — Disconnect wipes the token from the browser immediately; any dead/expired token is cleared automatically when the TV says the session ended; PIN field clears after connecting.
- **Connected count on TV** — Remote screen shows how many devices are connected before you disconnect them.
- **Re-checked clean** — manifest (only the launcher activity and protected boot receiver exported, backup off, cleartext off), no WebView/JS bridge, no shell exec, no hardcoded secrets. Remaining honest limit is unchanged: the phone page is HTTP inside home Wi-Fi (a TV cannot get trusted TLS for a LAN IP) — PIN + hashed, expiring, IP-bound token is the protection. Never port-forward 8771.

## v1.5 — 2026-12-24 (security highest priority)

- **Deep security audit + fix** — PIN removed from QR (scan opens page, type PIN from TV), PIN expires in 10 minutes, global anti-grinding lockout, session tokens hashed at rest, 4-hour expiry, max 4 sessions, home-server TV key no longer works as a website login.
- **Control server hardened** — Host/Origin/DNS-rebinding checks, cross-site fetch refused, JSON-only POST, exact path whitelist, bounded threads/connections/rate/body, no chunked encoding, strict CSP + security headers, no CORS.
- **Guest privacy** — website state is redacted in guest mode (no names, note, memory, approvals); guest mode cannot be switched off remotely or by voice — household PIN on TV only.
- **Secrets at rest** — TV key AES-256-GCM in AndroidKeyStore (legacy plaintext migrated + erased), household PIN PBKDF2 120k rounds, home-server URL validated (https, real host, no userinfo/query), no HTTP redirects followed, all server responses size-capped.
- **Least privilege** — camera feature removed, backup fully off, release build minified/shrunk, no media loaded from shared /sdcard, remote text never parked in clipboard or echoed, all website inputs length-capped and whitelisted (screens, lights/music actions, memory kind, language, brief time).
- **Honest limit** — phone page is HTTP inside home Wi-Fi (TV cannot get trusted TLS for a LAN IP); PIN + expiring hashed token protects it. Never port-forward 8771. Samsung Tizen/LG webOS cannot install APKs.

## v1.4 — 2026-12-24

- **Wallpaper crash fixed** — thumbnails now decode one-by-one, sampled to tile size (was 18 parallel 8K decodes = out-of-memory crash on low-end TVs). Every option/screen is crash-guarded: a failing option shows a safe card, never crashes the launcher.
- **Dock D-pad fixed** — Left/Right moves along Home · Jarvis · Lights · Media · Music · Cricket · News · More · Settings on every screen; Down from a screen lands on the dock, Up returns into the screen. OK on a dock option opens its screen directly (Cricket shows the cricket screen, etc.).
- **Installed app icons visible** — real icons are rendered to bitmaps (adaptive icons and wide TV banners included) in the apps row, app picker and Media screen; no more blank/invisible icons.
- **Splash name** — opening car photo now shows **MS TV LAUNCHER** in bold styled letters on the road, with gradient bar and "BY MAYUR SAMAK".

## v1.3 — 2026-12-24

- **QR easy to find:** Settings first button **▦ Phone Remote — QR + PIN**, also More → Remote and Jarvis → Phone Remote QR. Big QR, PIN and address, New PIN button. (Before: buried in More → Checks.)

## v1.2 — 2026-12-24

- **One APK, all Android TV versions** — minSdk 21 (Android 5.0+) kept, targetSdk raised 28 → 34. The old targetSdk 28 was the "old security / can be hacked" install warning; it is gone. Same single APK installs on old and new TVs.
- **Security hardening** — cleartext HTTP disabled app-wide (weather/home-server HTTPS only, network security config), backup disabled, legacy unauthenticated port-8080 web server removed, internal activity no longer exported, boot receiver only for protected system actions.
- **Control website** — 6-digit one-time PIN, per-device lockout, 256-bit session tokens expiring in 12 hours, LAN-only clients, bounded requests, no CORS wildcard, security headers. Never port-forward port 8771.
- **Jarvis hearing fix** — mic permission asked before the spoken prompt; listening starts when "What can I do for you?" finishes (not a fixed timer while TTS talks); recognizer settle delay; one automatic "Say again?" re-listen; hold-OK works from key repeats and during splash; tapping the orb talks; partial results shown live.
- **Test on TV after install** — hold OK 600 ms, allow microphone once, say "open YouTube"; check default launcher still set; pair phone with the new 6-digit PIN.

## v1.1 — 2026-12-23

- **Performance** — fixed lag on low-end/all-brand TVs: wallpaper decoded to TV resolution, invisible 60 fps weather layer removed, orb/FX reduced, glass simplified, shadows removed, app list cached.
- **Auto-fit** — every TV size/resolution (720p/1080p/4K) fits neat, nothing half-cut; date/day and time same size.
- **D-pad** — explicit focus rows top icons ↔ orb ↔ chips ↔ apps ↔ dock; focus lands in popups/screens; Back returns Home; subtle white ring selection, no white wash.
- **Top 5 icons** — Monitor · Input · Wallpaper · Theme · Settings, neat aligned over Home Now, instant popup overlays with ✕, no glass behind.
- **Transparent glass** — Today, Live Side Note and Home Now show the wallpaper through, no white border; full wallpaper edge-to-edge.
- **Apps** — starts with only "+" Add app; real installed-app icons, real launch, saved order, long-press remove; separate tiles, no bar behind.
- **Combined oval dock** — Home · Jarvis · Lights · Media · Music · Cricket · News · Settings in one oval tab; selected option oval gradient pill; Music/Cricket/News real buttons.
- **25 themes** — including Gradient Pink-Orange (`#F58C9D` → `#F26060` → `#F78E3B`), Aura, Glass, Redpill, Flower Lotus, Ocean, Sunset, Mint, Gold, Midnight; real gradient swatches, choice saved.
- **Real weather** — Open-Meteo Sirsi, refresh 30 min, cached instantly, no false "SAMPLE" label.
- **Jarvis** — OFF at start, hold-OK / mic / control website only; greeting "Hey, User. Welcome to Launcher!" on open; suggestions centred, no overlap.
- **Splash + icon** — yellow car splash on open (key/tap skips), new red/blue app icon + TV banner.
- **Wallpaper carousel** — full-screen centre-crop at exact TV resolution, no half/corrupted wallpaper.
- **Compatibility** — Android 5.0+ Android TV/Google TV; 720p/1080p/4K size fit.
