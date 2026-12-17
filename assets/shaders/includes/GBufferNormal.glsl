/*
 * The G-buffer normal carries one flag in its length. Every pass that reads it normalizes it first, so a unit
 * normal is an ordinary surface and one written at twice that length is a smooth surface, a character's skin, whose
 * folds the outline pass never inks.
 */

const float GBUFFER_SMOOTH_NORMAL_LENGTH  = 2.0;
const float GBUFFER_SMOOTH_NORMAL_SQUARED = 2.25;

vec3 encodeSmoothNormal(vec3 normal) {
    return normal * GBUFFER_SMOOTH_NORMAL_LENGTH;
}

bool isSmoothNormal(vec3 storedNormal) {
    return dot(storedNormal, storedNormal) > GBUFFER_SMOOTH_NORMAL_SQUARED;
}
