# Google Play Release Readiness Checklist

## 1. App Identity

- [ ] Підтвердити final applicationId: `app.universalmedia.androidtv`.
- [ ] Підтвердити final app name для Play Console.
- [ ] Замінити placeholder icon/banner на production assets.
- [ ] Підготувати app category: Video Players & Editors або Entertainment.
- [ ] Підготувати contact email, website, privacy policy URL.

## 2. Build Artifact

- [x] Додати release signing config без secrets у git.
- [x] Увімкнути release minify/shrink policy після smoke перевірки.
- [x] Зібрати Android App Bundle smoke artifact: `app-release.aab`.
- [x] Зібрати local upload-signed Android App Bundle із ignored local upload key.
- [x] Додати local AAB validation gate для 32/64-bit ABI і 16 KB ELF alignment.
- [ ] Перевірити versionCode/versionName.
- [ ] Перевірити generated APKs у Play Console після upload.

## 3. Runtime Endpoint

- [ ] Обрати production manifest host.
- [x] Додати template для HTTPS stable manifest URL.
- [x] Додати release URL через `-PMANIFEST_URL=...`.
- [x] Додати local hosting package generator.
- [x] Додати validation gate для generated hosting package: full manifest shape + checksum.
- [ ] Опублікувати HTTPS stable manifest URL на реальному домені.
- [x] Додати rollback strategy: stable pointer + versioned releases.
- [x] Додати cache headers: короткий `max-age` для stable і checksum sidecar.
- [x] Додати runtime last-known-good/bundled fallback behavior, якщо endpoint недоступний або manifest malformed.

## 4. Deep Links

- [x] Додати HTTPS App Links intent filter з `android:autoVerify="true"`.
- [x] Додати template `/.well-known/assetlinks.json`.
- [ ] Опублікувати `/.well-known/assetlinks.json`.
- [ ] Додати SHA-256 fingerprint із Play App Signing certificate.
- [ ] Перевірити App Links на device/emulator.
- [ ] Лишити custom scheme тільки як QA/developer fallback.

## 5. Google Play Policy

- [ ] Заповнити Data safety section.
- [ ] Опублікувати Privacy Policy.
- [ ] Перевірити permissions: зараз потрібен тільки `INTERNET`.
- [ ] Перевірити SDK/dependency disclosures.
- [ ] Перевірити content rating.
- [ ] Перевірити target audience.
- [ ] Перевірити Families policy, якщо аплет буде доступний дітям.

## 6. TV Quality

- [ ] Пройти TV-class emulator smoke.
- [x] Пройти фізичний Android TV / Google TV device smoke для launch/layout/direct playback.
- [x] Перевірити D-pad navigation без touch для manifest tabs/details/direct playback.
- [ ] Перевірити readable text at 10-foot distance.
- [ ] Перевірити no crash on network failure.
- [ ] Перевірити playback `mp4`, `hls`, `dash`.
- [x] Додати policy-backed graceful fallback для `youtube`, `external`, `webrtc`.

## 7. Play Console Tracks

- [ ] Створити app у Play Console.
- [ ] Завантажити first AAB в Internal testing.
- [ ] Увімкнути Pre-launch report.
- [ ] Додати testers / Google Group.
- [ ] Після internal pass перейти в Closed testing.
- [ ] Production rollout робити staged, не 100% одразу.

## 8. CI

- [x] Додати GitHub Actions workflow template.
- [x] Активувати workflow у `.github/workflows/android-ci.yml`.

## Release Gate

Public production release дозволений тільки коли:

- signed AAB зібраний і завантажений;
- production manifest URL стабільний;
- Data safety і Privacy Policy збігаються;
- App Links verified;
- closed testing не має blocker crash;
- rollback manifest route перевірений.
