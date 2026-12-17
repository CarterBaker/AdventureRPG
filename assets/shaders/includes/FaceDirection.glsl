/*
 * The six faces of a block in the engine's direction order (north, east, south, west, up, down), each with its
 * outward normal, the one table every shader that reads a face number takes it from.
 */

const int   FACE_NORTH = 0;
const int   FACE_EAST  = 1;
const int   FACE_SOUTH = 2;
const int   FACE_WEST  = 3;
const int   FACE_UP    = 4;
const int   FACE_DOWN  = 5;

const ivec3 FACE_NORMALS[ENGINE_SUB_VOXEL_FACE_COUNT] = ivec3[](
    ivec3( 0, 0, 1),
    ivec3( 1, 0, 0),
    ivec3( 0, 0,-1),
    ivec3(-1, 0, 0),
    ivec3( 0, 1, 0),
    ivec3( 0,-1, 0));
