use anyhow::{bail, Result};

const MAX_STRING_SIZE: usize = 1024 * 1024;

pub struct Reader<'a> {
    data: &'a [u8],
    offset: usize,
}

impl<'a> Reader<'a> {
    pub fn new(data: &'a [u8]) -> Self { Self { data, offset: 0 } }
    pub fn position(&self) -> usize { self.offset }
    pub fn remaining(&self) -> usize { self.data.len().saturating_sub(self.offset) }
    pub fn is_empty(&self) -> bool { self.remaining() == 0 }

    pub fn read_exact(&mut self, count: usize) -> Result<&'a [u8]> {
        let end = self.offset.checked_add(count).ok_or_else(|| anyhow::anyhow!("offset overflow"))?;
        if end > self.data.len() { bail!("unexpected end of packet at byte {}", self.offset); }
        let value = &self.data[self.offset..end];
        self.offset = end;
        Ok(value)
    }

    pub fn u8(&mut self) -> Result<u8> { Ok(self.read_exact(1)?[0]) }
    pub fn bool(&mut self) -> Result<bool> {
        match self.u8()? {
            0 => Ok(false),
            1 => Ok(true),
            value => bail!("invalid boolean value {value}"),
        }
    }
    pub fn u16(&mut self) -> Result<u16> { Ok(u16::from_be_bytes(self.read_exact(2)?.try_into()?)) }
    pub fn u32(&mut self) -> Result<u32> { Ok(u32::from_be_bytes(self.read_exact(4)?.try_into()?)) }
    pub fn i32(&mut self) -> Result<i32> { Ok(self.u32()? as i32) }
    pub fn u64(&mut self) -> Result<u64> { Ok(u64::from_be_bytes(self.read_exact(8)?.try_into()?)) }

    pub fn varint(&mut self) -> Result<u32> { self.varint_with_first_byte(false) }

    pub fn rr_varint(&mut self) -> Result<u32> { self.varint_with_first_byte(true) }

    fn varint_with_first_byte(&mut self, rotate_first: bool) -> Result<u32> {
        let mut value = 0u32;
        for shift in (0..35).step_by(7) {
            let mut byte = self.u8()?;
            if rotate_first && shift == 0 {
                let msb = byte & 0x80;
                let seventh = byte & 0x40;
                byte = (byte << 1) & 0x7e;
                byte |= msb | (seventh >> 6);
            }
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

    pub fn rr_zigzag(&mut self) -> Result<i32> {
        let value = self.rr_varint()?;
        Ok(((value >> 1) as i32) ^ (-((value & 1) as i32)))
    }

    pub fn string(&mut self) -> Result<Option<String>> {
        let length = self.u32()?;
        if length == u32::MAX { return Ok(None); }
        let length = length as usize;
        if length > MAX_STRING_SIZE { bail!("string length {length} exceeds limit"); }
        let bytes = self.read_exact(length)?;
        Ok(Some(std::str::from_utf8(bytes)?.to_owned()))
    }

    pub fn bytes(&mut self, count: usize) -> Result<&'a [u8]> { self.read_exact(count) }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn reads_big_endian_values_and_string() {
        let mut data = vec![0x12, 0x34, 0x00, 0x00, 0x00, 0x02, b'o', b'k'];
        let mut reader = Reader::new(&data);
        assert_eq!(reader.u16().unwrap(), 0x1234);
        assert_eq!(reader.string().unwrap().as_deref(), Some("ok"));
        assert!(reader.is_empty());
        data.clear();
    }

    #[test]
    fn nullable_string_uses_u32_max() {
        let encoded_length = u32::MAX.to_be_bytes();
        let mut reader = Reader::new(&encoded_length);
        assert_eq!(reader.string().unwrap(), None);
    }

    #[test]
    fn truncated_data_is_rejected() {
        let mut reader = Reader::new(&[0, 1]);
        assert!(reader.u32().is_err());
    }

    #[test]
    fn zigzag_decodes_negative_values() {
        let mut reader = Reader::new(&[0x01]);
        assert_eq!(reader.zigzag().unwrap(), -1);
    }
}
