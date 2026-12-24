# Reversed Brawl Patcher

Standalone Android application module: `:patcher`.

Build:
```bash
gradle --no-daemon :patcher:assembleDebug
```

APK output:
`patcher/build/outputs/apk/debug/patcher-debug.apk`

The patcher scans an APK for text configuration files and native `.so` libraries, allows selecting files for IP/port replacement and libraries for removal, and writes a repacked APK. The output currently requires APK signing before installation. Binary DEX/ELF patching is not implemented.
