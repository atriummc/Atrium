use super::{DensityBuffer, DensityVolume};
use crate::world_gen::noise::Noise;
use std::sync::Arc;

pub trait DensitySampler: Send + Sync {
    fn sample_density(&self, x: i32, y: i32, z: i32) -> f32;
}

impl<T: Noise + ?Sized> DensitySampler for T {
    fn sample_density(&self, x: i32, y: i32, z: i32) -> f32 {
        self.get3(
            f64::from(x as f32),
            f64::from(y as f32),
            f64::from(z as f32),
        )
    }
}

#[derive(Clone, Copy, Debug)]
pub enum UnaryOp {
    Abs,
    Square,
    Cube,
    Sqrt,
    HalfNegative,
    QuarterNegative,
    Reciprocal,
    Negate,
    Squeeze,
    Floor,
    Round,
    Ceil,
    Truncate,
    Log,
    Sign,
}

#[derive(Clone, Copy, Debug)]
pub enum CoordinateAxis {
    X,
    Y,
    Z,
}

#[derive(Clone, Copy, Debug)]
pub enum DistanceMetric {
    Euclidean,
    EuclideanSquared,
    Manhattan,
    Chebyshev,
}

#[derive(Clone, Copy, Debug)]
pub enum GradientTiling {
    ClampToEdge,
    Repeat,
    MirroredRepeat,
}

#[derive(Clone, Copy, Debug)]
pub enum BinaryOp {
    Add,
    Sub,
    Mul,
    Div,
    Min,
    Max,
    Pow,
}

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct SplinePoint {
    pub location: f32,
    pub value: f32,
    pub derivative: f32,
}

#[derive(Clone)]
pub enum DensityFunction {
    Constant(f32),

    Coordinate {
        axis: CoordinateAxis,
        scale: f32,
        offset: f32,
    },

    Noise {
        noise: Arc<dyn Noise>,
        shift_x: Box<Self>,
        shift_y: Box<Self>,
        shift_z: Box<Self>,
    },

    Slice {
        axis: CoordinateAxis,
        coordinate: i32,
        input: Box<Self>,
    },

    DistanceToPoint {
        point: [i32; 3],
        metric: DistanceMetric,
    },

    Spline {
        input: Box<Self>,
        points: Vec<SplinePoint>,
    },

    Interpolated {
        input: Box<Self>,
        cell_size_xz: u32,
        cell_size_y: u32,
    },

    YClampedGradient {
        from_y: i32,
        to_y: i32,
        from_value: f32,
        to_value: f32,
    },

    Gradient {
        axis: CoordinateAxis,
        tiling: GradientTiling,
        from: i32,
        to: i32,
        from_value: f32,
        to_value: f32,
    },

    RangeChoice {
        input: Box<Self>,
        min: f32,
        max: f32,
        when_in_range: Box<Self>,
        when_out_of_range: Box<Self>,
    },

    Unary {
        op: UnaryOp,
        input: Box<Self>,
    },

    Binary {
        op: BinaryOp,
        left: Box<Self>,
        right: Box<Self>,
    },

    Clamp {
        input: Box<Self>,
        min: f32,
        max: f32,
    },

    Lerp {
        alpha: Box<Self>,
        first: Box<Self>,
        second: Box<Self>,
    },
}

impl DensityFunction {
    pub fn sample(&self, x: i32, y: i32, z: i32) -> f32 {
        match self {
            Self::Constant(value) => *value,
            Self::Coordinate {
                axis,
                scale,
                offset,
            } => {
                let coordinate = match axis {
                    CoordinateAxis::X => x,
                    CoordinateAxis::Y => y,
                    CoordinateAxis::Z => z,
                };
                coordinate as f32 * *scale + *offset
            }
            Self::Noise {
                noise,
                shift_x,
                shift_y,
                shift_z,
            } => {
                let sx = shift_x.sample(x, y, z);
                let sy = shift_y.sample(x, y, z);
                let sz = shift_z.sample(x, y, z);
                noise.get3(
                    f64::from(x as f32 + sx),
                    f64::from(y as f32 + sy),
                    f64::from(z as f32 + sz),
                )
            }
            Self::Slice {
                axis,
                coordinate,
                input,
            } => match axis {
                CoordinateAxis::X => input.sample(*coordinate, y, z),
                CoordinateAxis::Y => input.sample(x, *coordinate, z),
                CoordinateAxis::Z => input.sample(x, y, *coordinate),
            },
            Self::DistanceToPoint { point, metric } => {
                let dx = x as f32 - point[0] as f32;
                let dy = y as f32 - point[1] as f32;
                let dz = z as f32 - point[2] as f32;
                match metric {
                    DistanceMetric::Euclidean => (dx * dx + dy * dy + dz * dz).sqrt(),
                    DistanceMetric::EuclideanSquared => dx * dx + dy * dy + dz * dz,
                    DistanceMetric::Manhattan => dx.abs() + dy.abs() + dz.abs(),
                    DistanceMetric::Chebyshev => dx.abs().max(dy.abs()).max(dz.abs()),
                }
            }
            Self::Spline { input, points } => sample_spline(input.sample(x, y, z), points),
            Self::Interpolated {
                input,
                cell_size_xz,
                cell_size_y,
            } => {
                if *cell_size_xz == 0
                    || *cell_size_y == 0
                    || *cell_size_xz > i32::MAX as u32
                    || *cell_size_y > i32::MAX as u32
                {
                    f32::NAN
                } else {
                    sample_interpolated(input, x, y, z, *cell_size_xz as i32, *cell_size_y as i32)
                }
            }
            Self::Gradient {
                axis,
                tiling,
                from,
                to,
                from_value,
                to_value,
            } => {
                if from == to {
                    f32::NAN
                } else {
                    let coordinate = match axis {
                        CoordinateAxis::X => x,
                        CoordinateAxis::Y => y,
                        CoordinateAxis::Z => z,
                    };
                    let mut alpha =
                        (coordinate as f32 - *from as f32) / (*to as f32 - *from as f32);
                    alpha = match tiling {
                        GradientTiling::ClampToEdge => alpha.clamp(0.0, 1.0),
                        GradientTiling::Repeat => alpha.rem_euclid(1.0),
                        GradientTiling::MirroredRepeat => {
                            let r = alpha.rem_euclid(2.0);
                            if r <= 1.0 { r } else { 2.0 - r }
                        }
                    };
                    *from_value + alpha * (*to_value - *from_value)
                }
            }
            Self::YClampedGradient {
                from_y,
                to_y,
                from_value,
                to_value,
            } => {
                if from_y == to_y {
                    f32::NAN
                } else {
                    let denominator = *to_y as f32 - *from_y as f32;
                    let alpha = ((y as f32 - *from_y as f32) / denominator).clamp(0.0, 1.0);
                    *from_value + alpha * (*to_value - *from_value)
                }
            }
            Self::RangeChoice {
                input,
                min,
                max,
                when_in_range,
                when_out_of_range,
            } => {
                let value = input.sample(x, y, z);
                if value >= *min && value < *max {
                    when_in_range.sample(x, y, z)
                } else {
                    when_out_of_range.sample(x, y, z)
                }
            }

            Self::Unary { op, input } => {
                let value = input.sample(x, y, z);

                match op {
                    UnaryOp::Abs => value.abs(),
                    UnaryOp::Square => value * value,
                    UnaryOp::Cube => value * value * value,
                    UnaryOp::Sqrt => value.sqrt(),
                    UnaryOp::HalfNegative => {
                        if value < 0.0 {
                            value * 0.5
                        } else {
                            value
                        }
                    }
                    UnaryOp::QuarterNegative => {
                        if value < 0.0 {
                            value * 0.25
                        } else {
                            value
                        }
                    }
                    UnaryOp::Reciprocal => 1.0 / value,
                    UnaryOp::Negate => -value,
                    UnaryOp::Squeeze => {
                        let value = value.clamp(-1.0, 1.0);
                        value / 2.0 - value.powi(3) / 24.0
                    }
                    UnaryOp::Floor => value.floor(),
                    UnaryOp::Round => (value + 0.5).floor(),
                    UnaryOp::Ceil => value.ceil(),
                    UnaryOp::Truncate => value.trunc(),
                    UnaryOp::Log => value.ln(),
                    UnaryOp::Sign => {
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
                }
            }

            Self::Binary { op, left, right } => {
                let a = left.sample(x, y, z);
                let b = right.sample(x, y, z);

                match op {
                    BinaryOp::Add => a + b,
                    BinaryOp::Sub => a - b,
                    BinaryOp::Mul => a * b,
                    BinaryOp::Div => a / b,
                    BinaryOp::Min => {
                        if a.is_nan() || b.is_nan() {
                            f32::NAN
                        } else {
                            a.min(b)
                        }
                    }
                    BinaryOp::Max => {
                        if a.is_nan() || b.is_nan() {
                            f32::NAN
                        } else {
                            a.max(b)
                        }
                    }
                    BinaryOp::Pow => a.powf(b),
                }
            }

            Self::Clamp { input, min, max } => {
                if min > max || !min.is_finite() || !max.is_finite() {
                    f32::NAN
                } else {
                    input.sample(x, y, z).clamp(*min, *max)
                }
            }

            Self::Lerp {
                alpha,
                first,
                second,
            } => {
                let alpha = alpha.sample(x, y, z);
                let first = first.sample(x, y, z);
                let second = second.sample(x, y, z);

                first + alpha * (second - first)
            }
        }
    }

    pub fn sample_volume(&self, volume: &DensityVolume, output: &mut DensityBuffer) {
        let Some(required) = volume.try_len() else {
            return;
        };

        if output.values.len() != required {
            output.resize(required);
        }

        for z in 0..volume.size_z {
            let block_z = volume.block_z(z);

            for x in 0..volume.size_x {
                let block_x = volume.block_x(x);
                let base_index = volume.index(x, 0, z);

                for y in 0..volume.size_y {
                    let block_y = volume.block_y(y);

                    output.set(base_index + y, self.sample(block_x, block_y, block_z));
                }
            }
        }
    }
}

fn sample_spline(value: f32, points: &[SplinePoint]) -> f32 {
    if value.is_nan() {
        return f32::NAN;
    }
    if points.is_empty()
        || points
            .iter()
            .any(|p| !p.location.is_finite() || !p.value.is_finite() || !p.derivative.is_finite())
        || points.windows(2).any(|w| w[0].location >= w[1].location)
    {
        return f32::NAN;
    }
    if points.len() == 1 {
        return points[0].value + (value - points[0].location) * points[0].derivative;
    }
    if value <= points[0].location {
        return points[0].value + (value - points[0].location) * points[0].derivative;
    }
    let last = points[points.len() - 1];
    if value >= last.location {
        return last.value + (value - last.location) * last.derivative;
    }
    let upper = points.partition_point(|point| point.location < value);
    let a = points[upper - 1];
    let b = points[upper];
    let span = b.location - a.location;
    if span <= 0.0 {
        return f32::NAN;
    }
    let t = (value - a.location) / span;
    let t2 = t * t;
    let t3 = t2 * t;
    (2.0 * t3 - 3.0 * t2 + 1.0) * a.value
        + (t3 - 2.0 * t2 + t) * span * a.derivative
        + (-2.0 * t3 + 3.0 * t2) * b.value
        + (t3 - t2) * span * b.derivative
}

fn sample_interpolated(
    input: &DensityFunction,
    x: i32,
    y: i32,
    z: i32,
    cell_xz: i32,
    cell_y: i32,
) -> f32 {
    let x0 = x.saturating_sub(x.rem_euclid(cell_xz));
    let y0 = y.saturating_sub(y.rem_euclid(cell_y));
    let z0 = z.saturating_sub(z.rem_euclid(cell_xz));
    let tx = x.saturating_sub(x0) as f32 / cell_xz as f32;
    let ty = y.saturating_sub(y0) as f32 / cell_y as f32;
    let tz = z.saturating_sub(z0) as f32 / cell_xz as f32;
    let x1 = x0.saturating_add(cell_xz);
    let y1 = y0.saturating_add(cell_y);
    let z1 = z0.saturating_add(cell_xz);
    let c000 = input.sample(x0, y0, z0);
    let c100 = input.sample(x1, y0, z0);
    let c010 = input.sample(x0, y1, z0);
    let c110 = input.sample(x1, y1, z0);
    let c001 = input.sample(x0, y0, z1);
    let c101 = input.sample(x1, y0, z1);
    let c011 = input.sample(x0, y1, z1);
    let c111 = input.sample(x1, y1, z1);
    let lerp = |a: f32, b: f32, t: f32| a + t * (b - a);
    let x00 = lerp(c000, c100, tx);
    let x10 = lerp(c010, c110, tx);
    let x01 = lerp(c001, c101, tx);
    let x11 = lerp(c011, c111, tx);
    lerp(lerp(x00, x10, ty), lerp(x01, x11, ty), tz)
}

impl DensitySampler for DensityFunction {
    fn sample_density(&self, x: i32, y: i32, z: i32) -> f32 {
        self.sample(x, y, z)
    }
}
