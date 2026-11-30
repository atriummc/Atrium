pub mod density;
pub mod worldgen;

use std::panic::{AssertUnwindSafe, catch_unwind};

const INTERNAL_ERROR: i32 = 4;

pub(crate) fn guard_i32(operation: impl FnOnce() -> i32) -> i32 {
    catch_unwind(AssertUnwindSafe(operation)).unwrap_or(INTERNAL_ERROR)
}

pub(crate) fn guard_void(operation: impl FnOnce()) {
    let _ = catch_unwind(AssertUnwindSafe(operation));
}
