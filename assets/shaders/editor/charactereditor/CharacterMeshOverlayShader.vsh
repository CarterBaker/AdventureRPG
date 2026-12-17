#version 330 core

/*
 * The character view's wire overlay: the edges, vertices and markers the modelling tabs draw over the mesh, each a
 * quad whose corners are pushed out on screen, a line's across itself to its width in pixels and a point's by its
 * own offset, then drawn a little toward the camera so it shows over the surface it lies on.
 */

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aOther;
layout(location = 2) in vec2 aShape;
layout(location = 3) in vec4 aColor;

#include "includes/CameraData.glsl"
#include "editor/includes/OverlayLine.glsl"

uniform float u_depthBias;

out vec4 vColor;

void main() {
    vec4 clip = u_viewProjection * vec4(aPos, 1.0);
    vec2 offset = aShape;

    if (aShape.y == 0.0) {
        vec4 otherClip = u_viewProjection * vec4(aOther, 1.0);
        vec2 direction = (otherClip.xy / otherClip.w - clip.xy / clip.w) * u_viewport;
        offset = resolveOverlayAcross(direction, aShape.x);
    }

    clip.xy += offset * 2.0 / u_viewport * clip.w;
    clip.z -= u_depthBias * clip.w;
    vColor = aColor;
    gl_Position = clip;
}
