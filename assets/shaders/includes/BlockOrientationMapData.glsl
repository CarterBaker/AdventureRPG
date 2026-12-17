/*
 * The block orientation UBO, filled once by BlockBufferSystem: for each encoded orientation, its face's axis mode
 * and spin, indexed face by face then spin by spin.
 */

layout(std140) uniform BlockOrientationMapData {
    vec2 u_faceOrientations[ENGINE_ENCODED_ORIENTATION_COUNT];
};
