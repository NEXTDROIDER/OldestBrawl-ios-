#[path = "../scripting.rs"]
mod scripting;

use anyhow::Result;

fn main() -> Result<()> {
    let args: Vec<String> = std::env::args().skip(1).collect();
    if args.is_empty() || args[0] == "--help" || args[0] == "-h" {
        println!("OldestBrawl embedded JavaScript runner\n\nUsage:\n  oldestbrawl-js <script.js> [input-file] [output-file]\n\nThe input file is exposed to JavaScript as globalThis.inputText.\nNo Node.js installation is required.");
        return Ok(());
    }

    let result = scripting::run_script(
        &args[0],
        args.get(1).map(String::as_str),
        args.get(2).map(String::as_str),
    )?;

    if args.get(2).is_none() {
        println!("{result}");
    }
    Ok(())
}
