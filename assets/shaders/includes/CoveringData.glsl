/*
 * The covering UBO, filled by CoveringBufferSystem: each covering's tiles and style by covering ID, and each
 * covering face's reveal colour, tintable share and reveal shares. Its sizes and the coverage vertex packing are
 * the engine's.
 */

layout(std140) uniform CoveringData {
    vec4  u_coveringTiles[ENGINE_COVERING_ID_COUNT];
    vec4  u_coveringStyle[ENGINE_COVERING_ID_COUNT];
    vec4  u_coveringRevealColor[ENGINE_COVERING_FACE_COUNT];
    vec4  u_coveringRevealTintable[ENGINE_COVERING_FACE_COUNT];
    ivec4 u_coveringRevealShares[ENGINE_COVERING_FACE_COUNT];
};
