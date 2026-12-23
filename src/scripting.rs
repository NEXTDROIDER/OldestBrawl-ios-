use anyhow::{bail, Context, Result};
use boa_engine::{js_string, property::Attribute, Context as JsContext, Source};
use std::path::Path;

/// Executes JavaScript inside the embedded Boa engine. No Node.js process is used.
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

    let mut context = JsContext::default();
    context.register_global_property(
        js_string!("inputText"),
        js_string!(input),
        Attribute::all(),
    ).map_err(|e| anyhow::anyhow!("cannot initialize JavaScript input: {e}"))?;

    let value = context.eval(Source::from_bytes(&script))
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
