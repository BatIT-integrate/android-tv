# Google Play Publication Pack

Ця директорія містить робочий пакет для підготовки Android TV аплета до Google Play.

Стан на 2026-08-18: аплет готовий для internal smoke / closed testing handoff з production-v1 YouTube external routing, але ще не готовий для public production release без реального Play Console/domain setup.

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
- HTTPS App Links parser та manifest intent filter готові для production host.
- Release AAB smoke, local signing helpers, hosting package generator і validation gates готові.
- Runtime має manifest validation, URL/capability policy і last-known-good fallback для remote manifest.
- YouTube production v1 route відкриває YouTube через platform handler, а не через direct Media3 playback.

## Що ще треба до Google Play

1. Обрати final app identity, app name і production store assets.
2. Опублікувати production HTTPS manifest endpoint.
3. Опублікувати verified Android App Links `assetlinks.json` з Play App Signing SHA-256.
4. Завантажити signed AAB у Play Console і перевірити generated APK/device compatibility.
5. Опублікувати Privacy Policy і заповнити Data safety декларацію під фактичну production telemetry/auth модель.
6. Пройти internal/closed testing, Pre-launch report і TV quality review.
7. Для paid/gated catalog підключити production OAuth/Billing перед store claims.

## Файли

- `release-readiness-checklist.md` - головний checklist.
- `signing-and-aab.md` - release signing / AAB план.
- `manifest-hosting-plan.md` - стабільний URL для manifest.
- `app-links-plan.md` - verified HTTPS App Links і `assetlinks.json`.
- `youtube-google-tv-strategy.md` - production-v1 YouTube routing policy.
- `play-console-metadata.md` - чернетка Store Listing.
- `data-safety-and-privacy.md` - Data safety / privacy policy notes.
- `testing-plan.md` - internal/closed testing і smoke matrix.
- `store-assets.md` - список потрібних зображень.
- `release-notes-draft.md` - чернетка release notes.
- `source-references.md` - офіційні джерела Google/Android.
- `templates/` - starter files для static manifest hosting і Android App Links.

## Рекомендований наступний крок

Спершу опублікувати production manifest host і завантажити first signed AAB у Play Console. Це дасть Play App Signing SHA-256 для `assetlinks.json` і відкриє реальну App Links/device compatibility перевірку.
