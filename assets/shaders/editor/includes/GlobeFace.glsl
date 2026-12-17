/*
 * The six faces of a globe world's block cube as the editor's globe views lay its images side by side: each face's
 * outward normal and the two axes its texels run along, in the order GlobeUtility numbers them, and the face a
 * direction from the globe's centre falls on, so the World Editor and the World Map find a point's face and texel
 * the same way the Java does.
 */

const float GLOBE_FACE_COUNT = float(ENGINE_GLOBE_FACE_COUNT);

const vec3 GLOBE_FACE_NORMAL[ENGINE_GLOBE_FACE_COUNT] = vec3[](
    vec3(1.0, 0.0, 0.0), vec3(-1.0, 0.0, 0.0), vec3(0.0, 1.0, 0.0),
    vec3(0.0, -1.0, 0.0), vec3(0.0, 0.0, 1.0), vec3(0.0, 0.0, -1.0));
const vec3 GLOBE_FACE_S[ENGINE_GLOBE_FACE_COUNT] = vec3[](
    vec3(0.0, 0.0, -1.0), vec3(0.0, 0.0, 1.0), vec3(1.0, 0.0, 0.0),
    vec3(1.0, 0.0, 0.0), vec3(1.0, 0.0, 0.0), vec3(-1.0, 0.0, 0.0));
const vec3 GLOBE_FACE_T[ENGINE_GLOBE_FACE_COUNT] = vec3[](
    vec3(0.0, -1.0, 0.0), vec3(0.0, -1.0, 0.0), vec3(0.0, 0.0, 1.0),
    vec3(0.0, 0.0, -1.0), vec3(0.0, -1.0, 0.0), vec3(0.0, -1.0, 0.0));

int locateGlobeFace(vec3 direction) {
    vec3 extent = abs(direction);

    if (extent.x >= extent.y && extent.x >= extent.z)
        return direction.x > 0.0 ? 0 : 1;

    if (extent.y >= extent.z)
        return direction.y > 0.0 ? 2 : 3;

    return direction.z > 0.0 ? 4 : 5;
}
