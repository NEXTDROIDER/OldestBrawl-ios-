use anyhow::{bail, Context, Result};
use serde_json::Value;
use std::{path::Path, process::{Command, Stdio}};

/// Runs an offline JavaScript adapter. Networking and game logic remain Rust.
pub fn csv_to_json(input: &str, output: Option<&str>) -> Result<()> {
    if !Path::new(input).is_file() {
        bail!("CSV file does not exist: {input}");
    }
    let result = Command::new("node")
        .arg("scripts/csv.js")
        .arg(input)
        .stdin(Stdio::null())
        .stdout(Stdio::piped())
        .stderr(Stdio::piped())
        .output()
        .context("Node.js not found. Install Node.js 20+ to use JavaScript CSV tools.")?;
    if !result.status.success() {
        bail!("CSV import failed: {}", String::from_utf8_lossy(&result.stderr).trim());
    }
    let parsed: Value = serde_json::from_slice(&result.stdout)
        .context("JavaScript CSV tool returned invalid JSON")?;
    let json = serde_json::to_vec_pretty(&parsed)?;
    match output {
        Some(path) => std::fs::write(path, json)
            .with_context(|| format!("cannot write JSON output: {path}"))?,
        None => println!("{}", String::from_utf8(json)?),
    }
    Ok(())
}
