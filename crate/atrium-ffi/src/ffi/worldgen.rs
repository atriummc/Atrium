use atrium_native::world_gen::{
    chunk::{BlockState, Chunk, ChunkError, ChunkPos, HeightmapType},
    settings::DimensionSettings,
};

const OK: i32 = 0;
const NULL: i32 = 1;
const INVALID: i32 = 2;
const OUT_OF_BOUNDS: i32 = 3;

/// Creates an empty native chunk. The returned handle must be destroyed exactly once.
///
/// # Safety
/// `out_chunk` must point to writable storage for one `*mut Chunk`.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn petal_chunk_create(
    chunk_x: i32,
    chunk_z: i32,
    min_y: i32,
    height: u32,
    sea_level: i32,
    out_chunk: *mut *mut Chunk,
) -> i32 {
    super::guard_i32(|| {
        if out_chunk.is_null() {
            return NULL;
        }
        // SAFETY: The caller guarantees writable output storage.
        unsafe {
            out_chunk.write(std::ptr::null_mut());
        }
        let settings = match DimensionSettings::new(min_y, height, sea_level) {
            Ok(v) => v,
            Err(_) => return INVALID,
        };
        let chunk = match Chunk::new(
            ChunkPos {
                x: chunk_x,
                z: chunk_z,
            },
            settings,
        ) {
            Ok(v) => v,
            Err(_) => return INVALID,
        };
        // SAFETY: The caller guarantees a valid writable out pointer.
        unsafe {
            out_chunk.write(Box::into_raw(Box::new(chunk)));
        }
        OK
    })
}

/// Destroys a chunk created by `petal_chunk_create`.
///
/// # Safety
/// `chunk` must be null or a live handle returned by `petal_chunk_create`, not previously destroyed.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn petal_chunk_destroy(chunk: *mut Chunk) {
    super::guard_void(|| {
        if !chunk.is_null() {
            // SAFETY: Ownership is transferred back exactly once by the caller.
            drop(unsafe { Box::from_raw(chunk) });
        }
    });
}

/// Sets a block state using its stable `BlockState` discriminant.
///
/// # Safety
/// `chunk` must be a live handle returned by `petal_chunk_create`.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn petal_chunk_set_block(
    chunk: *mut Chunk,
    x: u8,
    y: i32,
    z: u8,
    block: u16,
) -> i32 {
    super::guard_i32(|| {
        if chunk.is_null() {
            return NULL;
        }
        let Some(state) = block_state(block) else {
            return INVALID;
        };
        // SAFETY: The caller guarantees a live, exclusively accessed chunk handle.
        let chunk = unsafe { &mut *chunk };
        match chunk.set_block(x as usize, y, z as usize, state) {
            Ok(()) => OK,
            Err(ChunkError::OutOfBounds) => OUT_OF_BOUNDS,
            Err(_) => INVALID,
        }
    })
}

/// Reads a block state. Writes zero to `out_block` when the position is invalid.
///
/// # Safety
/// `chunk` must be a live handle and `out_block` must be writable.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn petal_chunk_get_block(
    chunk: *const Chunk,
    x: u8,
    y: i32,
    z: u8,
    out_block: *mut u16,
) -> i32 {
    super::guard_i32(|| {
        if chunk.is_null() || out_block.is_null() {
            return NULL;
        }
        // SAFETY: The caller guarantees a live chunk handle and writable output pointer.
        let chunk = unsafe { &*chunk };
        let Some(block) = chunk.block(x as usize, y, z as usize) else {
            // SAFETY: `out_block` was checked and is caller-provided writable storage.
            unsafe {
                out_block.write(0);
            }
            return OUT_OF_BOUNDS;
        };
        // SAFETY: `out_block` was checked and is caller-provided writable storage.
        unsafe {
            out_block.write(block as u16);
        }
        OK
    })
}

/// Returns the native ABI version. Java bindings should reject unsupported versions.
#[unsafe(no_mangle)]
pub extern "C" fn petal_native_abi_version() -> u32 {
    1
}

/// Sets the biome ID for one horizontal chunk column.
///
/// # Safety
/// `chunk` must be a live, exclusively accessed handle returned by `petal_chunk_create`.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn petal_chunk_set_biome(
    chunk: *mut Chunk,
    x: u8,
    y: i32,
    z: u8,
    biome: u32,
) -> i32 {
    super::guard_i32(|| {
        if chunk.is_null() {
            return NULL;
        }
        // SAFETY: The caller guarantees a live, exclusively accessed chunk handle.
        let chunk = unsafe { &mut *chunk };
        match chunk.set_biome(x as usize, y, z as usize, biome) {
            Ok(()) => OK,
            Err(ChunkError::OutOfBounds) => OUT_OF_BOUNDS,
            Err(_) => INVALID,
        }
    })
}

/// Returns a borrowed pointer to contiguous block-state IDs in Z-X-Y order.
/// The pointer remains valid until the chunk is destroyed; concurrent mutation is forbidden.
///
/// # Safety
/// `chunk` must be a live handle; both output pointers must be writable.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn petal_chunk_block_data(
    chunk: *const Chunk,
    out_data: *mut *const u16,
    out_len: *mut usize,
) -> i32 {
    super::guard_i32(|| {
        if chunk.is_null() || out_data.is_null() || out_len.is_null() {
            return NULL;
        }
        // SAFETY: The caller guarantees a live chunk and valid output storage.
        let chunk = unsafe { &*chunk };
        let data = chunk.blocks();
        let ptr = data.as_ptr().cast::<u16>();
        // SAFETY: Both output pointers were checked and are caller-provided writable storage.
        unsafe {
            out_data.write(ptr);
            out_len.write(data.len());
        }
        OK
    })
}

/// Returns a borrowed pointer to the chunk's 16x16 biome IDs in Z-X order.
/// The pointer remains valid until the chunk is destroyed; concurrent mutation is forbidden.
///
/// # Safety
/// `chunk` must be a live handle; both output pointers must be writable.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn petal_chunk_biome_data(
    chunk: *const Chunk,
    out_data: *mut *const u32,
    out_len: *mut usize,
) -> i32 {
    super::guard_i32(|| {
        if chunk.is_null() || out_data.is_null() || out_len.is_null() {
            return NULL;
        }
        // SAFETY: The caller guarantees a live chunk and valid output storage.
        let chunk = unsafe { &*chunk };
        let data = chunk.biomes();
        // SAFETY: Both output pointers were checked and are caller-provided writable storage.
        unsafe {
            out_data.write(data.as_ptr());
            out_len.write(data.len());
        }
        OK
    })
}

fn block_state(value: u16) -> Option<BlockState> {
    Some(match value {
        0 => BlockState::Air,
        1 => BlockState::Stone,
        2 => BlockState::Water,
        3 => BlockState::Lava,
        4 => BlockState::Bedrock,
        5 => BlockState::Dirt,
        6 => BlockState::GrassBlock,
        7 => BlockState::Sand,
        8 => BlockState::Gravel,
        9 => BlockState::Deepslate,
        _ => return None,
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::ptr;

    #[test]
    fn chunk_ffi_lifecycle_and_block_access() {
        let mut handle: *mut Chunk = ptr::null_mut();
        // SAFETY: `handle` is valid writable storage for the returned opaque pointer.
        assert_eq!(
            unsafe { petal_chunk_create(2, -3, 0, 16, 8, &mut handle) },
            OK
        );
        assert!(!handle.is_null());
        // SAFETY: `handle` is a live handle created above and is exclusively accessed.
        assert_eq!(
            unsafe { petal_chunk_set_block(handle, 1, 4, 2, BlockState::Stone as u16) },
            OK
        );
        let mut block = 0;
        // SAFETY: `handle` is live and `block` is writable.
        assert_eq!(
            unsafe { petal_chunk_get_block(handle, 1, 4, 2, &mut block) },
            OK
        );
        assert_eq!(block, BlockState::Stone as u16);
        // SAFETY: This is the sole destruction of the live handle.
        unsafe {
            petal_chunk_destroy(handle);
        }
    }

    #[test]
    fn ffi_rejects_unknown_block_ids() {
        let mut handle: *mut Chunk = ptr::null_mut();
        // SAFETY: `handle` is valid writable storage.
        assert_eq!(
            unsafe { petal_chunk_create(0, 0, 0, 16, 8, &mut handle) },
            OK
        );
        // SAFETY: `handle` is live and exclusively accessed.
        assert_eq!(
            unsafe { petal_chunk_set_block(handle, 0, 0, 0, u16::MAX) },
            INVALID
        );
        // SAFETY: This is the sole destruction of the live handle.
        unsafe {
            petal_chunk_destroy(handle);
        }
    }
}

/// Reads a biome ID at block coordinates (the stored value is quart-resolution).
///
/// # Safety
/// `chunk` must be live and `out_biome` must point to writable storage.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn petal_chunk_get_biome(
    chunk: *const Chunk,
    x: u8,
    y: i32,
    z: u8,
    out_biome: *mut u32,
) -> i32 {
    super::guard_i32(|| {
        if chunk.is_null() || out_biome.is_null() {
            return NULL;
        }
        // SAFETY: The caller guarantees a live chunk and writable output storage.
        let chunk = unsafe { &*chunk };
        let Some(biome) = chunk.biome(x as usize, y, z as usize) else {
            // SAFETY: `out_biome` was checked and is caller-provided writable storage.
            unsafe {
                out_biome.write(0);
            }
            return OUT_OF_BOUNDS;
        };
        // SAFETY: `out_biome` was checked and is caller-provided writable storage.
        unsafe {
            out_biome.write(biome);
        }
        OK
    })
}

/// Returns a borrowed pointer to the 256-entry heightmap in Z-X order.
///
/// # Safety
/// `chunk` must be live; both output pointers must be writable.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn petal_chunk_heightmap_data(
    chunk: *const Chunk,
    kind: u32,
    out_data: *mut *const i32,
    out_len: *mut usize,
) -> i32 {
    super::guard_i32(|| {
        if chunk.is_null() || out_data.is_null() || out_len.is_null() {
            return NULL;
        }
        let Some(kind) = heightmap_type(kind) else {
            return INVALID;
        };
        // SAFETY: The caller guarantees a live chunk and valid output storage.
        let chunk = unsafe { &*chunk };
        let data = chunk.heightmap_of(kind);
        // SAFETY: Both output pointers were checked and are caller-provided writable storage.
        unsafe {
            out_data.write(data.as_ptr());
            out_len.write(data.len());
        }
        OK
    })
}

/// Writes chunk origin and vertical bounds to caller-owned output values.
///
/// # Safety
/// `chunk` must be live and all output pointers must be writable.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn petal_chunk_metadata(
    chunk: *const Chunk,
    out_chunk_x: *mut i32,
    out_chunk_z: *mut i32,
    out_min_y: *mut i32,
    out_height: *mut u32,
) -> i32 {
    super::guard_i32(|| {
        if chunk.is_null()
            || out_chunk_x.is_null()
            || out_chunk_z.is_null()
            || out_min_y.is_null()
            || out_height.is_null()
        {
            return NULL;
        }
        // SAFETY: The caller guarantees a live chunk and valid output storage.
        let chunk = unsafe { &*chunk };
        // SAFETY: All output pointers were checked and are caller-provided writable storage.
        unsafe {
            out_chunk_x.write(chunk.pos.x);
            out_chunk_z.write(chunk.pos.z);
            out_min_y.write(chunk.min_y);
            out_height.write(chunk.height);
        }
        OK
    })
}

fn heightmap_type(value: u32) -> Option<HeightmapType> {
    Some(match value {
        0 => HeightmapType::WorldSurface,
        1 => HeightmapType::OceanFloor,
        2 => HeightmapType::MotionBlocking,
        3 => HeightmapType::MotionBlockingNoLeaves,
        _ => return None,
    })
}
