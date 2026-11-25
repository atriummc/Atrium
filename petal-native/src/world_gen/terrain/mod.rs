use crate::world_gen::{
    aquifer::{AquiferDecision, NoiseAquifer},
    biome::{ClimatePoint, MultiNoiseBiomeSource},
    carver::Carver,
    chunk::{BlockState, Chunk, ChunkError, ChunkPos},
    density::DensitySampler,
    material::{MaterialRules, OreVeinRule},
    router::NoiseRouter,
    settings::DimensionSettings,
};

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum TerrainError {
    Chunk(ChunkError),
    MissingBiome,
}
impl From<ChunkError> for TerrainError {
    fn from(v: ChunkError) -> Self {
        Self::Chunk(v)
    }
}

#[derive(Clone, Copy, Debug)]
pub enum CarverPath {
    Sphere {
        center: (i32, i32, i32),
    },
    Tunnel {
        start: (f32, f32, f32),
        yaw: f32,
        pitch: f32,
        length: u32,
    },
}

#[derive(Clone, Copy, Debug)]
pub struct CarverRequest {
    pub carver: Carver,
    pub path: CarverPath,
    pub seed: u64,
}

#[derive(Clone)]
pub struct OreVeinRequest {
    pub rule: OreVeinRule,
    pub mask: std::sync::Arc<dyn DensitySampler>,
    pub density: std::sync::Arc<dyn DensitySampler>,
    pub richness: std::sync::Arc<dyn DensitySampler>,
    pub filler_gap: std::sync::Arc<dyn DensitySampler>,
    pub random: crate::world_gen::random::PositionalRandomFactory,
}

pub struct TerrainGenerator {
    pub settings: DimensionSettings,
    pub router: NoiseRouter,
    pub biomes: MultiNoiseBiomeSource,
    pub aquifer: Option<NoiseAquifer>,
    pub default_block: BlockState,
    pub default_fluid: BlockState,
    pub ore_veins: Vec<OreVeinRequest>,
    pub material_rules: MaterialRules,
    pub carvers: Vec<CarverRequest>,
}
impl TerrainGenerator {
    pub fn generate_chunk(&self, pos: ChunkPos) -> Result<Chunk, TerrainError> {
        let mut chunk = Chunk::new(pos, self.settings)?;
        let (origin_x, origin_z) = self.settings.chunk_origin(pos);

        // Biomes are stored at Minecraft's 4x4x4 quart resolution.
        for quart_z in 0..4 {
            for quart_x in 0..4 {
                let wx = origin_x.saturating_add((quart_x * 4 + 2) as i32);
                let wz = origin_z.saturating_add((quart_z * 4 + 2) as i32);
                for quart_y in 0..(self.settings.height / 4) {
                    let sample_y = self.settings.min_y.saturating_add((quart_y * 4 + 2) as i32);
                    let climate_sample = self.router.sample_climate(wx, sample_y, wz);
                    let climate = ClimatePoint {
                        temperature: climate_sample.temperature,
                        humidity: climate_sample.vegetation,
                        continentalness: climate_sample.continents,
                        erosion: climate_sample.erosion,
                        depth: climate_sample.depth,
                        weirdness: climate_sample.ridges,
                    };
                    let biome = self
                        .biomes
                        .biome_at(climate)
                        .ok_or(TerrainError::MissingBiome)?;
                    chunk.set_biome(quart_x * 4, sample_y, quart_z * 4, biome)?;
                }
            }
        }

        // Base density and aquifer pass.
        for z in 0..16 {
            for x in 0..16 {
                let wx = origin_x.saturating_add(x as i32);
                let wz = origin_z.saturating_add(z as i32);
                for y in self.settings.min_y..self.settings.max_y_exclusive() {
                    let density = self.router.final_density_at(wx, y, wz);
                    let state = if density > 0.0 {
                        self.default_block
                    } else {
                        match self
                            .aquifer
                            .as_ref()
                            .map(|aquifer| aquifer.compute(wx, y, wz, density))
                        {
                            Some(AquiferDecision::Solid) | None => BlockState::Air,
                            Some(AquiferDecision::Fluid(
                                crate::world_gen::aquifer::FluidKind::Water,
                            )) => self.default_fluid,
                            Some(AquiferDecision::Fluid(
                                crate::world_gen::aquifer::FluidKind::Lava,
                            )) => BlockState::Lava,
                            Some(AquiferDecision::Fluid(
                                crate::world_gen::aquifer::FluidKind::None,
                            )) => BlockState::Air,
                        }
                    };
                    if state != BlockState::Air {
                        chunk.set_block(x, y, z, state)?;
                    }
                }
            }
        }

        // Material-rule ore veins, then surface materials, then carving.
        for vein in &self.ore_veins {
            vein.rule.apply(
                &mut chunk,
                |x, y, z, _| vein.mask.sample_density(x, y, z) > 0.0,
                |x, y, z| vein.density.sample_density(x, y, z),
                |x, y, z| vein.richness.sample_density(x, y, z),
                |x, y, z| vein.filler_gap.sample_density(x, y, z),
                &vein.random,
            )?;
        }
        self.material_rules
            .apply(&mut chunk, self.settings.sea_level, |x, _, z| {
                self.router.chunk_surface_level_at(x, z)
            })?;
        for request in &self.carvers {
            match request.path {
                CarverPath::Sphere { center } => {
                    request
                        .carver
                        .carve_sphere(&mut chunk, center, request.seed)?;
                }
                CarverPath::Tunnel {
                    start,
                    yaw,
                    pitch,
                    length,
                } => {
                    request.carver.carve_tunnel(
                        &mut chunk,
                        start,
                        yaw,
                        pitch,
                        length,
                        request.seed,
                    )?;
                }
            }
        }
        Ok(chunk)
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::world_gen::{
        aquifer::AquiferConfig,
        biome::{BiomeEntry, ClimateParameterPoint, ClimateRange},
        density::DensitySampler,
    };
    use std::sync::Arc;

    struct ConstantNoise(f32);
    impl DensitySampler for ConstantNoise {
        fn sample_density(&self, _: i32, _: i32, _: i32) -> f32 {
            self.0
        }
    }

    #[test]
    fn terrain_pipeline_populates_chunk_blocks_and_biomes() {
        let zero: Arc<dyn DensitySampler> = Arc::new(ConstantNoise(0.0));
        let density: Arc<dyn DensitySampler> = Arc::new(ConstantNoise(1.0));
        let router = NoiseRouter {
            temperature: zero.clone(),
            vegetation: zero.clone(),
            continents: zero.clone(),
            erosion: zero.clone(),
            depth: zero.clone(),
            ridges: zero.clone(),
            initial_density_without_jaggedness: density.clone(),
            final_density: density,
            chunk_surface_level: zero.clone(),
        };
        let point = ClimateParameterPoint {
            temperature: ClimateRange {
                min: -1.0,
                max: 1.0,
            },
            humidity: ClimateRange {
                min: -1.0,
                max: 1.0,
            },
            continentalness: ClimateRange {
                min: -1.0,
                max: 1.0,
            },
            erosion: ClimateRange {
                min: -1.0,
                max: 1.0,
            },
            depth: ClimateRange {
                min: -1.0,
                max: 1.0,
            },
            weirdness: ClimateRange {
                min: -1.0,
                max: 1.0,
            },
        };
        let biomes = MultiNoiseBiomeSource::new(vec![BiomeEntry {
            id: 42,
            parameters: point,
        }]);
        let aquifer = NoiseAquifer::new(
            AquiferConfig::default(),
            zero.clone(),
            zero.clone(),
            zero.clone(),
            zero.clone(),
            zero.clone(),
            zero,
        )
        .unwrap();
        let generator = TerrainGenerator {
            settings: DimensionSettings::new(0, 16, 8).unwrap(),
            router,
            biomes,
            aquifer: Some(aquifer),
            default_block: BlockState::Stone,
            default_fluid: BlockState::Water,
            ore_veins: Vec::new(),
            material_rules: MaterialRules::new(BlockState::Air),
            carvers: Vec::new(),
        };
        let chunk = generator.generate_chunk(ChunkPos { x: 0, z: 0 }).unwrap();
        assert_eq!(chunk.biome(0, 8, 0), Some(42));
        assert_eq!(chunk.block(0, 8, 0), Some(BlockState::Stone));
    }
}
