/*
 * The world shape UBO, filled by WorldShapeBufferSystem: the horizon curvature of a globe world, zero on a torus.
 */

layout(std140) uniform WorldShapeData {
    float u_horizonCurvature;
};
