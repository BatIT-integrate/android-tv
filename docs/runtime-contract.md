# Android TV Runtime Contract

## Inputs

Primary input:

```text
Universal App Manifest
```

Runtime source order:

1. `BuildConfig.MANIFEST_URL`, set by Gradle property `MANIFEST_URL`.
2. `BuildConfig.ASSET_MANIFEST`, set by Gradle property `ASSET_MANIFEST`.
3. `app/src/main/assets/universal-showcase.manifest.json` fallback for local smoke tests.

Release builds should also set:

```text
APP_LINK_HOST=<production host for /watch and /play links>
```

The applet must not read Payload/CMS collections directly.

Bundled fixtures:

- `universal-showcase.manifest.json`: wide-coverage manifest for current Android TV runtime capabilities.
- `river-city-public-media.manifest.json`: imported manifest from the richer generated demo project.
- `demo-manifest.json`: minimal legacy smoke fixture.

## Manifest Trust Boundary

A downloaded manifest is external configuration data, not an authority boundary. Before runtime adapters consume it, the applet must validate the manifest structure and security-sensitive fields.

Production policy should validate at least:

- supported `schemaVersion` and required fields;
- valid and unique content identifiers;
- supported playback declarations and URI schemes;
- endpoint syntax and production endpoint policy;
- security-sensitive fields without silently widening capabilities.

Published production manifests should be traceable through version/provenance metadata such as `manifestId`, `projectId`, `version`, `schemaVersion`, `generatedAt`, `sourceRevision`, `environment`, `publisher` and `contentHash` when the publisher provides them.

The distribution/runtime boundary should support a last-known-good manifest. A malformed new manifest must fail closed for the unsafe behavior and should not destroy a previously valid local fallback. Production publication should define explicit rollback/downgrade policy.

Runtime implementation status:

- downloaded manifests are decoded through a structural/runtime policy before use;
- valid remote manifests are stored as last-known-good local fallback;
- malformed remote manifests fall back to last-known-good, then bundled asset;
- YouTube URLs are accepted only for recognized YouTube hosts and are routed externally;
- telemetry and DRM endpoints are constrained before adapter use.

See `docs/adr/0002-manifest-trust-and-runtime-security-boundary.md`.

## Capability Policy

Manifest fields request platform behavior; they do not grant arbitrary Android capabilities.

External/privileged adapters must pass a policy check before execution. Production policy should constrain:

- external URL/deep-link schemes;
- web/telemetry/DRM hosts;
- `appShortcut` package/deep-link targets;
- credentials and request headers, which must not be supplied as public manifest secrets.

Conceptual flow:

```text
manifest request -> capability resolver -> policy check -> platform adapter -> execution
```

## Playback Mapping

| Manifest `streamFormat` | Android behavior |
| --- | --- |
| `mp4` | Media3 `ExoPlayer` direct URI playback |
| `hls` | Media3 HLS playback |
| `dash` | Media3 DASH playback |
| `youtube` | production v1 external intent policy; future platform SDK adapter requires a separate ADR |
| `external` | external intent policy |
| `webrtc` | unsupported in this MVP |

Direct `mp4`, `hls` and `dash` playback may use:

- `captions[]` -> Media3 subtitle configurations;
- `drm` -> Media3 DRM configuration;
- app-specific offline cache file URI when present.

DRM request headers must not contain secrets in public examples.

## Screen Classes

The applet is Android TV-first, but the local development loop may run on a physical USB phone.

Manifest navigation tabs route to screens through `route.params.screenId` or `route.params.id`.
The runtime keeps platform-specific blocks visible with a graceful fallback when the adapter is not implemented yet.

Runtime layout rule:

- width `< 700dp`: compact smoke-test layout, no side navigation, full-width details panel;
- width `>= 700dp`: TV layout with side navigation and right-side details panel.

The compact layout exists to keep phone verification readable. It is not the final Google TV visual target.

## Telemetry

Telemetry is opt-in from public manifest intent:

```json
{
  "analytics": {
    "enabled": true,
    "provider": "internal",
    "eventEndpoint": "https://example.com/api/telemetry/events"
  }
}
```

The Android applet may post lightweight JSON events to `eventEndpoint` only after endpoint policy accepts the destination.
Secrets, provider API keys and server-side forwarder credentials must stay outside the manifest and APK.

Runtime/security telemetry should use stable identifiers where available and may include `eventId`, `sessionId`, hashed device identifier, `appId`, manifest id/version, `contentId`, event type, adapter, result/error code, timestamp and app version.

Useful non-blocking diagnostics include manifest fetch/validation/fallback, playback failures, entitlement denial, blocked external intents, DRM failures, rejected deep links and unsupported adapters.

## State Boundaries And Resume

Runtime state is divided into:

```text
Published manifest = published configuration
Local app state     = device/runtime state
Backend/CMS state   = authoritative business/user state
```

Resume position is local device state keyed by:

```text
<appId>:<contentId>
```

The applet may use local storage for resume. It must not write resume state or other locally inferred state back to CMS/admin APIs directly. Any future authoritative backend mutation requires an explicit authenticated/validated backend API.

## Deep Links

MVP custom scheme:

```text
universalmedia://open?contentId=<contentId>
universalmedia://play?contentId=<contentId>
```

Rules:

- `contentId` must match a manifest `content[].id`.
- `open` opens details.
- `play` opens direct player only if the content item has playback.
- Unknown routes or missing content are ignored gracefully after manifest load.
- External/deep-link execution remains subject to capability policy.
- HTTPS App Links:

```text
https://<APP_LINK_HOST>/watch/<contentId>
https://<APP_LINK_HOST>/play/<contentId>
```

`APP_LINK_HOST` is supplied by Gradle property. Production must publish matching `assetlinks.json`.

## Access, Search And Shortcuts

- `entitlement.required=true` blocks playback until local runtime access state is satisfied.
- Current auth/unlock implementation is a development gate and must be wired to production OAuth/Billing before paid rollout.
- `searchKeyboard` updates query state; `searchResults` filters by title, description and tags.
- `appShortcut` may open package/deep link/web URL only through Android intent policy and capability checks.
- If a target is blocked or no handler exists, the app shows an error without crashing.
