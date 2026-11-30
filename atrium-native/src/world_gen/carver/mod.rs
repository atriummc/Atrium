use crate::world_gen::chunk::{BlockState, Chunk};
use crate::world_gen::random::{LegacyRandomSource, RandomSource};

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct CarverConfig {
    pub probability: f32,
    pub radius: f32,
    pub vertical_scale: f32,
    pub replace_water: bool,
}
impl Default for CarverConfig {
    fn default() -> Self {
        Self {
            probability: 0.02,
            radius: 3.0,
            vertical_scale: 0.7,
            replace_water: false,
        }
    }
}
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum CarverKind {
    Cave,
    Canyon,
}
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Carver {
    pub kind: CarverKind,
    pub config: CarverConfig,
}
impl Carver {
    pub fn validate(self) -> Result<Self, &'static str> {
        if !self.config.probability.is_finite()
            || !(0.0..=1.0).contains(&self.config.probability)
            || !self.config.radius.is_finite()
            || self.config.radius <= 0.0
            || self.config.radius > 64.0
            || !self.config.vertical_scale.is_finite()
            || self.config.vertical_scale <= 0.0
            || self.config.vertical_scale > 16.0
        {
            return Err("invalid carver configuration");
        }
        Ok(self)
    }
    pub fn carve_tunnel(
        &self,
        chunk: &mut Chunk,
        start: (f32, f32, f32),
        yaw: f32,
        pitch: f32,
        length: u32,
        seed: u64,
    ) -> Result<usize, crate::world_gen::chunk::ChunkError> {
        self.validate()
            .map_err(|_| crate::world_gen::chunk::ChunkError::InvalidHeight)?;
        if !yaw.is_finite()
            || !pitch.is_finite()
            || !start.0.is_finite()
            || !start.1.is_finite()
            || !start.2.is_finite()
            || length > 2048
        {
            return Err(crate::world_gen::chunk::ChunkError::InvalidHeight);
        }
        let mut position = start;
        let mut direction_yaw = yaw;
        let mut direction_pitch = pitch;
        let mut random = LegacyRandomSource::new(seed as i64);
        let mut carved = 0;
        for step in 0..length {
            let progress = step as f32 / length.max(1) as f32;
            let taper = (std::f32::consts::PI * progress).sin().max(0.15);
            let radius = self.config.radius * taper;
            let center = (
                position.0.round() as i32,
                position.1.round() as i32,
                position.2.round() as i32,
            );
            let mut segment = *self;
            segment.config.probability = 1.0;
            segment.config.radius = radius.max(0.5);
            carved += segment.carve_sphere(chunk, center, seed.wrapping_add(u64::from(step)))?;
            let horizontal = direction_pitch.cos();
            position.0 += direction_yaw.cos() * horizontal;
            position.1 += direction_pitch.sin();
            position.2 += direction_yaw.sin() * horizontal;
            direction_yaw += (random.next_f32() - 0.5) * 0.08;
            direction_pitch = (direction_pitch * 0.7).clamp(-1.2, 1.2);
        }
        Ok(carved)
    }

    pub fn carve_sphere(
        &self,
        chunk: &mut Chunk,
        center: (i32, i32, i32),
        seed: u64,
    ) -> Result<usize, crate::world_gen::chunk::ChunkError> {
        self.validate()
            .map_err(|_| crate::world_gen::chunk::ChunkError::InvalidHeight)?;
        let mut random = LegacyRandomSource::new(seed as i64);
        if random.next_f32() >= self.config.probability {
            return Ok(0);
        }
        let r = self.config.radius;
        let rx = (r.ceil() as i32).max(1);
        let ry = (r * self.config.vertical_scale).ceil() as i32;
        let mut carved = 0;
        for z in center.2.saturating_sub(rx)..=center.2.saturating_add(rx) {
            for x in center.0.saturating_sub(rx)..=center.0.saturating_add(rx) {
                for y in center.1.saturating_sub(ry)..=center.1.saturating_add(ry) {
                    let dx = (x - center.0) as f32 / r;
                    let dz = (z - center.2) as f32 / r;
                    let dy = (y - center.1) as f32 / (r * self.config.vertical_scale);
                    let inside = match self.kind {
                        CarverKind::Cave => dx * dx + dy * dy + dz * dz < 1.0,
                        CarverKind::Canyon => dx * dx + dz * dz < 1.0 && dy.abs() < 1.0,
                    };
                    if !inside {
                        continue;
                    }
                    let origin_x = chunk.pos.x.saturating_mul(16);
                    let origin_z = chunk.pos.z.saturating_mul(16);
                    let Some(lx) = x.checked_sub(origin_x) else {
                        continue;
                    };
                    let Some(lz) = z.checked_sub(origin_z) else {
                        continue;
                    };
                    if !(0..16).contains(&lx) || !(0..16).contains(&lz) {
                        continue;
                    }
                    let old = chunk.block(lx as usize, y, lz as usize);
                    let replaceable = matches!(
                        old,
                        Some(
                            BlockState::Stone
                                | BlockState::Dirt
                                | BlockState::GrassBlock
                                | BlockState::Deepslate
                        )
                    ) || (self.config.replace_water
                        && old == Some(BlockState::Water));
                    if replaceable {
                        chunk.set_block(lx as usize, y, lz as usize, BlockState::Air)?;
                        carved += 1;
                    }
                }
            }
        }
        Ok(carved)
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::world_gen::{chunk::ChunkPos, settings::DimensionSettings};
    #[test]
    fn configured_cave_carver_removes_solid_blocks() {
        let mut chunk = Chunk::new(
            ChunkPos { x: 0, z: 0 },
            DimensionSettings::new(0, 16, 8).unwrap(),
        )
        .unwrap();
        for z in 0..16 {
            for x in 0..16 {
                for y in 0..16 {
                    chunk.set_block(x, y, z, BlockState::Stone).unwrap();
                }
            }
        }
        let carver = Carver {
            kind: CarverKind::Cave,
            config: CarverConfig {
                probability: 1.0,
                radius: 2.0,
                vertical_scale: 1.0,
                replace_water: false,
            },
        };
        assert!(carver.carve_sphere(&mut chunk, (8, 8, 8), 123).unwrap() > 0);
        assert_eq!(chunk.block(8, 8, 8), Some(BlockState::Air));
    }
}
