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

## Playback Mapping

| Manifest `streamFormat` | Android behavior |
| --- | --- |
| `mp4` | Media3 `ExoPlayer` direct URI playback |
| `hls` | Media3 HLS playback |
| `dash` | Media3 DASH playback |
| `youtube` | external intent policy / future platform SDK adapter |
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

The Android applet may post lightweight JSON events to `eventEndpoint`.
Secrets, provider API keys and server-side forwarder credentials must stay outside the manifest and APK.

## Resume

Resume position is local device state keyed by:

```text
<appId>:<contentId>
```

The applet may use local storage for resume. It must not write resume state back to CMS/admin APIs directly.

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
- `appShortcut` opens package/deep link/web URL through Android intent policy.
- If no handler exists, the app shows an error without crashing.
