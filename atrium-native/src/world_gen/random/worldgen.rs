use super::{LegacyRandomSource, RandomSource};

/// Legacy chunk/world-generation seed derivation used by configured carvers,
/// structure placement and decoration pipelines.
pub struct WorldgenRandom;

impl WorldgenRandom {
    pub fn decoration_seed(
        world_seed: i64,
        block_x: i32,
        block_z: i32,
    ) -> (i64, LegacyRandomSource) {
        let mut source = LegacyRandomSource::new(world_seed);
        let x_multiplier = source.next_u64() | 1;
        let z_multiplier = source.next_u64() | 1;
        let seed = (i64::from(block_x)
            .wrapping_mul(x_multiplier as i64)
            .wrapping_add(i64::from(block_z).wrapping_mul(z_multiplier as i64)))
            ^ world_seed;
        (seed, LegacyRandomSource::new(seed))
    }

    pub fn feature_seed(
        decoration_seed: i64,
        feature_index: i32,
        decoration_step: i32,
    ) -> LegacyRandomSource {
        let seed = decoration_seed
            .wrapping_add(i64::from(feature_index))
            .wrapping_add(10_000i64.wrapping_mul(i64::from(decoration_step)));
        LegacyRandomSource::new(seed)
    }

    pub fn large_feature_seed(world_seed: i64, chunk_x: i32, chunk_z: i32) -> LegacyRandomSource {
        let mut source = LegacyRandomSource::new(world_seed);
        let x_seed = source.next_u64() as i64;
        let z_seed = source.next_u64() as i64;
        let seed = i64::from(chunk_x).wrapping_mul(x_seed)
            ^ i64::from(chunk_z).wrapping_mul(z_seed)
            ^ world_seed;
        LegacyRandomSource::new(seed)
    }

    pub fn large_feature_with_salt(
        world_seed: i64,
        x: i32,
        z: i32,
        salt: i32,
    ) -> LegacyRandomSource {
        let seed = i64::from(x)
            .wrapping_mul(341_873_128_712)
            .wrapping_add(i64::from(z).wrapping_mul(132_897_987_541))
            .wrapping_add(world_seed)
            .wrapping_add(i64::from(salt));
        LegacyRandomSource::new(seed)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn decoration_seed_is_repeatable() {
        let (seed_a, mut a) = WorldgenRandom::decoration_seed(1234, -4, 19);
        let (seed_b, mut b) = WorldgenRandom::decoration_seed(1234, -4, 19);
        assert_eq!(seed_a, seed_b);
        assert_eq!(a.next_u64(), b.next_u64());
    }

    #[test]
    fn feature_index_and_step_change_the_stream() {
        let mut a = WorldgenRandom::feature_seed(1234, 2, 3);
        let mut b = WorldgenRandom::feature_seed(1234, 3, 2);
        assert_ne!(a.next_u64(), b.next_u64());
    }

    #[test]
    fn large_feature_seed_is_repeatable() {
        let mut a = WorldgenRandom::large_feature_seed(99, 10, -20);
        let mut b = WorldgenRandom::large_feature_seed(99, 10, -20);
        assert_eq!(a.next_u64(), b.next_u64());
    }
}
