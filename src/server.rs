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
    messages::server::{login_ok, own_home_data, keep_alive_ok, maintenance_failed, OutgoingPacket},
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
        let maintenance = settings.maintenance;
        let maintenance_message = settings.maintenance_message.clone();
        tokio::spawn(async move {
            if let Err(error) = handle_client(stream, maintenance, maintenance_message).await {
                debug!(%peer, %error, "Client session ended");
            }
            info!(%peer, "Client disconnected");
        });
    }
}

async fn handle_client(mut stream: TcpStream, maintenance: bool, maintenance_message: String) -> Result<()> {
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
                if maintenance {
                    warn!(message = %maintenance_message, "Sending v1.1714 maintenance response");
                    send_outgoing(&mut stream, &mut outbound,
                        maintenance_failed(&maintenance_message)).await?;
                    return Ok(());
                }
                // The legacy v1.1714 handler does not decode login fields yet.
                // Preserve its response order and exact static payloads.
                warn!("Login received; using the legacy v1.1714 bootstrap response");
                send_outgoing(&mut stream, &mut outbound, login_ok()).await?;
                send_outgoing(&mut stream, &mut outbound, own_home_data()?).await?;
            }
            10108 => {
                send_outgoing(&mut stream, &mut outbound, keep_alive_ok()).await?;
            }
            14109 => {
                debug!("GoHomeFromOffline received; sending OwnHomeData");
                send_outgoing(&mut stream, &mut outbound, own_home_data()?).await?;
            }
            other => debug!(packet_id = other, "Unhandled client packet"),
        }

        drop(payload);
    }
}

async fn send_outgoing(
    stream: &mut TcpStream,
    cipher: &mut Rc4,
    packet: OutgoingPacket,
) -> Result<()> {
    let header = PacketHeader::encode(packet.id, packet.payload.len(), packet.version)?;
    let encrypted = cipher.apply(&packet.payload);
    stream.write_all(&header).await?;
    stream.write_all(&encrypted).await?;
    stream.flush().await?;
    Ok(())
}
