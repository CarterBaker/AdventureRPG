/*
 * Reads the macro coverage bits, so distant terrain and its trees fill every chunk the chunk grid has not drawn and
 * never overlap one.
 */

#include "includes/SettingsData.glsl"
#include "includes/MacroCoverageData.glsl"

bool isChunkDrawnByGrid(int index) {
    int   word   = index / ENGINE_MACRO_COVERAGE_BITS_PER_WORD;
    ivec4 vector = u_macroCoverage[word / ENGINE_VECTOR4_COMPONENT_COUNT];

    return ((vector[word % ENGINE_VECTOR4_COMPONENT_COUNT] >> (index % ENGINE_MACRO_COVERAGE_BITS_PER_WORD)) & 1) != 0;
}

bool isTreesDrawnByGrid(int index) {
    return isChunkDrawnByGrid(index + ENGINE_MACRO_COVERAGE_TREE_BIT_OFFSET);
}

bool isDrawnByChunkGrid(vec2 tilePos) {
    ivec2 chunk = clamp(
        ivec2(floor(tilePos / float(ENGINE_CHUNK_SIZE))),
        ivec2(0),
        ivec2(ENGINE_MACRO_CHUNK_SIZE - 1));

    return isChunkDrawnByGrid(chunk.y * ENGINE_MACRO_CHUNK_SIZE + chunk.x);
}
