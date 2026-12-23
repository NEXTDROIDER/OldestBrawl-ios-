mod config;
mod messages;
mod crypto;
mod protocol;
mod server;
mod player;
mod scripting;

use anyhow::Result;
use tracing::info;

#[tokio::main]
async fn main() -> Result<()> {
    tracing_subscriber::fmt()
        .with_env_filter(
            tracing_subscriber::EnvFilter::try_from_default_env()
                .unwrap_or_else(|_| tracing_subscriber::EnvFilter::new("info")),
        )
        .init();

    let args: Vec<String> = std::env::args().skip(1).collect();
    if let Some(command) = args.first().map(String::as_str) {
        match command {
            "csv-to-json" => {
                let input = args.get(1).ok_or_else(|| anyhow::anyhow!(
                    "usage: oldestbrawl csv-to-json <input.csv> [output.json]"
                ))?;
                scripting::csv_to_json(input, args.get(2).map(String::as_str))?;
                return Ok(());
            }
            "help" | "--help" | "-h" => {
                println!("OldestBrawl\n\nCommands:\n  oldestbrawl                 Start the game server\n  oldestbrawl csv-to-json <input.csv> [output.json]");
                return Ok(());
            }
            other => anyhow::bail!("unknown command: {other}. Use --help."),
        }
    }

    let settings = config::Settings::load("Settings.json").await?;
    info!(version = "1.1714", address = %settings.address, port = settings.port,
        "Starting OldestBrawl Rust server");
    server::run(settings).await
}
