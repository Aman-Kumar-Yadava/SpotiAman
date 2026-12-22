# Changelog

All notable changes to **SpotiAman** (`aman.spotify.noads`) will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] — 2026-12-21

First official public release of **SpotiAman** (`versionCode = 1`, `minSdk = 26`, `targetSdk = 36`).

### Added
- **Full-screen Spotify Web player** (`open.spotify.com`) with edge-to-edge layout, hardware acceleration, Widevine DRM permission handling, and default deep-link handling for `open.spotify.com`, `play.spotify.com`, `spotify.link`, and `spotify://` URIs.
- **Seamless caching & instant cold restart** (`WebViewSessionStore`) with crossfading last-frame snapshot overlay and pull-to-refresh gesture.
- **Native ad-blocking engine** with 6 toggleable bundled filter lists (`Core Spotify Rules`, `uBlock Filters`, `EasyList`, `EasyPrivacy`, `Peter Lowe's List`, `URLhaus Full`), silent noop media/script replacements, cosmetic CSS blocking, per-host exceptions, and ad-break auto-mute via `AudioManager`.
- **Background media service (`BlockifyMediaService`)** with album-art-tinted `MediaStyle` foreground notification, Android system media controller/lockscreen/Bluetooth `MEDIA_BUTTON` controls, accurate `elapsedRealtime()` seekbar position, scoped `PARTIAL_WAKE_LOCK`, and document-start `MediaSession.prototype.setActionHandler` hook with multi-tier DOM/keyboard/media fallbacks.
- **Five adaptive home screen widgets** (`Mini Player 2×1`, `Music Bar 4×1`, `Now Playing 4×2`, `Album Tile 2×2`, `Control Pill 3×1`) featuring responsive Android 12+ `SizeF` sizing, album-art-tinted cached gradients, zero-IPC native `ViewFlipper` wave animations, 2.5s partial progress ticks, and in-app live preview gallery with one-tap pinning.
- **Streamlined 6-tab Control Sheet** (`Home`, `Appearance`, `Widgets`, `Scripts`, `Cloak`, `About`) with draggable Floating Shield Orb and Android **SpotiAman** Quick Settings Tile.
- **Four live color themes** (`Mint Slate`, `OLED Blue`, `Midnight Aurora`, `Carbon Amber`) plus **Elegant mobile Spotify UI** toggle.
- **Browser & Display controls**: orientation auto-switch (Portrait Mobile / Landscape Desktop), toggleable reload on orientation change, 10 built-in 2026 DRM-supported User-Agent presets, and persistent custom User-Agent history.
- **Direct Spotify Cookie Manager** (`View`, `Import`, `Export`) with auto-detected `sp_dc` sign-in state, masked sensitive values with Reveal toggle, tap-to-copy, JSON/header/raw `sp_dc` import, and Copy/Share export.
- **Userscripts & Custom CSS Studio** supporting `GM_addStyle`, `Start`/`End`/`Idle` timing, URL match patterns, `==UserScript==` header parsing, starter templates, and zero-permission SAF file import.
- **App Cloak** with 7 built-in `<activity-alias>` launcher disguises (`SpotiAman`, `Spotify`, `Calculator`, `Notes`, `Clock`, `Files`, `Weather`) and Recent Apps `TaskDescription` disguising (no `QUERY_ALL_PACKAGES` permission).
- **Open-source release hardening**: disabled app backups with explicit `backup_rules.xml` & `data_extraction_rules.xml`, strict HTTPS-only `network_security_config.xml`, RFC 6265 cookie name/value sanitization, external URL scheme validation, deep-link ID sanitization, and secret-based `apksigner` GitHub Actions release workflow.
