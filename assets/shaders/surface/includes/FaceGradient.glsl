/*
 * A face's UV with its screen gradients, for the fragment stage only. The planar coordinate runs on unbroken across
 * a merged quad, so its gradients never jump; the face's spin turns them exactly as it turns the UV, so every read
 * takes explicit gradients that stay smooth where neighbouring blocks spin differently. The gradients come from a
 * position of their own, the smooth surface over the one read, so ground seen at the bottom of a hollow in the snow
 * reads as sharply as the ground beside it.
 */

#include "surface/includes/TiledSampling.glsl"

struct FaceUV {
    vec2 uv;
    vec2 dx;
    vec2 dy;
};

FaceUV buildFaceUV(vec3 localPos, vec3 smoothPos, ivec2 faceLayout) {
    vec2 planar = resolveFacePlanar(localPos, faceLayout.x);
    vec2 smoothPlanar = resolveFacePlanar(smoothPos, faceLayout.x);

    FaceUV face;
    face.uv = spinTileVector(planar - 0.5, faceLayout.y) + 0.5;
    face.dx = spinTileVector(dFdx(smoothPlanar), faceLayout.y);
    face.dy = spinTileVector(dFdy(smoothPlanar), faceLayout.y);
    return face;
}

FaceUV resolveFaceUV(vec3 localPos, vec3 smoothPos, vec3 normal, float encodedFace) {
    return buildFaceUV(localPos, smoothPos, resolveFaceLayout(localPos, normal, encodedFace));
}

FaceUV resolveNaturalFaceUV(vec3 localPos, vec3 smoothPos, vec3 normal, int faceOrdinal) {
    return buildFaceUV(localPos, smoothPos, ivec2(0, resolveNaturalSpin(localPos, normal, faceOrdinal)));
}
