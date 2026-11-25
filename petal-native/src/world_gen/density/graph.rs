#[repr(u32)]
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum DensityOp {
    Constant = 0,
    Gradient = 1,

    Add = 2,
    Mul = 3,
    Min = 4,
    Max = 5,

    Abs = 6,
    Square = 7,
    Cube = 8,
    HalfNegative = 9,
    QuarterNegative = 10,
    Squeeze = 11,

    Clamp = 12,
    Negate = 13,
    Sqrt = 14,
    Sub = 15,
    Div = 16,
    Pow = 17,
    Log = 18,
    Sign = 19,
    Floor = 20,
    Round = 21,
    Ceil = 22,
    Truncate = 23,
    DistanceToPoint = 24,
    Reciprocal = 25,
    Lerp = 26,
    RangeChoice = 27,
}

#[repr(C)]
#[derive(Clone, Copy, Debug)]
pub struct DensityNode {
    pub op: u32,

    pub a: u32,
    pub b: u32,
    pub c: u32,

    pub p0: f32,
    pub p1: f32,
    pub p2: f32,
    pub p3: f32,
}

impl DensityNode {
    pub fn constant(value: f32) -> Self {
        Self {
            op: DensityOp::Constant as u32,
            a: 0,
            b: 0,
            c: 0,
            p0: value,
            p1: 0.0,
            p2: 0.0,
            p3: 0.0,
        }
    }
}
