# Rust server status

Target client: **Brawl Stars v1.1714 (iOS)**.

This repository now contains a Rust-only runtime. The former Python implementation has been removed from the `main` branch; all builds and tests use Cargo.

## Build

Requires the stable Rust toolchain.

```sh
cargo check --all-targets
cargo test --all-targets
cargo run --release
```

The server reads `Settings.json` from the working directory and defaults to TCP port 9339. Player profiles are stored under `data/players/`, one JSON file per account ID; this runtime data is not committed.

## Port status

- [x] Tokio TCP listener and per-client tasks
- [x] 7-byte packet header parsing (2-byte ID, 3-byte payload length, 2-byte version)
- [x] Stateful RC4 stream implementation
- [x] Binary reader/writer primitives, including bounded strings and RR varints
- [x] v1.1714 LoginOk response builder
- [x] Static OwnHomeData payload builder
- [x] KeepAlive response
- [x] Maintenance LoginFailed response builder
- [x] JSON player-profile storage with atomic replacement
- [ ] Verified LoginMessage field mapping
- [ ] Persistent device/session state
- [ ] Protocol integration tests against captured client traffic
- [ ] Validate cipher initialization and packet boundaries against the iOS client

**Important:** successful compilation and unit tests do not establish full compatibility with the v1.1714 client. The LoginMessage fields and exact transport/cipher behavior still require verification.
