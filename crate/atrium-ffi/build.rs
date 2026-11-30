use serde_json::json;
use std::{env, fs, path::PathBuf};

fn main() {
    println!("cargo:rerun-if-env-changed=FASSIONFRUIT_METADATA_DIR");
    let output = env::var_os("FASSIONFRUIT_METADATA_DIR")
        .map(PathBuf::from)
        .or_else(|| {
            env::var_os("CARGO_TARGET_DIR")
                .map(|dir| PathBuf::from(dir).parent().unwrap().join("native"))
        })
        .unwrap_or_else(|| PathBuf::from(env::var_os("OUT_DIR").unwrap_or_default()));
    fs::create_dir_all(&output).unwrap();
    let metadata = json!({
        "version": 1,
        "abi": "C",
        "target": env::var("TARGET").unwrap_or_default(),
        "pointerWidth": env::var("CARGO_CFG_TARGET_POINTER_WIDTH").ok().and_then(|v| v.parse::<u32>().ok()).unwrap_or(0),
        "library": env::var("CARGO_CRATE_NAME").unwrap_or_else(|_| "atrium_native".to_owned()),
        "functions": [
            {"name":"petal_native_abi_version","symbol":"petal_native_abi_version","abi":"C","return":"u32","parameters":[]},
            {"name":"petal_chunk_create","symbol":"petal_chunk_create","abi":"C","return":"i32","parameters":[
                {"name":"chunk_x","type":"i32"},{"name":"chunk_z","type":"i32"},
                {"name":"min_y","type":"i32"},{"name":"height","type":"u32"},
                {"name":"sea_level","type":"i32"},{"name":"out_chunk","type":"pointer"}
            ]},
            {"name":"petal_chunk_destroy","symbol":"petal_chunk_destroy","abi":"C","return":"void","parameters":[{"name":"chunk","type":"pointer"}]},
            {"name":"petal_chunk_set_block","symbol":"petal_chunk_set_block","abi":"C","return":"i32","parameters":[
                {"name":"chunk","type":"pointer"},{"name":"x","type":"u8"},{"name":"y","type":"i32"},
                {"name":"z","type":"u8"},{"name":"block","type":"u16"}
            ]},
            {"name":"petal_chunk_get_block","symbol":"petal_chunk_get_block","abi":"C","return":"i32","parameters":[
                {"name":"chunk","type":"pointer"},{"name":"x","type":"u8"},{"name":"y","type":"i32"},
                {"name":"z","type":"u8"},{"name":"out_block","type":"pointer"}
            ]}
        ],
        "structures": []
    });
    fs::write(
        output.join("atrium_native.ffm.json"),
        serde_json::to_vec_pretty(&metadata).unwrap(),
    )
    .unwrap();
}
