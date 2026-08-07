# Android TV Applet

Перший native Android TV аплет для `Universal Media Portal`.

## Що вже є

- читає `Universal App Manifest` з `BuildConfig.MANIFEST_URL`;
- має fallback на `app/src/main/assets/universal-showcase.manifest.json`;
- має імпортований fixture `app/src/main/assets/river-city-public-media.manifest.json` зі складного demo project;
- показує manifest-driven screens, tabs, branded hero, rails, live/app/search/subscription blocks і details screen;
- підтримує D-pad focus для TV-пульта;
- програє `mp4`, `hls` і `dash` через AndroidX Media3;
- для `youtube` та `external` показує стан "зовнішній playback";
- зберігає локальну resume position для direct playback;
- відправляє opt-in playback telemetry, якщо manifest має `analytics.enabled=true` і `eventEndpoint`;
- підтримує custom deep links `universalmedia://open?contentId=...` і `universalmedia://play?contentId=...`;
- має compact phone layout для USB smoke-тестів на фізичному телефоні;
- не читає CMS напряму і не зберігає secrets у manifest.

## Запуск

```bash
cd android-tv-applet
./gradlew test assembleDebug
```

## Android Studio

У Android Studio відкрий папку:

```text
D:\Project\Specification_Universal_Media_Portal\android-tv-applet
```

Після Gradle Sync можна запускати конфігурацію `app` на Android TV emulator, Google TV device або звичайному Android device для smoke-перевірки.

Для підключення до live publish endpoint:

```bash
./gradlew assembleDebug -PMANIFEST_URL="http://10.0.2.2:3000/api/app-manifest/current?project=demo-youtube-channel"
```

На фізичному Android TV/телефоні заміни host на адресу dev-сервера в LAN, наприклад `http://192.168.2.234:3000/...`.

Для перевірки конкретного bundled manifest:

```bash
./gradlew assembleDebug -PASSET_MANIFEST=river-city-public-media.manifest.json
```

Default bundled manifest `universal-showcase.manifest.json` є "wide coverage" fixture: він покриває `showcaseHub`, `liveNowGuide`, `appLauncher`, `searchKeyboardResults`, `bundleOffer`, прямий playback, live stream, camera/WebRTC fallback, YouTube/external fallback і subscription/provider blocks.

## Runtime notes

- Acceptance criteria: [docs/acceptance-criteria.md](docs/acceptance-criteria.md)
- Runtime contract: [docs/runtime-contract.md](docs/runtime-contract.md)
- TV emulator setup: [docs/tv-emulator-setup.md](docs/tv-emulator-setup.md)
- Architecture decision: [../docs/adr/0048-android-tv-applet-manifest-runtime.md](../docs/adr/0048-android-tv-applet-manifest-runtime.md)
- Telemetry/resume decision: [../docs/adr/0049-android-tv-telemetry-and-resume-runtime.md](../docs/adr/0049-android-tv-telemetry-and-resume-runtime.md)
- Rich manifest fixture decision: [../docs/adr/0051-android-rich-manifest-fixture-and-screen-navigation.md](../docs/adr/0051-android-rich-manifest-fixture-and-screen-navigation.md)

Telemetry is non-blocking. If `eventEndpoint` is missing or unavailable, playback continues.

## Deep link smoke tests

```bash
adb shell am start -W -a android.intent.action.VIEW -d 'universalmedia://open?contentId=demo-hls' app.universalmedia.androidtv
adb shell am start -W -a android.intent.action.VIEW -d 'universalmedia://play?contentId=demo-hls' app.universalmedia.androidtv
```

On Windows from WSL, use the Windows SDK ADB when the phone is attached to Windows:

```bash
/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe shell am start -W -a android.intent.action.VIEW -d 'universalmedia://open?contentId=demo-hls' app.universalmedia.androidtv
```

## Межі MVP

- Немає DRM, captions UI, offline cache, auth або IAP enforcement.
- YouTube playback не емулюється нативним player-ом.
- Search/subscription/app shortcut blocks у цьому runtime поки мають manifest-aware presentation або graceful fallback, але не повну платформну інтеграцію.
