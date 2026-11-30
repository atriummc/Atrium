use super::support::{java_string_hash, positional_seed, seed_from_hash_of};
use super::{LegacyRandomSource, RandomSource, XoroshiroRandomSource};

#[derive(Clone, Copy, Debug)]
pub struct LegacyPositionalRandomFactory {
    seed: i64,
}
impl LegacyPositionalRandomFactory {
    pub fn new(seed: i64) -> Self {
        Self { seed }
    }
    pub fn at(&self, x: i32, y: i32, z: i32) -> LegacyRandomSource {
        LegacyRandomSource::new(positional_seed(x, y, z) ^ self.seed)
    }
    pub fn from_hash_of(&self, name: &str) -> LegacyRandomSource {
        LegacyRandomSource::new(i64::from(java_string_hash(name)) ^ self.seed)
    }
    pub fn from_seed(&self, seed: i64) -> LegacyRandomSource {
        LegacyRandomSource::new(seed)
    }
    pub fn seed(&self) -> i64 {
        self.seed
    }
}

#[derive(Clone, Copy, Debug)]
pub struct XoroshiroPositionalRandomFactory {
    seed_lo: u64,
    seed_hi: u64,
}
impl XoroshiroPositionalRandomFactory {
    pub fn new(seed_lo: u64, seed_hi: u64) -> Self {
        Self { seed_lo, seed_hi }
    }
    pub fn at(&self, x: i32, y: i32, z: i32) -> XoroshiroRandomSource {
        XoroshiroRandomSource::from_state(
            (positional_seed(x, y, z) as u64) ^ self.seed_lo,
            self.seed_hi,
        )
    }
    pub fn from_hash_of(&self, name: &str) -> XoroshiroRandomSource {
        let seed = seed_from_hash_of(name);
        XoroshiroRandomSource::from_state(seed.low ^ self.seed_lo, seed.high ^ self.seed_hi)
    }
    pub fn from_seed(&self, seed: i64) -> XoroshiroRandomSource {
        XoroshiroRandomSource::from_state(
            (seed as u64) ^ self.seed_lo,
            (seed as u64) ^ self.seed_hi,
        )
    }
    pub fn seeds(&self) -> (u64, u64) {
        (self.seed_lo, self.seed_hi)
    }
}

#[derive(Clone, Copy)]
pub enum PositionalRandomFactory {
    Legacy(LegacyPositionalRandomFactory),
    Xoroshiro(XoroshiroPositionalRandomFactory),
}
impl PositionalRandomFactory {
    pub fn at(&self, x: i32, y: i32, z: i32) -> Box<dyn RandomSource> {
        match self {
            Self::Legacy(f) => Box::new(f.at(x, y, z)),
            Self::Xoroshiro(f) => Box::new(f.at(x, y, z)),
        }
    }
    pub fn from_hash_of(&self, name: &str) -> Box<dyn RandomSource> {
        match self {
            Self::Legacy(f) => Box::new(f.from_hash_of(name)),
            Self::Xoroshiro(f) => Box::new(f.from_hash_of(name)),
        }
    }
    pub fn from_seed(&self, seed: i64) -> Box<dyn RandomSource> {
        match self {
            Self::Legacy(f) => Box::new(f.from_seed(seed)),
            Self::Xoroshiro(f) => Box::new(f.from_seed(seed)),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn legacy_positional_factory_matches_direct_seed_derivation() {
        let factory = LegacyPositionalRandomFactory::new(0x1234);
        let mut actual = factory.at(-12, 64, 91);
        let mut expected = LegacyRandomSource::new(positional_seed(-12, 64, 91) ^ 0x1234);
        for _ in 0..8 {
            assert_eq!(actual.next_u64(), expected.next_u64());
        }
    }

    #[test]
    fn xoroshiro_positional_factory_is_stable_per_position() {
        let factory = XoroshiroPositionalRandomFactory::new(0x1234, 0x5678);
        let mut a = factory.at(4, 80, -7);
        let mut b = factory.at(4, 80, -7);
        let mut c = factory.at(5, 80, -7);
        assert_eq!(a.next_u64(), b.next_u64());
        assert_ne!(a.next_u64(), c.next_u64());
    }

    #[test]
    fn hash_based_xoroshiro_stream_is_stable() {
        let factory = XoroshiroPositionalRandomFactory::new(11, 29);
        let mut a = factory.from_hash_of("minecraft:temperature");
        let mut b = factory.from_hash_of("minecraft:temperature");
        assert_eq!(a.next_u64(), b.next_u64());
    }
}

#[derive(Clone, Copy, Debug, Default, PartialEq, Eq)]
pub enum RandomAlgorithm {
    Legacy,
    #[default]
    Xoroshiro,
}

/// Per-world random state. The selected source is forked once into a positional
/// factory, so named noise consumers and position-based samples are independent
/// of chunk generation order.
pub struct RandomState {
    pub world_seed: i64,
    pub algorithm: RandomAlgorithm,
    positional: PositionalRandomFactory,
}
impl RandomState {
    pub fn for_noise_settings(world_seed: i64, legacy_random_source: bool) -> Self {
        let algorithm = if legacy_random_source {
            RandomAlgorithm::Legacy
        } else {
            RandomAlgorithm::Xoroshiro
        };
        Self::new(world_seed, algorithm)
    }

    pub fn new(world_seed: i64, algorithm: RandomAlgorithm) -> Self {
        let positional = match algorithm {
            RandomAlgorithm::Legacy => {
                let mut source = LegacyRandomSource::new(world_seed);
                PositionalRandomFactory::Legacy(source.fork_positional())
            }
            RandomAlgorithm::Xoroshiro => {
                let mut source = XoroshiroRandomSource::new(world_seed);
                PositionalRandomFactory::Xoroshiro(source.fork_positional())
            }
        };
        Self {
            world_seed,
            algorithm,
            positional,
        }
    }

    pub fn at(&self, x: i32, y: i32, z: i32) -> Box<dyn RandomSource> {
        self.positional.at(x, y, z)
    }

    pub fn from_hash_of(&self, name: &str) -> Box<dyn RandomSource> {
        self.positional.from_hash_of(name)
    }

    pub fn from_seed(&self, seed: i64) -> Box<dyn RandomSource> {
        self.positional.from_seed(seed)
    }
}

#[cfg(test)]
mod random_state_tests {
    use super::*;

    #[test]
    fn random_state_named_streams_are_independent_of_call_order() {
        let state = RandomState::new(12345, RandomAlgorithm::Xoroshiro);
        let mut temperature = state.from_hash_of("minecraft:temperature");
        let expected = temperature.next_u64();
        let _vegetation = state.from_hash_of("minecraft:vegetation");
        let mut temperature_again = state.from_hash_of("minecraft:temperature");
        assert_eq!(expected, temperature_again.next_u64());
    }

    #[test]
    fn random_state_supports_legacy_noise_settings() {
        let state = RandomState::new(12345, RandomAlgorithm::Legacy);
        let mut a = state.at(1, 2, 3);
        let mut b = state.at(1, 2, 3);
        assert_eq!(a.next_u64(), b.next_u64());
    }
}
