/*
 * The six faces of a globe world's cube as its images are laid side by side: each face's outward normal and the two
 * axes its texels run along, in the order GlobeUtility numbers them, the face a direction from the globe's centre
 * falls on and where on that face it falls, so the sky, the World Editor and the World Map find a point's face and
 * texel the same way the Java does.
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

vec2 locateGlobeTexel(vec3 direction, int face) {
    vec3 onFace = direction / dot(direction, GLOBE_FACE_NORMAL[face]);

    return 0.5 + 0.5 * vec2(dot(onFace, GLOBE_FACE_S[face]), dot(onFace, GLOBE_FACE_T[face]));
}
