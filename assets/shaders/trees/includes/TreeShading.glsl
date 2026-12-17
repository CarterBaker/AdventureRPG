/*
 * Shared by every tree shader: the item tiles every tree part is drawn from, the six faces in the order the sub-
 * voxel mesher numbers them, the two axes each face runs along (u the axis after the normal's, v the one after
 * that, as the mesher lays quads out), the tint every vertex carries as an exact 24-bit RGB triple, and the cloud
 * shadow trees take exactly as the terrain beneath them does.
 */

#include "includes/SunLightData.glsl"
#include "items/includes/BlockRepeat.glsl"
#include "surface/includes/CloudShadow.glsl"
#include "includes/PackedColor.glsl"
#include "includes/FaceDirection.glsl"

int resolveTreeFaceAxis(int face) {
    if (face == FACE_EAST || face == FACE_WEST) return 0;
    if (face == FACE_UP || face == FACE_DOWN) return 1;
    return 2;
}

vec3 resolveTreeAxis(int axis) {
    if (axis == 0) return vec3(1, 0, 0);
    if (axis == 1) return vec3(0, 1, 0);
    return vec3(0, 0, 1);
}

int resolveTreeFace(vec3 normal) {
    vec3 a = abs(normal);
    if (a.x >= a.y && a.x >= a.z) return normal.x > 0.0 ? 1 : 3;
    if (a.y >= a.z) return normal.y > 0.0 ? 4 : 5;
    return normal.z > 0.0 ? 0 : 2;
}
