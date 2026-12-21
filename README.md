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

## Locked product decisions
- Four-column media grid.
- Advanced photo editor.
- Private Vault is a separate, optional destination.
- AMOLED-black interface with purple accents.
- Local-first and offline-capable core; no mandatory account, cloud service, or paid API.

## Current implementation
- AMOLED-black gallery interface with date-grouped, rounded four-column thumbnails.
- Unified MediaStore repository for local images and videos, including album/folder metadata.
- Android 13+ image/video permission handling and Android 14+ selected-media access declaration.
- Video thumbnail decoding dependency.
- Calendar browsing screen with monthly media groupings.
- Private Vault entry screen with custom password setup and unlock using a salted PBKDF2-HMAC-SHA256 verifier.

## Important security status
The current Vault is still only a password-gated UI foundation. Private-media import, Android Keystore-backed encryption at rest, encrypted viewing, and secure export are not implemented yet. Do not store sensitive media in the Vault until those features are implemented and tested.

## Architecture and roadmap
See [docs/implementation-plan.md](docs/implementation-plan.md) for the locked decisions, architecture boundaries, implementation stages, permission rules, vault security requirements, and quality gates.

## Build
Open this repository in Android Studio, allow Gradle sync, then run the `app` configuration on an Android device or emulator. A GitHub Actions workflow builds a debug APK on pushes and pull requests to `main`.

## Privacy
Kiki's core functionality is designed to work without network access. Never treat a hidden folder, filename, or password-only screen as encryption.
