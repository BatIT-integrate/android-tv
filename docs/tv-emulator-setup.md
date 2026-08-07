# TV-Class Emulator Setup

## Installed AVD

```text
UniversalMedia_TV_1080p_API36
```

Profile:

- device: `tv_1080p`;
- package: `system-images;android-36;android-tv;x86_64`;
- screen: `1920x1080`;
- density: `320`;
- tag: `android-tv`.

## Install / Recreate

From Windows:

```cmd
D:\Project\Specification_Universal_Media_Portal\android-tv-applet\tools\install-tv-avd.cmd
```

From WSL:

```bash
cmd.exe /c 'D:\Project\Specification_Universal_Media_Portal\android-tv-applet\tools\install-tv-avd.cmd'
```

## Launch

```bash
/mnt/c/Users/Main/AppData/Local/Android/Sdk/emulator/emulator.exe -avd UniversalMedia_TV_1080p_API36
```

## Verify Applet

```bash
./gradlew testDebugUnitTest assembleDebug

/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk

/mnt/c/Users/Main/AppData/Local/Android/Sdk/platform-tools/adb.exe -s emulator-5554 shell am start -W -a android.intent.action.VIEW -d 'universalmedia://open?contentId=demo-hls' app.universalmedia.androidtv
```

Expected:

- ADB device model includes `sdk_google_atv64_x86_64`;
- `wm size` returns `1920x1080`;
- `open` deep link shows TV layout with side nav;
- short `logcat` has no `FATAL EXCEPTION` / `AndroidRuntime` crash.

## Notes

- Use Windows `adb.exe` when the emulator is launched by Windows Android Studio / Windows SDK.
- Do not run WSL `adb` and Windows `adb.exe` servers at the same time unless you intentionally manage `tcp:5037`.
