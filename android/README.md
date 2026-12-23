# OldestBrawl Android

Android client foundation for the Brawl Stars 1.1714 resource set.

## First launch
1. Open the app and choose the original IPA in Android's system picker.
2. The importer streams `Payload/Brawl Stars.app/res/` into app-private `filesDir/game/`.
3. Staging extraction is validated before replacing the active resource directory.
4. On later launches the app opens its resource catalog without asking for the IPA again. Re-import is available from Home.

## Included
- Kotlin / Jetpack Compose Android shell
- First-run IPA import, bounded streaming extraction and path validation
- Private persistent resource storage and recursive resource catalog
- PNG/JPEG/WebP preview and basic WAV/M4A playback
- SCW/SC/PVR header inspection, including PVR v3 metadata
- Existing Kotlin packet protocol module retained

## Still required for a playable native client
- Reverse-engineered SCW/SC3D mesh, skeleton and animation decoder
- PVR pixel payload decompression / GPU texture upload
- Asset/material/scene pipeline and OpenGL ES renderer
- Game UI, controls, simulation and state handling
- Verified 1.1714 login handshake, encryption parameters and packet handlers
- Integration tests against the matching Rust server

The original IPA resources are selected locally and are not committed to this repository. This is not yet a playable game; the proprietary asset formats and protocol handshake are not guessed or fabricated.

## Build
Open `android/` in Android Studio with JDK 17 and Android SDK 35, or run `gradle :app:assembleDebug :protocol:test`.
