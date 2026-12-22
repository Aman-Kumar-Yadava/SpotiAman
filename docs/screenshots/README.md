# SpotiAman Emulator Screenshots Guide

This folder stores screenshots captured from the online Android Emulator or a physical Android device for the main [`README.md`](../../README.md).

## Required Filenames

Save each screenshot here using these exact names so the commented image links in `README.md` work immediately when uncommented:

| # | Filename | Recommended Screen / State |
| :---: | :--- | :--- |
| 01 | `01-player-fullscreen.png` | Full-screen Spotify Web player with the Floating Shield Orb visible |
| 01b | `01b-pull-to-refresh.png` | Pull-to-refresh gesture active at the top of the player |
| 02 | `02-home-menu.png` | Control Sheet **Home** tab showing Quick Controls, QS Tile button, and Account status |
| 03 | `03-ad-blocking-rules.png` | Expanded **Ad Blocking & Rules → Filter Rulesets & Activity** |
| 04 | `04-notification-player.png` | Notification shade showing the album-art-tinted `MediaStyle` player |
| 05 | `05-system-media-controls.png` | Lockscreen or Quick Settings universal system media controller |
| 06 | `06-home-widgets.png` | Android home screen showing resized widgets with wave animations |
| 07 | `07-widgets-gallery.png` | In-app **Widgets** tab with live previews and Pin buttons |
| 08 | `08-appearance-themes.png` | **Appearance** tab showing the 4 themes and **Elegant mobile Spotify UI** toggle |
| 09 | `09-user-agent-dialog.png` | **User-Agent Editor** dialog with 2026 DRM presets and history |
| 10 | `10-cookie-manager.png` | **Cookie Manager** dialog (`View`, `Import`, or `Export` tab — keep `sp_dc` masked!) |
| 11 | `11-scripts-tab.png` | **Scripts** tab showing Userscripts / Custom CSS studio |
| 12 | `12-cloak-tab.png` | **Cloak** tab displaying all 7 built-in disguises |
| 13 | `13-about-tab.png` | **About** tab showing credits, GitHub links, tips, and privacy note |

> **Privacy Reminder:** Before capturing `10-cookie-manager.png`, make sure the **Reveal** toggle is turned **OFF** so sensitive cookies (`sp_dc`, `sp_key`, `sp_t`, `__Host-sp_csrf`) stay masked.

## How to Capture from Your Online Emulator or Device

1. **Streaming Emulator / Browser:** Use the screenshot button in your emulator toolbar (or your OS screenshot tool), crop cleanly to the phone screen, and save under the filename above inside `docs/screenshots/`.
2. **Local ADB (optional):**
   ```bash
   adb exec-out screencap -p > docs/screenshots/01-player-fullscreen.png
   ```

## How to Enable Screenshots in `README.md`

After placing the PNG files in this folder, uncomment the matching lines in `README.md` by removing the leading `<!-- ` and trailing ` -->`. For example:

```markdown
<!-- ![Home Tab Control Sheet](docs/screenshots/02-home-menu.png) -->
```
becomes:
```markdown
![Home Tab Control Sheet](docs/screenshots/02-home-menu.png)
```
