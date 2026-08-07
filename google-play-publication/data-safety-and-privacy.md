# Data Safety And Privacy Draft

## Current App Permissions

Current `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

No location, contacts, microphone, camera, storage or account permissions are currently declared.

## Current Data Behavior

Implemented:

- manifest fetch from configured endpoint;
- image/video network requests;
- optional telemetry only if manifest has `analytics.enabled=true` and `eventEndpoint`;
- local resume position keyed by `<appId>:<contentId>`.

Not implemented:

- login/auth;
- payment/IAP;
- user profiles;
- precise location;
- contacts;
- microphone/camera capture;
- advertising SDK.

## Data Safety Initial Position

For current runtime, likely declarations:

- App activity / interactions: only if telemetry enabled.
- Diagnostics: only if crash/analytics SDK is added later.
- Device or other IDs: only if analytics SDK/endpoint sends them.
- Personal info: no, unless future auth/profile is added.

This must be rechecked before Play submission against actual production build and SDK list.

## Privacy Policy Draft Notes

Privacy Policy має пояснювати:

- які manifest/media endpoints app calls;
- що app може завантажувати remote images/video;
- чи збираються playback events;
- які поля telemetry надсилає;
- що resume position зберігається локально;
- як користувач може звернутися щодо privacy.

## Telemetry Rules For Production

- No secrets in manifest.
- No auth headers from APK.
- No raw user PII in telemetry payload.
- Telemetry endpoint must be HTTPS.
- Telemetry must be non-blocking.
- If disabled/missing endpoint, playback continues.

## Open Items

- [ ] Вирішити, чи production app вмикає telemetry.
- [ ] Якщо так, задокументувати exact event schema.
- [ ] Опублікувати Privacy Policy URL.
- [ ] Заповнити Play Console Data safety section так, щоб вона збігалася з Privacy Policy.
- [ ] Перевірити dependency list перед release.
