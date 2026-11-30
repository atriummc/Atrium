use serde_json::{json, Value};
use std::{
    collections::HashSet,
    env, fs,
    path::{Path, PathBuf},
};
use syn::{FnArg, Item, Meta, ReturnType, Type};

fn main() {
    println!("cargo:rerun-if-changed=.fassionfruit-always-rerun");
    println!("cargo:rerun-if-env-changed=FASSIONFRUIT_METADATA_DIR");

    let sources = [
        "src/ffi/density.rs",
        "src/ffi/worldgen.rs",
        "../atrium-native/src/world_gen/density/graph.rs",
    ];

    println!("cargo:rerun-if-env-changed=FASSIONFRUIT_METADATA_DIR");

    let mut syntax = Vec::new();

    for source in sources {
        println!("cargo:rerun-if-changed={source}");

        let content = fs::read_to_string(source)
            .unwrap_or_else(|error| panic!("Failed to read {source}: {error}"));

        let parsed = syn::parse_file(&content)
            .unwrap_or_else(|error| panic!("Failed to parse {source}: {error}"));

        syntax.push(parsed);
    }

    let structures: HashSet<String> = syntax
        .iter()
        .flat_map(|file| file.items.iter())
        .filter_map(|item| match item {
            Item::Struct(value) if has_repr_c(&value.attrs) => {
                Some(value.ident.to_string())
            }
            _ => None,
        })
        .collect();

    let pointer_width = env::var("CARGO_CFG_TARGET_POINTER_WIDTH")
        .ok()
        .and_then(|value| value.parse::<u32>().ok())
        .unwrap_or(64);

    let mut functions = Vec::new();
    let mut structure_metadata = Vec::new();

    for file in &syntax {
        for item in &file.items {
            match item {
                Item::Fn(function) => {
                    let Some(abi) = &function.sig.abi else {
                        continue;
                    };

                    if abi.name.as_ref().map(|name| name.value()).as_deref() != Some("C")
                        || function.sig.variadic.is_some()
                        || !matches!(function.vis, syn::Visibility::Public(_))
                        || !has_no_mangle(&function.attrs)
                    {
                        continue;
                    }

                    let mut parameters = Vec::new();

                    for argument in &function.sig.inputs {
                        let FnArg::Typed(argument) = argument else {
                            continue;
                        };

                        let syn::Pat::Ident(identifier) = argument.pat.as_ref() else {
                            continue;
                        };

                        let parameter_type = map_type(&argument.ty, &structures, pointer_width)
                            .unwrap_or_else(|| {
                                panic!(
                                    "Unsupported parameter type in {}",
                                    function.sig.ident
                                )
                            });

                        parameters.push(json!({
                            "name": identifier.ident.to_string(),
                            "type": parameter_type
                        }));
                    }

                    let return_type = match &function.sig.output {
                        ReturnType::Default => "void".to_owned(),
                        ReturnType::Type(_, ty) => {
                            map_type(ty, &structures, pointer_width)
                                .unwrap_or_else(|| {
                                    panic!(
                                        "Unsupported return type in {}",
                                        function.sig.ident
                                    )
                                })
                        }
                    };

                    let name = function.sig.ident.to_string();

                    functions.push(json!({
                        "name": name,
                        "symbol": name,
                        "abi": "C",
                        "return": return_type,
                        "parameters": parameters
                    }));
                }

                Item::Struct(value) if has_repr_c(&value.attrs) => {
                    let fields = value.fields.iter().enumerate().map(|(index, field)| {
                        let name = field.ident
                            .as_ref()
                            .map(ToString::to_string)
                            .unwrap_or_else(|| format!("_{index}"));

                        let field_type = map_type(
                            &field.ty,
                            &structures,
                            pointer_width
                        )
                            .unwrap_or_else(|| {
                                panic!(
                                    "Unsupported field type in {}::{name}",
                                    value.ident
                                )
                            });

                        json!({
                            "name": name,
                            "type": field_type
                        })
                    }).collect::<Vec<_>>();

                    structure_metadata.push(json!({
                        "name": value.ident.to_string(),
                        "kind": "struct",
                        "representation": "C",
                        "packed": false,
                        "fields": fields
                    }));
                }

                _ => {}
            }
        }
    }

    let crate_name = std::env::var("CARGO_PKG_NAME")
        .expect("Missing CARGO_PKG_NAME")
        .replace('-', "_");

    let metadata: Value = json!({
        "version": 1,
        "abi": "C",
        "target": env::var("TARGET").unwrap_or_default(),
        "pointerWidth": pointer_width,
        "library": crate_name,
        "functions": functions,
        "structures": structure_metadata
    });

    let output = env::var_os("FASSIONFRUIT_METADATA_DIR")
        .map(PathBuf::from)
        .unwrap_or_else(|| {
            PathBuf::from(env::var_os("OUT_DIR").expect("Missing OUT_DIR"))
        });

    fs::create_dir_all(&output)
        .expect("Failed to create metadata directory");

    let output_file = output.join(format!("{crate_name}.ffm.json"));

    fs::write(
        &output_file,
        serde_json::to_vec_pretty(&metadata).unwrap()
    )
        .unwrap_or_else(|error| {
            panic!("Failed to write {}: {error}", output_file.display())
        });

    println!(
        "cargo:warning=Generated FassionFruit metadata: {} functions, {} structures",
        functions.len(),
        structure_metadata.len()
    );
}

fn has_no_mangle(attributes: &[syn::Attribute]) -> bool {
    attributes.iter().any(|attribute| match &attribute.meta {
        Meta::Path(path) => path.is_ident("no_mangle"),
        Meta::List(list) => {
            list.path.is_ident("no_mangle")
                || list.tokens.to_string().contains("no_mangle")
        }
        _ => false,
    })
}

fn has_repr_c(attributes: &[syn::Attribute]) -> bool {
    attributes.iter().any(|attribute| {
        if !attribute.path().is_ident("repr") {
            return false;
        }

        let Meta::List(list) = &attribute.meta else {
            return false;
        };

        let repr = list.tokens.to_string().replace(' ', "");

        repr.split(',')
            .any(|value| value == "C" || value.starts_with("packed"))
    })
}

fn map_type(
    ty: &Type,
    structures: &HashSet<String>,
    pointer_width: u32,
) -> Option<String> {
    match ty {
        Type::Tuple(tuple) if tuple.elems.is_empty() => {
            Some("void".to_owned())
        }

        Type::Path(path) => {
            let name = path.path.segments.last()?.ident.to_string();

            match name.as_str() {
                "i8" | "u8" => Some("i8".to_owned()),
                "i16" | "u16" => Some("i16".to_owned()),
                "i32" | "u32" => Some("i32".to_owned()),
                "i64" | "u64" => Some("i64".to_owned()),
                "f32" => Some("f32".to_owned()),
                "f64" => Some("f64".to_owned()),
                "usize" => match pointer_width {
                    32 => Some("i32".to_owned()),
                    64 => Some("i64".to_owned()),
                    _ => None,
                },
                "isize" => match pointer_width {
                    32 => Some("i32".to_owned()),
                    64 => Some("i64".to_owned()),
                    _ => None,
                },
                _ if structures.contains(&name) => {
                    Some(format!("struct:{name}"))
                }
                _ => None,
            }
        }

        Type::Ptr(pointer) => {
            let pointee = map_type(
                &pointer.elem,
                structures,
                pointer_width,
            )
                .unwrap_or_else(|| "opaque".to_owned());

            Some(format!("pointer<{pointee}>"))
        }

        Type::Reference(reference) => {
            let pointee = map_type(
                &reference.elem,
                structures,
                pointer_width,
            )
                .unwrap_or_else(|| "opaque".to_owned());

            Some(format!("pointer<{pointee}>"))
        }

        _ => None,
    }
}
