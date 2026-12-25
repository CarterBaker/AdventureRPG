/*
 * What snow looks like: the planet's own snow color varied a little from sub-voxel to sub-voxel, bluer where it is
 * pressed or shaded in a hollow, and, where it lies thinner than one sub-voxel, broken into patches that close up as
 * it deepens. Under a low or hidden sun it is painted lighter, as snow scatters the sky's own light. The cells
 * repeat every chunk, so they stay where they are as the grid's frame moves with the player, and past the reach
 * where a cell is smaller than a pixel the patches melt into a plain share.
 */

#include "includes/SunLightData.glsl"

const int   SNOW_CELL_WRAP       = ENGINE_CHUNK_SIZE * ENGINE_SUB_VOXEL_RESOLUTION - 1;
const int   SNOW_BLOT_CELLS      = 8;
const float SNOW_BLOT_SHARE      = 0.7;
const float SNOW_SCATTER         = 0.8;
const float SNOW_CELL_VARIANCE   = 0.15;
const float SNOW_BLOT_VARIANCE   = 0.08;
const vec3  SNOW_HOLLOW_TINT     = vec3(0.66, 0.80, 0.97);
const float SNOW_PATCH_FADE_NEAR = 24.0;
const float SNOW_PATCH_FADE_FAR  = 56.0;
const float SNOW_SPECULAR        = 0.18;
const uint  SNOW_HASH_X          = 0x8DA6B343u;
const uint  SNOW_HASH_Y          = 0xD8163841u;
const uint  SNOW_HASH_Z          = 0xCB1AB31Fu;
const uint  SNOW_HASH_MIX        = 0x2C1B3C6Du;
const int   SNOW_HASH_SHIFT_A    = 15;
const int   SNOW_HASH_SHIFT_B    = 13;
const float SNOW_HASH_SCALE      = 1.0 / 4294967295.0;

float hashSnowCell(ivec3 cell) {
    uvec3 folded = uvec3(cell & SNOW_CELL_WRAP);
    uint  h      = folded.x * SNOW_HASH_X ^ folded.y * SNOW_HASH_Y ^ folded.z * SNOW_HASH_Z;

    h ^= h >> SNOW_HASH_SHIFT_A;
    h *= SNOW_HASH_MIX;
    h ^= h >> SNOW_HASH_SHIFT_B;

    return float(h) * SNOW_HASH_SCALE;
}

float sampleSnowBlot(vec3 cell) {
    vec2  grid  = cell.xz / float(SNOW_BLOT_CELLS);
    ivec2 low   = ivec2(floor(grid)) * SNOW_BLOT_CELLS;
    vec2  share = smoothstep(0.0, 1.0, fract(grid));

    return mix(
        mix(hashSnowCell(ivec3(low.x, 0, low.y)), hashSnowCell(ivec3(low.x + SNOW_BLOT_CELLS, 0, low.y)), share.x),
        mix(hashSnowCell(ivec3(low.x, 0, low.y + SNOW_BLOT_CELLS)),
            hashSnowCell(ivec3(low.x + SNOW_BLOT_CELLS, 0, low.y + SNOW_BLOT_CELLS)), share.x),
        share.y);
}

float resolveSnowCover(vec3 position, float depth, float viewDistance) {
    float thickness = clamp(depth * float(ENGINE_SUB_VOXEL_RESOLUTION), 0.0, 1.0);

    if (thickness <= 0.0 || thickness >= 1.0)
        return thickness;

    vec3  cell  = floor(position * float(ENGINE_SUB_VOXEL_RESOLUTION));
    float patchHeight = mix(hashSnowCell(ivec3(cell)), sampleSnowBlot(cell), SNOW_BLOT_SHARE);

    return mix(step(patchHeight, thickness), thickness,
        smoothstep(SNOW_PATCH_FADE_NEAR, SNOW_PATCH_FADE_FAR, viewDistance));
}

vec3 paintSnow(vec3 position, float hollow) {
    vec3 cell = floor(position * float(ENGINE_SUB_VOXEL_RESOLUTION));

    return u_snowSurface.rgb * mix(vec3(1.0), SNOW_HOLLOW_TINT, hollow)
        * (1.0 + SNOW_SCATTER * (1.0 - clamp(u_sunIntensity, 0.0, 1.0)))
        * (1.0 - SNOW_CELL_VARIANCE * hashSnowCell(ivec3(cell)) - SNOW_BLOT_VARIANCE * sampleSnowBlot(cell));
}
