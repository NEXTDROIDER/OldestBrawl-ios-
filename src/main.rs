mod config;
mod messages;
mod crypto;
mod protocol;
mod server;
mod player;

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

    let settings = config::Settings::load("Settings.json").await?;
    info!(
        version = "1.1714",
        address = %settings.address,
        port = settings.port,
        "Starting OldestBrawl Rust server"
    );

    server::run(settings).await
}
