use std::{path::{Path, PathBuf}, sync::atomic::{AtomicU32, Ordering}};

use anyhow::{Context, Result, bail};
use tokio::{fs, io::AsyncWriteExt, sync::Mutex};
use uuid::Uuid;

use super::PlayerProfile;

static ID_COUNTER: AtomicU32 = AtomicU32::new(1);

pub struct PlayerStore {
    root: PathBuf,
    write_lock: Mutex<()>,
}

impl PlayerStore {
    pub fn new(root: impl Into<PathBuf>) -> Self {
        Self { root: root.into(), write_lock: Mutex::new(()) }
    }

    pub async fn create_guest(&self) -> Result<PlayerProfile> {
        let _guard = self.write_lock.lock().await;
        fs::create_dir_all(&self.root).await
            .with_context(|| format!("cannot create player directory {}", self.root.display()))?;

        loop {
            let random = Uuid::new_v4();
            let bytes = random.as_bytes();
            let mut low_id = u32::from_be_bytes([bytes[0], bytes[1], bytes[2], bytes[3]]);
            low_id ^= ID_COUNTER.fetch_add(1, Ordering::Relaxed);
            if low_id == 0 { continue; }

            let profile = PlayerProfile {
                low_id,
                pass_token: Uuid::new_v4().simple().to_string(),
                ..PlayerProfile::default()
            };
            if !self.path_for(profile.high_id, profile.low_id).exists() {
                self.save_unlocked(&profile).await?;
                return Ok(profile);
            }
        }
    }

    pub async fn load(&self, high_id: u32, low_id: u32) -> Result<Option<PlayerProfile>> {
        let path = self.path_for(high_id, low_id);
        let raw = match fs::read_to_string(&path).await {
            Ok(value) => value,
            Err(error) if error.kind() == std::io::ErrorKind::NotFound => return Ok(None),
            Err(error) => return Err(error).with_context(|| format!("cannot read {}", path.display())),
        };
        let profile: PlayerProfile = serde_json::from_str(&raw)
            .with_context(|| format!("invalid player JSON: {}", path.display()))?;
        if profile.high_id != high_id || profile.low_id != low_id {
            bail!("player file identity does not match its filename");
        }
        Ok(Some(profile))
    }

    pub async fn save(&self, profile: &PlayerProfile) -> Result<()> {
        let _guard = self.write_lock.lock().await;
        self.save_unlocked(profile).await
    }

    async fn save_unlocked(&self, profile: &PlayerProfile) -> Result<()> {
        fs::create_dir_all(&self.root).await
            .with_context(|| format!("cannot create player directory {}", self.root.display()))?;
        let destination = self.path_for(profile.high_id, profile.low_id);
        let temporary = self.root.join(format!(".{}.{}.tmp", profile.account_key(), Uuid::new_v4()));
        let serialized = serde_json::to_vec_pretty(profile)?;
        let mut file = fs::File::create(&temporary).await?;
        file.write_all(&serialized).await?;
        file.sync_all().await?;
        drop(file);
        if let Err(error) = fs::rename(&temporary, &destination).await {
            let _ = fs::remove_file(&temporary).await;
            return Err(error).with_context(|| format!("cannot replace {}", destination.display()));
        }
        Ok(())
    }

    fn path_for(&self, high_id: u32, low_id: u32) -> PathBuf {
        self.root.join(format!("{}_{}.json", high_id, low_id))
    }

    pub fn root(&self) -> &Path { &self.root }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[tokio::test]
    async fn each_guest_gets_a_separate_json_file_and_round_trips() {
        let root = std::env::temp_dir().join(format!("oldestbrawl-players-{}", Uuid::new_v4()));
        let store = PlayerStore::new(&root);

        let first = store.create_guest().await.unwrap();
        let second = store.create_guest().await.unwrap();
        assert_ne!(first.account_key(), second.account_key());
        assert!(root.join(format!("{}.json", first.account_key())).exists());
        assert!(root.join(format!("{}.json", second.account_key())).exists());

        let loaded = store.load(first.high_id, first.low_id).await.unwrap().unwrap();
        assert_eq!(loaded.pass_token, first.pass_token);
        assert_eq!(loaded.low_id, first.low_id);

        fs::remove_dir_all(root).await.unwrap();
    }

    #[tokio::test]
    async fn missing_player_returns_none() {
        let root = std::env::temp_dir().join(format!("oldestbrawl-empty-{}", Uuid::new_v4()));
        let store = PlayerStore::new(&root);
        assert!(store.load(1, 2).await.unwrap().is_none());
    }
}
