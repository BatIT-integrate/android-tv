# Signing And Android App Bundle Plan

## Current State

`app/build.gradle.kts` має debug-ready config:

- `applicationId = "app.universalmedia.androidtv"`
- `versionCode = 1`
- `versionName = "0.1.0"`
- release signing config ще не доданий.

## Target State

Google Play release artifact:

```text
android-tv-applet/app/build/outputs/bundle/release/app-release.aab
```

## Secrets Rule

Keystore, passwords і Play credentials не зберігати в git.

Рекомендовані local-only файли:

```text
android-tv-applet/keystore/release-upload-key.jks
android-tv-applet/signing.properties
```

`signing.properties` має бути ignored:

```properties
storeFile=keystore/release-upload-key.jks
storePassword=...
keyAlias=universal-media-upload
keyPassword=...
```

Local helper:

```bash
./tools/create-upload-keystore.sh
./tools/show-upload-key-fingerprint.sh
```

The helper creates ignored local files only. Back them up outside the repository.

## Gradle Work

Status:

- `signingConfigs.releaseUpload` читає local-only `signing.properties`, якщо файл існує.
- `buildTypes.release` має R8/resource shrink і `proguard-rules.pro`.
- Без `signing.properties` `bundleRelease` працює як smoke artifact для CI/local verification.
- Із `signing.properties` `bundleRelease` створює upload-signed AAB.
- Для Play upload треба створити upload key і local `signing.properties`.

Acceptance criteria перед кодом:

- release secrets не потрапляють у repository;
- `./gradlew bundleRelease` створює `.aab`;
- debug build продовжує працювати;
- versionCode збільшується перед кожним Play upload;
- release build використовує production `MANIFEST_URL`, не LAN/dev URL.

## Play App Signing

Рекомендовано використовувати Play App Signing:

- upload key локально/в CI;
- app signing key керується Google Play;
- SHA-256 для `assetlinks.json` брати з Play Console після першого upload.

## Local Verification Commands

```bash
./gradlew clean testDebugUnitTest bundleRelease
./tools/validate-release-aab.sh
```

Release-style smoke with production placeholders:

```bash
./gradlew bundleRelease \
  -PAPP_LINK_HOST=apps.example.com \
  -PMANIFEST_URL=https://apps.example.com/universal-media/android-tv/stable/manifest.json
```

Current local smoke output:

```text
app/build/outputs/bundle/release/app-release.aab
```

Current local AAB compatibility check:

```text
release_aab_ok native_abis=4 elf_load_alignment=0x4000
```

Local upload key fingerprint from the generated key:

```text
SHA256: D8:42:5E:63:1D:46:81:F8:37:F4:A3:F1:7E:2B:05:9B:CC:5F:7B:11:B4:7E:04:60:1E:8A:4D:0D:8C:5A:65:EA
```

Important: Android App Links `assetlinks.json` must use the Play App Signing certificate fingerprint after the first Play upload, not necessarily the local upload key fingerprint.

Після upload в Play Console треба перевірити generated APKs і supported devices.
