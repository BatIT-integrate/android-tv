# Physical Google TV Device Setup

Цей runbook фіксує робочий шлях для перевірки Android TV аплета на фізичному Google TV / Android TV пристрої. Поточний тестовий пристрій:

```text
PEAQ Google TV 4K Stick
ADB serial: 2525013067
```

## Коли Пристрій Видно Як `unauthorized`

Якщо команда показує:

```bash
/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe devices -l
```

```text
2525013067 unauthorized
```

це означає, що Windows ADB бачить stick, але Google TV ще не довіряє цьому комп'ютеру.

На Google TV потрібно:

1. Відкрити `Settings`.
2. Перейти в `System` -> `About`.
3. Натиснути `Android TV OS build` 7 разів, щоб увімкнути `Developer options`.
4. Перейти в `System` -> `Developer options`.
5. Увімкнути `USB debugging`.
6. Коли з'явиться prompt `Allow USB debugging?`, підтвердити RSA fingerprint і бажано вибрати `Always allow from this computer`.

Після цього очікуваний стан:

```text
2525013067 device
```

2026-08-09: після підтвердження RSA prompt пристрій перейшов у стан `device` і визначився як `model:PGS4000`.

## Коли Пристрій Видно Як `offline`

Якщо після успішної авторизації пристрій показується так:

```text
2525013067 offline
```

спочатку перезапусти Windows ADB server:

```bash
/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe kill-server
/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe start-server
/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe devices -l
```

Якщо стан лишається `offline`, перевір USB cable. Потрібен data cable, не лише charging cable.

2026-08-09: PEAQ переходив у `offline` через невдалий USB cable. Після заміни кабелю Windows ADB знову показав `2525013067 device`, APK встановився з `Success`, app launch повернув `Status: ok`.

## Важливе Правило Для Windows + WSL

Фізичний Google TV stick підключений до Windows host, тому для Android-команд використовуй Windows SDK ADB:

```bash
/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe
```

Не змішуй його з WSL `adb`, інакше можна отримати конфлікт ADB server на `tcp:5037` або різні списки devices.

## Install And Launch

З папки `android-tv-applet`:

```bash
./gradlew testDebugUnitTest assembleDebug

/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe -s 2525013067 install -r app/build/outputs/apk/debug/app-debug.apk

/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe -s 2525013067 shell am start -W app.universalmedia.androidtv/.MainActivity
```

Deep link smoke:

```bash
/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe -s 2525013067 shell am start -W -a android.intent.action.VIEW -d 'universalmedia://open?contentId=showcase-feature' app.universalmedia.androidtv

/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe -s 2525013067 shell am start -W -a android.intent.action.VIEW -d 'universalmedia://play?contentId=showcase-episode' app.universalmedia.androidtv
```

## Helper Scripts

Windows helper scripts live in `tools/`.

By default, `tv-*.cmd` targets the current physical PEAQ device:

```cmd
tools\tv-restart-app.cmd
tools\tv-ok.cmd
tools\tv-back.cmd
```

To use the same controls with the emulator, set `SERIAL` before running a helper:

```cmd
set SERIAL=emulator-5554
tools\tv-restart-app.cmd
```

## Expected Smoke Result

- app installs with `Success`;
- launcher opens `Universal Showcase`;
- physical remote `Up`, `Down`, `Left`, `Right`, `OK` and `Back` move focus and activate focused controls;
- hero starts with visible focus state;
- `OK` opens details panel;
- `Play` gets visible focus;
- second `OK` opens Media3 player for direct playback content;
- short `logcat` has no `FATAL EXCEPTION`, `AndroidRuntime` crash or ANR.

## LAN Manifest Notes

On a physical Google TV device, emulator-only hostnames do not work:

- do not use `10.0.2.2`;
- use a LAN-reachable dev server address, for example `http://192.168.2.234:3020/...`.

Example build against a LAN manifest endpoint:

```bash
./gradlew assembleDebug -PMANIFEST_URL="http://192.168.2.234:3020/api/app-manifest/current?project=demo-youtube-channel"
```

Production-style App Links still require HTTPS and matching `assetlinks.json`.
