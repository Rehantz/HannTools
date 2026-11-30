# HANNZY MAPPER (Android, version 0.1.0)

Native Android keymapper: Kotlin, Jetpack Compose, minSdk 29 (Android 10). No root needed.

**Status:** this source has not yet been compiled against the Android SDK or run on a device.

## Features
- Floating control button and panel over other apps
- On-screen key editor: Tap, Hold, Swipe, WASD joystick
- Multiple profiles
- Virtual mouse: on-screen trackpad with cursor, click and long click

## Build an APK without a PC (GitHub Actions)
1. Create a GitHub repository and upload the *contents* of this folder, including the hidden
   `.github` folder.
2. Open the Actions tab, then "Build APK" (it runs on push).
3. Download the `HannzyMapper-debug-apk` artifact, unzip it, install `app-debug.apk`.

## Build with Android Studio
Open this folder, let Gradle sync, then Build > Build APK(s).
Output: `app/build/outputs/apk/debug/app-debug.apk`.
Command line: `./gradlew testDebugUnitTest assembleDebug`

## First run
Enable the service in Settings > Accessibility. On Android 13+ a sideloaded app may be
blocked: open App info for HANNZY MAPPER, tap the three-dot menu, "Allow restricted
settings", then enable it. Menu names vary by phone brand.

## Limitations
- A physical mouse is not mapped (no mouse-look or mouse-button bindings).
- Touching the screen can cancel the touches the mapper is performing.
- Joystick/hold combinations rely on continued gestures, which may behave differently
  between devices. Test on yours.
- Some games ignore or forbid keymappers. Check the game's rules; accounts can be banned.
- The debug APK is for testing, not for store release.

## Device test checklist
- [ ] Service enables and the H button appears
- [ ] Tap, Hold, Swipe each land where placed (portrait and landscape)
- [ ] Joystick moves in eight directions
- [ ] Joystick + Hold together
- [ ] Virtual mouse click and long click
- [ ] Mapping OFF lets the keyboard type normally
