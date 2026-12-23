# Runtime architecture

Rust is the authoritative game-server runtime. JavaScript is executed by the embedded Boa engine compiled into the Rust executables. No Node.js installation or external runtime is needed.

- Rust: TCP server, protocol, RC4, messages, player state and configuration.
- Embedded JavaScript: offline helpers and niche data transformations such as CSV parsing.
- JSON: settings and player data, handled in Rust with serde_json.

## Standalone JavaScript runner

Cargo builds a separate executable named `oldestbrawl-js` (Windows: `oldestbrawl-js.exe`).

```sh
cargo run --bin oldestbrawl-js -- scripts/example.js
cargo run --bin oldestbrawl-js -- scripts/csv.js input.csv output.json
cargo run -- csv-to-json input.csv output.json
```

The runner exposes input-file contents as `globalThis.inputText`. The final JavaScript expression is printed or written to the optional output file.

Node.js is not required.

## Build and test

```sh
cargo check --all-targets
cargo test --all-targets
cargo build --release --bins
```

GitHub Actions runs checks, tests and builds on both Windows and Linux.

Full v1.1714 client compatibility is not yet verified. LoginMessage decoding and transport/cipher validation against captured client traffic remain outstanding.
