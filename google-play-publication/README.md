# Google Play Publication Pack

Ця директорія містить робочий пакет для підготовки Android TV аплета до Google Play.

Стан на 2026-08-07: аплет готовий для internal smoke / closed testing handoff, але ще не готовий для public production release.

## Ціль

Підготувати контрольований шлях:

```text
debug APK smoke -> signed AAB -> internal testing -> closed testing -> production
```

## Що вже готово

- Android TV-first runtime читає `Universal App Manifest`.
- Є default wide-coverage fixture `universal-showcase.manifest.json`.
- Є imported fixture `river-city-public-media.manifest.json`.
- Є TV emulator smoke screenshots.
- `./gradlew testDebugUnitTest assembleDebug` проходить.
- Deep links `universalmedia://open` і `universalmedia://play` працюють для QA.

## Що ще треба до Google Play

1. Release signing і Android App Bundle.
2. Production HTTPS manifest endpoint.
3. Verified Android App Links.
4. Play Console metadata і TV screenshots.
5. Privacy Policy і Data safety декларація.
6. Closed testing plan.
7. Pre-launch report і device compatibility review.
8. Rollback-ready manifest hosting.

## Файли

- `release-readiness-checklist.md` - головний checklist.
- `signing-and-aab.md` - release signing / AAB план.
- `manifest-hosting-plan.md` - стабільний URL для manifest.
- `app-links-plan.md` - verified HTTPS App Links і `assetlinks.json`.
- `play-console-metadata.md` - чернетка Store Listing.
- `data-safety-and-privacy.md` - Data safety / privacy policy notes.
- `testing-plan.md` - internal/closed testing і smoke matrix.
- `store-assets.md` - список потрібних зображень.
- `release-notes-draft.md` - чернетка release notes.
- `source-references.md` - офіційні джерела Google/Android.
- `templates/` - starter files для static manifest hosting і Android App Links.

## Рекомендований наступний крок

Спершу зробити signed release build і production manifest URL. Без цього Play Console можна наповнювати метаданими, але реальний реліз ще не буде стабільним.
