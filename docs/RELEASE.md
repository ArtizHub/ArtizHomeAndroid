# SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
# SPDX-License-Identifier: AGPL-3.0-or-later

# Release process

This document describes how to build a signed release APK and publish it through
GitHub Actions so the in-app updater can distribute it.

## How it works

The workflow `.github/workflows/release.yml` runs only when a version tag is pushed:

```bash
git tag v1.2.3
git push origin v1.2.3
```

It then:

1. Checks out the full history (so `versionCode` grows monotonically).
2. Installs JDK 21, the Android SDK, NDK `29.0.14206865`, CMake `4.1.2` and platform 37.
3. Generates `gradle.properties` (the build reads `NC_TEST_SERVER_*` without a fallback).
4. Decodes the release keystore from the `KEYSTORE_BASE64` secret.
5. Builds `:app:assembleGenericRelease` with `versionName` taken from the tag.
6. Verifies the APK signature and attaches the APK to a GitHub Release.

The tag **must** equal the app `versionName` (e.g. tag `v1.2.3` → version `1.2.3`),
otherwise the in-app updater compares the wrong versions and never offers the update.

## One-time setup: create the signing keystore

Generate a keystore once and keep it forever. Losing it breaks all future updates,
because Android only allows an update when the signing certificate matches.

```bash
keytool -genkeypair -v \
  -keystore artizhome-release.keystore \
  -alias artizhome \
  -keyalg RSA -keysize 4096 \
  -validity 10000 \
  -storetype PKCS12
```

Back the keystore up in a password manager and an offline copy. It is never committed:
`.gitignore` already excludes `*.keystore`, `*.jks` and `keystore.properties`.

### Local signing (optional)

To sign release builds locally, create `keystore.properties` in the repository root:

```properties
storeFile=/absolute/path/to/artizhome-release.keystore
storePassword=...
keyAlias=artizhome
keyPassword=...
```

When this file is absent and no `RELEASE_*` env vars are set, release builds stay unsigned
so local development is unaffected.

## Required GitHub Actions secrets

Add these under **Settings → Secrets and variables → Actions**:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | `base64 -i artizhome-release.keystore` |
| `KEYSTORE_PASSWORD` | keystore store password |
| `KEY_ALIAS` | `artizhome` |
| `KEY_PASSWORD` | key password |

Create `KEYSTORE_BASE64` with:

```bash
base64 -i artizhome-release.keystore | pbcopy   # macOS
```

## Verify the APK fingerprint

After the first release, print the signing fingerprint and update the block in `README.md`
so users can verify downloaded APKs:

```bash
keytool -list -v -keystore artizhome-release.keystore | grep SHA256
```

## Cutting a release

1. Make sure `master`/`main` is feature-frozen and green.
2. Bump nothing in code; the version comes from the tag.
3. Tag and push:

   ```bash
   git tag v1.2.3
   git push origin v1.2.3
   ```

4. Watch the **Release** workflow. On success the APK is attached to the `v1.2.3` release
   and becomes available to the in-app updater via the GitHub Releases API.