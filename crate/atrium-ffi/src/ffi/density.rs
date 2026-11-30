use atrium_native::world_gen::density::{DensityError, DensityNode, sample_volume};
use std::slice;

const SUCCESS: i32 = 0;
const NULL_POINTER: i32 = 1;
const INVALID_ARGUMENT: i32 = 2;
const EVALUATION_FAILED: i32 = 3;

/// Samples a topologically ordered density graph into a Z-X-Y ordered buffer.
///
/// # Safety
///
/// `nodes` must point to `node_count` initialized `DensityNode` values and
/// `output` must point to `output_len` writable `f32` values. Both allocations
/// must remain valid for the duration of this call and must not alias in a way
/// that violates Rust's shared/mutable reference rules. The caller is
/// responsible for passing lengths that match the actual allocations.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn petal_density_sample(
    nodes: *const DensityNode,
    node_count: usize,
    root: usize,
    origin_x: i32,
    origin_y: i32,
    origin_z: i32,
    size_x: usize,
    size_y: usize,
    size_z: usize,
    step_x: i32,
    step_y: i32,
    step_z: i32,
    output: *mut f32,
    output_len: usize,
) -> i32 {
    super::guard_i32(|| {
        if nodes.is_null() || output.is_null() {
            return NULL_POINTER;
        }

        if node_count == 0
            || root >= node_count
            || node_count > isize::MAX as usize / std::mem::size_of::<DensityNode>()
            || output_len > isize::MAX as usize / std::mem::size_of::<f32>()
        {
            return INVALID_ARGUMENT;
        }

        let Some(volume_size) = size_x
            .checked_mul(size_y)
            .and_then(|v| v.checked_mul(size_z))
        else {
            return INVALID_ARGUMENT;
        };

        if output_len < volume_size
            || volume_size > isize::MAX as usize / std::mem::size_of::<f32>()
        {
            return INVALID_ARGUMENT;
        }

        // SAFETY: The caller guarantees both pointers refer to allocations of
        // the lengths supplied above. Null pointers have already been rejected.
        let nodes = unsafe { slice::from_raw_parts(nodes, node_count) };
        // SAFETY: Same caller contract; output is required to be writable.
        let output = unsafe { slice::from_raw_parts_mut(output, output_len) };

        match sample_volume(
            nodes, root, origin_x, origin_y, origin_z, size_x, size_y, size_z, step_x, step_y,
            step_z, output,
        ) {
            Ok(()) => SUCCESS,
            Err(
                DensityError::EmptyGraph
                | DensityError::InvalidRoot
                | DensityError::InvalidInput
                | DensityError::CoordinateOverflow,
            ) => INVALID_ARGUMENT,
            Err(DensityError::InvalidNode) => EVALUATION_FAILED,
        }
    })
}
