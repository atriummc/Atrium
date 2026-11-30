use crate::world_gen::density::DensitySampler;
use std::sync::Arc;

/// Minecraft 26.3's world-noise router inputs.
/// Aquifer and ore-vein functions intentionally do not live here in 26.3.
#[derive(Clone)]
pub struct NoiseRouter {
    pub temperature: Arc<dyn DensitySampler>,
    pub vegetation: Arc<dyn DensitySampler>,
    pub continents: Arc<dyn DensitySampler>,
    pub erosion: Arc<dyn DensitySampler>,
    pub depth: Arc<dyn DensitySampler>,
    pub ridges: Arc<dyn DensitySampler>,
    pub initial_density_without_jaggedness: Arc<dyn DensitySampler>,
    pub final_density: Arc<dyn DensitySampler>,
    pub chunk_surface_level: Arc<dyn DensitySampler>,
}

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct ClimateSample {
    pub temperature: f32,
    pub vegetation: f32,
    pub continents: f32,
    pub erosion: f32,
    pub depth: f32,
    pub ridges: f32,
}

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct RouterSample {
    pub temperature: f32,
    pub vegetation: f32,
    pub continents: f32,
    pub erosion: f32,
    pub depth: f32,
    pub ridges: f32,
    pub initial_density: f32,
    pub final_density: f32,
    pub chunk_surface_level: f32,
}

impl NoiseRouter {
    pub fn sample_climate(&self, x: i32, y: i32, z: i32) -> ClimateSample {
        let sample = |function: &Arc<dyn DensitySampler>| function.sample_density(x, y, z);
        ClimateSample {
            temperature: sample(&self.temperature),
            vegetation: sample(&self.vegetation),
            continents: sample(&self.continents),
            erosion: sample(&self.erosion),
            depth: sample(&self.depth),
            ridges: sample(&self.ridges),
        }
    }

    #[inline]
    pub fn final_density_at(&self, x: i32, y: i32, z: i32) -> f32 {
        self.final_density.sample_density(x, y, z)
    }

    #[inline]
    pub fn chunk_surface_level_at(&self, x: i32, z: i32) -> f32 {
        self.chunk_surface_level.sample_density(x, 0, z)
    }

    pub fn sample(&self, x: i32, y: i32, z: i32) -> RouterSample {
        let sample = |function: &Arc<dyn DensitySampler>| function.sample_density(x, y, z);
        RouterSample {
            temperature: sample(&self.temperature),
            vegetation: sample(&self.vegetation),
            continents: sample(&self.continents),
            erosion: sample(&self.erosion),
            depth: sample(&self.depth),
            ridges: sample(&self.ridges),
            initial_density: sample(&self.initial_density_without_jaggedness),
            final_density: sample(&self.final_density),
            chunk_surface_level: sample(&self.chunk_surface_level),
        }
    }
}
