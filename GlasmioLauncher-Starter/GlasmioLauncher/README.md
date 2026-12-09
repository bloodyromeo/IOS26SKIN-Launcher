# Glasmio Launcher

A native Android launcher starter built with Kotlin, Jetpack Compose and the Glasmio Liquid Glass UI framework.

## Current starter features
- HOME/DEFAULT launcher intent filter
- Installed-app discovery and app launching
- Searchable application grid
- In-app Control Center opened by swiping down or tapping the top chevron
- Wi-Fi and Bluetooth settings shortcuts
- Airplane-mode settings shortcut
- Flashlight toggle where supported
- Brightness slider (requires the user to grant Modify System Settings)
- Media-volume slider
- Dark Liquid Glass-inspired base styling and Glasmio theme integration

## Requirements
- Android Studio with support for Android Gradle Plugin 9.4.1
- JDK 21
- Android SDK Platform 37, extension/minor API 1
- Android 12 (API 31) or newer device/emulator
- Internet access for Maven dependencies

The Glasmio project currently documents Android 12+ support, JDK 21 and SDK 37.1. On Android 12/12L, its material renderer uses standard blur; AGSL refraction effects require Android 13+.

## Open
1. Extract this ZIP.
2. Open the `GlasmioLauncher` folder in Android Studio.
3. Allow Gradle sync and install missing SDK components if prompted.
4. Run the `app` configuration on a device.
5. Set **Glasmio Launcher** as the default Home app when Android asks.

## Important Android restrictions
A normal third-party launcher cannot silently toggle every protected system setting. Wi-Fi, Bluetooth, airplane mode and some other tiles open the relevant Android system panel/settings. Brightness writes require the user to grant Modify System Settings. The Control Center in this starter is an in-app overlay; it does not replace Samsung's system notification shade.

## Performance notes
- No background service is started by default.
- App icons are loaded only for the launcher grid.
- No broad `QUERY_ALL_PACKAGES` permission is requested.
- Expensive glass/HDR effects should be selectively enabled after profiling on the S21 FE.
- This is an initial source scaffold, not a release-ready launcher. Test build, permissions and gesture behavior on-device before daily use.

## Glasmio
UI framework: https://github.com/NEORUAA/Glasmio  
Version used: `0.1.6`  
License: Glasmio is Apache-2.0; review its third-party notices before redistribution.
