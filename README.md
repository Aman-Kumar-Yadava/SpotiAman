# Blockify for Android (Spotify Web)

An Android Jetpack Compose wrapper for **Spotify Web** (`https://open.spotify.com/`) with **Blockify** (`nfmlkliedggdodlbgghmmchhgckjoaml`, v1.9.9.2) ad-blocking rules, silent media replacements, cosmetic CSS rules, and ad-break auto-mute built in natively.

## Note on Chrome Web Store Extensions
Android `WebView` cannot install `.crx` packages directly from the Chrome Web Store. Instead, this app embeds Blockify's bundled rulesets, silent `noop` media/script replacements, and ad-break detection scripts directly into the Android `WebView` engine so they run immediately on `open.spotify.com`, `youtube.com`, `twitch.tv`, and `hulu.com`.

## What's Included
- Desktop Chrome User-Agent spoofing & Widevine DRM (`RESOURCE_PROTECTED_MEDIA_ID`) permission handling so `open.spotify.com` plays directly in the app.
- Native request interception backed by domain lists extracted from Blockify's bundled `rules.json`, `ublock-filters`, `easylist`, `easyprivacy`, `pgl`, and `urlhaus-full` filters.
- Silent `noop-1s.mp4`, `noop-0.1s.mp3`, `noop.js`, `noop.css`, and `noop.html` responses for matched ad requests.
- Real-time Spotify & YouTube ad-break auto-mute with automatic volume restoration.
- Blockify popup controls (Shield toggles, Rulesets & live blocked log, Quick Sites & Exceptions allowlist, Help & Rate dialog) persisted via DataStore.
- External Sentry, PostHog, and remote `switches190.json` analytics/telemetry endpoints from the desktop extension are intentionally omitted for privacy and offline safety.
