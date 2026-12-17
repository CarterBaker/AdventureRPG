#version 330 core

/*
 * The Item Editor's brush stamp preview: the sub-voxels the next stamp would build or dig, merged like the item and
 * pushed out along their faces a little so they show over the item they lie on.
 */

layout(location = 0) in vec3  aPos;
layout(location = 1) in float aNorIndex;

#include "includes/CameraData.glsl"
#include "includes/FaceDirection.glsl"

uniform float u_inflate;

void main() {
    vec3 position = aPos + vec3(FACE_NORMALS[int(aNorIndex)]) * u_inflate;
    gl_Position   = u_viewProjection * vec4(position, 1.0);
}
