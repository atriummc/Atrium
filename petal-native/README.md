# petal-native

Rust-native world-generation primitives for PetalMC.

The crate currently contains low-level noise/random implementations, density-function evaluation, a configurable biome/climate sampler, a prototype noise router, aquifer and carver primitives, chunk storage, a terrain-generation facade, and a C ABI intended for Java FFM integration.

## Target version

Minecraft Java Edition 26.3. The implementation tracks the 26.3 data-model changes, but full behavioral compatibility is not yet established. See [IMPLEMENTATION_STATUS.md](IMPLEMENTATION_STATUS.md) for the subsystem audit and known gaps.

## Build and test

```bash
cargo fmt --check
cargo clippy --all-targets --all-features -- -D warnings
cargo test
cargo build --release
```

## C ABI

The public header is `include/petal_native.h`. Check `petal_native_abi_version()` before using the API. Handles returned by `petal_chunk_create` must be destroyed exactly once with `petal_chunk_destroy`.

The FFI is currently a prototype. Java FFM integration and full server chunk lifecycle integration remain future work.
