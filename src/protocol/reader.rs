use anyhow::{bail, Result};

pub struct Reader<'a> {
    data: &'a [u8],
    offset: usize,
}

impl<'a> Reader<'a> {
    pub fn new(data: &'a [u8]) -> Self { Self { data, offset: 0 } }
    pub fn remaining(&self) -> usize { self.data.len().saturating_sub(self.offset) }

    pub fn read_exact(&mut self, count: usize) -> Result<&'a [u8]> {
        let end = self.offset.checked_add(count).ok_or_else(|| anyhow::anyhow!("offset overflow"))?;
        if end > self.data.len() { bail!("unexpected end of packet"); }
        let value = &self.data[self.offset..end];
        self.offset = end;
        Ok(value)
    }

    pub fn u8(&mut self) -> Result<u8> { Ok(self.read_exact(1)?[0]) }
    pub fn u16(&mut self) -> Result<u16> { Ok(u16::from_be_bytes(self.read_exact(2)?.try_into()?)) }
    pub fn u32(&mut self) -> Result<u32> { Ok(u32::from_be_bytes(self.read_exact(4)?.try_into()?)) }
    pub fn u64(&mut self) -> Result<u64> { Ok(u64::from_be_bytes(self.read_exact(8)?.try_into()?)) }

    pub fn varint(&mut self) -> Result<u32> {
        let mut value = 0u32;
        for shift in (0..35).step_by(7) {
            let byte = self.u8()?;
            if shift == 28 && byte > 0x0f { bail!("varint overflow"); }
            value |= ((byte & 0x7f) as u32) << shift;
            if byte & 0x80 == 0 { return Ok(value); }
        }
        bail!("unterminated varint")
    }

    pub fn zigzag(&mut self) -> Result<i32> {
        let value = self.varint()?;
        Ok(((value >> 1) as i32) ^ (-((value & 1) as i32)))
    }

    pub fn string(&mut self) -> Result<Option<String>> {
        let length = self.u32()?;
        if length == u32::MAX { return Ok(None); }
        let bytes = self.read_exact(length as usize)?;
        Ok(Some(std::str::from_utf8(bytes)?.to_owned()))
    }
}
