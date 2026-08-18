# Android TV Applet Verification Log

## 2026-08-18

YouTube/Google TV readiness hardening:

- Added production-v1 YouTube policy: `streamFormat: "youtube"` opens through external platform handlers and is accepted only for recognized YouTube hosts.
- Added manifest validation before runtime adapters consume downloaded manifests.
- Added last-known-good remote manifest storage with fallback to bundled asset when the remote manifest fails fetch/decode/validation.
- Added policy checks for direct playback URL schemes, YouTube URLs, external/appShortcut URLs, telemetry endpoints and DRM license URLs.
- Added HTTPS App Links host policy in runtime parsing through configured `APP_LINK_HOST`.
- Updated Google Play publication docs to separate in-repo readiness from Play Console/domain blockers.

Checks:

```bash
./gradlew testDebugUnitTest assembleDebug
./tools/validate-release-inputs.sh
./tools/prepare-hosting-package.sh local-smoke
./tools/validate-hosting-package.sh --allow-placeholder-assetlinks
./gradlew bundleRelease -PAPP_LINK_HOST=apps.example.com -PMANIFEST_URL=https://apps.example.com/universal-media/android-tv/stable/manifest.json
./tools/validate-release-aab.sh
```

Result:

- debug tests/build: passed;
- release input validation: passed;
- manifest hosting package validation with placeholder assetlinks allowed: passed;
- release AAB smoke: passed;
- release AAB compatibility validation passed: `release_aab_ok native_abis=4 elf_load_alignment=0x4000`;
- R8 still emits Kotlin metadata compatibility warnings, but does not fail the release build.

## 2026-08-09

Physical Google TV onboarding:

- Device: PEAQ Google TV 4K Stick.
- Windows ADB serial observed: `2525013067`.
- Initial ADB state: `unauthorized`.
- Interpretation: Windows ADB sees the physical Google TV stick, but USB debugging RSA authorization still needs to be accepted on the TV.
- Next required step: enable/confirm `Developer options` -> `USB debugging` and accept `Allow USB debugging?` on the device.
- Runbook added: [physical-google-tv-device-setup.md](physical-google-tv-device-setup.md).

After RSA approval:

- ADB state changed to `device`.
- ADB details: `product:SEI700SMSG`, `model:PGS4000`, `device:YZF`.
- Physical display query: `wm size` returned `1920x1080`; `wm density` returned `320`.
- APK install: `Success`.
- Main activity launch: `Status: ok`, `Activity: app.universalmedia.androidtv/.MainActivity`.
- Window focus: `app.universalmedia.androidtv/.MainActivity`.
- Physical screenshot verified TV layout with side nav and focused showcase hero.
- Short logcat sample after launch had no `FATAL EXCEPTION`, `AndroidRuntime` crash or ANR.

Commands used:

```bash
./gradlew testDebugUnitTest assembleDebug
/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe -s 2525013067 install -r app/build/outputs/apk/debug/app-debug.apk
/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe -s 2525013067 shell am start -W app.universalmedia.androidtv/.MainActivity
```

Pending manual smoke:

- physical remote `OK` opens details panel;
- physical remote `OK` on `Play` opens direct playback;
- physical remote `Back` returns from player without crash.

Cable recovery note:

- Device later appeared as `offline`; root cause was a bad/non-data USB cable.
- After cable replacement, ADB returned to `2525013067 device product:SEI700SMSG model:PGS4000 device:YZF`.
- Reinstall after cable replacement: `Success`.
- Relaunch after cable replacement: `Status: ok`, `Activity: app.universalmedia.androidtv/.MainActivity`.
- Window focus after relaunch: `app.universalmedia.androidtv/.MainActivity`.

Manifest image loading note:

- Physical PEAQ screenshot showed empty poster/background areas when fixture image URLs resolved as SVG placeholders.
- Fixture manifest image URLs were changed to explicit PNG responses from the same manifest fields (`logoUrl`, `splashUrl`, `posterUrl`, `backgroundUrl`).
- No content images were imported directly into the applet; content media access remains manifest-driven.
- `coil-svg` support was added so future manifest-provided SVG image URLs can be decoded without bypassing the manifest.
- Rebuild passed with `./gradlew testDebugUnitTest assembleDebug`.
- Reinstall on `2525013067` returned `Success`; relaunch returned `Status: ok`.
- Physical screenshot verified the focused home hero background renders from manifest URL.
- D-pad navigation to `Continue Watching` verified poster cards and `Live Now` image areas render from manifest URLs.

Side navigation smoke:

- Initial physical test showed side nav focus moved with D-pad, but `OK` did not reliably activate focused text items.
- Side nav text items now handle `DPAD_CENTER`, `Enter`, and `NumPadEnter` directly while preserving manifest-driven routes.
- Rebuild passed with `./gradlew testDebugUnitTest assembleDebug`.
- Reinstall on `2525013067` returned `Success`; relaunch returned `Status: ok`.
- Physical D-pad/OK verified each manifest tab opens the expected screen:
  - `Home` -> `Showcase Home`;
  - `Live` -> `Live` with `Channels`;
  - `Apps` -> `Apps` with `Open A Service`;
  - `Search` -> `Search` with `Keyboard`;
  - `Subscribe` -> `Subscription` with plan content.
- Short logcat sample after the menu test had no `FATAL EXCEPTION`, `AndroidRuntime` crash or ANR.

Physical details/play/back smoke:

- Reinstall on `2525013067` returned `Success`; relaunch returned `Status: ok`.
- Physical D-pad/OK on the focused home hero opened the details panel for `showcase-feature`.
- Details panel showed manifest-provided poster, title, metadata badges and focused `Play` action.
- `OK` on `Play` opened the direct player for the MP4 item; physical `Back` returned to the details panel without crash.
- Direct play deep link for HLS item `showcase-episode` opened Media3 playback with visible video frame.
- Physical `Back` returned from HLS playback to the details panel for `showcase-episode`.
- Window focus remained on `app.universalmedia.androidtv/.MainActivity`.
- Short logcat samples after playback tests had no `FATAL EXCEPTION`, `AndroidRuntime` crash or real ANR.

Portal-to-Android production contract gate:

- Generated hosting package with `./tools/prepare-hosting-package.sh 2026-08-09.portal-android-contract`.
- Local manifest contract validation passed with `./tools/validate-hosting-package.sh --allow-placeholder-assetlinks`.
- Strict hosting validation intentionally remains blocked until `assetlinks.json` has the Play App Signing SHA-256 fingerprint.
- Android unit tests parsed the generated stable manifest via `-DHOSTING_MANIFEST_UNDER_TEST=build/manifest-hosting-package/public/universal-media/android-tv/stable/manifest.json`.
- Debug build and release AAB build passed against production-style `MANIFEST_URL`.
- Release AAB compatibility validation passed: `release_aab_ok native_abis=4 elf_load_alignment=0x4000`.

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

Release readiness automation check:

```bash
./tools/validate-release-inputs.sh
./tools/prepare-hosting-package.sh local-smoke
./gradlew testDebugUnitTest assembleDebug bundleRelease -PAPP_LINK_HOST=apps.example.com -PMANIFEST_URL=https://apps.example.com/universal-media/android-tv/stable/manifest.json
```

Result:

- release input validation: passed;
- manifest hosting package generated at `build/manifest-hosting-package`;
- debug tests/build: passed;
- release AAB smoke: passed;
- local AAB path: `app/build/outputs/bundle/release/app-release.aab`;
- release risk: R8 emitted Kotlin metadata compatibility warnings but did not fail the build.

Local upload signing check:

```bash
./tools/create-upload-keystore.sh
./tools/validate-release-inputs.sh
./gradlew bundleRelease -PAPP_LINK_HOST=apps.example.com -PMANIFEST_URL=https://apps.example.com/universal-media/android-tv/stable/manifest.json
./tools/show-upload-key-fingerprint.sh
```

Result:

- local-only `signing.properties` and `keystore/release-upload-key.jks` created;
- upload-signed `app-release.aab` generated;
- local upload key SHA-256: `D8:42:5E:63:1D:46:81:F8:37:F4:A3:F1:7E:2B:05:9B:CC:5F:7B:11:B4:7E:04:60:1E:8A:4D:0D:8C:5A:65:EA`;
- `signing.properties` and `keystore/` are ignored by git.

Notes:

- Phone screenshot is only a smoke-test proxy. Android TV / Google TV verification still needs a TV-class emulator/device.
- WSL `adb` and Windows `adb.exe` can conflict on `tcp:5037`; use one ADB server at a time.
- Phone should stay in portrait for compact smoke tests. TV layout must be validated separately on a TV-class width/device.
