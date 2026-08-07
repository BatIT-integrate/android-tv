# ADR 0001: Runtime hardening adapters

Дата: 2026-08-07

## Status

Accepted

## Context

Android TV applet уже вміє читати `Universal App Manifest`, показувати TV UI і програвати direct `mp4`, `hls`, `dash` streams. Для руху до Google Play internal testing треба прибрати MVP-прогалини: captions, DRM contract, offline cache, auth/access enforcement, search behavior, app shortcut policy і external playback routing.

## Decision

Runtime додає manifest-driven adapters:

- `captions[]` передаються у Media3 subtitle configurations;
- `drm` передається у Media3 DRM configuration без secrets у APK або public examples;
- direct non-live `mp4`, `hls`, `dash` можна зберігати в app-specific offline cache;
- `entitlement.required=true` блокує playback до локального auth/unlock state;
- `searchKeyboard` оновлює query state, а `searchResults` фільтрує content;
- `youtube` і `external` відкриваються через Android intent policy;
- `appShortcut` відкриває package/deep link/web fallback через Android intent policy;
- HTTPS App Links використовують Gradle property `APP_LINK_HOST`.

## Consequences

- Аплет став ближчим до Play internal testing, але production billing/auth/DRM secrets усе ще мають підключатися окремо.
- Поточний auth/unlock state є runtime enforcement hook, не заміна Google Play Billing або OAuth.
- Offline cache поки manual і app-specific, без quota/eviction scheduler.
- YouTube native SDK не додається без окремого рішення щодо офіційного SDK/policy.
