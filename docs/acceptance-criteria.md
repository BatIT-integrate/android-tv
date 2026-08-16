# Android TV Applet Acceptance Criteria

## Runtime v0.2

Аплет вважається готовим для наступного handoff-кроку, якщо:

- `Universal App Manifest` читається з `MANIFEST_URL`, а без нього працює fallback `assets/universal-showcase.manifest.json`;
- generated hosting package для stable `MANIFEST_URL` містить повний `Universal App Manifest`, валідний checksum і проходить `./tools/validate-hosting-package.sh`;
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
- release AAB проходить `./tools/validate-release-aab.sh`, включно з 32/64-bit ABI і 16 KB ELF alignment для bundled native libraries.

## Runtime v0.3

Аплет вважається готовим для Play internal testing hardening, якщо:

- content item може оголошувати `captions[]`, і direct Media3 playback передає subtitle tracks у player;
- content item може оголошувати `drm`, і runtime будує Media3 DRM configuration без secrets у APK або manifest examples;
- direct `mp4`, `hls`, `dash` items можна зберегти в app-specific offline cache;
- якщо direct item має cached file, playback використовує локальний file URI;
- cached item можна видалити;
- gated content із `entitlement.required=true` не запускає playback без локального auth/unlock state;
- auth/unlock state є app-local development gate, а не production OAuth/Billing substitute;
- subscription/IAP blocks показують product id і action для unlock gate;
- search keyboard змінює query state, а `searchResults` фільтрує content за title/tags/description;
- YouTube/external playback відкривається platform intent policy, якщо device має handler;
- `appShortcut` відкриває declared package/deep link/web URL через platform intent policy;
- якщо external handler недоступний, UI показує зрозумілу помилку без crash;
- фізичний Google TV / Android TV device проходить smoke: пульт рухає focus, `OK` відкриває details і запускає direct playback, `Back` повертає з player без crash;
- custom scheme і HTTPS-style deep links парсяться unit test-ами;
- `./gradlew testDebugUnitTest assembleDebug` проходить після нових adapters.

## Runtime v0.4 Trust Boundary Hardening

Перед production-oriented rollout runtime/publisher contract вважається hardened, якщо:

- downloaded manifest проходить structural validation до виконання security-sensitive adapters;
- unsupported/invalid `schemaVersion` або malformed security-sensitive fields fail closed;
- unknown optional fields можуть ігноруватися, але не розширюють runtime capabilities;
- production manifest має version/provenance metadata або publisher-side equivalent, достатній для traceability;
- hosting/publisher layer перевіряє integrity через checksum/content hash, а runtime diagnostics можуть ідентифікувати accepted manifest version/hash;
- malformed новий remote manifest не знищує last-known-good/fallback path;
- production rollback/downgrade policy визначена явно;
- external URL/deep-link schemes проходять allowlist/policy check до intent execution;
- `appShortcut` package/deep-link/web target проходить capability policy;
- telemetry endpoint і DRM license host проходять production endpoint policy;
- manifest не може передати runtime secrets, privileged credentials або довільні auth headers;
- locally inferred/resume/cache/search/development-unlock state не записується напряму в CMS/admin authoritative state;
- blocked external intent, rejected deep link, manifest validation failure і manifest fallback мають non-blocking diagnostic/telemetry path без secrets або raw user PII;
- policy rejection показує graceful UI/error behavior і не призводить до crash;
- security boundary відповідає `docs/adr/0002-manifest-trust-and-runtime-security-boundary.md`.

## Non-goals

- signed release build;
- production OAuth provider;
- real Google Play Billing purchase flow без Play Console products;
- DRM license server secrets або auth headers у manifest;
- YouTube native SDK integration, якщо офіційний/дозволений SDK для Android TV не вибраний окремим ADR;
- offline cache quota/eviction policy beyond app-specific manual cache;
- cryptographic manifest signing implementation until publisher/backend support is designed and accepted separately.
