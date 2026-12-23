# OldestBrawl

Rust-first server targeting **Brawl Stars v1.1714 (iOS)**, with an embedded JavaScript runtime and JSON data format.

## Architecture

- **Rust** owns TCP networking, packet framing, encryption, game messages, player state, configuration and server runtime.
- **Embedded JavaScript** runs through the Boa engine compiled into the Rust executable. No Node.js, npm or external JS runtime is required.
- **JSON** is used for configuration, player profiles and structured data.

## Build and run

Requires only the stable Rust toolchain.

```sh
cargo check --all-targets
cargo test --all-targets
cargo run --release
```

## JavaScript runner

Execute a JS file in the embedded Boa runtime:

```sh
cargo run -- js scripts/example.js
```

The runner exposes `globalThis.inputText`. When an input file is supplied, its UTF-8 contents are available there:

```sh
cargo run -- js scripts/csv.js players.csv
cargo run -- js scripts/csv.js players.csv players.json
```

CSV shortcut:

```sh
cargo run -- csv-to-json players.csv players.json
```

Node.js is not required. The embedded engine is built into the application by Cargo.

## CI

GitHub Actions checks, tests and builds on both `ubuntu-latest` and `windows-latest`, including manual `workflow_dispatch`.

## Compatibility

Full v1.1714 iOS client compatibility is not yet verified. LoginMessage field decoding and RC4/packet-boundary validation against captured client traffic remain unfinished.
