/*
 * The macro coverage UBO, filled per macro tile by MacroRenderSystem: one bit for every chunk of the tile the chunk
 * grid draws, then one for every chunk whose trees it draws, packed into words four to a vector.
 */

layout(std140) uniform MacroCoverageData {
    ivec4 u_macroCoverage[ENGINE_MACRO_COVERAGE_VECTOR_COUNT];
};
