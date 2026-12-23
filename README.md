# OldestBrawl

Rust-first server targeting **Brawl Stars v1.1714 (iOS)**, with an optional JavaScript tools layer for niche offline data tasks.

## Architecture

- **Rust** owns TCP networking, packet framing, encryption, game messages, player state, configuration and the server runtime.
- **JSON** is the configuration and data format. Rust reads settings and player profiles with `serde_json`.
- **JavaScript (Node.js 20+), optional** handles offline helper tasks that are convenient to script, starting with CSV import. JavaScript is not used for live packet handling.

## Build and run

```sh
cargo check --all-targets
cargo test --all-targets
cargo run --release
```

## JavaScript CSV helper

Node.js 20+ is required only for CSV conversion.

```sh
cargo run -- csv-to-json players.csv
cargo run -- csv-to-json players.csv players.json
```

The CSV parser supports quoted fields, escaped quotes, commas/newlines inside quoted fields, CRLF and UTF-8 BOM. Imported values remain strings; Rust domain code should perform any game-specific type validation.

## Compatibility

The Rust server currently implements selected v1.1714 protocol messages. Full iOS client compatibility is not verified: LoginMessage field decoding and RC4/packet-boundary validation against captured client traffic remain unfinished.
