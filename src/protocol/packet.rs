use anyhow::{bail, Result};

pub const HEADER_SIZE: usize = 7;
pub const MAX_PACKET_SIZE: usize = 1024 * 1024;

#[derive(Debug, Clone, Copy)]
pub struct PacketHeader {
    pub id: u16,
    pub length: usize,
    pub version: u16,
}

impl PacketHeader {
    pub fn decode(raw: [u8; HEADER_SIZE]) -> Result<Self> {
        let id = u16::from_be_bytes([raw[0], raw[1]]);
        let length = ((raw[2] as usize) << 16) | ((raw[3] as usize) << 8) | raw[4] as usize;
        let version = u16::from_be_bytes([raw[5], raw[6]]);
        if length > MAX_PACKET_SIZE {
            bail!("packet {id} exceeds maximum size: {length}");
        }
        Ok(Self { id, length, version })
    }

    pub fn encode(id: u16, payload_len: usize, version: u16) -> Result<[u8; HEADER_SIZE]> {
        if payload_len > 0x00ff_ffff { bail!("payload is too large for 3-byte length"); }
        let len = payload_len as u32;
        Ok([
            (id >> 8) as u8, id as u8,
            (len >> 16) as u8, (len >> 8) as u8, len as u8,
            (version >> 8) as u8, version as u8,
        ])
    }
}

#[derive(Debug)]
pub struct Packet {
    pub header: PacketHeader,
    pub payload: Vec<u8>,
}
