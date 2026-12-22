# Release & Distribution Guide — SpotiAman

This guide covers **production keystore signing**, **GitHub Releases**, **SHA-256 verification**, and **Obtainium** setup.

> **Critical Rule:** Never commit a production keystore (`.jks` / `.keystore`), keystore password, or `local.properties` to Git. Never publish a public release signed with the repository's `debug.keystore` / `debug.keystore.base64`.

---

## 1. Create a Private Production Signing Keystore (Run Locally Once)

```bash
keytool -genkeypair -v \
  -keystore spotiaman-release.jks \
  -alias spotiaman \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

Back up `spotiaman-release.jks` and its password in a secure password manager. **If you lose it, existing users cannot install future updates over their current app.**

Print your public certificate SHA-256 fingerprint (safe to share in release notes):
```bash
keytool -list -v -keystore spotiaman-release.jks -alias spotiaman | grep SHA256
```

---

## 2. Configure GitHub Actions Secrets

Encode your keystore to Base64 (without committing the file):
```bash
base64 -w 0 spotiaman-release.jks > keystore.b64
# Copy contents of keystore.b64, then delete keystore.b64 immediately:
rm -f keystore.b64
```

In your GitHub repository go to **Settings → Secrets and variables → Actions → New repository secret** and add:

| Secret Name | Value |
| :--- | :--- |
| `RELEASE_KEYSTORE_BASE64` | Single-line Base64 output of `spotiaman-release.jks` |
| `RELEASE_KEYSTORE_PASSWORD` | Your keystore password |
| `RELEASE_KEY_ALIAS` | `spotiaman` (or your chosen alias) |
| `RELEASE_KEY_PASSWORD` | Your key password (if different from keystore password) |

The workflow (`.github/workflows/build.yml`) disables command tracing (`set +x`), decodes the keystore strictly into `$RUNNER_TEMP` with `chmod 600`, signs with `apksigner` (v1/v2/v3), verifies the signature, generates `.sha256`, and deletes the temp keystore in an `if: always()` cleanup step.

---

## 3. Publish a Tagged GitHub Release

Only push a version tag **after** production signing secrets are configured and you are ready to publish:

```bash
# Ensure versionName and versionCode in app/build.gradle.kts match the tag
git tag -a v1.0.0 -m "SpotiAman v1.0.0"
git push origin v1.0.0
```

What GitHub Actions automatically produces on `refs/tags/v*`:
- `SpotiAman-v1.0.0.apk` (R8 minified, resource-shrunk, zipaligned, v1/v2/v3 signed)
- `SpotiAman-v1.0.0.apk.sha256`
- GitHub Release titled **SpotiAman v1.0.0** using `.github/RELEASE_NOTES_v1.0.0.md`

*(Or run the workflow manually via **Actions → Build SpotiAman Release APK → Run workflow** with `publish_release = true`.)*

---

## 4. Manual Local Signing & Verification (Alternative)

```bash
# 1. Build minified release APK
./gradlew :app:assembleRelease

# 2. Align
BUILD_TOOLS=$(ls -d "$ANDROID_SDK_ROOT"/build-tools/* | sort -V | tail -n 1)
"$BUILD_TOOLS/zipalign" -f -p 4 \
  app/build/outputs/apk/release/app-release.apk \
  aligned-spotiaman.apk

# 3. Sign with your private keystore (prompts securely for password)
"$BUILD_TOOLS/apksigner" sign \
  --ks /path/to/spotiaman-release.jks \
  --ks-key-alias spotiaman \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out SpotiAman-v1.0.0.apk \
  aligned-spotiaman.apk

# 4. Verify signature & certificate
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs SpotiAman-v1.0.0.apk

# 5. Generate SHA-256 checksum
sha256sum SpotiAman-v1.0.0.apk > SpotiAman-v1.0.0.apk.sha256

# 6. Clean up intermediate file
rm -f aligned-spotiaman.apk
```

---

## 5. Obtainium Setup

**SpotiAman** is structured specifically for clean [Obtainium](https://github.com/ImranR98/Obtainium) tracking via GitHub Releases:
- Consistent semantic tags: `v1.0.0`, `v1.0.1`, `v1.1.0`, …
- Single unambiguous APK asset per release: `SpotiAman-v<version>.apk`
- Matching checksum asset: `SpotiAman-v<version>.apk.sha256`

### User Instructions to Add SpotiAman to Obtainium
1. Open **Obtainium** → tap **Add App**.
2. Paste this URL:
   ```text
   https://github.com/Aman-Kumar-Yadava/SpotiAman
   ```
3. Optional recommended settings:
   - **Include prereleases:** `Off`
   - **Filter APKs by Regular Expression:** `^SpotiAman-v[0-9.]+\.apk$`
   - **Verify APK matches version from tag:** `On`
4. Tap **Add** — Obtainium will automatically detect new tagged releases and update cleanly when signed with the same production key.

---

## 6. Upgrade Notes
- Always increment **both** `versionCode` (integer) and `versionName` (e.g., `1.0.1`) in `app/build.gradle.kts` before tagging a new release.
- Always sign every future release with the **exact same** `spotiaman-release.jks` keystore so Android allows seamless in-place upgrades.
- Users upgrading from a debug-signed build to your first production-signed release must **uninstall the debug-signed APK once** first (Android blocks signature mismatches).
