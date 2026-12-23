use anyhow::{bail, Context, Result};
use boa_engine::{Context as JsContext, Source};
use std::path::Path;

fn eval_js(script: &str, input: &str, label: &str) -> Result<String> {
    let injected_input = serde_json::to_string(input)?;
    let source = format!("globalThis.inputText = {injected_input};\n{script}");
    let mut context = JsContext::default();
    let value = context.eval(Source::from_bytes(&source))
        .map_err(|e| anyhow::anyhow!("JavaScript error in {label}: {e}"))?;
    let result = value.to_string(&mut context)
        .map_err(|e| anyhow::anyhow!("JavaScript result conversion failed: {e}"))?;
    Ok(result.to_std_string_escaped())
}

/// A small protocol-data helper implemented in JavaScript and embedded at compile time.
pub fn decode_hex(input: &str) -> Result<Vec<u8>> {
    let script = include_str!("../scripts/hex.js");
    let result = eval_js(script, input, "hex.js")?;
    serde_json::from_str(&result).context("hex.js returned invalid byte array")
}

/// Execute a standalone JavaScript file in the embedded Boa engine.
pub fn run_script(script_path: &str, input_path: Option<&str>, output_path: Option<&str>) -> Result<String> {
    let script = std::fs::read_to_string(script_path)
        .with_context(|| format!("cannot read JavaScript file: {script_path}"))?;
    let input = match input_path {
        Some(path) => {
            if !Path::new(path).is_file() { bail!("input file does not exist: {path}"); }
            std::fs::read_to_string(path)
                .with_context(|| format!("cannot read input file: {path}"))?
        }
        None => String::new(),
    };
    let result = eval_js(&script, &input, script_path)?;
    if let Some(path) = output_path {
        std::fs::write(path, &result)
            .with_context(|| format!("cannot write script output: {path}"))?;
    }
    Ok(result)
}

pub fn csv_to_json(input: &str, output: Option<&str>) -> Result<()> {
    let result = run_script("scripts/csv.js", Some(input), output)?;
    if output.is_none() { println!("{result}"); }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn embedded_engine_executes_javascript() {
        assert_eq!(eval_js("1 + 2", "", "test").unwrap(), "3");
    }

    #[test]
    fn javascript_hex_helper_decodes_bytes() {
        assert_eq!(decode_hex("00aF10").unwrap(), vec![0x00, 0xaf, 0x10]);
        assert!(decode_hex("abc").is_err());
    }
}
