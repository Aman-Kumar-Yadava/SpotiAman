<div align="center">

# SpotiAman

**An ad-protected, native Android Spotify Web player with adaptive widgets, background media controls, custom themes, userscripts, cookie manager, and launcher cloaking.**

[![Version](https://img.shields.io/badge/Version-v1.9.9.2-1DB954?style=for-the-badge)](https://github.com/Aman-Kumar-Yadava/SpotiAman/releases)
[![Platform](https://img.shields.io/badge/Platform-Android%208.0--16%20(API%2026--36)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Aman-Kumar-Yadava/SpotiAman)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://github.com/Aman-Kumar-Yadava/SpotiAman)
[![Package](https://img.shields.io/badge/Package-aman.spotify.noads-111318?style=for-the-badge)](https://github.com/Aman-Kumar-Yadava/SpotiAman)
[![GitHub](https://img.shields.io/badge/Repo-Aman--Kumar--Yadava%2FSpotiAman-181717?style=for-the-badge&logo=github)](https://github.com/Aman-Kumar-Yadava/SpotiAman)

[Download Latest Release](https://github.com/Aman-Kumar-Yadava/SpotiAman/releases) • [Report an Issue](https://github.com/Aman-Kumar-Yadava/SpotiAman/issues) • [Screenshots Checklist](#-screenshots-guide--checklist)

</div>

<br />

<p align="center">
  <img src="docs/screenshots/01-player-fullscreen.jpg" width="210" alt="SpotiAman Full-Screen Player" />
  <img src="docs/screenshots/02-home-tab.jpg" width="210" alt="SpotiAman Home Control Sheet" />
  <img src="docs/screenshots/06-widgets-music-bar-now-playing.jpg" width="210" alt="SpotiAman Adaptive Widgets" />
  <img src="docs/screenshots/10-cloak-tab.jpg" width="210" alt="SpotiAman App Cloak" />
</p>

---

## Table of Contents (Index)

1. [Overview & Highlights](#1-overview--highlights)
2. [In-App Spotify Web Player & Seamless Caching](#2-in-app-spotify-web-player--seamless-caching)
3. [Native Ad Blocking & Protection Engine](#3-native-ad-blocking--protection-engine)
   - [3.1 Six Bundled Filter Rulesets](#31-six-bundled-filter-rulesets)
   - [3.2 Silent Media & Script Replacements](#32-silent-media--script-replacements)
   - [3.3 Audio Ad-Break Auto-Mute](#33-audio-ad-break-auto-mute)
   - [3.4 Cosmetic CSS Blocking & Allowlist Safety](#34-cosmetic-css-blocking--allowlist-safety)
   - [3.5 Live Blocked Counters & Activity Log](#35-live-blocked-counters--activity-log)
4. [Universal Background Media Controls & Notification Player](#4-universal-background-media-controls--notification-player)
   - [4.1 Notification Player (MediaStyle)](#41-notification-player-mediastyle)
   - [4.2 System Media Controller, Lockscreen & Bluetooth Keys](#42-system-media-controller-lockscreen--bluetooth-keys)
   - [4.3 Document-Start MediaSession Hook & Multi-Layer Fallbacks](#43-document-start-mediasession-hook--multi-layer-fallbacks)
5. [Five Adaptive Home Screen Widgets](#5-five-adaptive-home-screen-widgets)
   - [5.1 Widget Lineup & Sizing](#51-widget-lineup--sizing)
   - [5.2 High-FPS Zero-IPC Wave Animations](#52-high-fps-zero-ipc-wave-animations)
   - [5.3 Album-Art Adaptive Gradients & Live Preview Gallery](#53-album-art-adaptive-gradients--live-preview-gallery)
6. [Streamlined 6-Tab Control Sheet & Floating Shield Orb](#6-streamlined-6-tab-control-sheet--floating-shield-orb)
   - [6.1 Floating Shield Orb & Quick Settings Tile](#61-floating-shield-orb--quick-settings-tile)
   - [6.2 Organized Home Tab & Collapsible Sub-Menus](#62-organized-home-tab--collapsible-sub-menus)
   - [6.3 Tab Overview](#63-tab-overview)
7. [Appearance & Four Built-In Themes](#7-appearance--four-built-in-themes)
8. [Browser Mode, Orientation & 2026 DRM User-Agents](#8-browser-mode-orientation--2026-drm-user-agents)
   - [8.1 Orientation Auto-Switch & Reload Toggle](#81-orientation-auto-switch--reload-toggle)
   - [8.2 Ten Built-In 2026 DRM-Supported User-Agent Presets](#82-ten-built-in-2026-drm-supported-user-agent-presets)
   - [8.3 Custom User-Agent History](#83-custom-user-agent-history)
9. [Account, Smart Sign-In & Spotify Cookie Manager](#9-account-smart-sign-in--spotify-cookie-manager)
   - [9.1 Auto-Detected Sign-In State](#91-auto-detected-sign-in-state)
   - [9.2 View, Import & Export Cookies](#92-view-import--export-cookies)
10. [Userscripts & Custom CSS Studio](#10-userscripts--custom-css-studio)
11. [App Cloak (7 Built-In Launcher Disguises)](#11-app-cloak-7-built-in-launcher-disguises)
12. [Permissions, Privacy & Security](#12-permissions-privacy--security)
13. [Architecture & Project Structure](#13-architecture--project-structure)
14. [Installation & Build from Source](#14-installation--build-from-source)
15. [Screenshots Guide & Checklist](#15-screenshots-guide--checklist)
16. [Troubleshooting & Tips](#16-troubleshooting--tips)
17. [Credits, Contact, Updates & Disclaimer](#17-credits-contact-updates--disclaimer)

---

## 1. Overview & Highlights

**SpotiAman** (`aman.spotify.noads`) is a dedicated native Android application built with **Kotlin**, **Jetpack Compose**, and **Material Design 3**. It wraps **Spotify Web** (`https://open.spotify.com/`) inside a hardened, Widevine-DRM-ready WebView engine embedded with native ad-blocking rules, cosmetic filtering, and automatic ad-break muting inspired by Blockify (`v1.9.9.2`).

Because Android WebView cannot install Chrome Web Store (`.crx`) extensions directly, SpotiAman implements the ad-blocking filter lists, silent media substitutions, CSS rules, and playback hooks **natively in Kotlin and document-start JavaScript**—with zero browser chrome, zero telemetry, and full Android system media integration.

| Specification | Details |
| :--- | :--- |
| **App Name** | SpotiAman |
| **Package ID** | `aman.spotify.noads` |
| **Version** | `v1.9.9.2` (`versionCode = 1992`) |
| **Android Support** | Android 8.0 Oreo (API 26) through Android 16 (API 36) |
| **UI Stack** | Kotlin, Jetpack Compose, Material 3, Java 21 |
| **Default Engine URL** | `https://open.spotify.com/` |
| **Deep Link Handling** | `open.spotify.com`, `play.spotify.com`, `spotify.link`, `www.open.spotify.com`, and `spotify://` URIs |
| **Telemetry / Analytics** | **None** (no Sentry, PostHog, or remote tracking endpoints) |

---

## 2. In-App Spotify Web Player & Seamless Caching

SpotiAman delivers a clean, distraction-free player experience that behaves like a native music app instead of a generic mobile browser:

- **Full-Screen Player (No Address Bar):** Opens straight into `open.spotify.com` with edge-to-edge layout and hardware acceleration enabled.
- **Default Spotify Link Opener:** Registered intent filters automatically handle `https://open.spotify.com/*`, `http://open.spotify.com/*`, `https://play.spotify.com/*`, `https://spotify.link/*`, `https://www.open.spotify.com/*`, and `spotify://` URIs (tracks, albums, playlists, artists, and podcasts).
- **Seamless Caching & Instant Cold Restart:** Uses `WebViewSessionStore` and dynamic cache modes (`LOAD_DEFAULT` / `LOAD_CACHE_ELSE_NETWORK`) to keep Spotify assets cached between launches. On cold restart, the app displays a crossfading snapshot of your last frame so you do not stare at a blank screen waiting for the page to reload.
- **Pull-to-Refresh:** Custom `PullToRefreshWebContainer` lets you swipe down naturally at the top of the player to refresh whenever you need fresh content.
- **Widevine DRM Readiness:** Grants `RESOURCE_PROTECTED_MEDIA_ID` automatically for encrypted Spotify Web audio streams and shows a clean, dismissible notice banner if the current device or emulator lacks Widevine DRM support.
- **Same-Tab Authentication:** Google and Spotify sign-in flows stay inside the same WebView tab so session cookies remain consistent without losing playback state.
- **X-Requested-With Header Stripping:** Uses `androidx.webkit` configuration (where supported) to reduce WebView fingerprinting and match clean Chromium behavior.

<p align="center">
  <img src="docs/screenshots/01-player-fullscreen.jpg" width="270" alt="Full-screen Spotify Web player with floating ad-shield counter" />
  <br />
  <sub><em>Full-screen Spotify Web player with the top ad-shield counter (3 blocked), mini-player bar, and zero browser chrome.</em></sub>
</p>

<!-- Optional extra capture: ![Pull-to-Refresh](docs/screenshots/01b-pull-to-refresh.jpg) -->

---

## 3. Native Ad Blocking & Protection Engine

All network filtering, silent replacements, cosmetic cleanup, and ad-break muting run locally inside `AdBlockEngine.kt` and `AudioMuteController.kt`.

### 3.1 Six Bundled Filter Rulesets

You can independently toggle each bundled ruleset from **Home → Ad Blocking & Rules → Filter Rulesets & Activity**:

| Ruleset | ID | Purpose |
| :--- | :--- | :--- |
| **Core Spotify Rules** | `ruleset_0` | Bundled `rules.json` redirects, Spotify ad-host cuts, URL pattern rules, and essential Spotify streaming allow rules |
| **uBlock Filters** | `ublock_filters` | Bundled uBlock ad-blocking and anti-breakage host filters |
| **EasyList** | `easylist` | Primary banner, overlay, and video ad network domains |
| **EasyPrivacy** | `easyprivacy` | Third-party trackers, beacons, and analytics pixels |
| **Peter Lowe's List (PGL)** | `pgl` | Lightweight ad server and tracking domain blocklist |
| **URLhaus Full** | `urlhaus_full` | Malware and malicious redirect protection |

> **Recommendation:** Always keep **Core Spotify Rules** enabled to ensure ad-host redirection and Spotify allow rules remain active.

### 3.2 Silent Media & Script Replacements

Instead of abruptly failing requests (which can cause Spotify Web to hang or retry endlessly), blocked ad resources are gracefully answered with silent, valid local assets:

- **Video ads:** `noop-1s.mp4`
- **Audio ads:** `noop-0.1s.mp3`
- **Scripts:** `noop.js`
- **Stylesheets:** `noop.css`
- **HTML frames/pages:** `noop.html`

### 3.3 Audio Ad-Break Auto-Mute

When Spotify serves an unblocked audio ad break, `AudioMuteController` monitors ad-break playback cues and automatically mutes the media audio stream via Android's `AudioManager`. Once music resumes, volume is automatically restored. An in-app status banner confirms when an ad break is muted.

### 3.4 Cosmetic CSS Blocking & Allowlist Safety

- **Hide Upgrade Prompts:** Injects cosmetic CSS rules that remove "Upgrade to Premium" banners, promotional upsells, and overlay clutter on Spotify Web.
- **Essential Domain Allowlist:** Core Spotify playback, CDN, DRM license, and Google/Spotify OAuth domains are explicitly protected so filtering does not break login or streaming.
- **Per-Host Exceptions:** Add or remove custom host exceptions when troubleshooting specific web pages.
- **Global & Spotify Toggles:** Quickly pause protection globally (**All Websites**) or specifically for `open.spotify.com`.

### 3.5 Live Blocked Counters & Activity Log

Track protection performance directly inside the **Ad Blocking & Rules** sub-menu:
- Live **Spotify Ads Blocked** and **Total Ads Blocked** counters
- **Recent Blocked Activity** log showing blocked host, page host, rule reason, and ad-mute events
- One-tap **Reset blocked counters** action (also available in **About**)

<!-- Optional capture: ![Ad Blocking & Rules Sub-Menu](docs/screenshots/12-ad-blocking-rules.jpg) -->

---

## 4. Universal Background Media Controls & Notification Player

SpotiAman includes a full background media service (`BlockifyMediaService.kt`) designed so you can control playback **without reopening the app**.

### 4.1 Notification Player (MediaStyle)

- Runs as a `mediaPlayback` foreground service using a dedicated silent notification channel (`spotiaman_media_player_v2`, `IMPORTANCE_DEFAULT`).
- Dynamically tints accent styling using the **current track's album cover art** (never generic app branding).
- Displays **strictly song-related information** (track title, artist, album art, playback progress)—never ad counters or "ad-free" promotional text.
- Explicit **Play**, **Pause**, **Next**, and **Previous** notification actions that respond immediately even when the activity is backgrounded or the screen is off.

<!-- Optional capture: ![MediaStyle Notification Player](docs/screenshots/13-notification-player.jpg) -->

### 4.2 System Media Controller, Lockscreen & Bluetooth Keys

- Integrates cleanly with Android's **Universal System Media Controller**, lockscreen player, Quick Settings media card, and wired/Bluetooth headset buttons (`Intent.ACTION_MEDIA_BUTTON`).
- Publishes accurate `PlaybackState` timestamps using `SystemClock.elapsedRealtime()` so the **live seekbar** scrubs smoothly and matches real playback position.
- Supports explicit actions: `Play`, `Pause`, `Stop`, `Next`, `Previous`, `SeekTo`, `FastForward`, and `Rewind`.
- Sets music-appropriate `AudioAttributes` (`USAGE_MEDIA`, `CONTENT_TYPE_MUSIC`).
- Acquires a scoped **`PARTIAL_WAKE_LOCK`** (`SpotiAman:PlaybackWakeLock`) during active playback and releases it automatically when paused or destroyed to keep audio alive with minimal battery impact.

<!-- Optional capture: ![System Media Controller & Lockscreen Player](docs/screenshots/14-system-media-controls.jpg) -->

### 4.3 Document-Start MediaSession Hook & Multi-Layer Fallbacks

Because Spotify Web handles playback inside encrypted MSE/DRM JavaScript contexts, SpotiAman guarantees reliable command execution using a multi-layer pipeline:

1. **Direct Main-Looper Executor (`PlaybackBus`):** Routes widget, notification, and Bluetooth commands straight to the live WebView on the main thread—completely bypassing paused Compose UI lifecycles.
2. **Optimistic State Sync:** Immediately updates notification and widget playback state while the command executes so controls feel instant.
3. **Document-Start `MediaSession.prototype.setActionHandler` Capture:** Injected via `WebViewCompat.addDocumentStartJavaScript` (with an `onPageStarted` fallback) so Spotify's native `play`, `pause`, `nexttrack`, `previoustrack`, and `seekto` handlers are called directly on both desktop and mobile layouts.
4. **Resilient Multi-Tier Fallbacks:** If a handler is unavailable on a given page state, SpotiAman falls back through multi-selector DOM buttons, React range-slider value setters, synthetic progress bar clicks, keyboard shortcuts (`Ctrl+ArrowRight` / `Ctrl+ArrowLeft`), and direct `<audio>` / `<video>` element controls.

---

## 5. Five Adaptive Home Screen Widgets

All 5 home screen widgets adapt smoothly when resized on Android 12+ (via responsive `SizeF` layouts) as well as legacy API 26–30 breakpoints. Every widget displays **song-only information** and the **active track's album art**—never ad-block counts or "ad-free" labels.

### 5.1 Widget Lineup & Sizing

| Widget | Default Size | Description |
| :--- | :---: | :--- |
| **Mini Player** | `2×1` | Compact player with cover art and essential playback controls |
| **Music Bar** | `4×1` | Sleek horizontal playback bar with cover art, track details, wave indicator, and controls |
| **Now Playing** | `4×2` | Deluxe full card with album art, title, artist, animated wave ribbon, rounded progress bar, and full controls |
| **Album Tile** | `2×2` | Square album-art-focused player tile with overlay controls |
| **Control Pill** | `3×1` | Capsule-shaped remote control pill with cover art and quick transport buttons |

<!-- Optional capture: ![Home Screen Widgets on Launcher](docs/screenshots/15-home-screen-widgets.jpg) -->

### 5.2 High-FPS Zero-IPC Wave Animations

Earlier full-bitmap widget animation loops waste CPU and lag launcher rendering. SpotiAman uses **native launcher-side `<ViewFlipper>` vector animations** (`widget_eq_flipper.xml`) for silky-smooth, zero-IPC motion:

- **Equalizer Wave Bars:** 12 vector frames (`ic_eq_wave_0..11.xml`) + idle frame running at **~20 FPS** (`flipInterval="50"`).
- **Dual-Sine Wave Ribbon:** 8 vector frames (`ic_wave_ribbon_0..7.xml`) + idle frame running at **~18 FPS** (`flipInterval="55"`).
- **Cached Gradient Backgrounds:** `WidgetVisuals.renderGradientCard()` caches each widget's gradient card strictly per album-art color palette (never re-rendering bitmaps on animation frames).
- **Lightweight Progress Ticks:** Updates the rounded horizontal `ProgressBar` (`bg_widget_progress.xml`) every **2.5 seconds** using `partiallyUpdateAppWidget()` to minimize IPC overhead and battery draw.

### 5.3 Album-Art Adaptive Gradients & Live Preview Gallery

Open **Widgets** in the Control Sheet to browse live, theme-matched previews of all 5 widgets and pin any widget straight to your home screen with one tap (`requestPinAppWidget`).

<p align="center">
  <img src="docs/screenshots/06-widgets-music-bar-now-playing.jpg" width="270" alt="Music Bar 4x1 and Now Playing 4x2 widget previews" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/07-widgets-album-tile-control-pill.jpg" width="270" alt="Album Tile 2x2 and Control Pill 3x1 widget previews" />
  <br />
  <sub><em>In-app Widgets gallery showcasing Music Bar (4×1), Now Playing (4×2), Album Tile (2×2), and Control Pill (3×1) with glowing wave animations and one-tap Pin buttons.</em></sub>
</p>

---

## 6. Streamlined 6-Tab Control Sheet & Floating Shield Orb

Everything in SpotiAman is organized into a clean, gradient-accented bottom control sheet with subtle transitions and zero clutter.

### 6.1 Floating Shield Orb & Quick Settings Tile

- **Draggable Floating Shield Orb:** Floats unobtrusively above the Spotify player—drag it to any edge and tap to open the Control Sheet.
- **Instant Toggle:** Show or hide the Floating Shield Orb directly from **Home → Quick Controls**.
- **Quick Settings Tile (`BlockifyShieldTileService`):** Add the **Blockify** tile to Android's Notification Panel / Quick Settings shade (using the one-tap **Add Tile** button on the Home tab) to show or hide the Floating Shield Orb at any time—even while listening full screen.

<p align="center">
  <img src="docs/screenshots/03-add-quick-settings-tile.jpg" width="270" alt="System prompt to add Blockify Quick Settings tile" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/04-quick-settings-panel.jpg" width="270" alt="Android Quick Settings shade showing Blockify tile active" />
  <br />
  <sub><em>One-tap Quick Settings tile setup (left) and the live "Blockify • Shield shown" tile inside Android's Quick Settings shade (right).</em></sub>
</p>

### 6.2 Organized Home Tab & Collapsible Sub-Menus

The **Home** tab puts daily essentials first and neatly tucks advanced settings into animated, collapsible sub-menus:

1. **Quick Actions Bar:** Back, Reload, Open Spotify Home, and **Sign In** (automatically hidden once signed in).
2. **Quick Controls Card:** **Floating Shield Icon** toggle + **Quick Settings Tile ("Add Tile")** button right at the top for instant access.
3. **Account & Cookies Card:** Shows a green **"Signed in to Spotify"** badge when authenticated (or a Sign In prompt when logged out) plus always-available **Manage Cookies** access.
4. **Ad Blocking & Rules** *(collapsible)*:
   - Global **All Websites** & **open.spotify.com** switches
   - **Auto-mute ad breaks** toggle
   - **Hide upgrade prompts** cosmetic CSS toggle
   - Nested **Filter Rulesets & Activity** sub-menu (6 ruleset toggles, live counters, recent blocked log, per-host exceptions)
5. **Browser & Display** *(collapsible)*:
   - **Desktop Chrome mode** toggle
   - **Auto-switch by orientation** toggle
   - **Reload on orientation change** toggle
   - **User-Agent & History** editor launcher

<p align="center">
  <img src="docs/screenshots/02-home-tab.jpg" width="270" alt="SpotiAman Home control sheet showing Quick Controls and Account status" />
  <br />
  <sub><em>Streamlined Home tab featuring live ad-block stats, Quick Controls (Floating Shield Icon + Add Tile), and auto-detected "Signed in to Spotify" status.</em></sub>
</p>

### 6.3 Tab Overview

| Tab | Purpose |
| :--- | :--- |
| **Home** | Quick actions, Floating Shield & QS Tile controls, Account/Cookies status, collapsible Ad Blocking & Rules, and collapsible Browser & Display |
| **Appearance** | 4 live themes (**Pixel**, **One UI 9**, **ColorOS 17**, **Xiaomi**) + **Elegant mobile Spotify UI** toggle |
| **Widgets** | Live preview gallery & one-tap home screen pin buttons for all 5 adaptive widgets |
| **Scripts** | Userscripts & Custom CSS studio (`GM_addStyle`, SAF import, templates, timing, URL matching) |
| **Cloak** | 7 built-in launcher disguises + Recent Apps `TaskDescription` disguising |
| **About** | Creator credit, GitHub repo, Releases/Updates, Contact/Issues, Tips & Privacy, Rate App, Reset Stats |

---

## 7. Appearance & Four Built-In Themes

Select from **4 crafted dark-first themes** under **Appearance**. Changing a theme updates the **entire app UI**, **Spotify Web injected CSS styling**, **all 5 widgets**, and **notification accent tinting** in real time.

| Theme | Accent | Secondary | Style Description |
| :--- | :---: | :---: | :--- |
| **Pixel** | `#A8F5C8` | `#B4C5FF` | Material You tonal sage & soft rounded pills |
| **One UI 9** | `#3E91FF` | `#5CE1E6` | True OLED black, flagship blue & squircle cards |
| **ColorOS 17** | `#22E4B5` | `#8C7BFF` | Luminous midnight glass, aqua & silk violet |
| **Xiaomi** | `#FF7A18` | `#FFB74D` | HyperOS matte carbon & vivid solar orange |

Also included in **Appearance**:
- **Elegant mobile Spotify UI:** Harmonizes Spotify Web colors, typography, and mobile spacing so the web player feels right at home on handheld screens.

<!-- Optional capture: ![Appearance Tab and Themes](docs/screenshots/16-appearance-themes.jpg) -->

---

## 8. Browser Mode, Orientation & 2026 DRM User-Agents

Configure how Spotify Web sees your device under **Home → Browser & Display**.

### 8.1 Orientation Auto-Switch & Reload Toggle

- **Desktop Chrome mode:** Forces the full widescreen desktop web player layout.
- **Auto-switch by orientation:** Automatically switches to **Mobile mode** in portrait and **Desktop mode** in landscape.
- **Reload on orientation change:** Choose whether rotating between portrait and landscape refreshes the page—turn it **OFF** if you want zero interruption when rotating your phone.

<p align="center">
  <img src="docs/screenshots/05-browser-display-menu.jpg" width="270" alt="Browser and Display collapsible menu" />
  <br />
  <sub><em>Collapsible Browser & Display sub-menu with orientation auto-switch, reload toggle, Desktop Chrome mode, and Custom User-Agents.</em></sub>
</p>

### 8.2 Ten Built-In 2026 DRM-Supported User-Agent Presets

Filter presets by **All**, **Desktop**, **Android**, or **iOS** inside the User-Agent Editor:

| Preset | Category | DRM Support Badge | Mode |
| :--- | :---: | :--- | :---: |
| **Android Chrome 159 (Default)** | Android | Widevine DRM | Mobile |
| **Android Tablet Chrome 159** | Android | Widevine • Desktop Site | Desktop |
| **Windows 11 Chrome 159** | Desktop | Widevine DRM • Desktop | Desktop |
| **Windows 11 Edge 159** | Desktop | PlayReady & Widevine | Desktop |
| **macOS Chrome 159** | Desktop | Widevine DRM • Desktop | Desktop |
| **macOS Safari 26** | Desktop | FairPlay DRM • Desktop | Desktop |
| **Linux Chrome 159** | Desktop | Widevine DRM • Desktop | Desktop |
| **iPhone iOS 26 Safari** | iOS | FairPlay DRM • Mobile | Mobile |
| **iPhone iOS 26 Chrome 159** | iOS | iOS CriOS • Mobile | Mobile |
| **iPadOS 26 Safari** | iOS | FairPlay DRM • Tablet | Desktop |

Default User-Agent used across both desktop and non-desktop modes:
```text
Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Mobile Safari/537.36
```

### 8.3 Custom User-Agent History

Every custom Desktop or Mobile User-Agent you save is recorded in a persistent **Custom User-Agent History** list with timestamps, allowing you to quickly re-apply, delete individual entries, or clear the full history. Built-in validation also warns you if a custom string contains `; wv` (which Spotify Web rejects).

<!-- Optional capture: ![2026 DRM User-Agent Editor and History](docs/screenshots/17-user-agent-dialog.jpg) -->

---

## 9. Account, Smart Sign-In & Spotify Cookie Manager

### 9.1 Auto-Detected Sign-In State

SpotiAman checks for the presence of Spotify's `sp_dc` session cookie via `ChromeLoginHelper.isSpotifyLoggedIn()`:
- **When logged out:** Displays a **Sign In** quick-action button and card so you can sign in with Google or email/password directly inside the player tab.
- **When signed in:** Automatically removes the redundant **Sign In** button and quick-action chip, replacing them with a clean green **"Signed in to Spotify"** status badge while keeping **Manage Cookies** accessible.

### 9.2 View, Import & Export Cookies

Open **Manage Cookies** from the Home tab to access the 3-tab cookie studio (`View · Import · Export`):

- **View Tab:**
  - Live `sp_dc` session detection badge
  - Lists active Spotify cookies with **masked values** for sensitive keys (`sp_dc`, `sp_key`, `sp_t`, `__Host-sp_csrf`)
  - One-tap **Reveal / Hide** toggle for sensitive values
  - Tap any cookie row to copy it instantly
- **Import Tab:**
  - Accepts **raw `sp_dc` token**, standard **`Cookie:` header strings**, or **Cookie-Editor JSON arrays**
  - Writes cookies safely into Android's `CookieManager` and reloads the player session
- **Export Tab:**
  - Export your Spotify session as **Cookie-Editor JSON** or **`Cookie:` header** format
  - One-tap **Copy** or **Share** sheet integration

> **Security Tip:** Treat your `sp_dc` cookie like a password—never share it publicly or post it in GitHub issues.

<p align="center">
  <img src="docs/screenshots/08-cookie-manager-view.jpg" width="270" alt="Spotify Cookies manager showing masked sensitive values" />
  <br />
  <sub><em>Direct Spotify Cookie Manager (View • Import • Export) with sensitive auth cookies (<code>sp_dc</code>, <code>sp_key</code>, <code>sp_t</code>) safely masked by default.</em></sub>
</p>

---

## 10. Userscripts & Custom CSS Studio

Customize Spotify Web beyond built-in options via the **Scripts** tab (`ScriptsTab.kt` + `UserScriptEngine.kt`):

- **JavaScript & Custom CSS Modes:** Toggle cleanly between runnable Userscripts (with **`GM_addStyle`** support) and CSS-only stylesheets.
- **Execution Timing (`Run at`):** Choose `Start` (`document-start`), `End` (`document-end`), or `Idle` (`document-idle`).
- **URL Match Patterns:** Target `*://open.spotify.com/*` or any custom match pattern.
- **Zero-Permission File Import:** Import `.js`, `.css`, or `.txt` files via Android's Storage Access Framework (`ActivityResultContracts.OpenDocument`)—no storage permissions required.
- **Auto-Parse Headers:** Paste scripts with `==UserScript==` metadata blocks to auto-fill name, description, match pattern, and run timing.
- **Starter Templates:** One-tap starter strip to experiment with UI tweaks quickly.
- **Enable/Disable, Edit, Delete & Share/Export:** Manage your full script collection right inside the sheet.

<p align="center">
  <img src="docs/screenshots/09-scripts-tab.jpg" width="270" alt="Userscripts and Custom CSS studio tab" />
  <br />
  <sub><em>Userscripts & Custom CSS Studio with <code>GM_addStyle</code> support, zero-permission import, and Quick UI Templates.</em></sub>
</p>

---

## 11. App Cloak (7 Built-In Launcher Disguises)

Disguise SpotiAman's home screen icon, launcher name, and Android Recent Apps appearance under the **Cloak** tab (`CloakTab.kt` + `CloakManager.kt`):

| Disguise | Icon Style | Launcher Label |
| :--- | :--- | :--- |
| **SpotiAman** *(default)* | Default adaptive shield icon | `SpotiAman` |
| **Spotify** | Full-bleed adaptive Spotify icon | `Spotify` |
| **Calculator** | Vector calculator icon | `Calculator` |
| **Notes** | Vector notes icon | `Notes` |
| **Clock** | Vector clock icon | `Clock` |
| **Files** | Vector files icon | `Files` |
| **Weather** | Vector weather icon | `Weather` |

- Uses native Android `<activity-alias>` switching plus Recent Apps `TaskDescription` updates.
- Shows a clean **Restart to apply** confirmation dialog after switching disguises so Android launchers refresh cleanly.
- **Privacy-First:** Requires **no** `QUERY_ALL_PACKAGES` or broad `<queries>` permission—only the 7 lightweight, built-in disguises are included.

<p align="center">
  <img src="docs/screenshots/10-cloak-tab.jpg" width="270" alt="App Cloak tab showing 7 built-in launcher disguises" />
  <br />
  <sub><em>App Cloak with all 7 built-in disguises (SpotiAman, Spotify, Calculator, Notes, Clock, Files, and Weather) and active Spotify icon selected.</em></sub>
</p>

---

## 12. Permissions, Privacy & Security

SpotiAman strictly follows **least-privilege** Android permissions—zero storage, location, camera, microphone, contacts, or package-scanning permissions:

| Permission | Reason |
| :--- | :--- |
| `INTERNET` | Stream Spotify Web and load album cover artwork |
| `ACCESS_NETWORK_STATE` | Enable smart offline/cache fallback behavior |
| `FOREGROUND_SERVICE` | Keep the MediaStyle notification player alive during playback |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Android 14+ foreground service type for audio playback |
| `POST_NOTIFICATIONS` | Display the Now Playing notification player on Android 13+ |
| `WAKE_LOCK` | Hold a scoped `PARTIAL_WAKE_LOCK` only while audio is actively playing |

### Security & Privacy Commitments
- **No Telemetry:** Desktop extension Sentry, PostHog, and remote `switches190.json` calls are completely stripped.
- **HTTPS Only:** `android:usesCleartextTraffic="false"` enforced in `AndroidManifest.xml`.
- **Zero-Permission File Imports:** Uses Android SAF (`OpenDocument`) for userscript imports instead of broad storage access.
- **Origin-Restricted Messaging:** WebView JavaScript bridges use safe, origin-restricted listeners.
- **Masked Cookie Display:** Sensitive session cookies (`sp_dc`, `sp_key`, `sp_t`, `__Host-sp_csrf`) are masked by default.

---

## 13. Architecture & Project Structure

SpotiAman follows a clean **MVVM** architecture with Kotlin Coroutines, `StateFlow`, `DataStore Preferences`, and modular Jetpack Compose screens:

```text
app/src/main/java/com/example/blockify/
├── MainActivity.kt                  # Edge-to-edge host, deep links, intent routing
├── data/
│   ├── BlockifyPreferences.kt       # DataStore persistence (settings, themes, scripts, UA history)
│   └── Models.kt                    # AppThemeId, PopupTab, UserScript, RulesetInfo, BlockifyUiState
├── engine/
│   ├── AdBlockEngine.kt             # 6 filter lists, silent noop responses, CSS & MediaSession hook
│   ├── AudioMuteController.kt       # AudioManager ad-break auto-mute & restore
│   ├── ChromeEnvironment.kt         # 2026 DRM UA presets, Client Hints, X-Requested-With strip
│   └── UserScriptEngine.kt          # GM_addStyle injection, header parsing, URL pattern matching
├── media/
│   ├── BlockifyMediaService.kt      # MediaStyle foreground service, MediaSession, WakeLock
│   └── PlaybackBus.kt               # Process-wide command bus & main-Looper executor
├── service/
│   └── BlockifyShieldTileService.kt # Quick Settings Tile to show/hide Floating Shield Orb
├── ui/
│   ├── BlockifyApp.kt               # Root scaffold, floating orb, bottom sheet host
│   ├── BlockifyViewModel.kt         # Central StateFlow, stats, rulesets, cloak & playback state
│   ├── ChromeLoginHelper.kt         # Spotify sp_dc session detection & login helpers
│   ├── components/
│   │   └── BlockifyComponents.kt    # Shared Compose cards, rows, badges & gradient styling
│   ├── screens/
│   │   ├── SpotifyWebScreen.kt      # WebView player, DRM permissions, JS bridge, snapshot overlay
│   │   ├── PullToRefreshWebContainer.kt # Custom pull-to-refresh wrapper
│   │   ├── PopupSheets.kt           # 6-tab Control Sheet & organized Home tab sub-menus
│   │   ├── ThemesTab.kt             # Appearance tab (4 themes + Elegant mobile UI)
│   │   ├── WidgetsGalleryTab.kt     # Live previews & one-tap pin for 5 widgets
│   │   ├── ScriptsTab.kt            # Userscripts & Custom CSS manager
│   │   ├── CloakTab.kt              # 7 built-in disguises picker
│   │   ├── AboutTab.kt              # Credits, GitHub links, tips, privacy, rate dialog
│   │   ├── CookieManagerDialog.kt   # View, Import & Export Spotify cookies
│   │   └── UserAgentEditorDialog.kt # 10 DRM UA presets & custom UA history
│   └── theme/                       # Material 3 colors, typography & theme definitions
├── util/
│   ├── CloakManager.kt              # <activity-alias> switcher & Recents TaskDescription
│   └── WebViewSessionStore.kt       # Cold-start frame snapshot & cache state
└── widgets/
    ├── BlockifyWidgets.kt           # 5 AppWidgetProviders + WidgetActionReceiver
    └── WidgetVisuals.kt             # Palette-cached gradient cards & bitmap rendering
```

---

## 14. Installation & Build from Source

### Option A: Install Prebuilt APK
1. Visit the [**Releases page**](https://github.com/Aman-Kumar-Yadava/SpotiAman/releases).
2. Download the latest `app-release.apk`.
3. Install on Android 8.0+ (enable *Install unknown apps* if prompted).
4. Open **SpotiAman**, grant notification permission (for the media player), and sign in to Spotify.
5. *(Optional)* Set SpotiAman as the default handler for Spotify links in Android **Settings → Apps → SpotiAman → Open by default**.

### Option B: Build from Source
**Prerequisites:** JDK 21, Android SDK (API 36), Gradle Wrapper (`./gradlew` included).

```bash
# 1. Clone the repository
git clone https://github.com/Aman-Kumar-Yadava/SpotiAman.git
cd SpotiAman

# 2. Build Debug APK
./gradlew :app:assembleDebug

# 3. Build Release APK (R8 minification & resource shrinking enabled)
./gradlew :app:assembleRelease
```

---

## 15. Screenshots Guide & Checklist

Eleven device screenshots are already organized, renamed, and embedded throughout this `README.md`. Any optional extra captures you add later can be placed in `docs/screenshots/` and uncommented in their matching sections (see [`docs/screenshots/README.md`](docs/screenshots/README.md)).

| # | Status | Filename | What It Shows | README Section |
| :---: | :---: | :--- | :--- | :--- |
| 01 | ✅ Added | `docs/screenshots/01-player-fullscreen.jpg` | Full-screen Spotify Web player with ad-shield badge & mini player | [Overview](#1-overview--highlights) / [Player](#2-in-app-spotify-web-player--seamless-caching) |
| 02 | ✅ Added | `docs/screenshots/02-home-tab.jpg` | Control Sheet **Home** tab (Quick Controls, QS Tile, Account badge) | [Control Sheet](#6-streamlined-6-tab-control-sheet--floating-shield-orb) |
| 03 | ✅ Added | `docs/screenshots/03-add-quick-settings-tile.jpg` | System prompt to add the **Blockify** Quick Settings tile | [Quick Settings Tile](#61-floating-shield-orb--quick-settings-tile) |
| 04 | ✅ Added | `docs/screenshots/04-quick-settings-panel.jpg` | Live **Blockify • Shield shown** tile in Android Quick Settings | [Quick Settings Tile](#61-floating-shield-orb--quick-settings-tile) |
| 05 | ✅ Added | `docs/screenshots/05-browser-display-menu.jpg` | **Browser & Display** menu (auto-switch, reload, desktop, UAs) | [Browser Mode](#8-browser-mode-orientation--2026-drm-user-agents) |
| 06 | ✅ Added | `docs/screenshots/06-widgets-music-bar-now-playing.jpg` | **Music Bar (4×1)** & **Now Playing (4×2)** previews | [Widgets Gallery](#53-album-art-adaptive-gradients--live-preview-gallery) |
| 07 | ✅ Added | `docs/screenshots/07-widgets-album-tile-control-pill.jpg` | **Album Tile (2×2)** & **Control Pill (3×1)** previews | [Widgets Gallery](#53-album-art-adaptive-gradients--live-preview-gallery) |
| 08 | ✅ Added | `docs/screenshots/08-cookie-manager-view.jpg` | **Spotify Cookies** manager (`View • Import • Export`, masked tokens) | [Cookie Manager](#9-account-smart-sign-in--spotify-cookie-manager) |
| 09 | ✅ Added | `docs/screenshots/09-scripts-tab.jpg` | **Scripts** tab (`Userscripts & Custom CSS`, templates, import) | [Scripts Studio](#10-userscripts--custom-css-studio) |
| 10 | ✅ Added | `docs/screenshots/10-cloak-tab.jpg` | **Cloak** tab with all 7 built-in disguises | [App Cloak](#11-app-cloak-7-built-in-launcher-disguises) |
| 11 | ✅ Added | `docs/screenshots/11-about-tab.jpg` | **About** tab with credits, GitHub links, tips & privacy | [Credits](#17-credits-contact-updates--disclaimer) |
| 12 | ⏳ Optional | `docs/screenshots/12-ad-blocking-rules.jpg` | Expanded **Ad Blocking & Rules → Filter Rulesets & Activity** | [Ad Blocking](#3-native-ad-blocking--protection-engine) |
| 13 | ⏳ Optional | `docs/screenshots/13-notification-player.jpg` | Album-art-tinted **MediaStyle** notification player | [Notification Player](#41-notification-player-mediastyle) |
| 14 | ⏳ Optional | `docs/screenshots/14-system-media-controls.jpg` | Lockscreen / Quick Settings universal media controller | [System Media Controls](#42-system-media-controller-lockscreen--bluetooth-keys) |
| 15 | ⏳ Optional | `docs/screenshots/15-home-screen-widgets.jpg` | Resized live widgets placed on the Android home screen | [Home Screen Widgets](#5-five-adaptive-home-screen-widgets) |
| 16 | ⏳ Optional | `docs/screenshots/16-appearance-themes.jpg` | **Appearance** tab comparing the 4 built-in themes | [Appearance](#7-appearance--four-built-in-themes) |
| 17 | ⏳ Optional | `docs/screenshots/17-user-agent-dialog.jpg` | **2026 DRM User-Agent Editor** with presets & history | [User-Agents](#8-browser-mode-orientation--2026-drm-user-agents) |

---

## 16. Troubleshooting & Tips

- **Playback says Widevine DRM is unavailable:** Some bare emulators and rooted ROMs lack Widevine L1/L3 DRM libraries. Test playback on a Widevine-capable physical device or Google Play system image.
- **Page redirects to Play Store instead of playing music:** Keep **Desktop Chrome mode** ON or pick a desktop preset in the **User-Agent Editor**.
- **Notification or widgets don't appear:** Make sure notification permission (`POST_NOTIFICATIONS`) is granted on Android 13+ and battery optimization is not force-stopping background media services.
- **Playback pauses or sounds stuck after an ad:** Tap **Reload** on the Quick Actions bar (or pull down to refresh), or toggle **Auto-mute ad breaks** off and back on.
- **Launcher icon didn't update after Cloaking:** Confirm the restart prompt when changing disguises; some third-party launchers take a moment to refresh cached icons.
- **Cookies imported but still signed out:** Verify that a valid, non-expired `sp_dc` cookie was pasted in the Import tab, then reload the player.

---

## 17. Credits, Contact, Updates & Disclaimer

<p align="center">
  <img src="docs/screenshots/11-about-tab.jpg" width="270" alt="SpotiAman About tab with creator credits and GitHub links" />
  <br />
  <sub><em>About tab with creator credit (Aman Kumar Yadav), GitHub repository, update releases, issue reporting, tips & privacy, and Rate App.</em></sub>
</p>

- **Creator & Maintainer:** **Aman Kumar Yadav**
- **GitHub Repository:** [github.com/Aman-Kumar-Yadava/SpotiAman](https://github.com/Aman-Kumar-Yadava/SpotiAman)
- **Updates & Releases:** [github.com/Aman-Kumar-Yadava/SpotiAman/releases](https://github.com/Aman-Kumar-Yadava/SpotiAman/releases)
- **Bug Reports & Feature Requests:** [github.com/Aman-Kumar-Yadava/SpotiAman/issues](https://github.com/Aman-Kumar-Yadava/SpotiAman/issues)
- **Filter Rules Inspiration:** Bundled ad-blocking rules and silent noop concepts adapted natively from Blockify (`nfmlkliedggdodlbgghmmchhgckjoaml`, `v1.9.9.2`) and open community filter lists (uBlock, EasyList, EasyPrivacy, Peter Lowe's List, URLhaus).

### Disclaimer
SpotiAman is an independent, unofficial open-source wrapper around Spotify Web for educational and personal listening convenience. **It is not affiliated with, endorsed by, or sponsored by Spotify AB.** All trademarks, logos, and brand names belong to their respective owners.
