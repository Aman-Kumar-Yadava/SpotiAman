# Security Policy

## Supported Versions

| Version | Supported |
| :--- | :---: |
| `1.0.x` | Yes |

## Reporting a Vulnerability

If you discover a security vulnerability, cookie leak, unsafe WebView behavior, or supply-chain issue in **SpotiAman**, please **do not** disclose it in a public GitHub issue with sensitive details or proof-of-concept exploits.

Instead, report it privately via:
- **GitHub Security Advisories:** `https://github.com/Aman-Kumar-Yadava/SpotiAman/security/advisories/new`
- **Direct Contact:** Open a minimal issue titled `[Security] Request private contact` on [GitHub Issues](https://github.com/Aman-Kumar-Yadava/SpotiAman/issues) without including exploit details or cookies.

## Security Safeguards in SpotiAman
- **HTTPS-Only Networking:** `android:usesCleartextTraffic="false"` and an explicit `network_security_config.xml` trusting system CAs only.
- **No Cloud Backups of Session Data:** `android:allowBackup="false"` with explicit `backup_rules.xml` and `data_extraction_rules.xml` exclusions preventing Spotify `sp_dc` cookies and WebView data from leaving the device.
- **Input Validation:** Imported cookies are sanitized against RFC 6265 token rules (stripping CR/LF/`;`); external URLs are restricted to `http`/`https`; incoming `spotify:` deep-link IDs are strictly validated.
- **Origin-Restricted WebView Bridge:** Uses `WebViewCompat.addWebMessageListener` restricted to `https://open.spotify.com` (with fallback only on legacy WebViews).
- **Zero Telemetry:** No analytics, Sentry, PostHog, or remote switch polling.
- **Least-Privilege Permissions:** Only `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`, and `WAKE_LOCK`.

## Important Warnings
- **Spotify Session Cookies (`sp_dc`):** Treat `sp_dc` like your Spotify password. Never share exported cookie JSON or post screenshots with the **Reveal** toggle turned on.
- **Production APK Signing:** The repository contains a development/debug keystore (`debug.keystore.base64`) strictly for automated CI compilation. **Never** trust or distribute a public release signed with a known debug key. Always verify official releases using the published `.sha256` checksum and the maintainer's production signing certificate fingerprint.
