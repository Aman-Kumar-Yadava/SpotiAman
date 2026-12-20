# Blockify for Android (Spotify Web)

A dedicated **Spotify Web** (`https://open.spotify.com/`) Android player built with Jetpack Compose and embedding **Blockify** (`nfmlkliedggdodlbgghmmchhgckjoaml`, v1.9.9.2) ad-blocking rules, silent media replacements, cosmetic CSS rules, and ad-break auto-mute natively.

## Key Features
- **Spotify-only full-screen experience** with no browser header and a draggable floating Shield Orb.
- **4 selectable themes**: **Pixel**, **One UI 9**, **ColorOS 17**, and **Xiaomi** — applied live across the app UI, Spotify Web CSS styling, all 5 home screen widgets, and the notification player.
- **Song cover art everywhere**: all 5 home screen widgets (`Mini Player`, `Music Bar`, `Now Playing Card`, `Ad Shield Stats`, `Control Pill`) and the foreground `MediaStyle` notification player display the active song's cover artwork (never the app icon).
- **Chrome Custom Tabs Google login** helper for Google OAuth sign-in compatibility.
- **Native ad-blocking engine** backed by domain lists extracted from Blockify's bundled `rules.json`, `ublock-filters`, `easylist`, `easyprivacy`, `pgl`, and `urlhaus-full` filters, plus silent `noop` media/script replacements.
- **Spotify ad-break auto-mute** with automatic volume restoration.
- External Sentry, PostHog, and remote `switches190.json` telemetry endpoints from the desktop extension are intentionally omitted for privacy and offline safety.
