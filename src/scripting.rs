use anyhow::{bail, Context, Result};
use boa_engine::{Context as JsContext, Source};
use std::path::Path;

/// Execute JavaScript inside the Boa engine embedded in this Rust application.
pub fn run_script(script_path: &str, input_path: Option<&str>, output_path: Option<&str>) -> Result<String> {
    let script = std::fs::read_to_string(script_path)
        .with_context(|| format!("cannot read JavaScript file: {script_path}"))?;

    let input = match input_path {
        Some(path) => {
            if !Path::new(path).is_file() {
                bail!("input file does not exist: {path}");
            }
            std::fs::read_to_string(path)
                .with_context(|| format!("cannot read input file: {path}"))?
        }
        None => String::new(),
    };

    // JSON string encoding safely escapes quotes, backslashes and line breaks.
    let injected_input = serde_json::to_string(&input)?;
    let source = format!("globalThis.inputText = {injected_input};\n{script}");

    let mut context = JsContext::default();
    let value = context.eval(Source::from_bytes(&source))
        .map_err(|e| anyhow::anyhow!("JavaScript error in {script_path}: {e}"))?;
    let result = value.to_string(&mut context)
        .map_err(|e| anyhow::anyhow!("JavaScript result conversion failed: {e}"))?
        .to_std_string_escaped();

    if let Some(path) = output_path {
        std::fs::write(path, &result)
            .with_context(|| format!("cannot write script output: {path}"))?;
    }
    Ok(result)
}

pub fn csv_to_json(input: &str, output: Option<&str>) -> Result<()> {
    let result = run_script("scripts/csv.js", Some(input), output)?;
    if output.is_none() {
        println!("{result}");
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn embedded_engine_executes_javascript() {
        let result = run_inline_for_test("1 + 2").unwrap();
        assert_eq!(result, "3");
    }

    fn run_inline_for_test(code: &str) -> Result<String> {
        let mut context = JsContext::default();
        let value = context.eval(Source::from_bytes(code))
            .map_err(|e| anyhow::anyhow!("JavaScript eval failed: {e}"))?;
        let result = value.to_string(&mut context)
            .map_err(|e| anyhow::anyhow!("JavaScript result conversion failed: {e}"))?;
        Ok(result.to_std_string_escaped())
    }
}
