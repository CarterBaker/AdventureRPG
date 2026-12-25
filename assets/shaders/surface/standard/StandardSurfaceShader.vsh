#version 400 core

/*
 * Vertex stage of the standard surface: every block face of the chunk grid, drawn without a vertex buffer. Each vertex
 * reads its quad's record from the grid's quad buffer by its vertex number, unpacks the face, size, orientation,
 * naturalness, edge unit and content from the record's meta word, the tile and covering from its surface word with
 * whether it lies open to the sky, the corner's tint and the patch's edge columns, and hands them to the control stage
 * at the corner's place in the world.
 */

#include "includes/GridCoordinateData.glsl"
#include "includes/SettingsData.glsl"
#include "includes/QuadRecord.glsl"
#include "includes/PackedColor.glsl"
#include "surface/includes/SurfaceTessellationTier.glsl"

out vec3  tcWorldPos;
out vec3  tcNormal;
out float tcTile;
out float tcOrient;
out vec3  tcColor;
out float tcSizeA;
out float tcSizeB;
out float tcNatural;
out float tcEdgeCells;
out vec4  tcEdgeLow;
out vec4  tcEdgeHigh;
out float tcCoverage;
out float tcContent;
out float tcSky;

const int  QUAD_SIZE_MASK         = (1 << ENGINE_GEOMETRY_META_SIZE_BITS) - 1;
const int  QUAD_ENCODED_FACE_MASK = (1 << ENGINE_GEOMETRY_META_ENCODED_FACE_BITS) - 1;
const uint QUAD_COVERAGE_MASK     = (1u << ENGINE_QUAD_RECORD_SKY_SHIFT) - 1u;

void main() {
    int   base   = getQuadIndex(gl_VertexID) * (ENGINE_QUAD_RECORD_SOLID_INTS / ENGINE_QUAD_RECORD_TEXEL_INTS);
    int   corner = getQuadCorner(gl_VertexID);
    uvec4 head   = texelFetch(u_quadBuffer, base);
    uvec4 middle = texelFetch(u_quadBuffer, base + 1);
    uvec4 tail   = texelFetch(u_quadBuffer, base + 2);

    int meta  = int(head.y);
    int face  = meta & QUAD_FACE_MASK;
    int sizeA = ((meta >> ENGINE_GEOMETRY_META_SIZE_A_SHIFT) & QUAD_SIZE_MASK) + 1;
    int sizeB = ((meta >> ENGINE_GEOMETRY_META_SIZE_B_SHIFT) & QUAD_SIZE_MASK) + 1;

    ivec3 cornerSub = unpackQuadPosition(head.x) + max(FACE_NORMALS[face], ivec3(0))
        + resolveQuadCornerOffset(face, corner, sizeA, sizeB);

    vec3 worldPos  = vec3(cornerSub) * ENGINE_SUB_BLOCK_SIZE;
    worldPos.xz   += u_gridPosition;

    uvec4 tints    = unpackQuadWords(head.w, middle.x, middle.y);
    int   col      = int(tints[corner]);
    uint  surface  = head.z;
    uint  tile     = surface >> ENGINE_QUAD_RECORD_TILE_SHIFT;

    gl_Position = vec4(worldPos, 1.0);
    tcWorldPos  = worldPos;
    tcNormal    = vec3(FACE_NORMALS[face]);
    tcTile      = float(tile);
    tcOrient    = float((meta >> ENGINE_GEOMETRY_META_ENCODED_FACE_SHIFT) & QUAD_ENCODED_FACE_MASK);
    tcSizeA     = float(sizeA) * ENGINE_SUB_BLOCK_SIZE;
    tcSizeB     = float(sizeB) * ENGINE_SUB_BLOCK_SIZE;
    tcNatural   = float((meta >> ENGINE_GEOMETRY_META_NATURAL_SHIFT) & 1);
    tcEdgeCells = float(((meta >> ENGINE_GEOMETRY_META_EDGE_UNIT_SHIFT) & 1) + 1);
    tcColor     = unpackPackedColor(col);
    tcEdgeLow   = vec4(unpackQuadWords(middle.z, middle.w, tail.x));
    tcEdgeHigh  = vec4(unpackQuadWords(tail.y, tail.z, tail.w));
    tcCoverage  = float(surface & QUAD_COVERAGE_MASK);
    tcSky       = float((surface >> ENGINE_QUAD_RECORD_SKY_SHIFT) & 1u);
    tcContent   = float((meta >> ENGINE_GEOMETRY_META_CONTENT_SHIFT) & ENGINE_CONTENT_WORD_MASK);
}
