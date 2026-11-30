# atrium-native implementation status

Target: Minecraft Java Edition 26.3.

This document distinguishes implemented engine primitives from verified vanilla compatibility. A component being present does **not** mean its output has been proven byte-for-byte or block-for-block equivalent to Mojang's implementation.

## Implemented in this pass

| Subsystem | Implemented scope | Compatibility status |
|---|---|---|
| Density graph | f32 node ABI; constant, gradient, arithmetic, unary transforms, clamp, pow, log, sign, rounding, distance, lerp, range choice | Partial; no Java golden fixtures |
| Density function object API | Coordinates, noise with domain shifts, slice, distance, gradient tiling, range choice, unary/binary operations, clamp, lerp, Hermite spline, trilinear interpolation | Partial; cache/blend/beardifier and full spline graph serialization absent |
| Density sampling | Topologically ordered graph evaluation and Z-X-Y volume output | Internal tests added; Java parity unverified |
| Noise | Existing Perlin, smeared Perlin, Simplex, NormalNoise metadata/stack and volume sampling retained | Partial; noise code still uses f64 coordinates internally, so 26.3 f32 parity is not established |
| Random | Legacy/Xoroshiro streams, fork/fork-positional, Java positional hash, legacy/Xoroshiro positional factories, MD5 name hashing, RandomState algorithm selection and per-name/per-position streams and legacy WorldgenRandom seed derivation helpers | Partial; no Java golden vectors for every factory/seed path and no full WorldgenRandom decoration/feature seed wrapper |
| Noise router | 26.3-oriented nine density inputs, including `chunk_surface_level`; aquifer and ore-vein inputs moved out of router | Data model only; full vanilla router graphs not loaded |
| Biomes | Multi-noise climate parameter points and nearest-range selection | Partial; no full biome registry/data-pack loader |
| Aquifer | Separate optional aquifer config with barrier, floodedness, spread, lava, surface level and exclusion density samplers | Approximation only; vanilla cell-neighbor pressure and fluid-picker algorithm absent |
| Terrain | Configurable dimension bounds, router evaluation, default block/fluid, biome assignment, aquifer decisions and chunk population | Prototype; no vanilla cell interpolation, structure beardifier, or Java golden chunk comparison |
| Material rules | Top-surface rule evaluation, basic conditions, biome condition and callback-driven ore-vein replacement | Partial; not the complete per-block 26.3 material-rule context/registry |
| Carvers | Deterministic sphere, cave-tunnel path and canyon-shaped carving primitives | Approximation; not vanilla configured-carver parity or full neighboring-chunk carving |
| Chunk | 16x16 block storage, variable vertical range, 4x4x4 quart biome storage, four heightmap variants, block access | Internal data model only; not Paper ChunkData conversion |
| FFI | ABI version, chunk lifecycle, block/biome access, borrowed contiguous buffers, density graph sampling, panic containment | C ABI prototype; not yet connected to Java FFM |

## Important 26.3 changes accounted for

- Density-function graph values and node parameters use `f32`.
- `NoiseRouter` contains the 26.3 climate/terrain density inputs and `chunk_surface_level`.
- Aquifer functions are held by a separate optional aquifer object: barrier, fluid-level floodedness, fluid-level spread, lava, surface level and exclusion.
- Surface rule naming is exposed through `MaterialRule`, `MaterialCondition`, and `MaterialRules` aliases.
- Ore-vein replacement is represented as a material-rule operation, not as three `NoiseRouter` fields.
- Density operators added in 26.3 include pow, log, sign, floor, round, ceil, truncate, distance-to-point, reciprocal, lerp and range choice. Density evaluation nodes and density-function values are `f32`.

## Explicitly not complete

- Exact 26.3 random seeding and positional random factories.
- Full 26.3 noise implementation and stable octave seeding with golden vectors.
- All density operators and codecs/registry loading, including cache variants, blend density, beardifier, end outer islands, weird-scaled samplers and full dynamic splines.
- Full aquifer cell selection, neighbor pressure, fluid scheduling and global fluid picker.
- Complete multi-noise biome source and biome registry integration.
- Full terrain cell interpolation and noise-chunk cache lifecycle.
- Complete material conditions/rules and registry parsing.
- Full cave/canyon carver configuration and seed-chunk neighborhood scheduling.
- Structures, structure influence/beardifier, ore placement integration, features, surface decorations and spawn target search.
- Java FFM bindings and integration with AtriumMC's Java server.

## ABI

The legacy C header is `include/petal_native.h`; the AtriumMC header is `include/atrium_native.h`. ABI version is currently `1`.

- Chunk block storage order: Z-X-Y, with Y contiguous.
- Biome storage order: Z-X, one biome ID per horizontal block column.
- `BlockState` IDs are the discriminants documented in the header; this is currently a small prototype palette, not the complete Minecraft block-state registry.
- Borrowed data pointers remain owned by the chunk and must not be used after destruction. Do not mutate a chunk concurrently with reading borrowed pointers.
- Density graph nodes are topologically ordered: each input index must be smaller than the node's index.

## Validation

The environment used for this pass has no `cargo`, `rustc`, or `rustfmt` executable. Tests have been added but **have not been executed**. The C header was syntax-checked with Clang, but this does not validate Rust compilation or ABI layout at runtime. Run the following in a Rust toolchain environment before merging:

```bash
cd atrium-native
cargo fmt --check
cargo clippy --all-targets --all-features -- -D warnings
cargo test
cargo build --release
```

Minecraft 26.3 compatibility remains unverified until Java golden fixtures are captured for random, noise, density, aquifer and complete chunk outputs.
