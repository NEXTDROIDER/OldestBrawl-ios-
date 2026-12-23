use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(default)]
pub struct PlayerProfile {
    pub high_id: u32,
    pub low_id: u32,
    pub pass_token: String,
    pub name: String,
    pub trophies: u32,
    pub coins: u32,
    pub chips: u32,
    pub selected_character: u32,
    pub unlocked_characters: Vec<u32>,
}

impl Default for PlayerProfile {
    fn default() -> Self {
        Self {
            high_id: 0,
            low_id: 0,
            pass_token: String::new(),
            name: "Player".to_owned(),
            trophies: 0,
            coins: 0,
            chips: 0,
            selected_character: 0,
            unlocked_characters: vec![0],
        }
    }
}

impl PlayerProfile {
    pub fn account_key(&self) -> String {
        format!("{}_{}", self.high_id, self.low_id)
    }
}
