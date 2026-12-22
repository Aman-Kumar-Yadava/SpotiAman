# SpotiAman v1.0.0

First official release of **SpotiAman** (`aman.spotify.noads`) — an ad-protected Android Spotify Web player built with Kotlin, Jetpack Compose, and Material Design 3.

## Highlights
- **Full-Screen Spotify Web Player:** Ad-free listening, seamless asset caching, instant cold-restart snapshot, pull-to-refresh, and default handler for Spotify links (`open.spotify.com`, `play.spotify.com`, `spotify.link`, `spotify://`).
- **Background Media & Lockscreen Controls:** Album-art-tinted `MediaStyle` notification player, system media controller, Bluetooth/headset keys, accurate seekbar timestamps, and document-start `MediaSession` handler hooks.
- **5 Adaptive Home Screen Widgets:** `Mini Player (2×1)`, `Music Bar (4×1)`, `Now Playing (4×2)`, `Album Tile (2×2)`, and `Control Pill (3×1)` with silky-smooth zero-IPC `ViewFlipper` wave animations and one-tap pinning.
- **Streamlined Control Sheet & Quick Settings Tile:** `Home · Appearance · Widgets · Scripts · Cloak · About`, draggable Floating Shield Orb, and Android **SpotiAman** Quick Settings tile.
- **4 Live Color Themes:** `Mint Slate`, `OLED Blue`, `Midnight Aurora`, and `Carbon Amber` + **Elegant mobile Spotify UI**.
- **2026 DRM User-Agents & Orientation Controls:** 10 built-in presets, persistent custom UA history, orientation auto-switch, and optional reload-on-rotate toggle.
- **Spotify Cookie Manager:** Smart auto-hidden Sign In button when authenticated, plus `View · Import · Export` with masked auth tokens.
- **Userscripts & Custom CSS Studio:** `GM_addStyle` support, starter templates, `==UserScript==` header parsing, and zero-permission file import.
- **7 Built-In App Cloak Disguises:** `SpotiAman`, `Spotify`, `Calculator`, `Notes`, `Clock`, `Files`, and `Weather`.

## Download & Verify
- **APK:** `SpotiAman-v1.0.0.apk`
- **Checksum:** `SpotiAman-v1.0.0.apk.sha256`
- **Package ID:** `aman.spotify.noads`
- **Version:** `v1.0.0` (`versionCode = 1`)
- **Compatibility:** Android 8.0 Oreo (API 26) – Android 16 (API 36)

Verify integrity after downloading:
```bash
sha256sum -c SpotiAman-v1.0.0.apk.sha256
```

## Installation
1. Download `SpotiAman-v1.0.0.apk` from this release.
2. Open the APK on your Android device (allow *Install unknown apps* if prompted).
3. Grant notification permission on Android 13+ for the media player notification.
4. Sign in to Spotify inside the player or import your session via **Home → Manage Cookies**.

## Obtainium
Add this repository URL in [Obtainium](https://github.com/ImranR98/Obtainium):
```text
https://github.com/Aman-Kumar-Yadava/SpotiAman
```

## Known Limitations
- Playback requires a device with **Widevine DRM** support (some bare emulators and rooted ROMs lack Widevine L1/L3).
- Background playback depends on Android battery optimization settings not force-stopping the app's media service.
- Spotify Web is a proprietary external service; layout or API changes by Spotify may occasionally require rule or selector updates.
