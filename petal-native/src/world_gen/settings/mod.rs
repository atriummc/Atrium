use crate::world_gen::chunk::ChunkPos;

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub struct DimensionSettings {
    pub min_y: i32,
    pub height: u32,
    pub sea_level: i32,
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum SettingsError {
    ZeroHeight,
    HeightOverflow,
}

impl DimensionSettings {
    pub fn new(min_y: i32, height: u32, sea_level: i32) -> Result<Self, SettingsError> {
        if height == 0 {
            return Err(SettingsError::ZeroHeight);
        }
        min_y
            .checked_add(i32::try_from(height).map_err(|_| SettingsError::HeightOverflow)?)
            .ok_or(SettingsError::HeightOverflow)?;
        Ok(Self {
            min_y,
            height,
            sea_level,
        })
    }

    pub fn max_y_exclusive(self) -> i32 {
        self.min_y
            .saturating_add(self.height.min(i32::MAX as u32) as i32)
    }
    pub fn contains_y(self, y: i32) -> bool {
        y >= self.min_y && y < self.max_y_exclusive()
    }
    pub fn chunk_origin(self, pos: ChunkPos) -> (i32, i32) {
        (pos.x.saturating_mul(16), pos.z.saturating_mul(16))
    }
}

impl Default for DimensionSettings {
    fn default() -> Self {
        Self {
            min_y: -64,
            height: 384,
            sea_level: 63,
        }
    }
}
