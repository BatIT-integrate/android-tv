# Android TV Applet Verification Log

## 2026-08-07

Environment:

- Host workflow: WSL + Windows ADB from Android Studio SDK.
- Physical USB device: `CPH2465`, serial `5a5807b3`, status `device`.
- TV-class emulator: `UniversalMedia_TV_1080p_API36`, serial `emulator-5554`, model `sdk_google_atv64_x86_64`, size `1920x1080`.
- Android Studio path: `C:\Program Files\Android\Android Studio1\bin\studio64.exe`.
- Project path: `D:\Project\Specification_Universal_Media_Portal\android-tv-applet`.

Checks:

```bash
./gradlew testDebugUnitTest assembleDebug
```

Result: passed.

Device install and launch:

```bash
adb.exe install -r app/build/outputs/apk/debug/app-debug.apk
adb.exe shell am start -W -a android.intent.action.VIEW -d 'universalmedia://open?contentId=demo-hls' app.universalmedia.androidtv
adb.exe logcat -d -t 300
```

Result:

- install: `Success`;
- deep link activity launch: `Status: ok`;
- no `FATAL EXCEPTION` / `AndroidRuntime` crash in short logcat sample.

Screenshots:

- `build/device-deeplink-screen.png` showed TV layout was too wide for phone portrait.
- `build/device-compact-deeplink-screen.png` verified compact phone layout after width-class adaptation.
- `build/device-compact-opaque-details.png` verified compact details panel is opaque and readable in portrait.
- `build/device-play-deeplink-screen.png` verified `universalmedia://play?contentId=demo-hls` opens Media3 playback and renders video frames.
- `build/tv-emulator-open-deeplink.png` verified TV-class emulator launch at `1920x1080`.
- `build/tv-emulator-open-deeplink-wide-nav.png` verified readable TV side nav after width adjustment.
- `build/tv-emulator-open-deeplink-opaque-details.png` verified opaque TV details panel without text bleed-through.
- `build/tv-emulator-play-deeplink.png` verified `universalmedia://play?contentId=demo-hls` renders Media3 playback on TV emulator.
- `build/tv-emulator-universal-showcase.png` verified default `universal-showcase.manifest.json` renders TV navigation tabs, showcase screen title and details panel from `universalmedia://open?contentId=showcase-feature`.
- `build/tv-emulator-universal-showcase-home-v2.png` verified default showcase home after specialized block renderer update.
- `build/tv-emulator-universal-showcase-live-v2.png` verified `liveGuide` renders as channel rows with `ON AIR` state.
- `build/tv-emulator-universal-showcase-search-v2.png` verified `searchKeyboard` and `searchResults` render with visible fallback tile surfaces when network posters are unavailable.

Additional 2026-08-07 check:

```bash
./gradlew testDebugUnitTest assembleDebug
adb.exe -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb.exe -s emulator-5554 shell am start -W -a android.intent.action.VIEW -d 'universalmedia://open?contentId=showcase-feature' app.universalmedia.androidtv
```

Result:

- build/tests: passed;
- install: `Success`;
- deep link activity launch: `Status: ok`;
- short logcat sample: no `FATAL EXCEPTION` / `AndroidRuntime` crash.
- specialized renderer smoke: Home, Live and Search tabs captured on TV emulator.

Alternate fixture check:

```bash
./gradlew assembleDebug -PASSET_MANIFEST=river-city-public-media.manifest.json
```

Result: passed.

Runtime hardening check:

```bash
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleDebug -PAPP_LINK_HOST=apps.example.com -PMANIFEST_URL=https://apps.example.com/universal-media/android-tv/stable/manifest.json
./gradlew assembleDebug
```

Result:

- manifest model parses captions, DRM, entitlement, appShortcut and new capabilities;
- HTTPS App Links parser tests pass for `/watch/<contentId>` and `/play/<contentId>`;
- default debug build passes after captions/DRM/offline cache/auth/search/shortcut adapters;
- release-style manifest placeholders for `APP_LINK_HOST` pass Android manifest processing.

Notes:

- Phone screenshot is only a smoke-test proxy. Android TV / Google TV verification still needs a TV-class emulator/device.
- WSL `adb` and Windows `adb.exe` can conflict on `tcp:5037`; use one ADB server at a time.
- Phone should stay in portrait for compact smoke tests. TV layout must be validated separately on a TV-class width/device.
