use super::{DensityNode, DensityOp};

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum DensityError {
    EmptyGraph,
    InvalidRoot,
    InvalidNode,
    InvalidInput,
    CoordinateOverflow,
}

fn gradient(x: f32, y: f32, z: f32, node: &DensityNode) -> Result<f32, DensityError> {
    let coordinate = match node.a {
        0 => x,
        1 => y,
        2 => z,
        _ => return Err(DensityError::InvalidNode),
    };
    let from = node.p0;
    let to = node.p1;
    if from == to {
        return Err(DensityError::InvalidNode);
    }
    let mut t = (coordinate - from) / (to - from);
    t = match node.b {
        0 => t.clamp(0.0, 1.0),
        1 => t.rem_euclid(1.0),
        2 => {
            let r = t.rem_euclid(2.0);
            if r <= 1.0 { r } else { 2.0 - r }
        }
        _ => return Err(DensityError::InvalidNode),
    };
    Ok(node.p2 + (node.p3 - node.p2) * t)
}

fn squeeze(value: f32) -> f32 {
    let clamped = value.clamp(-1.0, 1.0);
    clamped / 2.0 - clamped.powi(3) / 24.0
}

/// Evaluates a topologically ordered density graph up to `root`.
///
/// Every input must refer to a node with a lower index. Nodes after `root`
/// are intentionally ignored because they are not dependencies of the result.
pub fn evaluate(
    nodes: &[DensityNode],
    root: usize,
    x: f32,
    y: f32,
    z: f32,
    values: &mut Vec<f32>,
) -> Result<f32, DensityError> {
    if nodes.is_empty() {
        return Err(DensityError::EmptyGraph);
    }

    if root >= nodes.len() {
        return Err(DensityError::InvalidRoot);
    }

    values.clear();
    values.reserve(root + 1);

    for (index, node) in nodes[..=root].iter().enumerate() {
        let op = match node.op {
            0 => DensityOp::Constant,
            1 => DensityOp::Gradient,
            2 => DensityOp::Add,
            3 => DensityOp::Mul,
            4 => DensityOp::Min,
            5 => DensityOp::Max,
            6 => DensityOp::Abs,
            7 => DensityOp::Square,
            8 => DensityOp::Cube,
            9 => DensityOp::HalfNegative,
            10 => DensityOp::QuarterNegative,
            11 => DensityOp::Squeeze,
            12 => DensityOp::Clamp,
            13 => DensityOp::Negate,
            14 => DensityOp::Sqrt,
            15 => DensityOp::Sub,
            16 => DensityOp::Div,
            17 => DensityOp::Pow,
            18 => DensityOp::Log,
            19 => DensityOp::Sign,
            20 => DensityOp::Floor,
            21 => DensityOp::Round,
            22 => DensityOp::Ceil,
            23 => DensityOp::Truncate,
            24 => DensityOp::DistanceToPoint,
            25 => DensityOp::Reciprocal,
            26 => DensityOp::Lerp,
            27 => DensityOp::RangeChoice,
            _ => return Err(DensityError::InvalidNode),
        };

        let input = |input_index: u32| -> Result<f32, DensityError> {
            let input_index = input_index as usize;

            if input_index >= index {
                return Err(DensityError::InvalidInput);
            }

            Ok(values[input_index])
        };

        let value = match op {
            DensityOp::Constant => node.p0,
            DensityOp::Gradient => gradient(x, y, z, node)?,
            DensityOp::Add => input(node.a)? + input(node.b)?,
            DensityOp::Mul => input(node.a)? * input(node.b)?,
            DensityOp::Min => {
                let a = input(node.a)?;
                let b = input(node.b)?;
                if a.is_nan() || b.is_nan() {
                    f32::NAN
                } else {
                    a.min(b)
                }
            }
            DensityOp::Max => {
                let a = input(node.a)?;
                let b = input(node.b)?;
                if a.is_nan() || b.is_nan() {
                    f32::NAN
                } else {
                    a.max(b)
                }
            }
            DensityOp::Abs => input(node.a)?.abs(),
            DensityOp::Square => input(node.a)?.powi(2),
            DensityOp::Cube => input(node.a)?.powi(3),
            DensityOp::HalfNegative => {
                let value = input(node.a)?;
                if value < 0.0 { value * 0.5 } else { value }
            }
            DensityOp::QuarterNegative => {
                let value = input(node.a)?;
                if value < 0.0 { value * 0.25 } else { value }
            }
            DensityOp::Squeeze => squeeze(input(node.a)?),
            DensityOp::Negate => -input(node.a)?,
            DensityOp::Sqrt => input(node.a)?.sqrt(),
            DensityOp::Sub => input(node.a)? - input(node.b)?,
            DensityOp::Div => input(node.a)? / input(node.b)?,
            DensityOp::Pow => input(node.a)?.powf(input(node.b)?),
            DensityOp::Log => input(node.a)?.ln(),
            DensityOp::Sign => {
                let value = input(node.a)?;
                if value.is_nan() {
                    value
                } else if value > 0.0 {
                    1.0
                } else if value < 0.0 {
                    -1.0
                } else {
                    0.0
                }
            }
            DensityOp::Floor => input(node.a)?.floor(),
            DensityOp::Round => (input(node.a)? + 0.5).floor(),
            DensityOp::Ceil => input(node.a)?.ceil(),
            DensityOp::Truncate => input(node.a)?.trunc(),
            DensityOp::DistanceToPoint => {
                let dx = x - node.p0;
                let dy = y - node.p1;
                let dz = z - node.p2;
                match node.b {
                    0 => (dx * dx + dy * dy + dz * dz).sqrt(),
                    1 => dx * dx + dy * dy + dz * dz,
                    2 => dx.abs() + dy.abs() + dz.abs(),
                    3 => dx.abs().max(dy.abs()).max(dz.abs()),
                    _ => return Err(DensityError::InvalidNode),
                }
            }
            DensityOp::Reciprocal => 1.0 / input(node.a)?,
            DensityOp::Lerp => {
                let alpha = input(node.a)?;
                let first = input(node.b)?;
                let second = input(node.c)?;
                first + alpha * (second - first)
            }
            DensityOp::RangeChoice => {
                if !node.p0.is_finite() || !node.p1.is_finite() || node.p0 > node.p1 {
                    return Err(DensityError::InvalidNode);
                }
                let value = input(node.a)?;
                if value >= node.p0 && value < node.p1 {
                    input(node.b)?
                } else {
                    input(node.c)?
                }
            }
            DensityOp::Clamp => {
                if !node.p0.is_finite() || !node.p1.is_finite() || node.p0 > node.p1 {
                    return Err(DensityError::InvalidNode);
                }

                input(node.a)?.clamp(node.p0, node.p1)
            }
        };

        values.push(value);
    }

    Ok(values[root])
}

pub fn sample_volume(
    nodes: &[DensityNode],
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
    output: &mut [f32],
) -> Result<(), DensityError> {
    let expected_size = size_x
        .checked_mul(size_y)
        .and_then(|v| v.checked_mul(size_z))
        .ok_or(DensityError::InvalidInput)?;

    if output.len() < expected_size {
        return Err(DensityError::InvalidInput);
    }

    if nodes.is_empty() {
        return Err(DensityError::EmptyGraph);
    }

    if root >= nodes.len() {
        return Err(DensityError::InvalidRoot);
    }

    if !step_x
        .checked_mul(
            i32::try_from(size_x.saturating_sub(1))
                .map_err(|_| DensityError::CoordinateOverflow)?,
        )
        .is_some()
        || !step_y
            .checked_mul(
                i32::try_from(size_y.saturating_sub(1))
                    .map_err(|_| DensityError::CoordinateOverflow)?,
            )
            .is_some()
        || !step_z
            .checked_mul(
                i32::try_from(size_z.saturating_sub(1))
                    .map_err(|_| DensityError::CoordinateOverflow)?,
            )
            .is_some()
    {
        return Err(DensityError::CoordinateOverflow);
    }
    let mut values = Vec::with_capacity(root + 1);

    for z in 0..size_z {
        let z_offset = i32::try_from(z)
            .map_err(|_| DensityError::CoordinateOverflow)?
            .checked_mul(step_z)
            .ok_or(DensityError::CoordinateOverflow)?;
        let world_z = origin_z
            .checked_add(z_offset)
            .ok_or(DensityError::CoordinateOverflow)?;

        for x in 0..size_x {
            let x_offset = i32::try_from(x)
                .map_err(|_| DensityError::CoordinateOverflow)?
                .checked_mul(step_x)
                .ok_or(DensityError::CoordinateOverflow)?;
            let world_x = origin_x
                .checked_add(x_offset)
                .ok_or(DensityError::CoordinateOverflow)?;

            for y in 0..size_y {
                let y_offset = i32::try_from(y)
                    .map_err(|_| DensityError::CoordinateOverflow)?
                    .checked_mul(step_y)
                    .ok_or(DensityError::CoordinateOverflow)?;
                let world_y = origin_y
                    .checked_add(y_offset)
                    .ok_or(DensityError::CoordinateOverflow)?;

                let index = (z * size_x + x) * size_y + y;

                output[index] = evaluate(
                    nodes,
                    root,
                    world_x as f32,
                    world_y as f32,
                    world_z as f32,
                    &mut values,
                )?;
            }
        }
    }

    Ok(())
}
