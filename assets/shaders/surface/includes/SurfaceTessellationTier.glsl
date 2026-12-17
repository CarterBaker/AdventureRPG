/*
 * Shared detail-radius math for the standard surface's stages and the water's shore warp. One radius, in blocks,
 * scopes every piece of near detail: the bevel, natural distortion, height relief and edge warp, the normal,
 * specular and ambient occlusion maps, and the full growth of every covering. All of it shares one strength, full
 * out to the fade band short of the radius and fading to nothing at the radius itself, so nothing pops in ahead of
 * the rest. Tessellation density is decided from the chunk that owns the patch's origin sub-block rather than from
 * a patch or edge midpoint: merged quads never cross a chunk, so every face of a block resolves to one key and two
 * faces sharing an edge always pick the same density. A chunk takes the near density while its centre lies within
 * the density margin beyond the radius; the margin exceeds half a chunk's diagonal, so every position the strength
 * reaches lies in a near chunk and every edge where two densities meet is already flat. The near density places a
 * vertex every quarter block on every patch and the far density one vertex per edge-word entry, so every level is a
 * whole number, every tessellated vertex lies on the quarter-block lattice, and two patches of different sizes
 * place their shared vertices at the same points.
 */

#include "includes/SettingsData.glsl"
#include "includes/PlayerPositionData.glsl"

const float DETAIL_FADE_BAND_BLOCKS      = 8.0;
const float DETAIL_WEIGHT_EPSILON        = 0.001;
const float NEAR_TESSELLATION_DENSITY    = 4.0;
const float MAX_TESSELLATION_LEVEL       = 64.0;
const float ORIGIN_SUB_BLOCK_HALF_SIZE   = ENGINE_SUB_BLOCK_SIZE * 0.5;

float computeDistanceFromPlayerSq(vec3 worldPos) {
    vec2 fromPlayer = worldPos.xz - u_playerPosition.xz;
    return dot(fromPlayer, fromPlayer);
}

float getDetailStrength(vec3 worldPos) {
    float fadeEnd   = max(u_detailRadius, 0.0);
    float fadeStart = max(fadeEnd - DETAIL_FADE_BAND_BLOCKS, 0.0);
    return 1.0 - smoothstep(fadeStart, fadeEnd, sqrt(computeDistanceFromPlayerSq(worldPos)));
}

float getNearDensityMaxSqDist() {
    float densityRadius = max(u_detailRadius, 0.0) + ENGINE_NATURAL_NOISE_DETAIL_DENSITY_MARGIN_BLOCKS;
    return densityRadius * densityRadius;
}

vec3 getOriginBlockChunkCenter(vec3 corner0, vec3 corner1, vec3 corner3, vec3 normal) {
    vec3 tangentA = normalize(corner1 - corner0);
    vec3 tangentB = normalize(corner3 - corner0);

    vec3 inside = corner0 + (tangentA + tangentB - normal) * ORIGIN_SUB_BLOCK_HALF_SIZE;
    vec2 cell   = floor(inside.xz / float(ENGINE_CHUNK_SIZE));

    return vec3((cell.x + 0.5) * float(ENGINE_CHUNK_SIZE), inside.y, (cell.y + 0.5) * float(ENGINE_CHUNK_SIZE));
}

float getEdgeTessLevel(float chunkDistSq, float sizeBlocks, float entryBlocks, float nearDensityMaxSqDist) {
    if (chunkDistSq <= nearDensityMaxSqDist)
        return clamp(sizeBlocks * NEAR_TESSELLATION_DENSITY, 1.0, MAX_TESSELLATION_LEVEL);
    return clamp(sizeBlocks / entryBlocks, 1.0, MAX_TESSELLATION_LEVEL);
}

vec3 snapToTessellationLattice(vec3 position) {
    return round(position * NEAR_TESSELLATION_DENSITY) / NEAR_TESSELLATION_DENSITY;
}
