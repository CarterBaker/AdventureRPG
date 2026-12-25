/*
 * How deep the snow lies on open ground at a grid-relative position, in metres: the pack's nodes blended across the
 * ground and between the height bands about the position, exactly as SnowInstance.resolveDepth() answers for a body
 * standing there. Bare ground reads zero before anything is fetched.
 */

#include "includes/PlayerPositionData.glsl"
#include "includes/SnowData.glsl"

const float SNOW_NODE_BLOCKS = float(ENGINE_SNOW_NODE_CHUNKS * ENGINE_CHUNK_SIZE);
const float SNOW_LEVEL_SCALE = ENGINE_SNOW_DEPTH_LIMIT_METERS / float(ENGINE_SNOW_LEVEL_MASK);
const float SNOW_SUB_VOXEL   = 1.0 / float(ENGINE_SUB_VOXEL_RESOLUTION);

float readSnowLevel(int level) {
    ivec4 levels = u_snowPack[level / ENGINE_SNOW_VECTOR_LEVELS];
    int   word   = levels[(level / ENGINE_SNOW_LEVELS_PER_INT) % ENGINE_SNOW_INTS_PER_VECTOR];

    return float((word >> ((level % ENGINE_SNOW_LEVELS_PER_INT) * ENGINE_SNOW_LEVEL_BITS)) & ENGINE_SNOW_LEVEL_MASK);
}

float readSnowNode(ivec2 node, int band, float bandShare) {
    int level = (node.y * ENGINE_SNOW_NODE_SIDE + node.x) * ENGINE_SNOW_BANDS + band;

    return mix(readSnowLevel(level), readSnowLevel(level + 1), bandShare);
}

float resolveSnowDepth(vec3 position) {
    if (u_snowWindow.z == 0)
        return 0.0;

    vec2  chunks = vec2(ivec2(u_playerChunkX, u_playerChunkZ) - u_snowWindow.xy) * float(ENGINE_CHUNK_SIZE);
    vec2  node   = clamp((chunks + position.xz) / SNOW_NODE_BLOCKS, 0.0, float(ENGINE_SNOW_NODE_SIDE - 1));
    float band   = clamp((position.y - float(ENGINE_TERRAIN_SEA_LEVEL_BLOCKS)) / ENGINE_SNOW_BAND_BLOCKS,
        0.0, float(ENGINE_SNOW_BANDS - 1));
    ivec2 low       = min(ivec2(node), ivec2(ENGINE_SNOW_NODE_SIDE - 2));
    int   lowBand   = min(int(band), ENGINE_SNOW_BANDS - 2);
    vec2  share     = node - vec2(low);
    float bandShare = band - float(lowBand);

    return mix(
        mix(readSnowNode(low, lowBand, bandShare), readSnowNode(low + ivec2(1, 0), lowBand, bandShare), share.x),
        mix(readSnowNode(low + ivec2(0, 1), lowBand, bandShare),
            readSnowNode(low + ivec2(1, 1), lowBand, bandShare), share.x),
        share.y) * SNOW_LEVEL_SCALE;
}

float resolveSnowRise(float depth) {
    return max(depth - SNOW_SUB_VOXEL, 0.0);
}
