#version 400 core

/*
 * Vertex stage of voxel water: every liquid face of the chunk grid, drawn without a vertex buffer. Each vertex
 * reads its quad's liquid record by its vertex number and unpacks the face, size, level, tidal flag, flow and fall
 * from the record's word, marks whether it lies on the water's top edge, and hands the corner's place in the world
 * to the control stage.
 */

#include "includes/GridCoordinateData.glsl"
#include "includes/QuadRecord.glsl"

const uint LIQUID_SIZE_MASK  = (1u << ENGINE_QUAD_RECORD_LIQUID_SIZE_BITS) - 1u;
const uint LIQUID_LEVEL_MASK = (1u << ENGINE_QUAD_RECORD_LIQUID_LEVEL_BITS) - 1u;
const uint LIQUID_FLOW_MASK  = (1u << ENGINE_QUAD_RECORD_LIQUID_FLOW_BITS) - 1u;
const int  QUAD_CORNER_TOP   = 2;

out vec3  tcWorldPos;
out vec3  tcNormal;
out float tcLevel;
out float tcSurface;
out float tcTidal;
out float tcFlow;
out float tcFall;

void main() {
    int   corner = getQuadCorner(gl_VertexID);
    uvec4 record = texelFetch(u_quadBuffer, getQuadIndex(gl_VertexID));
    uint  word   = record.y;

    int   face   = int(word) & QUAD_FACE_MASK;
    int   sizeA  = int((word >> ENGINE_QUAD_RECORD_LIQUID_SIZE_A_SHIFT) & LIQUID_SIZE_MASK) + 1;
    int   sizeB  = int((word >> ENGINE_QUAD_RECORD_LIQUID_SIZE_B_SHIFT) & LIQUID_SIZE_MASK) + 1;
    ivec3 offset = resolveQuadCornerOffset(face, corner, sizeA, sizeB);
    ivec3 top    = resolveQuadCornerOffset(face, QUAD_CORNER_TOP, sizeA, sizeB);

    vec3 origin    = vec3(unpackQuadPosition(record.x)) * ENGINE_SUB_BLOCK_SIZE;
    vec3 worldPos  = origin + vec3(offset);
    worldPos.xz   += u_gridPosition;

    float surface  = (face != FACE_DOWN && offset.y == top.y) ? 1.0 : 0.0;
    float fall     = float(word >> ENGINE_QUAD_RECORD_LIQUID_FALL_SHIFT);

    gl_Position = vec4(worldPos, 1.0);
    tcWorldPos  = worldPos;
    tcNormal    = vec3(FACE_NORMALS[face]);
    tcLevel     = float((word >> ENGINE_QUAD_RECORD_LIQUID_LEVEL_SHIFT) & LIQUID_LEVEL_MASK);
    tcSurface   = surface;
    tcTidal     = ((word >> ENGINE_QUAD_RECORD_LIQUID_TIDAL_SHIFT) & 1u) != 0u ? surface : 0.0;
    tcFlow      = float((word >> ENGINE_QUAD_RECORD_LIQUID_FLOW_SHIFT) & LIQUID_FLOW_MASK);
    tcFall      = FACE_NORMALS[face].y == 0 ? origin.y + float(top.y) + fall : fall;
}
