# IzzyOnDroid Submission Checklist — SpotiAman

**Audit Date:** December 21, 2026  
**Repository:** `https://github.com/Aman-Kumar-Yadava/SpotiAman`  
**Package ID:** `aman.spotify.noads`  
**Version:** `1.0.0` (`versionCode = 1`)  
**Current Readiness:** **NOT READY TO SUBMIT YET** *(awaiting `LICENSE`, Blockify/Spotify asset clearance, and production-signed GitHub Release)*

> IzzyOnDroid hosts **developer-signed APKs** sourced directly from public GitHub/GitLab releases and checks licensing, metadata, safety scans, and reproducible/clean releases.

---

## Submission Requirements Checklist

| Criterion | Status | Notes |
| :--- | :---: | :--- |
| Public Git repository (GitHub) | **Pass** | `https://github.com/Aman-Kumar-Yadava/SpotiAman` |
| End-user Android application | **Pass** | Complete music player app (not a library/demo). |
| OSI/FSF-approved SPDX `LICENSE` | **Blocker** | Missing — add `GPL-3.0-or-later` **after** resolving Blockify & Spotify trademark items. |
| No proprietary/unlicensed bundled code | **Blocker** | Resolve Blockify source-available origin in `AdBlockEngine.kt` (`LICENSE_AUDIT.md`). |
| No trackers / ad SDKs / Firebase / Play Services | **Pass** | Pure AndroidX / Jetpack Compose / Kotlin dependencies (Apache-2.0). |
| No `android:usesCleartextTraffic="true"` | **Pass** | `usesCleartextTraffic="false"` + strict `network_security_config.xml`. |
| No self-updating binary downloads | **Pass** | Opens GitHub Releases externally in browser only. |
| APK size under 30 MB | **Pass** | Minified R8 release APK is ~1.8 MB. |
| Tagged GitHub Release matching `versionName` | **Pending** | Workflow updated to tag `v1.0.0` and attach `SpotiAman-v1.0.0.apk`. |
| Production-signed APK (NOT debug key) | **Pending** | Configure GitHub Actions signing secrets before tagging `v1.0.0`. |
| Consistent Package ID & version info | **Pass** | `aman.spotify.noads`, `versionName = "1.0.0"`, `versionCode = 1`. |
| Fastlane metadata (`en-US`) | **Pass** | Created at `fastlane/metadata/android/en-US/`. |
| Anti-Features disclosed | **Ready** | Declare **`NonFreeNet`** (requires proprietary Spotify Web service). |

---

## Proposed IzzyOnDroid Metadata Summary

- **App Name:** SpotiAman
- **Package ID:** `aman.spotify.noads`
- **Source Code:** `https://github.com/Aman-Kumar-Yadava/SpotiAman`
- **Issue Tracker:** `https://github.com/Aman-Kumar-Yadava/SpotiAman/issues`
- **Changelog:** `https://github.com/Aman-Kumar-Yadava/SpotiAman/blob/main/CHANGELOG.md`
- **Update Check Mode:** GitHub Releases (`Tags` → `v1.0.0`)
- **APK Asset:** `SpotiAman-v1.0.0.apk`
- **Category:** Multimedia
- **Anti-Features:** `NonFreeNet` (connects to proprietary Spotify Web)
- **Permissions:** `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`, `WAKE_LOCK`

## How to Submit (Once All Blockers Are Cleared)
1. Push your final `LICENSE`, clean asset/rule changes, and tag `v1.0.0` with a **production-signed** `SpotiAman-v1.0.0.apk` attached to the GitHub Release.
2. Open a **New App Inclusion** issue on the official IzzyOnDroid repository tracker (linked from `https://apt.izzysoft.de/fdroid/` / `https://izzyondroid.org/`).
3. Include the metadata summary above and honestly disclose `NonFreeNet` (Spotify Web) and Widevine DRM usage.
4. Wait for maintainer review and automated sandbox/security verification. **Do not submit before clearing the Blockify licensing and Spotify trademark items.**
