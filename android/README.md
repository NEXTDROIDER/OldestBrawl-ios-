# OldestBrawl Android
Standalone Android Studio project; the Rust server at repository root is untouched.

## Included
- Kotlin + Jetpack Compose app shell
- Supplied Kotlin protocol foundation as a separate `:protocol` module
- Android Storage Access Framework folder picker
- Resource catalog: SCW, SC, PVR, CSV, PNG/JPEG/WebP, WAV/M4A, fonts and shaders
- Image preview and SCW/SC3D signature/header inspection
- Placeholder server page; no automatic network connection or login

## Build
Open this `android/` folder in Android Studio with JDK 17 and Android SDK 35, then run the app. CLI: `cd android && gradle :app:assembleDebug`.

The IPA contents are not copied into this repository. Select a resource folder on the device. This bootstrap inventories files but does not yet decode SCW mesh/skeleton/animation chunks or PVR texture payloads into a 3D scene. The exact v1.1714 protocol/cipher setup also remains unverified; the UI does not connect automatically.
