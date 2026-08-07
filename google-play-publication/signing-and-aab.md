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

## Gradle Work

Додати `signingConfigs.release` і `buildTypes.release`.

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
```

Після upload в Play Console треба перевірити generated APKs і supported devices.
