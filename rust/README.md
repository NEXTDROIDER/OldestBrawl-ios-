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

The server reads `Settings.json` from the working directory and defaults to TCP port 9339. Player profiles are stored locally under `data/players/`, one JSON file per account ID; this directory is excluded from Git. Set `Maintenance` to `true` in `Settings.json` and restart the server to return the v1.1714 `LoginFailed` packet (ID `20103`, error code `10` = maintenance) after a client sends its Login packet. This is intended to display the game's built-in maintenance screen; the client still needs to be tested against the server to confirm the complete UI behavior.

## Migration status

- [x] Tokio TCP listener and per-client tasks
- [x] 7-byte packet header parsing (2-byte ID, 3-byte payload length, 2-byte version)
- [x] Stateful RC4 stream implementation
- [x] Binary reader/writer primitives
- [x] Port legacy v1.1714 LoginOk response (login fields remain unparsed, as in original)
- [x] Port exact static OwnHomeData payload
- [x] Per-player JSON profiles (one file per account ID, atomic replacement)
- [x] Extended ByteStream primitives (bool, signed values, RR varint, bounded strings)
- [ ] LoginMessage field mapping (requires a verified v1.1714 packet capture; legacy Python decode() is empty)
- [ ] Persistent device/session state
- [x] Unit tests for LoginOk, OwnHomeData and KeepAlive response packet metadata\n- [ ] Protocol integration tests against captured client traffic

Do not treat this initial migration layer as a working replacement server yet. The Python implementation remains available on the backup branch and in the working tree until parity is verified.
