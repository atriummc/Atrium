use super::{
    chunk::{Chunk, ChunkPos},
    terrain::{TerrainError, TerrainGenerator},
};

/// Synchronous chunk-generation facade. Scheduling and cross-chunk features remain the server's responsibility.
pub struct WorldGenerator {
    terrain: TerrainGenerator,
}
impl WorldGenerator {
    pub fn new(terrain: TerrainGenerator) -> Self {
        Self { terrain }
    }
    pub fn generate_chunk(&self, position: ChunkPos) -> Result<Chunk, TerrainError> {
        self.terrain.generate_chunk(position)
    }
    pub fn terrain(&self) -> &TerrainGenerator {
        &self.terrain
    }
}
