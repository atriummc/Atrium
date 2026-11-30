use crate::world_gen::settings::DimensionSettings;

pub const CHUNK_SIZE: usize = 16;

#[derive(Clone, Copy, Debug, Default, PartialEq, Eq, Hash)]
pub struct ChunkPos {
    pub x: i32,
    pub z: i32,
}

#[derive(Clone, Copy, Debug, Default, PartialEq, Eq)]
#[repr(u16)]
pub enum BlockState {
    #[default]
    Air = 0,
    Stone = 1,
    Water = 2,
    Lava = 3,
    Bedrock = 4,
    Dirt = 5,
    GrassBlock = 6,
    Sand = 7,
    Gravel = 8,
    Deepslate = 9,
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
#[repr(u32)]
pub enum HeightmapType {
    WorldSurface = 0,
    OceanFloor = 1,
    MotionBlocking = 2,
    MotionBlockingNoLeaves = 3,
}

#[derive(Clone, Debug)]
pub struct Chunk {
    pub pos: ChunkPos,
    pub min_y: i32,
    pub height: u32,
    blocks: Vec<BlockState>,
    biomes: Vec<u32>,
    heightmaps: [[i32; CHUNK_SIZE * CHUNK_SIZE]; 4],
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum ChunkError {
    InvalidHeight,
    OutOfBounds,
    AllocationOverflow,
}

impl Chunk {
    pub fn new(pos: ChunkPos, settings: DimensionSettings) -> Result<Self, ChunkError> {
        if settings.height == 0 || settings.height % 4 != 0 || settings.min_y.rem_euclid(4) != 0 {
            return Err(ChunkError::InvalidHeight);
        }
        let height_i32 = i32::try_from(settings.height).map_err(|_| ChunkError::InvalidHeight)?;
        settings
            .min_y
            .checked_add(height_i32)
            .ok_or(ChunkError::InvalidHeight)?;
        let height =
            usize::try_from(settings.height).map_err(|_| ChunkError::AllocationOverflow)?;
        let volume = CHUNK_SIZE
            .checked_mul(CHUNK_SIZE)
            .and_then(|v| v.checked_mul(height))
            .ok_or(ChunkError::AllocationOverflow)?;
        let quart_height = height / 4;
        let biome_volume = 4usize
            .checked_mul(quart_height)
            .and_then(|v| v.checked_mul(4))
            .ok_or(ChunkError::AllocationOverflow)?;
        let mut blocks = Vec::new();
        blocks
            .try_reserve_exact(volume)
            .map_err(|_| ChunkError::AllocationOverflow)?;
        blocks.resize(volume, BlockState::Air);
        let mut biomes = Vec::new();
        biomes
            .try_reserve_exact(biome_volume)
            .map_err(|_| ChunkError::AllocationOverflow)?;
        biomes.resize(biome_volume, 0);
        Ok(Self {
            pos,
            min_y: settings.min_y,
            height: settings.height,
            blocks,
            biomes,
            heightmaps: [[settings.min_y; CHUNK_SIZE * CHUNK_SIZE]; 4],
        })
    }

    #[inline]
    fn index(&self, x: usize, y: i32, z: usize) -> Option<usize> {
        if x >= 16 || z >= 16 || y < self.min_y || y >= self.min_y + self.height as i32 {
            return None;
        }
        Some(((z * 16 + x) * self.height as usize) + (y - self.min_y) as usize)
    }
    pub fn block(&self, x: usize, y: i32, z: usize) -> Option<BlockState> {
        self.index(x, y, z).map(|i| self.blocks[i])
    }
    pub fn set_block(
        &mut self,
        x: usize,
        y: i32,
        z: usize,
        state: BlockState,
    ) -> Result<(), ChunkError> {
        let i = self.index(x, y, z).ok_or(ChunkError::OutOfBounds)?;
        self.blocks[i] = state;
        let column = z * 16 + x;
        for kind in [
            HeightmapType::WorldSurface,
            HeightmapType::OceanFloor,
            HeightmapType::MotionBlocking,
            HeightmapType::MotionBlockingNoLeaves,
        ] {
            let index = kind as usize;
            if Self::blocks_heightmap(state, kind) {
                self.heightmaps[index][column] = self.heightmaps[index][column].max(y + 1);
            } else if self.heightmaps[index][column] == y + 1 {
                self.recalculate_heightmap(x, z, kind);
            }
        }
        Ok(())
    }
    fn blocks_heightmap(state: BlockState, kind: HeightmapType) -> bool {
        match kind {
            HeightmapType::WorldSurface
            | HeightmapType::MotionBlocking
            | HeightmapType::MotionBlockingNoLeaves => state != BlockState::Air,
            HeightmapType::OceanFloor => !matches!(
                state,
                BlockState::Air | BlockState::Water | BlockState::Lava
            ),
        }
    }
    fn recalculate_heightmap(&mut self, x: usize, z: usize, kind: HeightmapType) {
        let mut top = self.min_y;
        for y in (self.min_y..self.min_y + self.height as i32).rev() {
            if self
                .block(x, y, z)
                .is_some_and(|state| Self::blocks_heightmap(state, kind))
            {
                top = y + 1;
                break;
            }
        }
        self.heightmaps[kind as usize][z * 16 + x] = top;
    }
    pub fn height_at(&self, x: usize, z: usize) -> Option<i32> {
        self.height_at_type(x, z, HeightmapType::WorldSurface)
    }
    pub fn height_at_type(&self, x: usize, z: usize, kind: HeightmapType) -> Option<i32> {
        if x < 16 && z < 16 {
            Some(self.heightmaps[kind as usize][z * 16 + x])
        } else {
            None
        }
    }
    pub fn heightmap(&self) -> &[i32; CHUNK_SIZE * CHUNK_SIZE] {
        &self.heightmaps[HeightmapType::WorldSurface as usize]
    }
    pub fn heightmap_of(&self, kind: HeightmapType) -> &[i32; CHUNK_SIZE * CHUNK_SIZE] {
        &self.heightmaps[kind as usize]
    }
    fn biome_index(&self, x: usize, y: i32, z: usize) -> Option<usize> {
        if x >= 16 || z >= 16 || y < self.min_y || y >= self.min_y + self.height as i32 {
            return None;
        }
        let quart_x = x / 4;
        let quart_y = ((y - self.min_y) / 4) as usize;
        let quart_z = z / 4;
        Some((quart_y * 4 + quart_z) * 4 + quart_x)
    }
    pub fn set_biome(&mut self, x: usize, y: i32, z: usize, biome: u32) -> Result<(), ChunkError> {
        let index = self.biome_index(x, y, z).ok_or(ChunkError::OutOfBounds)?;
        self.biomes[index] = biome;
        Ok(())
    }
    pub fn biome(&self, x: usize, y: i32, z: usize) -> Option<u32> {
        self.biome_index(x, y, z).map(|index| self.biomes[index])
    }
    pub fn blocks(&self) -> &[BlockState] {
        &self.blocks
    }
    /// Biome IDs in quart-resolution Z-Y-X order (4x4xheight/4 entries).
    pub fn biomes(&self) -> &[u32] {
        &self.biomes
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn chunk_indexing_and_heightmap() {
        let settings = DimensionSettings::default();
        let mut c = Chunk::new(ChunkPos { x: 0, z: 0 }, settings).unwrap();
        c.set_block(2, 10, 3, BlockState::Stone).unwrap();
        c.set_biome(2, 10, 3, 17).unwrap();
        assert_eq!(c.biome(2, 10, 3), Some(17));
        assert_eq!(c.block(2, 10, 3), Some(BlockState::Stone));
        assert_eq!(c.height_at(2, 3), Some(11));
        c.set_block(2, 12, 3, BlockState::Water).unwrap();
        assert_eq!(c.height_at(2, 3), Some(13));
        assert_eq!(c.height_at_type(2, 3, HeightmapType::OceanFloor), Some(11));
        c.set_block(2, 12, 3, BlockState::Air).unwrap();
        assert_eq!(c.height_at(2, 3), Some(11));
        c.set_block(2, 10, 3, BlockState::Air).unwrap();
        assert_eq!(c.height_at(2, 3), Some(settings.min_y));
    }
}
