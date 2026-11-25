use super::xoroshiro::{XoroshiroRandomSource, mix_stafford13};

pub const GOLDEN_RATIO_64: u64 = 0x9E3779B97F4A7C15;
pub const SILVER_RATIO_64: u64 = 0x6A09E667F3BCC909;

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub struct Seed128Bit {
    pub low: u64,
    pub high: u64,
}

pub fn upgrade_seed_to_128bit(seed: i64) -> Seed128Bit {
    let low = (seed as u64) ^ SILVER_RATIO_64;
    let high = low.wrapping_add(GOLDEN_RATIO_64);
    Seed128Bit {
        low: mix_stafford13(low),
        high: mix_stafford13(high),
    }
}

/// Java's `Mth.getSeed(x, y, z)` positional seed mixer.
pub fn positional_seed(x: i32, y: i32, z: i32) -> i64 {
    let mut value =
        (x.wrapping_mul(3_129_871) as i64) ^ (z as i64).wrapping_mul(116_129_781) ^ y as i64;
    value = value
        .wrapping_mul(value)
        .wrapping_mul(42_317_861)
        .wrapping_add(value.wrapping_mul(11));
    value >> 16
}

/// Java `String.hashCode`, including UTF-16 surrogate-pair semantics.
pub fn java_string_hash(value: &str) -> i32 {
    value.encode_utf16().fold(0i32, |hash, unit| {
        hash.wrapping_mul(31).wrapping_add(i32::from(unit))
    })
}

/// MD5-128 of UTF-8 input, split into two big-endian 64-bit words as used by
/// Minecraft's `RandomSupport.seedFromHashOf`.
pub fn seed_from_hash_of(value: &str) -> Seed128Bit {
    let digest = md5(value.as_bytes());
    Seed128Bit {
        low: u64::from_be_bytes(digest[0..8].try_into().expect("fixed MD5 digest length")),
        high: u64::from_be_bytes(digest[8..16].try_into().expect("fixed MD5 digest length")),
    }
}

pub fn xoroshiro_from_seed_pair(low: u64, high: u64) -> XoroshiroRandomSource {
    XoroshiroRandomSource::from_state(low, high)
}

fn md5(input: &[u8]) -> [u8; 16] {
    const S: [u32; 64] = [
        7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22, 5, 9, 14, 20, 5, 9, 14, 20, 5,
        9, 14, 20, 5, 9, 14, 20, 4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23, 6, 10,
        15, 21, 6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21,
    ];
    const K: [u32; 64] = [
        3614090360, 3905402710, 606105819, 3250441966, 4118548399, 1200080426, 2821735955,
        4249261313, 1770035416, 2336552879, 4294925233, 2304563134, 1804603682, 4254626195,
        2792965006, 1236535329, 4129170786, 3225465664, 643717713, 3921069994, 3593408605,
        38016083, 3634488961, 3889429448, 568446438, 3275163606, 4107603335, 1163531501,
        2850285829, 4243563512, 1735328473, 2368359562, 4294588738, 2272392833, 1839030562,
        4259657740, 2763975236, 1272893353, 4139469664, 3200236656, 681279174, 3936430074,
        3572445317, 76029189, 3654602809, 3873151461, 530742520, 3299628645, 4096336452,
        1126891415, 2878612391, 4237533241, 1700485571, 2399980690, 4293915773, 2240044497,
        1873313359, 4264355552, 2734768916, 1309151649, 4149444226, 3174756917, 718787259,
        3951481745,
    ];

    let bit_len = (input.len() as u64).wrapping_mul(8);
    let mut message = Vec::with_capacity(input.len().saturating_add(72));
    message.extend_from_slice(input);
    message.push(0x80);
    while message.len() % 64 != 56 {
        message.push(0);
    }
    message.extend_from_slice(&bit_len.to_le_bytes());

    let mut a0 = 0x67452301u32;
    let mut b0 = 0xEFCDAB89u32;
    let mut c0 = 0x98BADCFEu32;
    let mut d0 = 0x10325476u32;

    for chunk in message.chunks_exact(64) {
        let mut words = [0u32; 16];
        for (index, bytes) in chunk.chunks_exact(4).enumerate() {
            words[index] = u32::from_le_bytes(bytes.try_into().expect("four-byte MD5 word"));
        }
        let (mut a, mut b, mut c, mut d) = (a0, b0, c0, d0);
        for i in 0..64 {
            let (f, g) = match i {
                0..=15 => ((b & c) | (!b & d), i),
                16..=31 => ((d & b) | (!d & c), (5 * i + 1) % 16),
                32..=47 => (b ^ c ^ d, (3 * i + 5) % 16),
                _ => (c ^ (b | !d), (7 * i) % 16),
            };
            let next = a.wrapping_add(f).wrapping_add(K[i]).wrapping_add(words[g]);
            let rotated = next.rotate_left(S[i]);
            (a, b, c, d) = (d, b.wrapping_add(rotated), b, c);
        }
        a0 = a0.wrapping_add(a);
        b0 = b0.wrapping_add(b);
        c0 = c0.wrapping_add(c);
        d0 = d0.wrapping_add(d);
    }

    let mut output = [0u8; 16];
    output[0..4].copy_from_slice(&a0.to_le_bytes());
    output[4..8].copy_from_slice(&b0.to_le_bytes());
    output[8..12].copy_from_slice(&c0.to_le_bytes());
    output[12..16].copy_from_slice(&d0.to_le_bytes());
    output
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn md5_matches_standard_vector() {
        assert_eq!(
            md5(b"hello"),
            [
                0x5d, 0x41, 0x40, 0x2a, 0xbc, 0x4b, 0x2a, 0x76, 0xb9, 0x71, 0x9d, 0x91, 0x10, 0x17,
                0xc5, 0x92,
            ]
        );
    }

    #[test]
    fn java_hash_uses_utf16_code_units() {
        assert_eq!(java_string_hash("hello"), 99_162_322);
        assert_eq!(
            java_string_hash("minecraft:plains"),
            "minecraft:plains"
                .chars()
                .fold(0i32, |h, c| h.wrapping_mul(31).wrapping_add(c as i32))
        );
    }

    #[test]
    fn positional_seed_is_deterministic_and_order_sensitive() {
        assert_eq!(positional_seed(12, -4, 91), positional_seed(12, -4, 91));
        assert_ne!(positional_seed(12, -4, 91), positional_seed(91, -4, 12));
    }
}
