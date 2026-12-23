# OldestBrawl

Rust-first server targeting **Brawl Stars v1.1714 (iOS)**, with an embedded JavaScript runtime and JSON data format.

## Architecture

- **Rust** owns TCP networking, packet framing, encryption, game messages, player state, configuration and server runtime.
- **Embedded JavaScript** runs through the Boa engine compiled into the Rust executables. No Node.js, npm or external JS runtime is required.
- **JSON** is used for configuration, player profiles and structured data.

## Build and run

Requires only the stable Rust toolchain.

```sh
cargo check --all-targets
cargo test --all-targets
cargo build --release
cargo run --release
```

## Standalone JavaScript runner

Cargo builds a separate executable named `oldestbrawl-js` (on Windows: `oldestbrawl-js.exe`).

```sh
cargo run --bin oldestbrawl-js -- scripts/example.js
cargo run --bin oldestbrawl-js -- scripts/csv.js players.csv
cargo run --bin oldestbrawl-js -- scripts/csv.js players.csv players.json
```

The runner exposes the input file as `globalThis.inputText`. The final JavaScript expression is printed to stdout or written to the optional output file.

CSV shortcut in the server executable:

```sh
cargo run -- csv-to-json players.csv players.json
```

Node.js is not required. The JavaScript engine is built into the application by Cargo.

## CI

GitHub Actions checks, tests and builds on both `ubuntu-latest` and `windows-latest`, including manual `workflow_dispatch`.

## Compatibility

Full v1.1714 iOS client compatibility is not yet verified. LoginMessage field decoding and RC4/packet-boundary validation against captured client traffic remain unfinished.
