# Android App Links Plan

## Current State

Аплет має custom scheme:

```text
universalmedia://open?contentId=<id>
universalmedia://play?contentId=<id>
```

Це корисно для QA, але для production потрібні verified HTTPS App Links.

## Target URLs

```text
https://apps.example.com/watch/<contentId>
https://apps.example.com/play/<contentId>
```

## Android Manifest Target

Додати intent filter:

```xml
<intent-filter android:autoVerify="true">
    <action android:name="android.intent.action.VIEW" />

    <category android:name="android.intent.category.DEFAULT" />
    <category android:name="android.intent.category.BROWSABLE" />

    <data android:scheme="https" />
    <data android:host="apps.example.com" />
</intent-filter>
```

Route parsing має підтримати HTTPS path:

```text
/watch/<contentId> -> open details
/play/<contentId> -> autoplay
```

Gradle build property:

```bash
./gradlew bundleRelease -PAPP_LINK_HOST="apps.example.com"
```

## assetlinks.json Template

Публікувати за адресою:

```text
https://apps.example.com/.well-known/assetlinks.json
```

Starter template:

```text
google-play-publication/templates/public/.well-known/assetlinks.json
```

Template:

```json
[
  {
    "relation": ["delegate_permission/common.handle_all_urls"],
    "target": {
      "namespace": "android_app",
      "package_name": "app.universalmedia.androidtv",
      "sha256_cert_fingerprints": [
        "REPLACE_WITH_PLAY_APP_SIGNING_SHA256"
      ]
    }
  }
]
```

SHA-256 брати з Play Console після першого upload AAB.

## Verification Commands

```bash
adb shell pm set-app-links --package app.universalmedia.androidtv 0 all
adb shell pm verify-app-links --re-verify app.universalmedia.androidtv
adb shell pm get-app-links app.universalmedia.androidtv
```

## Acceptance Criteria Before Code

- HTTPS intent filter має broad host scope.
- `assetlinks.json` валідний JSON.
- SHA-256 fingerprint відповідає Play App Signing key.
- `https://apps.example.com/watch/showcase-feature` відкриває details.
- `https://apps.example.com/play/showcase-feature` відкриває player.
- Custom scheme лишається для QA, але Play release документація посилається на HTTPS links.
