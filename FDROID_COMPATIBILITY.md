# F-Droid Compatibility Report — SpotiAman

**Audit Date:** December 21, 2026  
**Package ID:** `aman.spotify.noads`  
**Version:** `1.0.0` (`versionCode = 1`)  
**Current F-Droid Eligibility:** **NOT ELIGIBLE YET** *(clear, fixable blockers below)*

This evaluation follows F-Droid's official **Inclusion Policy**, **Reproducible Builds**, and **Anti-Features** documentation.

---

## Summary Matrix

| Requirement | Status | Details |
| :--- | :---: | :--- |
| **OSI/FSF-Approved License (`LICENSE`)** | **Blocker** | No `LICENSE` file exists yet. Recommended: `GPL-3.0-or-later` after clearing Blockify/asset provenance. |
| **All Code/Rules FOSS-Licensed** | **Blocker** | `AdBlockEngine.kt` references/ports rules and logic from **Blockify** (`nfmlkliedggdodlbgghmmchhgckjoaml`), which is **source-available, NOT open source**. `urlhaus_full_domains.txt` (abuse.ch Terms) and `pgl_domains.txt` (no formal SPDX) also need review. |
| **Free/Open Gradle Dependencies** | **Pass** | Zero Google Play Services, Firebase, Crashlytics, or proprietary ad SDKs. All dependencies are Apache-2.0. |
| **No Self-Updating Binaries** | **Pass** | App does not download/execute `.apk`, `.dex`, or `.so` files. Update button links to GitHub Releases in the user's browser. |
| **No Tracking / Analytics** | **Pass** | Zero Sentry, PostHog, or telemetry calls. |
| **Non-Free Assets / Trademarks** | **Blocker** | Includes Spotify trademarked icon assets (`ic_cloak_spotify*.png`, `public/assets/aistudio/Spotify_9.2.2.2593.apk_icon_da6e6939.png`). Must be removed or replaced with original artwork. |
| **Anti-Features (`NonFreeNet`)** | **Expected Label** | Connects exclusively to **Spotify Web** (`open.spotify.com`) and requires Widevine DRM for encrypted audio. F-Droid would tag **`NonFreeNet`** (and potentially note proprietary DRM dependency). |
| **Reproducible Builds** | **Needs Verification** | Gradle Wrapper (`9.3.1`), R8, and Compose are standard, but the repo commits `debug.keystore.base64` and relies on `debugConfig` in `app/build.gradle.kts`. A clean unsigned release build flavor or Gradle property signing config is recommended for F-Droid's reproducible rebuilders. |
| **Public Source & Version Tags** | **Pending** | GitHub repo is public; tag `v1.0.0` must be pushed after license and signing setup. |
| **Fastlane Metadata** | **Pass** | Added under `fastlane/metadata/android/en-US/`. |

---

## Anti-Features Assessment
If admitted after clearing blockers, expect F-Droid to display:
- **`NonFreeNet`:** The app depends entirely on the proprietary Spotify Web service.
- **No `Ads` anti-feature:** The app contains no ad SDKs or built-in advertisements (it blocks ads).
- **No `Tracking` anti-feature:** No analytics or telemetry are included.

*(Note: Some F-Droid reviewers also examine Spotify Web ad-blocking apps under ToS / trademark guidelines and Widevine DRM reliance; acceptance is at the maintainers' discretion even after technical compliance.)*

---

## Exact Path to F-Droid Eligibility

1. **Resolve Blockify Provenance:** Obtain written permission from the Blockify author under a GPLv3-compatible license **or** rewrite `AdBlockEngine.kt` cleanly using only open filter lists (EasyList, EasyPrivacy, uBlock Filters).
2. **Audit/Separate Filter Lists:** Remove or make optional/downloadable any list without an OSI/FOSS license (`urlhaus_full_domains.txt`), and document attribution cleanly for `pgl_domains.txt` (or verify reviewer acceptance).
3. **Remove Trademarked Spotify Icons:** Replace `ic_cloak_spotify*.png` with a generic original music icon and remove `Spotify_9.2.2.2593.apk_icon_da6e6939.png`.
4. **Add `LICENSE` (`GPL-3.0-or-later`)** after confirming ownership and permissions.
5. **Production Build & Reproducibility:**
   - Move production signing to environment/Gradle properties (not `debug.keystore`) on your release branch.
   - Verify two clean builds match byte-for-byte with `reprotest` / `apksigcopier` / `diffoscope`.
6. **Note on `App Cloak`:** Confirm disguise icons are clearly described as optional launcher icon customization (some reviewers scrutinize misleading app disguises if framed deceptively).

## Recommended Alternative Today
Once `LICENSE`, signing, and trademark/provenance items are resolved, **GitHub Releases + Obtainium** works immediately, and **IzzyOnDroid** is typically faster to review than the main F-Droid repository (though IzzyOnDroid still enforces FOSS licensing and no proprietary/unlicensed code or trackers).
