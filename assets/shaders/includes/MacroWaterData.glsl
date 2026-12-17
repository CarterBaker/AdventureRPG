/*
 * Distant water's two masks: which chunks of the macro water ring hold open water, read across the whole span, and
 * which chunks around the player the chunk grid draws itself, so distant water never overlaps the grid's own.
 */

uniform sampler2D u_macroWaterMask;
uniform sampler2D u_macroWaterCoverage;
uniform vec2      u_macroWaterAnchor;

bool isMacroWaterOpen(vec2 gridPos) {
    vec2 ringChunk = u_macroWaterAnchor + gridPos / float(ENGINE_CHUNK_SIZE);
    return texture(u_macroWaterMask, ringChunk / float(ENGINE_MACRO_WATER_MASK_SPAN_CHUNKS)).r > 0.5;
}

bool isDrawnByChunkGridAround(vec2 gridPos) {
    ivec2 texel = ivec2(floor(gridPos / float(ENGINE_CHUNK_SIZE))) + ivec2(ENGINE_MACRO_WATER_COVERAGE_SIZE / 2);

    if (any(lessThan(texel, ivec2(0))) || any(greaterThanEqual(texel, ivec2(ENGINE_MACRO_WATER_COVERAGE_SIZE))))
        return false;

    return texelFetch(u_macroWaterCoverage, texel, 0).r > 0.5;
}
