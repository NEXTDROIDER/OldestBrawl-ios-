# Runtime architecture

Rust is the authoritative game-server runtime. JavaScript is an optional offline helper layer for niche data operations such as CSV import; it is not used for networking or packet processing.

- Rust: TCP server, protocol, RC4, messages, player state and configuration.
- JSON: settings and player data, handled in Rust with serde_json.
- JavaScript: optional Node.js scripts. Current command: `cargo run -- csv-to-json input.csv [output.json]`.

Node.js is not required to start the server.

```sh
cargo check --all-targets
cargo test --all-targets
cargo run --release
```

Full v1.1714 client compatibility is not yet verified. LoginMessage decoding and transport/cipher validation against captured client traffic remain outstanding.
