# Google Play Release Readiness Checklist

## 1. App Identity

- [ ] Підтвердити final applicationId: `app.universalmedia.androidtv`.
- [ ] Підтвердити final app name для Play Console.
- [ ] Замінити placeholder icon/banner на production assets.
- [ ] Підготувати app category: Video Players & Editors або Entertainment.
- [ ] Підготувати contact email, website, privacy policy URL.

## 2. Build Artifact

- [ ] Додати release signing config без secrets у git.
- [ ] Увімкнути release minify/shrink policy після smoke перевірки.
- [ ] Зібрати signed Android App Bundle: `app-release.aab`.
- [ ] Перевірити versionCode/versionName.
- [ ] Перевірити generated APKs у Play Console після upload.

## 3. Runtime Endpoint

- [ ] Обрати production manifest host.
- [ ] Опублікувати HTTPS stable manifest URL.
- [ ] Додати release URL через `-PMANIFEST_URL=...`.
- [ ] Додати rollback strategy: stable pointer + versioned releases.
- [ ] Додати cache headers: короткий `max-age`, `ETag` або checksum.
- [ ] Перевірити fallback behavior, якщо endpoint недоступний.

## 4. Deep Links

- [ ] Додати HTTPS App Links intent filter з `android:autoVerify="true"`.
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
- [ ] Пройти фізичний Android TV / Google TV device smoke.
- [ ] Перевірити D-pad navigation без touch.
- [ ] Перевірити readable text at 10-foot distance.
- [ ] Перевірити no crash on network failure.
- [ ] Перевірити playback `mp4`, `hls`, `dash`.
- [ ] Перевірити graceful fallback для `youtube`, `external`, `webrtc`.

## 7. Play Console Tracks

- [ ] Створити app у Play Console.
- [ ] Завантажити first AAB в Internal testing.
- [ ] Увімкнути Pre-launch report.
- [ ] Додати testers / Google Group.
- [ ] Після internal pass перейти в Closed testing.
- [ ] Production rollout робити staged, не 100% одразу.

## Release Gate

Public production release дозволений тільки коли:

- signed AAB зібраний і завантажений;
- production manifest URL стабільний;
- Data safety і Privacy Policy збігаються;
- App Links verified;
- closed testing не має blocker crash;
- rollback manifest route перевірений.
