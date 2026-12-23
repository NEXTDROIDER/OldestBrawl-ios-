/// Stateful RC4 stream. The protocol uses separate inbound and outbound streams.
#[derive(Clone)]
pub struct Rc4 {
    state: [u8; 256],
    i: u8,
    j: u8,
}

impl Rc4 {
    pub fn new(key: &[u8]) -> Self {
        assert!(!key.is_empty(), "RC4 key must not be empty");
        let mut state = [0u8; 256];
        for (i, value) in state.iter_mut().enumerate() { *value = i as u8; }

        let mut j = 0usize;
        for i in 0..256 {
            j = (j + state[i] as usize + key[i % key.len()] as usize) & 0xff;
            state.swap(i, j);
        }
        Self { state, i: 0, j: 0 }
    }

    pub fn apply(&mut self, input: &[u8]) -> Vec<u8> {
        input.iter().map(|byte| {
            self.i = self.i.wrapping_add(1);
            self.j = self.j.wrapping_add(self.state[self.i as usize]);
            self.state.swap(self.i as usize, self.j as usize);
            let index = self.state[self.i as usize]
                .wrapping_add(self.state[self.j as usize]);
            byte ^ self.state[index as usize]
        }).collect()
    }
}

#[cfg(test)]
mod tests {
    use super::Rc4;

    #[test]
    fn known_vector() {
        let mut cipher = Rc4::new(b"Key");
        let encrypted = cipher.apply(b"Plaintext");
        assert_eq!(encrypted, [0xbb, 0xf3, 0x16, 0xe8, 0xd9, 0x40, 0xaf, 0x0a, 0xd3]);
    }
}
