# Production Manifest Hosting Plan

## Recommendation

Використати Cloudflare Pages або інший static HTTPS hosting із custom domain.

Production аплет має читати stable URL:

```text
https://apps.example.com/universal-media/android-tv/stable/manifest.json
```

## Directory Shape

```text
public/
  universal-media/
    android-tv/
      stable/
        manifest.json
        checksums.json
      releases/
        2026-08-07.1/
          manifest.json
          checksums.json
        2026-08-07.2/
          manifest.json
          checksums.json
```

Starter template already exists in:

```text
google-play-publication/templates/public/
```

Local package generator:

```bash
./tools/prepare-hosting-package.sh <publishVersion>
./tools/validate-hosting-package.sh --allow-placeholder-assetlinks
```

Output:

```text
build/manifest-hosting-package/
```

This package can be uploaded to Cloudflare Pages, Firebase Hosting or another static host after replacing `assetlinks.json` fingerprint.

`google-play-publication/templates/public/` is only a starter scaffold. The production upload directory must come from `build/manifest-hosting-package/`, because it contains a full `Universal App Manifest` generated from the applet/Portal fixture and a checksum matching `stable/manifest.json`.

Before the real production upload, replace `assetlinks.json` with the Play App Signing SHA-256 fingerprint and run strict validation:

```bash
./tools/validate-hosting-package.sh
```

## Publish Flow

```text
draft manifest
  -> schema validation
  -> smoke package
  -> releases/<version>/manifest.json
  -> promote stable pointer
```

## Cache Policy

Для `stable/manifest.json`:

```text
Cache-Control: public, max-age=300
ETag: enabled by host
Content-Type: application/json
```

Для `releases/<version>/manifest.json`:

```text
Cache-Control: public, max-age=31536000, immutable
Content-Type: application/json
```

## Android Build Integration

Release build має збиратися з production URL:

```bash
./gradlew bundleRelease -PMANIFEST_URL="https://apps.example.com/universal-media/android-tv/stable/manifest.json"
```

## Rollback

Rollback не потребує нового APK:

1. Перевірити попередній release manifest.
2. Перепромотити `stable/manifest.json`.
3. Дочекатися cache expiry.
4. Перевірити app launch/playback.

## Do Not Use

Google Drive не використовувати для production manifest:

- немає нормального hosting contract;
- проблеми з direct URLs, headers і cache;
- незручно підключати domain/rollback;
- Drive website hosting давно припинений.
