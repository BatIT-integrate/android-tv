# Android TV Applet Acceptance Criteria

## Runtime v0.2

Аплет вважається готовим для наступного handoff-кроку, якщо:

- `Universal App Manifest` читається з `MANIFEST_URL`, а без нього працює fallback `assets/universal-showcase.manifest.json`;
- bundled fixtures `universal-showcase.manifest.json` і `river-city-public-media.manifest.json` проходять parsing unit test;
- default fallback `assets/universal-showcase.manifest.json` покриває майже всі поточні runtime можливості аплета;
- невідомі optional manifest fields не ламають parsing;
- tabs із manifest navigation перемикають active screen;
- screen content показує app title, screen title, `hero`, `rail/grid/list`, live, app shortcut, search/subscription/provider blocks або явний fallback для platform-specific renderer;
- D-pad/keyboard focus має видимий focus state на hero/card;
- вузький фізичний телефон використовує compact smoke-test layout без side nav, щоб текст не обрізався через phone aspect ratio;
- широкий Android TV / Google TV екран використовує TV layout із side nav;
- details panel відкривається для content item і має play action;
- custom deep link `universalmedia://open?contentId=<id>` відкриває details для item;
- custom deep link `universalmedia://play?contentId=<id>` відкриває player для item з playback;
- `mp4`, `hls`, `dash` відкриваються через Media3 player;
- `youtube`, `external`, `webrtc` не маскуються під native direct stream і мають graceful fallback;
- playback start/progress/complete/error події надсилаються тільки якщо `manifest.analytics.enabled=true` і є `eventEndpoint`;
- telemetry payload не містить secrets, auth headers, payment data або raw user PII;
- resume position зберігається локально для direct playback formats;
- repeated install/run на фізичному USB-телефоні не дає `FATAL EXCEPTION` у короткому `logcat`;
- `./gradlew testDebugUnitTest assembleDebug` проходить.

## Non-goals

- DRM license flow;
- platform IAP/subscription enforcement;
- captions selection UI;
- offline cache;
- signed release build;
- YouTube native SDK integration.
- повна search keyboard логіка;
- platform subscription/IAP purchase flow;
- external app launch policy для `appShortcut`.
