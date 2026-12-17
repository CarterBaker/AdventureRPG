/*
 * The item rotation UBO, filled once by ItemRotationBufferSystem: the rotation matrix of every encoded orientation
 * an item can stand in.
 */

layout(std140) uniform ItemRotationData {
    mat4 u_rotations[ENGINE_ENCODED_ORIENTATION_COUNT];
};
