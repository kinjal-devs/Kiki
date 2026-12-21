# Kiki Gallery implementation plan

## Locked product decisions

- Native Android application in the existing `kinjal-devs/Kiki` repository.
- Four-column photo grid.
- Advanced photo editor.
- Private Vault is a separate, optional destination.
- AMOLED-black interface with restrained purple accents.
- Local-first and offline-capable core; no mandatory account, cloud service, paid API, or subscription.
- Preserve the existing Kotlin + Jetpack Compose application and its working functionality.

## Architecture

The app is being evolved from its initial Compose prototype toward feature-oriented layers:

- `core/media`: MediaStore access, media models, thumbnail loading and media change observation.
- `data`: local persistence and repository implementations.
- `domain`: app use cases and repository contracts.
- `feature/photos`: timeline and four-column grid.
- `feature/albums`: physical folders and app-managed virtual albums.
- `feature/viewer`: full-screen image viewing and metadata.
- `feature/videos`: playback using AndroidX Media3.
- `feature/search`: local metadata search and filters.
- `feature/editor`: non-destructive edit state and export.
- `feature/trash`: deletion and restoration.
- `feature/vault`: separately authenticated, encrypted private media.
- `feature/settings`: persisted preferences and permission explanations.

## Implementation stages

1. Repository and build audit; preserve the existing PR branch and CI.
2. Correct Android media permissions and establish a unified image/video MediaStore repository.
3. Build the four-column chronological timeline and album index.
4. Add full-screen image viewing, metadata, and video playback.
5. Add selection, favorites, album operations, sharing, and safe trash/restore.
6. Implement advanced non-destructive photo editing and export.
7. Implement the separate Private Vault with Android Keystore-backed encryption, encrypted file import/export, and protected viewing. The existing password-gated screen is not considered a secure vault.
8. Add local search, storage analysis, duplicate review, and optional on-device intelligence.
9. Add automated tests, device compatibility checks, and release APK validation.

## Media access rules

- Use MediaStore for shared device photos and videos.
- Handle Android 13 image/video permissions independently.
- Handle Android 14+ selected-media access without treating partial access as an empty library.
- Request only the access needed for each action.
- Use the system Photo Picker for one-off user-selected imports where broad library access is unnecessary.
- Keep ordinary media in its original device location unless the user explicitly moves or deletes it.

## Vault security rules

- Password verification alone is not encryption. The UI password verifier and the Android Keystore media-encryption key are separate mechanisms in the current implementation.
- Use a random data-encryption key protected by Android Keystore.
- Encrypt private media with an authenticated mode such as AES-GCM and unique nonces.
- Keep private files and thumbnails in app-private storage.
- Never expose vault items to MediaStore, ordinary search, sharing targets, or gallery collections.
- Import creates an encrypted copy; it never deletes the original. Export decrypts only to a user-selected destination.
- Clearing app data or uninstalling removes the app-private ciphertext and its Android Keystore key; there is no recovery path yet.
- Document recovery and uninstall/data-loss behavior clearly.

## Open-source references

These projects are used as implementation and UX references, not copied wholesale:

- [Fossify Gallery](https://github.com/FossifyOrg/Gallery) — mature offline Android gallery feature coverage and media-management UX. It is GPL-3.0; no source code is copied into Kiki.
- [Android Image Cropper](https://github.com/CanHub/Android-Image-Cropper) — Apache-2.0 reference for crop interaction and image-editing integration.
- [AndroidX Media3](https://github.com/androidx/media) — Apache-2.0 official playback stack for future in-app video playback.

## Quality gates

- Build and unit tests pass in GitHub Actions.
- Full and partial media permissions are tested on Android 13, 14, 15, and 16.
- Empty libraries and revoked permissions are handled gracefully.
- Large libraries load incrementally and do not decode full-size images in the grid.
- File operations require clear confirmation and handle failures without losing user data.
- The Vault is not release-ready until key lifecycle, background locking, export failure handling, encrypted-thumbnail behavior, and automated security tests are complete.
