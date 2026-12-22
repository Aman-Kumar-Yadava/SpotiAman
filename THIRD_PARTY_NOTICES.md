# Third-Party Notices & Acknowledgements

SpotiAman incorporates open-source libraries, community filter lists, and interacts with external services. All trademarks, copyrights, and licenses remain the property of their respective owners.

---

## 1. Open-Source Libraries (Apache License 2.0)

The following Jetpack, AndroidX, and Kotlin libraries are distributed under the **Apache License, Version 2.0** (`https://www.apache.org/licenses/LICENSE-2.0`):

- **AndroidX Core KTX** (`androidx.core:core-ktx:1.18.0`) — Copyright © The Android Open Source Project
- **AndroidX Browser** (`androidx.browser:browser:1.4.0`) — Copyright © The Android Open Source Project
- **AndroidX WebKit** (`androidx.webkit:webkit:1.18.0`) — Copyright © The Android Open Source Project
- **AndroidX Activity Compose** (`androidx.activity:activity-compose:1.10.1`) — Copyright © The Android Open Source Project
- **AndroidX Lifecycle** (`androidx.lifecycle:lifecycle-*:2.8.7`) — Copyright © The Android Open Source Project
- **Jetpack Compose** (`androidx.compose:compose-bom:2024.09.00`, `material-icons-extended:1.7.0`) — Copyright © The Android Open Source Project
- **AndroidX DataStore Preferences** (`androidx.datastore:datastore-preferences:1.1.7`) — Copyright © The Android Open Source Project
- **Kotlin Coroutines for Android** (`org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2`) — Copyright © JetBrains s.r.o.

---

## 2. Bundled Filter Lists (`app/src/main/assets/blockify/`)

- **EasyList & EasyPrivacy** (`easylist_domains.txt`, `easyprivacy_domains.txt`)
  - Attribution: *The EasyList authors* — `https://easylist.to/`
  - License: Dual-licensed under **GNU General Public License v3.0 or later (GPLv3+)** and **Creative Commons Attribution-ShareAlike 3.0 Unported or later (CC BY-SA 3.0+)**.
- **uBlock Filters** (`ublock_filters_domains.txt`)
  - Attribution: *Raymond Hill & uBlock Origin contributors* — `https://github.com/uBlockOrigin/uAssets`
  - License: **GNU General Public License v3.0 (GPLv3)**.
- **Peter Lowe's Ad and Tracking Server List** (`pgl_domains.txt`)
  - Attribution: *Peter Lowe* — `https://pgl.yoyo.org/adservers/`
  - Terms: Free for personal and software integration use with attribution. No formal SPDX identifier.
- **URLhaus** (`urlhaus_full_domains.txt`)
  - Attribution: *abuse.ch / URLhaus* — `https://urlhaus.abuse.ch/`
  - Terms: Subject to abuse.ch Terms of Use (free for security research and threat mitigation; not a standard OSI-approved open-source license).

---

## 3. Conceptual Reference Notice (NOT Open Source)

- **Blockify Chrome Extension** (`nfmlkliedggdodlbgghmmchhgckjoaml`, v1.9.9.2)
  - Status: **Source-available, NOT OSI open source.**
  - Referenced for Spotify Web ad-blocking rules, silent media replacement design, and ad-break muting behavior. See [`LICENSE_AUDIT.md`](LICENSE_AUDIT.md) for required clearance/rewrite details before applying an open-source license to the repository or submitting to FOSS stores.

---

## 4. Proprietary Services & Trademarks (NOT Open Source)

- **Spotify / Spotify Web** (`https://open.spotify.com/`) — Proprietary service and registered trademark of **Spotify AB**. SpotiAman is not affiliated with, endorsed by, or sponsored by Spotify AB.
- **Widevine DRM** — Proprietary digital rights management component provided by Google / the host Android OS.
- **Android** and **Google Chrome** — Trademarks of Google LLC.
