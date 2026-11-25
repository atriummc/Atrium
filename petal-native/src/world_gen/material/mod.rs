use crate::world_gen::chunk::{BlockState, Chunk};
use crate::world_gen::random::{PositionalRandomFactory, RandomSource};

#[derive(Clone, Copy, Debug, PartialEq)]
pub enum SurfaceCondition {
    Always,
    AboveSeaLevel,
    BelowY(i32),
    NoiseThreshold { min: f32, max: f32 },
    Steepness { max_delta: i32 },
    Biome(u32),
}
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct SurfaceRule {
    pub condition: SurfaceCondition,
    pub block: BlockState,
}
#[derive(Clone, Debug, Default)]
pub struct MaterialRules {
    rules: Vec<SurfaceRule>,
    pub default_block: BlockState,
}
impl MaterialRules {
    pub fn new(default_block: BlockState) -> Self {
        Self {
            rules: Vec::new(),
            default_block,
        }
    }
    pub fn push(&mut self, rule: SurfaceRule) {
        self.rules.push(rule)
    }
    pub fn rules(&self) -> &[SurfaceRule] {
        &self.rules
    }
    pub fn apply(
        &self,
        chunk: &mut Chunk,
        sea_level: i32,
        mut noise: impl FnMut(i32, i32, i32) -> f32,
    ) -> Result<(), crate::world_gen::chunk::ChunkError> {
        for z in 0..16 {
            for x in 0..16 {
                let wx = chunk.pos.x.saturating_mul(16).saturating_add(x as i32);
                let wz = chunk.pos.z.saturating_mul(16).saturating_add(z as i32);
                let Some(top) = chunk.height_at(x, z) else {
                    continue;
                };
                if top <= chunk.min_y {
                    continue;
                }
                let y = top - 1;
                let below = chunk
                    .block(x, y.saturating_sub(1), z)
                    .unwrap_or(BlockState::Air);
                if below == BlockState::Air {
                    continue;
                }
                let n = noise(wx, y, wz);
                let mut selected = self.default_block;
                let mut matched_rule = false;
                for rule in &self.rules {
                    let matched = match rule.condition {
                        SurfaceCondition::Always => true,
                        SurfaceCondition::AboveSeaLevel => y >= sea_level,
                        SurfaceCondition::BelowY(limit) => y < limit,
                        SurfaceCondition::NoiseThreshold { min, max } => n >= min && n <= max,
                        SurfaceCondition::Steepness { max_delta } => {
                            let h1 = chunk.height_at(x.saturating_sub(1), z).unwrap_or(top);
                            let h2 = chunk.height_at((x + 1).min(15), z).unwrap_or(top);
                            h1.abs_diff(h2) <= max_delta.max(0) as u32
                        }
                        SurfaceCondition::Biome(id) => chunk.biome(x, y, z) == Some(id),
                    };
                    if matched {
                        selected = rule.block;
                        matched_rule = true;
                        break;
                    }
                }
                if matched_rule || self.default_block != BlockState::Air {
                    chunk.set_block(x, y, z, selected)?;
                }
            }
        }
        Ok(())
    }
}

/// 26.3 material-rule terminology. The current surface evaluator is a limited
/// top-block rule runner; the full per-block rule context is still pending.
pub type MaterialCondition = SurfaceCondition;
pub type MaterialRule = SurfaceRule;
pub type SurfaceRules = MaterialRules;

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum OreVeinType {
    Copper,
    Iron,
}

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct OreVeinConfig {
    pub vein_type: OreVeinType,
    pub ore_block: BlockState,
    pub raw_ore_block: BlockState,
    pub filler_block: BlockState,
    pub raw_ore_chance: f32,
}

#[derive(Clone, Debug)]
pub struct OreVeinRule {
    pub config: OreVeinConfig,
}

impl OreVeinRule {
    pub fn new(config: OreVeinConfig) -> Result<Self, &'static str> {
        if !config.raw_ore_chance.is_finite() || !(0.0..=1.0).contains(&config.raw_ore_chance) {
            return Err("raw_ore_chance must be finite and within [0, 1]");
        }
        Ok(Self { config })
    }

    /// Applies a configured vein using caller-provided 26.3 density inputs.
    /// The callbacks allow the data-driven density graph to remain independent
    /// from block storage. `vein_mask` must implement the version-specific vein
    /// toggle/ridged/gap conditions supplied by the material-rule graph.
    pub fn apply(
        &self,
        chunk: &mut Chunk,
        mut vein_mask: impl FnMut(i32, i32, i32, OreVeinType) -> bool,
        mut density: impl FnMut(i32, i32, i32) -> f32,
        mut richness: impl FnMut(i32, i32, i32) -> f32,
        mut filler_gap: impl FnMut(i32, i32, i32) -> f32,
        random_factory: &PositionalRandomFactory,
    ) -> Result<usize, crate::world_gen::chunk::ChunkError> {
        let mut placed = 0;
        for z in 0..16 {
            for x in 0..16 {
                let wx = chunk.pos.x.saturating_mul(16).saturating_add(x as i32);
                let wz = chunk.pos.z.saturating_mul(16).saturating_add(z as i32);
                for y in chunk.min_y..chunk.min_y.saturating_add(chunk.height as i32) {
                    let Some(current) = chunk.block(x, y, z) else {
                        continue;
                    };
                    if !matches!(current, BlockState::Stone | BlockState::Deepslate)
                        || !vein_mask(wx, y, wz, self.config.vein_type)
                    {
                        continue;
                    }
                    let chance = density(wx, y, wz).clamp(0.0, 1.0);
                    let mut random = random_factory.at(wx, y, wz);
                    if random.next_f32() >= chance {
                        continue;
                    }
                    let block = if filler_gap(wx, y, wz) > 0.0
                        || random.next_f32() >= richness(wx, y, wz).clamp(0.0, 1.0)
                    {
                        self.config.filler_block
                    } else if random.next_f32() < self.config.raw_ore_chance {
                        self.config.raw_ore_block
                    } else {
                        self.config.ore_block
                    };
                    chunk.set_block(x, y, z, block)?;
                    placed += 1;
                }
            }
        }
        Ok(placed)
    }
}

#[cfg(test)]
mod ore_vein_tests {
    use super::*;
    use crate::world_gen::{
        chunk::ChunkPos,
        random::{PositionalRandomFactory, XoroshiroPositionalRandomFactory},
        settings::DimensionSettings,
    };
    #[test]
    fn ore_vein_replaces_only_selected_stone() {
        let mut chunk = Chunk::new(
            ChunkPos { x: 0, z: 0 },
            DimensionSettings::new(0, 8, 4).unwrap(),
        )
        .unwrap();
        chunk.set_block(0, 2, 0, BlockState::Stone).unwrap();
        let rule = OreVeinRule::new(OreVeinConfig {
            vein_type: OreVeinType::Copper,
            ore_block: BlockState::Gravel,
            raw_ore_block: BlockState::Sand,
            filler_block: BlockState::Stone,
            raw_ore_chance: 0.0,
        })
        .unwrap();
        let factory =
            PositionalRandomFactory::Xoroshiro(XoroshiroPositionalRandomFactory::new(123, 456));
        let count = rule
            .apply(
                &mut chunk,
                |_, _, _, _| true,
                |_, _, _| 1.0,
                |_, _, _| 1.0,
                |_, _, _| 0.0,
                &factory,
            )
            .unwrap();
        assert_eq!(count, 1);
        assert_eq!(chunk.block(0, 2, 0), Some(BlockState::Gravel));
    }
}
