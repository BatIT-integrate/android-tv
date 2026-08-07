# Store Assets Checklist

## Required / Expected Assets

Exact Play Console requirements can change, тому перед upload перевірити current Play Console UI.

Prepare:

- [ ] App icon.
- [ ] Android TV banner.
- [ ] Feature graphic.
- [ ] TV screenshots.
- [ ] Phone screenshots only if app remains phone-compatible.
- [ ] Privacy policy web page.
- [ ] Support website or landing page.

## Current App Assets

Current local resources:

- `app/src/main/res/drawable/app_icon.xml`
- `app/src/main/res/drawable/app_banner.xml`

These are acceptable for development, але production release потребує branded raster/vector assets with final identity.

## Screenshot Plan

Use TV emulator and physical TV:

- Home screen.
- Live guide.
- Search screen.
- Details panel.
- Playback screen.

Current evidence:

- `build/tv-emulator-universal-showcase-home-v2.png`
- `build/tv-emulator-universal-showcase-live-v2.png`
- `build/tv-emulator-universal-showcase-search-v2.png`

## Branding Rules

- Не використовувати Google Play або Android marks як частину app identity.
- Не обіцяти функції, яких немає в runtime.
- Screenshots мають показувати реальний UI, не mockups.
