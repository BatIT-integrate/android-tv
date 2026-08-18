# Release Notes Draft

## Internal Testing 0.1.0

```text
Initial Android TV internal test build.

Includes:
- manifest-driven home, live, apps, search and subscription screens;
- Android TV remote navigation;
- MP4, HLS and DASH playback through Media3;
- YouTube and external provider items opened through platform handlers;
- custom QA deep links and HTTPS App Links parsing;
- local resume position for direct playback.
- captions, DRM configuration, app-local offline cache and development entitlement gates for runtime validation.

Known limitations:
- no native YouTube SDK playback; YouTube opens externally in this build;
- no production subscription purchase flow;
- no production OAuth provider;
- DRM requires production license server policy outside the public manifest;
- offline cache remains app-local/manual without production quota or eviction scheduling.
```

## Closed Testing Template

```text
Closed testing update.

This build connects to the production manifest endpoint and adds Play-track validation for Android TV devices.
Please test launch, D-pad navigation, details, playback and deep links.
```
