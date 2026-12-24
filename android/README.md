# OldestBrawl Android

Android client foundation for Brawl Stars 1.1714. The existing Compose launcher is retained and now exposes two modes.

## Modes

- **Offline** — uses resources installed from an Android APK; no server connection is opened.
- **Online** — connects to the Rust TCP server. Editing the selected IP/hostname or port while the client is active closes the old socket and reconnects to the new endpoint.

## First launch / APK import

Choose the Android APK directly, or a ZIP wrapper containing the APK. The importer streams `assets/` and native `lib/**/*.so` files into app-private `filesDir/game/`. It validates relative paths and size limits, stages the import, and rolls back if installation fails. Android APK imports are marked separately from any older IPA resource tree.

Native libraries are staged under `filesDir/game/native/`; they are not loaded yet. Their ABI, dependencies, JNI exports and startup requirements must be verified before wiring the original native renderer.

## Implemented

- Existing Kotlin / Jetpack Compose launcher retained
- Offline / Online mode selection
- Android APK and ZIP-wrapped APK importer
- Local resource catalog and PVR v3 header inspection\n- Read-only SCW/SC binary fingerprinting (hex, printable strings, aligned little-endian words; no guessed field semantics)
- Separate `OfflineGameClient` and `OnlineGameClient` classes
- Online endpoint changes trigger socket replacement and reconnect
- 7-byte packet header and RC4 payload stream matching the current Rust server
- Login request packet 10101 and reception/status for 20104, 24101, 20103

## Not yet a playable native game

The offline mode currently verifies and browses locally imported resources; the original native game renderer is not connected yet. Native libraries are only staged, not loaded. SCW/SC3D mesh, skeleton and animation decoding, PVR pixel decompression, scene/material rendering, game controls, battles and full game state remain unimplemented.

The online mode currently provides the TCP transport and login packet path. The exact v1.1714 login flow and `OwnHomeData` response still need to be completed and verified against the client. A successful TCP connection is not proof of full game compatibility.

## Build

Open `android/` in Android Studio with JDK 17 and Android SDK 35, or run `gradle :app:assembleDebug :protocol:test`.
