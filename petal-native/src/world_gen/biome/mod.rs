#[derive(Clone, Copy, Debug, Default, PartialEq)]
pub struct ClimatePoint {
    pub temperature: f32,
    pub humidity: f32,
    pub continentalness: f32,
    pub erosion: f32,
    pub depth: f32,
    pub weirdness: f32,
}
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct ClimateRange {
    pub min: f32,
    pub max: f32,
}
impl ClimateRange {
    pub fn is_valid(self) -> bool {
        self.min.is_finite() && self.max.is_finite() && self.min <= self.max
    }
    pub fn distance(self, value: f32) -> f32 {
        if !self.is_valid() || value.is_nan() {
            f32::INFINITY
        } else if value < self.min {
            self.min - value
        } else if value > self.max {
            value - self.max
        } else {
            0.0
        }
    }
}
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct ClimateParameterPoint {
    pub temperature: ClimateRange,
    pub humidity: ClimateRange,
    pub continentalness: ClimateRange,
    pub erosion: ClimateRange,
    pub depth: ClimateRange,
    pub weirdness: ClimateRange,
}
impl ClimateParameterPoint {
    pub fn is_valid(self) -> bool {
        self.temperature.is_valid()
            && self.humidity.is_valid()
            && self.continentalness.is_valid()
            && self.erosion.is_valid()
            && self.depth.is_valid()
            && self.weirdness.is_valid()
    }
    pub fn distance_squared(self, p: ClimatePoint) -> f32 {
        let ds = [
            self.temperature.distance(p.temperature),
            self.humidity.distance(p.humidity),
            self.continentalness.distance(p.continentalness),
            self.erosion.distance(p.erosion),
            self.depth.distance(p.depth),
            self.weirdness.distance(p.weirdness),
        ];
        ds.iter().map(|v| *v * *v).sum()
    }
}
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct BiomeEntry {
    pub id: u32,
    pub parameters: ClimateParameterPoint,
}
#[derive(Clone, Debug, Default)]
pub struct MultiNoiseBiomeSource {
    entries: Vec<BiomeEntry>,
}
impl MultiNoiseBiomeSource {
    pub fn new(entries: Vec<BiomeEntry>) -> Self {
        Self { entries }
    }
    pub fn entries(&self) -> &[BiomeEntry] {
        &self.entries
    }
    pub fn biome_at(&self, point: ClimatePoint) -> Option<u32> {
        self.entries
            .iter()
            .filter(|entry| entry.parameters.is_valid())
            .min_by(|a, b| {
                a.parameters
                    .distance_squared(point)
                    .total_cmp(&b.parameters.distance_squared(point))
            })
            .map(|e| e.id)
    }
}
#[cfg(test)]
mod tests {
    use super::*;
    fn range(v: f32) -> ClimateRange {
        ClimateRange { min: v, max: v }
    }
    #[test]
    fn selects_nearest_climate_parameter() {
        let entry = BiomeEntry {
            id: 7,
            parameters: ClimateParameterPoint {
                temperature: range(0.5),
                humidity: range(0.0),
                continentalness: range(0.0),
                erosion: range(0.0),
                depth: range(0.0),
                weirdness: range(0.0),
            },
        };
        assert_eq!(
            MultiNoiseBiomeSource::new(vec![entry]).biome_at(ClimatePoint {
                temperature: 0.5,
                ..Default::default()
            }),
            Some(7)
        );
    }
}
