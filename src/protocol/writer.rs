#[derive(Default, Debug, Clone)]
pub struct Writer { data: Vec<u8> }

impl Writer {
    pub fn new() -> Self { Self::default() }
    pub fn into_inner(self) -> Vec<u8> { self.data }
    pub fn u8(&mut self, value: u8) { self.data.push(value); }
    pub fn u16(&mut self, value: u16) { self.data.extend_from_slice(&value.to_be_bytes()); }
    pub fn u32(&mut self, value: u32) { self.data.extend_from_slice(&value.to_be_bytes()); }
    pub fn u64(&mut self, value: u64) { self.data.extend_from_slice(&value.to_be_bytes()); }
    pub fn raw(&mut self, value: &[u8]) { self.data.extend_from_slice(value); }

    pub fn varint(&mut self, mut value: u32) {
        loop {
            let mut byte = (value & 0x7f) as u8;
            value >>= 7;
            if value != 0 { byte |= 0x80; }
            self.u8(byte);
            if value == 0 { break; }
        }
    }

    pub fn zigzag(&mut self, value: i32) {
        self.varint(((value << 1) ^ (value >> 31)) as u32);
    }

    pub fn string(&mut self, value: Option<&str>) {
        match value {
            Some(value) => { self.u32(value.len() as u32); self.raw(value.as_bytes()); }
            None => self.u32(u32::MAX),
        }
    }
}
