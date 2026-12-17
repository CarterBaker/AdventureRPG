#version 330 core

/*
 * The Item Editor's item: each merged quad of sub-voxels carrying its face's normal, place and tile on to be read
 * from the block's albedo.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in float aNorIndex;
layout(location = 2) in float aTile;

#include "includes/CameraData.glsl"
#include "includes/FaceDirection.glsl"

out vec3 vNormal;
out vec3 vPosition;
flat out int vTile;
flat out int vFace;

void main() {
    vNormal     = vec3(FACE_NORMALS[int(aNorIndex)]);
    vPosition   = aPos;
    vTile       = int(aTile + 0.5);
    vFace       = int(aNorIndex);
    gl_Position = u_viewProjection * vec4(aPos, 1.0);
}
