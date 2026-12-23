# OldestBrawl Android

Android client bootstrap for the Brawl Stars 1.1714 resource set.

## First launch

1. Install and open the Android app.
2. Choose the original IPA in Android's system file picker.
3. The importer reads `Payload/Brawl Stars.app/res/` directly from the ZIP stream and copies it to app-private `filesDir/game/`.
4. It stages the extraction before replacing the active resources. The IPA is not uploaded or retained.
5. Later launches do not ask for the IPA again. Use **Импортировать IPA заново** only to replace the resource set.

The importer rejects path traversal, limits archive entries and extracted sizes, and restores the previous resource directory if installation fails.

## Implementation status

- [x] First-run IPA picker
- [x] Streaming ZIP extraction of the complete `Payload/Brawl Stars.app/res/` tree
- [x] Private app storage, progress, retry and re-import
- [x] Safe path checks and bounded extraction
- [x] Existing Kotlin protocol module remains included
- [ ] SCW/SC3D mesh, skeleton and animation decoder
- [ ] PVR texture decoder / GPU upload path
- [ ] Audio, font and shader integration
- [ ] Scene renderer, menus, input and gameplay loop
- [ ] Rust server handshake, encryption and packet handlers

This is an importer-enabled Android client foundation, not yet a playable game. Original IPA resources are supplied locally and are not committed to this repository.

## Build

Open `android/` in Android Studio with JDK 17 and Android SDK 35, or run:

```sh
cd android
gradle :app:assembleDebug
```
