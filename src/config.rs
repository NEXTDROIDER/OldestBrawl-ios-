use anyhow::{Context, Result};
use serde::Deserialize;
use tokio::fs;

#[derive(Debug, Clone, Deserialize)]
pub struct Settings {
    #[serde(rename = "Address", default = "default_address")]
    pub address: String,
    #[serde(rename = "Port", default = "default_port")]
    pub port: u16,
}

fn default_address() -> String { "0.0.0.0".to_owned() }
fn default_port() -> u16 { 9339 }

impl Settings {
    pub async fn load(path: &str) -> Result<Self> {
        let raw = fs::read_to_string(path)
            .await
            .with_context(|| format!("cannot read settings file: {path}"))?;
        Ok(serde_json::from_str(&raw).context("invalid Settings.json")?)
    }
}
