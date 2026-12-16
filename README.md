# Kiki

A premium, completely offline Android photo and video gallery.

## Product principles
- Local-first: media stays on the device.
- No accounts, ads, subscriptions, cloud sync, or AI features.
- Photos, albums, favorites, private media, search, editing, video playback, trash, slideshows, and wallpaper setting.
- Respect Android scoped storage and request only the permissions needed for each action.

## Technology
- Kotlin
- Jetpack Compose and Material 3
- MediaStore and Storage Access Framework
- Room and DataStore
- AndroidX Media3 for video playback
- Android Keystore for private-media key protection

## Project status
The repository is being initialized. The first milestone is the Android app shell, navigation, theme, and permission-safe local media discovery.

## Build
Open this repository in Android Studio, allow Gradle sync, then run the `app` configuration on an Android device or emulator.

## Privacy
Kiki's core functionality is designed to work without network access. Private media must be encrypted in app-private storage; never treat a hidden folder or filename as security.