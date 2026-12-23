# OldestBrawl Rust migration

Target client: **Brawl Stars v1.1714 (iOS)**.

The Rust implementation is being introduced alongside the original Python implementation so that the protocol can be ported and tested before legacy files are removed.

## Build

Requires stable Rust (1.75+).

```sh
cargo check
cargo test
cargo run --release
```

The server reads `Settings.json` from the working directory and defaults to TCP port 9339.

## Migration status

- [x] Tokio TCP listener and per-client tasks
- [x] 7-byte packet header parsing (2-byte ID, 3-byte payload length, 2-byte version)
- [x] Stateful RC4 stream implementation
- [x] Binary reader/writer primitives
- [ ] Exact v1.1714 Login decode and response
- [ ] Port OwnHomeData payload and data model
- [ ] Persistent player/device state
- [ ] Protocol integration tests against captured client traffic

Do not treat this initial migration layer as a working replacement server yet. The Python implementation remains available on the backup branch and in the working tree until parity is verified.
