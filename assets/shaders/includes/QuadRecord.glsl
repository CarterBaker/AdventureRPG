/*
 * Pulls packed quad records from the draw's buffer texture by vertex index, with no vertex attributes. Every quad
 * is one patch of four consecutive vertices, listed origin, +A, +A+B, +B. The first word of every layout is the
 * quad's position in sub-blocks from the draw's origin, x, z and y packed as the Quad Records settings lay them
 * out; further words may hold a stream of narrower words packed across whole ints. Tangents follow
 * Direction3Vector: A runs east on north, south, up and down faces and north on east and west faces; B runs up on
 * every upright face and north on up and down faces.
 */

#include "includes/FaceDirection.glsl"

uniform usamplerBuffer u_quadBuffer;

const uint  QUAD_POSITION_X_MASK  = (1u << ENGINE_QUAD_RECORD_POSITION_X_BITS) - 1u;
const uint  QUAD_POSITION_Z_MASK  = (1u << ENGINE_QUAD_RECORD_POSITION_Z_BITS) - 1u;
const int   QUAD_FACE_MASK        = (1 << ENGINE_GEOMETRY_META_FACE_BITS) - 1;
const int   QUAD_WORD_BITS        = 32;
const uint  QUAD_STREAM_WORD_MASK = uint(ENGINE_QUAD_RECORD_STREAM_WORD_MASK);
const int   QUAD_STREAM_SHIFT_A   = ENGINE_QUAD_RECORD_STREAM_WORD_BITS;
const int   QUAD_STREAM_SHIFT_B   = 2 * ENGINE_QUAD_RECORD_STREAM_WORD_BITS - QUAD_WORD_BITS;
const int   QUAD_STREAM_SHIFT_C   = 3 * ENGINE_QUAD_RECORD_STREAM_WORD_BITS - 2 * QUAD_WORD_BITS;

const ivec3 QUAD_TANGENTS_A[ENGINE_SUB_VOXEL_FACE_COUNT] = ivec3[](
    ivec3(1, 0, 0),
    ivec3(0, 0, 1),
    ivec3(1, 0, 0),
    ivec3(0, 0, 1),
    ivec3(1, 0, 0),
    ivec3(1, 0, 0));

const ivec3 QUAD_TANGENTS_B[ENGINE_SUB_VOXEL_FACE_COUNT] = ivec3[](
    ivec3(0, 1, 0),
    ivec3(0, 1, 0),
    ivec3(0, 1, 0),
    ivec3(0, 1, 0),
    ivec3(0, 0, 1),
    ivec3(0, 0, 1));

int getQuadIndex(int vertexID) {
    return vertexID >> 2;
}

int getQuadCorner(int vertexID) {
    return vertexID & 3;
}

ivec3 unpackQuadPosition(uint word) {
    return ivec3(
        int(word & QUAD_POSITION_X_MASK),
        int(word >> ENGINE_QUAD_RECORD_POSITION_Y_SHIFT),
        int((word >> ENGINE_QUAD_RECORD_POSITION_Z_SHIFT) & QUAD_POSITION_Z_MASK));
}

ivec2 getQuadCornerSteps(int corner) {
    return ivec2((corner == 1 || corner == 2) ? 1 : 0, (corner >= 2) ? 1 : 0);
}

ivec3 resolveQuadCornerOffset(int face, int corner, int sizeA, int sizeB) {
    ivec2 steps = getQuadCornerSteps(corner);
    return QUAD_TANGENTS_A[face] * (sizeA * steps.x) + QUAD_TANGENTS_B[face] * (sizeB * steps.y);
}

uvec4 unpackQuadWords(uint first, uint second, uint third) {
    return uvec4(
        first & QUAD_STREAM_WORD_MASK,
        (first >> QUAD_STREAM_SHIFT_A) | ((second << (QUAD_WORD_BITS - QUAD_STREAM_SHIFT_A)) & QUAD_STREAM_WORD_MASK),
        (second >> QUAD_STREAM_SHIFT_B) | ((third << (QUAD_WORD_BITS - QUAD_STREAM_SHIFT_B)) & QUAD_STREAM_WORD_MASK),
        third >> QUAD_STREAM_SHIFT_C);
}
