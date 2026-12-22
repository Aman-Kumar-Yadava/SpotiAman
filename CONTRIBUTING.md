# Contributing to SpotiAman

Thank you for your interest in improving **SpotiAman**! Please follow these guidelines to keep the project clean, secure, and open-source friendly.

## Before You Contribute
- Check existing [GitHub Issues](https://github.com/Aman-Kumar-Yadava/SpotiAman/issues) before opening a new bug report or pull request.
- Discuss major architectural changes or new permissions in an issue first.

## Code & Security Standards
- Write clean **Kotlin** and **Jetpack Compose** (Material 3) following MVVM (`StateFlow` + `ViewModel`).
- Keep changes minimal, focused, and easy to review.
- Maintain **48.dp minimum touch targets** and proper `contentDescription` labels for accessibility.
- **Never** commit secrets, API keys, private signing keystores (`.jks`, `.keystore`), passwords, or personal Spotify cookies (`sp_dc`).
- **Do not** add analytics, crash trackers, ad SDKs, or proprietary dependencies (Play Services, Firebase, etc.).
- **Do not** add broad permissions (storage, location, camera, contacts, `QUERY_ALL_PACKAGES`).

## Licensing & Asset Rules
- Only submit **original code**, assets, or third-party resources under verified compatible open-source licenses.
- **Do not** commit proprietary logos, trademarked icons, or source-available code copied without permission.
- Document any new open-source dependency or filter list in `THIRD_PARTY_NOTICES.md`.

## Building & Testing Locally
```bash
# Build Debug APK
./gradlew :app:assembleDebug

# Build minified Release APK
./gradlew :app:assembleRelease
```

## Pull Request Checklist
- [ ] App compiles cleanly (`./gradlew :app:assembleDebug :app:assembleRelease`).
- [ ] No hardcoded credentials, cookies, or personal data.
- [ ] No unnecessary permissions or proprietary libraries added.
- [ ] New strings placed in `res/values/strings.xml`.
- [ ] Documentation updated if user-facing behavior changed.
