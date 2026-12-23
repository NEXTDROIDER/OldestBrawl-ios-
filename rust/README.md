# Runtime architecture

Rust is the authoritative game-server runtime. JavaScript is executed by the embedded Boa engine, compiled into the same Rust application. No Node.js installation or external runtime is needed.

- Rust: TCP server, protocol, RC4, messages, player state and configuration.
- Embedded JavaScript: offline helpers and niche data transformations, e.g. CSV parsing.
- JSON: settings and player data, handled in Rust with serde_json.

## JavaScript runner

```sh
cargo run -- js scripts/example.js
cargo run -- js scripts/csv.js input.csv output.json
cargo run -- csv-to-json input.csv output.json
```

The runner exposes the input file as `globalThis.inputText`. Script result is printed to stdout or written to the optional output file.

## Build and test

```sh
cargo check --all-targets
cargo test --all-targets
cargo build --release
```

GitHub Actions runs these commands on Linux and Windows.

Full v1.1714 client compatibility is not yet verified. LoginMessage decoding and transport/cipher validation against captured client traffic remain outstanding.
