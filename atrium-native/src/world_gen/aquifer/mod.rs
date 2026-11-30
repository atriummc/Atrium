use crate::world_gen::density::DensitySampler;
use std::sync::Arc;

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum FluidKind {
    None,
    Water,
    Lava,
}
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub struct FluidStatus {
    pub fluid_level: i32,
    pub kind: FluidKind,
}
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum AquiferDecision {
    Solid,
    Fluid(FluidKind),
}

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct AquiferConfig {
    pub min_y: i32,
    pub max_y: i32,
    pub sea_level: i32,
    pub lava_level: i32,
    pub barrier_threshold: f32,
    pub floodedness_threshold: f32,
    pub spread_threshold: f32,
}
impl Default for AquiferConfig {
    fn default() -> Self {
        Self {
            min_y: -64,
            max_y: 320,
            sea_level: 63,
            lava_level: -54,
            barrier_threshold: 0.0,
            floodedness_threshold: 0.0,
            spread_threshold: 0.0,
        }
    }
}

/// Configurable aquifer sampler. This is an engine-side approximation, not yet
/// the vanilla 26.3 NoiseBasedAquifer cell-neighbor/pressure implementation.
#[derive(Clone)]
pub struct NoiseAquifer {
    config: AquiferConfig,
    barrier: Arc<dyn DensitySampler>,
    floodedness: Arc<dyn DensitySampler>,
    spread: Arc<dyn DensitySampler>,
    lava: Arc<dyn DensitySampler>,
    surface_level: Arc<dyn DensitySampler>,
    exclusion: Arc<dyn DensitySampler>,
}
impl NoiseAquifer {
    pub fn new(
        config: AquiferConfig,
        barrier: Arc<dyn DensitySampler>,
        floodedness: Arc<dyn DensitySampler>,
        spread: Arc<dyn DensitySampler>,
        lava: Arc<dyn DensitySampler>,
        surface_level: Arc<dyn DensitySampler>,
        exclusion: Arc<dyn DensitySampler>,
    ) -> Result<Self, &'static str> {
        if config.min_y >= config.max_y
            || !config.barrier_threshold.is_finite()
            || !config.floodedness_threshold.is_finite()
            || !config.spread_threshold.is_finite()
        {
            return Err("invalid aquifer configuration");
        }
        Ok(Self {
            config,
            barrier,
            floodedness,
            spread,
            lava,
            surface_level,
            exclusion,
        })
    }

    pub fn fluid_status(&self, x: i32, y: i32, z: i32) -> FluidStatus {
        if y < self.config.min_y || y >= self.config.max_y {
            return FluidStatus {
                fluid_level: self.config.min_y,
                kind: FluidKind::None,
            };
        }
        let lava_noise = self.lava.sample_density(x, y, z);
        if y <= self.config.lava_level && lava_noise > 0.3 {
            return FluidStatus {
                fluid_level: self.config.lava_level,
                kind: FluidKind::Lava,
            };
        }
        let floodedness = self.floodedness.sample_density(x, y, z);
        if floodedness > self.config.floodedness_threshold {
            let surface = self.surface_level.sample_density(x, 0, z).round() as i32;
            return FluidStatus {
                fluid_level: surface.clamp(self.config.min_y, self.config.max_y - 1),
                kind: FluidKind::Water,
            };
        }
        let spread = self.spread.sample_density(x, y, z);
        let level = if spread > self.config.spread_threshold {
            self.config
                .sea_level
                .saturating_sub((spread * 8.0).round() as i32)
        } else {
            self.config.sea_level
        };
        FluidStatus {
            fluid_level: level.clamp(self.config.min_y, self.config.max_y - 1),
            kind: FluidKind::Water,
        }
    }

    pub fn compute(&self, x: i32, y: i32, z: i32, density: f32) -> AquiferDecision {
        if density > 0.0 {
            return AquiferDecision::Solid;
        }
        if self.exclusion.sample_density(x, y, z) > 0.0 {
            return AquiferDecision::Solid;
        }
        let barrier = self.barrier.sample_density(x, y, z);
        if barrier > self.config.barrier_threshold {
            return AquiferDecision::Solid;
        }
        let status = self.fluid_status(x, y, z);
        if y <= status.fluid_level && status.kind != FluidKind::None {
            AquiferDecision::Fluid(status.kind)
        } else {
            AquiferDecision::Solid
        }
    }
}
