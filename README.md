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
- Separate Private Vault with a salted PBKDF2-HMAC-SHA256 UI password verifier and Android Keystore-backed AES-256-GCM encrypted app-private media storage. Import creates an encrypted copy; images can be previewed, items exported, or deleted.

## Important security status
The Vault now encrypts imported media at rest with an Android Keystore AES-GCM key and supports encrypted listing, image preview, export, and deletion. Its password verifier gates the UI but is not used to derive the encryption key. App data removal or uninstall permanently removes the key and vault contents. Background-lock behavior, recovery, export edge cases, and security-focused automated tests remain before release; do not treat it as a substitute for device-level security.

## Architecture and roadmap
See [docs/implementation-plan.md](docs/implementation-plan.md) for the locked decisions, architecture boundaries, implementation stages, permission rules, vault security requirements, and quality gates.

## Build
Open this repository in Android Studio, allow Gradle sync, then run the `app` configuration on an Android device or emulator. A GitHub Actions workflow builds a debug APK on pushes and pull requests to `main`.

## Privacy
Kiki's core functionality is designed to work without network access. Never treat a hidden folder, filename, or password-only screen as encryption.
