# Kiki

A premium, completely offline Android photo and video gallery.

## Product principles
- Local-first: media stays on the device.
- No accounts, ads, subscriptions, cloud sync, or AI features.
- Photos, albums, favorites, private media, search, editing, video playback, trash, slideshows, and wallpaper setting.
- Respect Android scoped storage and request only the permissions needed for each action.

## Technology
- Kotlin and Jetpack Compose / Material 3
- MediaStore for local photo discovery
- Coil for image thumbnails
- Android Keystore-backed encryption is planned for private-media files

## Current implementation
- AMOLED-black gallery interface with date-grouped, rounded photo thumbnails.
- Calendar browsing screen with monthly photo groupings.
- Private Vault entry screen with custom text-password setup and unlock.
- Password verifier uses a salted PBKDF2-HMAC-SHA256 hash stored in app-private preferences.
- The current vault screen is a password-gated UI foundation. Private-media import, encryption at rest, and secure media viewing are not implemented yet; do not store sensitive media in the vault until those features land.

## Build
Open this repository in Android Studio, allow Gradle sync, then run the `app` configuration on an Android device or emulator. A GitHub Actions workflow builds a debug APK on pushes and pull requests to `main`.

## Privacy
Kiki's core functionality is designed to work without network access. Never treat a hidden folder, filename, or password-only screen as encryption.
