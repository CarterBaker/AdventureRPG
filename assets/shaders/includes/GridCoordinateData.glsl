/*
 * The grid position of the chunk being drawn, in blocks on the horizontal plane, and its distance from the centre
 * of the loaded grid, written per draw by the grid systems for the passes that place a chunk's mesh in the world.
 */

layout(std140) uniform GridCoordinateData {
    vec2  u_gridPosition;
    float u_distanceFromCenter;
};
