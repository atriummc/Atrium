#ifndef ATRIUM_NATIVE_H
#define ATRIUM_NATIVE_H

#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct PetalChunk PetalChunk;

enum PetalNativeStatus {
    PETAL_STATUS_OK = 0,
    PETAL_STATUS_NULL_POINTER = 1,
    PETAL_STATUS_INVALID_ARGUMENT = 2,
    PETAL_STATUS_OUT_OF_BOUNDS = 3,
    PETAL_STATUS_INTERNAL_ERROR = 4
};

enum PetalHeightmapType {
    PETAL_HEIGHTMAP_WORLD_SURFACE = 0,
    PETAL_HEIGHTMAP_OCEAN_FLOOR = 1,
    PETAL_HEIGHTMAP_MOTION_BLOCKING = 2,
    PETAL_HEIGHTMAP_MOTION_BLOCKING_NO_LEAVES = 3
};

enum PetalBlockState {
    PETAL_BLOCK_AIR = 0,
    PETAL_BLOCK_STONE = 1,
    PETAL_BLOCK_WATER = 2,
    PETAL_BLOCK_LAVA = 3,
    PETAL_BLOCK_BEDROCK = 4,
    PETAL_BLOCK_DIRT = 5,
    PETAL_BLOCK_GRASS_BLOCK = 6,
    PETAL_BLOCK_SAND = 7,
    PETAL_BLOCK_GRAVEL = 8,
    PETAL_BLOCK_DEEPSLATE = 9
};

uint32_t petal_native_abi_version(void);
int32_t petal_chunk_create(int32_t chunk_x, int32_t chunk_z, int32_t min_y,
                           uint32_t height, int32_t sea_level,
                           PetalChunk **out_chunk);
void petal_chunk_destroy(PetalChunk *chunk);
int32_t petal_chunk_set_block(PetalChunk *chunk, uint8_t x, int32_t y,
                              uint8_t z, uint16_t block);
int32_t petal_chunk_get_block(const PetalChunk *chunk, uint8_t x, int32_t y,
                              uint8_t z, uint16_t *out_block);
int32_t petal_chunk_set_biome(PetalChunk *chunk, uint8_t x, int32_t y,
                              uint8_t z, uint32_t biome);
int32_t petal_chunk_get_biome(const PetalChunk *chunk, uint8_t x, int32_t y,
                              uint8_t z, uint32_t *out_biome);
int32_t petal_chunk_block_data(const PetalChunk *chunk,
                               const uint16_t **out_data, size_t *out_len);
/* Biome IDs are stored at 4x4x4 quart resolution in Z-Y-X order. */
int32_t petal_chunk_biome_data(const PetalChunk *chunk,
                               const uint32_t **out_data, size_t *out_len);
int32_t petal_chunk_heightmap_data(const PetalChunk *chunk, uint32_t kind,
                                   const int32_t **out_data, size_t *out_len);
int32_t petal_chunk_metadata(const PetalChunk *chunk, int32_t *out_chunk_x,
                             int32_t *out_chunk_z, int32_t *out_min_y,
                             uint32_t *out_height);

/* Density graph ABI. DensityNode must match #[repr(C)] in Rust.
 * op: 0 constant, 1 gradient, 2 add, 3 mul, 4 min, 5 max,
 * 6 abs, 7 square, 8 cube, 9 half_negative, 10 quarter_negative,
 * 11 squeeze, 12 clamp, 13 negate, 14 sqrt, 15 sub, 16 div,
 * 17 pow, 18 log, 19 sign, 20 floor, 21 round, 22 ceil,
 * 23 truncate, 24 distance_to_point, 25 reciprocal, 26 lerp,
 * 27 range_choice. For gradient: a=axis (0 X, 1 Y, 2 Z),
 * b=tiling (0 clamp, 1 repeat, 2 mirrored repeat), p0/p1=coordinates,
 * p2/p3=endpoint values. For distance_to_point: b=metric
 * (0 euclidean, 1 squared, 2 manhattan, 3 chebyshev), p0/p1/p2=point.
 */
typedef struct PetalDensityNode {
    uint32_t op;
    uint32_t a;
    uint32_t b;
    uint32_t c;
    float p0;
    float p1;
    float p2;
    float p3;
} PetalDensityNode;

int32_t petal_density_sample(const PetalDensityNode *nodes, size_t node_count,
                             size_t root, int32_t origin_x, int32_t origin_y,
                             int32_t origin_z, size_t size_x, size_t size_y,
                             size_t size_z, int32_t step_x, int32_t step_y,
                             int32_t step_z, float *output, size_t output_len);

#ifdef __cplusplus
}
#endif
#endif
