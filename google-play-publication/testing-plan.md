# Google Play Testing Plan

## Tracks

1. Internal testing
2. Closed testing
3. Production staged rollout

## Internal Testing Gate

Required:

- signed AAB uploaded;
- local AAB passes `./tools/validate-release-aab.sh`;
- app installs from Play internal track;
- production manifest URL loads;
- generated stable manifest package passes `./tools/validate-hosting-package.sh --allow-placeholder-assetlinks`;
- final production hosting package passes strict `./tools/validate-hosting-package.sh` after Play App Signing SHA-256 is added;
- no startup crash;
- D-pad navigation works;
- playback smoke works for `mp4`, `hls`, `dash`;
- unsupported formats show graceful fallback.

## Closed Testing Gate

Required:

- at least one TV-class emulator pass;
- at least one physical Android TV / Google TV device pass;
- App Links verification pass;
- Pre-launch report reviewed;
- Data safety / privacy checked;
- production manifest rollback tested.

## Device Matrix

Minimum:

| Device | Purpose | Status |
| --- | --- | --- |
| Android TV emulator 1920x1080 | layout + D-pad smoke | partial pass |
| Physical USB phone | compact crash smoke only | partial pass |
| Physical Google TV / Android TV device | required before public release | pending |

## Smoke Cases

- Launch from TV launcher.
- Open Home tab.
- Open Live tab.
- Open Apps tab.
- Open Search tab.
- Open Subscribe tab.
- Open details.
- Play MP4.
- Play HLS.
- Play DASH.
- Open YouTube item and see fallback.
- Open WebRTC item and see fallback.
- Disconnect network and relaunch.
- Bad manifest URL and relaunch.
- App Link `/watch/<contentId>`.
- App Link `/play/<contentId>`.

## Current Evidence

Existing screenshots in `android-tv-applet/build/`:

- `tv-emulator-universal-showcase-home-v2.png`
- `tv-emulator-universal-showcase-live-v2.png`
- `tv-emulator-universal-showcase-search-v2.png`

## Release Blockers

- No physical Android TV / Google TV validation yet.
- No signed release AAB yet.
- No production HTTPS manifest endpoint yet.
- No App Links verification yet.
- No Play Console pre-launch report yet.
