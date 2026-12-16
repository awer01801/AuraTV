# AURA TV — Android TV launcher (development build)

AURA TV is a free, ad-free Android TV launcher project targeting the Tanix TX5 / Android TV 14.

## Included in this project snapshot

- Kotlin + Jetpack Compose launcher shell, landscape/full-screen TV layout.
- Russian-language glass-style home screen.
- Live clock/date refresh.
- Discovery of apps that expose `LEANBACK_LAUNCHER`, using their native Android icons.
- All-apps grid and persistent favorites.
- Control-center shortcuts to Android settings pages (Wi-Fi, Bluetooth, sound, display, app management and system settings). Android restricts direct toggling of several system controls for ordinary apps, so these shortcuts open system settings.
- Persistent settings for glass panels, animation preference, night-mode preference and clock visibility.
- Wallpaper scene selector with 30 named scene entries; the current build has one bundled tropical-mountain background, not 30 separate offline images.
- HOME intent filter so Android can offer AURA TV as a home app.
- No advertising, subscription, Premium button, TV channels or VPN toggle.
- GitHub Actions workflow to compile a debug APK and publish it as a workflow artifact.

## Not yet a complete 1.0 release

The following are not implemented in this snapshot: 30 distinct offline wallpaper scenes, matched dawn/day/sunset/night frames for every scene, weather integration/effects, ambient screensaver, app hiding/reordering/manual icon replacement, editable profiles, and on-device validation on a Tanix TX5. The wallpaper selector currently stores a scene choice, but does not yet load a unique image for every listed scene. This is intentionally documented rather than presented as finished functionality.

## Build with GitHub Actions

1. Create a GitHub repository and upload the **contents of the `AuraTV` folder** to its root (the `.github` folder must be included).
2. Open the repository's **Actions** tab.
3. Select **Build AURA TV APK** and press **Run workflow** (or push to `main`).
4. Open the completed run and download the `AURA-TV-debug-apk` artifact.
5. Extract `app-debug.apk` and install it on the TV box. Android may require enabling installation from the file manager used to open the APK.

## Local build

Requires JDK 17, Android SDK platform 35, and Gradle 8.9:

```bash
gradle :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Device notes

The app declares both `LEANBACK_LAUNCHER` and `HOME` intent filters. Selecting it as the default launcher is done in Android's system settings/chooser. Actual compatibility, focus navigation, rendering performance and system shortcuts must be tested on the target firmware before calling this a stable release.
