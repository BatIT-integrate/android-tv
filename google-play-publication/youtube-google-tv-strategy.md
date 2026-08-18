# YouTube Google TV Strategy

## Decision

Production v1 uses YouTube as an external provider route, not as native in-app Media3 playback.

Manifest items with:

```json
{
  "playback": {
    "url": "https://www.youtube.com/watch?v=VIDEO_ID",
    "streamFormat": "youtube"
  }
}
```

are handled through Android platform intent routing. The applet does not download, proxy, transform, extract or re-host YouTube audiovisual content.

## Runtime Rules

- `streamFormat: "youtube"` must point to a recognized YouTube host such as `youtube.com`, `www.youtube.com`, `m.youtube.com`, `music.youtube.com` or `youtu.be`.
- YouTube items are not passed to Media3 direct playback.
- If a device has a YouTube-capable handler, the item opens externally.
- If no handler is available, the app shows a graceful error instead of crashing.
- Store listing text must not promise native YouTube playback.

## Universal Media Portal Publisher Rules

For a YouTube channel or playlist applet, the Portal publisher should emit:

- stable `content[].id` values derived from the portal catalog, not raw mutable titles;
- `streamFormat: "youtube"` for YouTube watch URLs;
- poster/background metadata that the publisher has rights to display;
- no YouTube API keys, OAuth tokens, cookies or playback extraction URLs in the public manifest;
- no subscription/entitlement claims unless backend auth/Billing is integrated.

## Future Native Adapter

A native YouTube adapter requires a separate ADR before implementation. That ADR must confirm the official SDK/API surface, Google Play policy constraints, user experience, telemetry boundaries and whether Android TV devices are expected to have the YouTube app installed.
