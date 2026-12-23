# OldestBrawl

Rust server targeting **Brawl Stars v1.1714 (iOS)**.

The repository's runtime and protocol implementation are Rust-only. Legacy Python source files have been removed from `main`.

## Requirements

- Rust stable toolchain
- Cargo

## Build, test and run

```sh
cargo check --all-targets
cargo test --all-targets
cargo run --release
```

The server reads `Settings.json` from the working directory and listens on TCP port `9339` by default.

## Current implementation

- Tokio TCP listener and per-client tasks
- 7-byte packet header (2-byte message ID, 3-byte payload length, 2-byte version)
- Stateful RC4 stream handling
- Binary reader/writer primitives, including standard and RR varints
- v1.1714 LoginOk, LoginFailed maintenance response, KeepAliveOk and OwnHomeData packet builders
- JSON player-profile storage

## Compatibility status

This is a Rust migration, not a claim of complete verified client compatibility. LoginMessage fields are not yet decoded because the current project does not contain a verified v1.1714 field map. The server's RC4 setup and packet flow also need validation against captured client traffic. See [rust/README.md](rust/README.md) for the porting checklist.

## Credits

- [GL.Servers.Logs](https://github.com/kitenokgene/GL.Servers)
- [PyRoyale](https://github.com/zzvertigo/pyroyale)
