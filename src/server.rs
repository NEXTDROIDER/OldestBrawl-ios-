use anyhow::{Context, Result};
use tokio::{
    io::{AsyncReadExt, AsyncWriteExt},
    net::{TcpListener, TcpStream},
};
use tracing::{debug, info, warn};

use crate::{
    config::Settings,
    crypto::rc4::Rc4,
    protocol::{PacketHeader, HEADER_SIZE, MAX_PACKET_SIZE},
};

const RC4_KEY: &[u8] = b"fhsd6f86f67rt8fw78fw789we78r9789wer6renonce";

pub async fn run(settings: Settings) -> Result<()> {
    let address = format!("{}:{}", settings.address, settings.port);
    let listener = TcpListener::bind(&address).await
        .with_context(|| format!("failed to bind {address}"))?;
    info!(%address, "Listening for Brawl Stars v1.1714 clients");

    loop {
        let (stream, peer) = listener.accept().await?;
        info!(%peer, "Client connected");
        tokio::spawn(async move {
            if let Err(error) = handle_client(stream).await {
                debug!(%peer, %error, "Client session ended");
            }
            info!(%peer, "Client disconnected");
        });
    }
}

async fn handle_client(mut stream: TcpStream) -> Result<()> {
    let mut inbound = Rc4::new(RC4_KEY);
    let mut outbound = Rc4::new(RC4_KEY);

    // Match the legacy server's initial RC4 keystream discard.
    let _ = inbound.apply(RC4_KEY);
    let _ = outbound.apply(RC4_KEY);

    loop {
        let mut raw_header = [0u8; HEADER_SIZE];
        match stream.read_exact(&mut raw_header).await {
            Ok(_) => {}
            Err(error) if error.kind() == std::io::ErrorKind::UnexpectedEof => return Ok(()),
            Err(error) => return Err(error.into()),
        }

        let header = PacketHeader::decode(raw_header)?;
        if header.length > MAX_PACKET_SIZE { anyhow::bail!("packet too large"); }

        let mut encrypted = vec![0u8; header.length];
        stream.read_exact(&mut encrypted).await.context("truncated packet payload")?;
        let payload = inbound.apply(&encrypted);

        debug!(packet_id = header.id, version = header.version, bytes = header.length, "Received packet");

        match header.id {
            10101 => {
                // Login parsing and the v1.1714 LoginOk/OwnHomeData payloads are
                // implemented in the next migration stage. Do not send guessed data.
                warn!("Login packet received; v1.1714 login response is not yet ported");
            }
            10108 => {
                let response = Vec::<u8>::new();
                send_packet(&mut stream, &mut outbound, 20108, 0, &response).await?;
            }
            14109 => {
                debug!("GoHomeFromOffline received");
            }
            other => debug!(packet_id = other, "Unhandled client packet"),
        }

        drop(payload);
    }
}

async fn send_packet(
    stream: &mut TcpStream,
    cipher: &mut Rc4,
    id: u16,
    version: u16,
    payload: &[u8],
) -> Result<()> {
    let header = PacketHeader::encode(id, payload.len(), version)?;
    let encrypted = cipher.apply(payload);
    stream.write_all(&header).await?;
    stream.write_all(&encrypted).await?;
    stream.flush().await?;
    Ok(())
}
