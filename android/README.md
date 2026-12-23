# OldestBrawl Android

Android client foundation for the Brawl Stars 1.1714 resource set.

## First launch
Choose the original IPA once. The importer streams `Payload/Brawl Stars.app/res/` into app-private `filesDir/game/`. It validates paths and extracted size before replacing the active resource tree. Later launches do not ask for the IPA again.

## Implemented
- Kotlin / Jetpack Compose Android app
- First-run IPA importer with bounded streaming extraction and rollback
- Recursive resource catalog, image preview, audio playback
- SCW/SC/PVR header inspection (PVR v3 metadata)
- TCP connection UI
- 7-byte packet header and RC4 payload stream matching the current Rust server
- Login request packet 10101 and reception/status for 20104, 24101, 20103
- Existing Rust server retained

## Not yet a playable native game
The server currently returns static LoginOk and OwnHomeData. The Android client does not yet decode OwnHomeData into a home screen. SCW/SC3D mesh, skeleton and animation decoding, PVR pixel decompression, scene/material renderer, menus, controls, battles and full game state remain unimplemented. Do not treat TCP LoginOk as proof of complete game compatibility.

## Build
Open `android/` in Android Studio with JDK 17 and Android SDK 35, or run `gradle :app:assembleDebug :protocol:test`.
