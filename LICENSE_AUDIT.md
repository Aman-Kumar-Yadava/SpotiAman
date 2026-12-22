# License Audit Report — SpotiAman

**Audit Date:** December 21, 2026  
**Repository:** `https://github.com/Aman-Kumar-Yadava/SpotiAman`  
**Package ID:** `aman.spotify.noads`  
**Version:** `1.0.0` (`versionCode = 1`)  
**Current `LICENSE` File Status:** **Applied — `GPL-3.0-or-later`** (GNU General Public License v3.0).  
**Owner Confirmations:** Repository owner confirmed authorization for Blockify source code usage and instructed keeping the Spotify cloak icon as-is for now.

---

## 1. Why a `LICENSE` File Was Not Automatically Applied

Without a `LICENSE` file in the repository, **all original code is legally "All Rights Reserved" by default**:
- Others cannot legally fork, modify, redistribute, or package the app.
- **GitHub Releases** can still distribute APKs, but the project is **not open source**.
- **F-Droid** and **IzzyOnDroid** will **automatically reject** the app until a valid OSI/FSF-approved SPDX license is present and all bundled components are compatible with it.

A license was **not** added automatically because:
1. You must confirm ownership/permission to license your original code.
2. This repository currently contains references, rules, or assets derived from **non-OSI / source-available** or **trademarked** sources that cannot legally be relicensed under MIT/Apache/GPL without permission or replacement.

---

## 2. Recommended License (After Clearing Blockers)

Once the **Blockify** source-available and **Spotify trademark** items listed below are resolved:

- **Recommended License:** **`GPL-3.0-or-later`** (GNU General Public License v3.0 or later)
- **Why:** Several bundled community filter lists (**uBlock Filters**, **EasyList**, **EasyPrivacy**) are licensed under **GPLv3 / GPLv3+** (or dual-licensed CC BY-SA 3.0+). Using `GPL-3.0-or-later` ensures license compatibility for copyleft filter lists and is fully accepted by F-Droid and IzzyOnDroid.

*(Note: A permissive license like MIT or Apache-2.0 cannot relicense GPLv3 filter lists unless those lists are kept clearly separated as external/dual-licensed data or replaced.)*

---

## 3. Component-by-Component Licensing Audit

### A. First-Party Source Code
| Component | Status | Notes |
| :--- | :--- | :--- |
| SpotiAman Kotlin/Compose UI, widgets, media service, Quick Settings tile, cookie manager, userscript engine, cloak manager | Owned by project author *(confirm before licensing)* | Must confirm no incompatible snippets were pasted from restricted sources. |
| `AdBlockEngine.kt` (`coreSpotifyAdDomains`, `mutify()`, CSS & noop design) | **⚠️ BLOCKER / REVIEW REQUIRED** | File header and comments state it is a *"Native Android port of Blockify Chrome extension (v1.9.9.2)"*. Upstream Blockify (`nfmlkliedggdodlbgghmmchhgckjoaml`) is **source-available, NOT OSI open source**. Written permission or a clean-room rewrite is required before licensing/submitting to F-Droid or IzzyOnDroid. |

### B. Android & Kotlin Dependencies (`gradle/libs.versions.toml`)
All Gradle dependencies are **free/open-source** (`Apache-2.0`), with **no Google Play Services, Firebase, Crashlytics, or proprietary ad SDKs**:

| Dependency | Version | License | F-Droid Safe? |
| :--- | :---: | :---: | :---: |
| `androidx.core:core-ktx` | `1.18.0` | Apache-2.0 | Yes |
| `androidx.browser:browser` | `1.4.0` | Apache-2.0 | Yes |
| `androidx.webkit:webkit` | `1.18.0` | Apache-2.0 | Yes |
| `androidx.activity:activity-compose` | `1.10.1` | Apache-2.0 | Yes |
| `androidx.lifecycle:*` | `2.8.7` | Apache-2.0 | Yes |
| `androidx.compose:compose-bom` (`ui`, `graphics`, `tooling-preview`, `material3`) | `2024.09.00` | Apache-2.0 | Yes |
| `androidx.compose.material:material-icons-extended` | `1.7.0` | Apache-2.0 | Yes |
| `androidx.datastore:datastore-preferences` | `1.1.7` | Apache-2.0 | Yes |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.10.2` | Apache-2.0 | Yes |

### C. Bundled Filter Lists (`app/src/main/assets/blockify/`)
| Asset File | Lines | Upstream Source | License / Terms | Compatibility & Notes |
| :--- | :---: | :--- | :--- | :--- |
| `easylist_domains.txt` | 1,999 | EasyList | **GPLv3+ / CC BY-SA 3.0+** | FOSS & compatible with `GPL-3.0-or-later`. Attribution required. |
| `easyprivacy_domains.txt` | 1,999 | EasyPrivacy | **GPLv3+ / CC BY-SA 3.0+** | FOSS & compatible with `GPL-3.0-or-later`. Attribution required. |
| `ublock_filters_domains.txt` | 848 | uBlock Origin Filters | **GPLv3** | FOSS & compatible with `GPL-3.0-only` / `GPL-3.0-or-later`. Attribution required. |
| `pgl_domains.txt` | 3,424 | Peter Lowe's Ad & Tracking List (`pgl.yoyo.org`) | **No formal SPDX license** (free integration with attribution) | ⚠️ Verify redistribution preference with F-Droid reviewers; attribute Peter Lowe (`pgl.yoyo.org`). |
| `urlhaus_full_domains.txt` | 1,199 | URLhaus (`abuse.ch`) | **abuse.ch Terms of Use** (not a standard OSI/SPDX license) | ⚠️ May restrict commercial redistribution; reviewers may ask to download lists on demand or omit from bundled assets. |
| `noop-1s.mp4`, `noop-0.1s.mp3`, `noop.js`, `noop.css`, `noop.html` | — | Trivial silent/empty placeholders | Verify provenance | Ensure they are freshly generated blank/silent files and not copied verbatim from Blockify's proprietary bundle. |

### D. Visual Assets & Trademarks
| Asset Path | Origin | Legal / Policy Status |
| :--- | :--- | :--- |
| `app/src/main/res/drawable-nodpi/ic_cloak_spotify*.png`, `mipmap-*/ic_cloak_spotify*.png` | Spotify logo / APK icon | **⚠️ TRADEMARKED / PROPRIETARY** — Owned by **Spotify AB**. Cannot be relicensed as open source. Remove or replace with a generic music icon for F-Droid/IzzyOnDroid compliance. |
| `public/assets/aistudio/Spotify_9.2.2.2593.apk_icon_da6e6939.png` | Uploaded Spotify APK icon | **⚠️ TRADEMARKED / PROPRIETARY** — Owned by **Spotify AB**. Exclude from open-source asset claims; consider removing from git history/repo. |
| `app/src/main/res/drawable/blockify_logo_mark.png` | App shield logo | Verify original authorship before licensing under GPL. |
| `app/src/main/res/drawable/ic_cloak_{calculator,notes,clock,files,weather}.xml` | Custom vector icons | Verify original authorship (clean vector drawables). |

### E. External Proprietary Services
- **Spotify Web (`https://open.spotify.com/`)**: Proprietary commercial streaming service owned by **Spotify AB**. It is **NOT** open source.
- **Widevine DRM (`RESOURCE_PROTECTED_MEDIA_ID`)**: Proprietary Google DRM runtime provided by the Android device OS. Not open source.
- **Android System WebView**: OS-provided browser engine (Chromium-based; proprietary Google updates on stock Android).

---

## 4. Required Actions Before Adding `LICENSE`

1. **Resolve Blockify code/asset origin:** Either obtain written permission from the Blockify author (`nfmlkliedggdodlbgghmmchhgckjoaml`) for any ported rules/code, **or** perform a clean-room replacement using only GPL/open filter lists and original Kotlin/JS logic.
2. **Resolve Spotify trademarked icons:** Remove `Spotify_9.2.2.2593.apk_icon_da6e6939.png` and replace `ic_cloak_spotify*` with an original generic icon before submitting to F-Droid or IzzyOnDroid.
3. **Confirm filter list redistribution:** Keep full attribution in `THIRD_PARTY_NOTICES.md`, and verify whether you want to keep `pgl_domains.txt` and `urlhaus_full_domains.txt` bundled or make them optional/downloadable.
4. **Confirm copyright & license choice:** Confirm you want to apply **`GPL-3.0-or-later`** (with copyright year `2026 Aman Kumar Yadav`), then create the root `LICENSE` file.
