# OldestBrawl

A server project targeting **Brawl Stars v1.1714 (iOS)**.

## Rust implementation

The Rust migration is being developed in the repository root.

Requirements:
- Rust stable toolchain
- Cargo

Build and test:

```sh
cargo check --all-targets
cargo test --all-targets
cargo run --release
```

The server reads `Settings.json` and listens on TCP port `9339` by default.

## Migration status

The current Rust code contains the Tokio TCP server foundation, the 7-byte message header, stateful RC4 stream handling, and binary reader/writer primitives.

**This is not yet a complete playable replacement.** The exact v1.1714 login flow and `OwnHomeData` response still need to be ported and verified against the iOS client. The legacy Python files are temporarily retained while protocol parity is implemented.

See [rust/README.md](rust/README.md) for the detailed checklist.

## Original project credits

- [GL.Servers.Logs](https://github.com/kitenokgene/GL.Servers)
- [PyRoyale](https://github.com/zzvertigo/pyroyale)

The original Python implementation is preserved in the `backup/python-v1.1714` branch.
