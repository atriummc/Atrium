pub mod buffer;
pub mod evaluator;
pub mod function;
pub mod graph;
pub mod volume;

pub use buffer::*;
pub use evaluator::*;
pub use function::*;
pub use graph::*;
pub use volume::*;

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn evaluates_addition() {
        let nodes = [
            DensityNode::constant(10.0),
            DensityNode::constant(20.0),
            DensityNode {
                op: DensityOp::Add as u32,
                a: 0,
                b: 1,
                c: 0,
                p0: 0.0,
                p1: 0.0,
                p2: 0.0,
                p3: 0.0,
            },
        ];

        let mut values = Vec::new();

        let result = evaluator::evaluate(&nodes, 2, 0.0, 0.0, 0.0, &mut values).unwrap();

        assert_eq!(result, 30.0);
    }

    #[test]
    fn samples_volume_in_z_x_y_order() {
        let nodes = [DensityNode {
            op: DensityOp::Gradient as u32,
            a: 1,
            b: 0,
            c: 0,
            p0: 0.0,
            p1: 2.0,
            p2: 0.0,
            p3: 2.0,
        }];

        let mut output = [0.0; 8];

        evaluator::sample_volume(&nodes, 0, 0, 0, 0, 2, 2, 2, 1, 1, 1, &mut output).unwrap();

        assert_eq!(output, [0.0, 1.0, 0.0, 1.0, 0.0, 1.0, 0.0, 1.0,]);
    }
}

#[cfg(test)]
mod evaluator_regression_tests {
    use super::*;

    fn node(op: DensityOp, a: u32, b: u32, p0: f32, p1: f32) -> DensityNode {
        DensityNode {
            op: op as u32,
            a,
            b,
            c: 0,
            p0,
            p1,
            p2: 0.0,
            p3: 0.0,
        }
    }

    #[test]
    fn ignores_nodes_after_requested_root() {
        let nodes = [
            DensityNode::constant(7.0),
            node(DensityOp::Add, 99, 99, 0.0, 0.0),
        ];
        let mut values = Vec::new();

        assert_eq!(evaluate(&nodes, 0, 0.0, 0.0, 0.0, &mut values), Ok(7.0));
    }

    #[test]
    fn rejects_forward_or_out_of_range_dependencies() {
        let nodes = [
            DensityNode::constant(1.0),
            node(DensityOp::Add, 0, 2, 0.0, 0.0),
            DensityNode::constant(2.0),
        ];
        let mut values = Vec::new();

        assert_eq!(
            evaluate(&nodes, 1, 0.0, 0.0, 0.0, &mut values),
            Err(DensityError::InvalidInput)
        );
    }

    #[test]
    fn rejects_invalid_clamp_bounds_without_panicking() {
        let nodes = [
            DensityNode::constant(1.0),
            node(DensityOp::Clamp, 0, 0, 2.0, 1.0),
        ];
        let mut values = Vec::new();

        assert_eq!(
            evaluate(&nodes, 1, 0.0, 0.0, 0.0, &mut values),
            Err(DensityError::InvalidNode)
        );
    }

    #[test]
    fn rejects_coordinate_overflow() {
        let nodes = [DensityNode::constant(1.0)];
        let mut output = [0.0; 2];

        assert_eq!(
            sample_volume(&nodes, 0, i32::MAX, 0, 0, 2, 1, 1, 1, 1, 1, &mut output,),
            Err(DensityError::CoordinateOverflow)
        );
    }
}

#[cfg(test)]
mod function_tests {
    use super::*;

    #[test]
    fn coordinate_and_gradient_functions_sample_world_coordinates() {
        let x = DensityFunction::Coordinate {
            axis: CoordinateAxis::X,
            scale: 0.5,
            offset: 2.0,
        };
        assert_eq!(x.sample(10, 0, 0), 7.0);
        let gradient = DensityFunction::YClampedGradient {
            from_y: 0,
            to_y: 10,
            from_value: -1.0,
            to_value: 1.0,
        };
        assert_eq!(gradient.sample(0, 5, 0), 0.0);
    }

    #[test]
    fn range_choice_selects_branch_without_evaluating_other_branch() {
        let function = DensityFunction::RangeChoice {
            input: Box::new(DensityFunction::Constant(0.5)),
            min: 0.0,
            max: 1.0,
            when_in_range: Box::new(DensityFunction::Constant(12.0)),
            when_out_of_range: Box::new(DensityFunction::Constant(-12.0)),
        };
        assert_eq!(function.sample(0, 0, 0), 12.0);
    }
}

#[cfg(test)]
mod minecraft_263_density_tests {
    use super::*;

    #[test]
    fn evaluates_single_precision_pow_log_and_rounding_operators() {
        let nodes = [
            DensityNode::constant(2.0),
            DensityNode::constant(3.0),
            DensityNode {
                op: DensityOp::Pow as u32,
                a: 0,
                b: 1,
                c: 0,
                p0: 0.0,
                p1: 0.0,
                p2: 0.0,
                p3: 0.0,
            },
            DensityNode {
                op: DensityOp::Log as u32,
                a: 2,
                b: 0,
                c: 0,
                p0: 0.0,
                p1: 0.0,
                p2: 0.0,
                p3: 0.0,
            },
            DensityNode {
                op: DensityOp::Round as u32,
                a: 3,
                b: 0,
                c: 0,
                p0: 0.0,
                p1: 0.0,
                p2: 0.0,
                p3: 0.0,
            },
        ];
        let mut values = Vec::new();
        let result = evaluate(&nodes, 4, 0.0, 0.0, 0.0, &mut values).unwrap();
        assert_eq!(result, 2.0);
        assert_eq!(std::mem::size_of::<DensityNode>(), 32);
    }

    #[test]
    fn gradient_supports_axis_and_mirrored_repeat() {
        let nodes = [DensityNode {
            op: DensityOp::Gradient as u32,
            a: 0,
            b: 2,
            c: 0,
            p0: 0.0,
            p1: 10.0,
            p2: 0.0,
            p3: 1.0,
        }];
        let mut values = Vec::new();
        assert_eq!(evaluate(&nodes, 0, 15.0, 0.0, 0.0, &mut values), Ok(0.5));
    }

    #[test]
    fn distance_to_point_supports_multiple_metrics() {
        let nodes = [DensityNode {
            op: DensityOp::DistanceToPoint as u32,
            a: 0,
            b: 2,
            c: 0,
            p0: 1.0,
            p1: 2.0,
            p2: 3.0,
            p3: 0.0,
        }];
        let mut values = Vec::new();
        assert_eq!(evaluate(&nodes, 0, 4.0, 6.0, 8.0, &mut values), Ok(12.0));
    }
}

#[cfg(test)]
mod advanced_function_tests {
    use super::*;

    #[test]
    fn spline_uses_hermite_interpolation() {
        let function = DensityFunction::Spline {
            input: Box::new(DensityFunction::Coordinate {
                axis: CoordinateAxis::X,
                scale: 1.0,
                offset: 0.0,
            }),
            points: vec![
                SplinePoint {
                    location: 0.0,
                    value: 0.0,
                    derivative: 1.0,
                },
                SplinePoint {
                    location: 10.0,
                    value: 10.0,
                    derivative: 1.0,
                },
            ],
        };
        assert!((function.sample(5, 0, 0) - 5.0).abs() < 0.0001);
    }

    #[test]
    fn interpolated_function_uses_trilinear_cell_sampling() {
        let function = DensityFunction::Interpolated {
            input: Box::new(DensityFunction::Coordinate {
                axis: CoordinateAxis::X,
                scale: 1.0,
                offset: 0.0,
            }),
            cell_size_xz: 4,
            cell_size_y: 4,
        };
        assert_eq!(function.sample(2, 2, 2), 2.0);
    }

    #[test]
    fn slice_samples_fixed_axis_coordinate() {
        let function = DensityFunction::Slice {
            axis: CoordinateAxis::Y,
            coordinate: 12,
            input: Box::new(DensityFunction::Coordinate {
                axis: CoordinateAxis::Y,
                scale: 1.0,
                offset: 0.0,
            }),
        };
        assert_eq!(function.sample(1, 2, 3), 12.0);
    }
}

#[cfg(test)]
mod graph_branch_tests {
    use super::*;

    #[test]
    fn graph_lerp_uses_three_prior_nodes() {
        let nodes = [
            DensityNode::constant(0.25),
            DensityNode::constant(4.0),
            DensityNode::constant(8.0),
            DensityNode {
                op: DensityOp::Lerp as u32,
                a: 0,
                b: 1,
                c: 2,
                p0: 0.0,
                p1: 0.0,
                p2: 0.0,
                p3: 0.0,
            },
        ];
        let mut values = Vec::new();
        assert_eq!(evaluate(&nodes, 3, 0.0, 0.0, 0.0, &mut values), Ok(5.0));
    }

    #[test]
    fn graph_range_choice_selects_the_matching_branch() {
        let nodes = [
            DensityNode::constant(0.5),
            DensityNode::constant(12.0),
            DensityNode::constant(-12.0),
            DensityNode {
                op: DensityOp::RangeChoice as u32,
                a: 0,
                b: 1,
                c: 2,
                p0: 0.0,
                p1: 1.0,
                p2: 0.0,
                p3: 0.0,
            },
        ];
        let mut values = Vec::new();
        assert_eq!(evaluate(&nodes, 3, 0.0, 0.0, 0.0, &mut values), Ok(12.0));
    }
}
